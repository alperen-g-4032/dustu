package com.dustu.common.error;

import org.springframework.http.HttpStatus;

/** API'nin hata kodları, HTTP durumları ve metinleri (docs/05-api.md, bölüm 14). */
public enum ErrorCode {

    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Gönderilen bilgiler geçersiz."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Kayıt bulunamadı."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Bu adres bu işlemi desteklemiyor."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "İstek biçimi desteklenmiyor."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Beklenmeyen bir hata oluştu."),

    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "Bu e-posta adresi zaten kayıtlı.");

    private final HttpStatus status;
    private final String detail;

    ErrorCode(HttpStatus status, String detail) {
        this.status = status;
        this.detail = detail;
    }

    public HttpStatus status() {
        return status;
    }

    public String detail() {
        return detail;
    }
}
