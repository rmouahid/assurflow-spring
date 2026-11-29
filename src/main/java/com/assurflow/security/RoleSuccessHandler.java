package com.assurflow.security;

import com.assurflow.web.UtilisateurSession;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.RequestCache;

/**
 * Après une connexion réussie : range l'{@link UtilisateurSession} dans la session, puis renvoie
 * vers la page demandée avant la connexion si elle existe, sinon vers l'accueil du rôle.
 */
public class RoleSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final RequestCache requestCache;

    public RoleSuccessHandler(RequestCache requestCache) {
        this.requestCache = requestCache;
        setRequestCache(requestCache);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        CompteUtilisateur compte = (CompteUtilisateur) authentication.getPrincipal();
        request.getSession().setAttribute(UtilisateurSession.ATTRIBUT, new UtilisateurSession(
                compte.getId(), compte.getPrenom(), compte.getNom(), compte.getRole(), compte.getClientId()));
        if (requestCache.getRequest(request, response) == null) {
            clearAuthenticationAttributes(request);
            getRedirectStrategy().sendRedirect(request, response, Accueils.cheminAccueil(compte.getRole()));
            return;
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
