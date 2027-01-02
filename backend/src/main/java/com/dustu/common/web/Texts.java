package com.dustu.common.web;

final class Texts {

    private Texts() {
    }

    /** Baştaki ve sondaki boşlukları siler, kalan boşsa {@code null} döner. */
    static String normalize(String text) {
        String stripped = text == null ? "" : text.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
