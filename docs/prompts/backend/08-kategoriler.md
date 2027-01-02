# 08. Kategoriler

## Amaç

Yöneticinin iki seviyeli kategorileri yönetmesini ve herkesin etkin kategorileri görmesini sağlamak.

## Önce oku

- `docs/modules/03-urun-ve-kategori.md`: modülün kapsamı
- `docs/05-api.md`: PATCH ve sıralama (1), `Category` alanları ve 3. kural (5), kategori adresleri ve 1-2. kurallar (13), hata kodları (14)
- `docs/02-database-design.md`: ürün tabloları (5), silme (10), başlangıç verisi (12)
- `docs/03-architecture.md`: migration dosyaları (5)

Kapsam: G-24, K-12 ve G-02'nin kategori listesi. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

1. `V4__category_and_product_tables.sql` ile `categories`, `products` ve `product_images` tablolarını dokümandaki bütün kısıt ve indekslerle oluştur. Üçü aynı dosyada gelir, ama bu adımda yalnızca `Category` entity'si yazılır.
2. `V5__seed_categories.sql` ile sekiz üst kategoriyi ekle.
3. `/admin/categories` adreslerini yaz ve yetkilerini `SecurityConfig` içine ekle. Liste kapalı kategorileri de içeren ağaçtır.
4. Seviye, aynı ad ve kullanımda olma kurallarını dokümandaki sırayla denetle.
5. Aynı anda gelen istekler üçüncü seviye oluşturamasın. Aynı anda eklenen aynı ad ve kullanılan kategoriyi silme 500 değil, dokümandaki kodu dönsün.
6. Herkese açık `GET /categories` adresini yaz. Yalnızca etkin kategoriler ağaç olarak döner, kapalı üst kategorinin altları gelmez.
7. Adlar Türkçe alfabeye göre sıralansın.

## Yapma

- Ürün adreslerini ve entity'lerini yazma (09. ve 10. prompt).
- Kategori takibi yazma (15. prompt).
- Alt kategori başlangıç verisi ekleme, onları yönetici ekler.

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| Tablolar | Üç tablodaki her kısıt geçersiz kaydı reddeder, sekiz üst kategori vardır |
| G-24 ekleme | Üst ve alt kategori eklenir. Olmayan üst kategori alan hatası verir |
| K-12 | Alt kategorinin altına kategori açılamaz. Altı olan kategori başkasının altına taşınamaz. Kendisi üst kategori seçilemez |
| G-24 değiştirme | Yalnızca gönderilen alanlar değişir. `parentId: null` kategoriyi üst seviyeye çıkarır |
| Aynı ad | Aynı seviyede ikinci kez kullanılamaz, başka üst kategorinin altında kullanılabilir |
| G-24 silme | Boş kategori silinir. Ürünü ya da alt kategorisi olan `CATEGORY_IN_USE` alır |
| Aynı anda iki istek | Aynı ad iki kez eklenmez ve üçüncü seviye oluşmaz |
| Kategori listesi | Girişsiz açılır, kapalı kategoriler ve kapalı üst kategorinin altları gelmez |
| Sıralama | `Ç` harfi `C` ile `D` arasında, `İ` harfi `I` harfinden sonra gelir |
| Yetki | Müşteri ve satıcı yönetici adreslerinde 403 alır |

İş kuralları birim testiyle, adresler entegrasyon testiyle denenir.

Ayrıca `./mvnw verify` hatasız biter ve GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
