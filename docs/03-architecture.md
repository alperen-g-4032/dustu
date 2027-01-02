# düştü: mimari

Bu doküman uygulamanın hangi parçalardan oluştuğunu, hangi teknolojilerin kullanıldığını ve kodun nasıl düzenlendiğini anlatır. [Gereksinimlere](01-requirements.md) ve [veritabanı tasarımına](02-database-design.md) dayanır. Giriş ve yetki kuralları [04-auth.md](04-auth.md), adresler [05-api.md](05-api.md) dosyasındadır.

Prompt'larda buradaki sürümler, klasörler ve adlar aynen kullanılır. Tasarım değişirse önce bu doküman güncellenir.

## 1. Genel yapı

```mermaid
flowchart LR
  M[Mobil uygulama<br/>Flutter] -->|HTTPS, JSON| A[Backend<br/>Spring Boot]
  W[Web arayüzü<br/>React] -->|HTTPS, JSON| A
  A --> D[(PostgreSQL + PostGIS)]
  A --> G[Fotoğraf klasörü]
  A --> F[Firebase Cloud Messaging]
  F -->|anlık bildirim| M
```

- Mobil ve web aynı backend'i kullanır. Kurallar tek yerde yazılır, iki arayüz farklı davranamaz.
- Backend tek uygulamadır, içi modüllere ayrılır. Böylece kurması, denemesi ve yayınlaması kolaydır.
- Firebase yalnızca telefona anlık bildirim iletir. Bütün veriler PostgreSQL'de durur.

## 2. Teknolojiler

### Backend

| Alan | Seçim | Neden |
|---|---|---|
| Dil | Java 21 | Doğrulama dersi Java istiyor. Uzun süre desteklenen bir sürüm |
| Çatı | Spring Boot 4.2.1 | Giriş, veritabanı ve test araçları hazır gelir |
| Derleme | Maven | Java'da yaygın, GitHub Actions'ta hazır kurulu |
| Veritabanı | PostgreSQL 18, PostGIS 3.7 | "Yakınımdaki ilanlar" sorgusu ve ilan çakışması veritabanında çözülür |
| Veri erişimi | Spring Data JPA, Hibernate Spatial | Tabloları Java sınıfı olarak kullanmayı sağlar |
| Tablo değişiklikleri | Flyway | Her değişiklik numaralı bir dosyadır, her bilgisayarda aynı tablolar oluşur |
| Güvenlik | Spring Security, JWT | Web ve mobil aynı girişi kullanır |
| API sayfası | springdoc-openapi 3.3.1 | Adresleri gösteren sayfayı koddan üretir |
| Test | JUnit, Mockito, Testcontainers | Testcontainers, testte gerçek PostgreSQL açar |

### Mobil

| Alan | Seçim | Neden |
|---|---|---|
| Çatı | Flutter 3.50 (kararlı sürüm) | Mobil dersi istiyor. Tek kodla Android ve iOS |
| Durum yönetimi | `flutter_riverpod` | Yükleniyor, hata ve boş durumlarını düzenli yönetir |
| Sayfa geçişi | `go_router` | Role göre ekran engellemek kolaydır |
| Backend isteği | `dio` | Her isteğe oturum anahtarını tek yerden ekler |
| Oturum saklama | `flutter_secure_storage` | Telefonun güvenli alanını kullanır |
| Harita | `flutter_map`, OpenStreetMap | Ücretsizdir, anahtar istemez |

### Web

| Alan | Seçim | Neden |
|---|---|---|
| Çatı | React 19, TypeScript, Vite | Yaygındır. TypeScript yanlış alan adını yazarken gösterir |
| Sayfa geçişi | React Router | React'te en yaygın seçenek |
| Backend isteği | TanStack Query | Yükleniyor ve hata durumlarını hazır verir |
| Harita | Leaflet, OpenStreetMap | Mobildeki haritayla aynı kaynak |
| Tarayıcı testi | Selenium 4, Java, JUnit | Doğrulama dersi istiyor |

Mobil ve web paketlerinin tam sürümleri, o projeler kurulurken `pubspec.lock` ve `package-lock.json` dosyalarına yazılır.

### Çalıştırma

| Alan | Seçim | Neden |
|---|---|---|
| CI/CD | GitHub Actions | Kod zaten GitHub'da, ayrı sunucu gerekmez |
| Paketleme | Docker | Uygulama her bilgisayarda aynı şekilde çalışır |

## 3. Klasörler

```
dustu/
├── docs/              gereksinimler, tasarım, modüller ve prompt'lar
├── backend/
│   ├── pom.xml
│   ├── compose.yaml   yerel veritabanı
│   ├── Dockerfile     yayın paketi
│   └── src/
├── mobile/            Flutter uygulaması
├── web/
│   ├── src/           React uygulaması
│   ├── Dockerfile     yayın paketi
│   ├── e2e/           Selenium testleri (ayrı Maven projesi)
│   └── ai-agent/      yapay zeka test ajanı
└── .github/workflows/ci.yml
```

### Backend

Maven kimliği `com.dustu:dustu-backend`, ana paket `com.dustu`.

```
com.dustu
├── DustuApplication
├── common/
│   ├── config/        ayarlar, Clock
│   ├── entity/        id, created_at ve updated_at için üst sınıflar
│   ├── error/         ErrorCode, ApiException, hata yanıtları
│   ├── security/      token denetimi, adres ve yetki eşlemesi
│   ├── web/           sayfalama, konum gibi ortak istek ve yanıtlar
│   ├── push/          PushSender
│   └── storage/       StorageService, fotoğraf adresi
├── user/              kayıt, giriş, profil, konum, hesap silme, kullanıcı yönetimi
├── role/              roller ve yetkiler
├── store/             mağaza ve başvurular
├── category/
├── product/           ürün ve fotoğrafları
├── listing/           ilan, yakındakiler, zamanlayıcı, görüntülenme
├── follow/
├── notification/      bildirimler ve kayıtlı telefonlar
├── review/
├── report/
└── statistics/
```

Her modülün içinde gerekenler şu adlarla açılır: `controller`, `service`, `repository`, `entity`, `dto`, `event`.

### Mobil

Derste örnek verilen düzen kullanılır.

```
lib/
├── core/              tema, sayfa geçişleri, dio ayarı, hata çevirisi
├── models/            backend'den gelen veriler
├── services/          backend istekleri
├── repositories/      veriyi ekranlara hazırlayan katman
├── providers/         Riverpod durumları
├── screens/
└── widgets/
```

- Ekranlar [gereksinimlerde](01-requirements.md#4-mobil-ekranlar) listelidir. `go_router`, kullanıcının yetkisi olmayan ekranı açmaz; menüde de göstermez.
- Veri gösteren ekranlar üç ortak parçayı kullanır: yükleniyor, hata (yeniden dene düğmesiyle) ve boş liste.
- Ölçüler ekran boyutuna göre ayarlanır, sabit genişlik kullanılmaz.
- Uygulama Android ve iOS için hazırlanır, en az birinde emülatörde ya da gerçek telefonda baştan sona denenir.
- Haritada OpenStreetMap kaynak yazısı görünür, kullanım şartı budur. Web'deki harita için de geçerlidir.

### Web

```
src/
├── api/               backend istekleri ve tipleri
├── auth/              oturum ve role göre sayfa engelleme
├── components/
├── pages/
└── main.tsx
```

## 4. Backend kuralları

### Katmanlar

| Katman | Görevi |
|---|---|
| `controller` | İsteği alır, alanları doğrular, servisi çağırır, yanıtı döner |
| `service` | İş kuralları, sahiplik denetimi ve transaction |
| `repository` | Yalnızca veri okuma ve yazma |
| `entity` | Tablonun Java karşılığı. API'den hiçbir zaman dönmez |
| `dto` | İstek ve yanıt alanları, `record` olarak yazılır |

Bu ayrım sayesinde iş kuralları, veritabanı açılmadan birim testiyle denenebilir.

### Modüller arası

1. Bir modül başka modülün `repository` sınıfını kullanmaz, `service` sınıfını çağırır.
2. Tek sorguda birkaç modülün tablosunu birleştirmek gereken yerlerde doğrudan SQL yazılabilir: yakındaki ve görünür ilanlar, zamanlayıcı, takip listeleri, bildirim alıcıları ve istatistikler. Bu sorgular başka modülün tablosunu değiştirmez; tek istisna, ilan durumunu değiştiren zamanlayıcıdır ve o da ilan modülündedir.
3. "Görünür ilan" koşulu tek yerde, `listing` modülünde yazılır ([tanımı](02-database-design.md#6-ilan)).
4. Bir modül diğerine haber vermek için olay (event) yayınlar:

| Olay | Yayınlayan | Dinleyen | Ne zaman çalışır |
|---|---|---|---|
| `StoreStatusEvent` | `store` | `notification`: satıcıya bildirim | İşlem kaydedildikten sonra |
| `ListingPublishedEvent` | `listing` | `notification`: takipçilere bildirim | İşlem kaydedildikten sonra |
| `ListingRemovedEvent` | `listing` | `report`: açık şikayetleri kapatır | Aynı transaction içinde |
| `ListingRemovedEvent` | `listing` | `notification`: satıcıya bildirim | İşlem kaydedildikten sonra |
| `AccountDeletedEvent` | `user` | Her modül kendi kayıtlarını temizler | Aynı transaction içinde |

Bildirimler ayrı bir iş parçacığında ve ayrı transaction'da oluşur. Bildirimde hata çıkarsa ilan ya da onay geri alınmaz. Hesap silme ise [tek işlemdir](02-database-design.md#hesap-silme-g-09): bir modül hata verirse hiçbir şey silinmez.

### Kodlama

- Kod, tablo ve adres adları İngilizce; kullanıcının gördüğü metinler Türkçedir.
- Bağımlılıklar constructor ile alınır. Lombok kullanılmaz.
- Para `BigDecimal`, zaman `Instant` türündedir. Şimdiki zaman yalnızca `Clock` üzerinden okunur, böylece testte saat ayarlanabilir.
- Beklenen hatalar `ApiException` ve `ErrorCode` ile döner.
- Metin küçük harfe çevrilirken bilgisayarın dili kullanılmaz, `Locale.ROOT` yazılır. Türkçe ayarlı bilgisayarda `I` harfi `ı` olur ve e-posta bozulur.
- Aynı anda gelen iki istek birbirini bozabiliyorsa satır önce kilitlenir (`SELECT ... FOR UPDATE`):
  - **Başvuru satırı:** başvuru kararı
  - **İlan satırı:** ilan değiştirme, bitirme ve kaldırma, şikayet açma ve şikayet kararı
  - **Ürün satırı:** fotoğraf ekleme, sıralama ve silme, ilan açma, ürünü kapatma
  - **Kullanıcı satırı:** konum işlemleri, anahtar yenileme, rol değiştirme, engelleme ve hesap silme
  - **Bütün yöneticilerin satırları:** son yönetici denetimi

## 5. Veritabanı

Tabloları yalnızca Flyway oluşturur ve değiştirir. Hibernate `ddl-auto: validate` ile yalnızca denetler. Yayınlanmış migration dosyası değiştirilmez, yenisi eklenir.

| Dosya | İçerik |
|---|---|
| `V1__user_and_role_tables.sql` | `postgis` eklentisi, kullanıcı ve yetki tabloları (7) |
| `V2__seed_roles_and_permissions.sql` | Roller, yetki kodları ve [yetki tablosu](04-auth.md#6-yetki-tablosu) |
| `V3__store_tables.sql` | `stores`, `store_applications` |
| `V4__category_and_product_tables.sql` | `categories`, `products`, `product_images` |
| `V5__seed_categories.sql` | Sekiz üst kategori |
| `V6__listing_tables.sql` | `btree_gist` eklentisi, `listings`, `listing_views` |
| `V7__follow_tables.sql` | Üç takip tablosu |
| `V8__notification_tables.sql` | `notifications`, `device_tokens` |
| `V9__review_table.sql` | `reviews` |
| `V10__report_table.sql` | `reports` |

Dosyalar `backend/src/main/resources/db/migration` klasöründedir. `id` alanları `bigint GENERATED ALWAYS AS IDENTITY` olur.

### Yerel veritabanı

`backend/compose.yaml`, `postgis/postgis:18-3.7` imajını açar.

| Ayar | Değer |
|---|---|
| Adres | `localhost`, port `5433` |
| Veritabanı, kullanıcı, şifre | `dustu`, `dustu`, `dustu` (yalnızca kendi bilgisayarında) |
| Platform | `linux/amd64` |
| Veri klasörü | `/var/lib/postgresql` |

- Port `5433`, çünkü bilgisayarda başka bir PostgreSQL varsa `5432` onun olabilir. O zaman program yanlış veritabanına bağlanır ve "parola hatalı" hatası alınır.
- İmajın yalnızca Intel sürümü var. `linux/amd64` ayarı, Apple işlemcili Mac'te Docker'ın onu çevirerek çalıştırmasını sağlar; biraz yavaştır ama çalışır.

## 6. Ortak parçalar

### Zamanlayıcı (G-28)

Dakikada bir çalışır:

1. `ends_at` zamanı geçmiş `SCHEDULED` ve `ACTIVE` ilanları `ENDED` yapar.
2. `starts_at` zamanı gelmiş `SCHEDULED` ilanlardan mağazası `APPROVED` ve satıcısı `ACTIVE` olanları `ACTIVE` yapar ve `ListingPublishedEvent` yayınlar.

Hemen başlayan ilan zamanlayıcıyı beklemez; `ListingPublishedEvent` ilan açılırken yayınlanır. Güncelleme eski durumu da koşul olarak yazar, görev iki kez çalışsa da ilan bir kez yayına girer. Listeler tarihe de baktığı için süresi dolan ilan, görev çalışmadan önce de görünmez. Mağazası askıda olan planlı ilan, askı kalkınca bir sonraki çalışmada yayına girer.

### Fotoğraflar

- JPEG, PNG ve WebP kabul edilir, dosya en fazla 5 MB'dir. Tür, dosyanın adına değil içeriğine bakılarak anlaşılır.
- Dosya adını backend rastgele üretir. Veritabanında yalnızca `/api/v1/files/<ad>` adresi durur.
- Dosyalar `StorageService` arayüzü üzerinden bir klasöre yazılır.
- İşlem başarısız olursa yeni dosya silinir. Fotoğraf değişir ya da silinirse, ürün ya da mağaza silinirse eski dosya, işlem kaydedildikten sonra silinir.

### Anlık bildirim

Anlık bildirim `PushSender` arayüzü üzerinden gönderilir. Böylece Firebase olmadan geliştirme ve test yapılabilir.

| Profil | Davranış |
|---|---|
| `dev` | Bildirim loga yazılır |
| `test` | Bellekte tutulur, test oradan okur |
| `prod` | Firebase ile gönderilir |

`prod` profilinde Firebase ayarı eksikse uygulama açılmaz.

## 7. Ayarlar

Gizli değerler ortam değişkeninden okunur, repoya yazılmaz.

| Değişken | Ne için |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Veritabanı bağlantısı |
| `JWT_SECRET` | Oturum anahtarlarını imzalamak, en az 32 karakter |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | İlk yönetici hesabı |
| `CORS_ALLOWED_ORIGINS` | Web arayüzünün adresi |
| `STORAGE_DIRECTORY` | Fotoğraf klasörü. Docker'da kalıcı bir alana bağlanır, yoksa yeni yayında fotoğraflar silinir |
| `FIREBASE_CREDENTIALS` | Firebase hizmet hesabı dosyasının yolu, yalnızca `prod` profilinde |
| `SPRING_PROFILES_ACTIVE` | Çalışma profili: `dev`, `test` ya da `prod` |

`dev` profilinde hepsinin yalnızca geliştirmeye uygun bir varsayılanı vardır, uygulama ek ayar istemeden açılır. Diğer profillerde `JWT_SECRET` eksik ya da kısaysa uygulama açılmaz.

Swagger sayfası (`/swagger-ui/index.html`) yalnızca `dev` profilinde açıktır. `/actuator/health` her profilde herkese açıktır ve yayından sonra uygulamanın çalıştığını denetlemek için kullanılır.

## 8. Test ve CI/CD

Sıra derste istendiği gibidir. Bir aşama başarısız olursa sonrakiler çalışmaz ve yayın yapılmaz.

```mermaid
flowchart LR
  A[Commit] --> H[Derleme] --> B[Birim testi] --> C[Entegrasyon testi] --> D[E2E testi] --> E[AI ajan testi] --> F[Yayın]
```

| Aşama | Araç | Neyi dener |
|---|---|---|
| Derleme | Maven | Kod hatasız derleniyor mu |
| Birim testi | JUnit, Mockito | Tek bir servis kuralı. Veritabanı kullanmaz, hızlıdır |
| Entegrasyon testi | Spring Boot Test, Testcontainers | Adresten veritabanına kadar bütün yol, gerçek PostgreSQL ile |
| E2E testi | Selenium | Gerçek tarayıcıda kullanıcının yaptığı işler |
| AI ajan testi | Ücretsiz ya da yerel bir dil modeli | Gereksinimlerden senaryo üretir, dener ve raporlar |
| Yayın | Docker | Uygulamayı yayınlar, sonra `/actuator/health` adresine bakar |

- Her push GitHub Actions'ı kendiliğinden başlatır. Pull request'te ve `main` dalında bütün testler çalışır. Yayın yalnızca `main` dalında yapılır.
- Birim testi sınıfı `*Test`, entegrasyon testi sınıfı `*IT` ile biter. `mvn test` ilkini, `mvn verify` ikisini çalıştırır.
- Test adında gereksinim kodu yazar: `@DisplayName("K-17: tarihleri çakışan ilan reddedilir")`. Böylece hangi kuralın denendiği görülür.
- Her test kendi verisini oluşturur, sırasına bağlı değildir.
- `service` paketlerinde satırların en az %80'i testlerden geçer, JaCoCo ile ölçülür.
- Başarısız test silinmez ya da atlanmaz. Raporlar başarısızlıkta da saklanır.

### E2E testi

Selenium en az şu işleri tarayıcıda baştan sona yapar:

1. Ziyaretçi yakındaki ilanları görür, filtreler ve bir ilan açar.
2. Müşteri kayıt olur, mağazayı takip eder ve yorum yazar.
3. Satıcı mağaza başvurusu yapar, yönetici onaylar, satıcı ürün ekleyip ilan açar ve ilan ana sayfada görünür.
4. Müşteri ilanı şikayet eder, yönetici ilanı kaldırır ve ilan listeden çıkar.
5. Yetkisi olmayan kullanıcı yönetici sayfasını açamaz.

### AI ajan testi

Ajan `web/ai-agent` klasöründedir ve yalnızca test ortamında, sahte verilerle çalışır:

1. `docs/` altındaki gereksinimleri okur ve test senaryoları üretir.
2. Var olan testlerdeki `G` ve `K` kodlarına bakar, denenmemiş durumları bulur.
3. Senaryoları çalışan uygulamada dener, beklenen sonuçla gerçek sonucu karşılaştırır.
4. Hata bulursa backend loglarına bakar ve olası nedeni yazar.
5. Sonucu Markdown rapor olarak kaydeder.

Dil modeli yanılabilir. Bu yüzden ajan bulduğu hatayı aynı adımlarla ikinci kez dener. Hata yine çıkarsa ve bir `G` ya da `K` koduna aykırıysa aşama başarısız olur ve yayın durur. Diğer bulgular rapora öneri olarak yazılır.
