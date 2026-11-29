package com.assurflow.web;

import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import com.assurflow.service.stats.PointMensuel;
import com.assurflow.service.stats.TableauAdmin;
import com.assurflow.service.stats.TableauAgent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import org.springframework.stereotype.Component;

/**
 * Données des graphiques Chart.js des tableaux de bord, écrites en JSON avec l'{@link ObjectMapper}
 * de Spring et posées telles quelles dans {@code <script type="application/json" id="donnees">} :
 * la JSP ne concatène jamais de valeur dans du JavaScript.
 */
@Component
public class GraphiquesStatistiques {

    private static final DateTimeFormatter FORMAT_MOIS = DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRENCH);

    private final ObjectMapper json;

    public GraphiquesStatistiques(ObjectMapper json) {
        this.json = json;
    }

    /** Les cinq graphiques d'activité, communs à l'agent et à l'admin. */
    public String agent(TableauAgent t) {
        return ecrire(activite(t));
    }

    /** Les graphiques d'activité, plus la courbe {@code revenusParMois}. */
    public String admin(TableauAdmin t) {
        Map<String, Object> donnees = activite(t.activite());
        donnees.put("revenusParMois", parMois(t.revenusParMois()));
        return ecrire(donnees);
    }

    /** Taux de la rangée « Performance », dans l'ordre d'affichage ({@code null} = « — »). */
    public static Map<String, BigDecimal> taux(TableauAdmin t) {
        Map<String, BigDecimal> taux = new LinkedHashMap<>();
        taux.put("Sinistralité", t.tauxSinistralite());
        taux.put("Sinistres refusés", t.tauxRefus());
        taux.put("Contrats renouvelés", t.tauxRenouvellement());
        taux.put("Échéances en retard", t.tauxEcheancesEnRetard());
        return taux;
    }

    private static Map<String, Object> activite(TableauAgent t) {
        Map<String, Object> donnees = new LinkedHashMap<>();
        donnees.put("contratsParStatut", depuis(t.contratsParStatut(), GraphiquesStatistiques::libelle));
        donnees.put("contratsParMois", parMois(t.contratsParMois()));
        donnees.put("sinistresParStatut", depuis(t.sinistresParStatut(), GraphiquesStatistiques::libelle));
        donnees.put("sinistresParType", depuis(t.sinistresParType(), TypeSinistre::libelle));
        donnees.put("clientsParType", depuis(t.clientsParType(), nom -> nom));
        return donnees;
    }

    /**
     * JSON où chaque {@code <} devient {@code <} : un nom de type d'assurance contenant une
     * balise fermante ne peut pas sortir du script, et {@code JSON.parse} rend le texte d'origine.
     */
    private String ecrire(Object donnees) {
        try {
            return json.writeValueAsString(donnees).replace("<", "\\u003c");
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Données des graphiques impossibles à écrire en JSON", e);
        }
    }

    static String libelle(StatutContrat statut) {
        return switch (statut) {
            case EN_ATTENTE -> "En attente";
            case ACTIF -> "Actif";
            case SUSPENDU -> "Suspendu";
            case EXPIRE -> "Expiré";
            case RESILIE -> "Résilié";
        };
    }

    static String libelle(StatutSinistre statut) {
        return switch (statut) {
            case DECLARE -> "Déclaré";
            case EN_ANALYSE -> "En analyse";
            case ACCEPTE -> "Accepté";
            case REFUSE -> "Refusé";
            case INDEMNISE -> "Indemnisé";
        };
    }

    private static <K> Map<String, Object> depuis(Map<K, ? extends Number> valeurs, Function<K, String> libelle) {
        List<String> labels = new ArrayList<>();
        List<Number> nombres = new ArrayList<>();
        valeurs.forEach((cle, nombre) -> {
            labels.add(libelle.apply(cle));
            nombres.add(nombre);
        });
        return serie(labels, nombres);
    }

    /** Série mensuelle : les mois en français (« janv. 2026 ») et leurs valeurs. */
    private static Map<String, Object> parMois(List<PointMensuel> points) {
        List<String> labels = new ArrayList<>();
        List<Number> nombres = new ArrayList<>();
        for (PointMensuel p : points) {
            labels.add(p.mois().format(FORMAT_MOIS));
            nombres.add(p.valeur());
        }
        return serie(labels, nombres);
    }

    private static Map<String, Object> serie(List<String> labels, List<Number> valeurs) {
        Map<String, Object> serie = new LinkedHashMap<>();
        serie.put("labels", labels);
        serie.put("valeurs", valeurs);
        return serie;
    }
}
