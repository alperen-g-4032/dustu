package com.dustu.store.dto;

import com.dustu.store.entity.WorkingHours;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Her gün kapanış açılıştan sonra olmalı. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ClosesAfterOpening.Rule.class)
public @interface ClosesAfterOpening {

    String message() default "WORKING_HOURS";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Rule implements ConstraintValidator<ClosesAfterOpening, WorkingHours> {

        @Override
        public boolean isValid(WorkingHours hours, ConstraintValidatorContext context) {
            return hours == null
                    || hours.days().values().stream().allMatch(day -> day.closes().compareTo(day.opens()) > 0);
        }
    }
}
