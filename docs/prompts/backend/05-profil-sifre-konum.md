# 05. Profil, şifre, konum ve satıcı olma

## Amaç

Giriş yapmış kullanıcının kendi adını ve şifresini değiştirmesini, kayıtlı konumlarını yönetmesini ve sonradan satıcı olmasını sağlamak.

## Önce oku

- `docs/modules/01-kullanici-ve-yetki.md`: modülün kapsamı
- `docs/05-api.md`: ortak kurallar (1), profil ve konum (3), hesap hataları ve alan metinleri (14)
- `docs/04-auth.md`: oturum (2), hesap kuralları (3), denetim sırası (4)
- `docs/02-database-design.md`: `users` ve `user_locations` tabloları

Kapsam: G-06, G-07, G-13. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

### Profil ve şifre

1. `GET /users/me` ve `PATCH /users/me` adreslerini yaz. Roller ve yetkiler alfabetik sıralı dönsün.
2. `PUT /users/me/password` adresini yaz. Mevcut şifre yanlışsa `CURRENT_PASSWORD_WRONG` dönsün.
3. Şifre değişince kullanıcının bütün yenileme anahtarlarını iptal et ve aynı işlemde yeni bir çift ver. Böylece yalnızca bu cihaz açık kalır.

### Satıcı olma

4. `POST /users/me/seller-role` adresini yaz. Rol eklenince kullanıcı yeni anahtar almadan satıcı yetkilerini kullanabilsin.
5. Zaten satıcıysa `ALREADY_SELLER` dönsün.

### Konumlar

6. `/users/me/locations` adreslerini yaz: listeleme, ekleme, değiştirme, silme. Başkasının konumu 404 dönsün.
7. Varsayılan konum kurallarını uygula: ilk konum varsayılan olur, yenisi seçilince eskisi kalkar, varsayılan silinince kalanların en eskisi varsayılan olur.
8. Aynı kullanıcının aynı anda gelen istekleri bu kuralları bozmasın diye önce kullanıcı satırını kilitle. Şifre değiştirmede ve satıcı olmada da aynısını yap.

## Yapma

- `POST /users/me/deletion` adresini yazma (22. prompt).
- E-posta değiştirme ekleme, ilk sürümde yok.
- Mağaza başvurusu yazma (06. prompt). Satıcı rolü almak tek başına mağaza açmaz.
- Yönetici adreslerini yazma (20. prompt).
- Yeni tablo ya da alan ekleme, gerekenler 03. prompt'ta oluştu.

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| G-06 profil | Ad değişir. Alan gönderilmezse değişmez, `null` ya da boş ad 400 döner. Şifre özeti yanıtta bulunmaz |
| G-06 şifre | Eski şifreyle giriş yapılamaz, yenisiyle yapılır. Diğer cihazların yenileme anahtarı çalışmaz, yanıttaki yeni anahtar çalışır |
| Şifre hataları | Mevcut şifre yanlışsa `CURRENT_PASSWORD_WRONG` döner ve hiçbir oturum kapanmaz. Kurala uymayan yeni şifre alan hatası verir |
| G-13 | Müşteri satıcı olur ve elindeki anahtarla satıcı yetkisi isteyen adrese girer. İkinci istek `ALREADY_SELLER` döner |
| G-07 ekleme | İlk konum `isDefault: false` gönderilse de varsayılan olur. Mesafe gönderilmezse 5000 olur, 499 ve 50001 reddedilir |
| G-07 değiştirme | Yalnızca gönderilen alanlar değişir. Yeni varsayılan seçilince eskisi kalkar. Varsayılana `isDefault: false` alan hatası verir |
| G-07 silme | Varsayılan silinince en eski konum varsayılan olur, son konum da silinebilir |
| Başkasının konumu | Değiştirme ve silme 404 döner, konum değişmez |
| Aynı anda iki istek | İki yeni varsayılan konum aynı anda eklenince ikisi de kaydolur, tek varsayılan kalır |

İş kuralları birim testiyle, adresler entegrasyon testiyle denenir.

Ayrıca `./mvnw verify` hatasız biter ve GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
