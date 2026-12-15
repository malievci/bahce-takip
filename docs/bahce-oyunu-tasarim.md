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

## Sonraki sürümler
Mevsimler, tohum açma, bahçe genişletme, ödüller.
