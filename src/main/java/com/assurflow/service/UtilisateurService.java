package com.assurflow.service;

import com.assurflow.model.Role;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.util.Page;
import com.assurflow.web.form.UtilisateurAdminForm;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestion des comptes par l'administrateur : recherche, création d'agents et d'admins,
 * changement de rôle, activation et désactivation, avec les garde-fous de la version J2EE.
 */
@Service
public class UtilisateurService {

    public static final String ROLE_INVALIDE = "Le rôle choisi n'est pas valide.";
    public static final String PROPRE_ROLE = "Vous ne pouvez pas modifier votre propre rôle.";
    public static final String PROPRE_COMPTE = "Vous ne pouvez pas désactiver votre propre compte.";
    public static final String ROLE_CLIENT = "Le rôle d'un client ne peut pas être modifié.";

    private static final Sort TRI = Sort.by("nom", "prenom", "id");

    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encoder;

    public UtilisateurService(UtilisateurRepository utilisateurs, PasswordEncoder encoder) {
        this.utilisateurs = utilisateurs;
        this.encoder = encoder;
    }

    /**
     * Comptes triés par nom puis prénom, par pages de {@link Page#TAILLE}. Filtres facultatifs
     * ({@code null} = pas de filtre) ; le texte cherche dans le nom, le prénom et l'e-mail.
     */
    @Transactional(readOnly = true)
    public Page<Utilisateur> rechercher(String texte, Role role, Boolean actif, int numero) {
        Specification<Utilisateur> filtre = (u, requete, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (texte != null && !texte.isBlank()) {
                String motif = "%" + texte.trim().toLowerCase(Locale.ROOT) + "%";
                conditions.add(cb.or(cb.like(cb.lower(u.get("nom")), motif),
                        cb.like(cb.lower(u.get("prenom")), motif),
                        cb.like(cb.lower(u.get("email")), motif)));
            }
            if (role != null) {
                conditions.add(cb.equal(u.get("role"), role));
            }
            if (actif != null) {
                conditions.add(cb.equal(u.get("actif"), actif));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
        var resultat = utilisateurs.findAll(filtre, PageRequest.of(numero, Page.TAILLE, TRI));
        return new Page<>(resultat.getContent(), numero, Page.TAILLE, resultat.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Utilisateur trouver(Long id) {
        return utilisateurs.findById(id).orElseThrow(() -> new RegleMetierException(CompteService.COMPTE_INTROUVABLE));
    }

    /**
     * Crée un compte agent ou administrateur, actif. Le formulaire doit avoir été validé.
     *
     * @throws RegleMetierException si le rôle n'est ni AGENT ni ADMIN, ou si l'e-mail est déjà pris
     */
    @Transactional
    public Utilisateur creer(UtilisateurAdminForm f) {
        Role role = f.roleChoisi();
        if (role != Role.AGENT && role != Role.ADMIN) {
            throw new RegleMetierException(ROLE_INVALIDE);
        }
        String email = CompteService.normaliserEmail(f.getEmail());
        if (utilisateurs.existsByEmailIgnoreCase(email)) {
            throw new RegleMetierException(CompteService.EMAIL_DEJA_UTILISE);
        }
        Utilisateur u = new Utilisateur();
        u.setEmail(email);
        u.setMotDePasseHash(encoder.encode(f.getMotDePasse()));
        u.setNom(f.getNom().trim());
        u.setPrenom(f.getPrenom().trim());
        u.setTelephone(CompteService.telephoneOuNull(f.getTelephone()));
        u.setRole(role);
        u.setActif(true);
        return utilisateurs.save(u);
    }

    /**
     * Fait passer un compte d'agent à admin ou l'inverse. Un client garde son rôle et un admin
     * ne peut pas changer le sien (il ne peut donc pas se retirer le rôle ADMIN).
     */
    @Transactional
    public void changerRole(Long adminId, Long cibleId, Role nouveau) {
        if (adminId != null && adminId.equals(cibleId)) {
            throw new RegleMetierException(PROPRE_ROLE);
        }
        if (nouveau != Role.AGENT && nouveau != Role.ADMIN) {
            throw new RegleMetierException(ROLE_INVALIDE);
        }
        Utilisateur cible = trouver(cibleId);
        if (cible.getRole() == Role.CLIENT) {
            throw new RegleMetierException(ROLE_CLIENT);
        }
        cible.setRole(nouveau);
    }

    /** Active un compte. */
    @Transactional
    public void activer(Long adminId, Long cibleId) {
        changerEtat(adminId, cibleId, true);
    }

    /** Désactive un compte, qui ne peut plus se connecter ; un admin ne peut pas se désactiver. */
    @Transactional
    public void desactiver(Long adminId, Long cibleId) {
        changerEtat(adminId, cibleId, false);
    }

    private void changerEtat(Long adminId, Long cibleId, boolean actif) {
        if (adminId != null && adminId.equals(cibleId)) {
            throw new RegleMetierException(PROPRE_COMPTE);
        }
        trouver(cibleId).setActif(actif);
    }
}
