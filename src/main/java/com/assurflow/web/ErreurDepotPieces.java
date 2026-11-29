package com.assurflow.web;

import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.SinistreService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Le plafond multipart peut être atteint avant que Spring MVC ait sélectionné le contrôleur. */
@ControllerAdvice
public class ErreurDepotPieces {

    private static final Pattern DEPOT = Pattern.compile("/client/sinistres/(?:(\\d{1,18})/)?pieces");

    private final SinistreService sinistres;

    public ErreurDepotPieces(@Lazy SinistreService sinistres) {
        this.sinistres = sinistres;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView depotTropVolumineux(MaxUploadSizeExceededException erreur, HttpServletRequest requete,
                                           @AuthenticationPrincipal CompteUtilisateur compte,
                                           RedirectAttributes redirect) {
        String chemin = requete.getRequestURI().substring(requete.getContextPath().length());
        var depot = DEPOT.matcher(chemin);
        if (!"POST".equals(requete.getMethod()) || !depot.matches()) {
            throw erreur;
        }
        Long id;
        try {
            id = depot.group(1) == null ? ClientSinistreController.sinistreDansUrl(requete)
                    : Long.valueOf(depot.group(1));
            sinistres.trouverPourClient(id, ClientSinistreController.clientId(compte));
        } catch (IntrouvableException e) {
            return new ModelAndView("common/erreur-404", HttpStatus.NOT_FOUND);
        }
        redirect.addFlashAttribute("flash", new Flash("danger",
                "Fichier trop gros : 5 Mo par fichier, 5 fichiers au maximum."));
        return new ModelAndView("redirect:/client/sinistres/" + id);
    }
}
