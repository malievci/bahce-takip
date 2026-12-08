# Bahçe Takip: Uzak Sunucuya Yedekleme (Tasarım Taslağı)

Durum: taslak, henüz kodlanmadı. v0.10.0 cihaz içi yedeklemeyi (zip dosyası) tamamlar. Bu belge, zip'in otomatik olarak uzak bir yere gönderilmesini tasarlar.

## Amaç
- Telefon kaybolduğunda, bozulduğunda ya da değiştirildiğinde verilerin tamamı (fotoğraflar dahil) yeni telefona geri gelebilsin.
- Kullanıcının elle zip dosyası taşımasına gerek kalmasın.

## Seçenekler

1. **Google Drive (uygulamanın kendi özel alanı)**
   - Google hesabıyla giriş yapılır. Dosyalar Drive'daki uygulamaya özel gizli alanda tutulur, kullanıcı Drive'da göremez.
   - Ek sunucu gerekmez, ücretsiz, Android'de yerleşik altyapı.
   - Dezavantaj: Google hesabı gerekir, Drive kotası (15 GB, Gmail ve Fotoğraflar ile paylaşımlı).
2. **Kendi sunucunuz (Nextcloud/WebDAV ya da küçük bir API)**
   - Tam kontrol ve gizlilik. Sunucu kurma, güncelleme ve yedekleme maliyeti sizde.
3. **Firebase Storage**
   - Google altyapısı, kimlik doğrulama ile birlikte gelir. Kural ve maliyet yönetimi gerekir.

**Öneri:** Google Drive (uygulamanın özel alanı). Sunucu bakımı gerektirmez, yeni telefonda aynı Google hesabıyla giriş yapınca yedek listesi görünür. Gizlilik için istemci tarafında şifreleme eklenir (aşağıda).

## Önerilen yaklaşım

### Şifreleme
- Zip, yüklenmeden önce cihazda AES-256 ile şifrelenir. Anahtar, kullanıcının belirlediği bir paroladan PBKDF2 ile türetilir.
- Sunucu ya da Drive dosyayı okuyamaz. Parola kaybolursa yedek açılamaz. Bu konuda kullanıcıya açık uyarı verilir.

### Zamanlama
- WorkManager ile periyodik iş: varsayılan haftalık. Bekleme koşulu: Wi-Fi ve yeterli pil (isteğe bağlı).
- Ayarlarda "Otomatik yedek: kapalı / haftalık / günlük" ve "Yalnızca Wi-Fi" seçenekleri.
- Elle "Şimdi yedekle" düğmesi her zaman bulunur.

### Artımlı yedek (fotoğraf maliyetini düşürmek için)
- Her fotoğrafın SHA-256 özeti tutulur. Önceki yedekte olan fotoğraf tekrar yüklenmez, yedek yalnızca veri dosyasını ve yeni fotoğrafları içerir.
- Bu sayede her yedek tüm fotoğrafları yeniden göndermez.

### Saklama
- Son N yedek saklanır (varsayılan 5). Daha eskiler silinir.
- Artımlı yapı kullanılıyorsa, silinen yedeklerin ortak fotoğrafları yalnızca hiçbir yedekte kalmadığında silinir.

### Geri yükleme
- Giriş yapılır, yedek listesi (tarih, boyut, bitki sayısı) gösterilir, seçilir, parola istenir.
- Mevcut veri yedekle değiştirilir (v0.10.0 kuralı). Onay penceresi aynı kalır.
- Yükleme yarıda kalırsa dosya tam indirilmeden hiçbir şey değiştirilmez.

### Hata ve çakışma
- Yükleme başarısızsa üstel bekleme ile yeniden denenir. Bildirim: "Yedek tamamlanamadı, tekrar denenecek."
- Yedek dosyası tam yüklenmeden "tamamlandı" olarak işaretlenmez.
- Aynı hesapta iki telefon yedek alırsa, her yedek ayrı kayıt olarak saklanır (birbirinin üzerine yazılmaz).

## Boyut tahmini
- Tipik bir bahçe: 50 bitki, bitki başına 10 fotoğraf, fotoğraf ~3 MB → yaklaşık 1,5 GB. İlk yedek büyük olabilir, sonrakiler artımlı olduğu için küçüktür.
- Veri dosyası (JSON): birkaç yüz KB, ihmal edilebilir.

## Gizlilik
- Yedekte fotoğraflar, konum metinleri ve bakım notları bulunur. Bu yüzden şifreleme zorunlu önerilir.
- Sunucu tarafında (kendi sunucu seçilirse) erişim günlüğü tutulmaz, dosya adları rastgele seçilir.

## Uygulama planı (önerilen sıra)
1. Yedek altyapısı: şifreleme (AES-256, PBKDF2) ve yedek dosyası biçimi (formatVersion 2 ile şifreli zarf).
2. Google Drive girişi ve uygulama alanına yükleme/indirme.
3. Yedek listesi, elle yedekleme ve geri yükleme ekranı.
4. Otomatik yedek (WorkManager), Wi-Fi ve saklama kuralları.
5. Artımlı yedek (SHA-256 ile fotoğraf tekrarını atlama).

## Karar gereken konular
1. Sağlayıcı: Google Drive mı, kendi sunucunuz mu?
2. Otomatik yedek sıklığı: günlük, haftalık, yalnızca elle?
3. Parola zorunlu mu, yoksa isteğe bağlı mı? (Öneri: zorunlu.)
4. Kaç yedek saklansın? (Öneri: 5.)
5. Yalnızca Wi-Fi'de mi yedeklensin?
