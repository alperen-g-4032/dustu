# Ürün ve kategori modülü

Ayrıntılar genel dokümanlardadır, burada tekrar edilmez. Bu dosya modülün neyi kapsadığını ve nereye bakılacağını gösterir.

## Amaç ve kapsam

Yöneticinin kategorileri, satıcının ürünlerini ve fotoğraflarını yönetmesi, herkese açık kategori listesi ve ürün sayfası.

Özellikler: G-02 (kategori listesi), G-03 (ürün sayfası), G-17, G-24. Kurallar: K-10, K-11, K-12, K-13.

## Tablolar

`categories`, `products`, `product_images` ([alanları](../02-database-design.md#5-ürün)). Sekiz üst kategori uygulamayla gelir ([liste](../02-database-design.md#12-başlangıç-verisi)).

Kodda `product` paketindedir.

## Adresler

| Ne | Nerede |
|---|---|
| Kategori listesi ve ürün sayfası | [API, bölüm 5](../05-api.md#5-ürün-ve-mağaza-sayfaları-kategoriler) |
| Satıcının ürünleri ve fotoğrafları | [API, bölüm 10](../05-api.md#10-satıcı-ürün) |
| Kategori yönetimi | [API, bölüm 13](../05-api.md#13-yönetici-kategori-kullanıcı-rol-ve-sayılar) |

Hata kodları ve alan metinleri [API, bölüm 14](../05-api.md#14-hata-kodları-ve-metinleri) içindedir.

## Ekranlar

| Ekran | Davranışı |
|---|---|
| Kategoriler (yönetici) | İki seviyeli ağaç. Ekleme, düzenleme, kapatma ve silme. Kapalı kategoriler de görünür. |
| Ürünlerim (satıcı) | Arama, kategori ve durum filtresi. Onaylı mağazası olmayan satıcıya ürün eklemek için mağaza onayı gerektiği söylenir. |
| Ürün formu (satıcı) | Ürün bilgileri, kategori seçimi ve en fazla 5 fotoğraf. Fotoğrafların sırası değişir, ilki kapaktır. |
| Ürün sayfası (herkes) | Ürün bilgileri, fotoğrafları ve ilanları. |

## Kim ne yapabilir

- Kategori listesi ve ürün sayfası herkese açıktır.
- Satıcı adresleri `PRODUCT_CREATE`, `PRODUCT_READ_OWN`, `PRODUCT_UPDATE` ve `PRODUCT_DELETE` yetkilerini ister. Satıcı yalnızca kendi ürününe ulaşır, başkasınınki 404 döner.
- Kategori yönetimi `CATEGORY_CREATE`, `CATEGORY_UPDATE` ve `CATEGORY_DELETE` yetkilerini ister.

## Diğer modüllerle ilişkisi

- Ürün eklenirken satıcının onaylı mağazası olup olmadığı mağaza modülüne sorulur.
- Ürün kapatılırken ya da silinirken ilanı olup olmadığı ilan modülüne sorulur.
- İlan, takip ve arama ürün ve kategori bilgisini bu modülden öğrenir.
- `AccountDeletedEvent` gelince satıcının ürünleri kapanır.

## Test senaryoları

| Kod | Senaryo |
|---|---|
| G-17 | Onaylı mağazası olan satıcı ürün ekler, değiştirir ve siler. Başka satıcı 404 alır. |
| G-24 | Yönetici kategori ekler, değiştirir, kapatır ve siler. |
| K-10 | Onaylı mağazası olmayan satıcı ürün ekleyemez. |
| K-11 | Altıncı fotoğraf reddedilir. |
| K-12 | Üçüncü seviyede kategori açılamaz. |
| K-13 | İlanı olan ürün silinemez, kapatılabilir. |
