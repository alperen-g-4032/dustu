# 09. Satıcının ürünleri

## Amaç

Onaylı mağazası olan satıcının ürün eklemesini, ürünlerini arayıp düzenlemesini, kapatmasını ve silmesini sağlamak.

## Önce oku

- `docs/modules/03-urun-ve-kategori.md`: modülün kapsamı
- `docs/05-api.md`: PATCH, arama ve sıralama (1), `Product` alanları (5), satıcının ürünleri ve 1-3. kurallar (10), hata kodları (14)
- `docs/02-database-design.md`: `products` tablosu (5), tek kaydın silinmesi (10)
- `docs/03-architecture.md`: modüller arası kurallar (4)

Kapsam: G-17 ve K-10. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

1. `Product` entity'sini ve repository'sini yaz. Tablo 08. prompt'ta oluştu.
2. `/seller/products` adreslerini yaz: ekleme, listeleme, tek ürün, değiştirme, silme. Yetkilerini `SecurityConfig` içine ekle.
3. Eklemede sırayla onaylı mağazayı (`NO_APPROVED_STORE`) ve kategoriyi denetle. Onaylı mağaza bilgisini mağaza modülünün servisinden al.
4. Kategori yoksa alan hatası, kendisi ya da üst kategorisi kapalıysa `CATEGORY_INACTIVE` dönsün. Değiştirmede kategori yalnızca değişiyorsa denetlensin.
5. Listede ad ve marka araması, kategori filtresi (alt kategoriler dahil) ve `isActive` filtresi birlikte çalışsın. Aramada ortak `TextSearch` kullanılsın.
6. Başkasının ürünü her adreste 404 dönsün.

## Yapma

- Fotoğraf adreslerini yazma (10. prompt). `images` şimdilik boş liste döner.
- `PRODUCT_HAS_OPEN_LISTINGS` ve `PRODUCT_HAS_LISTINGS` denetimlerini yazma, ilan tablosu 11. prompt'ta gelir.
- Herkese açık ürün sayfasını yazma (14. prompt).
- Ürünü mağazaya bağlama, ürün satıcıya aittir.

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| G-17 ekleme | Ürün etkin olarak oluşur, kategori adıyla döner. Hatalı alanlar birlikte döner |
| K-10 | Mağazası olmayan, onay bekleyen ya da askıdaki mağazası olan satıcı `NO_APPROVED_STORE` alır. Bir onaylı mağaza yeterlidir |
| Kategori | Üst kategori de seçilebilir. Olmayan kategori alan hatası, kapalı kategori ya da kapalı üst kategori `CATEGORY_INACTIVE` verir |
| Denetim sırası | Hem mağazası hem kategorisi uygun olmayan istek `NO_APPROVED_STORE` alır |
| G-17 değiştirme | Yalnızca gönderilen alanlar değişir, açıklama ve marka `null` ile boşalır. Kategorisi sonradan kapanan ürün düzenlenir ve aynı kategori yeniden gönderilebilir |
| G-17 liste | Yeni eklenen önce gelir, yalnızca kendi ürünlerini içerir. Arama, kategori ve durum filtreleri tek tek ve birlikte çalışır |
| G-17 silme | Ürün silinir, kategorisi kalır |
| Başkasının ürünü | Görme, değiştirme ve silme 404 döner |
| Yetki | Müşteri bütün adreslerde 403 alır |

İş kuralları birim testiyle, adresler entegrasyon testiyle denenir.

Ayrıca `./mvnw verify` hatasız biter ve GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
