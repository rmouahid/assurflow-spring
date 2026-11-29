package com.assurflow.web.form.contrainte;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Date de naissance d'une personne d'au moins 18 ans. Une date absente ou future est laissée
 * aux contraintes {@code @NotNull} et {@code @PastOrPresent}, pour n'afficher qu'un message.
 */
@Target({ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MajeurValidator.class)
public @interface Majeur {

    String message() default "Vous devez avoir au moins 18 ans.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
