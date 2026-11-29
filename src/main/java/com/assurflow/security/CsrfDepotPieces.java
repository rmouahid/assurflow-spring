package com.assurflow.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.util.function.Supplier;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.web.util.UriComponentsBuilder;

/** Lit le jeton de dépôt dans l'URL avant que Tomcat ne tente de lire le corps multipart. */
public class CsrfDepotPieces implements CsrfTokenRequestHandler {

    private final CsrfTokenRequestHandler spring = new XorCsrfTokenRequestAttributeHandler();

    @Override
    public void handle(HttpServletRequest requete, HttpServletResponse reponse, Supplier<CsrfToken> jeton) {
        spring.handle(requete, reponse, jeton);
    }

    @Override
    public String resolveCsrfTokenValue(HttpServletRequest requete, CsrfToken jeton) {
        String chemin = requete.getRequestURI().substring(requete.getContextPath().length());
        if ("POST".equals(requete.getMethod())
                && chemin.matches("/client/sinistres/(?:[0-9]{1,18}/)?pieces")) {
            return spring.resolveCsrfTokenValue(new HttpServletRequestWrapper(requete) {
                @Override
                public String getParameter(String nom) {
                    return UriComponentsBuilder.newInstance().query(requete.getQueryString())
                            .build().getQueryParams().getFirst(nom);
                }
            }, jeton);
        }
        return spring.resolveCsrfTokenValue(requete, jeton);
    }
}
