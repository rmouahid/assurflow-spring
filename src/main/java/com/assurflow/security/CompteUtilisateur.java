package com.assurflow.security;

import com.assurflow.model.Role;
import java.io.Serial;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Compte connecté vu par Spring Security ; autorité {@code ROLE_<role>}. */
public class CompteUtilisateur implements UserDetails {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String prenom;
    private final String nom;
    private final Role role;
    private final Long clientId;
    private final String email;
    private final String motDePasseHash;
    private final boolean actif;

    /** @param clientId identifiant du client pour un compte {@code CLIENT}, {@code null} sinon */
    public CompteUtilisateur(Long id, String prenom, String nom, Role role, Long clientId,
                             String email, String motDePasseHash, boolean actif) {
        this.id = id;
        this.prenom = prenom;
        this.nom = nom;
        this.role = role;
        this.clientId = clientId;
        this.email = email;
        this.motDePasseHash = motDePasseHash;
        this.actif = actif;
    }

    public Long getId() {
        return id;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getNom() {
        return nom;
    }

    public Role getRole() {
        return role;
    }

    public Long getClientId() {
        return clientId;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return motDePasseHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return actif;
    }
}
