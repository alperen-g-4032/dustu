package com.dustu.user.service;

import java.util.Locale;

final class Emails {

    private Emails() {
    }

    /** Türkçe ayarlı bilgisayarda "I" harfi "ı" olmasın diye {@code Locale.ROOT} kullanılır. */
    static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
