# Mağaza modülü

Ayrıntılar genel dokümanlardadır, burada tekrar edilmez. Bu dosya modülün neyi kapsadığını ve nereye bakılacağını gösterir.

## Amaç ve kapsam

Satıcının mağaza başvurusu ve mağazalarını yönetmesi, yöneticinin başvuruları sonuçlandırması ve mağazayı askıya alması, herkese açık mağaza sayfası.

Özellikler: G-03 (mağaza sayfası), G-15, G-16, G-20, G-21. Kurallar: K-08, K-09, K-13.

## Tablolar

`stores`, `store_applications` ([alanları](../02-database-design.md#4-mağaza)).

Kodda `store` paketindedir.

## Adresler

| Ne | Nerede |
|---|---|
| Satıcının mağazaları, logo ve yeniden başvuru | [API, bölüm 9](../05-api.md#9-satıcı-mağaza) |
| Yöneticinin başvuru kararı, mağaza listesi ve askı | [API, bölüm 12](../05-api.md#12-yönetici-mağaza-ilan-yorum-ve-şikayet) |
| Mağaza sayfası | [API, bölüm 5](../05-api.md#5-ürün-ve-mağaza-sayfaları-kategoriler) |

Hata kodları ve alan metinleri [API, bölüm 14](../05-api.md#14-hata-kodları-ve-metinleri) içindedir.

## Ekranlar

| Ekran | Davranışı |
|---|---|
| Mağazalarım (satıcı) | Mağazalar durumlarıyla listelenir. Son başvurusu reddedilen mağazada neden ve "Yeniden başvur" düğmesi görünür. |
| Mağaza ve başvuru formu (satıcı) | Mağaza bilgileri, haritadan konum, çalışma saatleri ve vergi numarası. Düzenlemede vergi numarası istenmez. |
| Mağaza başvuruları (yönetici) | Bekleyen başvurular eskiden yeniye gelir. Reddederken neden yazılır. |
| Mağazalar (yönetici) | Arama, durum filtresi, askıya alma ve yeniden açma. |
| Mağaza sayfası (herkes) | Mağaza bilgileri, ilanları ve yorumları. |

## Kim ne yapabilir

- Mağaza sayfası herkese açıktır, yalnızca onaylı mağaza görünür.
- Satıcı adresleri `STORE_CREATE`, `STORE_READ_OWN`, `STORE_UPDATE` ve `STORE_DELETE` yetkilerini ister. Satıcı yalnızca kendi mağazasına ulaşır, başkasınınki 404 döner.
- Yönetici adresleri `STORE_APPLICATION_READ`, `STORE_APPLICATION_REVIEW`, `STORE_READ_ANY` ve `STORE_STATUS_UPDATE` yetkilerini ister.
- Vergi numarasını yalnızca mağaza sahibi ve başvuruları gören yönetici görür.

## Diğer modüllerle ilişkisi

- Ürün modülü satıcının onaylı mağazası olup olmadığını, ilan modülü mağazanın durumunu ve sahibini bu modülden öğrenir.
- Onay, ret ve askı değişince `StoreStatusEvent` yayınlanır, bildirim modülü satıcıya haber verir.
- Ortalama puan ve yorum sayısı yorum modülünden gelir.
- `AccountDeletedEvent` gelince mağazalar kapanır, telefonları ve başvuru kayıtları silinir.

## Test senaryoları

| Kod | Senaryo |
|---|---|
| G-15 | Mağaza, bekleyen başvurusuyla birlikte oluşur. Reddedilen mağaza yeniden başvurur, eski başvuru geçmişte kalır. |
| G-16 | Satıcı kendi mağazasını görür, değiştirir ve siler. Başka satıcı 404 alır. |
| G-20 | Onay mağazayı açar, ret nedeni satıcıya görünür. Sonuçlanmış başvuruya ikinci karar verilemez. |
| G-21 | Yönetici onaylı mağazayı askıya alır ve yeniden açar. |
| K-08 | Nedeni yazılmayan ret kabul edilmez, mağaza onaysız kalır. |
| K-09 | Askıdaki mağazanın sayfası ve ilanları görünmez. |
| K-13 | İlanı olan mağaza silinemez. |
