# düştü: veritabanı tasarımı

Bu doküman uygulamanın hangi bilgileri sakladığını ve bu bilgilerin birbirine nasıl bağlandığını anlatır. [Gereksinimlere](01-requirements.md) dayanır; `G` ve `K` kodları oradaki özellik ve kurallardır.

Prompt'larda ve kodda tablo, alan ve kısıt adları burada yazdığı gibi kullanılır. Tasarım değişirse önce bu doküman güncellenir.

## 1. Genel bakış

Veritabanı PostgreSQL'dir. Yakındaki mağazaları bulmak için PostGIS, çakışan ilanları engellemek için `btree_gist` eklentisi kullanılır.

### Tablolar

| Grup | Tablo | Ne saklar | Özellikler |
|---|---|---|---|
| Kullanıcı ve yetki | `users` | Hesaplar | G-04, G-05, G-06, G-09, G-25 |
| | `phone_verifications` | SMS ile gönderilen doğrulama kodları | G-14 |
| | `refresh_tokens` | Açık oturumlar | G-05 |
| | `user_locations` | Ev, iş gibi kayıtlı konumlar ve arama mesafesi | G-07 |
| | `roles` | Müşteri, satıcı ve yönetici rolleri | G-25 |
| | `permissions` | Yapılabilecek işlemler, örneğin ilan açma | G-25 |
| | `user_roles` | Hangi kullanıcıda hangi rol var | G-04, G-13, G-25 |
| | `role_permissions` | Hangi rol neyi yapabilir | G-25 |
| Mağaza | `stores` | Mağazalar | G-01, G-03, G-16, G-21 |
| | `store_applications` | Mağaza başvuruları ve yönetici kararları | G-15, G-20 |
| Ürün | `categories` | Kategoriler ve alt kategoriler | G-02, G-24 |
| | `products` | Satıcının ürünleri | G-03, G-17 |
| | `product_images` | Ürün fotoğrafları | G-17 |
| İlan | `listings` | Süreli indirimler | G-01, G-02, G-03, G-18, G-22, G-27, G-28 |
| | `listing_views` | İlanların görüntülenmeleri | G-19, G-26 |
| Takip | `product_follows` | Takip edilen ürünler | G-10, G-19 |
| | `store_follows` | Takip edilen mağazalar | G-10, G-19 |
| | `category_follows` | Takip edilen kategoriler | G-10 |
| Bildirim | `notifications` | Kullanıcıya giden bildirimler | G-08, G-29 |
| | `device_tokens` | Anlık bildirim gönderilecek telefonlar | G-29 |
| Geri bildirim | `reviews` | Mağazaya verilen puan ve yorumlar | G-03, G-11, G-23 |
| | `reports` | İlan şikayetleri ve sonuçları | G-12, G-22 |

Toplam 22 tablo vardır. Genel sayılar (G-26) için ayrı tablo yoktur, bu tablolardan hesaplanır.

### İlişkiler

`||--o{` işareti "bir kaydın birden çok kaydı olabilir" demektir. Örneğin bir mağazanın birden çok ilanı olabilir.

```mermaid
erDiagram
  users ||--o{ user_roles : ""
  roles ||--o{ user_roles : ""
  roles ||--o{ role_permissions : ""
  permissions ||--o{ role_permissions : ""
  users ||--o{ phone_verifications : ""
  users ||--o{ refresh_tokens : ""
  users ||--o{ user_locations : ""
  users ||--o{ stores : "sahibi"
  stores ||--o{ store_applications : ""
  users |o--o{ store_applications : "inceleyen"
  categories |o--o{ categories : "üst kategori"
  categories ||--o{ products : ""
  users ||--o{ products : "satıcısı"
  products ||--o{ product_images : ""
  products ||--o{ listings : ""
  stores ||--o{ listings : ""
  listings ||--o{ listing_views : ""
  users |o--o{ listing_views : ""
  users ||--o{ product_follows : ""
  products ||--o{ product_follows : ""
  users ||--o{ store_follows : ""
  stores ||--o{ store_follows : ""
  users ||--o{ category_follows : ""
  categories ||--o{ category_follows : ""
  users ||--o{ notifications : "alıcı"
  listings |o--o{ notifications : ""
  stores |o--o{ notifications : ""
  users ||--o{ device_tokens : ""
  users ||--o{ reviews : ""
  stores ||--o{ reviews : ""
  users ||--o{ reports : "şikayet eden"
  users |o--o{ reports : "inceleyen"
  listings ||--o{ reports : ""
```

## 2. Ortak kurallar

- Her tabloda `id` (`bigint`, otomatik artan birincil anahtar) ve `created_at` (`timestamptz`, zorunlu, varsayılan `now()`) vardır.
- Başlığında **güncellenir** yazan tablolarda `updated_at` (`timestamptz`, zorunlu, varsayılan `now()`) da vardır. Her değişiklikte backend yeniler. Bu üç alan aşağıda tekrar yazılmaz.
- **Zorunlu** sütununda ✓ olmayan alan boş olabilir.
- `→ users` gibi bir tür, o tablonun `id` alanına bağlanan `bigint` yabancı anahtardır.
- Konum `geography(Point, 4326)`, para `numeric(12,2)` türündedir. Para birimi Türk lirasıdır.
- Durum ve tür alanları metindir. Alabilecekleri değerler `CHECK` ile sınırlanır.
- Yabancı anahtarın adı `fk_<tablo>_<alan>` biçimindedir, örneğin `fk_listings_store_id`. Diğer adlarda `ck_` kontrol, `ux_` benzersizlik, `ex_` çakışma kısıtı, `ix_` arama indeksidir.

## 3. Kullanıcı ve yetki

### `users` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `full_name` | varchar(100) | | Yalnızca silinmiş hesapta boş |
| `email` | varchar(254) | | Küçük harfle saklanır. Yalnızca silinmiş hesapta boş |
| `password_hash` | varchar(100) | | BCrypt özeti (K-26). Yalnızca silinmiş hesapta boş |
| `phone` | varchar(20) | | Yalnızca doğrulanmış numara yazılır, `+905xxxxxxxxx` biçiminde. Boşsa telefon doğrulanmamıştır |
| `status` | varchar(20) | ✓ | `ACTIVE`, `BLOCKED` (engelli), `DELETED` (silinmiş) |
| `deleted_at` | timestamptz | | Hesabın silindiği zaman |

- `ux_user_email`: `email` benzersizdir.
- `ux_user_phone`: `phone` benzersizdir (K-07).
- `ck_user_status`: `status` yukarıdaki üç değerden biridir.
- `ck_user_email_lower`: `email` küçük harflidir.
- `ck_user_phone`: `phone` Türkiye cep numarasıdır (K-07).
- `ck_user_deleted`: hesap `DELETED` ise ad, e-posta, şifre ve telefon boş, `deleted_at` doludur. Değilse ad, e-posta ve şifre dolu, `deleted_at` boştur (K-02).

### `phone_verifications` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | |
| `phone` | varchar(20) | ✓ | Kodun gönderildiği numara |
| `code_hash` | varchar(64) | ✓ | Kodun özeti; kodun kendisi saklanmaz |
| `expires_at` | timestamptz | ✓ | Kodun son geçerlilik zamanı |
| `attempt_count` | smallint | ✓ | Hatalı deneme sayısı, varsayılan 0 |
| `status` | varchar(20) | ✓ | `PENDING`, `VERIFIED`, `CANCELLED` |

- `ux_phone_verification_pending`: kullanıcının en fazla bir `PENDING` kaydı olur.
- `ck_phone_verification_status`: `status` yukarıdaki üç değerden biridir.
- `ck_phone_verification_phone`: `phone` Türkiye cep numarasıdır (K-07).
- `ck_phone_verification_attempts`: `attempt_count` 0 ya da daha büyüktür.
- `ix_phone_verification_user` (`user_id, created_at`) ve `ix_phone_verification_phone` (`phone, created_at`): çok sık kod istenmesini engellemek için.

Doğru kod girilince numara `users.phone` alanına yazılır. Numara değiştirilirken yenisi doğrulanana kadar eskisi geçerlidir.

### `refresh_tokens`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | |
| `token_hash` | varchar(64) | ✓ | Oturum anahtarının SHA-256 özeti |
| `expires_at` | timestamptz | ✓ | |
| `revoked` | boolean | ✓ | İptal edildi mi, varsayılan `false` |

- `ux_refresh_token_hash`: `token_hash` benzersizdir.
- `ix_refresh_token_user` (`user_id`)

### `user_locations` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | |
| `title` | varchar(50) | ✓ | Ev, iş gibi |
| `location` | geography(Point, 4326) | ✓ | |
| `radius_m` | integer | ✓ | Arama mesafesi, metre. Varsayılan 5000 |
| `is_default` | boolean | ✓ | Varsayılan konum mu, varsayılan `false` |

- `ux_user_location_default`: kullanıcının en fazla bir varsayılan konumu olur.
- `ck_user_location_radius`: `radius_m` 500 ile 50000 arasındadır.
- `ix_user_location_user` (`user_id`)

### `roles`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `name` | varchar(30) | ✓ | `CUSTOMER`, `SELLER`, `ADMIN` |
| `description` | varchar(255) | | |

- `ux_role_name`: `name` benzersizdir.

### `permissions`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `code` | varchar(50) | ✓ | Örneğin `LISTING_CREATE` |
| `description` | varchar(255) | | |

- `ux_permission_code`: `code` benzersizdir.

### `user_roles`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | |
| `role_id` | → roles | ✓ | |

- `ux_user_role`: (`user_id, role_id`) benzersizdir.
- `ix_user_role_role` (`role_id`)

Satıcı müşterinin yaptıklarını da yapabildiği için `SELLER` ile birlikte `CUSTOMER` rolünü de taşır.

### `role_permissions`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `role_id` | → roles | ✓ | |
| `permission_id` | → permissions | ✓ | |

- `ux_role_permission`: (`role_id, permission_id`) benzersizdir.

## 4. Mağaza

### `stores` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `owner_id` | → users | ✓ | Satıcı. Birden fazla mağazası olabilir, sonradan değişmez |
| `name` | varchar(120) | ✓ | |
| `description` | text | | |
| `phone` | varchar(20) | | Mağazanın iletişim numarası. Yalnızca kapanmış mağazada boş |
| `address` | varchar(500) | ✓ | |
| `location` | geography(Point, 4326) | ✓ | |
| `logo_url` | varchar(500) | | |
| `working_hours` | jsonb | | `{"MONDAY": {"opens": "09:00", "closes": "18:30"}}` biçiminde. Yazılmayan gün kapalıdır |
| `status` | varchar(20) | ✓ | `PENDING` (onay bekliyor), `APPROVED` (onaylı), `SUSPENDED` (askıda), `CLOSED` (kapandı) |

- `ck_store_status`: `status` yukarıdaki dört değerden biridir.
- `ck_store_phone`: `phone` yalnızca mağaza `CLOSED` ise boştur, `CLOSED` ise her zaman boştur (K-02).
- `ix_store_owner` (`owner_id`)
- `ix_store_location` (`location`, GiST): yakındaki mağazaları bulmak için.

Mağazanın ortalama puanı saklanmaz, `reviews` tablosundan hesaplanır. `CLOSED` yalnızca sahibinin hesabı silinince kullanılır ve geri dönüşü yoktur (K-04).

### `store_applications` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `store_id` | → stores | ✓ | |
| `tax_number` | varchar(11) | ✓ | 10 haneli vergi ya da 11 haneli T.C. kimlik numarası |
| `status` | varchar(20) | ✓ | `PENDING`, `APPROVED`, `REJECTED` |
| `rejection_reason` | varchar(500) | | Ret nedeni |
| `reviewed_by` | → users | | Karar veren yönetici |
| `reviewed_at` | timestamptz | | Karar zamanı |

- `ux_store_application_pending`: mağazanın en fazla bir `PENDING` başvurusu olur.
- `ck_store_application_status`: `status` yukarıdaki üç değerden biridir.
- `ck_store_application_tax_number`: `tax_number` 10 ya da 11 rakamdır.
- `ck_store_application_rejection`: `rejection_reason` yalnızca `REJECTED` başvuruda bulunur ve orada zorunludur (K-08).
- `ck_store_application_review`: `PENDING` başvuruda `reviewed_by` ve `reviewed_at` boş, sonuçlanmış başvuruda doludur.
- `ix_store_application_store` (`store_id`)
- `ix_store_application_status` (`status, id`)

Ret halinde mağaza `PENDING` kalır. Satıcı yeniden başvurunca yeni kayıt açılır, eskisi geçmiş olarak durur (G-15).

## 5. Ürün

### `categories` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `name` | varchar(80) | ✓ | |
| `icon` | varchar(100) | | |
| `parent_id` | → categories | | Üst kategori. Boşsa kendisi üst kategoridir |
| `is_active` | boolean | ✓ | Varsayılan `true` |

- `ux_category_name`: (`parent_id, name`) benzersizdir. Üst kategorilerin adları da kendi aralarında benzersizdir (`NULLS NOT DISTINCT`).
- `ck_category_parent`: kategori kendisinin üst kategorisi olamaz.

### `products` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `seller_id` | → users | ✓ | Ürün mağazaya değil satıcıya bağlıdır, sonradan değişmez |
| `category_id` | → categories | ✓ | |
| `name` | varchar(150) | ✓ | |
| `description` | text | | |
| `brand` | varchar(80) | | |
| `unit` | varchar(20) | ✓ | `PIECE` (adet), `KG`, `BOX` (koli) |
| `is_active` | boolean | ✓ | Varsayılan `true`. Kapanmış üründe `false` |

- `ck_product_unit`: `unit` yukarıdaki üç değerden biridir.
- `ix_product_seller` (`seller_id`)
- `ix_product_category` (`category_id`)

### `product_images`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `product_id` | → products | ✓ | |
| `image_url` | varchar(500) | ✓ | |
| `sort_order` | smallint | ✓ | 1 ile 5 arası sıra. En küçük sıra kapak fotoğrafıdır |

- `ck_product_image_order`: `sort_order` 1 ile 5 arasındadır.
- `ux_product_image_order`: (`product_id, sort_order`) benzersizdir. Fotoğrafların sırası değiştirilebilsin diye işlemin sonunda denetlenir (`DEFERRABLE INITIALLY DEFERRED`).

Bu iki kısıt birlikte bir üründe en fazla 5 fotoğraf olmasını sağlar (K-11).

## 6. İlan

### `listings` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `product_id` | → products | ✓ | |
| `store_id` | → stores | ✓ | Ürünün satıcısına ait olmalıdır |
| `label` | varchar(20) | ✓ | Etiket: `WHOLESALE` (toptan), `RETAIL` (perakende) |
| `old_price` | numeric(12,2) | ✓ | Birim fiyat |
| `new_price` | numeric(12,2) | ✓ | Birim fiyat |
| `discount_rate` | numeric(5,2) | ✓ | İndirim yüzdesi. Veritabanı hesaplar, elle yazılmaz (G-27) |
| `min_quantity` | integer | | Minimum adet, yalnızca toptan ilanda |
| `stock` | integer | | Bilgi amaçlı, isteğe bağlı |
| `starts_at` | timestamptz | ✓ | |
| `ends_at` | timestamptz | ✓ | |
| `status` | varchar(20) | ✓ | `SCHEDULED` (planlandı), `ACTIVE` (yayında), `ENDED` (bitti), `REMOVED` (yönetici kaldırdı) |

- `ck_listing_label` ve `ck_listing_status`: değerler yukarıdakilerden biridir.
- `ck_listing_price`: `new_price` 0'dan büyük ve `old_price` değerinden düşüktür (K-15).
- `ck_listing_min_quantity`: toptanda `min_quantity` zorunlu ve en az 2'dir, perakendede boştur (K-16).
- `ck_listing_stock`: `stock` boştur ya da 0'dan büyüktür.
- `ck_listing_dates`: `ends_at`, `starts_at` değerinden sonradır.
- `ex_listing_overlap`: aynı `product_id`, `store_id` ve `label` için `SCHEDULED` ya da `ACTIVE` iki ilanın tarihleri çakışamaz (K-17). Biri bittiği anda diğeri başlayabilir.
- `ix_listing_status` (`status, ends_at`), `ix_listing_store` (`store_id`), `ix_listing_product` (`product_id`)

`discount_rate` ve `ex_listing_overlap` şöyle tanımlanır:

```sql
discount_rate numeric(5,2) NOT NULL
  GENERATED ALWAYS AS (round((old_price - new_price) / old_price * 100, 2)) STORED

CONSTRAINT ex_listing_overlap EXCLUDE USING gist (
  product_id WITH =,
  store_id WITH =,
  label WITH =,
  tstzrange(starts_at, ends_at) WITH &&
) WHERE (status IN ('SCHEDULED', 'ACTIVE'))
```

**Durumlar:** İlan `SCHEDULED` ya da `ACTIVE` olarak başlar. `ENDED` ve `REMOVED` son durumlardır, yeni indirim için yeni ilan açılır. Erken bitirme yalnızca durumu `ENDED` yapar, `ends_at` değişmez.

**Görünür ilan:** İlan herkese ancak şu koşulların hepsi sağlanırsa görünür: durumu `ACTIVE`, şu an `starts_at` ile `ends_at` arasında, mağazası `APPROVED` (K-09) ve satıcısı `ACTIVE`.

### `listing_views`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `listing_id` | → listings | ✓ | |
| `user_id` | → users | | Ziyaretçide boş |

- `ix_listing_view_listing` (`listing_id, created_at`)
- `ix_listing_view_user` (`user_id`)

Görüntülenme zamanı `created_at` alanıdır.

## 7. Takip

### `product_follows`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | |
| `product_id` | → products | ✓ | |

- `ux_product_follow`: (`user_id, product_id`) benzersizdir.
- `ix_product_follow_product` (`product_id`)

### `store_follows`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | |
| `store_id` | → stores | ✓ | |

- `ux_store_follow`: (`user_id, store_id`) benzersizdir.
- `ix_store_follow_store` (`store_id`)

### `category_follows`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | |
| `category_id` | → categories | ✓ | |

- `ux_category_follow`: (`user_id, category_id`) benzersizdir.
- `ix_category_follow_category` (`category_id`)

Üst kategoriyi takip eden, alt kategorilerdeki ilanlardan da haberdar olur.

## 8. Bildirim

### `notifications`

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | Alıcı |
| `type` | varchar(30) | ✓ | Aşağıdaki türlerden biri |
| `listing_id` | → listings | | İlan bildirimlerinde dolu |
| `store_id` | → stores | | Mağaza bildirimlerinde dolu |
| `title` | varchar(150) | ✓ | |
| `body` | varchar(500) | ✓ | |
| `is_read` | boolean | ✓ | Okundu mu, varsayılan `false` |

| Tür | Kime, ne zaman | Dolu alan |
|---|---|---|
| `NEW_LISTING` | Takip edenlere, ilan yayına girince | `listing_id` |
| `LISTING_REMOVED` | Satıcıya, yönetici ilanını kaldırınca | `listing_id` |
| `STORE_APPROVED` | Satıcıya, mağazası onaylanınca | `store_id` |
| `STORE_REJECTED` | Satıcıya, başvurusu reddedilince | `store_id` |
| `STORE_SUSPENDED` | Satıcıya, mağazası askıya alınınca | `store_id` |
| `STORE_REACTIVATED` | Satıcıya, mağazası askıdan çıkınca | `store_id` |

- `ux_notification_listing`: (`user_id, listing_id, type`) benzersizdir (K-19). Mağaza bildirimlerinde `listing_id` boş olduğu için onları sınırlamaz.
- `ck_notification_type`: `type` yukarıdaki altı değerden biridir.
- `ck_notification_target`: türün tablodaki alanı dolu, diğeri boştur.
- `ix_notification_user` (`user_id, created_at DESC`)

Kategori takibinde (K-20) mağaza, kullanıcının varsayılan konumunun `radius_m` mesafesi içinde olmalıdır. Varsayılan konumu olmayana kategori bildirimi gitmez.

### `device_tokens` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | |
| `token` | varchar(512) | ✓ | Telefonun bildirim adresi |
| `platform` | varchar(10) | ✓ | `ANDROID`, `IOS` |
| `last_used_at` | timestamptz | ✓ | |

- `ux_device_token`: `token` benzersizdir. Telefonda başka hesaba girilirse kayıt yeni kullanıcıya geçer.
- `ck_device_token_platform`: `platform` yukarıdaki iki değerden biridir.
- `ix_device_token_user` (`user_id`)

## 9. Geri bildirim

### `reviews` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `user_id` | → users | ✓ | Hesabı silinmişse "Silinmiş kullanıcı" gösterilir (K-03) |
| `store_id` | → stores | ✓ | |
| `rating` | smallint | ✓ | Puan |
| `comment` | varchar(1000) | | |

- `ux_review_user_store`: (`user_id, store_id`) benzersizdir (K-21).
- `ck_review_rating`: `rating` 1 ile 5 arasındadır (K-21).
- `ix_review_store` (`store_id, created_at DESC`)

### `reports` (güncellenir)

| Alan | Tür | Zorunlu | Açıklama |
|---|---|---|---|
| `reporter_id` | → users | ✓ | Şikayet eden. Satıcıya gösterilmez (K-24) |
| `listing_id` | → listings | ✓ | |
| `reason` | varchar(30) | ✓ | `WRONG_PRICE` (fiyat yanlış), `NOT_AVAILABLE` (ürün yok), `MISLEADING` (yanıltıcı), `INAPPROPRIATE` (uygunsuz), `OTHER` (diğer) |
| `description` | varchar(1000) | | `OTHER` seçilirse zorunlu |
| `status` | varchar(20) | ✓ | `OPEN` (açık), `ACCEPTED` (haklı), `REJECTED` (haksız) |
| `reviewed_by` | → users | | Karar veren yönetici |
| `reviewed_at` | timestamptz | | Karar zamanı |
| `resolution_note` | varchar(500) | | Yöneticinin notu |

- `ux_report_open`: kişinin aynı ilan için en fazla bir `OPEN` şikayeti olur.
- `ck_report_reason` ve `ck_report_status`: değerler yukarıdakilerden biridir.
- `ck_report_description`: `reason` değeri `OTHER` ise `description` doludur.
- `ck_report_review`: `OPEN` şikayette `reviewed_by` ve `reviewed_at` boş, sonuçlanmış şikayette doludur.
- `ix_report_status` (`status, id`)
- `ix_report_listing` (`listing_id`)

## 10. Silme

### Tek bir kaydın silinmesi

| Kayıt | Ne olur |
|---|---|
| Mağaza | İlanı varsa silinemez (K-13). Yoksa başvuruları, takipleri, yorumları ve bildirimleriyle silinir. |
| Ürün | İlanı varsa silinemez (K-13), `is_active` alanı `false` yapılabilir. Yoksa fotoğrafları ve takipleriyle silinir. |
| Kategori | Alt kategorisi ya da ürünü varsa silinemez, `is_active` alanı `false` yapılabilir. Yoksa takipleriyle silinir. |
| İlan | Silinmez, `ENDED` ya da `REMOVED` olur. |
| Yorum | Sahibi ya da yönetici silince satırı silinir (G-11, G-23). |

Birlikte silinen kayıtlar için şu yabancı anahtarlar `ON DELETE CASCADE` olur: `store_applications.store_id`, `store_follows.store_id`, `reviews.store_id`, `notifications.store_id`, `product_images.product_id`, `product_follows.product_id`, `category_follows.category_id`. Diğer bütün yabancı anahtarlar, bağlı kayıt varken silmeyi engeller.

### Hesap silme (G-09)

`users` satırı silinmez, içindeki kişisel bilgiler boşaltılır. Böylece yorumlar ve puanlar yerinde kalır. Aşağıdakilerin hepsi tek işlemde (transaction) yapılır, biri başarısız olursa hiçbiri uygulanmaz.

1. Şifre doğrulanır (K-01). Kullanıcı son yöneticiyse işlem reddedilir (K-05).
2. `user_locations`, `phone_verifications`, `refresh_tokens`, `device_tokens`, `notifications`, `product_follows`, `store_follows`, `category_follows` ve `user_roles` tablolarındaki kayıtları silinir (K-02).
3. `listing_views` kayıtlarında `user_id` boşaltılır, görüntülenme sayısı değişmez.
4. Kullanıcı satıcıysa (K-04):
   - `SCHEDULED` ve `ACTIVE` ilanları `ENDED` olur.
   - Ürünlerinde `is_active` alanı `false` olur.
   - Mağazaları `CLOSED` olur, `stores.phone` boşaltılır.
   - Vergi ya da kimlik numarası kalmasın diye mağazalarının `store_applications` kayıtları silinir.
   - Mağazalarını ve ürünlerini başkalarının takip kayıtları silinir.
5. `users` satırında `full_name`, `email`, `password_hash` ve `phone` boşaltılır, `status` değeri `DELETED`, `deleted_at` şu an olur.

`reviews` ve `reports` kayıtları kalır. E-posta ve telefon boşaldığı için aynı bilgilerle yeniden kayıt olunabilir, yeni hesap eskisine bağlanmaz.

## 11. Kuralların denetlendiği yer

Veritabanı kısıtı, kodda hata olsa bile yanlış kaydı engeller. Birden fazla tabloya bakmayı gerektiren kuralları backend denetler.

| Kural | Nerede | Nasıl |
|---|---|---|
| K-01, K-04 | Backend | Hesap silme adımları |
| K-02 | İkisi | Hesap silme adımları, `ck_user_deleted`, `ck_store_phone` |
| K-03 | Backend | Yorum satırına dokunulmaz, ad yerine "Silinmiş kullanıcı" döner |
| K-05 | Backend | `ADMIN` rolündeki `ACTIVE` kullanıcılar kilitlenip sayılır |
| K-06 | Backend | `users.phone` boşsa mağaza açılmaz |
| K-07 | Veritabanı | `ux_user_phone`, `ck_user_phone`, `ck_phone_verification_phone` |
| K-08 | İkisi | `ck_store_application_rejection`; mağazayı yalnızca onay `APPROVED` yapar |
| K-09 | Backend | Görünür ilan koşulu |
| K-10 | Backend | Satıcının `APPROVED` mağazası aranır |
| K-11 | Veritabanı | `ck_product_image_order`, `ux_product_image_order` |
| K-12 | Backend | Üst kategori seçilen kategorinin `parent_id` alanı boş olmalıdır; alt kategorisi olan kategori başka birinin altına taşınamaz |
| K-13 | Veritabanı | `fk_listings_product_id`, `fk_listings_store_id` |
| K-14 | Backend | İlan doğrudan `SCHEDULED` ya da `ACTIVE` oluşur |
| K-15 | Veritabanı | `ck_listing_price` |
| K-16 | Veritabanı | `ck_listing_min_quantity` |
| K-17 | Veritabanı | `ex_listing_overlap` |
| K-18 | Backend | `ACTIVE` ilanda diğer alanlar reddedilir |
| K-19 | Veritabanı | `ux_notification_listing` |
| K-20 | Backend | Varsayılan konuma uzaklık |
| K-21 | Veritabanı | `ux_review_user_store`, `ck_review_rating` |
| K-22 | Backend | Mağazanın ya da ilanın sahibiyle karşılaştırılır |
| K-23 | Backend | Şikayet açmak `listings.status` alanını değiştirmez |
| K-24 | Backend | Satıcıya dönen yanıtta şikayet eden bulunmaz |
| K-25 | Backend | `permissions` ve `role_permissions` tablolarından okunur |
| K-26 | Backend | Yalnızca BCrypt özeti yazılır |

İlanın ürünü ve mağazasının aynı satıcıya ait olduğunu da backend denetler.

## 12. Başlangıç verisi

- **Roller:** `CUSTOMER`, `SELLER`, `ADMIN`
- **Yetkiler:** kodlar ve hangi role verildikleri, giriş ve yetki dokümanında belirlenecek.
- **Üst kategoriler:** Gıda ve Market, Giyim, Elektronik, Ev ve Yaşam, Kozmetik ve Kişisel Bakım, Kırtasiye ve Oyuncak, Yapı ve Hırdavat, Spor ve Outdoor
