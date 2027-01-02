package com.dustu.common.web;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdScalarDeserializer;

/** İstekteki metinleri okur ve boşluklarını düzenler. Sayı gibi metin olmayan değeri kabul etmez. */
class TextDeserializer extends StdScalarDeserializer<String> {

    TextDeserializer() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) {
        if (!parser.hasToken(JsonToken.VALUE_STRING)) {
            return (String) context.handleUnexpectedToken(context.constructType(String.class), parser);
        }
        String text = parser.getString();
        if (!Texts.isStorable(text)) {
            return (String) context.handleWeirdStringValue(String.class, text, "NUL karakteri içeriyor");
        }
        return read(text);
    }

    String read(String text) {
        return Texts.normalize(text);
    }

    /** {@link Untrimmed} alanlar için. */
    static class Raw extends TextDeserializer {

        @Override
        String read(String text) {
            return text;
        }
    }
}
