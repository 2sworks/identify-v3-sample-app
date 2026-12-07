# Identify SDK V3 — Yapılandırma Referansı (SdkConfig)

`SdkConfig`, SDK'nın tüm davranışsal ayarlarını tutan sınıftır ve `SdkConfig.Builder` üzerinden inşa edilir. Bu doküman `Builder`'daki tüm `set...` metodlarını, varsayılan değerlerini ve etkilerini listeler.

> Tema/renk özelleştirme (`setThemeMode`, `setLightColors`, `setDarkColors`) ve `setUiProvider` ayrı bir konudur — bkz. [UI Özelleştirme](ui-customization.md#tema-ve-renk-özelleştirme). Akış adımları arasına ekran enjekte etme (`SdkHooks`) için bkz. [Hook Sistemi](hooks.md).

---

## İçindekiler

- [Zorunlu Alanlar](#zorunlu-alanlar)
- [Akış / Ekran Davranışı](#akış--ekran-davranışı)
- [Zaman Aşımları](#zaman-aşımları)
- [Tarama Davranışı](#tarama-davranışı)
- [Ses](#ses)
- [Güvenlik](#güvenlik)
- [Diğer](#diğer)
- [Akışı Sonlandırma ve Lifecycle](#akışı-sonlandırma-ve-lifecycle)

---

## Zorunlu Alanlar

```kotlin
SdkConfig.Builder(baseApiUrl, turnKey)
    .setUiProvider(StandardUiProvider())
    .build()
```

| Alan | Tip | Açıklama |
|---|---|---|
| `baseApiUrl` | `String` (constructor) | Backend API kök URL'i |
| `turnKey` | `String` (constructor) | TURN sunucusu erişim anahtarı (AgentCall/WebRTC için) |
| `setUiProvider(provider)` | `SdkUiProvider` | **Zorunlu.** Verilmezse `build()` `IllegalStateException` fırlatır. `StandardUiProvider()` veya özel implementasyon — bkz. [UI Özelleştirme](ui-customization.md). |

---

## Akış / Ekran Davranışı

| Metod | Varsayılan | Açıklama |
|---|---|---|
| `setIntroEnabled(Boolean)` | `true` | Akışın başındaki tanıtım (Intro) ekranını açar/kapatır. |
| `setThankYouEnabled(Boolean)` | `true` | Akış sonundaki teşekkür ekranını açar/kapatır. |
| `setStepperEnabled(Boolean)` | `true` | Ekranların üstündeki adım göstergesini (stepper) açar/kapatır. |
| `setBackButtonEnabled(Boolean)` | `true` | Akış genelinde geri gitmeyi açar/kapatır — hem sistem/donanım geri tuşu hem ekran içi geri butonları. `false` yapıldığında `SdkNavigator.navigateBack()` merkezi olarak no-op olur ve `IdentifyActivity` sistem geri tuşunu tüketir; kullanıcı akışı yalnızca `IdentifySdk.close()` ile veya akışı bitirerek terk edebilir. |
| `setOrientationLock(OrientationLock)` | `PORTRAIT` | *3.6.2+.* SDK ekranlarının yönü. `PORTRAIT`: bütün SDK ekranları dikey; akış sürerken ekranı döndürmek, karanlık modu ya da yazı boyutunu değiştirmek akışı bozmaz. `UNSPECIFIED`: kilit yok, yön cihaza ve uygulamaya bırakılır. |
| `setDocumentType(SelectedDocument)` | `null` (seçim ekranı gösterilir) | `ID_CARD` modülü aktifken `DocumentSelectionScreen`'i atlayıp doğrudan belirtilen belge akışına gider. `ID_CARD` → hologramsız `IdCardCombined` akışı, `PASSPORT` → pasaport akışı, `OTHER` → diğer belge akışı. **`SdkModule.ID_CARD_OVD`'den farklıdır** — `ID_CARD_OVD` hologram doğrulamalı (`Ovd`) akışa gider; bu alanla `ID_CARD` seçmek hologramsız akışa gider. `OTHER` seçildiğinde NFC modülü otomatik listeden çıkarılır (OTHER belge tipinde MRZ/NFC yok). Pasaport-only veya diğer-belge-only entegre eden partnerler için kullanılır. |
| `setCustomModules(List<SdkModule>?)` | `null` (backend'in gönderdiği modüller) | Akışta hangi modüllerin çalışacağını client tarafında sabitler; backend'den gelen modül listesini geçersiz kılar. |

```kotlin
// Örnek: sadece pasaport akışı, seçim ekranı olmadan
SdkConfig.Builder(baseUrl, turnKey)
    .setUiProvider(StandardUiProvider())
    .setDocumentType(SelectedDocument.PASSPORT)
    .build()
```

---

## Zaman Aşımları

| Metod | Varsayılan | Açıklama |
|---|---|---|
| `setApiTimeout(Long saniye)` | `60` | HTTP isteklerinin zaman aşımı süresi. |
| `setCallConnectionTimeout(Long saniye)` | `null` (backend'in gönderdiği süre) | Temsilci görüşmesinin (AgentCall) bağlantı kurma aşaması için client-side zaman aşımı. Süre dolduğunda `AgentCallViewModel` kullanıcıyı otomatik olarak "cevap verilemiyor" (`MissedCall`) durumuna geçirir; var olan retry akışı kullanılır. Temsilci bağlandığında (SDP offer alındığında) timer iptal edilir, retry'da yeniden başlar. |
| `setNfcExceptionCount(Int)` | `3` | NFC çip okuma sırasında izin verilen maksimum hata sayısı. Bu sayıya ulaşıldığında kullanıcıya "tekrar dene" imkânı verilmeden modül başarısız sayılır ve akış bir sonraki ekrana geçer (`nfcExceptionCount` > 0 zorunludur, aksi halde `IllegalArgumentException`). Comparison error sayacı ayrıdır. |
| `setVideoRecordDuration(Long ms)` | `null` (backend'in gönderdiği `video_record_duration`) | Video kayıt ekranının süresini client tarafında sabitler; set edilirse backend değerini geçersiz kılar. `HandshakeViewModel`'de `config.videoRecordDurationMs ?: info.videoRecordDuration` olarak uygulanır. |

---

## Tarama Davranışı

| Metod | Varsayılan | Açıklama |
|---|---|---|
| `setAutoCapture(Boolean)` | `true` | OCR (kimlik kartı/pasaport) ve OVD ekranlarında fotoğrafın otomatik olarak (belge/hologram algılandığında) çekilip çekilmeyeceğini belirler. `false` yapılırsa otomatik algılama devre dışı kalır, kullanıcı yalnızca manuel çek butonuyla fotoğraf çekebilir — buton, normalde 8-10 saniyelik fallback beklemesi olmadan **baştan aktif** olur (`DocumentScanViewModel`/`OvdViewModel`). V2'deki otomatik çekim davranışının karşılığıdır. |
| `setReadsParentNames(Boolean)` | `true` | *3.6.3+.* T.C. kimlik kartının arka yüzündeki anne ve baba adının okunması. Açıkken arka yüz iki ad okunmadan otomatik çekilmez; manuel çekimde adlar okunamazsa arka yüz reddedilir ve yeniden çekim istenir (`nonIdWarning`, metni `nonIdWarningMessage`). Adlar sunucuya `idMotherNameOcr` / `idFatherNameOcr` olarak gider. `false` verilirse adlar beklenmez ve okunmaz, sunucuya boş gider; kimlik bu yüzden reddedilmez. MRZ ve ön yüz okuması değişmez. Hologramlı kimlik (OVD) akışı etkilenmez. |

---

## Ses

| Metod | Varsayılan | Açıklama |
|---|---|---|
| `setTtsEnabled(Boolean)` | `true` | OCR, OVD ve diğer tüm akışlardaki sesli yönlendirmeyi (TTS) açar/kapatır. `false` yapılırsa ekrandaki yazılı yönlendirme mesajları (`guidanceMessage`) etkilenmez, yalnızca ses kapanır. Mesajların tam listesi için bkz. [OCR Entegrasyonu — Sesli Yönlendirme Mesajları](ocr-integration.md#sesli-yönlendirme-mesajları). |
| `setSpeechConfig(SdkSpeechConfig)` | `SdkSpeechConfig()` | *3.6.1+.* TTS hızı, tonu, ses adı, motoru, sesin kapalı olacağı ekranlar ve isteğe bağlı kendi ses motorunuz (`SdkSpeechEngine`). Bkz. [Yönlendirme Mesajları — Sesi Ayarlama](guidance-messages.md#sesi-ayarlama-setspeechconfig). |

```kotlin
SdkConfig.Builder(baseUrl, turnKey)
    .setUiProvider(StandardUiProvider())
    .setTtsEnabled(false)
    .build()
```

---

## Güvenlik

| Metod | Varsayılan | Açıklama |
|---|---|---|
| `setSslPins(List<SslPin>)` | `emptyList()` (sistem TLS doğrulaması) | HTTP ve WebSocket bağlantılarına SSL certificate pinning uygular (domain + SHA-256 fingerprint çiftleri). Hem REST katmanına hem `SocketManager`'a `CertificatePinner` ile uygulanır. |
| `setSecretKeyBase64(String)` | `null` (şifreli MRZ desteği kapalı) | Backend'den gelen şifreli MRZ alanlarını (birthday, serial_number, expire_date) çözmek için kullanılan Base64 kodlanmış AES-256-CBC secret key. |
| `setSocketSecretKey(String)` | `null` | WebSocket bağlantısı için HMAC-SHA1 imzalama key'i (`socket_auth=1` ise zorunlu). Legacy SDK'daki `SOCKET_SECRET_KEY` ile aynı. |
| `setLoggerSecretKey(String)` | `null` | Log gönderimi için secret key. |
| `setScreenCaptureProtectionEnabled(Boolean)` | `false` | *3.6.3+.* SDK ekranlarında ekran görüntüsü ve ekran kaydı koruması. Açıkken SDK akışı ekrandayken SDK'nın gösterdiği her şey (SDK'ya verdiğiniz kendi ekranlarınız ve SDK'nın açtığı pencereler dahil) ekran görüntüsünde, ekran kaydında, ekran yansıtmada ve son uygulamalar listesindeki küçük resimde görünmez; kullanıcı ekranda her şeyi normal görür. Akış bitince uygulamanızın ekranlarına dokunulmaz. SDK test ve üretim ortamını kendisi ayırt etmez; bu ayrımı ayarla siz yaparsınız. Akış içinde kendi Activity'nizi açarsanız korumayı o Activity'de kendiniz koyun; sistemin dosya seçicisi kapsam dışıdır. |

```kotlin
SdkConfig.Builder(baseUrl, turnKey)
    .setUiProvider(StandardUiProvider())
    .setSslPins(listOf(SslPin(domain = "api.example.com", pins = listOf("sha256/AAAA..."))))
    .build()
```

---

## Diğer

| Metod | Varsayılan | Açıklama |
|---|---|---|
| `setLanguage(SdkLanguage)` | `SdkLanguage.TR` | SDK ekranlarının dili: `TR`, `EN`, `DE`, `AZ`, `RU` (*3.6.2+.*). |
| `setNetworkQualityIndicatorEnabled(Boolean)` | `true` | *3.6.2+.* Görüntülü görüşmede bağlantı kalitesi simgesi ve bağlantı zayıflayınca bir kez gösterilen "Bağlantınız zayıf" uyarısı. Kendi görüşme ekranınızda durumu `SdkHooks.onNetworkQualityChanged` ile alabilirsiniz. |
| `setPipEnabled(Boolean)` | `false` | *3.6.2+.* Görüntülü görüşmede resim içinde resim (PiP). Yalnız canlı görüşme sırasında çalışır; PiP penceresindeki X görüşmeyi sonlandırmaz, görüşme bitince pencere tam ekrana döner. |
| `setSignLanguageEnabled(Boolean)` | `true` | Görüntülü görüşme öncesinde "işaret dili bilen temsilci istiyorum" tercihi. Hazır ekranlarda sıraya girmeden önce sorulur; `false` verilirse adım atlanır ve sunucuya her zaman `sign_language=false` gider. *3.6.3+:* İşaret dili isteyen müşteri beklerken projede çevrimiçi işaret dili bilen temsilci olmadığını sunucu bildirdiğinde bekleme ekranında bilgi penceresi çıkar; "Tamam" ile akış kapanır ve `onIdentifyCancelled` gelir (sebep `ModuleFailureReason.NO_SIGN_LANGUAGE_AGENT`). Pencere için sunucunun 2.6.0.1 ya da üstü olması gerekir; daha eski sunucuda müşteri eskisi gibi bekler. Yalnız pencereyi kapatan ayrı bir ayar yoktur. Kendi görüşme ekranınız için bkz. [ui-customization.md](ui-customization.md#agentcallviewmodel). |
| `setNfcDependency(NfcDependency)` | `null` | `idCard` modülü aktif değilse ve MRZ verisi belge taramasından elde edilemiyorsa NFC okuma için gereken MRZ verisini (belge no, doğum tarihi, son geçerlilik tarihi) client'tan sağlar. |
| `setAddressDocumentListener(AddressDocumentListener)` | `null` | Adres doğrulama modülünde belge olaylarını dinlemek için. |
| `setSnapshotMessage(String)` | `null` (varsayılan "Ekran görüntüsü alındı") | Canlı görüşmede agent ekran görüntüsü aldığında gösterilecek toast mesajı. |
| `setLivenessConfig(LivenessConfig)` | `LivenessConfig()` | Canlılık tespiti (liveness) modülü ayarları. |
| `setLivenessListener(LivenessListener)` | `null` | Liveness olaylarını dinlemek için. |
| `setSelfieWithLivenessVideoEnabled(Boolean)` | `false` | *3.6.3+.* Canlılık kontrollü selfie modülünde (`SdkModule.SELFIE_WITH_LIVENESS`) deneme videosunun kaydedilip yüklenmesine uygulamanın izni. Video ancak sunucunun `liveness_recording` ayarı da açıksa kaydedilir ve panelde müşteri detayındaki kayıtlarda görünür; kapalıyken selfie yalnız fotoğrafla gider. Müşterinin onayını kendi ekranınızda, akışı başlatmadan önce alın; ayar akış sürerken değiştirilemez. Kendi `SelfieWithLivenessScreen`'inizi yazdıysanız bkz. [ui-customization.md](ui-customization.md#ekran-başına-viewmodel-referansı). |

---

## Akışı Sonlandırma ve Lifecycle

Bunlar `SdkConfig` alanı değildir ama entegrasyon sırasında bilinmesi gereken lifecycle davranışlarıdır:

- **`IdentifySdk.close()`** — Host uygulamanın doğrulama akışını programatik olarak sonlandırmasını sağlar (örn. bir oturum zaman aşımı policy'si gereği). Çalışan `IdentifyActivity`'yi kapatır (`finish()`). v2'deki `closeSdk()` karşılığıdır. Detaylar ve `onIdentifyCancelled` ile ilişkisi için bkz. [Hook Sistemi — onIdentifyCancelled](hooks.md#onidentifycancelled).
- **Socket temizliği** — `IdentifyActivity` herhangi bir şekilde kapanırsa (kullanıcı geri tuşu, `IdentifySdk.close()`, OS'nin Activity'yi/process'i kill etmesi dahil) `onDestroy()` içinde WebSocket bağlantısı garanti kapatılır (`socketManager.disconnect()`). Ayrıca çağırmanız gereken bir temizlik yoktur.
- **FileProvider çakışması** — SDK kendi `FileProvider`'ını (`IdentifySdkFileProvider`, authority: `${applicationId}.identify_file_provider`) tanımlar. Host uygulamanız da kendi `FileProvider`'ınızı tanımlıyorsanız artık manifest merge çakışması **yaşanmaz** (SDK kendi alt sınıfını kullandığı için host'un `FileProvider` tanımıyla `android:name` çakışmaz), herhangi bir ek işlem gerekmez.
