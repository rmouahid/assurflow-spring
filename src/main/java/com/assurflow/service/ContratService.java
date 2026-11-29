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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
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
    public static final String DATE_FIN_AVANT_DEBUT = "La date de fin doit être après la date de début.";
    public static final String MOTIF_OBLIGATOIRE = "Le motif est obligatoire.";
    public static final String MOTIF_TROP_LONG = "Le motif ne doit pas dépasser 500 caractères.";
    public static final String NON_MODIFIABLE = "Ce contrat ne peut plus être modifié.";
    public static final String DEJA_RENOUVELE = "Ce contrat a déjà été renouvelé.";
    public static final String PAS_ENCORE_RENOUVELABLE = "Ce contrat ne peut pas encore être renouvelé.";

    /** Un contrat actif devient renouvelable à 60 jours de sa date de fin. */
    public static final int DELAI_RENOUVELLEMENT_JOURS = 60;

    private static final int MOTIF_MAX = 500;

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
        Utilisateur agent = agentId == null ? null : utilisateurs.findById(agentId)
                .orElseThrow(() -> new RegleMetierException(AGENT_INTROUVABLE));
        TypeAssurance type = types.findAvecGaranties(typeId)
                .filter(TypeAssurance::isActif)
                .orElseThrow(() -> new RegleMetierException(TYPE_INDISPONIBLE));
        Set<Garantie> choisies = garantiesChoisies(garantieIds, type);
        if (f == null) {
            throw new RegleMetierException(FREQUENCE_OBLIGATOIRE);
        }
        if (dateDebut == null) {
            throw new RegleMetierException(DATE_DEBUT_OBLIGATOIRE);
        }
        LocalDate fin = dateFin != null ? dateFin : finParDefaut(dateDebut);
        if (!fin.isAfter(dateDebut)) {
            throw new RegleMetierException(DATE_FIN_AVANT_DEBUT);
        }
        Contrat c = nouveauContrat(client, type, choisies, dateDebut, fin, f);
        c.setAgent(agent);
        return contrats.save(c);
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
        if (c.getStatut() != StatutContrat.EN_ATTENTE && c.getStatut() != StatutContrat.ACTIF) {
            throw new RegleMetierException(NON_MODIFIABLE);
        }
        if (c.getGaranties().stream().map(Garantie::getId).collect(Collectors.toSet()).equals(garantieIds)) {
            return c;
        }
        TypeAssurance type = types.findAvecGaranties(c.getTypeAssurance().getId())
                .orElseThrow(() -> new RegleMetierException(TYPE_INDISPONIBLE));
        Set<Garantie> choisies = garantiesChoisies(garantieIds, type);
        c.setGaranties(choisies);
        c.setPrime(calculerPrime(type, choisies));
        if (c.getStatut() == StatutContrat.ACTIF) {
            regenererEcheances(c);
        }
        return c;
    }

    // --- Transitions de statut ---

    /** {@code EN_ATTENTE → ACTIF} : génère les échéances de paiement. */
    @Transactional
    public Contrat activer(Long id) {
        Contrat c = charger(id);
        changerStatut(c, EnumSet.of(StatutContrat.EN_ATTENTE), StatutContrat.ACTIF);
        c.setMotifStatut(null);
        creerEcheances(c, datesEcheances(c), c.getPrime());
        return c;
    }

    /** {@code EN_ATTENTE → RESILIE} : demande refusée, motif obligatoire. */
    @Transactional
    public Contrat refuserDemande(Long id, String motif) {
        Contrat c = charger(id);
        changerStatut(c, EnumSet.of(StatutContrat.EN_ATTENTE), StatutContrat.RESILIE, motif);
        return c;
    }

    /** {@code ACTIF → SUSPENDU}, motif obligatoire. */
    @Transactional
    public Contrat suspendre(Long id, String motif) {
        Contrat c = charger(id);
        changerStatut(c, EnumSet.of(StatutContrat.ACTIF), StatutContrat.SUSPENDU, motif);
        return c;
    }

    /** {@code SUSPENDU → ACTIF} : le motif de suspension est effacé, les échéances ne changent pas. */
    @Transactional
    public Contrat reactiver(Long id) {
        Contrat c = charger(id);
        changerStatut(c, EnumSet.of(StatutContrat.SUSPENDU), StatutContrat.ACTIF);
        c.setMotifStatut(null);
        return c;
    }

    /** {@code ACTIF} ou {@code SUSPENDU → RESILIE}, motif obligatoire ; les échéances non payées passent {@code ANNULE}. */
    @Transactional
    public Contrat resilier(Long id, String motif) {
        Contrat c = charger(id);
        changerStatut(c, EnumSet.of(StatutContrat.ACTIF, StatutContrat.SUSPENDU), StatutContrat.RESILIE, motif);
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
        Set<StatutContrat> enCours = EnumSet.of(StatutContrat.ACTIF, StatutContrat.SUSPENDU);
        List<Contrat> echus = contrats.findByStatutInAndDateFinBefore(enCours, aujourdhui());
        for (Contrat c : echus) {
            changerStatut(c, enCours, StatutContrat.EXPIRE);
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
        LocalDate aujourdhui = aujourdhui();
        boolean expire = ancien.getStatut() == StatutContrat.EXPIRE;
        boolean bientotEchu = ancien.getStatut() == StatutContrat.ACTIF
                && !ancien.getDateFin().isAfter(aujourdhui.plusDays(DELAI_RENOUVELLEMENT_JOURS));
        if (!expire && !bientotEchu) {
            throw new RegleMetierException(PAS_ENCORE_RENOUVELABLE);
        }
        if (contrats.existsByContratOrigineId(ancien.getId())) {
            throw new RegleMetierException(DEJA_RENOUVELE);
        }
        TypeAssurance type = types.findAvecGaranties(ancien.getTypeAssurance().getId())
                .filter(TypeAssurance::isActif)
                .orElseThrow(() -> new RegleMetierException(TYPE_INDISPONIBLE));
        Set<Garantie> reprises = new HashSet<>();
        for (Garantie g : ancien.getGaranties()) {
            if (g.isActif() && type.getGarantiesDisponibles().contains(g)) {
                reprises.add(g);
            }
        }
        if (reprises.isEmpty()) {
            throw new RegleMetierException(AUCUNE_GARANTIE);
        }
        LocalDate debut = expire ? aujourdhui : ancien.getDateFin().plusDays(1);
        Contrat nouveau = nouveauContrat(ancien.getClient(), type, reprises, debut, finParDefaut(debut),
                ancien.getFrequencePaiement());
        nouveau.setAgent(ancien.getAgent());
        nouveau.setContratOrigine(ancien);
        return contrats.save(nouveau);
    }

    // --- Règles communes ---

    /** Contrat verrouillé jusqu'à la fin de la transaction : deux actions simultanées passent l'une après l'autre. */
    private Contrat charger(Long id) {
        return contrats.findPourModification(id)
                .orElseThrow(() -> new RegleMetierException(CONTRAT_INTROUVABLE));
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

    /** Au moins une garantie ; chacune est active et fait partie des garanties disponibles du type. */
    private Set<Garantie> garantiesChoisies(Set<Long> ids, TypeAssurance type) {
        if (ids == null || ids.isEmpty()) {
            throw new RegleMetierException(AUCUNE_GARANTIE);
        }
        Set<Garantie> choisies = new HashSet<>();
        for (Long id : ids) {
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
