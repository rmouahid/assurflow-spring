package com.assurflow.security;

import com.assurflow.model.Role;

/** Page d'accueil de chaque rôle. */
public final class Accueils {

    private Accueils() {
    }

    /** Chemin de l'accueil du rôle, relatif à la racine de l'application. */
    public static String cheminAccueil(Role role) {
        return switch (role) {
            case CLIENT -> "/client/accueil";
            case AGENT -> "/agent/accueil";
            case ADMIN -> "/admin/accueil";
        };
    }
}
