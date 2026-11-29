package com.assurflow.web.form.contrainte;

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
 * Date de fin, si elle est saisie, strictement après la date de début ; erreur rattachée au champ
 * {@code dateFin}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DateFinApresDateDebut.Validateur.class)
public @interface DateFinApresDateDebut {

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validateur implements ConstraintValidator<DateFinApresDateDebut, ContratForm> {

        @Override
        public boolean isValid(ContratForm f, ConstraintValidatorContext context) {
            if (f.getDateDebut() == null || f.getDateFin() == null || f.getDateFin().isAfter(f.getDateDebut())) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("dateFin")
                    .addConstraintViolation();
            return false;
        }
    }
}
