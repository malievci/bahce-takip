# Değişiklik Notları

## 0.21.0 (versionCode 22)

Arayüz:
- **Ana sayfa sadeleşti:** Bitkilerin uzun listesi yerine "Bahçem" altında üç büyük kart: Ağaçlar, Çiçekler, Bostan. Her kartta o gruptaki gerçek bitkilerin küçük bahçe çizimi (Bahçe Oyunu çizimleriyle), bitki ve tür sayısı, varsa "2 iş gecikti" / "Bugün 1 iş" etiketi. Bitki yokken örnek bitkiler soluk görünür. Arama sürerken tüm gruplardan eşleşen bitkiler tek listede çıkar
- **Kategori sayfası:** Karta dokununca o grubun sayfası açılır. Bitkiler türlerine göre kümelenir: her tür bir kart (türün çizimi, adı, bitki sayısı) ve altında o türün bitkileri satır satır (kapak fotoğrafı ya da çizim, konum, gecikmiş/bugün etiketi). Türü belirtilmeyenler en sonda. Buradaki + ile açılan yeni bitki formunda kategori önceden seçili gelir
- **Türler sayfası:** Her tür bir kart: türün bitki çizimi, adı, İtalik Latince adı ve "3 bitki" etiketi. "Bahçemde" ve "Bitkisi olmayan" diye iki grup. Boşken açıklama, "Yeni tür" düğmesi
- **Yeni sayfa başlıkları:** Tüm alt sayfalarda (Ayarlar, Türler, Takip, Bahçe Oyunu, bitki sayfası, notlar, kategori ve ekleme formları) aynı başlık: yuvarlak geri/kapat düğmesi, logodaki serif yazıyla büyük başlık, altında kısa bilgi (ör. "7 bitki · 3 tür", "4 iş · 1 gecikmiş"), sağda yuvarlak işlem düğmeleri (düzenle, notlar, sil)
- Takip ve bitki sayfasındaki sekmeler hap şeklinde seçiciye dönüştü. Bitki sayfasında ad artık yalnızca başlıkta, altında tür ve konum

Geliştirme:
- Türe göre kümeleme ve kategori sayıları `CategoryLogic.kt`'de, birim testleriyle (tür kaydına göre, yoksa Türkçe harf farkı gözetmeden ada göre)
- Ekran görüntüleri: 43-47 (kategori sayfası açık/koyu/boş, Türler dolu/boş); ana sayfa görüntüleri yeni tasarımı gösterir
- Veritabanı değişmedi (sürüm 9)

## 0.20.0 (versionCode 21)

Arayüz:
- **Ekleme sayfaları yenilendi.** "+" ile açılan tüm sayfalar (yeni bitki, fotoğraf ekle, bakım kaydı, bitki notu, genel not/plan, yeni tür, bakım şablonu) aynı düzende:
  - Üstte ✕ ve başlık; bakım kaydı, not ve şablonda altında hangi bitki/tür için olduğu yazar
  - Alanlar başlıklı kartlarda gruplanır ("Ne yapıldı?", "Ürün", "Hatırlatma"...); isteğe bağlı kartlarda başlığın sağında "İsteğe bağlı" yazar
  - Kaydet düğmesi altta sabittir, sayfa ne kadar uzun olursa olsun başparmakla ulaşılır
  - Tarihler simgeli, dokunulabilir satırlarda gösterilir
- **Yeni bitki:** Üstte kapak fotoğrafı alanı ("Galeri" / "Kamera" düğmeleriyle, seçilince önizleme). Kategori çipleri simgeli
- **Bakım kaydı:** Sonraki tarih seçimi tek kartta: "Yok, 1 hafta, 3 hafta, 1 ay, 3 ay, 1 yıl" çiplerinden seçilen işaretli görünür, tarih "· 21 gün sonra" gibi yazılır. Ayrı "temizle" düğmesi yerine "Yok" çipi
- **Fotoğraf ekle:** Gizli kalan sağ üst ✓ yerine altta "Fotoğrafı ekle" düğmesi. Bitki sayfasındaki + artık alttan açılan "Galeriden seç / Kamerayla çek" seçimini gösterir
- **Bitki notu ve genel not** küçük pencere yerine tam ekran açılır. Genel notta seçilen fotoğraf önizlenir, "Değiştir" / "Kaldır" ile değiştirilebilir
- **Bakım şablonu** tam ekran açılır, sıklık "Her 3 hafta" diye cümle olarak okunur
- **Tür:** Bilgi ve şablonlar iki kartta, şablonlar simgeli satırlar. Yazılan ad katalogdakiyle birebir aynıysa öneri gösterilmez
- **Ayarlar sadeleşti:** Dört kısa grup (Bahçe, Hava durumu, Bildirimler, Yedekleme), her satırda simge ve tek satırlık açıklama. Uzun açıklamalar kaldırıldı. Bildirimler kapalıyken saat ve "Şimdi kontrol et" soluk görünür. Telefonda bildirimler kapalıysa kırmızı uyarı satırı çıkar. Sürüm en altta küçük yazı

Geliştirme:
- Ortak form parçaları `FormKit.kt`'de (FormScaffold, FormSection, PickerRow, ChoiceChip, SettingsGroup/Row) ve material-icons-core'da olmayan birkaç simge (kamera, galeri, yaprak, saat, bulut)
- Formlar ve Ayarlar ViewModel'den ayrı görünüm fonksiyonlarına bölündü (TreeFormContent, MaintenanceFormContent, SettingsContent...)
- Ekran görüntüleri: 28-42 (ekleme sayfaları, fotoğraf kaynağı seçimi, Ayarlar; açık ve koyu tema)
- Veritabanı değişmedi (sürüm 9)
- Not: 0.19.0 (hava durumu) yanlışlıkla main yerine eski dala birleşmişti; bu sürümle birlikte main'e gelir

## 0.19.0 (versionCode 20)

Yeni:
- **Hava durumu:** Ayarlar > Hava durumu > Konum'dan il ya da ilçe aranıp seçilir. Seçilince:
  - Ana sayfanın üstünde, "Bahçe Takip" yazısının hizasında ve ayarlar düğmesinden önce hava simgesi, sıcaklık ve yer adı görünür ("14° Urla", yanında bulut simgesi)
  - Ana sayfanın arka planında havaya göre hafif bir animasyon olur: güneşli günde ışıltı, bulutlu havada süzülen bulutlar, yağmur damlaları, kar taneleri, sis bantları, açık gecede yıldızlar. İçeriğin okunurluğunu bozmayacak kadar soluktur
  - Bahçe Oyunu tarihe dayalı süs havası yerine gerçek havayı kullanır; gece/gündüz de gün doğumu ve batımına göre belirlenir
- Ayarlar'daki "Animasyonlar" anahtarı ana sayfadaki hava animasyonunu da kapsar

Gizlilik ve veri:
- Hava bilgisi Open-Meteo'dan alınır (ücretsiz, hesap ya da anahtar gerekmez). Yalnızca seçilen yerin yaklaşık koordinatı (2 basamak, yaklaşık 1 km) gönderilir; telefonun konumu (GPS) kullanılmaz, konum izni istenmez
- Konum girilmemişse hiçbir istek yapılmaz. Uygulamaya internet izni eklendi; başka hiçbir veri gönderilmez
- Hava en fazla saatte bir yenilenir ve telefonda saklanır; internet yoksa son alınan veri 6 saate kadar gösterilir
- Konum yedeğe yazılır ve geri yüklenir (eski yedeklerde konum yoksa mevcut konum korunur). Veritabanı değişmedi (sürüm 9)

Geliştirme:
- Hava kodlarının çevrilmesi, yanıtların okunması, yenileme süresi ve gündüz/gece düzeltmesi `WeatherLogic.kt`'de, birim testleriyle
- Ekran görüntüleri: ana sayfa yağmurlu, güneşli, karlı ve koyu temada gece; sisli bahçe

## 0.18.0 (versionCode 19)

Yeni:
- **Yaşayan bahçe:** Bahçe Oyunu telefonun tarihine ve saatine göre değişir
  - Mevsimler: ilkbaharda ağaçlar pembe çiçek açar, yazın meyve verir, sonbaharda yapraklar turuncuya döner ve düşer, kışın yaprak döken ağaçlar çıplak kalır, her yer karla örtülür. Zeytin, limon, çam gibi her dem yeşil ağaçlar kışın da yapraklıdır. Bostan ilkbaharda meyvesiz, kışın dinlenmededir
  - Günün saati: sabah, öğle, akşam ve gece gökyüzü farklıdır (06-11 sabah, 11-17 öğle, 17-20 akşam, sonra gece). Gece görünümü artık koyu temaya değil saate bağlıdır
  - Hava: bazı günler yağmurlu, kışın bazı günler karlıdır. Gerçek hava durumu değildir, süs amaçlıdır ve aynı gün hep aynıdır
  - İlkbahar ve yaz gündüzleri kelebekler uçar, gece ateş böcekleri yanıp söner
  - Gökyüzünde o anın etiketi görünür ("Kış · Öğle · Karlı")
- **Canlanma:** Solgun ya da kuruyan bir bitkinin bakımı yapılıp bahçeye dönülünce bitki parıltıyla canlanır
- **Ayarlar > Bahçe Oyunu animasyonları:** Sallanma, yağmur, kar, kelebek ve ateş böceği animasyonları kapatılabilir; bahçe sabit görünür, pil daha az harcanır. Varsayılan açık

Veri:
- Veritabanı değişmedi (sürüm 9). Animasyon ayarı telefonda saklanır, yedeğe yazılmaz

Geliştirme:
- Mevsim, günün saati, hava ve canlanma kuralları `GardenLogic.kt`'de, birim testleriyle
- Bakım durumu hesabı (`dueStatus`) ViewModel'den `GardenLogic.kt`'ye taşındı
- Ekran görüntüleri: ilkbahar sabahı, sonbahar akşamı, karlı kış, yağmurlu gün ve canlanma

## 0.17.0 (versionCode 18)

Yeni:
- **Bahçe Oyunu yenilendi:** Kutular yerine gökyüzü altında, çimen zemin üzerinde 6 x 4 toprak parseli. Bitkiler kodla çizilir (resim dosyası yok)
  - Ağaç, çiçek ve bostan bitkileri farklı çizilir. Bilinen türlerin rengi kendine göre: zeytin gümüş yeşili ve siyah zeytinli, elma kırmızı meyveli, limon sarı, lavanta mor, domates kırmızı. Harici bitkinin biçimi adından tahmin edilir
  - Bitkinin durumu çizimde görünür: sağlıklı bitki dik ve hafifçe sallanır, solgun bitki eğilir, sararır ve yaprak döker, kuruyan bitki kahverengidir ve yapraksız kalır
  - Telefon koyu temadaysa bahçe gece görünümüne geçer: ay, yıldızlar ve yanıp sönen ateş böcekleri
- **Bitki bilgisi:** Bitkiye dokununca altta bir kart açılır: tam ad, tür, durum ("Solgun: bakım 3 gün gecikti", "Sağlıklı · sıradaki iş 5 gün sonra") ve "Bitki sayfası", "Taşı", "Kaldır". Kesilen isimler sorunu da çözüldü (parselde kısa ad, kartta tam ad)
- Üstte bahçe özeti ("9 bitki · 2 solgun · 1 kuruyor") ve durum renklerinin açıklaması
- Taşıma sırasında boş parseller vurgulanır

Veri:
- Veritabanı değişmedi (sürüm 9)

Geliştirme:
- Solma kuralları `GardenLogic.kt`'ye taşındı (1 gün gecikme solgun, 8 gün kuruyor; değişmedi) ve test edildi
- Ekran görüntüleri: Bahçe Oyunu gündüz, gece, seçili bitki, harici bitki, taşıma ve boş bahçe

## 0.16.0 (versionCode 17)

Bu sürüm, ana daldaki tema ve düzeltme çalışmasını (GitHub'da 0.12.0 olarak derlenen) 0.15.0 özellikleriyle birleştirir.

Yeni:
- **Uygulama teması:** Renkler artık ikonun turkuaz-yeşil tonlarından geliyor. Önceden düğmeler, sekmeler, anahtarlar ve kategori başlıkları varsayılan mor renkteydi
- **Koyu tema:** Telefon koyu temadaysa uygulama da koyu açılır. Arka plandaki ikon görseli koyu tona doğru soluklaşır, kartlar ve formlar koyu renklere geçer, açılışta beyaz parlama olmaz
- Üst çubuk ve ayar satırları hafif opak bir zemin üzerinde durur, arka plan görseli üzerinde daha kolay okunur
- Takip ekranı, Bahçe Oyunu ve sulama takvimi de tema renklerini kullanır, koyu temada okunur kalır
- **Ana sayfa yenilendi:** "Takip listesi" ve "Bahçe Oyunu" düğmeleri yerine yan yana iki kısayol kartı. Takip kartı durumu da gösterir ("2 iş gecikti" kırmızı, "Bugün 1 iş", "Bu hafta 3 iş" ya da "Bekleyen iş yok"). Bahçe Oyunu kartı yerleşik bitki sayısını gösterir
- **Arama kutusu:** Yuvarlak, dolgulu kutu; temizle (x) düğmesi var, klavyedeki Ara tuşu klavyeyi kapatır. 6'dan az bitki varken gizlenir. Arama sırasında kısayol kartları gizlenir, sonuçlar en üste gelir
- **Yazı logosu:** "Bahçe Takip" yazısı serif "Bahçe" ve aralıklı "TAKİP" olarak yeniden tasarlandı. Açılış ekranında büyük hali ve "Bitkilerinizin bakım defteri" alt başlığı, ana sayfanın üst çubuğunda küçük hali var. Sürüm numarası üst çubuktan kaldırıldı (Ayarlar'da ve açılış ekranında görünür)
- Uygulama tüm Android sürümlerinde durum ve gezinme çubuklarının arkasına kadar uzanır (Android 15'teki görünümle aynı)

Düzeltmeler:
- **Yedekte kategori kayboluyordu:** Bitkilerin kategorisi (Ağaçlar, Çiçekler, Bostan) artık yedeğe yazılır ve geri yüklenir. 0.11.0 ile alınan yedeklerde kategori bilgisi yoktur, bu yedeklerden geri yüklenen bitkiler "Ağaçlar" altında gelir
- **Çift kayıt:** Bitki ve bakım formlarında "Kaydet" düğmesi kayıt sürerken kilitlenir. İki kez basınca aynı kayıt iki kez eklenmez
- **Kaçırılan hatırlatıcılar:** Telefon kapalıyken ya da günlük kontrol çalışamadığı için kaçırılan işler için bir kez "Gecikti" bildirimi gelir (en çok 7 gün geriye bakılır, eski gecikmeler için bildirim yağmuru olmaz)
- **Hata mesajları:** Kaydetme, silme ya da fotoğraf ekleme başarısız olursa artık kısa bir uyarı gösterilir (önceden sessizce yok sayılıyordu)

Veri:
- Veritabanı değişmedi (sürüm 9). Yedek biçimi aynı (formatVersion 1), data.json'daki bitkilere "category" eklendi

Geliştirme:
- İlk unit testler: bakım mantığı (bekleyen işler, "Yapıldı" hesabı), aralık hesabı ve tür kataloğu araması, hatırlatıcı türü seçimi, yedek okuma (kategori, bahçe ızgarası ve genel notlar dahil) ve veritabanı migration'ı (ilk sürümden 9'a, veri korunarak)
- CI her derlemede unit testleri ve lint'i çalıştırır. Testler başarısızsa APK derlenmez. Test ve lint raporları Actions > Artifacts altında
- Ekran görüntüsü testleri (Roborazzi): açılış, ana sayfa, Takip ve Bahçe Oyunu ekranları örnek veriyle, açık ve koyu temada emülatörsüz çizilir. PNG'ler Actions > Artifacts > "ekran-goruntuleri" altında
- Lint şimdilik derlemeyi durdurmaz, yalnızca rapor üretir (ilk rapor temizlendikten sonra zorunlu yapılacak)

## 0.15.0 (versionCode 16)

Yeni:
- **Takip ekranı:** Ana sayfadaki "Takip listesi" düğmesiyle açılır
  - **Yapılacaklar:** Tüm bitkilerin bekleyen işleri, en yakın tarih önce. Gecikmiş işler kırmızı görünür. "Yapıldı" ile iş tamamlanır, karta dokununca bitkinin bakım sekmesi açılır
  - **Genel notlar:** Bitkiden bağımsız notlar, planlar ve fotoğraflar. Tür (Not veya Plan), tarih, metin ve isteğe bağlı fotoğraf eklenir. Nota uzun basınca silinir
- Genel notlar ve fotoğrafları yedeğe dahildir

Veri:
- Veritabanı sürüm 9: `general_notes` tablosu (migration 8 -> 9). Mevcut veriler korunur
- Eski yedekler de geri yüklenebilir (genel notlar boş gelir)

Bilinen eksikler:
- Genel nota kamerayla fotoğraf çekme henüz yok (galeriden seçilir)
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.14.0 (versionCode 15)

Yeni:
- **Arama:** Ana sayfanın üstündeki arama kutusuna yazılan metne göre bitkiler anında filtrelenir. Büyük/küçük harf ve Türkçe karakter farkı gözetilmez
- Arama sırasında eşleşmeyen kategoriler gizlenir. Hiçbir bitki eşleşmezse "eşleşen bitki yok" mesajı çıkar

Bilinen eksikler:
- Arama yalnızca bitki adına bakar (tür ve Latince ad aranmaz)
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.13.0 (versionCode 14)

Yeni:
- **Bitki sayfası yenilendi:** Bitki detayının üstünde büyük kapak fotoğrafı, solunda Yaş, Tür ve Konum kartları, başlıkta Latince ad ve dikim tarihi
- **Sulama takvimi:** Bitki sayfasında bu haftanın 7 günü. Sulama günü koyu yeşil işaretlenir, gecikmiş sulama bugün olarak gösterilir
- **Sulandı:** Tek dokunuşla bugünün tarihiyle sulama kaydı eklenir. Sonraki sulama, önceki sulama aralığına göre kurulur (yoksa 7 gün)

Bilinen eksikler:
- Nem, boy ve çap gibi ölçümler henüz yok (ölçüm kaydı eklenince bu kartlara bağlanabilir)
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.12.0 (versionCode 13)

Yeni:
- **Bahçe Oyunu:** Ana sayfadaki "Bahçe Oyunu" düğmesiyle açılan 6 x 4 ızgara
- Boş hücreye dokunarak gerçek bir bitki ya da oyuna özel harici bitki yerleştirilir
- Dolu hücreye dokunarak bitki taşınır veya kaldırılır
- Gerçek bitkiler bakımı gecikince solgun, uzun süre gecikince kuruyor görünür. Bakım kaydı girilince canlanır
- Harici bitkiler solmaz ve bakım gerektirmez
- Bağlantı tek yönlüdür: oyundaki yerleşim gerçek bitkilere yazılmaz

Veri:
- Veritabanı sürüm 8: `garden_cells` tablosu (migration 7 -> 8). Yedeğe dahil

Bilinen eksikler:
- Mevsim, tohum açma ve bahçe genişletme sonraki sürümlerde
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.11.0 (versionCode 12)

Yeni:
- **Bitki notları:** Bitki detayındaki not simgesiyle (i) tarihli notlar yazılır. Fotoğraf gerekmez. Yeni not için tarih seçilir, metin yazılır. Nota uzun basınca silinir. Notlar yedeğe dahildir
- **Kategoriler:** Ana ekran Ağaçlar, Çiçekler ve Bostan olarak gruplanır. Her grubun altında o kategorideki bitkiler sıralanır. Bitki eklerken ya da düzenlerken kategori seçilir
- Mevcut bitkiler "Ağaçlar" kategorisine alınır

Veri:
- Veritabanı sürüm 7: `trees` tablosuna `category` (varsayılan AGAC), `plant_notes` tablosu. Mevcut veriler korunur (migration 6 -> 7)
- Yedek biçimi aynı kaldı (formatVersion 1), data.json'a "notes" eklendi. Eski yedekler de geri yüklenebilir (notlar boş gelir)

Bilinen eksikler:
- Bahçe tasarımı oyunu henüz yok (tasarım tartışması bekliyor)
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.10.0 (versionCode 11)

Yeni:
- **Yedekleme:** Ayarlar > Veri > "Yedek oluştur". Bitkiler, fotoğraflar, bakım kayıtları, türler, şablonlar ve bildirim ayarları tek bir zip dosyasına yazılır. Dosyayı telefonun kaydetme ekranıyla istediğiniz yere (Drive, e-posta, bilgisayar) kaydedebilirsiniz
- **Geri yükleme:** Ayarlar > Veri > "Yedekten geri yükle". Yeni telefonda ya da sıfırdan kurulumda tüm veriler fotoğraflarıyla birlikte geri gelir. Onay penceresi mevcut verilerin silineceğini belirtir
- Kamerayla çekilen kapak fotoğrafı, bitkinin Fotoğraflar bölümüne de eklenir (aynı dosya, çift kopya yok)

Güvenlik ve sağlamlık:
- Geri yükleme tek veritabanı işleminde yapılır. Yarıda kalan bir yükleme mevcut veriyi bozmaz
- Yedek biçimi ve sürümü kontrol edilir. Daha yeni bir uygulama sürümünden gelen yedekler reddedilir
- Zip içindeki dosya adları yalnızca ad olarak alınır, klasör dışına yazma engellenir
- Yedekte kayıtlı bir fotoğraf dosyası telefonda yoksa o fotoğraf atlanır ve sayısı bildirilir

Veri:
- Veritabanı değişmedi (sürüm 6)
- Yedek biçimi: formatVersion 1 (manifest.json, data.json, photos/)

Bilinen eksikler:
- Hatırlatıcı günlüğü yedeğe girmez. Geri yükleme sonrası, yedekteki o gün zaten gönderilmiş bir hatırlatıcı bir kez daha gelebilir
- Uzak sunucuya otomatik yedek henüz yok (tasarım docs/yedekleme-bulut-tasarim.md içinde)
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.9.0 (versionCode 10)

Yeni:
- Bitki detayında Fotoğraflar sekmesindeki **+** düğmesi artık "Galeriden seç" ve "Kamera ile çek" seçenekleri sunar
- Fotoğraf eklerken (galeriden ya da kameradan) tam ekran bir onay ekranı açılır: önizleme, tarih, not. **Üstteki ✓ işaretine** dokununca fotoğraf eklenir, soldaki ✕ ile vazgeçilir
- Kamerayla çekilen fotoğrafın tarihi otomatik olarak çekim anıdır ("şimdi çekildi"), tarih seçici açılmaz. İstenirse tarih değiştirilebilir
- Eklenmemiş geçici kamera fotoğrafları 24 saat sonra uygulama açılışında temizlenir

Veri:
- Veritabanı değişmedi. Yeni tarih kaynağı değeri: `CAMERA` (EXIF ve MANUAL'in yanında)

Bilinen eksikler:
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.8.0 (versionCode 9)

Yeni:
- Ana ekran başlığı yenilendi: "Bitkilerim" yerine küçük uygulama ikonu ve yanında "Bahçe Takip" yazısı. Başlık satırı (ayarlar düğmesi dahil) ayrı, yuvarlatılmış bir kart üzerinde durur. Kartın zemini ikonun renklerinin (mavi, turkuaz, yeşil) geçişidir
- Yeni bitki (ve düzenleme) formunda "Kapak fotoğrafı seç" düğmesinin altında **"Kamera ile çek"**: kamera uygulaması açılır, çekilen fotoğraf kapak olarak eklenir. Ayrı bir kamera izni gerekmez
- Formdaki düğmeler (Dikim tarihi, Kapak fotoğrafı seç, Kamera ile çek) artık dolgulu, koyu turkuaz-yeşil tonlu ve kenarlıklı; düğme olduğu açıkça belli olur

Teknik:
- Kamera için FileProvider eklendi (önbellekteki `camera/` klasörü), AndroidManifest güncellendi
- Düğme stili tek yerde: `ActionButton` (ui/AppButtons.kt)

Bilinen eksikler:
- Galerideki fotoğraf ekleme akışında (bitki detayı) kamera seçeneği henüz yok
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.7.0 (versionCode 8)

Yeni:
- Uygulama ağaçlarla sınırlı olmaktan çıktı, **bitkiler** için genel hale geldi: "Ağaçlarım" yerine "Bitkilerim", tüm metinlerde ağaç yerine bitki
- Bitkiye **konum** alanı eklendi (serbest metin, örn. "Doğu sıra, 3. bitki", "Güney duvar yanı"). Bitki kartında ve detay ekranında görünür
- Tür kataloğu genişletildi: ağaçlara ek olarak yaygın sebze, küçük meyve, baharat, çiçek ve süs bitkileri (toplam yaklaşık 110 tür, Latince adlarıyla)
- Bitki kartları ve bakım kayıtları, soluk ikon arka planı (0.6.1) üzerinde okunaklı kalması için hafif yarı saydam beyaz zeminli

Veri:
- Veritabanı sürümü 6: `trees` tablosuna `location` alanı. Mevcut veriler korunur (migration 5 -> 6)
- Kod ve veritabanı içindeki adlar (Tree, trees vb.) değişmedi, yalnızca ekranda görünen metinler güncellendi

Bilinen eksikler:
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.6.1 (versionCode 7)

Görünüm:
- Tüm ekranların arka planı artık beyaz değil: uygulama ikonunun (mavi-yeşil gökyüzü, tepe ve kürekli adam) soluklaştırılmış hali her ekranın arkasında görünür
- Ekran, üst çubuk, sekme ve liste satırı zeminleri şeffaf yapıldı. Kartlar, pencereler ve menüler okunabilirlik için opak kalır
- Ekran geçişleri kısaltıldı (150 ms), şeffaf ekranlar geçişte uzun süre üst üste görünmesin
- Soluklık oranı `MainActivity.APP_BACKGROUND_FADE` sabitiyle ayarlanır (şu an 0.75)

## 0.6.0 (versionCode 6)

Yeni:
- Uygulama ikonu: mavi-yeşil gökyüzü ve tepe üzerinde, şapkalı, elinde kürek olan gölge (siluet) adam
- İkon adaptif (her telefonun şekline uyar) ve Android 13+ temalı ikonu destekler
- Açılış ekranı: uygulama sıfırdan açıldığında aynı görsel yaklaşık 2 saniye tam ekran gösterilir, sonra yumuşakça kapanır. Ekran döndürmede ve bildirimden geri dönüşte tekrar gösterilmez
- Sistem açılış penceresi aynı ikon ve renkle uyumlu hale getirildi

Teknik:
- Tüm görseller vektör çizimdir (ic_launcher_background, ic_launcher_foreground, ic_splash_art), ek resim dosyası yoktur
- Yeni bağımlılık: androidx.core:core-splashscreen

Bilinen eksikler:
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

## 0.5.0 (versionCode 5)

Yeni:
- Ağaç formunda tür artık açılır listeden (combobox) seçilir. Listenin sonunda "+ Yeni tür ekle" vardır
- Ayarlar > **Türler** ekranı: tür ekleme, düzenleme, silme. Her türün adı, Latince adı ve notu vardır
- Tür adı yazılırken yerleşik katalogdan (yaklaşık 60 yaygın meyve ve süs ağacı) öneri çıkar, seçilince Latince ad otomatik dolar. Katalog internetsiz çalışır
- Ağaç detayında türün Latince adı (italik) görünür
- Tür bakım şablonları: işlem türü, sıklık (gün, hafta, ay, yıl), isteğe bağlı ürün ve doz
- Topluca uygula: türdeki tüm ağaçlara şablonlardan bakım kaydı ve sonraki tarih eklenir. Başlangıç tarihi (son yapıldığı gün) seçilir. Bu işlem için zaten bekleyen hatırlatıcısı olan ağaçlar atlanır, sonuç özeti gösterilir
- Yeni ağaç eklerken türün şablonu varsa "Hatırlatıcılar eklensin mi?" diye sorulur
- Ağaç formu kaydırılabilir oldu

Kurallar:
- Bir türde aynı işlem için (Diğer hariç) tek şablon olabilir
- Tür silinince ağaçlar ve bakım kayıtları silinmez, ağaçlar "Belirtilmedi"ye döner, şablonlar silinir
- Tür adı değiştirilince o türdeki ağaçların tür adı da güncellenir

Veri:
- Veritabanı sürümü 5: `species` ve `species_tasks` tabloları, ağaca `speciesId` alanı
- Mevcut ağaçlardaki yazılı türler (büyük/küçük harf farkı yok sayılarak) otomatik olarak tür listesine taşınır (migration 4 -> 5)

Bilinen eksikler:
- Yapay zeka ile fotoğraftan tür tanıma yok (API anahtarı gerektirdiği için kapsam dışı)
- Metinler hâlâ kodda yazılı (strings.xml'e taşınacak)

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
