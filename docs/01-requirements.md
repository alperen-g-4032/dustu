# düştü: gereksinimler

Bu doküman uygulamanın ne yapacağını, kimlerin kullanacağını ve hangi kurallara uyacağını anlatır. Tablolar, modül dokümanları, prompt'lar, kod ve testler buna dayanır.

Özelliklerin kodu `G`, kuralların kodu `K` ile başlar. Prompt'larda ve testlerde bu kodlar kullanılır. Böylece bir kodun hangi gereksinimden geldiği izlenebilir. Kodlar sabittir, bu yüzden numaralar arasında boşluk olabilir.

## 1. Amaç, kullanıcılar ve kapsam

### Amaç

Müşteri, yakınındaki yerel mağazaların indirimlerini görür ve takip eder. Satıcı indirimini ilan eder, müşteri mağazaya gidip alışverişini yapar.

### Kullanıcılar

| Kullanıcı | Ne yapar |
|---|---|
| Ziyaretçi | Giriş yapmadan ilanlara, ürünlere ve mağazalara bakar. |
| Müşteri | Ayrıca takip eder, bildirim alır, mağazaya puan ve yorum verir, yanlış ilanı şikayet eder. |
| Satıcı | Mağaza açar, ürün ekler, toptan ya da perakende ilan verir. Müşterinin yaptıklarını da yapabilir. |
| Yönetici | Mağazaları onaylar, şikayetlere bakar, kategorileri ve kullanıcıları yönetir. |

Müşteri, satıcı ve yönetici birer roldür. Ziyaretçi rol değildir, giriş yapmamış kişidir.

### Terimler

| Terim | Anlamı |
|---|---|
| Ürün | Satıcının sattığı şey. Fiyatı ilanda yazar. |
| İlan | Bir ürünün bir mağazadaki süreli indirimi |
| Etiket | İlanın toptan ya da perakende olması |
| Takip | Bir ürün, mağaza ya da kategorideki yeni indirimlerden haberdar olma isteği |

### Kapsam dışı

- **Uygulamada olmayacaklar:** satın alma, ödeme, sepet, kargo, müşteriyle satıcı arasında mesajlaşma
- **İlk sürümde olmayacaklar:** şifremi unuttum, e-posta doğrulama

## 2. Özellikler

### Herkes (giriş yapmadan)

| Kod | Özellik |
|---|---|
| G-01 | Yakındaki indirimleri listede ve haritada görür. |
| G-02 | İlanlarda arama yapar; mesafe, kategori, indirim oranı ve etikete göre filtreler. |
| G-03 | İlan, ürün ve mağaza sayfalarını, mağazanın puan ve yorumlarını görür. |
| G-04 | Müşteri ya da satıcı olarak kayıt olur. |

### Giriş yapan herkes

| Kod | Özellik |
|---|---|
| G-05 | Giriş ve çıkış yapar. |
| G-06 | Profilini ve şifresini değiştirir. |
| G-07 | Ev, iş gibi konumlar ve arama mesafesi kaydeder. |
| G-08 | Bildirimlerini görür ve okundu yapar. |
| G-09 | Hesabını siler. |

### Müşteri

| Kod | Özellik |
|---|---|
| G-10 | Ürün, mağaza ya da kategori takip eder, yeni indirimde bildirim alır. |
| G-11 | Mağazaya puan ve yorum verir, yorumunu değiştirir ya da siler. |
| G-12 | Yanlış ilanı nedenini yazarak şikayet eder. |
| G-13 | İsterse sonradan satıcı da olur. |

### Satıcı

| Kod | Özellik |
|---|---|
| G-15 | Bir ya da daha fazla mağaza için başvuru yapar. Reddedilirse düzeltip yeniden başvurur. |
| G-16 | Mağazalarını yönetir. |
| G-17 | Ürünlerini yönetir, ürüne fotoğraf ekler. |
| G-18 | İlan açar, düzenler ya da erken bitirir. |
| G-19 | İlanlarının görüntülenme, ürün ve mağazalarının takip sayılarını görür. |

### Yönetici

| Kod | Özellik |
|---|---|
| G-20 | Mağaza başvurusunu onaylar ya da reddeder. |
| G-21 | Mağazayı askıya alır, askıdan çıkarır. |
| G-22 | Şikayetleri sonuçlandırır, gerekirse ilanı kaldırır. |
| G-23 | Uygunsuz yorumu kaldırır. |
| G-24 | Kategorileri yönetir. |
| G-25 | Kullanıcıları, rolleri ve yetkileri yönetir, kullanıcı engeller, engeli kaldırır. |
| G-26 | Genel sayıları görür. |

### Sistem (kendiliğinden)

| Kod | Özellik |
|---|---|
| G-27 | İndirim oranını hesaplar. |
| G-28 | İlanı başlangıç zamanında açar, bitiş zamanında kapatır. |
| G-29 | Bildirimleri gönderir. |

## 3. Kurallar

### Hesap silme

| Kod | Kural |
|---|---|
| K-01 | Kullanıcı silmeyi şifresini yazarak onaylar. Silinen hesap geri gelmez. |
| K-02 | Adı, e-postası, mağazasının telefonu, konumları, takipleri ve bildirimleri silinir. Aynı e-postayla yeniden kayıt olunabilir. |
| K-03 | Yorumları ve puanları "Silinmiş kullanıcı" adıyla kalır, mağazaların puanı değişmez. |
| K-04 | Satıcının ilanları biter, mağazaları ve ürünleri kapanır. Uygulama bunu silmeden önce söyler. |
| K-05 | Sistemde en az bir yönetici kalır. Son yönetici hesabını silemez, yönetici rolü de alınamaz. |

### Mağaza

| Kod | Kural |
|---|---|
| K-08 | Her mağaza ayrı onaydan geçer. Reddeden yönetici nedenini yazar. |
| K-09 | Askıya alınan mağazanın sayfası ve ilanları görünmez. |

### Ürün ve kategori

| Kod | Kural |
|---|---|
| K-10 | Ürün eklemek için en az bir onaylı mağaza gerekir. |
| K-11 | Bir üründe en fazla 5 fotoğraf olur. |
| K-12 | Kategoriler en fazla iki seviyedir, örneğin Gıda ve altında Süt ürünleri. |
| K-13 | İlanı olan ürün ya da mağaza silinemez. Hesap silmede bunlar silinmez, kapanır. |

### İlan

| Kod | Kural |
|---|---|
| K-14 | İlan yönetici onayı beklemez. |
| K-15 | Yeni fiyat eski fiyattan düşük olmalıdır. |
| K-16 | Toptan ilanda minimum adet zorunludur ve en az 2'dir. |
| K-17 | Aynı ürünün aynı mağazada, aynı etiketle tarihleri çakışan iki ilanı olamaz. |
| K-18 | Yayındaki ilanda yalnızca yeni fiyat, bitiş tarihi, stok ve minimum adet değişir. |

### Takip ve bildirim

| Kod | Kural |
|---|---|
| K-19 | Bir ilan için kişi başına tek bildirim gider. |
| K-20 | Kategori takibinde yalnızca yakındaki mağazaların ilanları bildirilir. |

### Yorum ve şikayet

| Kod | Kural |
|---|---|
| K-21 | Bir müşteri bir mağazaya tek yorum yapar. Puan 1 ile 5 arasındadır. |
| K-22 | Satıcı kendi mağazasına yorum yapamaz, kendi ilanını şikayet edemez. |
| K-23 | Şikayet edilen ilan kendiliğinden kalkmaz, kararı yönetici verir. |
| K-24 | Satıcı kimin şikayet ettiğini göremez. |

### Güvenlik

| Kod | Kural |
|---|---|
| K-25 | Yetkiler yalnızca ekranda değil, backend'de de denetlenir. |
| K-26 | Şifreler açık halde saklanmaz. |
| K-27 | Engellenen kullanıcı giriş yapamaz. Satıcıysa mağazaları, ürünleri ve ilanları görünmez. |

## 4. Mobil ekranlar

Ders en az 15 farklı ekran istiyor, burada 28 ekran var. Kullanıcı yalnızca rolüne uygun ekranları ve menüleri görür. Satıcı, müşterinin ekranlarını da kullanır.

| Kim | Ekran | Özellikler |
|---|---|---|
| Herkes | Giriş | G-05 |
| | Kayıt | G-04 |
| | Ana sayfa: yakındaki indirimler | G-01 |
| | Harita | G-01 |
| | Arama ve filtre | G-02 |
| | İlan sayfası | G-03 |
| | Ürün sayfası | G-03, G-10 |
| | Mağaza sayfası ve yorumlar | G-03, G-10, G-11, G-23 |
| Giriş yapan | Bildirimler | G-08 |
| | Profil | G-06, G-13 |
| | Konumlarım | G-07 |
| | Ayarlar: şifre, çıkış, hesap silme | G-05, G-06, G-09 |
| Müşteri | Takiplerim | G-10 |
| | Şikayet formu | G-12 |
| Satıcı | Satıcı özeti ve sayılar | G-19 |
| | Mağazalarım | G-15, G-16 |
| | Mağaza ve başvuru formu | G-15, G-16 |
| | Ürünlerim | G-17 |
| | Ürün formu | G-17 |
| | İlanlarım | G-18 |
| | İlan formu | G-18, G-27 |
| Yönetici | Yönetici özeti ve sayılar | G-26 |
| | Mağaza başvuruları | G-20 |
| | Mağazalar | G-21 |
| | Şikayetler | G-22 |
| | Kategoriler | G-24 |
| | Kullanıcılar | G-25 |
| | Roller ve yetkiler | G-25 |

Veri gösteren her ekranda yükleniyor, hata ve boş liste durumları bulunur. Ekranlar küçük telefonda da büyük telefonda da düzgün görünür.
