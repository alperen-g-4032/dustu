package com.dustu.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.common.web.LocationDto;
import java.net.URI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@Import(CommonTestController.class)
class CommonWebIT extends IntegrationTest {

    private static final String REQUIRED = "Bu alan zorunlu.";
    private static final String INVALID = "Geçersiz değer.";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private RestTestClient client;

    @BeforeEach
    void signIn() {
        client = as(accounts.create());
    }

    @Test
    @DisplayName("Olmayan adres ve olmayan kayıt 404 döner")
    void notFound() {
        for (String path : new String[] {"/yok", "/error", "/test/5"}) {
            expectProblem(get(path), 404, """
                    {"type": "about:blank", "title": "Not Found", "status": 404,
                     "detail": "Kayıt bulunamadı.", "code": "NOT_FOUND"}""");
        }
    }

    @Test
    @DisplayName("Yanlış metot 405 döner")
    void methodNotAllowed() {
        expectProblem(client.delete().uri("/test").exchange(), 405, """
                {"type": "about:blank", "title": "Method Not Allowed", "status": 405,
                 "detail": "Bu adres bu işlemi desteklemiyor.", "code": "METHOD_NOT_ALLOWED"}""");
    }

    @Test
    @DisplayName("JSON olmayan gövde 415 döner")
    void unsupportedMediaType() {
        expectProblem(client.post().uri("/test").contentType(MediaType.TEXT_PLAIN).body("x").exchange(), 415, """
                {"type": "about:blank", "title": "Unsupported Media Type", "status": 415,
                 "detail": "İstek biçimi desteklenmiyor.", "code": "UNSUPPORTED_MEDIA_TYPE"}""");
    }

    @Test
    @DisplayName("Hatalı alanların hepsi birlikte döner")
    void returnsAllInvalidFields() {
        expectInvalid(post("""
                {"rating": 6, "location": {"latitude": 90.5}, "ids": [1, null]}"""), """
                [{"field": "color", "message": "%1$s"},
                 {"field": "ids", "message": "%1$s"},
                 {"field": "location.latitude", "message": "-90 ile 90 arasında olmalı."},
                 {"field": "location.longitude", "message": "%1$s"},
                 {"field": "name", "message": "%1$s"},
                 {"field": "rating", "message": "1 ile 5 arasında olmalı."}]""".formatted(REQUIRED));
    }

    @Test
    @DisplayName("Tür hatalarıyla kural hataları birlikte döner")
    void returnsTypeAndRuleErrorsTogether() {
        expectInvalid(post("""
                {"color": "GREEN", "rating": 4.5, "ids": [1, "x"], "location": {"latitude": "a", "longitude": 200}}"""), """
                [{"field": "color", "message": "%1$s"},
                 {"field": "ids", "message": "%1$s"},
                 {"field": "location.latitude", "message": "%1$s"},
                 {"field": "location.longitude", "message": "-180 ile 180 arasında olmalı."},
                 {"field": "name", "message": "%2$s"},
                 {"field": "rating", "message": "%1$s"}]""".formatted(INVALID, REQUIRED));
    }

    @Test
    @DisplayName("Birkaç kurala uymayan alan, tabloda önce yazan metni döner")
    void returnsFirstMessageOfField() {
        expectInvalid(post("""
                {"name": "ÇOK UZUN BİR METİN", "color": "RED"}"""), """
                [{"field": "name", "message": "En fazla 10 karakter olabilir."}]""");
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Alanı belli olmayan bozuk gövdede errors boştur")
    @ValueSource(strings = {"{\"name\": ", "{\"rating\": \"x\", ", "[]", "5", ""})
    void malformedBody(String body) {
        expectInvalid(post(body), "[]");
    }

    @ParameterizedTest(name = "{0}: {1}")
    @DisplayName("Yanlış türdeki değer çevrilmeden reddedilir")
    @CsvSource(delimiter = '|', value = {
            "name | 5", "name | {}", "color | 0", "color | \"GREEN\"", "rating | 4.5", "rating | 4.0",
            "rating | \"4\"", "rating | true", "rating | 99999999999", "ids | 5", "location | \"x\""})
    void wrongType(String field, String value) {
        String json = "{\"%s\": %s, %s}".formatted(field, value, switch (field) {
                    case "name" -> "\"color\": \"RED\"";
                    case "color" -> "\"name\": \"a\"";
                    default -> "\"name\": \"a\", \"color\": \"RED\"";
                });
        expectInvalid(post(json), "[{\"field\": \"%s\", \"message\": \"%s\"}]".formatted(field, INVALID));
    }

    @Test
    @DisplayName("Adresteki ve parametredeki yanlış değer alan hatası döner")
    void invalidPathAndParameters() {
        expectInvalid(get("/test/abc"), "[{\"field\": \"id\", \"message\": \"%s\"}]".formatted(INVALID));
        expectInvalid(get("/test/param?value=x"), "[{\"field\": \"value\", \"message\": \"%s\"}]".formatted(INVALID));
        expectInvalid(get("/test/param"), "[{\"field\": \"value\", \"message\": \"%s\"}]".formatted(REQUIRED));
        expectInvalid(get("/test/param?value=6"),
                "[{\"field\": \"value\", \"message\": \"1 ile 5 arasında olmalı.\"}]");
        expectInvalid(get("/test/list?page=-1&size=101&q=uzunmetin&color=GREEN"), """
                [{"field": "color", "message": "%1$s"},
                 {"field": "page", "message": "%1$s"},
                 {"field": "q", "message": "En fazla 5 karakter olabilir."},
                 {"field": "size", "message": "1 ile 100 arasında olmalı."}]""".formatted(INVALID));
    }

    @Test
    @DisplayName("Beklenmeyen hata 500 döner ve ayrıntısını göstermez")
    void unexpectedError() {
        expectInternalError(get("/test/unexpected"));
    }

    @Test
    @DisplayName("Tanınan kısıt kendi koduna, tanınmayan 500'e çevrilir")
    void constraintErrors() {
        get("/test/constraint/ck_common_test_known").expectStatus().isEqualTo(405)
                .expectBody().jsonPath("$.code").isEqualTo("METHOD_NOT_ALLOWED");
        expectInternalError(get("/test/constraint/ck_common_test_unknown"));
    }

    @Test
    @DisplayName("Sayfalama: varsayılanlar 0 ve 20, sınırlar 1 ve 100, boş sonuç []")
    void paging() {
        get("/test/list?q=%20%20").expectStatus().isOk().expectBody().json("""
                {"items": [], "page": 0, "size": 20, "totalItems": 0, "totalPages": 0}""", JsonCompareMode.STRICT);
        get("/test/list?size=1").expectStatus().isOk();
        get("/test/list?size=100").expectStatus().isOk();
        expectInvalid(get("/test/list?size=0"),
                "[{\"field\": \"size\", \"message\": \"1 ile 100 arasında olmalı.\"}]");
    }

    @Test
    @DisplayName("Metinlerin boşlukları silinir, boş metin null olur, şifre değişmez, bilinmeyen alan yok sayılır")
    void normalizesTexts() {
        post("""
                {"name": "  ali veli ", "color": "RED", "password": "  gizli ", "bilinmeyen": 1}""")
                .expectStatus().isOk().expectBody().json("""
                {"name": "ali veli", "color": "RED", "rating": null, "location": null, "ids": null,
                 "password": "  gizli "}""", JsonCompareMode.STRICT);
        expectInvalid(post("""
                {"name": "a\\u0000b", "color": "RED"}"""), "[{\"field\": \"name\", \"message\": \"%s\"}]".formatted(INVALID));
        expectInvalid(get("/test/list?q=a%00"), "[{\"field\": \"q\", \"message\": \"%s\"}]".formatted(INVALID));
        expectInvalid(post("""
                {"name": "   ", "color": "RED"}"""), "[{\"field\": \"name\", \"message\": \"%s\"}]".formatted(REQUIRED));
    }

    @ParameterizedTest(name = "{0}, {1}")
    @DisplayName("Konumun sınır değerleri kabul edilir")
    @CsvSource({"-90, -180", "90, 180"})
    void acceptsLocationLimits(double latitude, double longitude) {
        post("""
                {"name": "a", "color": "RED", "location": {"latitude": %s, "longitude": %s}}"""
                .formatted(latitude, longitude)).expectStatus().isOk();
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("Sınırın dışındaki konum reddedilir")
    @ValueSource(strings = {"-90.000001", "90.000001", "1e300", "\"NaN\""})
    void rejectsLocationOutsideLimits(String latitude) {
        expectInvalid(post("""
                {"name": "a", "color": "RED", "location": {"latitude": %s, "longitude": 1}}""".formatted(latitude)), """
                [{"field": "location.latitude", "message": "-90 ile 90 arasında olmalı."}]""");
    }

    @Test
    @DisplayName("Konum PostGIS'te enlem ve boylam yer değiştirmeden okunur")
    void postgisReadsLocation() {
        String point = new LocationDto(41.01, 28.97).toPoint().toText();

        assertThat(jdbcTemplate.queryForObject("SELECT ST_Y(?::geography::geometry)", Double.class, point))
                .isEqualTo(41.01);
        assertThat(jdbcTemplate.queryForObject("SELECT ST_X(?::geography::geometry)", Double.class, point))
                .isEqualTo(28.97);
    }

    @Test
    @DisplayName("PATCH: gönderilmeyen alan ile null gönderilen alan ayırt edilir")
    void patchDistinguishesAbsentAndNull() {
        expectPatched("{}", "{}");
        expectPatched("{\"note\": null}", "{\"note\": null}");
        expectPatched("{\"note\": \" \", \"name\": \" ali \"}", "{\"note\": null, \"name\": \"ali\"}");
    }

    @Test
    @DisplayName("PATCH: boş olamayan alana null gönderilemez, diğer kurallar da uygulanır")
    void patchValidatesSentFields() {
        expectInvalid(patch("{\"name\": null}"), "[{\"field\": \"name\", \"message\": \"%s\"}]".formatted(REQUIRED));
        expectInvalid(patch("{\"name\": \"çok uzun bir ad\", \"note\": 5}"), """
                [{"field": "name", "message": "En fazla 10 karakter olabilir."},
                 {"field": "note", "message": "%s"}]""".formatted(INVALID));
    }

    private ResponseSpec get(String uri) {
        return client.get().uri(URI.create(uri)).exchange();
    }

    private ResponseSpec post(String json) {
        return send(HttpMethod.POST, json);
    }

    private ResponseSpec patch(String json) {
        return send(HttpMethod.PATCH, json);
    }

    private ResponseSpec send(HttpMethod method, String json) {
        return client.method(method).uri("/test").contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private void expectPatched(String request, String response) {
        patch(request).expectStatus().isOk().expectBody().json(response, JsonCompareMode.STRICT);
    }

    private static void expectInvalid(ResponseSpec response, String errors) {
        expectProblem(response, 400, """
                {"type": "about:blank", "title": "Bad Request", "status": 400,
                 "detail": "Gönderilen bilgiler geçersiz.", "code": "VALIDATION_ERROR", "errors": %s}"""
                .formatted(errors));
    }

    private static void expectInternalError(ResponseSpec response) {
        expectProblem(response, 500, """
                {"type": "about:blank", "title": "Internal Server Error", "status": 500,
                 "detail": "Beklenmeyen bir hata oluştu.", "code": "INTERNAL_ERROR"}""");
    }

    /** Katı karşılaştırma, yanıtta fazladan alan (örneğin hata ayrıntısı) olmadığını da gösterir. */
    private static void expectProblem(ResponseSpec response, int status, String json) {
        response.expectStatus().isEqualTo(status)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().json(json, JsonCompareMode.STRICT);
    }
}
