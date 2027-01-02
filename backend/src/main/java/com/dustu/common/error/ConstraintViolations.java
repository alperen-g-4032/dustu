package com.dustu.common.error;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ElementKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.lang.annotation.Annotation;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.hibernate.validator.constraints.Range;

/** Bean Validation sonucunu dokümandaki alan hatasına çevirir. */
final class ConstraintViolations {

    private ConstraintViolations() {
    }

    static FieldError toFieldError(ConstraintViolation<?> violation) {
        return toFieldError(fieldOf(violation), violation);
    }

    static FieldError toFieldError(String field, ConstraintViolation<?> violation) {
        Annotation rule = violation.getConstraintDescriptor().getAnnotation();
        Map<String, Object> attributes = violation.getConstraintDescriptor().getAttributes();
        String template = violation.getMessageTemplate();

        // Standart metinler "{...}" biçimindedir, diğerleri FieldMessage adıdır.
        if (!template.startsWith("{")) {
            return FieldMessage.valueOf(template).on(field);
        }
        return switch (rule) {
            case NotNull r -> FieldMessage.REQUIRED.on(field);
            case NotBlank r -> FieldMessage.REQUIRED.on(field);
            case NotEmpty r -> FieldMessage.REQUIRED.on(field);
            case Size r -> FieldMessage.TOO_LONG.on(field, attributes.get("max"));
            case Range r -> FieldMessage.OUT_OF_RANGE.on(field, attributes.get("min"), attributes.get("max"));
            default -> FieldMessage.INVALID_VALUE.on(field);
        };
    }

    /** İç içe alan "location.latitude" olur. Liste öğesindeki hata listenin adıyla döner. */
    private static String fieldOf(ConstraintViolation<?> violation) {
        return StreamSupport.stream(violation.getPropertyPath().spliterator(), false)
                .filter(node -> node.getKind() == ElementKind.PROPERTY && node.getName() != null)
                .map(node -> node.getName())
                .collect(Collectors.joining("."));
    }
}
