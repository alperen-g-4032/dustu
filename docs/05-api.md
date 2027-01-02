# düştü: API

Bu doküman mobil ve web arayüzünün backend'e hangi adreslerden bağlandığını, ne gönderip ne aldığını anlatır. [Gereksinimlere](01-requirements.md), [veritabanı tasarımına](02-database-design.md) ve [giriş ve yetki](04-auth.md) dokümanına dayanır.

Adresler, alan adları, sıralamalar, hata kodları ve metinler backend'de, mobilde ve web'de burada yazdığı gibi kullanılır. Değişiklik önce burada yapılır.

## 1. Ortak kurallar

### İstek ve yanıt

- Bütün adresler `/api/v1` ile başlar. Tablolarda bu ön ek yazılmaz.
- İstek ve yanıtlar JSON'dır, alan adları `camelCase` yazılır. Dosya yükleme `multipart/form-data` kullanır, dosya alanının adı `file` olur.
- Zaman UTC'dir: `2027-01-15T09:00:00Z`. Fiyat ve indirim oranı sayıdır: `75.00`. Mesafe metredir ve tam sayıdır.
- Konum `{"latitude": 41.01, "longitude": 28.97}` biçimindedir. Enlem -90 ile 90, boylam -180 ile 180 arasındadır.
- Fotoğraf adresi `/api/v1/files/<ad>` biçimindedir. Sunucu adresini istemci başına ekler. 5 MB'yi geçen dosya `FILE_TOO_LARGE`, fotoğraf olmayan dosya `UNSUPPORTED_FILE_TYPE` döner.
- Boş alan yanıtta `null` olarak bulunur, atlanmaz. Boş liste `[]` olur.
- Metinlerin başındaki ve sonundaki boşluklar silinir (şifre hariç). Kalan metin boşsa `null` sayılır.
- Tanımlı olmayan alan yok sayılır.
- Seçenekli alanların (`status`, `label`, `reason`, `role` gibi) alabileceği değerler [veritabanı tasarımındadır](02-database-design.md).
- Adresteki ya da parametredeki değer yanlış türdeyse, örneğin `id` yerine harf yazılmışsa, o alan için `VALIDATION_ERROR` döner.

### PATCH

`PATCH` yalnızca gönderilen alanları değiştirir. İsteğe bağlı alana `null` gönderilirse alan boşalır. Boş olamayacak alana `null` gönderilirse `VALIDATION_ERROR` döner.

### Sayfalama

"Sayfalı" yazan adresler `page` (0'dan başlar, varsayılan 0) ve `size` (1-100, varsayılan 20) alır. Yanıtları:

```json
{ "items": [], "page": 0, "size": 20, "totalItems": 0, "totalPages": 0 }
```

Sayfasız listeler doğrudan dizi döner.

### Arama ve sıralama

- `q` en fazla 100 karakterdir, metnin herhangi bir yerinde arar. Büyük küçük harf ayrımı yapmaz; `İ`, `I`, `ı` ve `i` aynı sayılır. Bunun için hem alan hem aranan metin `lower(translate(x, 'İIı', 'iii'))` ile çevrilir. `%` ve `_` düz karakterdir.
- Ada göre sıralama Türkçe alfabeye göredir.
- "Yeni önce" `id` değerinin büyükten küçüğe, "eski önce" ve "eklenme sırasıyla" küçükten büyüğe sıralanmasıdır. "Son takip edilen" de takip kaydının `id` değerine bakar.
- Başka bir değere göre sıralamada eşitlik varsa `id` değeri büyük olan önce gelir. Tablolarda başka bir eşitlik kuralı yazıyorsa önce o uygulanır.

### Durum kodları

| Kod | Ne zaman |
|---|---|
| 200 / 201 / 204 | Başarılı / kayıt oluştu / başarılı, yanıt gövdesi yok |
| 400 | Gönderilen alan hatalı |
| 401 / 403 | Giriş gerekli / yetki yok |
| 404 | Kayıt yok, görünmüyor ya da bu kullanıcının değil |
| 409 | İş kuralına aykırı |
| 413 / 415 | Dosya çok büyük / türü uygun değil |
| 429 | Çok fazla deneme |
| 500 | Beklenmeyen hata |

Bir istekte birden fazla hata varsa hangisinin döneceğini [denetim sırası](04-auth.md#4-denetim-sırası) belirler. Aynı sıradaki iş kuralları, bölümlerde yazıldıkları sırayla denetlenir.

### Hata yanıtı

Hatalar yaygın bir standart olan RFC 9457 biçimindedir (`application/problem+json`). Arayüzler ve testler metne değil `code` alanına bakar.

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Bu ürünün aynı mağazada ve etikette tarihleri çakışan bir ilanı var.",
  "code": "LISTING_OVERLAP"
}
```

Alan hatasında `errors` da bulunur. Bütün hatalı alanlar birlikte döner:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Gönderilen bilgiler geçersiz.",
  "code": "VALIDATION_ERROR",
  "errors": [{ "field": "newPrice", "message": "Yeni fiyat eski fiyattan düşük olmalı." }]
}
```

### Tabloları okuma

- **Kim** sütunu: `Herkes` giriş istemez. `Giriş` giriş yapmış her kullanıcıdır ve yalnızca kendi kaydına ulaşır. Diğerleri [yetki kodudur](04-auth.md#6-yetki-tablosu).
- **Gövde** ve **parametre** sütununda `*` zorunlu demektir. Parantez içindeki sayı en fazla karakterdir.
- **Yanıt** sütununda kodun yanındaki ad, altında tanımlanan yanıt nesnesidir. `?` alan boş olabilir demektir.

## 2. Kayıt ve giriş

Özellikler: G-04, G-05

| Metot | Adres | Kim | Gövde | Yanıt |
|---|---|---|---|---|
| POST | `/auth/register` | Herkes | `fullName`* (100), `email`* (254), `password`*, `accountType`* (`CUSTOMER`, `SELLER`) | 201 Token |
| POST | `/auth/login` | Herkes | `email`*, `password`* | 200 Token |
| POST | `/auth/refresh` | Herkes | `refreshToken`* | 200 Token |
| POST | `/auth/logout` | Herkes | `refreshToken`*, `deviceToken` | 204 |

**Token:** `accessToken`, `refreshToken`, `expiresIn` (saniye, 900)

- Kurallar [giriş dokümanındadır](04-auth.md#2-oturum).
- Kayıt, e-posta kullanılıyorsa `EMAIL_ALREADY_EXISTS` döner.
- Giriş; bilgi yanlışsa `INVALID_CREDENTIALS`, çok denendiyse `TOO_MANY_ATTEMPTS`, hesap engelliyse `ACCOUNT_BLOCKED` döner.
- Yenileme anahtarı tanınmıyorsa, süresi dolmuşsa ya da iptal edilmişse `INVALID_REFRESH_TOKEN` döner.
- Çıkış, erişim anahtarının süresi dolmuş olsa da çalışsın diye giriş istemez. Yenileme anahtarını iptal eder. `deviceToken` gönderilirse ve aynı kullanıcınınsa telefon kaydını da siler, o telefona bildirim gitmez. Anahtar tanınmasa ya da daha önce iptal edilmiş olsa da 204 döner.

## 3. Profil ve konum

Özellikler: G-06, G-07, G-09, G-13

| Metot | Adres | Kim | Gövde | Yanıt |
|---|---|---|---|---|
| GET | `/users/me` | Giriş | | 200 Profile |
| PATCH | `/users/me` | Giriş | `fullName` (100) | 200 Profile |
| PUT | `/users/me/password` | Giriş | `currentPassword`*, `newPassword`* | 200 Token |
| POST | `/users/me/seller-role` | Giriş | | 200 Profile |
| POST | `/users/me/deletion` | Giriş | `password`* | 204 |
| GET | `/users/me/locations` | Giriş | | 200 Location dizisi |
| POST | `/users/me/locations` | Giriş | `title`* (50), `location`*, `radiusM`, `isDefault` | 201 Location |
| PATCH | `/users/me/locations/{id}` | Giriş | `title` (50), `location`, `radiusM`, `isDefault` | 200 Location |
| DELETE | `/users/me/locations/{id}` | Giriş | | 204 |

- **Profile:** `id`, `fullName`, `email`, `roles`, `permissions`. `roles` ve `permissions` alfabetik sıralı metin dizileridir.
- **Location:** `id`, `title`, `location`, `radiusM`, `isDefault`

Kurallar:

1. Şifre değişince bütün oturumlar kapanır. Yanıttaki yeni Token ile yalnızca bu cihaz açık kalır.
2. Konumlar eklenme sırasıyla gelir. `radiusM` 500-50000 arasındadır, gönderilmezse 5000 olur.
3. İlk konum her zaman varsayılan olur. Başka konum varsayılan yapılınca eskisi kalkar. Varsayılan konuma `isDefault: false` gönderilirse alan hatası döner.
4. Varsayılan konum silinirse kalanlardan en eskisi varsayılan olur.
5. Hesap silmede önce şifre (`CURRENT_PASSWORD_WRONG`), sonra son yönetici kuralı (`LAST_ADMIN`) denetlenir. Silme isteğinin gövdesi olduğu için `DELETE` yerine `POST` kullanılır; bazı araçlar `DELETE` gövdesini göndermez.
6. Satıcı rolü olan kişi yeniden isterse `ALREADY_SELLER` döner.

## 4. Yakındaki ilanlar

Özellikler: G-01, G-02, G-03

| Metot | Adres | Kim | Yanıt |
|---|---|---|---|
| GET | `/listings` | Herkes | 200 sayfalı ListingSummary |
| GET | `/listings/{id}` | Herkes | 200 ListingDetail |

`GET /listings` parametreleri:

| Parametre | Açıklama |
|---|---|
| `latitude`, `longitude` | Birlikte gönderilir. Yoksa giriş yapan kullanıcının varsayılan konumu kullanılır, o da yoksa `LOCATION_REQUIRED` döner |
| `radiusM` | 500-50000. Gönderilmezse, varsayılan konum kullanılıyorsa onun mesafesi, değilse 5000 |
| `q` | Ürün adı, marka ve mağaza adında arar |
| `categoryId` | Üst kategori seçilirse alt kategorileri de kapsar. Olmayan kategori boş liste döner |
| `label` | `WHOLESALE` ya da `RETAIL` |
| `minDiscountRate` | 0-100 |
| `sort` | `DISTANCE` (varsayılan, yakından uzağa), `DISCOUNT` (yüksek indirim önce), `ENDING_SOON` (erken biten önce). Son ikisinde eşitlikte yakın olan önce gelir |

- **ListingSummary:** `id`, `productId`, `productName`, `coverImageUrl`?, `storeId`, `storeName`, `storeLocation`, `label`, `oldPrice`, `newPrice`, `discountRate`, `minQuantity`?, `endsAt`, `distanceM`?. `distanceM` yalnızca bu listede doludur.
- **ListingDetail:** `id`, `label`, `oldPrice`, `newPrice`, `discountRate`, `minQuantity`?, `stock`?, `startsAt`, `endsAt`, `product` (Product), `store` (Store)

Kurallar:

1. Yalnızca [görünür ilanlar](02-database-design.md#6-ilan) döner, görünmeyen ilanın sayfası 404 verir.
2. Liste ve harita aynı adresi kullanır. Harita `size=100` ister.
3. İlan sayfasını her açma bir görüntülenmedir. Satıcının kendi ilanına bakması sayılmaz. Görüntülenme kaydedilemezse ilan yine gösterilir.
4. Gönderilen konum yalnızca aramada kullanılır, saklanmaz.

## 5. Ürün ve mağaza sayfaları, kategoriler

Özellikler: G-02, G-03

| Metot | Adres | Kim | Yanıt |
|---|---|---|---|
| GET | `/products/{id}` | Herkes | 200 ProductPage |
| GET | `/products/{id}/listings` | Herkes | 200 sayfalı ListingSummary, yüksek indirim önce |
| GET | `/stores/{id}` | Herkes | 200 StorePage |
| GET | `/stores/{id}/listings` | Herkes | 200 sayfalı ListingSummary, yüksek indirim önce |
| GET | `/stores/{id}/reviews` | Herkes | 200 sayfalı Review, yeni yazılan önce |
| GET | `/categories` | Herkes | 200 Category dizisi |
| GET | `/files/{name}` | Herkes | 200 fotoğraf |

- **Product:** `id`, `name`, `description`?, `brand`?, `unit`, `categoryId`, `categoryName`, `images`. `images` sıralı `{"id", "url"}` dizisidir, ilki kapaktır.
- **ProductPage:** Product alanları ve `followed` (giriş yapan kullanıcı takip ediyor mu, girişsiz `false`)
- **Store:** `id`, `name`, `description`?, `phone`, `address`, `location`, `logoUrl`?, `workingHours`?, `averageRating`?, `reviewCount`
- **StorePage:** Store alanları, `followed` ve `myReview`? (giriş yapanın bu mağazaya yazdığı Review)
- **Category:** `id`, `name`, `icon`?, `parentId`?, `isActive`, `children` (alt kategoriler, aynı alanlarla)

Kurallar:

1. Ürün sayfası, ürün etkin ve satıcısı `ACTIVE` ise açılır. Mağaza sayfası, mağaza `APPROVED` ve sahibi `ACTIVE` ise açılır. Bunların ilan ve yorum listeleri de aynı koşula bağlıdır, yoksa 404 döner.
2. `averageRating` bütün yorumlardan hesaplanır, iki ondalığa yuvarlanır (yarım yukarı). Yorum yoksa boştur.
3. `/categories` yalnızca etkin kategorileri ağaç olarak verir. Üst kategori kapalıysa altları da gelmez. İki seviye de ada göre sıralıdır.
4. Fotoğraf yanıtı bir yıl önbellekte tutulabilir (`Cache-Control: public, max-age=31536000, immutable`), çünkü her yüklemede ad değişir.

## 6. Takip

Özellik: G-10

| Metot | Adres | Kim | Yanıt |
|---|---|---|---|
| PUT | `/follows/products/{id}` | `FOLLOW_CREATE` | 204 |
| DELETE | `/follows/products/{id}` | `FOLLOW_DELETE` | 204 |
| GET | `/follows/products` | `FOLLOW_READ` | 200 sayfalı Follow |
| PUT | `/follows/stores/{id}` | `FOLLOW_CREATE` | 204 |
| DELETE | `/follows/stores/{id}` | `FOLLOW_DELETE` | 204 |
| GET | `/follows/stores` | `FOLLOW_READ` | 200 sayfalı Follow |
| PUT | `/follows/categories/{id}` | `FOLLOW_CREATE` | 204 |
| DELETE | `/follows/categories/{id}` | `FOLLOW_DELETE` | 204 |
| GET | `/follows/categories` | `FOLLOW_READ` | 200 sayfalı Follow |

**Follow:** `id` (ürünün, mağazanın ya da kategorinin), `name`, `imageUrl`? (ürünün kapağı ya da mağazanın logosu), `available`, `followedAt`

1. Son takip edilen önce gelir.
2. İkinci kez takip etmek ya da takip edilmeyeni bırakmak hata vermez, yine 204 döner.
3. Yalnızca sayfası açılan ürün ve mağaza ile `/categories` listesinde görünen kategori takip edilebilir, diğerleri 404 döner.
4. Takip edilen kayıt sonradan kapanırsa listede `available: false` ile kalır.

## 7. Bildirim

Özellikler: G-08, G-29

| Metot | Adres | Kim | Gövde ya da parametre | Yanıt |
|---|---|---|---|---|
| GET | `/notifications` | Giriş | `unreadOnly` (varsayılan `false`) | 200 sayfalı Notification, yeni önce |
| GET | `/notifications/unread-count` | Giriş | | 200 `{"count": 3}` |
| POST | `/notifications/{id}/read` | Giriş | | 204 |
| POST | `/notifications/read-all` | Giriş | | 204 |
| PUT | `/device-tokens` | Giriş | `token`* (512), `platform`* (`ANDROID`, `IOS`) | 204 |

**Notification:** `id`, `type`, `listingId`?, `storeId`?, `title`, `body`, `isRead`, `createdAt`

| Tür | Başlık | Metin |
|---|---|---|
| `NEW_LISTING` | `<ürün> indirimde` | `<mağaza>: 100 TL yerine 75 TL (%25 indirim).` Toptanda sonuna ` Toptan, en az 10 adet.` eklenir |
| `LISTING_REMOVED` | `<ürün> ilanın kaldırıldı` | Yöneticinin yazdığı neden |
| `STORE_APPROVED` | `<mağaza> onaylandı` | `Artık ürün ekleyip bu mağazada ilan açabilirsin.` |
| `STORE_REJECTED` | `<mağaza> başvurusu reddedildi` | Yöneticinin yazdığı neden |
| `STORE_SUSPENDED` | `<mağaza> askıya alındı` | `Mağazan ve ilanların müşterilere görünmüyor.` |
| `STORE_REACTIVATED` | `<mağaza> yeniden açıldı` | `Süresi geçmemiş ilanların yeniden görünüyor.` |

1. Sayılar Türkçe yazılır, gereksiz sıfır atılır: `1.250,5 TL`. Başlık 150 karakteri geçerse ürün adı kısaltılır ve sonuna `…` konur.
2. `NEW_LISTING`, ilan ilk kez yayına girince ürünü, mağazayı ya da kategoriyi (üst kategorisi dahil) takip edenlere gider. Birkaç nedenle uygun olan kişi tek bildirim alır (K-19).
3. Kategori takibinde mağaza, kullanıcının varsayılan konumunun mesafesi içinde olmalıdır (K-20). Ürün ve mağaza takibinde uzaklığa bakılmaz.
4. İlanın satıcısına ve engelli kullanıcılara `NEW_LISTING` gitmez.
5. Uygulama açılınca ve girişten sonra `PUT /device-tokens` çağırır. Telefon başka hesaptaysa kayıt yeni hesaba geçer.
6. Anlık bildirim, aynı başlık ve metinle birlikte `type`, `listingId` ve `storeId` alanlarını taşır; böylece dokununca doğru ekran açılır. Gönderilemezse uygulama içindeki bildirim yine kalır. Firebase'in geçersiz saydığı telefon kaydı silinir.

## 8. Yorum ve şikayet

Özellikler: G-11, G-12

| Metot | Adres | Kim | Gövde | Yanıt |
|---|---|---|---|---|
| POST | `/stores/{id}/reviews` | `REVIEW_CREATE` | `rating`* (1-5 tam sayı), `comment` (1000) | 201 Review |
| PATCH | `/reviews/{id}` | `REVIEW_UPDATE` | `rating`, `comment` (1000) | 200 Review |
| DELETE | `/reviews/{id}` | `REVIEW_DELETE` | | 204 |
| POST | `/listings/{id}/reports` | `REPORT_CREATE` | `reason`*, `description` (1000) | 201 Report |

- **Review:** `id`, `authorName`, `rating`, `comment`?, `own` (kendi yorumu mu), `createdAt`, `updatedAt`
- **Report:** `id`, `listingId`, `reason`, `description`?, `status`, `createdAt`

1. Yorum listesinde yazanın adı kısaltılır: "Ayşe Nur yılmaz" yerine "Ayşe Nur Y." görünür. Tek kelimelik ad olduğu gibi kalır. Silinmiş hesapta "Silinmiş kullanıcı" yazar (K-03).
2. Yalnızca sayfası açılan mağazaya yorum yapılır. Sırayla kendi mağazası (`CANNOT_REVIEW_OWN_STORE`, K-22) ve önceki yorum (`REVIEW_ALREADY_EXISTS`, K-21) denetlenir.
3. Mağaza sonradan askıya alınsa da müşteri kendi yorumunu değiştirebilir ve silebilir.
4. Ondalıklı puan yuvarlanmaz, alan hatası döner.
5. Yalnızca görünür ilan şikayet edilir. Sırayla kendi ilanı (`CANNOT_REPORT_OWN_LISTING`) ve açık şikayet (`REPORT_ALREADY_OPEN`) denetlenir. Şikayet sonuçlanınca, ilan hâlâ görünüyorsa yeniden şikayet edilebilir. Şikayet, ilanı kendiliğinden kaldırmaz (K-23).
6. `reason` değerleri: `WRONG_PRICE`, `NOT_AVAILABLE`, `MISLEADING`, `INAPPROPRIATE`, `OTHER`. `OTHER` için `description` zorunludur.

## 9. Satıcı: mağaza

Özellikler: G-15, G-16

| Metot | Adres | Kim | Gövde | Yanıt |
|---|---|---|---|---|
| POST | `/seller/stores` | `STORE_CREATE` | `name`* (120), `description` (2000), `phone`*, `address`* (500), `location`*, `workingHours`, `taxNumber`* | 201 SellerStore |
| GET | `/seller/stores` | `STORE_READ_OWN` | | 200 sayfalı SellerStore, eklenme sırasıyla |
| GET | `/seller/stores/{id}` | `STORE_READ_OWN` | | 200 SellerStore |
| PATCH | `/seller/stores/{id}` | `STORE_UPDATE` | `name` (120), `description` (2000), `phone`, `address` (500), `location`, `workingHours` | 200 SellerStore |
| PUT | `/seller/stores/{id}/logo` | `STORE_UPDATE` | `file`* | 200 SellerStore |
| DELETE | `/seller/stores/{id}` | `STORE_DELETE` | | 204 |
| POST | `/seller/stores/{id}/applications` | `STORE_CREATE` | `taxNumber`* | 201 SellerStore |

- **SellerStore:** Store alanları, `status` ve `lastApplication` (Application)
- **Application:** `id`, `taxNumber`, `status`, `rejectionReason`?, `createdAt`, `reviewedAt`?

1. Mağaza ve ilk başvurusu birlikte oluşur.
2. `phone` mağazanın iletişim numarasıdır, cep ya da sabit hat olabilir. En az 7, en fazla 20 karakterdir; rakam, boşluk, `(`, `)`, `-` ve başta `+` içerebilir. Yazıldığı gibi saklanır.
3. `taxNumber` 10 ya da 11 rakamdır. Yalnızca mağaza sahibine ve başvuruları gören yöneticiye döner.
4. `workingHours` [tasarımdaki biçimdedir](02-database-design.md#4-mağaza). Saatler `SS:DD` yazılır, kapanış açılıştan sonradır. `PATCH` bütün haftayı değiştirir.
5. Yeniden başvuru yalnızca son başvurusu reddedilmiş `PENDING` mağaza için yapılır. Sırayla mağaza durumu (`INVALID_STORE_STATUS`) ve bekleyen başvuru (`APPLICATION_ALREADY_PENDING`) denetlenir.
6. Onaylı mağazanın bilgileri yeniden onay beklemeden değişir. Askıdaki ve onay bekleyen mağaza da düzenlenebilir.
7. İlanı olan mağaza silinemez (`STORE_HAS_LISTINGS`, K-13).

## 10. Satıcı: ürün

Özellik: G-17

| Metot | Adres | Kim | Gövde ya da parametre | Yanıt |
|---|---|---|---|---|
| POST | `/seller/products` | `PRODUCT_CREATE` | `name`* (150), `categoryId`*, `description` (5000), `brand` (80), `unit`* (`PIECE`, `KG`, `BOX`) | 201 SellerProduct |
| GET | `/seller/products` | `PRODUCT_READ_OWN` | `q` (ad ve marka), `categoryId` (altları dahil), `isActive` | 200 sayfalı SellerProduct, yeni önce |
| GET | `/seller/products/{id}` | `PRODUCT_READ_OWN` | | 200 SellerProduct |
| PATCH | `/seller/products/{id}` | `PRODUCT_UPDATE` | `name` (150), `categoryId`, `description` (5000), `brand` (80), `unit`, `isActive` | 200 SellerProduct |
| DELETE | `/seller/products/{id}` | `PRODUCT_DELETE` | | 204 |
| POST | `/seller/products/{id}/images` | `PRODUCT_UPDATE` | `file`* | 201 SellerProduct |
| PUT | `/seller/products/{id}/images/order` | `PRODUCT_UPDATE` | `imageIds`* | 200 SellerProduct |
| DELETE | `/seller/products/{id}/images/{imageId}` | `PRODUCT_UPDATE` | | 200 SellerProduct |

**SellerProduct:** Product alanları, `isActive` ve `createdAt`

1. Ürün eklemek için en az bir onaylı mağaza gerekir (`NO_APPROVED_STORE`, K-10). Sonra kategori denetlenir: kategorinin kendisi ya da üst kategorisi kapalıysa `CATEGORY_INACTIVE` döner. Üst kategori de seçilebilir.
2. `PATCH` içinde kategori yalnızca değişiyorsa denetlenir. Ürünün kategorisi sonradan kapansa da ürün düzenlenebilir.
3. `SCHEDULED` ya da `ACTIVE` ilanı olan ürün kapatılamaz (`PRODUCT_HAS_OPEN_LISTINGS`). Geçmişte bile ilanı olan ürün silinemez (`PRODUCT_HAS_LISTINGS`, K-13).
4. Yeni fotoğraf sona eklenir. Altıncı fotoğraf `IMAGE_LIMIT_EXCEEDED` döner (K-11). Silinince kalanlar 1'den başlayarak yeniden numaralanır.
5. `imageIds` ürünün bütün fotoğraflarını birer kez, istenen sırayla içerir.

## 11. Satıcı: ilan ve sayılar

Özellikler: G-18, G-19, G-27

| Metot | Adres | Kim | Gövde ya da parametre | Yanıt |
|---|---|---|---|---|
| POST | `/seller/listings` | `LISTING_CREATE` | `productId`*, `storeId`*, `label`*, `oldPrice`*, `newPrice`*, `minQuantity`, `stock`, `startsAt`, `endsAt`* | 201 SellerListing |
| GET | `/seller/listings` | `LISTING_READ_OWN` | `storeId`, `productId`, `label`, `status` | 200 sayfalı SellerListing, yeni önce |
| GET | `/seller/listings/{id}` | `LISTING_READ_OWN` | | 200 SellerListing |
| PATCH | `/seller/listings/{id}` | `LISTING_UPDATE` | `label`, `oldPrice`, `newPrice`, `minQuantity`, `stock`, `startsAt`, `endsAt` | 200 SellerListing |
| POST | `/seller/listings/{id}/end` | `LISTING_UPDATE` | | 200 SellerListing |
| GET | `/seller/statistics` | `STATS_READ_OWN` | `storeId` | 200 SellerStatistics |
| GET | `/seller/statistics/listings` | `STATS_READ_OWN` | `storeId` | 200 sayfalı ListingStatistics, çok görüntülenen önce |

- **SellerListing:** `id`, `productId`, `productName`, `coverImageUrl`?, `storeId`, `storeName`, `label`, `oldPrice`, `newPrice`, `discountRate`, `minQuantity`?, `stock`?, `startsAt`, `endsAt`, `status`, `createdAt`
- **SellerStatistics:** `totalViews`, `activeListings`, `storeFollowers`, `productFollowers`
- **ListingStatistics:** `listingId`, `productId`, `productName`, `storeId`, `storeName`, `label`, `status`, `startsAt`, `endsAt`, `views`, `productFollowers`

İlan kuralları:

1. Fiyatlar 0'dan büyük, en fazla 10 basamak ve 2 ondalıklıdır. `stock` 0'dan büyüktür. Yeni fiyat eskisinden düşüktür (K-15). İndirim oranını sistem hesaplar, gönderilirse yok sayılır.
2. İlan hemen başlasın isteniyorsa `startsAt` gönderilmez, ilan `ACTIVE` açılır, yönetici onayı beklemez (K-14). İleri bir zaman gönderilirse `SCHEDULED` olur. Geçmiş zaman alan hatasıdır.
3. Ürün ve mağaza satıcının değilse 404 döner. Sonra sırayla mağazanın onayı (`STORE_NOT_APPROVED`), ürünün etkinliği (`PRODUCT_INACTIVE`) ve tarih çakışması (`LISTING_OVERLAP`, K-17) denetlenir. Etiket ya da tarih değiştirilirken de çakışmaya bakılır. Askıdaki mağazanın var olan ilanları düzenlenebilir ve bitirilebilir.
4. Planlı ilanda ürün ve mağaza dışındaki her alan değişir. Yayındaki ilanda yalnızca `newPrice`, `endsAt`, `stock` ve `minQuantity` değişir (K-18). Değişmeyecek alana farklı bir değer gönderilirse (`productId` ve `storeId` dahil) `LISTING_FIELD_LOCKED` döner, aynı değer hata değildir.
5. Toptan ilanda `minQuantity` zorunlu ve en az 2'dir, perakendede gönderilmez (K-16). Etiket perakendeye çevrilirse `minQuantity` kendiliğinden silinir. Toptana çevrilirken `minQuantity` gönderilir.
6. Planlı ilanın başlangıcı değiştirilirse ileri bir zaman olmalıdır, `null` gönderilemez.
7. Bitmiş, kaldırılmış ya da `endsAt` zamanı geçmiş ilan değiştirilemez ve bitirilemez (`LISTING_CLOSED`). Bu denetim, değiştirme isteğindeki alan kurallarından (4-6) önce yapılır.
8. Erken bitirme planlı ilanda da çalışır. Yalnızca durumu `ENDED` yapar.

Sayılar:

9. `storeId` gönderilmezse bütün mağazalar sayılır, başkasının mağazası 404 döner.
10. `totalViews` seçilen mağazalardaki bütün ilanların görüntülenmesidir. `activeListings` yalnızca görünür ilanları sayar.
11. `storeFollowers` ve `productFollowers` takip kayıtlarını sayar, iki mağazayı takip eden kişi iki sayılır. Mağaza seçilirse `productFollowers`, o mağazada ilanı olmuş ürünlerin takipleridir. Satıcı kimin takip ettiğini görmez.

## 12. Yönetici: mağaza, ilan, yorum ve şikayet

Özellikler: G-20, G-21, G-22, G-23

| Metot | Adres | Kim | Gövde ya da parametre | Yanıt |
|---|---|---|---|---|
| GET | `/admin/store-applications` | `STORE_APPLICATION_READ` | `status` | 200 sayfalı AdminApplication, eski önce |
| GET | `/admin/store-applications/{id}` | `STORE_APPLICATION_READ` | | 200 AdminApplication |
| POST | `/admin/store-applications/{id}/approve` | `STORE_APPLICATION_REVIEW` | | 200 AdminApplication |
| POST | `/admin/store-applications/{id}/reject` | `STORE_APPLICATION_REVIEW` | `reason`* (500) | 200 AdminApplication |
| GET | `/admin/stores` | `STORE_READ_ANY` | `q` (mağaza adı), `status` | 200 sayfalı AdminStore, yeni önce |
| PATCH | `/admin/stores/{id}/status` | `STORE_STATUS_UPDATE` | `status`* | 200 AdminStore |
| POST | `/admin/listings/{id}/remove` | `LISTING_REMOVE` | `reason`* (500) | 204 |
| DELETE | `/admin/reviews/{id}` | `REVIEW_DELETE_ANY` | | 204 |
| GET | `/admin/reports` | `REPORT_READ` | `status`, `reason` | 200 sayfalı AdminReport, eski önce |
| GET | `/admin/reports/{id}` | `REPORT_READ` | | 200 AdminReport |
| POST | `/admin/reports/{id}/accept` | `REPORT_REVIEW` | `note`* (500) | 200 AdminReport |
| POST | `/admin/reports/{id}/reject` | `REPORT_REVIEW` | `note` (500) | 200 AdminReport |

- **AdminStore:** Store alanları (`phone` kapanmış mağazada boş), `status`, `ownerId`, `ownerName`, `createdAt`. `ownerName` silinmiş hesapta "Silinmiş kullanıcı" olur.
- **AdminApplication:** Application alanları, `reviewedBy`? (yöneticinin `id` değeri) ve `store` (AdminStore)
- **AdminReport:** Report alanları, `reporterId`, `reporterName` (silinmişse "Silinmiş kullanıcı"), `reviewedBy`?, `reviewedAt`?, `resolutionNote`? ve `listing` (SellerListing)

1. Onay mağazayı `APPROVED` yapar. Rette neden zorunludur, mağaza `PENDING` kalır (K-08). Sonuçlanmış başvuruya ikinci karar verilemez (`APPLICATION_ALREADY_REVIEWED`).
2. Mağaza durumu yalnızca `APPROVED` ile `SUSPENDED` arasında değişir, başka her geçiş `INVALID_STORE_STATUS` döner. Askıdaki mağazanın sayfası ve ilanları görünmez (K-09). İlanların durumu değişmez, askı kalkınca süresi geçmemiş olanlar yeniden görünür.
3. Yönetici `SCHEDULED` ya da `ACTIVE` ilanı kaldırır, diğerleri `LISTING_CLOSED` döner. İlanın açık şikayetleri `ACCEPTED` olur, notları kaldırma nedeni olur.
4. Şikayet haklı bulunursa ilan aynı kuralla kaldırılır ve aynı ilanın diğer açık şikayetleri de aynı notla kapanır. İlan zaten bittiyse durumu değişmez, satıcıya bildirim gitmez, ama şikayetler yine kapanır.
5. Sonuçlanmış şikayete ikinci karar verilemez (`REPORT_ALREADY_REVIEWED`).
6. Satıcı şikayetleri görmez, yalnızca kaldırılma nedenini bildirimde okur (K-24). Yönetici nota şikayet edenin adını yazmamalıdır; arayüz bunu hatırlatır.

## 13. Yönetici: kategori, kullanıcı, rol ve sayılar

Özellikler: G-24, G-25, G-26

| Metot | Adres | Kim | Gövde ya da parametre | Yanıt |
|---|---|---|---|---|
| GET | `/admin/categories` | `CATEGORY_UPDATE` | | 200 Category dizisi, kapalılar dahil |
| POST | `/admin/categories` | `CATEGORY_CREATE` | `name`* (80), `icon` (100), `parentId` | 201 Category |
| PATCH | `/admin/categories/{id}` | `CATEGORY_UPDATE` | `name` (80), `icon` (100), `parentId`, `isActive` | 200 Category |
| DELETE | `/admin/categories/{id}` | `CATEGORY_DELETE` | | 204 |
| GET | `/admin/users` | `USER_READ` | `q` (ad ve e-posta), `role`, `status` | 200 sayfalı AdminUser, yeni önce |
| GET | `/admin/users/{id}` | `USER_READ` | | 200 AdminUser |
| PATCH | `/admin/users/{id}/status` | `USER_STATUS_UPDATE` | `status`* (`ACTIVE`, `BLOCKED`) | 200 AdminUser |
| PUT | `/admin/users/{id}/roles` | `USER_ROLE_UPDATE` | `roles`* (boş olamaz) | 200 AdminUser |
| GET | `/admin/roles` | `ROLE_READ` | | 200 Role dizisi, `id` sırasıyla |
| GET | `/admin/permissions` | `ROLE_READ` | | 200 `{"code", "description"}` dizisi, `code` sırasıyla |
| PUT | `/admin/roles/{id}/permissions` | `ROLE_UPDATE` | `permissions`* | 200 Role |
| GET | `/admin/statistics` | `STATS_READ_ALL` | | 200 AdminStatistics |

- **AdminUser:** `id`, `fullName`, `email`, `status`, `roles`, `createdAt`
- **Role:** `id`, `name`, `description`, `permissions` (alfabetik)
- **AdminStatistics:** `users`, `approvedStores`, `activeListings`, `pendingApplications`, `openReports`

1. Kategoride sırayla seviye (`CATEGORY_DEPTH_EXCEEDED`, K-12) ve aynı ad (`CATEGORY_NAME_EXISTS`) denetlenir. Üst kategori `null` yapılırsa kategori üst seviyeye çıkar. Alt kategorisi olan kategori başkasının altına taşınamaz. Kendisini üst kategori seçmek de `CATEGORY_DEPTH_EXCEEDED` döner.
2. Ürünü ya da alt kategorisi olan kategori silinemez (`CATEGORY_IN_USE`), kapatılabilir. Kapatmak var olan ürün ve ilanları etkilemez.
3. Silinmiş hesaplar kullanıcı listesinde ve sayılarda yoktur, adresleri 404 döner. `users` engelli hesapları da sayar.
4. Engellenen kullanıcının oturumları kapanır. Satıcıysa mağazaları, ürünleri ve ilanları görünmez (K-27); engel kalkınca süresi geçmemiş ilanlar yeniden görünür. Yönetici kendini engelleyemez (`CANNOT_BLOCK_SELF`).
5. Rol değiştirmede sırayla satıcının ilanları (`SELLER_HAS_LISTINGS`) ve son yönetici (`LAST_ADMIN`) denetlenir. Yöneticinin korunan yetkisi alınırsa `PROTECTED_PERMISSION` döner. Rol ve yetki kuralları [giriş dokümanındadır](04-auth.md#5-roller).
6. `activeListings` yalnızca görünür ilanları sayar.

## 14. Hata kodları ve metinleri

### Genel

| Kod | HTTP | Metin |
|---|---|---|
| `VALIDATION_ERROR` | 400 | Gönderilen bilgiler geçersiz. |
| `UNAUTHORIZED` | 401 | Bu işlem için giriş yapmalısın. |
| `FORBIDDEN` | 403 | Bu işlem için yetkin yok. |
| `NOT_FOUND` | 404 | Kayıt bulunamadı. |
| `METHOD_NOT_ALLOWED` | 405 | Bu adres bu işlemi desteklemiyor. |
| `FILE_TOO_LARGE` | 413 | Dosya en fazla 5 MB olabilir. |
| `UNSUPPORTED_FILE_TYPE` | 415 | Yalnızca JPEG, PNG ve WebP fotoğraf yüklenebilir. |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | İstek biçimi desteklenmiyor. |
| `INTERNAL_ERROR` | 500 | Beklenmeyen bir hata oluştu. |

### Hesap ve rol

| Kod | HTTP | Metin |
|---|---|---|
| `EMAIL_ALREADY_EXISTS` | 409 | Bu e-posta adresi zaten kayıtlı. |
| `INVALID_CREDENTIALS` | 401 | E-posta ya da şifre hatalı. |
| `INVALID_REFRESH_TOKEN` | 401 | Oturumun sona erdi, yeniden giriş yapmalısın. |
| `ACCOUNT_BLOCKED` | 403 | Hesabın engellendi. |
| `TOO_MANY_ATTEMPTS` | 429 | Çok fazla hatalı deneme yapıldı, daha sonra yeniden dene. |
| `CURRENT_PASSWORD_WRONG` | 400 | Mevcut şifre hatalı. |
| `ALREADY_SELLER` | 409 | Zaten satıcı hesabın var. |
| `CANNOT_BLOCK_SELF` | 409 | Kendi hesabını engelleyemezsin. |
| `LAST_ADMIN` | 409 | Sistemde en az bir etkin yönetici kalmalı. |
| `PROTECTED_PERMISSION` | 409 | Yönetici rolünün temel yetkileri kaldırılamaz. |
| `SELLER_HAS_LISTINGS` | 409 | Açık ilanı olan kullanıcının satıcı rolü alınamaz. |

### Mağaza, ürün ve kategori

| Kod | HTTP | Metin |
|---|---|---|
| `APPLICATION_ALREADY_PENDING` | 409 | Bu mağazanın bekleyen bir başvurusu var. |
| `APPLICATION_ALREADY_REVIEWED` | 409 | Bu başvuru zaten sonuçlandırılmış. |
| `INVALID_STORE_STATUS` | 409 | Mağazanın durumu bu işleme uygun değil. |
| `STORE_HAS_LISTINGS` | 409 | İlanı olan mağaza silinemez. |
| `NO_APPROVED_STORE` | 409 | Ürün eklemek için onaylı bir mağazan olmalı. |
| `CATEGORY_INACTIVE` | 409 | Bu kategori kullanımda değil. |
| `PRODUCT_HAS_LISTINGS` | 409 | İlanı olan ürün silinemez, kapatılabilir. |
| `PRODUCT_HAS_OPEN_LISTINGS` | 409 | Açık ilanı olan ürün kapatılamaz, önce ilanı bitir. |
| `IMAGE_LIMIT_EXCEEDED` | 409 | Bir ürünün en fazla 5 fotoğrafı olabilir. |
| `CATEGORY_NAME_EXISTS` | 409 | Aynı seviyede bu adda bir kategori var. |
| `CATEGORY_DEPTH_EXCEEDED` | 409 | Kategoriler en fazla iki seviye olabilir. |
| `CATEGORY_IN_USE` | 409 | Ürünü ya da alt kategorisi olan kategori silinemez. |

### İlan, yorum ve şikayet

| Kod | HTTP | Metin |
|---|---|---|
| `LOCATION_REQUIRED` | 400 | Yakındaki ilanlar için konum gerekli. |
| `STORE_NOT_APPROVED` | 409 | İlan açmak için mağaza onaylı olmalı. |
| `PRODUCT_INACTIVE` | 409 | Kapalı ürüne ilan açılamaz. |
| `LISTING_OVERLAP` | 409 | Bu ürünün aynı mağazada ve etikette tarihleri çakışan bir ilanı var. |
| `LISTING_FIELD_LOCKED` | 409 | Bu alan ilanın şu anki durumunda değiştirilemez. |
| `LISTING_CLOSED` | 409 | Bitmiş ya da kaldırılmış ilanda işlem yapılamaz. |
| `REVIEW_ALREADY_EXISTS` | 409 | Bu mağazaya zaten yorum yaptın. |
| `CANNOT_REVIEW_OWN_STORE` | 409 | Kendi mağazana yorum yapamazsın. |
| `REPORT_ALREADY_OPEN` | 409 | Bu ilan için açık bir şikayetin var. |
| `CANNOT_REPORT_OWN_LISTING` | 409 | Kendi ilanını şikayet edemezsin. |
| `REPORT_ALREADY_REVIEWED` | 409 | Bu şikayet zaten sonuçlandırılmış. |

### Alan hatası metinleri

| Durum | Alan | Metin |
|---|---|---|
| Zorunlu alan boş | ilgili alan | Bu alan zorunlu. |
| Çok uzun metin | ilgili alan | En fazla {n} karakter olabilir. |
| Sayı sınırın dışında | ilgili alan | {en az} ile {en çok} arasında olmalı. |
| Tür, tarih ya da seçenek geçersiz | ilgili alan | Geçersiz değer. |
| E-posta biçimi yanlış | `email` | Geçerli bir e-posta adresi gir. |
| Şifre kuralı | `password`, `newPassword` | Şifre 8-72 karakter olmalı. |
| Mağaza telefonu biçimi yanlış | `phone` | Geçerli bir telefon numarası gir. |
| Vergi numarası biçimi yanlış | `taxNumber` | 10 haneli vergi ya da 11 haneli kimlik numarası gir. |
| Çalışma saati yanlış | `workingHours` | Kapanış açılıştan sonra olmalı. |
| Varsayılan işareti kaldırılıyor | `isDefault` | Bunun yerine başka bir konumu varsayılan yap. |
| Yalnız enlem ya da boylam geldi | eksik olan | Enlem ve boylam birlikte gönderilmeli. |
| Kategori yok | `categoryId`, `parentId` | Kategori bulunamadı. |
| Fotoğraf listesi eksik ya da fazla | `imageIds` | Ürünün bütün fotoğrafları birer kez yer almalı. |
| Fiyat 0 ya da eksi, ondalığı fazla | `oldPrice`, `newPrice` | 0'dan büyük, en fazla 2 ondalıklı bir fiyat gir. |
| Yeni fiyat düşük değil | `newPrice` | Yeni fiyat eski fiyattan düşük olmalı. |
| Toptanda minimum adet yok ya da 2'den az | `minQuantity` | Toptan ilanda minimum adet en az 2 olmalı. |
| Perakendede minimum adet var | `minQuantity` | Perakende ilanda minimum adet girilemez. |
| Stok 0 ya da eksi | `stock` | Stok 0'dan büyük olmalı. |
| Başlangıç geçmişte | `startsAt` | Başlangıç geçmişte olamaz. |
| Bitiş geçmişte | `endsAt` | Bitiş gelecekte olmalı. |
| Bitiş başlangıçtan önce | `endsAt` | Bitiş başlangıçtan sonra olmalı. |
| Puan tam sayı değil | `rating` | Puan 1 ile 5 arasında tam sayı olmalı. |
| `OTHER` için açıklama yok | `description` | Diğer nedeni için açıklama yazmalısın. |
| Bilinmeyen yetki kodu | `permissions` | Listede bilinmeyen yetki var. |

Bir alan birkaç kurala uymuyorsa tabloda önce yazan döner. Alanı belli olmayan bozuk JSON'da `errors` boş dizidir.

### Veritabanı kısıtından gelen hatalar

İki istek aynı anda gelirse ikisi de backend denetiminden geçebilir, ama veritabanı ikinciyi reddeder. Bu durumda 500 değil, aşağıdaki kod döner:

| Kısıt | Kod |
|---|---|
| `ux_user_email` | `EMAIL_ALREADY_EXISTS` |
| `ux_store_application_pending` | `APPLICATION_ALREADY_PENDING` |
| `ux_category_name` | `CATEGORY_NAME_EXISTS` |
| `ex_listing_overlap` | `LISTING_OVERLAP` |
| `ux_review_user_store` | `REVIEW_ALREADY_EXISTS` |
| `ux_report_open` | `REPORT_ALREADY_OPEN` |
| `fk_listings_product_id` | `PRODUCT_HAS_LISTINGS` |
| `fk_listings_store_id` | `STORE_HAS_LISTINGS` |
| `fk_products_category_id`, `fk_categories_parent_id` | `CATEGORY_IN_USE` |

## 15. Özelliklerin karşılığı

| Özellik | Bölüm |
|---|---|
| G-01, G-02, G-03 | 4 ve 5 |
| G-04, G-05 | 2 |
| G-06, G-07, G-09, G-13 | 3 |
| G-08, G-29 | 7 |
| G-10 | 6 |
| G-11, G-12 | 8 |
| G-15, G-16 | 9 |
| G-17 | 10 |
| G-18, G-19, G-27 | 11 |
| G-20, G-21, G-22, G-23 | 12 |
| G-24, G-25, G-26 | 13 |
| G-28 | Adresi yoktur, [zamanlayıcı](03-architecture.md#zamanlayıcı-g-28) yapar |
