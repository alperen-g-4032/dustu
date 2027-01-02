package com.dustu.common.web;

import java.beans.PropertyEditorSupport;
import org.springframework.boot.http.converter.autoconfigure.ServerHttpMessageConvertersCustomizer;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/** İstek ve yanıtların ortak okuma ve yazma kuralları (docs/05-api.md, bölüm 1). */
@Configuration(proxyBeanMethods = false)
class WebConfig {

    @Bean
    JsonMapperBuilderCustomizer requestRules() {
        return builder -> builder
                // Yanlış türdeki değer sessizce çevrilmez: "5" sayı, 4.5 tam sayı, 1 seçenek olmaz.
                .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                .enable(EnumFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .addModule(new SimpleModule("dustu")
                        .addDeserializer(String.class, new TextDeserializer())
                        .addDeserializer(Patch.class, new PatchDeserializer()));
    }

    @Bean
    ServerHttpMessageConvertersCustomizer requestBodyConverter(JsonMapper mapper) {
        return converters -> converters.withJsonConverter(new RequestBodyConverter(mapper));
    }

    /** Adres parametrelerindeki metinlere de aynı boşluk kuralını uygular. */
    @ControllerAdvice
    static class TextParameters {

        @InitBinder
        void trimTexts(WebDataBinder binder) {
            binder.registerCustomEditor(String.class, new PropertyEditorSupport() {
                @Override
                public void setAsText(String text) {
                    if (text != null && !Texts.isStorable(text)) {
                        throw new IllegalArgumentException("NUL karakteri içeriyor");
                    }
                    setValue(Texts.normalize(text));
                }
            });
        }
    }
}
