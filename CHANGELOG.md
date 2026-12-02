# Changelog

## 3.6.3

### Yeni
- Ekran görüntüsü ve ekran kaydı koruması eklendi (`setScreenCaptureProtectionEnabled`, varsayılan kapalı).
- Kimlik arka yüzünde anne ve baba adı okunmadan arka yüz tamamlanmıyor (`setReadsParentNames(false)` ile kapatılabilir).
- Randevulu görüntülü görüşme eklendi: müşteri gün ve saat seçip randevu alabiliyor, saatini değiştirebiliyor ya da iptal edebiliyor; saati yaklaşınca “Randevuya Katıl” çıkıyor.
- Randevu hakkı kalmayınca “İşlem hakkınız kalmadı” penceresi gösteriliyor.
- Canlılık kontrollü selfie’de video kaydı eklendi (varsayılan kapalı).
- İşaret dili bilen temsilci yoksa bekleme ekranında bilgi penceresi gösteriliyor.
- Görüşme ekranı açılınca kamera ve mikrofon izni isteniyor; verilmezse “İzin Gerekli” uyarısı çıkıyor.
- Kimlik ekranında internet kesilince “İnternet Bağlantısı Kesildi” başlığı ve “Tekrar Dene” düğmesi gösteriliyor.
- Panelin “Sonlandır” kilidi destekleniyor; kilitliyken görüşmedeki kapat düğmesi temsilcinin kararını ezmiyor.
- OCR’da yanlış yüz okutulunca uyarı metni gösteriliyor.
- OCR sırasında ekranın kapanması engellendi.
- NFC hiç okunamadığında SDK loguna `nfc_not_read_failure` kaydı düşüyor.

### Düzeltmeler
- `setBackButtonEnabled(false)` iken geri tuşu hiçbir ekranda önceki modüle götürmüyor (görüntülü görüşme dahil).
- İlk ekranda geri tuşu SDK’yı kapatıyor, boş bağlantı ekranına dönmüyor.
- Teşekkür ekranında geri tuşu ve `onFinish` SDK ekranını kapatıyor.
- Selfie ile canlılıklı selfie birlikteyken akışın döngüye girmesi giderildi.
- “Diğer”den dönüp kimlik/pasaport seçilince NFC adımı akışa geri ekleniyor.
- OVD’de ilk girişte, “Tekrar dene” ve “Yeniden çek” sonrası ön yüz doğru modda taranıyor.
- Kaldığı yerden devamda `passport`, `passportOvd`, `docOther` ve `idFrontOvd` adımları belge adımı olarak tanınıyor.
- İptal edilen istekler artık hata sayılmıyor.
- Hata pencerelerinde ham metin yerine yerel metin gösteriliyor.
- Kamera izni reddedilince ekran takılmıyor; kalıcı redde “Ayarlara Git”, izin penceresi seçimsiz kapatılınca “İzin Ver” gösteriliyor.
- Cevap ekranı gizli projelerde izin yoksa çağrı otomatik kabul edilmiyor.
- Çağrı çalarken temsilci ayrılınca zil susuyor, ekran beklemeye dönüyor.
- Bağlantı koptu ekranı açıkken kimlik ekranı ayrıca bağlantı penceresi açmıyor.
- Adres belgesi arka planda okunuyor; PDF’te 15 MB sınırı var, görseller küçültülerek gönderiliyor, okunamayan dosyada hata gösteriliyor.
- Eksik Rusça çeviriler tamamlandı.

### Entegrasyon notları
- `ModuleFailureReason`’a `NO_SIGN_LANGUAGE_AGENT` eklendi; `else` dalı olmayan `when` kullanan kodda yeni dal eklenmeli.
- Kendi arayüzünü kullananlar randevu için `supportsAppointmentFlow = true` verip randevu ekranlarını çizmeli.
- Adres belgesinde okuma hataları `UNEXPECTED_ERROR` ile bildirilir.

## 3.6.2

### Yeni
- Görüşmede bağlantı kalitesi göstergesi ve “Bağlantınız zayıf” uyarısı eklendi.
- Bağlantı kalitesi değişimi için `onNetworkQualityChanged` callback’i eklendi.
- Picture-in-Picture desteği eklendi (yalnız canlı görüntülü görüşmede, varsayılan kapalı).
- Rusça dil desteği eklendi.
- Canlılık hareketlerinin sırası ve sayısı sunucudan alınıyor.

### Düzeltmeler
- Canlılıkta karşılaştırma hakkı bitince adım zorla kabul edilmiyor.
- “Algılanamadı” yanıtları karşılaştırma hakkından düşmüyor.
- Kimlik yüklemesinde sağ kenarın kesilmesi giderildi.
- PiP penceresindeki X görüşmeyi sonlandırmıyor; bağlantı göstergesi PiP’te gizleniyor.
- Ekran döndürme sorunu SDK ekranları dikey kilitlenerek giderildi.
- navigation-compose 2.10 ve eski Compose BOM kullanan uygulamalardaki açılış çökmesi giderildi.
- React Native uygulamalarındaki OkHttp sürüm uyumsuzluğu kaynaklı çökme giderildi.

### İyileştirmeler
- ML Kit Object Detection kaldırıldı, görseller WebP’ye çevrildi; SDK boyutu düştü.
- R8 kuralları düzenlendi.
- Compose BOM, jMRTD, SCUBA ve BouncyCastle için sürüm aralıkları tanımlandı.

### Entegrasyon notları
- SDK ekranları varsayılan olarak dikey açılır; eski davranış için `OrientationLock.UNSPECIFIED`.
- Bağlantı göstergesi varsayılan açık; kapatmak için `setNetworkQualityIndicatorEnabled(false)`.
- PiP için `setPipEnabled(true)` çağrılmalı.
- `SdkLanguage`’a `RU` eklendi; `else` dalı olmayan `when` kullanan kodda yeni dal eklenmeli.
- Otomatik karar kullanan kurumlarda sunucu 2.6.0 veya üstü olmalı.
- OkHttp’yi 4.x’e zorlayan `resolutionStrategy.force` satırı varsa kaldırılmalı.

## 3.6.1

### Yeni
- Uygulama genelinde bağlantı koptu ekranı eklendi.
- Görüntülü görüşme sırasında NFC okutma eklendi.
- Canlılıkta ikinci yüz tespiti eklendi.
- Ortak ses sistemi ve anahtarlı hata yönetimi eklendi.
- Cihaz bütünlüğü (root) kontrolü eklendi.
- SDK log dinleyicisi eklendi.
- WebRTC DTLS/SRTP logları panele gönderiliyor.

### İyileştirmeler
- NFC okuma hızlandırıldı.
- SDK logları temizlendi.
- SSL pinleri güncellendi.
- Soket cihaz bilgisinde gerçek SDK ve uygulama sürümü gönderiliyor.
- Logo ve başlık yerleşimi düzenlendi.

### Düzeltmeler
- Canlılıkta sağ ve sol yüz görsellerinin fazla kırpılması giderildi.
- Canlılıkta yüz fazla çevrilince algılanmaması giderildi.
- OCR arka yüzde kesik görsel gelmesi giderildi.
- Görüşme sonu karar tablosu ve bağlantı kopması düzeltildi.
- İşaret dili açıkken kuyruk öncesi ekranda `CALL_WAIT` gönderilmiyor.
- Görüntülü görüşme tek modülken ve giriş sayfası kapalıyken `stepChanged` mesajının gitmemesi giderildi.

## 3.6.0

### Yeni
- `SdkConfig.setRequiredModules(...)`: eksik zorunlu modülü akışın sonuna ekler.
- `IdentifySdk.replaceUpcomingModules()`: kalan modülleri akış sırasında değiştirir.
- `IdentifySdk.socketConnected`, `IdentifySdk.connectionLost` ve `IdentifySdk.nfcCredentialsMissing` durumları eklendi.
- NFC çip okuma adım adım ilerleme bildiriyor.
- Görüşme sonlanma nedeni alınıp iletiliyor.
- Bağlantı kopması akışı eklendi.
- Seri numarası format kontrolü eklendi.

### İyileştirmeler
- OCR analizörü ve görüntü kalitesi iyileştirildi.
- Release derleme için R8 kuralları eklendi.

### Düzeltmeler
- Hook ekranlarında `onNext()` her durumda doğru hedefe gidiyor.

## 3.5.6

### Yeni
- İşaret dili desteği eklendi.
- Görüntülü görüşme analizi eklendi.
- Logo dinamik hale getirildi (atlanan sayfalar dahil).
- `decodeImageProxy` public yapıldı.

### İyileştirmeler
- Kotlin ve React Native sürümleri hizalandı.
- SSL pini güncellendi.

## 3.5.5

### Yeni
- Canlılık kontrollü selfie modülü eklendi.
- OVD’de pasaport desteği eklendi.
- Otomatik hoparlör seçeneği eklendi.

### Düzeltmeler
- Canlılık navigasyon hatası giderildi.
- OVD’de NFC sorunu giderildi.
- Bazı cihazlarda NFC çip sesi sorunu giderildi.
- Statik modül listesi kaldırıldı; modüller sunucudan geliyor.

## 3.5.4

### Düzeltmeler
- Özel arayüzde navigasyon hatası giderildi.

## 3.4.4

### Yeni
- Gelen çağrıda zil sesi eklendi.
- Yüz kılavuzu mesajları eklendi.
- Cihaz bilgisine ve istek başlığına SDK tipi eklendi.

### Düzeltmeler
- Görüntülü görüşmedeki yarış durumu giderildi.
- Soket kopma hataları giderildi.
- Sesli yönlendirme ve yüz kılavuzu düzeltildi.
- Belge seçim ekranında pasaportun yeri düzenlendi.

## 3.3.4

### Yeni
- Sesli yönlendirme (TTS) tüm modüllere eklendi.
- Karanlık mod ve tema ayarları eklendi.
- SDK ayarları eklendi: otomatik çekim, temsilci cevapsız çağrı, geri butonu vb.
- Pasaport OCR ve yeni pasaport ekranı eklendi.
- Video kayıt modülüne konuşma, dinamik cümle ve bas-konuş eklendi.
- Uygulamanın ön/arka plana geçişi loglanıyor.

### İyileştirmeler
- Selfie ve canlılık çemberi iyileştirildi.
- OVI hatası diğer hatalardan ayrıldı.

### Düzeltmeler
- Pasaport NFC okuma hatası giderildi.
- Pasaport NFC sonucu boş ya da başarısızsa API çağrısı yapılmıyor.

## 3.2.4

### Yeni
- OCR’da otomatik çekim eklendi.
- Sesli yönlendirme ve kılavuz renkleri için parametreler eklendi.

### İyileştirmeler
- Pasaport akışı güncellendi.
- Ses yöneticisi iyileştirildi.
- Timber logları kaldırıldı.

### Düzeltmeler
- Görüntülü görüşmede arka kamera flaşının açılması giderildi.
- Görüntülü görüşme soket mesajı düzeltildi.

## 3.1.4

### Yeni
- Entegrasyon dokümanları eklendi.

## 3.0.4

### Yeni
- SSL pinning eklendi.
- Modül adları `SdkModule` enum’una taşındı.

### İyileştirmeler
- SDK hook yapısı iyileştirildi.

## 3.0.3

### Düzeltmeler
- Kimlik okuma alanı (ROI) düzeltildi.

## 3.0.2

### Yeni
- Olay kaydı (event logger) eklendi.
- Soket mesajları şifreleniyor.
- NFC ve video kayıt için çoklu dil eklendi.
- Hata sayacı eklendi.
- NFC güncelleme penceresi eklendi; NFC durumu sokete gönderiliyor.

### İyileştirmeler
- Güvenlik iyileştirmeleri yapıldı.
- OCR doğrulama, selfie ve canlılık karşılaştırması iyileştirildi.

### Düzeltmeler
- Kimlik ön/arka yüz algılanamama sorunu giderildi.
- Modül durumunun soketle gönderilmesi düzeltildi.

## 3.0.1

### Düzeltmeler
- OCR iyileştirildi.
- Canlılıktaki bağlantı sorunu giderildi.

## 3.0.0

İlk sürüm.

- Modüller: kimlik (OCR), OVD, pasaport ve diğer belgeler, NFC, selfie, canlılık, adres, sesli doğrulama, görüntülü görüşme ve video kayıt.
- Bekleme ekranı ve panel onay akışı.
- Çoklu dil desteği.
