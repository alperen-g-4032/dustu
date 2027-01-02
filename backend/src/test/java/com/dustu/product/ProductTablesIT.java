package com.dustu.product;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.DatabaseTest;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.transaction.annotation.Transactional;

class ProductTablesIT extends DatabaseTest {

    private static final String CATEGORY = "INSERT INTO categories (name, parent_id) VALUES (?, ?)";
    private static final String PRODUCT =
            "INSERT INTO products (seller_id, category_id, name, unit) VALUES (?, ?, 'Süt', ?)";
    private static final String IMAGE =
            "INSERT INTO product_images (product_id, image_url, sort_order) VALUES (?, '/x.jpg', ?)";

    private final String name = UUID.randomUUID().toString();
    private long sellerId;
    private long categoryId;
    private long productId;

    @BeforeEach
    void createProduct() {
        sellerId = accounts.create("SELLER").id();
        categoryId = jdbcTemplate.queryForObject(CATEGORY + " RETURNING id", Long.class, name, null);
        productId = jdbcTemplate.queryForObject(
                PRODUCT + " RETURNING id", Long.class, sellerId, categoryId, "PIECE");
    }

    @Test
    @DisplayName("Sekiz üst kategori uygulamayla gelir")
    void seedsCategories() {
        assertThat(jdbcTemplate.queryForList(
                "SELECT name FROM categories WHERE is_active AND parent_id IS NULL ORDER BY id LIMIT 8", String.class))
                .containsExactly("Gıda ve Market", "Giyim", "Elektronik", "Ev ve Yaşam", "Kozmetik ve Kişisel Bakım",
                        "Kırtasiye ve Oyuncak", "Yapı ve Hırdavat", "Spor ve Outdoor");
    }

    @Test
    @DisplayName("Kategori adı kendi seviyesinde benzersizdir")
    void categoryNameIsUniquePerLevel() {
        jdbcTemplate.update(CATEGORY, name, categoryId);

        expectRejected("ux_category_name", CATEGORY, name, null);
        expectRejected("ux_category_name", CATEGORY, name, categoryId);
    }

    @Test
    @DisplayName("Kategori kendisinin üst kategorisi olamaz, kullanılan kategori silinemez")
    void categoryReferences() {
        expectRejected("ck_category_parent", "UPDATE categories SET parent_id = id WHERE id = ?", categoryId);
        expectRejected("fk_products_category_id", "DELETE FROM categories WHERE id = ?", categoryId);
        jdbcTemplate.update("DELETE FROM products WHERE id = ?", productId);
        jdbcTemplate.update(CATEGORY, name, categoryId);
        expectRejected("fk_categories_parent_id", "DELETE FROM categories WHERE id = ?", categoryId);
    }

    @Test
    @DisplayName("Ürün etkin başlar, birimi üç değerden biridir, satıcısı silinemez")
    void productConstraints() {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT is_active FROM products WHERE id = ?", Boolean.class, productId)).isTrue();
        expectRejected("ck_product_unit", PRODUCT, sellerId, categoryId, "LITRE");
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", sellerId);
        expectRejected("fk_products_seller_id", "DELETE FROM users WHERE id = ?", sellerId);
    }

    @ParameterizedTest
    @DisplayName("K-11: fotoğraf sırası 1 ile 5 arasındadır")
    @ValueSource(ints = {0, 6})
    void imageOrderRange(int order) {
        expectRejected("ck_product_image_order", IMAGE, productId, order);
    }

    @Test
    @DisplayName("K-11: aynı sırada iki fotoğraf olmaz, ürün silinince fotoğrafları da silinir")
    void imageOrderIsUnique() {
        jdbcTemplate.update(IMAGE, productId, 1);
        expectRejected("ux_product_image_order", IMAGE, productId, 1);

        jdbcTemplate.update("DELETE FROM products WHERE id = ?", productId);

        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM product_images WHERE product_id = ?", Integer.class, productId)).isZero();
    }

    @Test
    @Transactional
    @DisplayName("Fotoğraf sırası işlemin sonunda denetlenir, iki fotoğraf yer değiştirebilir")
    void imageOrderIsDeferred() {
        jdbcTemplate.update(IMAGE, productId, 1);
        jdbcTemplate.update(IMAGE, productId, 2);

        jdbcTemplate.update("UPDATE product_images SET sort_order = 2 WHERE product_id = ? AND sort_order = 1 "
                + "AND id = (SELECT min(id) FROM product_images WHERE product_id = ?)", productId, productId);
        jdbcTemplate.update("UPDATE product_images SET sort_order = 1 WHERE "
                + "id = (SELECT max(id) FROM product_images WHERE product_id = ?)", productId);

        jdbcTemplate.execute("SET CONSTRAINTS ALL IMMEDIATE");
    }
}
