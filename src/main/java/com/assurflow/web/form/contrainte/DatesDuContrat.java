package com.assurflow.web.form.contrainte;

import com.assurflow.service.ContratService;
import com.assurflow.web.form.ContratForm;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Dates saisies d'un contrat : chacune dans les bornes de {@link ContratService}, et date de fin
 * strictement après la date de début. Les erreurs sont rattachées aux champs {@code dateDebut} et
 * {@code dateFin} ; une date absente est laissée aux contraintes de champ.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DatesDuContrat.Validateur.class)
public @interface DatesDuContrat {

    String message() default "Les dates ne sont pas valides.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validateur implements ConstraintValidator<DatesDuContrat, ContratForm> {

        @Override
        public boolean isValid(ContratForm f, ConstraintValidatorContext context) {
            context.disableDefaultConstraintViolation();
            boolean valide = true;
            if (f.getDateDebut() != null && !ContratService.dateDebutAcceptee(f.getDateDebut())) {
                valide = refuser(context, "dateDebut", ContratService.DATE_DEBUT_INVALIDE);
            }
            if (f.getDateFin() != null && !ContratService.dateFinAcceptee(f.getDateFin())) {
                valide = refuser(context, "dateFin", ContratService.DATE_FIN_INVALIDE);
            } else if (f.getDateDebut() != null && f.getDateFin() != null
                    && !f.getDateFin().isAfter(f.getDateDebut())) {
                valide = refuser(context, "dateFin", ContratService.DATE_FIN_AVANT_DEBUT);
            }
            return valide;
        }

        private static boolean refuser(ConstraintValidatorContext context, String champ, String message) {
            context.buildConstraintViolationWithTemplate(message).addPropertyNode(champ).addConstraintViolation();
            return false;
        }
    }
}
