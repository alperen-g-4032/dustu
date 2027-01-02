package com.dustu.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.TestAccounts.Account;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

class SellerStoreIT extends IntegrationTest {

    private static final String PATH = "/api/v1/seller/stores";
    private static final String STORE = """
            {"name": "Güneş Market", "description": "Mahalle marketi", "phone": "+90 (216) 000-00-00",
             "address": "Kadıköy, İstanbul", "location": {"latitude": 41.01, "longitude": 28.97},
             "workingHours": {"TUESDAY": {"opens": "10:00", "closes": "23:59"},
                              "MONDAY": {"opens": "09:00", "closes": "18:30"}},
             "taxNumber": "1234567890"}""";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Account seller;
    private RestTestClient me;

    @BeforeEach
    void signIn() {
        seller = accounts.create("CUSTOMER", "SELLER");
        me = as(seller);
    }

    @Test
    @DisplayName("G-15: mağaza, bekleyen başvurusuyla birlikte oluşur")
    void createsStoreWithApplication() {
        send(me, HttpMethod.POST, PATH, STORE).expectStatus().isCreated().expectBody()
                .jsonPath("$.length()").isEqualTo(12)
                .jsonPath("$.name").isEqualTo("Güneş Market")
                .jsonPath("$.description").isEqualTo("Mahalle marketi")
                .jsonPath("$.phone").isEqualTo("+90 (216) 000-00-00")
                .jsonPath("$.address").isEqualTo("Kadıköy, İstanbul")
                .jsonPath("$.location.latitude").isEqualTo(41.01)
                .jsonPath("$.location.longitude").isEqualTo(28.97)
                .jsonPath("$.logoUrl").isEmpty()
                .jsonPath("$.workingHours").isEqualTo(Map.of(
                        "MONDAY", Map.of("opens", "09:00", "closes", "18:30"),
                        "TUESDAY", Map.of("opens", "10:00", "closes", "23:59")))
                .jsonPath("$.averageRating").isEmpty()
                .jsonPath("$.reviewCount").isEqualTo(0)
                .jsonPath("$.status").isEqualTo("PENDING")
                .jsonPath("$.lastApplication.length()").isEqualTo(6)
                .jsonPath("$.lastApplication.taxNumber").isEqualTo("1234567890")
                .jsonPath("$.lastApplication.status").isEqualTo("PENDING")
                .jsonPath("$.lastApplication.rejectionReason").isEmpty()
                .jsonPath("$.lastApplication.createdAt").isNotEmpty()
                .jsonPath("$.lastApplication.reviewedAt").isEmpty();
    }

    @Test
    @DisplayName("G-15: hatalı alanlar birlikte döner, hiçbir kayıt oluşmaz")
    void rejectsInvalidStore() {
        send(me, HttpMethod.POST, PATH, """
                {"phone": "abc", "location": {"latitude": 41}, "workingHours": {"PAZARTESI": {}}, "taxNumber": "1"}""")
                .expectStatus().isBadRequest().expectBody().json("""
                {"code": "VALIDATION_ERROR", "errors": [
                  {"field": "address", "message": "Bu alan zorunlu."},
                  {"field": "location.longitude", "message": "Bu alan zorunlu."},
                  {"field": "name", "message": "Bu alan zorunlu."},
                  {"field": "phone", "message": "Geçerli bir telefon numarası gir."},
                  {"field": "taxNumber", "message": "10 haneli vergi ya da 11 haneli kimlik numarası gir."},
                  {"field": "workingHours", "message": "Geçersiz değer."}]}""");

        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM stores WHERE owner_id = ?", Integer.class, seller.id())).isZero();
    }

    @ParameterizedTest
    @DisplayName("Telefon 7-20 karakterdir; rakam, boşluk, parantez, tire ve başta artı içerir")
    @CsvSource({"1234567, true", "+90 (216) 000-00-000, true", "123456, false", "+90 (216) 000-00-0000, false",
            "0216+0000000, false", "0216.000.00.00, false", "0216abc0000, false"})
    void checksPhone(String phone, boolean valid) {
        ResponseSpec response = patch(create(), "{\"phone\": \"" + phone + "\"}");
        if (valid) {
            response.expectStatus().isOk().expectBody().jsonPath("$.phone").isEqualTo(phone);
        } else {
            expectFieldError(response, "phone", "Geçerli bir telefon numarası gir.");
        }
    }

    @ParameterizedTest
    @DisplayName("Vergi numarası 10 ya da 11 rakamdır")
    @CsvSource({"1234567890, true", "12345678901, true", "123456789, false", "123456789012, false",
            "123456789a, false", "١٢٣٤٥٦٧٨٩٠, false"})
    void checksTaxNumber(String taxNumber, boolean valid) {
        ResponseSpec response = send(me, HttpMethod.POST, PATH, STORE.replace("1234567890", taxNumber));
        if (valid) {
            response.expectStatus().isCreated();
        } else {
            expectFieldError(response, "taxNumber", "10 haneli vergi ya da 11 haneli kimlik numarası gir.");
        }
    }

    @ParameterizedTest
    @DisplayName("Yanlış gün ya da saat biçimi reddedilir")
    @ValueSource(strings = {"{\"FUNDAY\": {\"opens\": \"09:00\", \"closes\": \"18:00\"}}", "{\"MONDAY\": null}",
            "{\"MONDAY\": {\"opens\": \"09:00\"}}", "{\"MONDAY\": {\"opens\": \"9:00\", \"closes\": \"18:00\"}}",
            "{\"MONDAY\": {\"opens\": \"09:00\", \"closes\": \"24:00\"}}",
            "{\"MONDAY\": {\"opens\": 9, \"closes\": 18}}", "\"her gün\"", "[]"})
    void rejectsMalformedWorkingHours(String hours) {
        long id = create();
        expectFieldError(patch(id, "{\"workingHours\": " + hours + "}"), "workingHours", "Geçersiz değer.");
        expectFieldError(send(me, HttpMethod.POST, PATH, STORE.replaceAll("(?s)\\{\"TUESDAY.*?}}", hours)),
                "workingHours", "Geçersiz değer.");
    }

    @ParameterizedTest
    @DisplayName("Kapanış açılıştan sonra olmalı")
    @CsvSource({"18:00, 09:00", "09:00, 09:00"})
    void closesAfterOpening(String opens, String closes) {
        expectFieldError(patch(create(), """
                {"workingHours": {"MONDAY": {"opens": "%s", "closes": "%s"}}}""".formatted(opens, closes)),
                "workingHours", "Kapanış açılıştan sonra olmalı.");
    }

    @Test
    @DisplayName("G-16: çalışma saatleri bütün haftayı değiştirir, isteğe bağlı alanlar boşalır")
    void replacesWeekAndClearsOptionalFields() {
        long id = create();

        patch(id, "{\"workingHours\": {\"SUNDAY\": {\"opens\": \"12:00\", \"closes\": \"14:00\"}}}")
                .expectStatus().isOk();
        get(id).expectBody().jsonPath("$.workingHours").isEqualTo(
                Map.of("SUNDAY", Map.of("opens", "12:00", "closes", "14:00")));

        patch(id, "{\"workingHours\": null, \"description\": \"\"}").expectStatus().isOk();
        get(id).expectBody().jsonPath("$.workingHours").isEmpty().jsonPath("$.description").isEmpty();
    }

    @Test
    @DisplayName("G-16: yalnızca gönderilen alanlar değişir, onaylı ve askıdaki mağazanın durumu korunur")
    void updatesOnlySentFields() {
        long id = create();
        for (String status : List.of("APPROVED", "SUSPENDED")) {
            setStatus(id, status);
            patch(id, "{\"name\": \"Yeni %s\"}".formatted(status)).expectStatus().isOk().expectBody()
                    .jsonPath("$.name").isEqualTo("Yeni " + status)
                    .jsonPath("$.status").isEqualTo(status);
        }
        patch(id, "{\"address\": \"Üsküdar\", \"location\": {\"latitude\": 41.5, \"longitude\": 29.5}}")
                .expectStatus().isOk();

        get(id).expectStatus().isOk().expectBody()
                .jsonPath("$.name").isEqualTo("Yeni SUSPENDED")
                .jsonPath("$.address").isEqualTo("Üsküdar")
                .jsonPath("$.location.latitude").isEqualTo(41.5)
                .jsonPath("$.phone").isEqualTo("+90 (216) 000-00-00")
                .jsonPath("$.description").isEqualTo("Mahalle marketi")
                .jsonPath("$.workingHours.MONDAY.opens").isEqualTo("09:00");
        for (String field : List.of("name", "phone", "address", "location")) {
            expectFieldError(patch(id, "{\"%s\": null}".formatted(field)), field, "Bu alan zorunlu.");
        }
    }

    @Test
    @DisplayName("G-15: reddedilen mağaza yeniden başvurur, eski başvuru geçmişte kalır")
    void reappliesAfterRejection() {
        long id = create();
        expectError(reapply(id), 409, "APPLICATION_ALREADY_PENDING");
        reject(id);
        get(id).expectBody()
                .jsonPath("$.lastApplication.status").isEqualTo("REJECTED")
                .jsonPath("$.lastApplication.rejectionReason").isEqualTo("Adres eksik")
                .jsonPath("$.lastApplication.reviewedAt").isNotEmpty();

        reapply(id).expectStatus().isCreated().expectBody()
                .jsonPath("$.status").isEqualTo("PENDING")
                .jsonPath("$.lastApplication.status").isEqualTo("PENDING")
                .jsonPath("$.lastApplication.taxNumber").isEqualTo("10987654321");

        assertThat(jdbcTemplate.queryForList(
                "SELECT status || ' ' || coalesce(rejection_reason, '') FROM store_applications WHERE store_id = ? ORDER BY id",
                String.class, id)).containsExactly("REJECTED Adres eksik", "PENDING ");
    }

    @ParameterizedTest
    @DisplayName("G-15: onaylı ya da askıdaki mağaza yeniden başvuramaz")
    @ValueSource(strings = {"APPROVED", "SUSPENDED"})
    void approvedStoreCannotReapply(String status) {
        long id = create();
        reject(id);
        setStatus(id, status);

        expectError(reapply(id), 409, "INVALID_STORE_STATUS");
    }

    @Test
    @DisplayName("Aynı anda gelen iki yeniden başvurudan yalnızca biri kaydolur")
    void concurrentReapply() throws Exception {
        long id = create();
        reject(id);
        Callable<Integer> reapply = () -> reapply(id).expectBody().returnResult().getStatus().value();

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            assertThat(pool.invokeAll(List.of(reapply, reapply)).stream().map(Future::resultNow))
                    .containsExactlyInAnyOrder(201, 409);
        }
    }

    @Test
    @DisplayName("G-16: liste sayfalıdır, eklenme sırasıyla yalnızca kendi mağazalarını ve son başvurularını içerir")
    void listsOwnStores() {
        me.get().uri(PATH).exchange().expectStatus().isOk().expectBody().json("""
                {"items": [], "page": 0, "size": 20, "totalItems": 0, "totalPages": 0}""");
        long first = create();
        long second = create();
        long third = create();
        createAs(as(accounts.create("SELLER")));
        reject(first);
        reapply(first).expectStatus().isCreated();
        reject(second);

        me.get().uri(PATH + "?size=2").exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.totalItems").isEqualTo(3)
                .jsonPath("$.totalPages").isEqualTo(2)
                .jsonPath("$.items.length()").isEqualTo(2)
                .jsonPath("$.items[0].id").isEqualTo(first)
                .jsonPath("$.items[0].lastApplication.status").isEqualTo("PENDING")
                .jsonPath("$.items[1].id").isEqualTo(second)
                .jsonPath("$.items[1].lastApplication.status").isEqualTo("REJECTED");
        me.get().uri(PATH + "?size=2&page=1").exchange().expectBody()
                .jsonPath("$.items.length()").isEqualTo(1)
                .jsonPath("$.items[0].id").isEqualTo(third);
    }

    @Test
    @DisplayName("G-16: mağaza başvurularıyla birlikte silinir")
    void deletesStore() {
        long id = create();

        me.delete().uri(PATH + "/" + id).exchange().expectStatus().isNoContent();

        expectError(get(id), 404, "NOT_FOUND");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM store_applications WHERE store_id = ?", Integer.class, id)).isZero();
    }

    @Test
    @DisplayName("Başka satıcının mağazası 404 döner ve değişmez")
    void othersStoreIsNotFound() {
        long id = create();
        RestTestClient other = as(accounts.create("SELLER"));

        expectError(other.get().uri(PATH + "/" + id).exchange(), 404, "NOT_FOUND");
        expectError(send(other, HttpMethod.PATCH, PATH + "/" + id, "{\"name\": \"x\"}"), 404, "NOT_FOUND");
        expectError(other.delete().uri(PATH + "/" + id).exchange(), 404, "NOT_FOUND");
        expectError(send(other, HttpMethod.POST, PATH + "/" + id + "/applications",
                "{\"taxNumber\": \"1234567890\"}"), 404, "NOT_FOUND");

        get(id).expectStatus().isOk().expectBody().jsonPath("$.name").isEqualTo("Güneş Market");
    }

    @ParameterizedTest
    @DisplayName("K-25: müşteri ve yönetici satıcı adreslerinde 403 alır")
    @ValueSource(strings = {"CUSTOMER", "ADMIN"})
    void onlySellersAllowed(String role) {
        String store = PATH + "/" + create();
        RestTestClient other = as(accounts.create(role));

        expectError(send(other, HttpMethod.POST, PATH, STORE), 403, "FORBIDDEN");
        expectError(other.get().uri(PATH).exchange(), 403, "FORBIDDEN");
        expectError(other.get().uri(store).exchange(), 403, "FORBIDDEN");
        expectError(send(other, HttpMethod.PATCH, store, "{}"), 403, "FORBIDDEN");
        expectError(other.delete().uri(store).exchange(), 403, "FORBIDDEN");
        expectError(send(other, HttpMethod.POST, store + "/applications", "{}"), 403, "FORBIDDEN");
    }

    private static ResponseSpec send(RestTestClient client, HttpMethod method, String path, String json) {
        return client.method(method).uri(path).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private long create() {
        return createAs(me);
    }

    private static long createAs(RestTestClient client) {
        Map<?, ?> store = send(client, HttpMethod.POST, PATH, STORE).expectStatus().isCreated()
                .expectBody(Map.class).returnResult().getResponseBody();
        return ((Number) store.get("id")).longValue();
    }

    private ResponseSpec get(long id) {
        return me.get().uri(PATH + "/" + id).exchange();
    }

    private ResponseSpec patch(long id, String json) {
        return send(me, HttpMethod.PATCH, PATH + "/" + id, json);
    }

    private ResponseSpec reapply(long id) {
        return send(me, HttpMethod.POST, PATH + "/" + id + "/applications", "{\"taxNumber\": \"10987654321\"}");
    }

    private void setStatus(long id, String status) {
        jdbcTemplate.update("UPDATE stores SET status = ? WHERE id = ?", status, id);
    }

    private void reject(long id) {
        jdbcTemplate.update("""
                UPDATE store_applications SET status = 'REJECTED', rejection_reason = 'Adres eksik',
                    reviewed_by = ?, reviewed_at = now()
                WHERE store_id = ? AND status = 'PENDING'""", seller.id(), id);
    }

    private static void expectError(ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
    }

    private static void expectFieldError(ResponseSpec response, String field, String message) {
        response.expectStatus().isBadRequest().expectBody()
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].field").isEqualTo(field)
                .jsonPath("$.errors[0].message").isEqualTo(message);
    }
}
