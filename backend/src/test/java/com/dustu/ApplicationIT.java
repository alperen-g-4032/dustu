package com.dustu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

class ApplicationIT extends IntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RestTestClient client;

    @Test
    @DisplayName("Uygulama PostgreSQL 18 ile açılır ve PostGIS 3.7 kurulabilir")
    void startsWithPostgresAndPostgis() {
        Integer version = jdbcTemplate.queryForObject(
                "SELECT current_setting('server_version_num')::int / 10000", Integer.class);
        String postgis = jdbcTemplate.queryForObject(
                "SELECT default_version FROM pg_available_extensions WHERE name = 'postgis'", String.class);

        assertThat(version).isEqualTo(18);
        assertThat(postgis).startsWith("3.7");
    }

    @Test
    @DisplayName("Sağlık adresi UP döner")
    void healthIsUp() {
        client.get().uri("/actuator/health").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Diğer actuator adresleri kapalıdır")
    @ValueSource(strings = {"/actuator", "/actuator/env"})
    void otherActuatorEndpointsAreClosed(String path) {
        client.get().uri(path).exchange().expectStatus().isNotFound();
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Swagger sayfası ve API tanımı dev profili dışında kapalıdır")
    @ValueSource(strings = {"/swagger-ui/index.html", "/swagger-ui.html", "/v3/api-docs", "/v3/api-docs.yaml"})
    void swaggerIsClosed(String path) {
        client.get().uri(path).exchange().expectStatus().isNotFound();
    }
}
