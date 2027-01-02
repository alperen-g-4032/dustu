# düştü: giriş ve yetki

Bu doküman kullanıcının nasıl giriş yaptığını ve kimin neyi yapabildiğini anlatır. [Gereksinimlere](01-requirements.md) ve [veritabanı tasarımına](02-database-design.md) dayanır. Adreslerin alanları ve hata metinleri [05-api.md](05-api.md) dosyasındadır.

## 1. İki ayrı soru

- **Giriş (authentication):** Bu kişi kim? E-posta ve şifreyle anlaşılır.
- **Yetki (authorization):** Bu kişi bu işi yapabilir mi? Rollerine verilen yetkilerle anlaşılır.

İkisi de her istekte backend'de denetlenir. Ekranda bir düğmeyi gizlemek güvenlik sayılmaz (K-25).

## 2. Oturum

Girişte iki anahtar (token) verilir:

| Anahtar | Ömrü | Ne işe yarar | Sunucuda |
|---|---|---|---|
| Erişim (access) | 15 dakika | Her istekte gönderilir | Saklanmaz, imzalı JWT'dir |
| Yenileme (refresh) | 30 gün | Yalnızca yeni erişim anahtarı almaya yarar | `refresh_tokens` tablosunda SHA-256 özeti |

Erişim anahtarı kısa ömürlüdür, çalınırsa çabuk geçersiz olur. Yenileme anahtarı sayesinde kullanıcı 15 dakikada bir şifre yazmaz.

1. Korumalı isteklerde `Authorization: Bearer <erişim anahtarı>` başlığı bulunur.
2. Erişim anahtarı HS256 ile imzalanır. İçinde yalnızca `sub` (kullanıcının `id` değeri), `iat` ve `exp` vardır.
3. Yenileme anahtarı 32 rastgele bayttır, Base64URL ile yazılır.
4. Yenilemede eski yenileme anahtarı iptal edilir, yeni bir çift verilir.
5. İptal edilmiş yenileme anahtarı yeniden kullanılırsa çalınmış sayılır, kullanıcının bütün yenileme anahtarları iptal edilir. Bu iptal, istek hata dönse de kaydedilir.
6. Çıkışta o anahtar; şifre değişince, engellenince ve hesap silinince bütün yenileme anahtarları geçersiz olur.
7. Backend her istekte kullanıcının durumunu ve yetkilerini veritabanından okur. Engelleme ve yetki değişikliği bu sayede 15 dakika beklemeden geçerli olur.

### Mobil ve web

- Mobil, anahtarları telefonun güvenli alanında saklar.
- Web, erişim anahtarını bellekte, yenileme anahtarını `localStorage` içinde tutar. Bu basit yoldur; sayfaya kötü kod sızarsa anahtar okunabilir. Bu yüzden web, kullanıcının yazdığı metni hiçbir yerde HTML olarak göstermez.
- Erişim anahtarının süresi dolunca istemci önce yeniler, sonra isteği tekrarlar. Aynı anda birden fazla yenileme isteği göndermez, yoksa 5. kural bütün oturumları kapatır.
- `/auth/` ile başlayan adreslere `Authorization` başlığı gönderilmez.

## 3. Hesap kuralları

### Kayıt ve giriş

1. Kayıtta yalnızca `CUSTOMER` ya da `SELLER` seçilir. `SELLER` seçen kişi `CUSTOMER` rolünü de alır.
2. E-posta küçük harfe çevrilir, başındaki ve sonundaki boşluklar silinir.
3. Şifre 8-72 karakterdir ve UTF-8 olarak 72 baytı geçmez. Yalnızca BCrypt özeti saklanır (K-26); BCrypt daha uzun şifreyi okuyamaz.
4. Giriş hatası, e-postanın kayıtlı olup olmadığını söylemez. Kayıtlı olmayan e-postada da BCrypt çalıştırılır, yanıt süresi de bunu belli etmez.
5. Bir e-posta için 15 dakikada 5 hatalı denemeden sonra giriş 429 döner. Süre ilk hatalı denemeden başlar. Sayaç bellekte tutulur, başarılı girişte sıfırlanır.
6. Engelli hesap doğru şifreyle 403 `ACCOUNT_BLOCKED` döner. Şifre yanlışsa yalnızca `INVALID_CREDENTIALS` döner.

### Satıcı olma ve hesap silme

- Müşteri sonradan satıcı rolü alabilir (G-13). İlan vermek için onaylı mağaza gerekir.
- Hesap silme şifreyle onaylanır ve geri alınamaz (K-01, K-02). Adımları [veritabanı tasarımındadır](02-database-design.md#hesap-silme-g-09). Kullanıcı satıcıysa arayüz, silmeden önce ilanlarının biteceğini, mağazalarının ve ürünlerinin kapanacağını söyler (K-04).

### İlk yönetici

Uygulama açılırken etkin yönetici yoksa `ADMIN_EMAIL` ve `ADMIN_PASSWORD` ile bir hesap oluşturur. Adı `Yönetici`, rolü `ADMIN` olur. Bu e-posta zaten kayıtlıysa o hesaba yetki verilmez, hata loga yazılır. Diğer yöneticilere rolü bir yönetici verir.

## 4. Denetim sırası

Her istek bu sırayla denetlenir, ilk hatada durur:

| Sıra | Soru | Hata |
|---|---|---|
| 1 | Geçerli bir anahtar var mı? | 401 `UNAUTHORIZED` |
| 2 | Hesap engelli mi? | 403 `ACCOUNT_BLOCKED` |
| 3 | Gereken yetki var mı? | 403 `FORBIDDEN` |
| 4 | Gönderilen alanlar doğru mu? | 400 `VALIDATION_ERROR` |
| 5 | Kayıt var mı ve bu kullanıcının mı? | 404 `NOT_FOUND` |
| 6 | İş kuralları uygun mu? | 409 |

- Başkasının kaydına 403 değil 404 döner. Böylece kaydın var olduğu da belli olmaz.
- Herkese açık adreste anahtar gerekmez. Yine de geçersiz bir anahtar gönderilirse 401, engelli kullanıcının anahtarı gönderilirse 403 döner.
- Silinmiş hesabın anahtarı geçersiz sayılır.

Adres ve yetki eşlemesi backend'de tek yerde, `common/security/SecurityConfig` içinde yazılır. Listede olmayan her adres giriş ister. Eşleme tek yerde olunca hem [adres tablolarıyla](05-api.md) karşılaştırmak kolaydır hem de yetki, alanlardan önce denetlenir.

CORS yalnızca web arayüzünün adresine açıktır.

## 5. Roller

| Rol | Kim |
|---|---|
| `CUSTOMER` | Müşteri |
| `SELLER` | Satıcı. `CUSTOMER` rolünü de taşır |
| `ADMIN` | Yönetici |

Bu üç rol ve aşağıdaki yetki kodları uygulamayla gelir. Yönetici rolün yetkilerini ve kullanıcının rollerini değiştirir (G-25).

1. Backend role değil yetki koduna bakar. Bir işi başka role vermek için kod değişmez, `role_permissions` tablosu değişir.
2. `ADMIN` rolünden `ROLE_READ`, `ROLE_UPDATE` ve `USER_ROLE_UPDATE` alınamaz, yoksa yetkileri düzeltecek kimse kalmaz.
3. Kullanıcının en az bir rolü olur. `SELLER` verilirse `CUSTOMER` da eklenir.
4. `SCHEDULED` ya da `ACTIVE` ilanı olan kullanıcıdan `SELLER` rolü alınamaz. Rol alınınca mağazaları ve ürünleri silinmez, ama kullanıcı onları yönetemez.
5. Sistemde en az bir etkin yönetici kalır. Rol alma ve hesap silmede denetlenir (K-05).
6. Yönetici kendini engelleyemez. Engellenen kullanıcının satıcı sayfaları görünmez (K-27).

## 6. Yetki tablosu

Toplam 36 yetki vardır. Bu tablo `V2__seed_roles_and_permissions.sql` dosyasına aynen yazılır. Açıklama, `permissions.description` alanıdır.

| Yetki | Açıklama | CUSTOMER | SELLER | ADMIN |
|---|---|:-:|:-:|:-:|
| `FOLLOW_CREATE` | Takip etme | ✓ | | |
| `FOLLOW_READ` | Takiplerini görme | ✓ | | |
| `FOLLOW_DELETE` | Takibi bırakma | ✓ | | |
| `REVIEW_CREATE` | Yorum ekleme | ✓ | | |
| `REVIEW_UPDATE` | Kendi yorumunu değiştirme | ✓ | | |
| `REVIEW_DELETE` | Kendi yorumunu silme | ✓ | | |
| `REPORT_CREATE` | İlan şikayet etme | ✓ | | |
| `STORE_CREATE` | Mağaza açma ve başvuru | | ✓ | |
| `STORE_READ_OWN` | Kendi mağazalarını görme | | ✓ | |
| `STORE_UPDATE` | Kendi mağazasını değiştirme | | ✓ | |
| `STORE_DELETE` | Kendi mağazasını silme | | ✓ | |
| `PRODUCT_CREATE` | Ürün ekleme | | ✓ | |
| `PRODUCT_READ_OWN` | Kendi ürünlerini görme | | ✓ | |
| `PRODUCT_UPDATE` | Kendi ürününü değiştirme | | ✓ | |
| `PRODUCT_DELETE` | Kendi ürününü silme | | ✓ | |
| `LISTING_CREATE` | İlan açma | | ✓ | |
| `LISTING_READ_OWN` | Kendi ilanlarını görme | | ✓ | |
| `LISTING_UPDATE` | Kendi ilanını değiştirme ve bitirme | | ✓ | |
| `STATS_READ_OWN` | Kendi sayılarını görme | | ✓ | |
| `USER_READ` | Kullanıcıları görme | | | ✓ |
| `USER_STATUS_UPDATE` | Kullanıcı engelleme | | | ✓ |
| `USER_ROLE_UPDATE` | Kullanıcı rollerini değiştirme | | | ✓ |
| `ROLE_READ` | Rolleri ve yetkileri görme | | | ✓ |
| `ROLE_UPDATE` | Rol yetkilerini değiştirme | | | ✓ |
| `STORE_APPLICATION_READ` | Mağaza başvurularını görme | | | ✓ |
| `STORE_APPLICATION_REVIEW` | Mağaza başvurusunu sonuçlandırma | | | ✓ |
| `STORE_READ_ANY` | Bütün mağazaları görme | | | ✓ |
| `STORE_STATUS_UPDATE` | Mağazayı askıya alma ve açma | | | ✓ |
| `CATEGORY_CREATE` | Kategori ekleme | | | ✓ |
| `CATEGORY_UPDATE` | Kategori değiştirme | | | ✓ |
| `CATEGORY_DELETE` | Kategori silme | | | ✓ |
| `LISTING_REMOVE` | İlan kaldırma | | | ✓ |
| `REVIEW_DELETE_ANY` | Uygunsuz yorumu kaldırma | | | ✓ |
| `REPORT_READ` | Şikayetleri görme | | | ✓ |
| `REPORT_REVIEW` | Şikayet sonuçlandırma | | | ✓ |
| `STATS_READ_ALL` | Genel sayıları görme | | | ✓ |

`roles.description` değerleri: `Müşteri`, `Satıcı`, `Yönetici`.

## 7. Denenmesi zorunlu durumlar

- Yetki isteyen her adres anahtarsız 401, yetkisiz 403 döner. Test adresleri uygulamadan kendisi toplar, yeni eklenen adres unutulmaz.
- Veritabanındaki yetkiler yukarıdaki tabloyla aynıdır.
- Yetkisi alınan ya da engellenen kullanıcının elindeki anahtar, sonraki istekte 403 alır.
- Bir satıcı başka satıcının mağazasını, ürününü ve ilanını göremez ve değiştiremez (404).
- Şifre özeti ve vergi numarası, görmemesi gereken hiç kimseye dönmez.
