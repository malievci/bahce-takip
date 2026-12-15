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

## Sonraki sürümler
- Aşama 2: mevsimler, günün saati, hava efektleri, bakım sonrası canlanma animasyonu, animasyonları kapatma ayarı.
- Aşama 3: puan, süs eşyaları, rozetler, bahçe genişletme (yeni tablolar).
