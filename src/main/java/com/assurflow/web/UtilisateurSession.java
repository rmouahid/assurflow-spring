package com.assurflow.web;

import com.assurflow.model.Role;
import java.io.Serializable;

/**
 * Utilisateur connecté, rangé dans l'attribut de session {@code utilisateur} que lisent les JSP
 * ({@code ${sessionScope.utilisateur.prenom}}), comme dans la version J2EE.
 *
 * <p>Les getters existent pour les JSP : l'EL de Tomcat 10.1 (EL 5.0) ne lit pas les composants d'un record.
 *
 * @param clientId identifiant du client pour un utilisateur {@code CLIENT}, {@code null} sinon
 */
public record UtilisateurSession(Long id, String prenom, String nom, Role role, Long clientId)
        implements Serializable {

    /** Nom de l'attribut de session. */
    public static final String ATTRIBUT = "utilisateur";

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
}
