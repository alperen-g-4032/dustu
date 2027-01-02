package com.dustu.common.web;

final class Texts {

    private Texts() {
    }

    /** PostgreSQL metinde NUL karakterini saklayamaz. */
    static boolean isStorable(String text) {
        return text.indexOf('\0') < 0;
    }

    /** Baştaki ve sondaki boşlukları siler, kalan boşsa {@code null} döner. */
    static String normalize(String text) {
        String stripped = text == null ? "" : text.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
