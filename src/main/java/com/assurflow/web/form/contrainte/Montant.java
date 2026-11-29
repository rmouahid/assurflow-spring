package com.assurflow.web.form.contrainte;

import com.assurflow.util.Montants;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.math.BigDecimal;

/**
 * Montant saisi (texte) obligatoire et lisible ({@code 12,50} ou {@code 12.50}),
 * strictement positif par défaut, ou positif ou nul avec {@code strictementPositif = false}.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Montant.Validateur.class)
public @interface Montant {

    String message();

    boolean strictementPositif() default true;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validateur implements ConstraintValidator<Montant, String> {

        private boolean strict;

        @Override
        public void initialize(Montant annotation) {
            strict = annotation.strictementPositif();
        }

        @Override
        public boolean isValid(String brut, ConstraintValidatorContext context) {
            BigDecimal montant = Montants.lire(brut);
            return montant != null && (strict ? montant.signum() > 0 : montant.signum() >= 0);
        }
    }
}
