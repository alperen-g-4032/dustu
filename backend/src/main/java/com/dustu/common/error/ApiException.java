package com.dustu.common.error;

import java.util.List;

/** Beklenen hata. Kodu, HTTP durumunu ve metni belirler. */
public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final transient List<FieldError> errors;

    public ApiException(ErrorCode code) {
        this(code, List.of());
    }

    private ApiException(ErrorCode code, List<FieldError> errors) {
        super(code.name());
        this.code = code;
        this.errors = errors;
    }

    /** Serviste bulunan alan hatası, örneğin olmayan kategori. */
    public static ApiException invalid(FieldError... errors) {
        return new ApiException(ErrorCode.VALIDATION_ERROR, List.of(errors));
    }

    public ErrorCode code() {
        return code;
    }

    public List<FieldError> errors() {
        return errors;
    }
}
