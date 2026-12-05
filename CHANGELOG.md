# Değişiklik Notları

## 0.4.0 (versionCode 4)

Yeni:
- Hatırlatıcılar: bekleyen her iş için iki bildirim, tarihten 1 gün önce ("Yarın: İlaçlama") ve tarih gününde ("Gübreleme bugün yapılmalı"). Bildirim başlığı ağacın adıdır
- Bildirime dokununca ilgili ağacın Bakım sekmesi açılır
- Bildirimde "Yapıldı" düğmesi: aynı işlem bugünün tarihiyle yeni kayıt olur, sonraki tarih aynı aralıkla yeniden hesaplanır
- Ayarlar ekranı (ana ekranda dişli simgesi): bildirimleri aç/kapat, bildirim saati (varsayılan 09:00), "Hatırlatıcıları şimdi kontrol et" (test), sürüm bilgisi
- Telefon bildirimleri kapalıysa ayarlarda uyarı satırı ve sistem ayarlarına yönlendirme
- Bildirim izni (Android 13+) ilk sonraki tarih girildiğinde açıklamayla istenir. Reddedilirse kayıt yine kaydedilir

Davranış:
- Günlük kontrol WorkManager ile yapılır, kesin alarm izni gerekmez. Saat birkaç dakika kayabilir
- Seçilen saat bugün için geçmişse ilk kontrol yarın yapılır
- Aynı bildirim ikinci kez gönderilmez. Kaydın sonraki tarihi değiştirilirse bu kayıt için bildirimler yeniden gönderilebilir
- Aynı türde daha yeni bir kayıt varsa eski kayıt için bildirim gönderilmez
- Bildirimler kapalıyken hiçbir bildirim gönderilmez, uygulama içi "Gecikmiş" etiketleri görünmeye devam eder

Veri:
- Veritabanı sürümü 4: `reminder_log` tablosu (gönderilen bildirimlerin kaydı). Mevcut veriler korunur (migration 3 -> 4)

Bilinen eksikler:
- Gecikmiş işler için tekrar bildirim yok (yalnızca 1 gün önce ve tarih günü)
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.3.0 (versionCode 3)

Yeni:
- Ağaç detayında iki sekme: **Fotoğraflar** ve **Bakım**
- Bakım kayıtları: tür (İlaçlama, Gübreleme, Budama, Sulama, Diğer), ürün adı, doz, tarih, not
- Sonraki yapılacak tarih: hızlı seçim çipleri (1 hafta, 3 hafta, 1 ay, 3 ay, 1 yıl) veya tarih seçici
- Bakım listesinde "Sonraki: 25 Aralık 2026" satırı, tarihi geçmiş bekleyen işler kırmızı ve "Gecikmiş"
- Ağaç detayının üstünde en yakın bekleyen iş: "Yaklaşan: Gübreleme, 12 gün sonra"
- Bakım kaydına dokununca düzenleme, sağ üstten silme
- Ağaç silinince bakım kayıtları da silinir

Kural:
- Aynı işlem türünün en son kaydı geçerlidir. Daha yeni bir kayıt girildiğinde eski kaydın sonraki tarihi
  bekleyen iş sayılmaz (gecikmiş uyarısı vermez). "Diğer" türünde ürün adı da gruplamaya katılır.

Veri:
- Veritabanı sürümü 3: `maintenance_records` tablosu. Mevcut veriler korunur (migration 2 -> 3)

Bilinen eksikler:
- Bildirim yok, hatırlatıcılar sonraki sürümde (v0.4.0 adayı)
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.2.0 (versionCode 2)

Yeni:
- Ağaç düzenleme: ana ekranda karta uzun basınca "Düzenle", detay ekranında kalem simgesi (isim, tür, dikim tarihi, kapak fotoğrafı)
- Karta uzun basınca menü: Düzenle / Sil
- Fotoğraf notu: fotoğraf eklerken not yazılır, galeride ve tam ekranda görünür
- EXIF tarihi: çekim tarihi fotoğraftan otomatik okunur, bulunamazsa tarih seçici açılır, eklerken değiştirilebilir
- Fotoğraf ekleme artık bir pencereden geçer (önizleme, tarih, not)
- Form alanları ekran döndürülünce kaybolmaz

Veri:
- Veritabanı sürümü 2: `tree_photos` tablosuna `dateSource` (EXIF veya MANUAL). Mevcut veriler korunur (migration 1 -> 2)
- v0.1.0'da eklenen fotoğraflar `MANUAL` olarak işaretlenir

Altyapı:
- Debug APK artık sabit bir anahtarla imzalanır (`app/debug.keystore`). Böylece her CI derlemesi bir öncekinin üzerine veri kaybı olmadan kurulabilir.
  Not: v0.1.0 farklı bir anahtarla imzalandığı için, 0.1.0'dan 0.2.0'a geçişte uygulama bir kez kaldırılıp yeniden kurulmalıdır.

Bilinen eksikler:
- Eklenmiş bir fotoğrafın notu veya tarihi sonradan düzenlenemiyor, fotoğraf silinemiyor
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.1.0 (versionCode 1)

İlk sürüm.

- Ağaç ekleme: isim, tür, dikim tarihi, kapak fotoğrafı
- Ana ekranda ağaçlar 2 sütunlu kart olarak listelenir
- Ağaç detayında fotoğraf galerisi, fotoğraf ekleme (Photo Picker)
- Fotoğrafa uzun basınca kapak olarak ayarlanır
- Ağaç silme (fotoğraflarıyla birlikte)

Bilinen eksikler (sonraki sürümlere kaldı):
- Ağaç düzenleme henüz yok
- Fotoğraf notu gösterilmiyor (veri modelinde alan var)
- Fotoğraf tarihi EXIF'ten okunmuyor, eklenme günü kullanılıyor (v0.3.0)
- Metinler kodda yazılı, strings.xml'e taşınmadı

## Altyapı (uygulama sürümü değişmedi: 0.1.0)

- GitHub Actions workflow eklendi: `.github/workflows/android-build.yml`
- Her push ve pull request'te debug APK derlenir, Actions > Artifacts altından indirilir
- Artifact adı sürüm bilgisini taşır: `BahceTakip-v0.1.0-debug`
- CI düzeltmesi: `android-actions/setup-android` adımı kaldırıldı ("Failed to find package 'tools'" hatası verdi), runner'daki hazır Android SDK kullanılıyor
