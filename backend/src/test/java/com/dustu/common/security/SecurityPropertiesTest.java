package com.dustu.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/** Gerçek application.yaml dosyalarını okur. */
class SecurityPropertiesTest {

    @Configuration
    @EnableConfigurationProperties(SecurityProperties.class)
    static class Properties {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(Properties.class);

    @Test
    @DisplayName("prod profilinde JWT_SECRET yoksa uygulama açılmaz")
    void prodNeedsSecret() {
        runner.withPropertyValues("spring.profiles.active=prod")
                .run(context -> assertThat(context).getFailure().rootCause()
                        .hasMessageContaining("JWT_SECRET en az 32 karakter olmalı"));
    }

    @ParameterizedTest
    @DisplayName("prod profilinde 32 karakterden kısa JWT_SECRET kabul edilmez")
    @ValueSource(ints = {31, 32})
    void prodNeedsLongSecret(int length) {
        runner.withPropertyValues("spring.profiles.active=prod", "JWT_SECRET=" + "x".repeat(length))
                .run(context -> assertThat(context.getStartupFailure() == null).isEqualTo(length == 32));
    }

    @Test
    @DisplayName("dev profili ek ayar istemez")
    void devHasDefaults() {
        runner.withPropertyValues("spring.profiles.active=dev")
                .run(context -> assertThat(context).hasNotFailed());
    }
}
