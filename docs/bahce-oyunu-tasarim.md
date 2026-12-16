# Bahçe Oyunu: Tasarım (onaylandı, v0.12.0)

Amaç: eğlence. Oyun gerçek bahçe takibine bağlı, ama bağlantı tek yönlü.

## Kurallar
- Ana sayfadaki "Bahçe Oyunu" düğmesi oyunu açar.
- Izgara: 6 x 4. Boş hücreye dokunulunca gerçek bitki ya da harici bitki seçilir.
- Dolu hücrede: taşı veya kaldır.
- Gerçek bitkiler oyunda da görünür. Bakımı gecikmiş bitki solgun, 8 günden uzun gecikmiş bitki kuruyor görünür. Bakım kaydı girilince canlanır.
- Harici bitkiler oyuna özeldir, solmaz, bakım gerektirmez.
- Tek yönlü bağlantı: gerçekteki durum oyuna yansır, oyundaki yerleşim gerçek bitkinin konum alanına YAZILMAZ.

## Veri
- `garden_cells` tablosu. Yedeğe dahil ("garden" alanı).

## Kapsam (v0.12.0)
Izgara, yerleştirme, taşıma, kaldırma, gerçek ve harici bitki, solma ve canlanma, yedek desteği.

## Görsel bahçe (v0.17.0, plan aşama 1)
- Izgara, gökyüzü altında çimen zemin üzerinde toprak parselleri olarak çizilir.
- Bitkiler Canvas ile çizilir: biçim kategoriden (harici bitkide addan), renk ad ve türdeki kelimelerden.
- Durum: sağlıklı (sallanır), solgun (eğik, sarı, yaprak döker), kuruyor (kahverengi, yapraksız).
- Koyu temada gece: ay, yıldızlar, ateş böcekleri.
- Dokunulan bitkinin bilgi kartı: ad, tür, durum, Bitki sayfası, Taşı, Kaldır.

## Yaşayan bahçe (v0.18.0, plan aşama 2)
- Sahne o anki tarihe ve saate göre çizilir (`GardenMoment`): mevsim (`seasonOf`, kuzey yarımküre), günün saati (`timeOfDayOf`: 06-10 sabah, 11-16 öğle, 17-19 akşam, 20-05 gece) ve hava (`weatherOf`).
- Hava gerçek değildir: tarihten hesaplanır, aynı gün hep aynıdır. Her 10 günün 2'si yağışlı, kışın 3'ü; kışın yağış kar, diğer mevsimlerde yağmurdur. İnternet ya da konum izni gerekmez.
- Mevsim etkisi: ağaçlar ilkbaharda çiçekli, yaz ve sonbaharda meyveli; sonbaharda yaprak döken ağaçlar turuncu; kışın çıplak ve karlı. Her dem yeşil sayılanlar: zeytin, çam, limon, portakal, mandalina, defne, servi. Bostan ilkbaharda meyvesiz, kışın yere yatık ve karlı. Çiçek kışın tomurcuk.
- Gece görünümü saate bağlıdır, koyu temadan bağımsızdır. Ekran açıkken dakikada bir yeniden hesaplanır.
- Süsler: yağmur, kar, sonbaharda düşen yapraklar, ilkbahar/yaz gündüzü kelebekler, açık yaz/ilkbahar/sonbahar gecesi ateş böcekleri.
- Canlanma: ViewModel bahçedeki gerçek bitkilerin son görülen sağlık durumunu bellekte tutar; solgun/kuruyan iken sağlıklıya dönenler (`revivedTrees`) parselde iki kez parıltıyla gösterilir. Uygulama yeniden açılınca bellek sıfırlanır, ilk görüntülemede canlanma gösterilmez.
- Ayarlar > "Bahçe Oyunu animasyonları" (DataStore, varsayılan açık, yedeğe yazılmaz): kapalıyken hiçbir şey hareket etmez, canlanma tek bir sabit parıltı karesi olarak görünür.

## Gerçek hava durumu (v0.19.0)
- Ayarlar'da seçilen yerin havası (`WeatherRepository`, Open-Meteo) varsa Bahçe Oyunu'nda süs havasının yerine geçer (`GardenMoment.of(now, real)`). Gündüz/gece servisin `is_day` bilgisiyle düzeltilir (`timeOfDayWith`).
- Hava türleri: açık, bulutlu, sisli, yağmurlu, karlı, fırtınalı (WMO kodlarından, `weatherFromCode`). Bulutlu ve sisli havada gökyüzü gridir, yağış yoktur; fırtınada yağmur çizilir.
- 6 saatten eski ya da başka yere ait veri kullanılmaz; o zaman tarihe dayalı süs havasına dönülür.

## Sonraki sürümler
- Aşama 3 (v0.20.0): puan, süs eşyaları, rozetler, bahçe genişletme (yeni tablolar).
