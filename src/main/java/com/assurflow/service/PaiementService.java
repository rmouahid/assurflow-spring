package com.assurflow.service;

import com.assurflow.model.Client;
import com.assurflow.model.Contrat;
import com.assurflow.model.ModePaiement;
import com.assurflow.model.Paiement;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutPaiement;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.PaiementRepository;
import com.assurflow.util.Page;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Paiements : liste des échéances pour l'agent, résumé pour le client et enregistrement d'un
 * règlement (document de conception, section 7.5). Les paiements sont <em>enregistrés</em>, jamais
 * encaissés. Le retard est calculé ({@link Paiement#estEnRetardLe}), jamais stocké. La création des
 * échéances reste dans {@link ContratService}.
 */
@Service
public class PaiementService {

    public static final String ECHEANCE_INTROUVABLE = "Échéance introuvable.";
    public static final String DATE_INVALIDE = "Indiquez une date de paiement valide.";
    public static final String DATE_FUTURE = "La date de paiement ne peut pas être dans le futur.";
    public static final String MODE_OBLIGATOIRE = "Choisissez un mode de paiement.";
    public static final String PAS_EN_ATTENTE = "Cette échéance n'est pas en attente.";
    public static final String CONTRAT_NON_EN_COURS =
            "Le contrat de cette échéance n'est ni actif ni suspendu : le paiement ne peut pas être enregistré.";

    /** Contrats dont une échéance peut être réglée. */
    private static final Set<StatutContrat> EN_COURS = EnumSet.of(StatutContrat.ACTIF, StatutContrat.SUSPENDU);
    private static final Sort PLUS_RECENTES = Sort.by(Sort.Order.desc("dateEcheance"), Sort.Order.desc("id"));

    private final PaiementRepository paiements;
    private final Clock horloge;

    @Autowired
    public PaiementService(PaiementRepository paiements) {
        this(paiements, Clock.systemDefaultZone());
    }

    PaiementService(PaiementRepository paiements, Clock horloge) {
        this.paiements = paiements;
        this.horloge = horloge;
    }

    /** Critères de la liste de l'agent ; un critère {@code null} n'est pas appliqué. */
    public record Filtre(String texte, StatutPaiement statut, boolean enRetard) {
    }

    /**
     * Indicateurs et listes de la page « Mes paiements », pour le même périmètre d'échéances.
     * Accesseurs lus en JSP par {@code ${resume.totalPayeAnnee()}}, etc.
     */
    public record ResumeClient(BigDecimal totalPayeAnnee, BigDecimal montantEnAttente,
                               LocalDate prochaineEcheance, int nombreEnRetard,
                               List<Paiement> prochainesEcheances, List<Paiement> enRetard,
                               List<Paiement> payes, List<Paiement> historique) {
    }

    // --- Consultation ---

    /**
     * Échéances correspondant aux critères, de la plus récente à la plus ancienne, par pages de
     * {@link Page#TAILLE}, avec contrat, client et utilisateur chargés. Le texte cherche dans la
     * référence, le numéro du contrat, le numéro client, le nom et le prénom du client.
     */
    @Transactional(readOnly = true)
    public Page<Paiement> rechercher(Filtre filtre, int numero) {
        var resultat = paiements.findAll(criteres(filtre, aujourdhui()),
                PageRequest.of(numero, Page.TAILLE, PLUS_RECENTES));
        return new Page<>(resultat.getContent(), numero, Page.TAILLE, resultat.getTotalElements());
    }

    private static Specification<Paiement> criteres(Filtre f, LocalDate aujourdhui) {
        return (p, requete, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (f.texte() != null && !f.texte().isBlank()) {
                String motif = "%" + f.texte().trim().toLowerCase(Locale.ROOT) + "%";
                Join<Paiement, Contrat> contrat = p.join("contrat");
                Join<Contrat, Client> client = contrat.join("client");
                Join<Client, Utilisateur> u = client.join("utilisateur");
                conditions.add(cb.or(cb.like(cb.lower(p.get("reference")), motif),
                        cb.like(cb.lower(contrat.get("numero")), motif),
                        cb.like(cb.lower(client.get("numeroClient")), motif),
                        cb.like(cb.lower(cb.concat(cb.concat(u.get("prenom"), " "), u.get("nom"))), motif),
                        cb.like(cb.lower(cb.concat(cb.concat(u.get("nom"), " "), u.get("prenom"))), motif)));
            }
            if (f.statut() != null) {
                conditions.add(cb.equal(p.get("statut"), f.statut()));
            }
            if (f.enRetard()) {
                conditions.add(cb.equal(p.get("statut"), StatutPaiement.EN_ATTENTE));
                conditions.add(cb.lessThan(p.get("dateEcheance"), aujourdhui));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    /**
     * Résumé des échéances du client, limité au contrat {@code contratId} s'il est donné.
     *
     * @param clientId client connecté, pris dans la session et jamais dans la requête
     */
    @Transactional(readOnly = true)
    public ResumeClient resumeClient(Long clientId, Long contratId) {
        LocalDate aujourdhui = aujourdhui();
        List<Paiement> liste = paiements.findDuClient(clientId).stream()
                .filter(p -> contratId == null || contratId.equals(p.getContrat().getId()))
                .toList();

        BigDecimal totalPayeAnnee = BigDecimal.ZERO;
        BigDecimal montantEnAttente = BigDecimal.ZERO;
        List<Paiement> prochaines = new ArrayList<>();
        List<Paiement> enRetard = new ArrayList<>();
        List<Paiement> payes = new ArrayList<>();
        for (Paiement p : liste) {
            if (p.getStatut() == StatutPaiement.PAYE) {
                payes.add(p);
                if (p.getDatePaiement() != null && p.getDatePaiement().getYear() == aujourdhui.getYear()) {
                    totalPayeAnnee = totalPayeAnnee.add(p.getMontant());
                }
            } else if (p.getStatut() == StatutPaiement.EN_ATTENTE) {
                montantEnAttente = montantEnAttente.add(p.getMontant());
                (p.estEnRetardLe(aujourdhui) ? enRetard : prochaines).add(p);
            }
        }
        payes.sort(Comparator.comparing(Paiement::getDatePaiement, Comparator.nullsLast(Comparator.reverseOrder())));
        // la liste arrive par date d'échéance croissante
        LocalDate prochaine = prochaines.isEmpty() ? null : prochaines.getFirst().getDateEcheance();
        return new ResumeClient(totalPayeAnnee, montantEnAttente, prochaine, enRetard.size(),
                List.copyOf(prochaines), List.copyOf(enRetard), List.copyOf(payes), List.copyOf(liste.reversed()));
    }

    // --- Enregistrement ---

    /**
     * Enregistre la date et le mode d'un règlement : l'échéance passe {@code PAYE}.
     *
     * @throws RegleMetierException si la date manque ou est future, si le mode manque, si l'échéance
     *                              n'existe pas ou n'est plus {@code EN_ATTENTE}, ou si son contrat
     *                              n'est ni {@code ACTIF} ni {@code SUSPENDU}
     */
    @Transactional
    public Paiement enregistrer(Long paiementId, LocalDate datePaiement, ModePaiement mode) {
        if (paiementId == null || paiementId <= 0) {
            throw new RegleMetierException(ECHEANCE_INTROUVABLE);
        }
        if (datePaiement == null) {
            throw new RegleMetierException(DATE_INVALIDE);
        }
        if (datePaiement.isAfter(aujourdhui())) {
            throw new RegleMetierException(DATE_FUTURE);
        }
        if (mode == null) {
            throw new RegleMetierException(MODE_OBLIGATOIRE);
        }
        // échéance verrouillée : deux enregistrements simultanés passent l'un après l'autre
        Paiement p = paiements.findPourEnregistrement(paiementId)
                .orElseThrow(() -> new RegleMetierException(ECHEANCE_INTROUVABLE));
        if (p.getStatut() != StatutPaiement.EN_ATTENTE) {
            throw new RegleMetierException(PAS_EN_ATTENTE);
        }
        if (!EN_COURS.contains(p.getContrat().getStatut())) {
            throw new RegleMetierException(CONTRAT_NON_EN_COURS);
        }
        p.setDatePaiement(datePaiement);
        p.setModePaiement(mode);
        p.setStatut(StatutPaiement.PAYE);
        return p;
    }

    private LocalDate aujourdhui() {
        return LocalDate.now(horloge);
    }
}
