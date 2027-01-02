package com.dustu.common.error;

/**
 * Alan hatası metinleri, docs/05-api.md dosyasındaki tablonun sırasıyla. Bir alan birkaç kurala
 * uymuyorsa burada önce yazan döner, bu yüzden yeni metin tablodaki yerine eklenir.
 *
 * <p>Kendi metni olan bir kuralda {@code message} olarak buradaki ad yazılır:
 * {@code @Pattern(regexp = "...", message = "INVALID_VALUE")}.
 */
public enum FieldMessage {

    REQUIRED("Bu alan zorunlu."),
    TOO_LONG("En fazla %s karakter olabilir."),
    OUT_OF_RANGE("%s ile %s arasında olmalı."),
    INVALID_VALUE("Geçersiz değer."),
    EMAIL("Geçerli bir e-posta adresi gir."),
    PASSWORD("Şifre 8-72 karakter olmalı."),
    PHONE("Geçerli bir telefon numarası gir."),
    TAX_NUMBER("10 haneli vergi ya da 11 haneli kimlik numarası gir."),
    WORKING_HOURS("Kapanış açılıştan sonra olmalı."),
    DEFAULT_LOCATION_REQUIRED("Bunun yerine başka bir konumu varsayılan yap."),
    CATEGORY_NOT_FOUND("Kategori bulunamadı.");

    private final String text;

    FieldMessage(String text) {
        this.text = text;
    }

    public FieldError on(String field, Object... args) {
        return new FieldError(field, this, text.formatted(args));
    }
}
