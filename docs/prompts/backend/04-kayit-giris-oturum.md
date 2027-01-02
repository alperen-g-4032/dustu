# 04. Kayıt, giriş, oturum ve yetki denetimi

## Amaç

Kullanıcının kayıt olup giriş yapmasını sağlamak ve her isteğin kimden geldiğini, o işi yapmaya yetkisi olup olmadığını tek yerde denetlemek. Sonraki bütün adresler bu denetimi kullanır.

## Önce oku

- `docs/modules/01-kullanici-ve-yetki.md`: modülün kapsamı
- `docs/04-auth.md`: oturum (2), hesap kuralları ve ilk yönetici (3), denetim sırası (4), denenmesi zorunlu durumlar (7)
- `docs/05-api.md`: kayıt ve giriş (2), hesap hataları ve alan metinleri (14)
- `docs/03-architecture.md`: klasörler (3), kodlama ve satır kilitleri (4), ayarlar (7)

Kapsam: G-04, G-05, K-25, K-26, K-27. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

### Yetki denetimi (`common/security`)

1. Spring Security'yi ekle. Adres ve yetki eşlemesi yalnızca `SecurityConfig` içinde yazılsın, listede olmayan her adres giriş istesin.
2. Her istekte erişim anahtarını doğrula, ardından kullanıcının durumunu ve yetkilerini veritabanından oku. Silinmiş hesabın anahtarı geçersiz sayılır, engelli hesap `ACCOUNT_BLOCKED` alır. Aynı kural, anahtar gönderilmişse herkese açık adreslerde de geçerlidir.
3. 401 ve 403 yanıtları ortak hata biçiminde dönsün.
4. CORS yalnızca `CORS_ALLOWED_ORIGINS` adresine açık olsun.

### Kayıt, giriş ve oturum (`user`)

5. `/auth/register`, `/auth/login`, `/auth/refresh` ve `/auth/logout` adreslerini yaz.
6. E-posta ve şifre kurallarını, hatalı deneme sınırını, kayıtlı olmayan e-postada da BCrypt çalıştırmayı dokümandaki gibi uygula.
7. Yenileme anahtarını her kullanımda değiştir. İptal edilmiş anahtar yeniden gelirse kullanıcının bütün anahtarlarını iptal et; bu iptal, istek hata dönse de kalıcı olsun. Aynı anda gelen yenileme istekleri için kullanıcı satırını kilitle.
8. Engelli hesap anahtarını yenileyemez.

### Ayarlar

9. `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` ve `CORS_ALLOWED_ORIGINS` ayarlarını ekle. `dev` profilinde varsayılanları olsun. Diğer profillerde `JWT_SECRET` eksik ya da 32 karakterden kısaysa uygulama açılmasın.
10. Etkin yönetici yoksa açılışta ilk yöneticiyi oluştur. E-posta zaten kayıtlıysa hesaba yetki verme, hatayı loga yaz.

## Yapma

- Profil, şifre değiştirme, konum ve satıcı olma adreslerini yazma (05. prompt).
- Kullanıcı engelleme ve rol yönetimi yazma (20. prompt). Testte durum doğrudan veritabanından değiştirilir.
- Hesap silme yazma (22. prompt).
- Çıkıştaki `deviceToken` alanını kabul et ama telefon kaydı silmeyi yazma, tablosu 17. prompt'ta gelir.
- Şifreyi, anahtarı ya da özetlerini loga yazma.

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| G-04 | Müşteri `CUSTOMER`, satıcı `SELLER` ve `CUSTOMER` rolü alır. Büyük harfli ve boşluklu e-posta düzeltilir. Kayıtlı e-posta 409, `ADMIN` seçimi 400 döner |
| K-26 | 72 bayt sınırı ve 8 karakter alt sınırı uygulanır. Veritabanında yalnızca BCrypt özeti bulunur |
| G-05 giriş | Yanlış şifre ile kayıtlı olmayan e-posta aynı yanıtı alır, ikisinde de BCrypt çalışır |
| Deneme sınırı | Altıncı istek 429 döner, 15 dakika sonra ya da başarılı girişten sonra sayaç sıfırlanır |
| Yenileme | Yeni çift döner, eskisi bir daha çalışmaz. Eski anahtar yeniden gelirse bütün oturumlar kapanır. Süresi dolan anahtar reddedilir |
| Aynı anda iki yenileme | Aynı anahtarla yalnızca biri başarılı olur |
| Çıkış | Anahtar iptal olur. Tanınmayan anahtarda da 204 döner |
| Erişim anahtarı | Süresi dolmuş, imzası bozuk, başka anahtarla imzalanmış ve silinmiş hesaba ait anahtar 401 döner |
| K-27 | Engelli hesap doğru şifreyle 403, yanlış şifreyle 401 alır. Elindeki anahtar sonraki istekte 403 döner |
| K-25 | Yetkisi alınan kullanıcı, yeni anahtar almadan sonraki istekte 403 alır |
| Denetim sırası | Yetkisi olmayan kullanıcının hatalı alanlı isteği 400 değil 403 döner |
| Bütün adresler | Test adresleri uygulamadan toplar: herkese açık olanlar dokümandaki listeyle aynıdır, diğerleri anahtarsız 401 döner |
| İlk yönetici | Yoksa oluşur, ikinci açılışta yenisi oluşmaz, e-posta başkasındaysa yetki verilmez |
| Ayarlar | `prod` profilinde eksik ya da kısa `JWT_SECRET` ile uygulama açılmaz |
| CORS | Yalnızca tanımlı adrese izin verilir |

İş kuralları birim testiyle, adresler entegrasyon testiyle denenir. Saat testte `Clock` ile ilerletilir, bekleme yapılmaz.

Ayrıca `./mvnw verify` hatasız biter ve GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
