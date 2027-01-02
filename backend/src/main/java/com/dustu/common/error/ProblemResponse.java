package com.dustu.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.function.BinaryOperator;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** RFC 9457 hata yanıtı. {@code errors} yalnızca {@code VALIDATION_ERROR} yanıtında bulunur. */
record ProblemResponse(
        String type,
        String title,
        int status,
        String detail,
        ErrorCode code,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<FieldError> errors) {

    static ResponseEntity<Object> of(ErrorCode code) {
        return of(code, List.of(), new HttpHeaders());
    }

    static ResponseEntity<Object> of(ErrorCode code, List<FieldError> errors, HttpHeaders headers) {
        ProblemResponse body = new ProblemResponse(
                "about:blank",
                code.status().getReasonPhrase(),
                code.status().value(),
                code.detail(),
                code,
                code == ErrorCode.VALIDATION_ERROR ? onePerField(errors) : null);
        return ResponseEntity.status(code.status())
                .headers(headers)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }

    /** Her alan için tabloda önce yazan metni bırakır, alanları ada göre sıralar. */
    private static List<FieldError> onePerField(List<FieldError> errors) {
        var first = new TreeMap<String, FieldError>();
        var byTableOrder = BinaryOperator.minBy(Comparator.comparing(FieldError::type));
        errors.forEach(error -> first.merge(error.field(), error, byTableOrder));
        return List.copyOf(first.values());
    }
}
