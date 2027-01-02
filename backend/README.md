# Backend

Mobil ve web uygulamalarının ortak kullandığı sunucu. Yapısı ve kuralları [mimari dokümanındadır](../docs/03-architecture.md).

## Gerekenler

- Java 21
- Docker (yerel veritabanı ve entegrasyon testleri için)

Maven kurmaya gerek yoktur, `mvnw` gereken sürümü kendisi indirir. Windows'ta `./mvnw` yerine `mvnw.cmd` yazılır. Komutlar `backend` klasöründe çalıştırılır.

## Çalıştırma

```bash
docker compose up -d --wait    # veritabanını açar
./mvnw spring-boot:run         # uygulamayı dev profiliyle açar
```

- Sağlık adresi: <http://localhost:8080/actuator/health>
- Swagger sayfası (yalnızca `dev`): <http://localhost:8080/swagger-ui/index.html>

Uygulama IntelliJ gibi bir programdan açılacaksa profil olarak `dev` seçilmelidir.

Veritabanını kapatmak için `docker compose down` yazılır, veriler silinmez. Verileri de silmek için `docker compose down -v` kullanılır.

## Testler

```bash
./mvnw test      # birim testleri (*Test), Docker istemez
./mvnw verify    # birim ve entegrasyon testleri (*IT), Docker açık olmalı
```

`verify`, JaCoCo raporunu `target/site/jacoco/index.html` dosyasına yazar. `service` paketlerinde satırların en az %80'i denenmemişse başarısız olur.
