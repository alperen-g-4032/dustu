package com.dustu.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.TestAccounts.Account;
import com.dustu.store.event.StoreStatusEvent;
import com.dustu.store.event.StoreStatusEvent.Change;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;
import org.springframework.transaction.event.TransactionalEventListener;

@Import(AdminStoreIT.EventRecorder.class)
class AdminStoreIT extends IntegrationTest {

    /** Bildirim modülü gibi, yalnızca işlem kaydedilince haber alır. */
    @TestComponent
    static class EventRecorder {

        final Queue<StoreStatusEvent> events = new ConcurrentLinkedQueue<>();

        @TransactionalEventListener
        void record(StoreStatusEvent event) {
            events.add(event);
        }
    }

    private static final String APPLICATIONS = "/api/v1/admin/store-applications";
    private static final String STORES = "/api/v1/admin/stores";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EventRecorder recorder;

    private Account admin;
    private Account seller;
    private RestTestClient adminClient;

    @BeforeEach
    void signIn() {
        admin = accounts.create("ADMIN");
        seller = accounts.create("CUSTOMER", "SELLER");
        adminClient = as(admin);
    }

    @Test
    @DisplayName("G-20: onay başvuruyu ve mağazayı onaylar, yöneticiyi ve zamanı kaydeder")
    void approvesApplication() {
        long store = createStore("Market");
        long application = applicationOf(store);
        clock.setTo(Instant.parse("2027-01-15T09:00:00Z"));
        adminClient = as(accounts.create("ADMIN"));

        post(application, "approve", null).expectStatus().isOk().expectBody()
                .jsonPath("$.length()").isEqualTo(8)
                .jsonPath("$.status").isEqualTo("APPROVED")
                .jsonPath("$.reviewedAt").isEqualTo("2027-01-15T09:00:00Z")
                .jsonPath("$.reviewedBy").isNumber()
                .jsonPath("$.store.status").isEqualTo("APPROVED");

        adminClient.get().uri(APPLICATIONS + "/" + application).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.taxNumber").isEqualTo("1234567890")
                .jsonPath("$.status").isEqualTo("APPROVED")
                .jsonPath("$.rejectionReason").isEmpty()
                .jsonPath("$.store.length()").isEqualTo(14)
                .jsonPath("$.store.id").isEqualTo(store)
                .jsonPath("$.store.phone").isEqualTo("02160000000")
                .jsonPath("$.store.ownerId").isEqualTo(seller.id())
                .jsonPath("$.store.ownerName").isEqualTo("Ayşe Yılmaz")
                .jsonPath("$.store.createdAt").isNotEmpty();
        assertThat(eventsOf(store))
                .containsExactly(new StoreStatusEvent(store, seller.id(), "Market", Change.APPROVED, null));
    }

    @Test
    @DisplayName("G-20, K-08: ret nedeni zorunludur, satıcı nedeni görür ve yeniden başvurur")
    void rejectsApplication() {
        long store = createStore("Market");
        long application = applicationOf(store);

        for (String invalid : List.of("{}", "{\"reason\": \" \"}", "{\"reason\": \"" + "a".repeat(501) + "\"}")) {
            expectError(post(application, "reject", invalid), 400, "VALIDATION_ERROR");
        }
        assertThat(eventsOf(store)).isEmpty();

        post(application, "reject", "{\"reason\": \"Adres eksik\"}").expectStatus().isOk().expectBody()
                .jsonPath("$.status").isEqualTo("REJECTED")
                .jsonPath("$.rejectionReason").isEqualTo("Adres eksik")
                .jsonPath("$.reviewedBy").isEqualTo(admin.id())
                .jsonPath("$.store.status").isEqualTo("PENDING");

        as(seller).get().uri("/api/v1/seller/stores/" + store).exchange().expectBody()
                .jsonPath("$.lastApplication.rejectionReason").isEqualTo("Adres eksik")
                .jsonPath("$.lastApplication.reviewedBy").doesNotExist();
        send(as(seller), HttpMethod.POST, "/api/v1/seller/stores/" + store + "/applications",
                "{\"taxNumber\": \"1234567890\"}").expectStatus().isCreated();
        assertThat(eventsOf(store)).containsExactly(
                new StoreStatusEvent(store, seller.id(), "Market", Change.REJECTED, "Adres eksik"));
    }

    @Test
    @DisplayName("G-20: sonuçlanmış başvuruya ikinci karar verilemez")
    void reviewedApplicationIsFinal() {
        long approved = applicationOf(createStore("Market"));
        long rejected = applicationOf(createStore("Market"));
        post(approved, "approve", null).expectStatus().isOk();
        post(rejected, "reject", "{\"reason\": \"x\"}").expectStatus().isOk();

        for (long application : List.of(approved, rejected)) {
            expectError(post(application, "approve", null), 409, "APPLICATION_ALREADY_REVIEWED");
            expectError(post(application, "reject", "{\"reason\": \"y\"}"), 409, "APPLICATION_ALREADY_REVIEWED");
        }
        expectError(post(Long.MAX_VALUE, "approve", null), 404, "NOT_FOUND");
    }

    @Test
    @DisplayName("G-20: aynı anda gelen iki karardan yalnızca ilki geçerli olur")
    void concurrentDecisions() throws Exception {
        long store = createStore("Market");
        long application = applicationOf(store);
        Callable<Integer> approve = () -> status(post(application, "approve", null));
        Callable<Integer> reject = () -> status(post(application, "reject", "{\"reason\": \"x\"}"));

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            assertThat(pool.invokeAll(List.of(approve, reject)).stream().map(Future::resultNow))
                    .containsExactlyInAnyOrder(200, 409);
        }

        assertThat(jdbcTemplate.queryForObject("""
                SELECT a.status || ' ' || s.status FROM store_applications a JOIN stores s ON s.id = a.store_id
                WHERE a.id = ?""", String.class, application)).isIn("APPROVED APPROVED", "REJECTED PENDING");
        assertThat(eventsOf(store)).hasSize(1);
    }

    @Test
    @DisplayName("G-20: başvurular eskiden yeniye gelir, duruma göre süzülür")
    void listsApplications() {
        long first = applicationOf(createStore("Bir"));
        long second = applicationOf(createStore("İki"));
        post(first, "approve", null).expectStatus().isOk();
        int pending = count("store_applications WHERE status = 'PENDING'");
        int all = count("store_applications");

        adminClient.get().uri(APPLICATIONS + "?status=PENDING&size=1&page=" + (pending - 1)).exchange()
                .expectStatus().isOk().expectBody()
                .jsonPath("$.totalItems").isEqualTo(pending)
                .jsonPath("$.items[0].id").isEqualTo(second)
                .jsonPath("$.items[0].store.name").isEqualTo("İki")
                .jsonPath("$.items[0].store.ownerName").isEqualTo("Ayşe Yılmaz");
        adminClient.get().uri(APPLICATIONS + "?size=1&page=" + (all - 2)).exchange().expectBody()
                .jsonPath("$.totalItems").isEqualTo(all)
                .jsonPath("$.items[0].id").isEqualTo(first);
        expectError(adminClient.get().uri(APPLICATIONS + "?status=OPEN").exchange(), 400, "VALIDATION_ERROR");
    }

    @Test
    @DisplayName("G-21: mağazalar yeniden eskiye gelir, arama Türkçe harflerde ayrım yapmaz")
    void searchesStores() {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        createStore(tag + " IŞIK Market");
        createStore(tag + " İnci ŞARKÜTERİ");
        createStore(tag + " %50_indirim");
        long approved = createStore(tag + " ışık 2");
        post(applicationOf(approved), "approve", null).expectStatus().isOk();

        expectNames("?q={q}", tag.toUpperCase(Locale.ROOT) + " ışık", tag + " ışık 2", tag + " IŞIK Market");
        expectNames("?q={q}", tag + " incİ şarküteri", tag + " İnci ŞARKÜTERİ");
        expectNames("?q={q}", tag + " %50_", tag + " %50_indirim");
        expectNames("?q={q}", tag + "%market");
        expectNames("?status=APPROVED&q={q}", tag, tag + " ışık 2");
        expectNames("?size=2&q={q}", tag, tag + " ışık 2", tag + " %50_indirim");
        expectError(adminClient.get().uri(STORES + "?q=" + "a".repeat(101)).exchange(), 400, "VALIDATION_ERROR");
    }

    @Test
    @DisplayName("G-21: onaylı mağaza askıya alınır ve yeniden açılır")
    void suspendsAndReactivates() {
        long store = createStore("Market");
        expectError(changeStatus(store, "SUSPENDED"), 409, "INVALID_STORE_STATUS");
        expectError(changeStatus(store, "APPROVED"), 409, "INVALID_STORE_STATUS");
        post(applicationOf(store), "approve", null).expectStatus().isOk();
        expectError(changeStatus(store, "CLOSED"), 409, "INVALID_STORE_STATUS");

        for (String status : List.of("SUSPENDED", "APPROVED")) {
            changeStatus(store, status).expectStatus().isOk().expectBody().jsonPath("$.status").isEqualTo(status);
            expectError(changeStatus(store, status), 409, "INVALID_STORE_STATUS");
        }

        assertThat(eventsOf(store)).extracting(StoreStatusEvent::change)
                .containsExactly(Change.APPROVED, Change.SUSPENDED, Change.REACTIVATED);
        expectError(changeStatus(Long.MAX_VALUE, "SUSPENDED"), 404, "NOT_FOUND");
    }

    @Test
    @DisplayName("K-02: silinmiş hesabın kapanmış mağazasında sahip adı gizlenir, telefon boştur")
    void hidesDeletedOwner() {
        String name = UUID.randomUUID().toString();
        long store = createStore(name);
        jdbcTemplate.update("UPDATE stores SET status = 'CLOSED', phone = NULL WHERE id = ?", store);
        accounts.delete(seller.id());

        adminClient.get().uri(STORES + "?q=" + name).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.items.length()").isEqualTo(1)
                .jsonPath("$.items[0].status").isEqualTo("CLOSED")
                .jsonPath("$.items[0].ownerName").isEqualTo("Silinmiş kullanıcı")
                .jsonPath("$.items[0].phone").isEmpty();
    }

    @ParameterizedTest
    @DisplayName("K-25: satıcı ve müşteri yönetici adreslerinde 403 alır")
    @ValueSource(strings = {"SELLER", "CUSTOMER"})
    void onlyAdminsAllowed(String role) {
        long store = createStore("Market");
        String application = APPLICATIONS + "/" + applicationOf(store);
        RestTestClient other = as(accounts.create(role));

        expectError(other.get().uri(APPLICATIONS).exchange(), 403, "FORBIDDEN");
        expectError(other.get().uri(application).exchange(), 403, "FORBIDDEN");
        expectError(other.post().uri(application + "/approve").exchange(), 403, "FORBIDDEN");
        expectError(send(other, HttpMethod.POST, application + "/reject", "{}"), 403, "FORBIDDEN");
        expectError(other.get().uri(STORES).exchange(), 403, "FORBIDDEN");
        expectError(send(other, HttpMethod.PATCH, STORES + "/" + store + "/status", "{}"), 403, "FORBIDDEN");
    }

    private long createStore(String name) {
        long store = jdbcTemplate.queryForObject("""
                INSERT INTO stores (owner_id, name, phone, address, location, status)
                VALUES (?, ?, '02160000000', 'Kadıköy', 'SRID=4326;POINT(28.97 41.01)', 'PENDING')
                RETURNING id""", Long.class, seller.id(), name);
        jdbcTemplate.update("""
                INSERT INTO store_applications (store_id, tax_number, status)
                VALUES (?, '1234567890', 'PENDING')""", store);
        return store;
    }

    private long applicationOf(long store) {
        return jdbcTemplate.queryForObject(
                "SELECT max(id) FROM store_applications WHERE store_id = ?", Long.class, store);
    }

    private int count(String from) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + from, Integer.class);
    }

    private List<StoreStatusEvent> eventsOf(long store) {
        return recorder.events.stream().filter(event -> event.storeId() == store).toList();
    }

    private ResponseSpec post(long application, String decision, String json) {
        String path = APPLICATIONS + "/" + application + "/" + decision;
        return json == null
                ? adminClient.post().uri(path).exchange()
                : send(adminClient, HttpMethod.POST, path, json);
    }

    private ResponseSpec changeStatus(long store, String status) {
        return send(adminClient, HttpMethod.PATCH, STORES + "/" + store + "/status",
                "{\"status\": \"%s\"}".formatted(status));
    }

    private void expectNames(String parameters, String q, String... names) {
        adminClient.get().uri(STORES + parameters, q).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.items[*].name").isEqualTo(List.of(names));
    }

    private static ResponseSpec send(RestTestClient client, HttpMethod method, String path, String json) {
        return client.method(method).uri(path).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private static int status(ResponseSpec response) {
        return response.expectBody().returnResult().getStatus().value();
    }

    private static void expectError(ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
    }
}
