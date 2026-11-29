package com.assurflow.service;

import com.assurflow.model.Client;
import com.assurflow.model.Role;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.ClientRepository;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.web.form.InscriptionForm;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Comptes utilisateurs. Le mot de passe n'est jamais enregistré en clair, seulement son hash BCrypt. */
@Service
public class CompteService {

    public static final String EMAIL_DEJA_UTILISE = "Un compte existe déjà avec cet e-mail.";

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

    static String normaliserEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static String telephoneOuNull(String telephone) {
        return telephone == null || telephone.isBlank() ? null : telephone.trim();
    }
}
