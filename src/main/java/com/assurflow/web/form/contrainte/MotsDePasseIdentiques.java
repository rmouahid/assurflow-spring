package com.assurflow.web.form.contrainte;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Sur un formulaire {@link AvecConfirmation} : le mot de passe et sa confirmation sont identiques.
 * L'erreur est rattachée au champ {@code confirmation}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MotsDePasseIdentiquesValidator.class)
public @interface MotsDePasseIdentiques {

    String message() default "Les mots de passe ne correspondent pas.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
