package com.dustu.product;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.product.dto.CategoryResponse;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

class CategoryIT extends IntegrationTest {

    private static final String ADMIN = "/api/v1/admin/categories";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final String name = UUID.randomUUID().toString();
    private RestTestClient admin;

    @BeforeEach
    void signIn() {
        admin = as(accounts.create("ADMIN"));
    }

    @Test
    @DisplayName("G-24: üst ve alt kategori eklenir")
    void createsCategories() {
        long top = create(name, null);

        post("{\"name\": \" Süt \", \"icon\": \"milk\", \"parentId\": %d}".formatted(top))
                .expectStatus().isCreated().expectBody()
                .jsonPath("$.length()").isEqualTo(6)
                .jsonPath("$.id").isNumber()
                .jsonPath("$.name").isEqualTo("Süt")
                .jsonPath("$.icon").isEqualTo("milk")
                .jsonPath("$.parentId").isEqualTo(top)
                .jsonPath("$.isActive").isEqualTo(true)
                .jsonPath("$.children").isEqualTo(List.of());
        expectError(post("{\"name\": null}"), 400, "VALIDATION_ERROR");
        post("{\"name\": \"x\", \"parentId\": %d}".formatted(Long.MAX_VALUE)).expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors[0].field").isEqualTo("parentId")
                .jsonPath("$.errors[0].message").isEqualTo("Kategori bulunamadı.");
    }

    @Test
    @DisplayName("K-12: üçüncü seviye oluşturulamaz")
    void rejectsThirdLevel() {
        long top = create(name, null);
        long child = create("Alt", top);
        long other = create(name + " 2", null);

        expectError(post("{\"name\": \"x\", \"parentId\": %d}".formatted(child)), 409, "CATEGORY_DEPTH_EXCEEDED");
        for (long parent : List.of(top, other)) {
            expectError(patch(top, "{\"parentId\": %d}".formatted(parent)), 409, "CATEGORY_DEPTH_EXCEEDED");
        }
        expectError(patch(other, "{\"parentId\": %d}".formatted(child)), 409, "CATEGORY_DEPTH_EXCEEDED");
    }

    @Test
    @DisplayName("G-24: yalnızca gönderilen alanlar değişir, parentId null kategoriyi üst seviyeye çıkarır")
    void updatesOnlySentFields() {
        long top = create(name, null);
        long child = create("Alt", top);

        patch(child, "{\"icon\": \"leaf\"}").expectStatus().isOk();
        patch(child, "{\"isActive\": false}").expectStatus().isOk().expectBody()
                .jsonPath("$.name").isEqualTo("Alt")
                .jsonPath("$.icon").isEqualTo("leaf")
                .jsonPath("$.parentId").isEqualTo(top)
                .jsonPath("$.isActive").isEqualTo(false);
        patch(top, "{\"name\": \"%s\"}".formatted(name + " yeni")).expectStatus().isOk().expectBody()
                .jsonPath("$.children[0].id").isEqualTo(child);
        patch(child, "{\"parentId\": null, \"name\": \"%s\", \"icon\": null}".formatted(name))
                .expectStatus().isOk().expectBody()
                .jsonPath("$.parentId").isEmpty()
                .jsonPath("$.icon").isEmpty();

        for (String invalid : List.of("{\"name\": null}", "{\"isActive\": null}")) {
            expectError(patch(child, invalid), 400, "VALIDATION_ERROR");
        }
        expectError(patch(Long.MAX_VALUE, "{}"), 404, "NOT_FOUND");
    }

    @Test
    @DisplayName("Aynı ad aynı seviyede bir kez, başka üst kategorinin altında yeniden kullanılır")
    void nameIsUniquePerLevel() {
        long top = create(name, null);
        long other = create(name + " 2", null);
        long child = create("Alt", top);
        long sameNameElsewhere = create("Alt", other);

        expectError(post("{\"name\": \"%s\"}".formatted(name)), 409, "CATEGORY_NAME_EXISTS");
        expectError(post("{\"name\": \"Alt\", \"parentId\": %d}".formatted(top)), 409, "CATEGORY_NAME_EXISTS");
        expectError(patch(other, "{\"name\": \"%s\"}".formatted(name)), 409, "CATEGORY_NAME_EXISTS");
        expectError(patch(sameNameElsewhere, "{\"parentId\": %d}".formatted(top)), 409, "CATEGORY_NAME_EXISTS");
        patch(child, "{\"name\": \"Alt\"}").expectStatus().isOk();
    }

    @Test
    @DisplayName("G-24: yalnızca boş kategori silinir")
    void deletesOnlyUnused() {
        long top = create(name, null);
        long child = create("Alt", top);
        jdbcTemplate.update("INSERT INTO products (seller_id, category_id, name, unit) VALUES (?, ?, 'Süt', 'KG')",
                accounts.create("SELLER").id(), child);

        expectError(delete(top), 409, "CATEGORY_IN_USE");
        expectError(delete(child), 409, "CATEGORY_IN_USE");
        jdbcTemplate.update("DELETE FROM products WHERE category_id = ?", child);
        delete(child).expectStatus().isNoContent();
        delete(top).expectStatus().isNoContent();
        expectError(delete(top), 404, "NOT_FOUND");
    }

    @Test
    @DisplayName("Aynı anda eklenen aynı addan yalnızca biri kaydolur")
    void concurrentSameName() throws Exception {
        Callable<Integer> create = () -> status(post("{\"name\": \"%s\"}".formatted(name)));

        assertThat(together(create, create)).containsExactlyInAnyOrder(201, 409);
    }

    @Test
    @DisplayName("K-12: aynı anda gelen iki taşıma üçüncü seviye oluşturamaz")
    void concurrentMoves() throws Exception {
        long first = create(name, null);
        long second = create(name + " 2", null);

        assertThat(together(
                () -> status(patch(first, "{\"parentId\": %d}".formatted(second))),
                () -> status(patch(second, "{\"parentId\": %d}".formatted(first)))))
                .containsExactlyInAnyOrder(200, 409);
    }

    @Test
    @DisplayName("G-02: kapalı kategoriler ve kapalı üst kategorinin altları herkese açık listede yoktur")
    void publicListHidesInactive() {
        long top = create(name, null);
        long open = create("Açık", top);
        long closed = create("Kapalı", top);
        patch(closed, "{\"isActive\": false}").expectStatus().isOk();

        assertThat(find(client, "/api/v1/categories", top).children())
                .extracting(CategoryResponse::id).containsExactly(open);
        assertThat(find(admin, ADMIN, top).children())
                .extracting(CategoryResponse::id).containsExactly(open, closed);

        patch(top, "{\"isActive\": false}").expectStatus().isOk();
        assertThat(list(client, "/api/v1/categories")).extracting(CategoryResponse::id).doesNotContain(top, open);
        assertThat(find(admin, ADMIN, top).children()).hasSize(2);
    }

    @Test
    @DisplayName("Kategoriler Türkçe alfabeye göre sıralanır")
    void sortsInTurkish() {
        long top = create(name, null);
        List<String> sorted = List.of("Cam", "Çanta", "Dantel", "Irmak", "İncir", "Oya", "Örtü", "Şal", "Tül");
        for (String child : List.of("Tül", "İncir", "Çanta", "Örtü", "Dantel", "Şal", "Irmak", "Cam", "Oya")) {
            create(child, top);
        }

        assertThat(find(client, "/api/v1/categories", top).children())
                .extracting(CategoryResponse::name).containsExactlyElementsOf(sorted);
        assertThat(list(client, "/api/v1/categories")).extracting(CategoryResponse::name).containsSubsequence(
                "Elektronik", "Ev ve Yaşam", "Gıda ve Market", "Giyim", "Kırtasiye ve Oyuncak",
                "Kozmetik ve Kişisel Bakım", "Spor ve Outdoor", "Yapı ve Hırdavat");
    }

    @ParameterizedTest
    @DisplayName("K-25: müşteri ve satıcı kategori yönetiminde 403 alır")
    @ValueSource(strings = {"CUSTOMER", "SELLER"})
    void onlyAdminsAllowed(String role) {
        long id = create(name, null);
        RestTestClient other = as(accounts.create(role));

        expectError(other.get().uri(ADMIN).exchange(), 403, "FORBIDDEN");
        expectError(send(other, HttpMethod.POST, ADMIN, "{}"), 403, "FORBIDDEN");
        expectError(send(other, HttpMethod.PATCH, ADMIN + "/" + id, "{}"), 403, "FORBIDDEN");
        expectError(other.delete().uri(ADMIN + "/" + id).exchange(), 403, "FORBIDDEN");
    }

    private long create(String name, Long parentId) {
        return post("{\"name\": \"%s\", \"parentId\": %s}".formatted(name, parentId)).expectStatus().isCreated()
                .expectBody(CategoryResponse.class).returnResult().getResponseBody().id();
    }

    private ResponseSpec post(String json) {
        return send(admin, HttpMethod.POST, ADMIN, json);
    }

    private ResponseSpec patch(long id, String json) {
        return send(admin, HttpMethod.PATCH, ADMIN + "/" + id, json);
    }

    private ResponseSpec delete(long id) {
        return admin.delete().uri(ADMIN + "/" + id).exchange();
    }

    private static List<CategoryResponse> list(RestTestClient client, String path) {
        return client.get().uri(path).exchange().expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<CategoryResponse>>() { })
                .returnResult().getResponseBody();
    }

    private static CategoryResponse find(RestTestClient client, String path, long id) {
        return list(client, path).stream().filter(category -> category.id() == id).findFirst().orElseThrow();
    }

    private static List<Integer> together(Callable<Integer> first, Callable<Integer> second) throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            return pool.invokeAll(List.of(first, second)).stream().map(Future::resultNow).toList();
        }
    }

    private static int status(ResponseSpec response) {
        return response.expectBody().returnResult().getStatus().value();
    }

    private static ResponseSpec send(RestTestClient client, HttpMethod method, String path, String json) {
        return client.method(method).uri(path).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private static void expectError(ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
    }
}
