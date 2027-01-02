# 01. Proje kurulumu

## Amaç

Sonraki bütün backend prompt'larının üzerine kod ekleyeceği boş ama çalışan projeyi kurmak. Bu adımın sonunda uygulama açılır, veritabanına bağlanır ve testler her push'ta kendiliğinden çalışır.

## Önce oku

- `docs/03-architecture.md`: teknolojiler ve sürümler (2), klasörler (3), kodlama kuralları (4), veritabanı (5), ayarlar (7), test ve CI/CD (8)

Sürümleri, adları ve ayarları bu dokümandaki gibi kullan. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

### Proje

1. `backend/` içinde Maven projesini kur. Maven kurulu olmayan bilgisayarda da çalışsın diye Maven Wrapper (`mvnw`) ekle.
2. Yalnızca bu adımda gereken bağımlılıkları ekle: web, doğrulama, JPA, Hibernate Spatial, PostgreSQL, Flyway, actuator, springdoc ve test araçları.
3. Ana sınıfı ve `common/config` içinde UTC çalışan `Clock` tanımını yaz. Diğer paketleri boş açma, her paket ilk kullanıldığı adımda oluşur.

### Veritabanı ve ayarlar

4. `backend/compose.yaml` ile yerel veritabanını tanımla. Veriler, veritabanı yeniden başlatılınca silinmesin.
5. `dev`, `test` ve `prod` profillerini kur. `dev` ek ayar istemeden açılsın. `prod`, veritabanı bilgilerini yalnızca ortam değişkenlerinden okusun, eksikse açılmasın.
6. Tabloları yalnızca Flyway oluştursun, Hibernate yalnızca denetlesin.
7. `/actuator/health` her profilde açık olsun, başka actuator adresi açılmasın. Swagger sayfası ve API tanımı yalnızca `dev` profilinde açılsın.

### Testler

8. Birim testleri (`*Test`) `mvn test` ile, entegrasyon testleri (`*IT`) de eklenerek `mvn verify` ile çalışsın.
9. Entegrasyon testleri için ortak bir üst sınıf yaz. Testcontainers ile `compose.yaml` dosyasındaki imajın aynısını açsın ve bütün test sınıfları aynı veritabanını paylaşsın.
10. JaCoCo, birim ve entegrasyon testlerinin sonucunu birlikte ölçsün. `service` paketlerinde satırların en az %80'i denenmemişse `mvn verify` başarısız olsun. Henüz `service` paketi yokken bu kural hata vermesin.

### GitHub Actions

11. `.github/workflows/ci.yml` dosyasını yaz: her push'ta ve pull request'te sırayla derleme, birim testi ve entegrasyon testi çalışsın. Biri başarısız olursa sonraki çalışmasın.
12. Test ve JaCoCo raporlarını, testler başarısız olsa da sakla.

### Açıklama

13. `backend/README.md` dosyasına gereken programları (Java 21, Docker) ve veritabanını açma, uygulamayı çalıştırma ve testleri çalıştırma komutlarını yaz.

## Yapma

- Tablo, migration dosyası ya da entity ekleme (03. prompt).
- Hata yanıtı, sayfalama gibi ortak parçaları yazma (02. prompt).
- Spring Security ve giriş ekleme (04. prompt).
- `Dockerfile` ve yayın aşaması ekleme (23. prompt).
- Gerçek şifre ya da anahtarı repoya yazma.

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| Birim: `Clock` | Saat UTC çalışır |
| Entegrasyon: uygulama | Uygulama gerçek PostgreSQL 18 ile açılır, PostGIS eklentisi kurulabilir durumdadır |
| Entegrasyon: `/actuator/health` | 200 ve `UP` döner |
| Entegrasyon: diğer actuator adresleri | `/actuator/env` 404 döner |
| Entegrasyon: Swagger | `test` profilinde Swagger sayfası ve API tanımı 404 döner |

Ayrıca çalıştırarak denetle:

- `./mvnw verify` hatasız biter.
- `docker compose up -d` sonrasında uygulama `dev` profilinde ek ayar istemeden açılır, Swagger sayfası görünür.
- `prod` profili veritabanı ayarları olmadan açılmaz.
- GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
