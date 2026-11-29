package com.assurflow.service;

import com.assurflow.model.Client;
import com.assurflow.model.Role;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.ClientRepository;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.web.form.InscriptionForm;
import com.assurflow.web.form.ProfilForm;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Comptes utilisateurs. Le mot de passe n'est jamais enregistré en clair, seulement son hash BCrypt. */
@Service
public class CompteService {

    public static final String EMAIL_DEJA_UTILISE = "Un compte existe déjà avec cet e-mail.";
    public static final String ANCIEN_MOT_DE_PASSE_INCORRECT = "L'ancien mot de passe est incorrect.";
    public static final String COMPTE_INTROUVABLE = "Compte introuvable.";

    private final UtilisateurRepository utilisateurs;
    private final ClientRepository clients;
    private final PasswordEncoder encoder;
    private final NumerotationService numerotation;

    public CompteService(UtilisateurRepository utilisateurs, ClientRepository clients,
                         PasswordEncoder encoder, NumerotationService numerotation) {
        this.utilisateurs = utilisateurs;
        this.clients = clients;
        this.encoder = encoder;
        this.numerotation = numerotation;
    }

    /** Indique si un compte existe déjà avec cet e-mail, quelle que soit la casse. */
    @Transactional(readOnly = true)
    public boolean emailExiste(String email) {
        return email != null && utilisateurs.existsByEmailIgnoreCase(normaliserEmail(email));
    }

    /**
     * Crée l'utilisateur (rôle {@code CLIENT}, actif) et son profil client avec un nouveau numéro
     * {@code CLI-…}. Le formulaire doit avoir été validé.
     *
     * @throws RegleMetierException si l'e-mail est déjà utilisé (deux inscriptions simultanées)
     */
    @Transactional
    public Client inscrireClient(InscriptionForm f) {
        String email = normaliserEmail(f.getEmail());
        if (utilisateurs.existsByEmailIgnoreCase(email)) {
            throw new RegleMetierException(EMAIL_DEJA_UTILISE);
        }
        Utilisateur u = new Utilisateur();
        u.setEmail(email);
        u.setMotDePasseHash(encoder.encode(f.getMotDePasse()));
        u.setNom(f.getNom().trim());
        u.setPrenom(f.getPrenom().trim());
        u.setTelephone(telephoneOuNull(f.getTelephone()));
        u.setRole(Role.CLIENT);
        u.setActif(true);
        utilisateurs.save(u);

        Client c = new Client();
        c.setUtilisateur(u);
        c.setNumeroClient(numerotation.prochainNumeroClient());
        c.setAdresse(f.getAdresse().trim());
        c.setCodePostal(f.getCodePostal().trim());
        c.setVille(f.getVille().trim());
        c.setDateNaissance(f.getDateNaissance());
        return clients.save(c);
    }

    /** Profil d'un client avec son utilisateur chargé. */
    @Transactional(readOnly = true)
    public Client profilDuClient(Long clientId) {
        return clients.findWithUtilisateurById(clientId)
                .orElseThrow(() -> new RegleMetierException("Profil client introuvable."));
    }

    /**
     * Met à jour nom, prénom et téléphone du compte, adresse, code postal, ville et date de
     * naissance du profil. L'e-mail, le mot de passe, le rôle et le numéro client ne changent pas ici.
     *
     * @param utilisateurId identifiant pris dans la session, jamais dans la requête
     * @return le client mis à jour, avec son utilisateur
     */
    @Transactional
    public Client modifierProfil(Long utilisateurId, ProfilForm f) {
        Client c = clients.findByUtilisateurId(utilisateurId)
                .orElseThrow(() -> new RegleMetierException("Profil client introuvable."));
        Utilisateur u = c.getUtilisateur();
        u.setNom(f.getNom().trim());
        u.setPrenom(f.getPrenom().trim());
        u.setTelephone(telephoneOuNull(f.getTelephone()));
        c.setAdresse(f.getAdresse().trim());
        c.setCodePostal(f.getCodePostal().trim());
        c.setVille(f.getVille().trim());
        c.setDateNaissance(f.getDateNaissance());
        return c;
    }

    /**
     * Change le mot de passe après avoir vérifié l'ancien ; seul le hash du nouveau est enregistré.
     *
     * @throws RegleMetierException {@link #ANCIEN_MOT_DE_PASSE_INCORRECT} si l'ancien est faux
     */
    @Transactional
    public void changerMotDePasse(Long utilisateurId, String ancien, String nouveau) {
        Utilisateur u = utilisateurs.findById(utilisateurId)
                .orElseThrow(() -> new RegleMetierException(COMPTE_INTROUVABLE));
        if (ancien == null || !encoder.matches(ancien, u.getMotDePasseHash())) {
            throw new RegleMetierException(ANCIEN_MOT_DE_PASSE_INCORRECT);
        }
        u.setMotDePasseHash(encoder.encode(nouveau));
    }

    static String normaliserEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static String telephoneOuNull(String telephone) {
        return telephone == null || telephone.isBlank() ? null : telephone.trim();
    }
}
