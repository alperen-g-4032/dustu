package com.dustu.product;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.TestAccounts.Account;
import com.dustu.product.dto.SellerProductResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

class SellerProductIT extends IntegrationTest {

    private static final String PATH = "/api/v1/seller/products";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final String tag = UUID.randomUUID().toString();
    private RestTestClient me;
    private long top;
    private long child;

    @BeforeEach
    void signIn() {
        Account seller = accounts.create("CUSTOMER", "SELLER");
        addStore(seller, "APPROVED");
        me = as(seller);
        top = addCategory(tag, null);
        child = addCategory("Süt ürünleri", top);
    }

    @Test
    @DisplayName("G-17: ürün etkin olarak oluşur, hatalı alanlar birlikte döner")
    void createsProduct() {
        send(me, HttpMethod.POST, PATH, """
                {"name": " Süt ", "categoryId": %d, "description": "Günlük", "brand": "Çiftlik", "unit": "PIECE"}"""
                .formatted(child)).expectStatus().isCreated().expectBody()
                .jsonPath("$.length()").isEqualTo(10)
                .jsonPath("$.id").isNumber()
                .jsonPath("$.name").isEqualTo("Süt")
                .jsonPath("$.description").isEqualTo("Günlük")
                .jsonPath("$.brand").isEqualTo("Çiftlik")
                .jsonPath("$.unit").isEqualTo("PIECE")
                .jsonPath("$.categoryId").isEqualTo(child)
                .jsonPath("$.categoryName").isEqualTo("Süt ürünleri")
                .jsonPath("$.images").isEqualTo(List.of())
                .jsonPath("$.isActive").isEqualTo(true)
                .jsonPath("$.createdAt").isNotEmpty();

        send(me, HttpMethod.POST, PATH, "{\"unit\": \"LITRE\", \"brand\": \"" + "a".repeat(81) + "\"}")
                .expectStatus().isBadRequest().expectBody().json("""
                {"code": "VALIDATION_ERROR", "errors": [
                  {"field": "brand", "message": "En fazla 80 karakter olabilir."},
                  {"field": "categoryId", "message": "Bu alan zorunlu."},
                  {"field": "name", "message": "Bu alan zorunlu."},
                  {"field": "unit", "message": "Geçersiz değer."}]}""");
    }

    @Test
    @DisplayName("K-10: onaylı mağazası olmayan satıcı ürün ekleyemez, biri onaylıysa ekler")
    void needsApprovedStore() {
        Account seller = accounts.create("SELLER");
        expectError(create(as(seller), "Süt", child), 409, "NO_APPROVED_STORE");
        addStore(seller, "PENDING");
        addStore(seller, "SUSPENDED");
        expectError(create(as(seller), "Süt", child), 409, "NO_APPROVED_STORE");
        expectError(create(as(seller), "Süt", Long.MAX_VALUE), 409, "NO_APPROVED_STORE");

        addStore(seller, "APPROVED");
        create(as(seller), "Süt", child).expectStatus().isCreated();
    }

    @Test
    @DisplayName("G-17: üst kategori seçilebilir, olmayan ya da kapalı kategori seçilemez")
    void checksCategory() {
        create(me, "Süt", top).expectStatus().isCreated();
        create(me, "Süt", Long.MAX_VALUE).expectStatus().isBadRequest().expectBody()
                .jsonPath("$.errors[0].field").isEqualTo("categoryId")
                .jsonPath("$.errors[0].message").isEqualTo("Kategori bulunamadı.");

        setActive(child, false);
        expectError(create(me, "Süt", child), 409, "CATEGORY_INACTIVE");
        setActive(child, true);
        setActive(top, false);
        expectError(create(me, "Süt", child), 409, "CATEGORY_INACTIVE");
        expectError(create(me, "Süt", top), 409, "CATEGORY_INACTIVE");
    }

    @Test
    @DisplayName("G-17: yalnızca gönderilen alanlar değişir, kategorisi kapanan ürün düzenlenir")
    void updatesOnlySentFields() {
        long id = id(send(me, HttpMethod.POST, PATH, """
                {"name": "Süt", "categoryId": %d, "description": "Günlük", "brand": "Çiftlik", "unit": "PIECE"}"""
                .formatted(child)));
        setActive(child, false);

        patch(id, "{\"name\": \"Yoğurt\", \"unit\": \"KG\", \"isActive\": false, \"categoryId\": %d}".formatted(child))
                .expectStatus().isOk();
        SellerProductResponse product = get(id);
        assertThat(product.name()).isEqualTo("Yoğurt");
        assertThat(product.unit().name()).isEqualTo("KG");
        assertThat(product.isActive()).isFalse();
        assertThat(product.description()).isEqualTo("Günlük");
        assertThat(product.brand()).isEqualTo("Çiftlik");

        patch(id, "{\"description\": null, \"brand\": \" \", \"categoryId\": %d}".formatted(top))
                .expectStatus().isOk().expectBody().jsonPath("$.categoryName").isEqualTo(tag);
        assertThat(get(id).description()).isNull();
        assertThat(get(id).brand()).isNull();
        expectError(patch(id, "{\"categoryId\": %d}".formatted(child)), 409, "CATEGORY_INACTIVE");
        for (String field : List.of("name", "categoryId", "unit", "isActive")) {
            expectError(patch(id, "{\"%s\": null}".formatted(field)), 400, "VALIDATION_ERROR");
        }
    }

    @Test
    @DisplayName("G-17: yeni ürün önce gelir; arama, kategori ve durum filtreleri birlikte çalışır")
    void listsAndFilters() {
        long other = addCategory(tag + " 2", null);
        long milk = id(create(me, "İçim SÜT", child));
        long cheese = id(create(me, "Peynir", top));
        long shirt = id(create(me, "Gömlek", other));
        patch(cheese, "{\"brand\": \"IŞIK süt\"}").expectStatus().isOk();
        patch(milk, "{\"isActive\": false}").expectStatus().isOk();
        Account stranger = accounts.create("SELLER");
        addStore(stranger, "APPROVED");
        create(as(stranger), "Süt", child).expectStatus().isCreated();

        expectIds("", shirt, cheese, milk);
        expectIds("?size=1&page=1", cheese);
        expectIds("?q=süt", cheese, milk);
        expectIds("?q=ışık", cheese);
        expectIds("?q=_");
        expectIds("?categoryId=" + top, cheese, milk);
        expectIds("?categoryId=" + child, milk);
        expectIds("?categoryId=" + Long.MAX_VALUE);
        expectIds("?isActive=false", milk);
        expectIds("?isActive=true&q=süt&categoryId=" + top, cheese);
        expectError(me.get().uri(PATH + "?isActive=belki").exchange(), 400, "VALIDATION_ERROR");
    }

    @Test
    @DisplayName("G-17: ürün silinir, kategorisi kalır")
    void deletesProduct() {
        long id = id(create(me, "Süt", child));

        me.delete().uri(PATH + "/" + id).exchange().expectStatus().isNoContent();

        expectError(me.get().uri(PATH + "/" + id).exchange(), 404, "NOT_FOUND");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM categories WHERE id = ?", Integer.class, child)).isEqualTo(1);
    }

    @Test
    @DisplayName("Başka satıcının ürünü 404 döner ve değişmez")
    void othersProductIsNotFound() {
        long id = id(create(me, "Süt", child));
        RestTestClient other = as(accounts.create("SELLER"));

        expectError(other.get().uri(PATH + "/" + id).exchange(), 404, "NOT_FOUND");
        expectError(send(other, HttpMethod.PATCH, PATH + "/" + id, "{\"name\": \"x\"}"), 404, "NOT_FOUND");
        expectError(other.delete().uri(PATH + "/" + id).exchange(), 404, "NOT_FOUND");

        assertThat(get(id).name()).isEqualTo("Süt");
    }

    @ParameterizedTest
    @DisplayName("K-25: müşteri ve yönetici satıcı adreslerinde 403 alır")
    @ValueSource(strings = {"CUSTOMER", "ADMIN"})
    void onlySellersAllowed(String role) {
        String product = PATH + "/" + id(create(me, "Süt", child));
        RestTestClient other = as(accounts.create(role));

        expectError(send(other, HttpMethod.POST, PATH, "{}"), 403, "FORBIDDEN");
        expectError(other.get().uri(PATH).exchange(), 403, "FORBIDDEN");
        expectError(other.get().uri(product).exchange(), 403, "FORBIDDEN");
        expectError(send(other, HttpMethod.PATCH, product, "{}"), 403, "FORBIDDEN");
        expectError(other.delete().uri(product).exchange(), 403, "FORBIDDEN");
    }

    private void addStore(Account owner, String status) {
        jdbcTemplate.update("""
                INSERT INTO stores (owner_id, name, phone, address, location, status)
                VALUES (?, 'Market', '02160000000', 'Kadıköy', 'SRID=4326;POINT(28.97 41.01)', ?)""",
                owner.id(), status);
    }

    private long addCategory(String name, Long parentId) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO categories (name, parent_id) VALUES (?, ?) RETURNING id", Long.class, name, parentId);
    }

    private void setActive(long category, boolean active) {
        jdbcTemplate.update("UPDATE categories SET is_active = ? WHERE id = ?", active, category);
    }

    private static ResponseSpec create(RestTestClient client, String name, long categoryId) {
        return send(client, HttpMethod.POST, PATH,
                "{\"name\": \"%s\", \"categoryId\": %d, \"unit\": \"PIECE\"}".formatted(name, categoryId));
    }

    private static long id(ResponseSpec response) {
        return response.expectStatus().isCreated()
                .expectBody(SellerProductResponse.class).returnResult().getResponseBody().id();
    }

    private SellerProductResponse get(long id) {
        return me.get().uri(PATH + "/" + id).exchange().expectStatus().isOk()
                .expectBody(SellerProductResponse.class).returnResult().getResponseBody();
    }

    private ResponseSpec patch(long id, String json) {
        return send(me, HttpMethod.PATCH, PATH + "/" + id, json);
    }

    private void expectIds(String parameters, Long... ids) {
        me.get().uri(PATH + parameters).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.items[*].id").value(List.class, found -> assertThat(((List<?>) found).stream()
                        .map(id -> ((Number) id).longValue())).containsExactly(ids));
    }

    private static ResponseSpec send(RestTestClient client, HttpMethod method, String path, String json) {
        return client.method(method).uri(path).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private static void expectError(ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
    }
}
