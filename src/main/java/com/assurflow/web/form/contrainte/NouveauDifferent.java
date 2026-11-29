package com.assurflow.web.form.contrainte;

import com.assurflow.web.form.MotDePasseForm;
import com.assurflow.web.form.Regles;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Le nouveau mot de passe diffère de l'ancien ; erreur rattachée au champ {@code nouveau}.
 * Un nouveau mot de passe déjà refusé par sa règle de format n'est pas comparé (un seul message).
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = NouveauDifferent.Validateur.class)
public @interface NouveauDifferent {

    String message() default "Le nouveau mot de passe doit être différent de l'ancien.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validateur implements ConstraintValidator<NouveauDifferent, MotDePasseForm> {

        @Override
        public boolean isValid(MotDePasseForm f, ConstraintValidatorContext context) {
            if (f == null || f.getNouveau() == null || !f.getNouveau().matches(Regles.FORMAT_MOT_DE_PASSE)
                    || !f.getNouveau().equals(f.getAncien())) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("nouveau")
                    .addConstraintViolation();
            return false;
        }
    }
}
