package com.assurflow.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/** Pages d'erreur maison : 403, 404, et 500 pour tout autre statut. */
@Controller
public class ErreurController implements ErrorController {

    @RequestMapping("/error")
    public String erreur(HttpServletRequest requete) {
        Object statut = requete.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int code = statut instanceof Integer i ? i : 500;
        return switch (code) {
            case 403 -> "common/erreur-403";
            case 404 -> "common/erreur-404";
            default -> "common/erreur-500";
        };
    }
}
