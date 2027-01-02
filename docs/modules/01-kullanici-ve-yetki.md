# Kullanıcı ve yetki modülü

Ayrıntılar genel dokümanlardadır, burada tekrar edilmez. Bu dosya modülün neyi kapsadığını ve nereye bakılacağını gösterir.

## Amaç ve kapsam

Kayıt, giriş, profil, kayıtlı konumlar, satıcı olma, hesap silme ve kullanıcı, rol, yetki yönetimi.

Özellikler: G-04, G-05, G-06, G-07, G-09, G-13, G-25. Kurallar: K-01 - K-05, K-25, K-26, K-27.

## Tablolar

`users`, `refresh_tokens`, `user_locations`, `roles`, `permissions`, `user_roles`, `role_permissions` ([alanları](../02-database-design.md#3-kullanıcı-ve-yetki)).

Kodda iki pakete ayrılır: `user` ve `role`.

## Adresler

| Ne | Nerede |
|---|---|
| Kayıt, giriş, yenileme, çıkış | [API, bölüm 2](../05-api.md#2-kayıt-ve-giriş) |
| Profil, şifre, konum, satıcı olma, hesap silme | [API, bölüm 3](../05-api.md#3-profil-ve-konum) |
| Kullanıcı, rol ve yetki yönetimi | [API, bölüm 13](../05-api.md#13-yönetici-kategori-kullanıcı-rol-ve-sayılar) |

Oturum, hesap ve rol kuralları [giriş ve yetki dokümanındadır](../04-auth.md). Hata kodları ve alan metinleri [API, bölüm 14](../05-api.md#14-hata-kodları-ve-metinleri) içindedir.

## Ekranlar

| Ekran | Davranışı |
|---|---|
| Giriş | Hata alanların altında değil, formun üstünde görünür. E-postanın kayıtlı olup olmadığı belli edilmez. |
| Kayıt | Müşteri ya da satıcı seçilir. Alan hataları ilgili alanın altında görünür. |
| Profil | Ad değişir. Satıcı olmayan kullanıcı "Satıcı ol" düğmesini görür. |
| Konumlarım | Konum eklenir, değiştirilir, silinir, varsayılan seçilir. |
| Ayarlar | Şifre değiştirme, çıkış, hesap silme. Satıcıya, silmeden önce ilan, mağaza ve ürünlerinin kapanacağı söylenir. |
| Kullanıcılar (yönetici) | Arama ve filtre, engelleme, rol değiştirme. |
| Roller ve yetkiler (yönetici) | Rolün yetkileri işaretlenir. Korunan yetkiler kapatılamaz görünür. |

## Kim ne yapabilir

- Kayıt ve giriş herkese açıktır.
- Profil, konum ve hesap silme giriş ister, kişi yalnızca kendi kaydına ulaşır.
- Yönetim adresleri `USER_READ`, `USER_STATUS_UPDATE`, `USER_ROLE_UPDATE`, `ROLE_READ` ve `ROLE_UPDATE` yetkilerini ister.

## Diğer modüllerle ilişkisi

- Bütün modüller yetki denetiminde kullanıcının durumunu ve yetkilerini bu modülden öğrenir.
- Hesap silinince `AccountDeletedEvent` yayınlanır, her modül kendi kayıtlarını aynı işlemde temizler.
- Yakındaki ilanlar ve kategori bildirimleri varsayılan konumu kullanır.
- `SELLER` rolü alınırken kullanıcının açık ilanı olup olmadığı ilan modülüne sorulur.

## Test senaryoları

| Kod | Senaryo |
|---|---|
| G-04 | Müşteri `CUSTOMER`, satıcı `SELLER` ve `CUSTOMER` rolüyle kayıt olur. Kayıtlı e-posta reddedilir. |
| G-05 | Doğru bilgiyle giriş yapılır. Yenilenen eski anahtar yeniden kullanılırsa bütün oturumlar kapanır. |
| G-06 | Şifre değişince diğer cihazların oturumu kapanır. |
| G-07 | İlk konum varsayılan olur. Varsayılan silinince en eski konum varsayılan olur. |
| G-13 | Müşteri satıcı rolü alır, ikinci istek reddedilir. |
| G-25 | Rolü ya da yetkisi alınan kullanıcı, elindeki anahtarla bir sonraki istekte 403 alır. |
| K-01, K-02 | Yanlış şifreyle hesap silinmez. Silinen hesabın e-postasıyla yeniden kayıt olunur. |
| K-03, K-04 | Silinen hesabın yorumu kalır; ilanları biter, mağazaları ve ürünleri kapanır. |
| K-05 | Son yönetici hesabını silemez, yönetici rolü alınamaz. |
| K-25 | Yetkisi olmayan kullanıcı 403, anahtarsız istek 401 alır. |
| K-26 | Veritabanında yalnızca BCrypt özeti bulunur, hiçbir yanıtta dönmez. |
| K-27 | Engelli kullanıcı giriş yapamaz, satıcıysa sayfaları ve ilanları görünmez. |
