# 03. Kullanıcı, rol ve yetki tabloları

## Amaç

Girişin ve yetki denetiminin dayanacağı yedi tabloyu, başlangıçtaki rol ve yetkileri ve bunların Java karşılıklarını oluşturmak.

## Önce oku

- `docs/modules/01-kullanici-ve-yetki.md`: modülün kapsamı
- `docs/02-database-design.md`: ortak kurallar (2), kullanıcı ve yetki tabloları (3), silme (10), başlangıç verisi (12)
- `docs/04-auth.md`: roller (5), yetki tablosu (6)
- `docs/03-architecture.md`: klasörler (3), kodlama (4), migration dosyaları (5)

Tablo, alan, kısıt ve indeks adlarını dokümandaki gibi kullan. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

### Migration

1. `V1__user_and_role_tables.sql`: `postgis` eklentisi ile `users`, `refresh_tokens`, `user_locations`, `roles`, `permissions`, `user_roles` ve `role_permissions` tabloları.
2. `V2__seed_roles_and_permissions.sql`: üç rol, 36 yetki ve hangi yetkinin hangi rolde olduğu. Açıklamalar dokümandaki metinlerdir.

### Java

3. `common/entity` içinde iki üst sınıf yaz: biri `id` ve `created_at`, diğeri bunlara ek olarak `updated_at` için. Zamanlar `Clock` üzerinden yazılsın, `updated_at` her değişiklikte yenilensin.
4. `user` paketinde kullanıcı, yenileme anahtarı ve konum; `role` paketinde rol ve yetki entity'lerini yaz. Durum değerleri enum olsun.
5. Gereken repository'leri yaz. Yalnızca bu adımdaki testlerin ve hemen sonraki prompt'un kullanacağı sorgular bulunsun: e-postayla kullanıcı, adla rol, anahtar özetiyle yenileme kaydı.
6. `ux_user_email` kısıtını `EMAIL_ALREADY_EXISTS` koduna bağla (02. prompt'taki ortak yol) ve kodu `ErrorCode` içine ekle.

## Yapma

- Adres, servis ya da iş kuralı yazma (04. ve 05. prompt).
- Şifre özeti üretme, JWT ve Spring Security ekleme (04. prompt).
- İlk yönetici hesabını oluşturma (04. prompt).
- Diğer modüllerin tablolarını ekleme. Yetki kodlarının hepsi V2'de bulunur, tabloları kendi prompt'larında gelir.

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| Migration | Boş veritabanında V1 ve V2 çalışır, Hibernate denetimi geçer |
| Yetki tablosu | Veritabanındaki 3 rol, 36 yetki ve eşlemeler dokümandaki tabloyla birebir aynıdır. Test tabloyu `docs/04-auth.md` dosyasından okur |
| `users` kısıtları | Aynı e-posta, büyük harfli e-posta, bilinmeyen durum, bilgisi boş etkin hesap ve bilgisi dolu silinmiş hesap reddedilir |
| `user_locations` kısıtları | İkinci varsayılan konum ve 500-50000 dışındaki mesafe reddedilir, sınır değerler kabul edilir |
| Diğer kısıtlar | Aynı anahtar özeti, aynı rol adı, aynı yetki kodu, aynı kullanıcı-rol ve rol-yetki çifti ikinci kez eklenemez |
| Varsayılanlar | `radius_m` 5000, `is_default` ve `revoked` `false` olur |
| Zaman alanları | Kayıtta ikisi de dolar, değişiklikte yalnızca `updated_at` ilerler |
| Konum | Kaydedilen enlem ve boylam aynen geri okunur |
| Aynı e-posta | `ux_user_email` hatası `EMAIL_ALREADY_EXISTS` koduna çevrilir |

Ayrıca `./mvnw verify` hatasız biter ve GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
