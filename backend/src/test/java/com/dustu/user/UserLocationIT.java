package com.dustu.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.user.dto.UserLocationResponse;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

class UserLocationIT extends IntegrationTest {

    private static final String PATH = "/api/v1/users/me/locations";

    private RestTestClient me;

    @BeforeEach
    void signIn() {
        me = as(accounts.create("CUSTOMER"));
    }

    @Test
    @DisplayName("G-07: ilk konum her zaman varsayılandır, mesafe gönderilmezse 5000 olur")
    void firstLocationIsDefault() {
        post("""
                {"title": " Ev ", "location": {"latitude": 41.01, "longitude": 28.97}, "isDefault": false}""")
                .expectStatus().isCreated().expectBody()
                .jsonPath("$.length()").isEqualTo(5)
                .jsonPath("$.id").isNumber()
                .jsonPath("$.title").isEqualTo("Ev")
                .jsonPath("$.location.latitude").isEqualTo(41.01)
                .jsonPath("$.location.longitude").isEqualTo(28.97)
                .jsonPath("$.radiusM").isEqualTo(5000)
                .jsonPath("$.isDefault").isEqualTo(true);
    }

    @Test
    @DisplayName("G-07: konumlar eklenme sırasıyla gelir, yeni varsayılan eskisini kaldırır")
    void newDefaultReplacesOld() {
        assertThat(list()).isEmpty();
        add("Ev", false);
        add("İş", false);
        assertDefault("Ev");

        UserLocationResponse school = add("Okul", true);
        assertDefault("Okul");

        patch(list().get(1).id(), "{\"isDefault\": true}").expectStatus().isOk();
        assertDefault("İş");
        assertThat(list()).extracting(UserLocationResponse::title).containsExactly("Ev", "İş", "Okul");
        assertThat(list().get(2).id()).isEqualTo(school.id());
    }

    @Test
    @DisplayName("G-07: yalnızca gönderilen alanlar değişir")
    void updatesOnlySentFields() {
        long id = add("Ev", false).id();

        patch(id, "{\"radiusM\": 750}").expectStatus().isOk();
        patch(id, "{\"title\": \"Yeni ev\", \"isDefault\": true}").expectStatus().isOk();
        patch(id, "{\"location\": {\"latitude\": 40.5, \"longitude\": 30.5}}").expectStatus().isOk();

        UserLocationResponse location = list().getFirst();
        assertThat(location.title()).isEqualTo("Yeni ev");
        assertThat(location.radiusM()).isEqualTo(750);
        assertThat(location.location().latitude()).isEqualTo(40.5);
        assertThat(location.location().longitude()).isEqualTo(30.5);
        assertThat(location.isDefault()).isTrue();
    }

    @Test
    @DisplayName("G-07: hatalı alanlar reddedilir, varsayılan işareti kaldırılamaz")
    void rejectsInvalidFields() {
        for (int radius : List.of(499, 50001)) {
            expectFieldError(post(body("Ev", "\"radiusM\": " + radius)), "radiusM", "500 ile 50000 arasında olmalı.");
        }
        for (int radius : List.of(500, 50000)) {
            post(body("Ev", "\"radiusM\": " + radius)).expectStatus().isCreated();
        }
        post("{}").expectStatus().isBadRequest().expectBody().json("""
                {"errors": [{"field": "location", "message": "Bu alan zorunlu."},
                            {"field": "title", "message": "Bu alan zorunlu."}]}""");

        long id = list().getFirst().id();
        expectFieldError(patch(id, "{\"isDefault\": false}"), "isDefault",
                "Bunun yerine başka bir konumu varsayılan yap.");
        expectFieldError(patch(id, "{\"radiusM\": null}"), "radiusM", "Bu alan zorunlu.");
        expectFieldError(patch(id, "{\"location\": {\"latitude\": 91, \"longitude\": 1}}"),
                "location.latitude", "-90 ile 90 arasında olmalı.");
    }

    @Test
    @DisplayName("G-07: varsayılan silinince en eskisi varsayılan olur, son konum da silinir")
    void deletesLocations() {
        add("Ev", false);
        add("İş", false);
        long school = add("Okul", true).id();

        delete(me, school).expectStatus().isNoContent();
        assertDefault("Ev");
        delete(me, list().get(1).id()).expectStatus().isNoContent();
        assertDefault("Ev");
        delete(me, list().getFirst().id()).expectStatus().isNoContent();
        assertThat(list()).isEmpty();
    }

    @Test
    @DisplayName("G-07: başkasının konumu 404 döner ve değişmez")
    void othersLocationIsNotFound() {
        UserLocationResponse mine = add("Ev", false);
        RestTestClient other = as(accounts.create("CUSTOMER"));

        other.patch().uri(PATH + "/" + mine.id()).contentType(MediaType.APPLICATION_JSON).body("{\"title\": \"x\"}")
                .exchange().expectStatus().isNotFound().expectBody().jsonPath("$.code").isEqualTo("NOT_FOUND");
        delete(other, mine.id()).expectStatus().isNotFound();

        assertThat(list()).containsExactly(mine);
    }

    @Test
    @DisplayName("Aynı anda eklenen iki varsayılan konumdan ikisi de kaydolur, biri varsayılan kalır")
    void concurrentDefaults() throws Exception {
        add("Ev", false);
        Callable<Integer> create = () -> post(body("Yeni", "\"isDefault\": true"))
                .expectBody().returnResult().getStatus().value();

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            assertThat(pool.invokeAll(List.of(create, create)).stream().map(Future::resultNow))
                    .containsExactly(201, 201);
        }

        assertThat(list()).hasSize(3);
        assertDefault("Yeni");
    }

    private static String body(String title, String extra) {
        return "{\"title\": \"%s\", \"location\": {\"latitude\": 41, \"longitude\": 29}, %s}".formatted(title, extra);
    }

    private ResponseSpec post(String json) {
        return me.post().uri(PATH).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private ResponseSpec patch(long id, String json) {
        return me.patch().uri(PATH + "/" + id).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private static ResponseSpec delete(RestTestClient client, long id) {
        return client.delete().uri(PATH + "/" + id).exchange();
    }

    private UserLocationResponse add(String title, boolean isDefault) {
        return post(body(title, "\"isDefault\": " + isDefault)).expectStatus().isCreated()
                .expectBody(UserLocationResponse.class).returnResult().getResponseBody();
    }

    private List<UserLocationResponse> list() {
        return me.get().uri(PATH).exchange().expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<UserLocationResponse>>() { })
                .returnResult().getResponseBody();
    }

    private void assertDefault(String title) {
        assertThat(list()).filteredOn(UserLocationResponse::isDefault)
                .extracting(UserLocationResponse::title).containsExactly(title);
    }

    private static void expectFieldError(ResponseSpec response, String field, String message) {
        response.expectStatus().isBadRequest().expectBody()
                .jsonPath("$.code").isEqualTo("VALIDATION_ERROR")
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].field").isEqualTo(field)
                .jsonPath("$.errors[0].message").isEqualTo(message);
    }
}
