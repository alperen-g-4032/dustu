package com.dustu.store.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Cep ya da sabit hat: 7-20 karakter; rakam, boşluk, parantez, tire ve başta artı. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@Pattern(regexp = "(?=.{7,20}$)\\+?[0-9 ()-]+")
public @interface Phone {

    String message() default "PHONE";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
