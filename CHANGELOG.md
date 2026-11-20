# Changelog

## 3.6.2

### Yeni
- Görüşmede bağlantı kalitesi göstergesi ve “Bağlantınız zayıf” uyarısı eklendi.
- Bağlantı kalitesi değişimi için `onNetworkQualityChanged` callback’i eklendi.
- Picture-in-Picture desteği eklendi, varsayılan olarak kapalı.
- Rusça dil desteği eklendi.

### Düzeltmeler
- PiP penceresindeki X artık görüşmeyi sonlandırmıyor.
- Bağlantı göstergesi PiP penceresinde gizleniyor.
- Ekran döndürme kaynaklı sorun, SDK ekranları dikey kilitlenerek giderildi.
- navigation-compose 2.10 kullanan uygulamalardaki açılış çökmesi giderildi.
- React Native uygulamalarındaki OkHttp sürüm uyumsuzluğu kaynaklı çökme giderildi.

### İyileştirmeler
- ML Kit Object Detection kaldırıldı ve görseller WebP’ye çevrilerek SDK boyutu düşürüldü.
- R8 kuralları düzenlendi.
- Compose BOM, jMRTD, SCUBA ve BouncyCastle için partner sürüm aralıkları tanımlandı.

### Entegrasyon notları
- SDK ekranları artık varsayılan olarak dikey açılır. Eski davranış için `OrientationLock.UNSPECIFIED` kullanılmalı.
- Bağlantı göstergesi varsayılan olarak açıktır. Kapatmak için `setNetworkQualityIndicatorEnabled(false)` kullanılmalı.
- PiP için `setPipEnabled(true)` çağrılmalı.
- `SdkLanguage`'a `RU` eklendi. `SdkLanguage` üzerinde `else` dalı olmayan `when` kullanan kod derlenmez; `RU` dalı ya da `else` eklenmeli.
