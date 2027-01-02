# 06. Satıcının mağazaları ve başvuruları

## Amaç

Satıcının mağaza açmak için başvurmasını, mağazalarını görüp düzenlemesini ve reddedilirse yeniden başvurmasını sağlamak.

## Önce oku

- `docs/modules/02-magaza.md`: modülün kapsamı
- `docs/05-api.md`: ortak kurallar (1), `Store` alanları (5), satıcının mağazaları (9), hata kodları ve alan metinleri (14)
- `docs/02-database-design.md`: `stores` ve `store_applications` tabloları (4), tek kaydın silinmesi (10)
- `docs/04-auth.md`: denetim sırası (4), yetki tablosu (6)

Kapsam: G-15, G-16 ve K-08'in veritabanı tarafı. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

1. `stores` ve `store_applications` tablolarını yeni bir migration ile, dokümandaki bütün kısıt ve indekslerle oluştur. Entity ve repository'lerini `store` paketine yaz.
2. `/seller/stores` adreslerini yaz: ekleme, listeleme, tek mağaza, değiştirme, silme. Yetkilerini `SecurityConfig` içine ekle.
3. Mağaza ile ilk başvurusunu aynı işlemde oluştur. İkisi de `PENDING` başlar.
4. `POST /seller/stores/{id}/applications` ile yeniden başvuruyu yaz. Eski başvuru değişmeden kalır, yeni kayıt açılır. Aynı anda gelen iki başvurudan biri `APPLICATION_ALREADY_PENDING` alır.
5. Telefon, vergi numarası ve çalışma saati kurallarını dokümandaki metinlerle uygula.
6. Başkasının mağazası her adreste 404 dönsün.
7. Mağaza silinince başvuruları da silinsin.

## Yapma

- Logo adresini yazma (10. prompt). `logoUrl` şimdilik boş döner.
- Yönetici adreslerini yazma (07. prompt). Testte durum doğrudan veritabanından değiştirilir.
- Herkese açık mağaza sayfasını yazma (14. prompt).
- Yorum tablosu 18. prompt'ta gelir. O zamana kadar `averageRating` boş, `reviewCount` 0 döner.
- `STORE_HAS_LISTINGS` denetimini yazma, ilan tablosu 11. prompt'ta gelir.
- Vergi numarasını loga yazma.

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| Tablolar | Dokümandaki her kısıt geçersiz kaydı reddeder |
| G-15 başvuru | Mağaza ve başvurusu birlikte `PENDING` oluşur. Alan hataları birlikte döner ve hiçbir kayıt oluşmaz |
| G-15 yeniden başvuru | Reddedilmiş mağazada yeni başvuru açılır, `lastApplication` yenisi olur, eskisi nedeniyle birlikte durur |
| Yeniden başvuru hataları | Onaylı ya da askıdaki mağaza `INVALID_STORE_STATUS`, bekleyen başvurusu olan `APPLICATION_ALREADY_PENDING` alır |
| Aynı anda iki başvuru | Biri kaydolur, diğeri 500 değil `APPLICATION_ALREADY_PENDING` alır |
| G-16 görme | Liste sayfalı ve eklenme sırasıyla gelir, yalnızca kendi mağazalarını içerir |
| G-16 değiştirme | Yalnızca gönderilen alanlar değişir, mağazanın durumu değişmez. İsteğe bağlı alan `null` ile boşalır, zorunlu alan boşalmaz |
| G-16 silme | Mağaza ve bütün başvuruları silinir |
| Başkasının mağazası | Görme, değiştirme, silme ve yeniden başvuru 404 döner |
| Yetki | Müşteri bütün adreslerde 403 alır |
| Telefon ve vergi numarası | Sınırdaki doğru değerler kabul edilir, hatalılar kendi metniyle döner |
| Çalışma saatleri | Yazılmayan gün kapalıdır. Yanlış gün, yanlış saat ve açılıştan önceki kapanış reddedilir. Değiştirme bütün haftayı değiştirir |

İş kuralları birim testiyle, adresler entegrasyon testiyle denenir.

Ayrıca `./mvnw verify` hatasız biter ve GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
