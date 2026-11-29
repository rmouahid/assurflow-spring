package com.assurflow.service;

import com.assurflow.model.CommentaireSinistre;
import com.assurflow.model.Contrat;
import com.assurflow.model.Garantie;
import com.assurflow.model.HistoriqueStatutSinistre;
import com.assurflow.model.PieceRequise;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.CommentaireSinistreRepository;
import com.assurflow.repository.ContratRepository;
import com.assurflow.repository.HistoriqueStatutSinistreRepository;
import com.assurflow.repository.PieceRequiseRepository;
import com.assurflow.repository.SinistreRepository;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.util.Montants;
import com.assurflow.util.Page;
import com.assurflow.web.form.SinistreForm;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sinistres : déclaration par le client, transitions de statut, historique et commentaires
 * (document de conception, section 7.4). Ces règles ne sont écrites qu'ici ; les écrans ne font
 * qu'appeler ce service. Chaque règle non respectée lève une {@link RegleMetierException} et rien
 * n'est alors modifié.
 */
@Service
public class SinistreService {

    public static final String CONTRAT_INTROUVABLE = ContratService.CONTRAT_INTROUVABLE;
    public static final String SINISTRE_INTROUVABLE = "Sinistre introuvable.";
    public static final String AGENT_INTROUVABLE = ContratService.AGENT_INTROUVABLE;
    public static final String AUTEUR_INTROUVABLE = "Auteur introuvable.";
    public static final String CONTRAT_NON_ACTIF = "Un sinistre ne peut être déclaré que sur un contrat actif.";
    public static final String GARANTIE_HORS_CONTRAT = "Cette garantie ne fait pas partie du contrat.";
    public static final String TYPE_OBLIGATOIRE = "Choisissez un type de sinistre.";
    public static final String DATE_HORS_PERIODE =
            "La date du sinistre doit être comprise dans la période du contrat.";
    public static final String MONTANT_ESTIME_INVALIDE = "Le montant estimé doit être positif.";
    public static final String DESCRIPTION_TROP_COURTE = "Décrivez le sinistre en 20 caractères au moins.";
    public static final String DESCRIPTION_TROP_LONGUE = "La description ne doit pas dépasser 2000 caractères.";
    public static final String MOTIF_OBLIGATOIRE = "Le motif du refus est obligatoire.";
    public static final String MOTIF_TROP_LONG = ContratService.MOTIF_TROP_LONG;
    public static final String INDEMNISATION_INVALIDE =
            "Le montant de l'indemnisation doit être positif.";
    public static final String COMMENTAIRE_VIDE = "Le commentaire ne peut pas être vide.";
    public static final String COMMENTAIRE_TROP_LONG = "Le commentaire ne doit pas dépasser 2000 caractères.";

    private static final int DESCRIPTION_MIN = 20;
    private static final int TEXTE_MAX = 2000;
    private static final int MOTIF_MAX = 500;

    private final SinistreRepository sinistres;
    private final ContratRepository contrats;
    private final HistoriqueStatutSinistreRepository historique;
    private final CommentaireSinistreRepository commentaires;
    private final PieceRequiseRepository pieces;
    private final UtilisateurRepository utilisateurs;
    private final NumerotationService numerotation;
    private final Clock horloge;

    @Autowired
    public SinistreService(SinistreRepository sinistres, ContratRepository contrats,
                           HistoriqueStatutSinistreRepository historique, CommentaireSinistreRepository commentaires,
                           PieceRequiseRepository pieces, UtilisateurRepository utilisateurs,
                           NumerotationService numerotation) {
        this(sinistres, contrats, historique, commentaires, pieces, utilisateurs, numerotation,
                Clock.systemDefaultZone());
    }

    SinistreService(SinistreRepository sinistres, ContratRepository contrats,
                    HistoriqueStatutSinistreRepository historique, CommentaireSinistreRepository commentaires,
                    PieceRequiseRepository pieces, UtilisateurRepository utilisateurs,
                    NumerotationService numerotation, Clock horloge) {
        this.sinistres = sinistres;
        this.contrats = contrats;
        this.historique = historique;
        this.commentaires = commentaires;
        this.pieces = pieces;
        this.utilisateurs = utilisateurs;
        this.numerotation = numerotation;
        this.horloge = horloge;
    }

    // --- Déclaration ---

    /**
     * Déclare un sinistre : statut {@code DECLARE}, nouveau numéro {@code SIN-…} et première ligne
     * d'historique (aucun statut → {@code DECLARE}), au nom du client.
     *
     * @param clientId client connecté, pris dans la session et jamais dans la requête
     * @throws IntrouvableException si le contrat n'existe pas ou appartient à un autre client
     * @throws RegleMetierException si le contrat n'est pas actif, si la garantie n'en fait pas partie,
     *                              si la date de survenance est future ou hors de la période du contrat,
     *                              ou si le type, le montant estimé ou la description sont invalides
     */
    @Transactional
    public Sinistre declarer(Long clientId, SinistreForm form) {
        // contrat verrouillé : ni suspension ni retrait de garantie pendant la déclaration ;
        // celui d'un autre client est traité exactement comme un contrat inexistant
        Contrat contrat = contrats.findPourModification(form.getContrat())
                .filter(c -> c.getClient().getId().equals(clientId))
                .orElseThrow(() -> new IntrouvableException(CONTRAT_INTROUVABLE));
        if (contrat.getStatut() != StatutContrat.ACTIF) {
            throw new RegleMetierException(CONTRAT_NON_ACTIF);
        }
        Garantie garantie = contrat.getGaranties().stream()
                .filter(g -> g.getId().equals(form.getGarantie()))
                .findFirst()
                .orElseThrow(() -> new RegleMetierException(GARANTIE_HORS_CONTRAT));
        if (form.getType() == null) {
            throw new RegleMetierException(TYPE_OBLIGATOIRE);
        }
        LocalDate date = form.getDateSurvenance();
        if (date == null || date.isBefore(contrat.getDateDebut()) || date.isAfter(contrat.getDateFin())
                || date.isAfter(LocalDate.now(horloge))) {
            throw new RegleMetierException(DATE_HORS_PERIODE);
        }
        BigDecimal montantEstime = Montants.lire(form.getMontantEstime());
        if (montantEstime == null || montantEstime.signum() <= 0) {
            throw new RegleMetierException(MONTANT_ESTIME_INVALIDE);
        }
        String description = nettoyer(form.getDescription());
        if (description.length() < DESCRIPTION_MIN) {
            throw new RegleMetierException(DESCRIPTION_TROP_COURTE);
        }
        if (description.length() > TEXTE_MAX) {
            throw new RegleMetierException(DESCRIPTION_TROP_LONGUE);
        }

        LocalDateTime maintenant = LocalDateTime.now(horloge);
        Sinistre s = new Sinistre();
        s.setNumero(numerotation.prochainNumeroSinistre());
        s.setContrat(contrat);
        s.setGarantie(garantie);
        s.setTypeSinistre(form.getType());
        s.setDateSurvenance(date);
        s.setDateDeclaration(maintenant);
        s.setMontantEstime(montantEstime);
        s.setDescription(description);
        s.setStatut(StatutSinistre.DECLARE);
        sinistres.save(s);
        tracer(s, null, contrat.getClient().getUtilisateur(), null);
        return s;
    }

    // --- Transitions de statut ---

    /** {@code DECLARE → EN_ANALYSE} : l'agent prend le dossier et devient l'agent traitant. */
    @Transactional
    public Sinistre prendreEnCharge(Long id, Long agentId) {
        Sinistre s = charger(id);
        verifierTransition(s, StatutSinistre.DECLARE, StatutSinistre.EN_ANALYSE);
        Utilisateur agent = utilisateur(agentId, AGENT_INTROUVABLE);
        s.setAgentTraitant(agent);
        return passerA(s, StatutSinistre.EN_ANALYSE, agent, null);
    }

    /** {@code EN_ANALYSE → ACCEPTE} ; la date de décision est notée. */
    @Transactional
    public Sinistre accepter(Long id, Long agentId) {
        Sinistre s = charger(id);
        verifierTransition(s, StatutSinistre.EN_ANALYSE, StatutSinistre.ACCEPTE);
        Utilisateur agent = utilisateur(agentId, AGENT_INTROUVABLE);
        s.setDateDecision(LocalDateTime.now(horloge));
        return passerA(s, StatutSinistre.ACCEPTE, agent, null);
    }

    /**
     * {@code EN_ANALYSE → REFUSE} : le motif, obligatoire et visible du client, est enregistré sur le
     * sinistre et dans l'historique ; la date de décision est notée.
     */
    @Transactional
    public Sinistre refuser(Long id, Long agentId, String motif) {
        Sinistre s = charger(id);
        verifierTransition(s, StatutSinistre.EN_ANALYSE, StatutSinistre.REFUSE);
        String texte = nettoyer(motif);
        if (texte.isEmpty()) {
            throw new RegleMetierException(MOTIF_OBLIGATOIRE);
        }
        if (texte.length() > MOTIF_MAX) {
            throw new RegleMetierException(MOTIF_TROP_LONG);
        }
        Utilisateur agent = utilisateur(agentId, AGENT_INTROUVABLE);
        s.setMotifRefus(texte);
        s.setDateDecision(LocalDateTime.now(horloge));
        return passerA(s, StatutSinistre.REFUSE, agent, texte);
    }

    /**
     * {@code ACCEPTE → INDEMNISE} : 0 &lt; montant ≤ plafond − franchise de la garantie, aux valeurs
     * actuelles du catalogue. La date de décision reste celle de l'acceptation.
     */
    @Transactional
    public Sinistre indemniser(Long id, Long agentId, BigDecimal montant) {
        Sinistre s = charger(id);
        verifierTransition(s, StatutSinistre.ACCEPTE, StatutSinistre.INDEMNISE);
        // au-delà de deux décimales, la base arrondirait (0,001 € deviendrait 0)
        if (montant == null || montant.signum() <= 0 || montant.stripTrailingZeros().scale() > 2) {
            throw new RegleMetierException(INDEMNISATION_INVALIDE);
        }
        Garantie g = s.getGarantie();
        BigDecimal maximum = g.getPlafond().subtract(g.getFranchise());
        if (montant.compareTo(maximum) > 0) {
            throw new RegleMetierException("Le montant dépasse le plafond de la garantie moins la franchise ("
                    + euros(maximum) + ").");
        }
        Utilisateur agent = utilisateur(agentId, AGENT_INTROUVABLE);
        BigDecimal verse = montant.setScale(2);
        s.setMontantIndemnisation(verse);
        return passerA(s, StatutSinistre.INDEMNISE, agent, euros(verse));
    }

    /** Actions de traitement à afficher pour le statut courant. */
    public Set<String> actionsPossibles(Sinistre sinistre) {
        return switch (sinistre.getStatut()) {
            case DECLARE -> Set.of("prendre");
            case EN_ANALYSE -> Set.of("accepter", "refuser");
            case ACCEPTE -> Set.of("indemniser");
            case REFUSE, INDEMNISE -> Set.of();
        };
    }

    // --- Commentaires et consultation ---

    /** Recherche agent : dossiers déclarés en tête, puis du plus récent au plus ancien. */
    @Transactional(readOnly = true)
    public Page<Sinistre> rechercher(String texte, StatutSinistre statut, TypeSinistre type, Long agentId,
                                    int numero) {
        String motif = texte == null || texte.isBlank() ? null : "%" + texte.trim().toLowerCase(Locale.ROOT) + "%";
        var resultat = sinistres.rechercher(motif, statut, type, agentId, PageRequest.of(numero, Page.TAILLE));
        return new Page<>(resultat.getContent(), numero, Page.TAILLE, resultat.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Sinistre trouverPourAgent(Long id) {
        return sinistres.findDetail(id).orElseThrow(() -> new IntrouvableException(SINISTRE_INTROUVABLE));
    }

    @Transactional(readOnly = true)
    public List<CommentaireSinistre> commentairesPourAgent(Long id) {
        return commentaires.findBySinistreIdOrderByDateCreationAscIdAsc(id);
    }

    /**
     * Ajoute un commentaire, quel que soit le statut du sinistre ; il n'est montré au client que si
     * {@code visibleClient} est vrai.
     */
    @Transactional
    public CommentaireSinistre commenter(Long id, Long auteurId, String contenu, boolean visibleClient) {
        Sinistre s = charger(id);
        String texte = nettoyer(contenu);
        if (texte.isEmpty()) {
            throw new RegleMetierException(COMMENTAIRE_VIDE);
        }
        if (texte.length() > TEXTE_MAX) {
            throw new RegleMetierException(COMMENTAIRE_TROP_LONG);
        }
        CommentaireSinistre c = new CommentaireSinistre();
        c.setSinistre(s);
        c.setAuteur(utilisateur(auteurId, AUTEUR_INTROUVABLE));
        c.setContenu(texte);
        c.setVisibleClient(visibleClient);
        c.setDateCreation(LocalDateTime.now(horloge));
        return commentaires.save(c);
    }

    /** Sinistres d'un contrat, du plus récent au plus ancien, avec leur garantie et leurs pièces chargées. */
    @Transactional(readOnly = true)
    public List<Sinistre> sinistresDuContrat(Long contratId) {
        return sinistres.findByContratIdOrderByDateDeclarationDesc(contratId);
    }

    /** Documents à fournir pour un type de sinistre, à afficher au moment de la déclaration. */
    @Transactional(readOnly = true)
    public List<PieceRequise> piecesRequises(TypeSinistre type) {
        return pieces.findByTypeSinistre(type).stream()
                .sorted(Comparator.comparing(PieceRequise::getId)).toList();
    }

    /**
     * Sinistre du client, avec son contrat, sa garantie et ses pièces chargés.
     *
     * @param clientId client connecté, pris dans la session et jamais dans la requête
     * @throws IntrouvableException si le sinistre n'existe pas ou appartient à un autre client
     */
    @Transactional(readOnly = true)
    public Sinistre trouverPourClient(Long id, Long clientId) {
        return sinistres.findDetail(id)
                .filter(s -> s.getContrat().getClient().getId().equals(clientId))
                .orElseThrow(() -> new IntrouvableException(SINISTRE_INTROUVABLE));
    }

    @Transactional(readOnly = true)
    public List<Sinistre> sinistresDuClient(Long clientId) {
        return sinistres.findByContratClientIdOrderByDateDeclarationDescIdDesc(clientId);
    }

    @Transactional(readOnly = true)
    public List<HistoriqueStatutSinistre> historique(Long id) {
        return historique.findBySinistreIdOrderByDateChangementAscIdAsc(id);
    }

    @Transactional(readOnly = true)
    public List<CommentaireSinistre> commentairesVisibles(Long id) {
        return commentaires.findBySinistreIdAndVisibleClientTrueOrderByDateCreationAscIdAsc(id);
    }

    // --- Règles communes ---

    /** Sinistre verrouillé jusqu'à la fin de la transaction : deux actions simultanées passent l'une après l'autre. */
    private Sinistre charger(Long id) {
        return sinistres.findPourModification(id)
                .orElseThrow(() -> new IntrouvableException(SINISTRE_INTROUVABLE));
    }

    private Utilisateur utilisateur(Long id, String introuvable) {
        return Optional.ofNullable(id).flatMap(utilisateurs::findById)
                .orElseThrow(() -> new RegleMetierException(introuvable));
    }

    private static void verifierTransition(Sinistre s, StatutSinistre depuis, StatutSinistre vers) {
        if (s.getStatut() != depuis) {
            throw new RegleMetierException("Transition impossible : " + s.getStatut() + " → " + vers + ".");
        }
    }

    /** Applique un statut déjà vérifié et ajoute la ligne d'historique. */
    private Sinistre passerA(Sinistre s, StatutSinistre nouveau, Utilisateur auteur, String commentaire) {
        StatutSinistre ancien = s.getStatut();
        s.setStatut(nouveau);
        tracer(s, ancien, auteur, commentaire);
        return s;
    }

    /** Enregistre le passage de {@code ancien} au statut actuel du sinistre. */
    private void tracer(Sinistre s, StatutSinistre ancien, Utilisateur auteur, String commentaire) {
        HistoriqueStatutSinistre ligne = new HistoriqueStatutSinistre();
        ligne.setSinistre(s);
        ligne.setAncienStatut(ancien);
        ligne.setNouveauStatut(s.getStatut());
        ligne.setAuteur(auteur);
        ligne.setDateChangement(LocalDateTime.now(horloge));
        ligne.setCommentaire(commentaire);
        historique.save(ligne);
    }

    private static String euros(BigDecimal montant) {
        return montant.setScale(2).toPlainString().replace('.', ',') + " €";
    }

    private static String nettoyer(String texte) {
        return texte == null ? "" : texte.strip();
    }
}
