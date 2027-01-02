# 07. Yönetici: mağaza başvuruları ve askı

## Amaç

Yöneticinin mağaza başvurularını onaylamasını ya da reddetmesini, mağazaları aramasını, askıya almasını ve yeniden açmasını sağlamak.

## Önce oku

- `docs/modules/02-magaza.md`: modülün kapsamı
- `docs/05-api.md`: arama, sayfalama ve sıralama (1), yönetici mağaza adresleri ve 1-2. kurallar (12), hata kodları (14)
- `docs/03-architecture.md`: modüller arası kurallar, olaylar ve satır kilitleri (4)
- `docs/04-auth.md`: denetim sırası (4), yetki tablosu (6)

Kapsam: G-20, G-21, K-08 ve K-09'un durum tarafı. Dokümanda bir yanlış ya da eksik görürsen kendin karar verme, önce sor.

## Yap

1. `/admin/store-applications` adreslerini yaz: durum filtreli liste, tek başvuru, onay ve ret. Yetkilerini `SecurityConfig` içine ekle.
2. Onay, başvuruyu ve mağazayı aynı işlemde `APPROVED` yapar. Ret nedeni zorunludur, mağaza `PENDING` kalır. Kararı veren yönetici ve zamanı kaydedilir.
3. Aynı başvuruya aynı anda iki karar gelirse yalnızca ilki geçerli olsun, ikincisi `APPLICATION_ALREADY_REVIEWED` alsın.
4. `GET /admin/stores` adresini ad araması ve durum filtresiyle yaz. Arama, dokümandaki Türkçe harf kuralına uyar ve sonraki modüllerin de kullanabileceği ortak bir yerde durur.
5. `PATCH /admin/stores/{id}/status` ile mağazayı askıya al ve yeniden aç. Yalnızca `APPROVED` ile `SUSPENDED` arasında geçiş olur.
6. Onay, ret, askı ve yeniden açmada `StoreStatusEvent` yayınla.
7. Mağaza sahibinin adını `user` modülünün servisinden al. Silinmiş hesapta "Silinmiş kullanıcı" dönsün.

## Yapma

- Bildirim oluşturma (16. prompt). Olay yayınlanır, henüz dinleyen yoktur.
- İlan, yorum ve şikayet yönetimi adreslerini yazma (18. ve 19. prompt).
- Herkese açık mağaza sayfasını yazma (14. prompt).
- Yeni tablo ya da alan ekleme.

## Bitti sayılması için

Şu testler yazılmış ve geçiyor olmalı:

| Test | Beklenen |
|---|---|
| G-20 liste | Başvurular eskiden yeniye gelir, durum filtresi çalışır. Her başvuru mağazasını ve sahibinin adını içerir |
| G-20 onay | Başvuru ve mağaza `APPROVED` olur, yönetici ve zaman kaydedilir |
| G-20 ret, K-08 | Neden yazılmazsa 400 döner. Yazılınca mağaza `PENDING` kalır, satıcı nedeni görür ve yeniden başvurabilir |
| İkinci karar | Sonuçlanmış başvuruya onay da ret de `APPLICATION_ALREADY_REVIEWED` alır |
| Aynı anda iki karar | Biri geçerli olur, mağaza ve başvuru birbiriyle uyumlu kalır |
| G-21 liste | Mağazalar yeniden eskiye gelir. Arama Türkçe harflerde büyük küçük ayrımı yapmaz, `%` ve `_` düz karakterdir |
| G-21 durum | Onaylı mağaza askıya alınır ve açılır. Diğer bütün geçişler `INVALID_STORE_STATUS` döner |
| Olay | Onay, ret, askı ve açma birer olay yayınlar, başarısız istek yayınlamaz |
| Yetki | Satıcı ve müşteri bütün adreslerde 403 alır |
| Silinmiş hesap | Kapanmış mağazada sahip adı "Silinmiş kullanıcı", telefon boş döner |

İş kuralları birim testiyle, adresler entegrasyon testiyle denenir.

Ayrıca `./mvnw verify` hatasız biter ve GitHub Actions'ta üç aşama da yeşildir.

Sonunda ne yaptığını, test sonuçlarını ve çalıştıramadığın denetim varsa nedenini kısaca yaz.
