# 02. Ortak parçalar

## Amaç

Bütün modüllerin kullanacağı hata yanıtlarını, sayfalamayı ve istek kurallarını bir kez yazmak. Böylece her adres aynı biçimde yanıt verir, mobil ve web hataları tek yoldan işler.

## Önce oku

- `docs/05-api.md`: ortak kurallar (1), genel hata kodları, alan hatası metinleri ve veritabanı kısıtından gelen hatalar (14)
- `docs/04-auth.md`: denetim sırası (4)
- `docs/03-architecture.md`: klasörler (3), katmanlar ve kodlama (4)

Kodları, alan adlarını ve metinleri dokümandaki gibi kullan. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

### Hata yanıtları (`common/error`)

1. `ErrorCode` ve `ApiException` yaz. Her kodun HTTP durumu ve Türkçe metni tek yerde dursun. Şimdilik yalnızca şu kodları ekle: `VALIDATION_ERROR`, `NOT_FOUND`, `METHOD_NOT_ALLOWED`, `UNSUPPORTED_MEDIA_TYPE`, `INTERNAL_ERROR`. Diğerlerini, ilk kullanan prompt ekler.
2. Bütün hataları dokümandaki `application/problem+json` biçiminde döndür. Spring'in kendi hataları da (olmayan adres, yanlış metot, yanlış içerik türü, bozuk JSON) bu biçimde olsun.
3. Alan hatalarında hatalı alanların hepsi birlikte dönsün. Tür ve seçenek hataları da buna dahildir. Bir alan için tek metin dönsün, hangisi olacağını dokümandaki sıra belirlesin.
4. Beklenmeyen hatanın ayrıntısı loga yazılsın, yanıtta yalnızca genel metin bulunsun.
5. Veritabanı kısıtının adını hata koduna çeviren ortak yolu kur. Kısıtların kendisini, tablosunu oluşturan prompt ekler. Tanınmayan kısıt `INTERNAL_ERROR` olur.

### İstek ve yanıt kuralları (`common/web`)

6. Sayfalama isteğini ve yanıtını yaz: `page`, `size`, `items`, `totalItems`, `totalPages`.
7. Ortak konum nesnesini enlem ve boylam sınırlarıyla yaz, PostGIS noktasına çevir ve geri al. PostGIS'te önce boylam gelir.
8. Metinlerin başındaki ve sonundaki boşlukları sil, boş kalanı `null` say. Şifre alanları bunun dışında tutulabilsin.
9. `PATCH` isteklerinde "gönderilmedi" ile "`null` gönderildi" durumlarını ayıran ortak yolu yaz.
10. Boş alanlar yanıtta `null` olarak bulunsun, tanımlı olmayan istek alanları yok sayılsın, ondalıklı sayı tam sayı alanında yuvarlanmadan reddedilsin.

## Yapma

- Gerçek bir adres, tablo ya da entity ekleme. Testler için gereken örnek adres yalnızca test klasöründe dursun.
- `created_at` ve `updated_at` için üst sınıfları yazma (03. prompt, ilk tablolarla birlikte).
- 401 ve 403 yanıtlarını yazma (04. prompt).
- Arama ve Türkçe sıralama yazma (ilk kullanan prompt).
- Dosya yükleme ve dosya hatalarını yazma (10. prompt).

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| Olmayan adres, yanlış metot, yanlış içerik türü | 404, 405 ve 415; doğru `code` ve problem biçimi |
| Birden fazla hatalı alan | 400, hepsi `errors` içinde |
| Aynı istekte tür hatası ve boş zorunlu alan | 400, ikisi de `errors` içinde |
| Birkaç kurala uymayan tek alan | Tek metin, dokümanda önce yazan |
| Bozuk JSON | 400, `errors` boş dizi |
| `id` yerine harf, geçersiz seçenek, tam sayı yerine ondalıklı sayı | 400, ilgili alan için `Geçersiz değer.` |
| Beklenmeyen hata | 500, yanıtta hata ayrıntısı yok |
| Kısıt hatası | Tanınan kısıt kendi koduna, tanınmayan 500'e çevrilir |
| Sayfalama | Varsayılanlar 0 ve 20; `size` 0 ve 101 reddedilir; boş sonuçta `items` `[]` olur |
| Konum | Sınır değerler kabul, dışı ret; PostGIS'e çevrilince enlem ve boylam yer değiştirmez |
| Metin | Boşluklar silinir, yalnızca boşluk `null` olur, şifre değişmez |
| `PATCH` | Gönderilmeyen alan ile `null` gönderilen alan ayırt edilir |

Ayrıca `./mvnw verify` hatasız biter ve GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
