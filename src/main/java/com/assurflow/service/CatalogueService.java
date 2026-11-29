package com.assurflow.service;

import com.assurflow.model.Garantie;
import com.assurflow.model.TypeAssurance;
import com.assurflow.repository.ContratRepository;
import com.assurflow.repository.GarantieRepository;
import com.assurflow.repository.TypeAssuranceRepository;
import com.assurflow.service.dto.TypeAssuranceLigne;
import com.assurflow.util.Montants;
import com.assurflow.web.form.GarantieForm;
import com.assurflow.web.form.TypeAssuranceForm;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Catalogue : types d'assurance (admin) et garanties (agent). Un type n'est jamais supprimé,
 * seulement désactivé. Une garantie utilisée par un contrat est désactivée au lieu d'être supprimée,
 * pour rester affichée sur les contrats existants ; retirée d'un type, elle reste sur ses contrats.
 */
@Service
public class CatalogueService {

    public static final String CODE_EXISTANT = "Ce code existe déjà.";
    public static final String TYPE_INTROUVABLE = "Ce type d'assurance n'existe pas.";
    public static final String GARANTIE_INTROUVABLE = "Cette garantie n'existe pas.";
    public static final String GARANTIE_INVALIDE = "Choisissez uniquement des garanties actives.";

    /** Ce qu'a fait {@link #supprimerOuDesactiverGarantie}. */
    public enum Suppression { SUPPRIMEE, DESACTIVEE }

    private static final int CODE_MAX = 30;

    private final TypeAssuranceRepository types;
    private final GarantieRepository garanties;
    private final ContratRepository contrats;

    public CatalogueService(TypeAssuranceRepository types, GarantieRepository garanties, ContratRepository contrats) {
        this.types = types;
        this.garanties = garanties;
        this.contrats = contrats;
    }

    // --- Types d'assurance ---

    /** Types triés par nom, avec leurs garanties et leur nombre de contrats. */
    @Transactional(readOnly = true)
    public List<TypeAssuranceLigne> listerTypes() {
        Map<Long, Long> parType = new HashMap<>();
        for (Object[] ligne : contrats.compterParType()) {
            parType.put((Long) ligne[0], (Long) ligne[1]);
        }
        return types.findAllAvecGaranties().stream()
                .map(t -> new TypeAssuranceLigne(t, parType.getOrDefault(t.getId(), 0L)))
                .toList();
    }

    /** Tous les types, actifs ou non, triés par nom : filtre de recherche des contrats. */
    @Transactional(readOnly = true)
    public List<TypeAssurance> tousLesTypes() {
        return types.findAllAvecGaranties();
    }

    /** Types actifs, triés par nom : proposés pour un nouveau contrat. */
    @Transactional(readOnly = true)
    public List<TypeAssurance> typesProposes() {
        return types.findByActifTrueOrderByNom();
    }

    /** Type avec ses garanties disponibles chargées. */
    @Transactional(readOnly = true)
    public TypeAssurance trouverType(Long id) {
        return types.findAvecGaranties(id).orElseThrow(() -> new RegleMetierException(TYPE_INTROUVABLE));
    }

    /** Garanties actives, proposées dans le formulaire d'un type. */
    @Transactional(readOnly = true)
    public List<Garantie> garantiesProposees() {
        return garanties.findByActifTrueOrderByNom();
    }

    /** Crée un type ; sans code saisi, le code est généré depuis le nom. */
    @Transactional
    public TypeAssurance creerType(TypeAssuranceForm f) {
        TypeAssurance t = new TypeAssurance();
        t.setCode(codeAttribue(f.getCode(), f.getNom(), types::existsByCode));
        remplir(t, f);
        return types.save(t);
    }

    /** Modifie un type ; son code ne change jamais. */
    @Transactional
    public TypeAssurance modifierType(Long id, TypeAssuranceForm f) {
        TypeAssurance t = types.findById(id).orElseThrow(() -> new RegleMetierException(TYPE_INTROUVABLE));
        remplir(t, f);
        return t;
    }

    /** Active ou désactive un type ; désactivé, il n'est plus proposé à la souscription. */
    @Transactional
    public TypeAssurance changerEtatType(Long id, boolean actif) {
        TypeAssurance t = types.findById(id).orElseThrow(() -> new RegleMetierException(TYPE_INTROUVABLE));
        t.setActif(actif);
        return t;
    }

    private void remplir(TypeAssurance t, TypeAssuranceForm f) {
        Set<Garantie> choisies = new HashSet<>();
        for (Long id : f.getGarantieIds()) {
            choisies.add(garanties.findById(id).filter(Garantie::isActif)
                    .orElseThrow(() -> new RegleMetierException(GARANTIE_INVALIDE)));
        }
        t.setNom(f.getNom().trim());
        t.setDescription(f.getDescription() == null ? "" : f.getDescription().trim());
        t.setPrixBase(Montants.lire(f.getPrixBase()));
        t.setGarantiesDisponibles(choisies);
    }

    // --- Garanties ---

    /** Toutes les garanties, actives ou non, triées par nom. */
    @Transactional(readOnly = true)
    public List<Garantie> listerGaranties() {
        return garanties.findAll().stream()
                .sorted(Comparator.comparing(Garantie::getNom, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional(readOnly = true)
    public Garantie trouverGarantie(Long id) {
        return garanties.findById(id).orElseThrow(() -> new RegleMetierException(GARANTIE_INTROUVABLE));
    }

    /** Crée une garantie ; sans code saisi, le code est généré depuis le nom. */
    @Transactional
    public Garantie creerGarantie(GarantieForm f) {
        Garantie g = new Garantie();
        g.setCode(codeAttribue(f.getCode(), f.getNom(), garanties::existsByCode));
        remplir(g, f);
        return garanties.save(g);
    }

    /** Modifie une garantie ; son code ne change jamais. */
    @Transactional
    public Garantie modifierGarantie(Long id, GarantieForm f) {
        Garantie g = trouverGarantie(id);
        remplir(g, f);
        return g;
    }

    /** Supprime la garantie, ou la désactive si un contrat la porte. */
    @Transactional
    public Suppression supprimerOuDesactiverGarantie(Long id) {
        Garantie g = trouverGarantie(id);
        if (garanties.isUtilisee(id)) {
            g.setActif(false);
            return Suppression.DESACTIVEE;
        }
        garanties.retirerDesTypes(id);
        garanties.delete(g);
        return Suppression.SUPPRIMEE;
    }

    @Transactional
    public Garantie reactiverGarantie(Long id) {
        Garantie g = trouverGarantie(id);
        g.setActif(true);
        return g;
    }

    private static void remplir(Garantie g, GarantieForm f) {
        g.setNom(f.getNom().trim());
        g.setDescription(f.getDescription() == null ? "" : f.getDescription().trim());
        g.setPlafond(Montants.lire(f.getPlafond()));
        g.setFranchise(Montants.lire(f.getFranchise()));
        g.setTarifAnnuel(Montants.lire(f.getTarifAnnuel()));
    }

    // --- Codes ---

    /**
     * Code saisi s'il y en a un (refusé s'il existe déjà), sinon code généré depuis le nom,
     * rendu unique par un suffixe {@code _2}, {@code _3}…
     */
    static String codeAttribue(String saisi, String nom, Predicate<String> existe) {
        if (saisi != null && !saisi.isBlank()) {
            if (existe.test(saisi.trim())) {
                throw new RegleMetierException(CODE_EXISTANT);
            }
            return saisi.trim();
        }
        String base = codeDepuisNom(nom);
        String code = base;
        for (int n = 2; existe.test(code); n++) {
            String suffixe = "_" + n;
            code = base.substring(0, Math.min(base.length(), CODE_MAX - suffixe.length())) + suffixe;
        }
        return code;
    }

    /** « Assurance animaux » → {@code ASSURANCE_ANIMAUX} : majuscules, sans accents, {@code _}, 30 caractères au plus. */
    static String codeDepuisNom(String nom) {
        String sansAccents = Normalizer.normalize(nom == null ? "" : nom, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String code = sansAccents.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]+", "_").replaceAll("^_+|_+$", "");
        if (code.length() > CODE_MAX) {
            code = code.substring(0, CODE_MAX).replaceAll("_+$", "");
        }
        return code.length() < 2 ? ("CODE_" + code).replaceAll("_+$", "") : code;
    }
}
