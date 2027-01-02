package com.dustu.common.search;

import java.util.Locale;

/**
 * {@code q} araması: metnin herhangi bir yerinde arar, büyük küçük harf ve i harfi ayrımı yapmaz
 * (docs/05-api.md, bölüm 1). Sorguda alan iki sabitin arasına yazılır, {@code :q} için
 * {@link #pattern} kullanılır: {@code "where " + TextSearch.FIELD + "s.name" + TextSearch.MATCHES_Q}.
 */
public final class TextSearch {

    public static final String FIELD = "lower(translate(";
    public static final String MATCHES_Q = ", 'İIı', 'iii')) like :q escape '!'";

    private TextSearch() {
    }

    /** @param q aranan metin, {@code null} ise her değer eşleşir */
    public static String pattern(String q) {
        if (q == null) {
            return "%";
        }
        String text = q.replace('İ', 'i').replace('I', 'i').replace('ı', 'i').toLowerCase(Locale.ROOT);
        return "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
