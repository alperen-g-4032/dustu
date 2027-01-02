package com.dustu.common.error;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Bütün hataları dokümandaki tek biçime çevirir. */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final Validator validator;
    private final Map<String, ErrorCode> constraintCodes = new HashMap<>();

    GlobalExceptionHandler(Validator validator, ObjectProvider<ConstraintErrors> constraintErrors) {
        this.validator = validator;
        constraintErrors.forEach(errors -> constraintCodes.putAll(errors.codes()));
    }

    @ExceptionHandler
    ResponseEntity<Object> handleApiException(ApiException ex) {
        return ProblemResponse.of(ex.code(), ex.errors(), new HttpHeaders());
    }

    @ExceptionHandler
    ResponseEntity<Object> handleUnexpected(Exception ex) {
        ErrorCode code = constraintCodes.get(constraintName(ex));
        if (code != null) {
            return ProblemResponse.of(code);
        }
        log.error("Beklenmeyen hata", ex);
        return ProblemResponse.of(ErrorCode.INTERNAL_ERROR);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldError> errors = new ArrayList<>();
        if (ex instanceof InvalidBodyException invalid) {
            // Türü yanlış alan boş okunduğu için "zorunlu" hatası da verir; yalnızca tür hatası kalır.
            validator.validate(invalid.body()).stream()
                    .map(ConstraintViolations::toFieldError)
                    .filter(error -> !invalid.invalidFields().contains(error.field()))
                    .forEach(errors::add);
            invalid.invalidFields().forEach(field -> errors.add(FieldMessage.INVALID_VALUE.on(field)));
        }
        return ProblemResponse.of(ErrorCode.VALIDATION_ERROR, errors, headers);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        BindingResult result = ex.getBindingResult();
        List<FieldError> errors = new ArrayList<>(toFieldErrors(result));
        Class<?> type = ex.getParameter().getParameterType();
        if (result.getTarget() == null && type.isRecord()) {
            // Bir parametrenin türü yanlışsa nesne oluşmaz, Spring diğerlerinin kurallarına bakmaz.
            for (RecordComponent component : type.getRecordComponents()) {
                String field = component.getName();
                if (!result.hasFieldErrors(field)) {
                    validator.validateValue(type, field, result.getFieldValue(field)).stream()
                            .map(ConstraintViolations::toFieldError)
                            .forEach(errors::add);
                }
            }
        }
        return ProblemResponse.of(ErrorCode.VALIDATION_ERROR, errors, headers);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex.isForReturnValue()) {
            return handleUnexpected(ex);
        }
        List<FieldError> errors = new ArrayList<>();
        ex.getBeanResults().forEach(result -> errors.addAll(toFieldErrors(result)));
        ex.getValueResults().forEach(result -> result.getResolvableErrors().forEach(error ->
                errors.add(ConstraintViolations.toFieldError(
                        result.getMethodParameter().getParameterName(),
                        result.unwrap(error, ConstraintViolation.class)))));
        return ProblemResponse.of(ErrorCode.VALIDATION_ERROR, errors, headers);
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        List<FieldError> errors = List.of(FieldMessage.REQUIRED.on(ex.getParameterName()));
        return ProblemResponse.of(ErrorCode.VALIDATION_ERROR, errors, headers);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            List<FieldError> errors = List.of(FieldMessage.INVALID_VALUE.on(mismatch.getName()));
            return ProblemResponse.of(ErrorCode.VALIDATION_ERROR, errors, headers);
        }
        return handleUnexpected(ex);
    }

    /** Spring'in diğer bütün hataları buradan geçer. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ErrorCode code = codeFor(status);
        if (code == ErrorCode.INTERNAL_ERROR) {
            return handleUnexpected(ex);
        }
        return ProblemResponse.of(code, List.of(), headers);
    }

    static ErrorCode codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 404 -> ErrorCode.NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            case 415 -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> status.is4xxClientError() ? ErrorCode.VALIDATION_ERROR : ErrorCode.INTERNAL_ERROR;
        };
    }

    private static List<FieldError> toFieldErrors(Errors result) {
        return result.getFieldErrors().stream()
                .map(error -> error.isBindingFailure()
                        ? FieldMessage.INVALID_VALUE.on(error.getField())
                        : ConstraintViolations.toFieldError(error.unwrap(ConstraintViolation.class)))
                .toList();
    }

    private static String constraintName(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof PSQLException sql) {
                ServerErrorMessage message = sql.getServerErrorMessage();
                return message == null ? null : message.getConstraint();
            }
        }
        return null;
    }
}
