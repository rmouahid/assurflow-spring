package com.assurflow.security;

import com.assurflow.model.Client;
import com.assurflow.model.Role;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.ClientRepository;
import com.assurflow.repository.UtilisateurRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Charge un compte par son e-mail (sans tenir compte de la casse), avec son client s'il en a un. */
@Service
public class CompteUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurs;
    private final ClientRepository clients;

    public CompteUserDetailsService(UtilisateurRepository utilisateurs, ClientRepository clients) {
        this.utilisateurs = utilisateurs;
        this.clients = clients;
    }

    @Override
    @Transactional(readOnly = true)
    public CompteUtilisateur loadUserByUsername(String email) {
        Utilisateur u = utilisateurs.findByEmailIgnoreCase(email == null ? "" : email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Compte inconnu"));
        Long clientId = u.getRole() == Role.CLIENT
                ? clients.findByUtilisateurId(u.getId()).map(Client::getId).orElse(null)
                : null;
        return new CompteUtilisateur(u.getId(), u.getPrenom(), u.getNom(), u.getRole(), clientId,
                u.getEmail(), u.getMotDePasseHash(), u.isActif());
    }
}
