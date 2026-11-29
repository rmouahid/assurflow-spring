package com.assurflow.web.form.contrainte;

import com.assurflow.util.Montants;
import com.assurflow.web.form.GarantieForm;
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
 * Franchise strictement inférieure au plafond ; erreur rattachée au champ {@code franchise}.
 * Si l'un des deux montants est illisible, la comparaison est laissée aux contraintes de champ.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = FranchiseInferieureAuPlafond.Validateur.class)
public @interface FranchiseInferieureAuPlafond {

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validateur implements ConstraintValidator<FranchiseInferieureAuPlafond, GarantieForm> {

        @Override
        public boolean isValid(GarantieForm f, ConstraintValidatorContext context) {
            BigDecimal plafond = Montants.lire(f.getPlafond());
            BigDecimal franchise = Montants.lire(f.getFranchise());
            if (plafond == null || franchise == null || plafond.signum() <= 0 || franchise.compareTo(plafond) < 0) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("franchise")
                    .addConstraintViolation();
            return false;
        }
    }
}
