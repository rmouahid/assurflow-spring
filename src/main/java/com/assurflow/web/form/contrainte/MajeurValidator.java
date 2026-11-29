package com.assurflow.web.form.contrainte;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;

/** Vérifie {@link Majeur} par rapport à la date du jour. */
public class MajeurValidator implements ConstraintValidator<Majeur, LocalDate> {

    @Override
    public boolean isValid(LocalDate naissance, ConstraintValidatorContext context) {
        LocalDate aujourdhui = LocalDate.now();
        if (naissance == null || naissance.isAfter(aujourdhui)) {
            return true;
        }
        return !naissance.plusYears(18).isAfter(aujourdhui);
    }
}
