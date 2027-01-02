package com.dustu.common.error;

import org.springframework.http.HttpStatus;

/** API'nin hata kodları, HTTP durumları ve metinleri (docs/05-api.md, bölüm 14). */
public enum ErrorCode {

    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Gönderilen bilgiler geçersiz."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Bu işlem için giriş yapmalısın."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Bu işlem için yetkin yok."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Kayıt bulunamadı."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Bu adres bu işlemi desteklemiyor."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "İstek biçimi desteklenmiyor."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Beklenmeyen bir hata oluştu."),

    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "Bu e-posta adresi zaten kayıtlı."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "E-posta ya da şifre hatalı."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Oturumun sona erdi, yeniden giriş yapmalısın."),
    ACCOUNT_BLOCKED(HttpStatus.FORBIDDEN, "Hesabın engellendi."),
    TOO_MANY_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "Çok fazla hatalı deneme yapıldı, daha sonra yeniden dene."),
    CURRENT_PASSWORD_WRONG(HttpStatus.BAD_REQUEST, "Mevcut şifre hatalı."),
    ALREADY_SELLER(HttpStatus.CONFLICT, "Zaten satıcı hesabın var."),

    APPLICATION_ALREADY_PENDING(HttpStatus.CONFLICT, "Bu mağazanın bekleyen bir başvurusu var."),
    APPLICATION_ALREADY_REVIEWED(HttpStatus.CONFLICT, "Bu başvuru zaten sonuçlandırılmış."),
    INVALID_STORE_STATUS(HttpStatus.CONFLICT, "Mağazanın durumu bu işleme uygun değil."),
    NO_APPROVED_STORE(HttpStatus.CONFLICT, "Ürün eklemek için onaylı bir mağazan olmalı."),
    CATEGORY_INACTIVE(HttpStatus.CONFLICT, "Bu kategori kullanımda değil."),
    CATEGORY_NAME_EXISTS(HttpStatus.CONFLICT, "Aynı seviyede bu adda bir kategori var."),
    CATEGORY_DEPTH_EXCEEDED(HttpStatus.CONFLICT, "Kategoriler en fazla iki seviye olabilir."),
    CATEGORY_IN_USE(HttpStatus.CONFLICT, "Ürünü ya da alt kategorisi olan kategori silinemez.");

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
