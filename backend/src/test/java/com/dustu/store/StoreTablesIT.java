package com.dustu.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.dustu.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

class StoreTablesIT extends IntegrationTest {

    private static final String STORE_INSERT = """
            INSERT INTO stores (owner_id, name, phone, address, location, status)
            VALUES (?, 'Market', ?, 'Kadıköy', 'SRID=4326;POINT(28.97 41.01)', ?)""";
    private static final String APPLICATION_INSERT = """
            INSERT INTO store_applications
                (store_id, tax_number, status, rejection_reason, reviewed_by, reviewed_at)
            VALUES (?, ?, ?, ?, ?, ?::timestamptz)""";
    private static final String TIME = "2027-01-01T00:00:00Z";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long userId;
    private long storeId;

    @BeforeEach
    void createStore() {
        userId = accounts.create("SELLER").id();
        storeId = jdbcTemplate.queryForObject(
                STORE_INSERT + " RETURNING id", Long.class, userId, "0216 000 00 00", "PENDING");
    }

    @ParameterizedTest(name = "{0}: {1}, {2}")
    @DisplayName("K-02: telefon yalnızca kapanmış mağazada boştur, bilinmeyen durum reddedilir")
    @CsvSource(nullValues = "-", value = {
            "ck_store_phone, -, PENDING", "ck_store_phone, -, APPROVED", "ck_store_phone, -, SUSPENDED",
            "ck_store_phone, 02160000000, CLOSED", "ck_store_status, 02160000000, OPEN"})
    void invalidStoreIsRejected(String constraint, String phone, String status) {
        expectRejected(constraint, STORE_INSERT, userId, phone, status);
    }

    @Test
    @DisplayName("Kapanmış mağaza telefonsuz kaydedilir")
    void closedStoreHasNoPhone() {
        assertThatCode(() -> jdbcTemplate.update(STORE_INSERT, userId, null, "CLOSED")).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0}: {1}, {2}, {3}, {4}")
    @DisplayName("K-08: hatalı başvuru satırı reddedilir")
    @CsvSource(nullValues = "-", value = {
            "ck_store_application_status, OPEN, -, true, " + TIME,
            "ck_store_application_rejection, REJECTED, -, true, " + TIME,
            "ck_store_application_rejection, APPROVED, neden, true, " + TIME,
            "ck_store_application_rejection, PENDING, neden, false, -",
            "ck_store_application_review, PENDING, -, true, -",
            "ck_store_application_review, PENDING, -, false, " + TIME,
            "ck_store_application_review, APPROVED, -, false, " + TIME,
            "ck_store_application_review, REJECTED, neden, true, -"})
    void invalidApplicationIsRejected(
            String constraint, String status, String reason, boolean reviewed, String reviewedAt) {
        expectRejected(constraint, APPLICATION_INSERT,
                storeId, "1234567890", status, reason, reviewed ? userId : null, reviewedAt);
    }

    @ParameterizedTest
    @DisplayName("Vergi numarası 10 ya da 11 rakamdır")
    @ValueSource(strings = {"123456789", "123456789a", ""})
    void invalidTaxNumberIsRejected(String taxNumber) {
        expectRejected("ck_store_application_tax_number", APPLICATION_INSERT,
                storeId, taxNumber, "PENDING", null, null, null);
    }

    @Test
    @DisplayName("Mağazanın tek bekleyen başvurusu olur, mağaza silinince başvuruları da silinir")
    void singlePendingApplication() {
        jdbcTemplate.update(APPLICATION_INSERT, storeId, "1234567890", "REJECTED", "neden", userId, TIME);
        jdbcTemplate.update(APPLICATION_INSERT, storeId, "12345678901", "PENDING", null, null, null);
        expectRejected("ux_store_application_pending", APPLICATION_INSERT,
                storeId, "1234567890", "PENDING", null, null, null);

        jdbcTemplate.update("DELETE FROM stores WHERE id = ?", storeId);

        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM store_applications WHERE store_id = ?", Integer.class, storeId)).isZero();
    }

    @Test
    @DisplayName("Mağazası olan kullanıcının satırı silinemez")
    void ownerCannotBeDeleted() {
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", userId);
        expectRejected("fk_stores_owner_id", "DELETE FROM users WHERE id = ?", userId);
    }

    private void expectRejected(String constraint, String sql, Object... args) {
        DataAccessException error =
                catchThrowableOfType(DataAccessException.class, () -> jdbcTemplate.update(sql, args));

        assertThat(error).as("reddedilmedi").isNotNull();
        assertThat(((PSQLException) error.getMostSpecificCause()).getServerErrorMessage().getConstraint())
                .isEqualTo(constraint);
    }
}
