package com.assurflow.web;

import com.assurflow.web.form.Regles;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

/**
 * Erreurs d'un formulaire sous la forme que lisent les JSP copiées du J2EE :
 * {@code ${erreurs.<champ>}}, un message par champ (le premier).
 */
public final class FormErreurs {

    /** Nom de l'attribut de modèle lu par les JSP. */
    public static final String ATTRIBUT = "erreurs";

    /** Messages d'une saisie impossible à convertir (date mal formée…), par champ. */
    private static final Map<String, String> CONVERSION = Map.of(
            "dateNaissance", Regles.DATE_NAISSANCE);
    private static final String CONVERSION_PAR_DEFAUT = "La valeur saisie n'est pas valide.";

    private FormErreurs() {
    }

    public static Map<String, String> versMap(BindingResult resultat) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        for (FieldError e : resultat.getFieldErrors()) {
            String message = e.isBindingFailure()
                    ? CONVERSION.getOrDefault(e.getField(), CONVERSION_PAR_DEFAUT)
                    : e.getDefaultMessage();
            erreurs.putIfAbsent(e.getField(), message);
        }
        return erreurs;
    }
}
