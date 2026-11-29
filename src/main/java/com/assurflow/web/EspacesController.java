package com.assurflow.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Accueil de chaque espace ; l'accès par rôle est vérifié par Spring Security. */
@Controller
public class EspacesController {

    @GetMapping("/client/accueil")
    public String accueilClient() {
        return "client/accueil";
    }

    @GetMapping("/agent/accueil")
    public String accueilAgent() {
        return "agent/accueil";
    }

    @GetMapping("/admin/accueil")
    public String accueilAdmin() {
        return "admin/accueil";
    }
}
