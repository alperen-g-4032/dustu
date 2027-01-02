package com.dustu.common.error;

import java.util.Map;

/**
 * Veritabanı kısıtı adlarının hata kodu karşılıkları. Her modül kendi kısıtları için bir bean tanımlar.
 * Aynı anda gelen iki istekten ikincisini veritabanı reddederse 500 yerine bu kod döner.
 */
public record ConstraintErrors(Map<String, ErrorCode> codes) {
}
