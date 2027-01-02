package com.dustu.common.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TextSearchTest {

    @ParameterizedTest
    @DisplayName("Büyük küçük harf ve i harfi ayrımı kalkar, özel karakterler düz karakter olur")
    @CsvSource({"IŞIK, %işik%", "ışık, %işik%", "İNCİ, %inci%", "%50_a!, %!%50!_a!!%"})
    void buildsPattern(String q, String pattern) {
        assertThat(TextSearch.pattern(q)).isEqualTo(pattern);
    }

    @Test
    @DisplayName("Arama yazılmamışsa her şey eşleşir")
    void matchesAllWithoutQuery() {
        assertThat(TextSearch.pattern(null)).isEqualTo("%");
    }
}
