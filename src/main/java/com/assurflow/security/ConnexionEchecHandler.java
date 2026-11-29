package com.assurflow.security;

import com.assurflow.web.Flash;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.SessionFlashMapManager;

/**
 * Connexion refusée : message flash puis retour sur {@code /connexion}, avec l'e-mail réaffiché
 * (jamais le mot de passe). Un e-mail inconnu et un mauvais mot de passe donnent le même message.
 */
public class ConnexionEchecHandler implements AuthenticationFailureHandler {

    static final String IDENTIFIANTS_FAUX = "E-mail ou mot de passe incorrect.";
    static final String COMPTE_DESACTIVE = "Ce compte est désactivé.";

    private final SessionFlashMapManager flashMaps = new SessionFlashMapManager();

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String message = exception instanceof DisabledException ? COMPTE_DESACTIVE : IDENTIFIANTS_FAUX;
        String email = request.getParameter("email");
        FlashMap flash = new FlashMap();
        flash.put("flash", new Flash("danger", message));
        flash.put("valeurs", Map.of("email", email == null ? "" : email.trim()));
        flashMaps.saveOutputFlashMap(flash, request, response);
        response.sendRedirect(request.getContextPath() + "/connexion");
    }
}
