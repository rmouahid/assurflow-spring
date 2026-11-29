package com.assurflow.web;

import com.assurflow.service.RegleMetierException;
import com.assurflow.service.StatistiqueService;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import org.springframework.ui.Model;

/**
 * Filtre de période des tableaux de bord ({@code ?du=AAAA-MM-JJ&au=AAAA-MM-JJ}), commun à l'agent et
 * à l'admin, comme en J2EE : sans date, les 12 derniers mois ; une période refusée est signalée
 * ({@code ${erreur}}) et la page affiche quand même les 12 derniers mois ; les dates saisies sont
 * réaffichées telles quelles ({@code ${valeurs}}) pour pouvoir les corriger.
 */
final class PeriodeStatistiques {

    private PeriodeStatistiques() {
    }

    static <T> T appliquer(String duSaisi, String auSaisi, StatistiqueService service,
                           BiFunction<LocalDate, LocalDate, T> tableau, Model model) {
        LocalDate aujourdhui = service.aujourdhui();
        LocalDate defautDu = StatistiqueService.debutParDefaut(aujourdhui);
        String du = vide(duSaisi) ? null : duSaisi.trim();
        String au = vide(auSaisi) ? null : auSaisi.trim();
        T resultat = null;
        try {
            resultat = tableau.apply(du == null ? defautDu : date(du), au == null ? aujourdhui : date(au));
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
        }
        if (resultat == null) {
            resultat = tableau.apply(defautDu, aujourdhui);
        }
        Map<String, String> valeurs = new LinkedHashMap<>();
        valeurs.put("du", du == null ? defautDu.toString() : du);
        valeurs.put("au", au == null ? aujourdhui.toString() : au);
        model.addAttribute("valeurs", valeurs);
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return resultat;
    }

    /** Date {@code AAAA-MM-JJ} ; une date illisible donne le message de période invalide. */
    static LocalDate date(String brut) {
        try {
            return LocalDate.parse(brut);
        } catch (DateTimeParseException e) {
            throw new RegleMetierException(StatistiqueService.PERIODE_INVALIDE);
        }
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }
}
