package com.assurflow.service;

import com.assurflow.model.Client;
import com.assurflow.model.Contrat;
import com.assurflow.model.FrequencePaiement;
import com.assurflow.model.Garantie;
import com.assurflow.model.Paiement;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutPaiement;
import com.assurflow.model.TypeAssurance;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.ClientRepository;
import com.assurflow.repository.ContratRepository;
import com.assurflow.repository.GarantieRepository;
import com.assurflow.repository.PaiementRepository;
import com.assurflow.repository.TypeAssuranceRepository;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.service.dto.ContratFiltre;
import com.assurflow.util.Page;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Contrats : prime, transitions de statut, échéances et renouvellement (document de conception,
 * sections 7.2 et 7.5). Ces règles ne sont écrites qu'ici ; les écrans ne font qu'appeler ce service.
 * Chaque règle non respectée lève une {@link RegleMetierException} et rien n'est alors modifié.
 */
@Service
public class ContratService {

    public static final String CONTRAT_INTROUVABLE = "Contrat introuvable.";
    public static final String CLIENT_INTROUVABLE = "Client introuvable.";
    public static final String AGENT_INTROUVABLE = "Agent introuvable.";
    public static final String TYPE_INDISPONIBLE = "Ce type d'assurance n'est pas disponible.";
    public static final String AUCUNE_GARANTIE = "Au moins une garantie est obligatoire.";
    public static final String GARANTIE_INDISPONIBLE =
            "Une garantie choisie n'est pas disponible pour ce type d'assurance.";
    public static final String FREQUENCE_OBLIGATOIRE = "Choisissez une fréquence de paiement.";
    public static final String DATE_DEBUT_OBLIGATOIRE = "La date de début est obligatoire.";
    public static final String DATE_DEBUT_INVALIDE = "La date de début n'est pas valide.";
    public static final String DATE_DEBUT_PASSEE = "La date de début ne peut pas être passée.";
    public static final String PRIME_A_CONFIRMER = "Votre demande n'a pas été envoyée : vérifiez la prime "
            + "estimée ci-dessous, puis confirmez.";
    public static final String DATE_FIN_INVALIDE = "La date de fin n'est pas valide.";
    public static final String DATE_FIN_AVANT_DEBUT = "La date de fin doit être après la date de début.";
    public static final String MOTIF_OBLIGATOIRE = "Le motif est obligatoire.";
    public static final String MOTIF_TROP_LONG = "Le motif ne doit pas dépasser 500 caractères.";
    public static final String NON_MODIFIABLE = "Ce contrat ne peut plus être modifié.";
    public static final String DEJA_RENOUVELE = "Ce contrat a déjà été renouvelé.";
    public static final String PAS_ENCORE_RENOUVELABLE = "Ce contrat ne peut pas encore être renouvelé.";
    public static final String SEULES_GARANTIES = "Sur un contrat actif, seules les garanties peuvent être modifiées.";

    /** Un contrat actif devient renouvelable à 60 jours de sa date de fin. */
    public static final int DELAI_RENOUVELLEMENT_JOURS = 60;

    private static final int MOTIF_MAX = 500;
    /* Bornes des dates saisies : au-delà, ni la durée par défaut ni la base ne peuvent les traiter. */
    private static final LocalDate DATE_MIN = LocalDate.of(1900, 1, 1);
    private static final LocalDate DEBUT_MAX = LocalDate.of(2100, 12, 31);
    private static final Sort PLUS_RECENTS = Sort.by(Sort.Order.desc("dateCreation"), Sort.Order.desc("id"));

    /* Statuts de départ de chaque action : lus par l'action elle-même et par actionsPossibles. */
    private static final Set<StatutContrat> MODIFIABLES = EnumSet.of(StatutContrat.EN_ATTENTE, StatutContrat.ACTIF);
    private static final Set<StatutContrat> EN_DEMANDE = EnumSet.of(StatutContrat.EN_ATTENTE);
    private static final Set<StatutContrat> SUSPENDABLES = EnumSet.of(StatutContrat.ACTIF);
    private static final Set<StatutContrat> REACTIVABLES = EnumSet.of(StatutContrat.SUSPENDU);
    private static final Set<StatutContrat> EN_COURS = EnumSet.of(StatutContrat.ACTIF, StatutContrat.SUSPENDU);

    private final ContratRepository contrats;
    private final PaiementRepository paiements;
    private final ClientRepository clients;
    private final TypeAssuranceRepository types;
    private final GarantieRepository garanties;
    private final UtilisateurRepository utilisateurs;
    private final NumerotationService numerotation;
    private final Clock horloge;

    @Autowired
    public ContratService(ContratRepository contrats, PaiementRepository paiements, ClientRepository clients,
                          TypeAssuranceRepository types, GarantieRepository garanties,
                          UtilisateurRepository utilisateurs, NumerotationService numerotation) {
        this(contrats, paiements, clients, types, garanties, utilisateurs, numerotation, Clock.systemDefaultZone());
    }

    ContratService(ContratRepository contrats, PaiementRepository paiements, ClientRepository clients,
                   TypeAssuranceRepository types, GarantieRepository garanties,
                   UtilisateurRepository utilisateurs, NumerotationService numerotation, Clock horloge) {
        this.contrats = contrats;
        this.paiements = paiements;
        this.clients = clients;
        this.types = types;
        this.garanties = garanties;
        this.utilisateurs = utilisateurs;
        this.numerotation = numerotation;
        this.horloge = horloge;
    }

    /** Prime annuelle : prix de base du type + somme des tarifs annuels des garanties. */
    public BigDecimal calculerPrime(TypeAssurance type, Set<Garantie> garanties) {
        return garanties.stream()
                .map(Garantie::getTarifAnnuel)
                .reduce(type.getPrixBase(), BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // --- Consultation ---

    /**
     * Contrats correspondant à tous les critères renseignés, du plus récent au plus ancien, par pages
     * de {@link Page#TAILLE}, avec leur client, son utilisateur et leur type chargés. Le texte cherche
     * dans le numéro du contrat, le numéro client, le nom et le prénom du client.
     */
    @Transactional(readOnly = true)
    public Page<Contrat> rechercher(ContratFiltre filtre, int numero) {
        var resultat = contrats.findAll(criteres(filtre), PageRequest.of(numero, Page.TAILLE, PLUS_RECENTS));
        return new Page<>(resultat.getContent(), numero, Page.TAILLE, resultat.getTotalElements());
    }

    private static Specification<Contrat> criteres(ContratFiltre f) {
        return (c, requete, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (f.texte() != null && !f.texte().isBlank()) {
                String motif = "%" + f.texte().trim().toLowerCase(Locale.ROOT) + "%";
                Join<Contrat, Client> client = c.join("client");
                Join<Client, Utilisateur> u = client.join("utilisateur");
                conditions.add(cb.or(cb.like(cb.lower(c.get("numero")), motif),
                        cb.like(cb.lower(client.get("numeroClient")), motif),
                        cb.like(cb.lower(cb.concat(cb.concat(u.get("prenom"), " "), u.get("nom"))), motif),
                        cb.like(cb.lower(cb.concat(cb.concat(u.get("nom"), " "), u.get("prenom"))), motif)));
            }
            if (f.typeId() != null) {
                conditions.add(cb.equal(c.get("typeAssurance").get("id"), f.typeId()));
            }
            if (f.statut() != null) {
                conditions.add(cb.equal(c.get("statut"), f.statut()));
            }
            if (f.debutDu() != null) {
                conditions.add(cb.greaterThanOrEqualTo(c.get("dateDebut"), f.debutDu()));
            }
            if (f.debutAu() != null) {
                conditions.add(cb.lessThanOrEqualTo(c.get("dateDebut"), f.debutAu()));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    /**
     * Fiche d'un contrat : client, utilisateur, type, garanties, agent et contrat d'origine chargés.
     *
     * @throws IntrouvableException si le contrat n'existe pas
     */
    @Transactional(readOnly = true)
    public Contrat trouver(Long id) {
        return contrats.findFiche(id).orElseThrow(() -> new IntrouvableException(CONTRAT_INTROUVABLE));
    }

    /**
     * Fiche d'un contrat pour son client, avec le type et les garanties chargés.
     *
     * @throws IntrouvableException si le contrat n'existe pas ou appartient à un autre client
     */
    @Transactional(readOnly = true)
    public Contrat trouverPourClient(Long id, Long clientId) {
        return contrats.findDetail(id)
                .filter(c -> c.getClient().getId().equals(clientId))
                .orElseThrow(() -> new IntrouvableException(CONTRAT_INTROUVABLE));
    }

    /** Contrat identifié par son numéro et son propriétaire, avec ses garanties chargées. */
    @Transactional(readOnly = true)
    public Optional<Contrat> trouverParNumeroPourClient(String numero, Long clientId) {
        return contrats.findByNumeroAndClientId(numero, clientId);
    }

    /** Identifiants des contrats du client qui remplissent les conditions du renouvellement. */
    @Transactional(readOnly = true)
    public Set<Long> contratsRenouvelables(Long clientId) {
        return contrats.findByClientIdOrderByDateCreationDescIdDesc(clientId).stream()
                .filter(this::estRenouvelable)
                .map(Contrat::getId)
                .collect(Collectors.toSet());
    }

    /** Échéances du contrat, par date. */
    @Transactional(readOnly = true)
    public List<Paiement> echeances(Long contratId) {
        return paiements.findByContratIdOrderByDateEcheance(contratId);
    }

    /** Contrat qui renouvelle celui-ci, s'il existe. */
    @Transactional(readOnly = true)
    public Optional<Contrat> renouvellement(Long contratId) {
        return contrats.findByContratOrigineId(contratId);
    }

    /** Contrats d'un client, du plus récent au plus ancien, avec leur type chargé. */
    @Transactional(readOnly = true)
    public List<Contrat> contratsDuClient(Long clientId) {
        return contrats.findByClientIdOrderByDateCreationDescIdDesc(clientId);
    }

    /**
     * Actions permises sur le contrat dans son état actuel, parmi {@code modifier}, {@code activer},
     * {@code refuser}, {@code suspendre}, {@code reactiver}, {@code resilier} et {@code renouveler}.
     * Les écrans ne proposent qu'elles ; chaque action revérifie ses règles à l'exécution.
     */
    @Transactional(readOnly = true)
    public List<String> actionsPossibles(Contrat c) {
        List<String> actions = new ArrayList<>();
        StatutContrat statut = c.getStatut();
        if (MODIFIABLES.contains(statut)) {
            actions.add("modifier");
        }
        if (EN_DEMANDE.contains(statut)) {
            actions.add("activer");
            actions.add("refuser");
        }
        if (SUSPENDABLES.contains(statut)) {
            actions.add("suspendre");
        }
        if (REACTIVABLES.contains(statut)) {
            actions.add("reactiver");
        }
        if (EN_COURS.contains(statut)) {
            actions.add("resilier");
        }
        if (estRenouvelable(c)) {
            actions.add("renouveler");
        }
        return actions;
    }

    private boolean estRenouvelable(Contrat c) {
        try {
            preparerRenouvellement(c);
            return true;
        } catch (RegleMetierException e) {
            return false;
        }
    }

    /**
     * Prime annuelle qu'aurait le contrat avec ce type et ces garanties ; rien n'est enregistré.
     * Pour un contrat existant dont ni le type ni les garanties ne changent, c'est sa prime figée.
     *
     * @param contratId contrat en cours de modification, ou {@code null} pour un nouveau contrat
     */
    @Transactional(readOnly = true)
    public BigDecimal estimerPrime(Long contratId, Long typeId, Set<Long> garantieIds) {
        Contrat c = contratId == null ? null : trouver(contratId);
        boolean memeType = c != null && c.getTypeAssurance().getId().equals(typeId);
        if (memeType && memesGaranties(c, garantieIds)) {
            return c.getPrime();
        }
        TypeAssurance type = types.findAvecGaranties(typeId)
                .filter(t -> memeType || t.isActif())
                .orElseThrow(() -> new RegleMetierException(TYPE_INDISPONIBLE));
        return calculerPrime(type, garantiesChoisies(garantieIds, type));
    }

    // --- Création et modification ---

    /**
     * Crée un contrat {@code EN_ATTENTE} avec un nouveau numéro {@code CTR-…} et sa prime figée
     * aux tarifs du jour.
     *
     * @param dateFin {@code null} pour la durée par défaut ({@code dateDebut + 1 an - 1 jour})
     * @param agentId agent qui crée le contrat, ou {@code null} pour une demande du client
     */
    @Transactional
    public Contrat creer(Long clientId, Long typeId, Set<Long> garantieIds, LocalDate dateDebut,
                         LocalDate dateFin, FrequencePaiement f, Long agentId) {
        Client client = clients.findById(clientId)
                .orElseThrow(() -> new RegleMetierException(CLIENT_INTROUVABLE));
        Utilisateur agent = agentId == null ? null : agentExistant(agentId);
        TypeAssurance type = typeActif(typeId);
        Set<Garantie> choisies = garantiesChoisies(garantieIds, type);
        LocalDate fin = finVerifiee(dateDebut, dateFin, f);
        Contrat c = nouveauContrat(client, type, choisies, dateDebut, fin, f);
        c.setAgent(agent);
        return contrats.save(c);
    }

    /**
     * Demande de souscription d'un client : contrat {@code EN_ATTENTE} sans agent, d'une durée d'un an,
     * qui ne peut pas commencer dans le passé.
     *
     * @param primeAffichee prime que le client a vue avant de confirmer, ou {@code null} ; elle est
     *                      seulement comparée à la prime calculée, qui est celle du contrat
     * @throws PrimeAConfirmerException si le client n'a pas vu la prime de cette demande
     */
    @Transactional
    public Contrat demander(Long clientId, Long typeId, Set<Long> garantieIds, LocalDate dateDebut,
                            FrequencePaiement f, BigDecimal primeAffichee) {
        verifierDebutDemande(dateDebut);
        // Même transaction : creer reprend le type et les garanties lus ici, donc la même prime.
        BigDecimal prime = estimerPrime(null, typeId, garantieIds);
        if (primeAffichee == null || primeAffichee.compareTo(prime) != 0) {
            throw new PrimeAConfirmerException(PRIME_A_CONFIRMER);
        }
        return creer(clientId, typeId, garantieIds, dateDebut, null, f, null);
    }

    /** La date de début d'une demande est obligatoire, à partir d'aujourd'hui et dans les bornes acceptées. */
    public void verifierDebutDemande(LocalDate dateDebut) {
        if (dateDebut == null) {
            throw new RegleMetierException(DATE_DEBUT_OBLIGATOIRE);
        }
        if (dateDebut.isBefore(aujourdhui())) {
            throw new RegleMetierException(DATE_DEBUT_PASSEE);
        }
        if (!dateDebutAcceptee(dateDebut)) {
            throw new RegleMetierException(DATE_DEBUT_INVALIDE);
        }
    }

    /**
     * Modifie un contrat : tout sauf le client tant qu'il est {@code EN_ATTENTE} ; les garanties
     * seulement s'il est {@code ACTIF} (type, dates et fréquence doivent alors être ceux du contrat,
     * ou {@code null}). La prime n'est recalculée que si le type ou les garanties changent ; les
     * échéances d'un contrat actif sont alors régénérées.
     *
     * @param dateFin {@code null} pour la durée par défaut
     */
    @Transactional
    public Contrat modifier(Long id, Long typeId, Set<Long> garantieIds, LocalDate dateDebut,
                            LocalDate dateFin, FrequencePaiement f) {
        Contrat c = charger(id);
        if (!MODIFIABLES.contains(c.getStatut())) {
            throw new RegleMetierException(NON_MODIFIABLE);
        }
        if (c.getStatut() == StatutContrat.ACTIF) {
            if (autreValeur(typeId, c.getTypeAssurance().getId()) || autreValeur(dateDebut, c.getDateDebut())
                    || autreValeur(dateFin, c.getDateFin()) || autreValeur(f, c.getFrequencePaiement())) {
                throw new RegleMetierException(SEULES_GARANTIES);
            }
            changerGaranties(c, garantieIds);
            return c;
        }
        LocalDate fin = finVerifiee(dateDebut, dateFin, f);
        if (Objects.equals(typeId, c.getTypeAssurance().getId())) {
            changerGaranties(c, garantieIds);
        } else {
            TypeAssurance type = typeActif(typeId);
            Set<Garantie> choisies = garantiesChoisies(garantieIds, type);
            c.setTypeAssurance(type);
            c.setGaranties(choisies);
            c.setPrime(calculerPrime(type, choisies));
        }
        c.setDateDebut(dateDebut);
        c.setDateFin(fin);
        c.setFrequencePaiement(f);
        return c;
    }

    /**
     * Change les garanties d'un contrat {@code EN_ATTENTE} ou {@code ACTIF} et recalcule sa prime
     * aux tarifs actuels. Sur un contrat actif, les échéances en attente sont régénérées ; les
     * échéances payées ne changent pas. Si les garanties demandées sont celles du contrat, rien ne
     * change : la prime reste figée, même après un changement de tarif ou la désactivation d'une garantie.
     */
    @Transactional
    public Contrat modifierGaranties(Long id, Set<Long> garantieIds) {
        Contrat c = charger(id);
        if (!MODIFIABLES.contains(c.getStatut())) {
            throw new RegleMetierException(NON_MODIFIABLE);
        }
        changerGaranties(c, garantieIds);
        return c;
    }

    private void changerGaranties(Contrat c, Set<Long> garantieIds) {
        if (memesGaranties(c, garantieIds)) {
            return;
        }
        TypeAssurance type = types.findAvecGaranties(c.getTypeAssurance().getId())
                .orElseThrow(() -> new RegleMetierException(TYPE_INDISPONIBLE));
        Set<Garantie> choisies = garantiesChoisies(garantieIds, type);
        c.setGaranties(choisies);
        c.setPrime(calculerPrime(type, choisies));
        if (c.getStatut() == StatutContrat.ACTIF) {
            regenererEcheances(c);
        }
    }

    // --- Transitions de statut ---

    /**
     * {@code EN_ATTENTE → ACTIF} : génère les échéances de paiement. L'agent qui valide devient
     * l'agent du contrat s'il n'en avait pas.
     */
    @Transactional
    public Contrat activer(Long id, Long agentId) {
        Contrat c = charger(id);
        changerStatut(c, EN_DEMANDE, StatutContrat.ACTIF);
        rattacherAgent(c, agentId);
        c.setMotifStatut(null);
        creerEcheances(c, datesEcheances(c), c.getPrime());
        return c;
    }

    /**
     * {@code EN_ATTENTE → RESILIE} : demande refusée, motif obligatoire. L'agent qui refuse devient
     * l'agent du contrat s'il n'en avait pas.
     */
    @Transactional
    public Contrat refuserDemande(Long id, Long agentId, String motif) {
        Contrat c = charger(id);
        changerStatut(c, EN_DEMANDE, StatutContrat.RESILIE, motif);
        rattacherAgent(c, agentId);
        return c;
    }

    /** {@code ACTIF → SUSPENDU}, motif obligatoire. */
    @Transactional
    public Contrat suspendre(Long id, String motif) {
        Contrat c = charger(id);
        changerStatut(c, SUSPENDABLES, StatutContrat.SUSPENDU, motif);
        return c;
    }

    /** {@code SUSPENDU → ACTIF} : le motif de suspension est effacé, les échéances ne changent pas. */
    @Transactional
    public Contrat reactiver(Long id) {
        Contrat c = charger(id);
        changerStatut(c, REACTIVABLES, StatutContrat.ACTIF);
        c.setMotifStatut(null);
        return c;
    }

    /** {@code ACTIF} ou {@code SUSPENDU → RESILIE}, motif obligatoire ; les échéances non payées passent {@code ANNULE}. */
    @Transactional
    public Contrat resilier(Long id, String motif) {
        Contrat c = charger(id);
        changerStatut(c, EN_COURS, StatutContrat.RESILIE, motif);
        for (Paiement p : paiements.findByContratIdOrderByDateEcheance(c.getId())) {
            if (p.getStatut() == StatutPaiement.EN_ATTENTE) {
                p.setStatut(StatutPaiement.ANNULE);
            }
        }
        return c;
    }

    /**
     * Passe en {@code EXPIRE} les contrats {@code ACTIF} ou {@code SUSPENDU} dont la date de fin est passée.
     *
     * @return le nombre de contrats expirés
     */
    @Transactional
    public int expirerContratsEchus() {
        List<Contrat> echus = contrats.findByStatutInAndDateFinBefore(EN_COURS, aujourdhui());
        for (Contrat c : echus) {
            changerStatut(c, EN_COURS, StatutContrat.EXPIRE);
        }
        return echus.size();
    }

    // --- Renouvellement ---

    /**
     * Crée un contrat {@code EN_ATTENTE} lié à l'ancien ({@code contratOrigine}) : même client, type,
     * fréquence et agent, garanties de l'ancien encore proposées pour le type, prime aux tarifs
     * actuels, pour un an à partir du lendemain de l'ancienne date de fin (d'aujourd'hui si
     * l'ancien est expiré). L'ancien contrat n'est pas modifié.
     *
     * @throws RegleMetierException si le contrat n'est ni {@code EXPIRE} ni {@code ACTIF} à 60 jours
     *                              au plus de sa fin, s'il a déjà été renouvelé, ou si son type ou
     *                              toutes ses garanties ne sont plus proposés
     */
    @Transactional
    public Contrat renouveler(Long id) {
        Contrat ancien = charger(id);
        Reprise reprise = preparerRenouvellement(ancien);
        LocalDate aujourdhui = aujourdhui();
        boolean expire = ancien.getStatut() == StatutContrat.EXPIRE;
        LocalDate debut = expire ? aujourdhui : ancien.getDateFin().plusDays(1);
        Contrat nouveau = nouveauContrat(ancien.getClient(), reprise.type(), reprise.garanties(), debut,
                finParDefaut(debut), ancien.getFrequencePaiement());
        nouveau.setAgent(ancien.getAgent());
        nouveau.setContratOrigine(ancien);
        return contrats.save(nouveau);
    }

    /** Type et garanties que reprendrait le renouvellement. */
    private record Reprise(TypeAssurance type, Set<Garantie> garanties) {
    }

    /** Toutes les conditions du renouvellement, vérifiées sans rien modifier. */
    private Reprise preparerRenouvellement(Contrat ancien) {
        boolean expire = ancien.getStatut() == StatutContrat.EXPIRE;
        boolean bientotEchu = ancien.getStatut() == StatutContrat.ACTIF
                && !ancien.getDateFin().isAfter(aujourdhui().plusDays(DELAI_RENOUVELLEMENT_JOURS));
        if (!expire && !bientotEchu) {
            throw new RegleMetierException(PAS_ENCORE_RENOUVELABLE);
        }
        if (contrats.existsByContratOrigineId(ancien.getId())) {
            throw new RegleMetierException(DEJA_RENOUVELE);
        }
        TypeAssurance type = typeActif(ancien.getTypeAssurance().getId());
        Set<Garantie> reprises = new HashSet<>();
        for (Garantie g : ancien.getGaranties()) {
            if (g.isActif() && type.getGarantiesDisponibles().contains(g)) {
                reprises.add(g);
            }
        }
        if (reprises.isEmpty()) {
            throw new RegleMetierException(AUCUNE_GARANTIE);
        }
        return new Reprise(type, reprises);
    }

    // --- Règles communes ---

    /** Contrat verrouillé jusqu'à la fin de la transaction : deux actions simultanées passent l'une après l'autre. */
    private Contrat charger(Long id) {
        return contrats.findPourModification(id)
                .orElseThrow(() -> new RegleMetierException(CONTRAT_INTROUVABLE));
    }

    private Utilisateur agentExistant(Long id) {
        return utilisateurs.findById(id).orElseThrow(() -> new RegleMetierException(AGENT_INTROUVABLE));
    }

    /** L'agent qui décide d'une demande devient l'agent du contrat, s'il n'en avait pas. */
    private void rattacherAgent(Contrat c, Long agentId) {
        if (c.getAgent() == null && agentId != null) {
            c.setAgent(agentExistant(agentId));
        }
    }

    /** Applique la transition si le statut actuel fait partie de ceux acceptés par l'action. */
    private static void changerStatut(Contrat c, Set<StatutContrat> depuis, StatutContrat vers) {
        verifierTransition(c, depuis, vers);
        c.setStatut(vers);
    }

    /** Transition qui exige un motif, enregistré sur le contrat ; rien n'est modifié s'il est refusé. */
    private static void changerStatut(Contrat c, Set<StatutContrat> depuis, StatutContrat vers, String motif) {
        verifierTransition(c, depuis, vers);
        String texte = motif == null ? "" : motif.strip();
        if (texte.isEmpty()) {
            throw new RegleMetierException(MOTIF_OBLIGATOIRE);
        }
        if (texte.length() > MOTIF_MAX) {
            throw new RegleMetierException(MOTIF_TROP_LONG);
        }
        c.setStatut(vers);
        c.setMotifStatut(texte);
    }

    private static void verifierTransition(Contrat c, Set<StatutContrat> depuis, StatutContrat vers) {
        if (!depuis.contains(c.getStatut())) {
            throw new RegleMetierException("Transition impossible : " + c.getStatut() + " → " + vers + ".");
        }
    }

    private TypeAssurance typeActif(Long id) {
        return types.findAvecGaranties(id)
                .filter(TypeAssurance::isActif)
                .orElseThrow(() -> new RegleMetierException(TYPE_INDISPONIBLE));
    }

    /** Vrai si une date de début saisie est dans les bornes acceptées (1900 à 2100). */
    public static boolean dateDebutAcceptee(LocalDate date) {
        return !date.isBefore(DATE_MIN) && !date.isAfter(DEBUT_MAX);
    }

    /** Vrai si une date de fin saisie est dans les bornes : un an de plus que pour le début. */
    public static boolean dateFinAcceptee(LocalDate date) {
        return !date.isBefore(DATE_MIN) && !date.isAfter(DEBUT_MAX.plusYears(1));
    }

    /**
     * Fréquence et date de début présentes, dates dans les bornes, date de fin après le début ;
     * renvoie la date de fin retenue.
     */
    private static LocalDate finVerifiee(LocalDate dateDebut, LocalDate dateFin, FrequencePaiement f) {
        if (f == null) {
            throw new RegleMetierException(FREQUENCE_OBLIGATOIRE);
        }
        if (dateDebut == null) {
            throw new RegleMetierException(DATE_DEBUT_OBLIGATOIRE);
        }
        if (!dateDebutAcceptee(dateDebut)) {
            throw new RegleMetierException(DATE_DEBUT_INVALIDE);
        }
        if (dateFin != null && !dateFinAcceptee(dateFin)) {
            throw new RegleMetierException(DATE_FIN_INVALIDE);
        }
        LocalDate fin = dateFin != null ? dateFin : finParDefaut(dateDebut);
        if (!fin.isAfter(dateDebut)) {
            throw new RegleMetierException(DATE_FIN_AVANT_DEBUT);
        }
        return fin;
    }

    private static boolean autreValeur(Object demandee, Object actuelle) {
        return demandee != null && !demandee.equals(actuelle);
    }

    private static boolean memesGaranties(Contrat c, Set<Long> ids) {
        return c.getGaranties().stream().map(Garantie::getId).collect(Collectors.toSet()).equals(ids);
    }

    /** Au moins une garantie ; chacune est active et fait partie des garanties disponibles du type. */
    private Set<Garantie> garantiesChoisies(Set<Long> ids, TypeAssurance type) {
        if (ids == null || ids.isEmpty()) {
            throw new RegleMetierException(AUCUNE_GARANTIE);
        }
        Set<Garantie> choisies = new HashSet<>();
        for (Long id : ids) {
            if (id == null) { // valeur vide dans la saisie
                throw new RegleMetierException(GARANTIE_INDISPONIBLE);
            }
            choisies.add(garanties.findById(id)
                    .filter(Garantie::isActif)
                    .filter(g -> type.getGarantiesDisponibles().contains(g))
                    .orElseThrow(() -> new RegleMetierException(GARANTIE_INDISPONIBLE)));
        }
        return choisies;
    }

    private Contrat nouveauContrat(Client client, TypeAssurance type, Set<Garantie> choisies,
                                   LocalDate dateDebut, LocalDate dateFin, FrequencePaiement f) {
        Contrat c = new Contrat();
        c.setNumero(numerotation.prochainNumeroContrat());
        c.setClient(client);
        c.setTypeAssurance(type);
        c.setGaranties(choisies);
        c.setDateDebut(dateDebut);
        c.setDateFin(dateFin);
        c.setPrime(calculerPrime(type, choisies));
        c.setFrequencePaiement(f);
        c.setStatut(StatutContrat.EN_ATTENTE);
        return c;
    }

    private static LocalDate finParDefaut(LocalDate dateDebut) {
        return dateDebut.plusYears(1).minusDays(1);
    }

    private LocalDate aujourdhui() {
        return LocalDate.now(horloge);
    }

    // --- Échéances ---

    /**
     * Dates des 12, 4 ou 1 échéance(s) : {@code dateDebut}, puis tous les 1, 3 ou 12 mois. Chaque date
     * est calculée depuis {@code dateDebut}, pour qu'un contrat commencé le 31 reste en fin de mois.
     */
    private static List<LocalDate> datesEcheances(Contrat c) {
        int nombre = c.getFrequencePaiement().echeancesParAn();
        List<LocalDate> dates = new ArrayList<>();
        for (int i = 0; i < nombre; i++) {
            dates.add(c.getDateDebut().plusMonths(i * (12L / nombre)));
        }
        return dates;
    }

    /**
     * Remplace les échéances en attente : le reste dû (prime - déjà payé) est réparti sur les dates du
     * contrat ni passées ni déjà payées. S'il n'en reste aucune, il est demandé à la première date non
     * payée à partir d'aujourd'hui.
     */
    private void regenererEcheances(Contrat c) {
        BigDecimal restant = c.getPrime();
        List<Paiement> enAttente = new ArrayList<>();
        Set<LocalDate> datesPayees = new HashSet<>();
        for (Paiement p : paiements.findByContratIdOrderByDateEcheance(c.getId())) {
            if (p.getStatut() == StatutPaiement.EN_ATTENTE) {
                enAttente.add(p);
            } else if (p.getStatut() == StatutPaiement.PAYE) {
                restant = restant.subtract(p.getMontant());
                datesPayees.add(p.getDateEcheance());
            }
        }
        paiements.deleteAll(enAttente);
        if (restant.signum() <= 0) {
            return;
        }
        LocalDate aujourdhui = aujourdhui();
        List<LocalDate> dates = datesEcheances(c).stream()
                .filter(d -> !d.isBefore(aujourdhui) && !datesPayees.contains(d))
                .toList();
        if (dates.isEmpty()) {
            LocalDate libre = aujourdhui;
            while (datesPayees.contains(libre)) {
                libre = libre.plusDays(1);
            }
            dates = List.of(libre);
        }
        creerEcheances(c, dates, restant);
    }

    /**
     * Crée une échéance {@code EN_ATTENTE} par date : montant / nombre au centime inférieur, le reste de
     * l'arrondi sur la dernière, pour que la somme soit exactement le montant. Une échéance à 0,00 €
     * (montant de quelques centimes) n'est pas créée : la table exige un montant positif.
     */
    private void creerEcheances(Contrat c, List<LocalDate> dates, BigDecimal montant) {
        int nombre = dates.size();
        BigDecimal part = montant.divide(BigDecimal.valueOf(nombre), 2, RoundingMode.DOWN);
        BigDecimal derniere = montant.subtract(part.multiply(BigDecimal.valueOf(nombre - 1L)));
        for (int i = 0; i < nombre; i++) {
            BigDecimal du = i == nombre - 1 ? derniere : part;
            if (du.signum() <= 0) {
                continue;
            }
            Paiement p = new Paiement();
            p.setReference(numerotation.prochaineReferencePaiement());
            p.setContrat(c);
            p.setMontant(du);
            p.setDateEcheance(dates.get(i));
            p.setStatut(StatutPaiement.EN_ATTENTE);
            paiements.save(p);
        }
    }
}
