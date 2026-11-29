package com.assurflow.web.form.contrainte;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Objects;

/** Vérifie {@link MotsDePasseIdentiques} et rattache l'erreur au champ {@code confirmation}. */
public class MotsDePasseIdentiquesValidator implements ConstraintValidator<MotsDePasseIdentiques, AvecConfirmation> {

    @Override
    public boolean isValid(AvecConfirmation form, ConstraintValidatorContext context) {
        if (form == null || form.motDePasseSaisi() == null
                || Objects.equals(form.motDePasseSaisi(), form.getConfirmation())) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("confirmation")
                .addConstraintViolation();
        return false;
    }
}
