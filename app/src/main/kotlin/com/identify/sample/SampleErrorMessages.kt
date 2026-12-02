package com.identify.sample

import com.identify.sdk.core.model.SdkError
import com.identify.sdk.core.model.SdkErrorKey
import com.identify.sdk.core.model.SdkLanguage
import com.identify.sdk.core.model.SdkScreen
import timber.log.Timber

/**
 * SDK hata mesajlarının host app tarafından **anahtar → metin** tablosuyla yönetilmesinin
 * referans deseni. [MainViewModel.startProcess] içinde iki hook'a bağlanır:
 *
 * ```kotlin
 * hooks.provideErrorMessageByKey = { error -> SampleErrorMessages.messageFor(error, language) }
 * hooks.onError = { error -> SampleErrorMessages.onError(error) }
 * ```
 *
 * Nasıl çalışır:
 *  - SDK kullanıcıya bir hata göstermeden hemen önce `provideErrorMessageByKey`'i çağırır. Hatanın
 *    türü [SdkError.key], geldiği ekran [SdkError.screen], SDK'nın kendi metni
 *    [SdkError.defaultMessage]'dır. Döndüğünüz metin ekrana yazılır; `null` dönerseniz SDK'nın
 *    metni kalır. Yani tabloya yalnızca değiştirmek istediğiniz anahtarları yazarsınız.
 *  - Hata ekrana yazıldığı anda `onError` nihai metinle çağrılır — analitik, kendi bileşeninizle
 *    gösterme ya da seslendirme için.
 *
 * Gerçek bir uygulamada bu tablo genellikle kendi çeviri sisteminizden (Lokalise, strings.xml,
 * uzaktan config) beslenir; anahtar olarak `SdkErrorKey.name` kullanılabilir
 * (ör. `"identify_error_DOCUMENT_NOT_DETECTED"`).
 *
 * Anahtarların tam listesi: SDK reposunda docs/callbacks.md → "Hata mesajları".
 */
object SampleErrorMessages {

    /** Türkçe metinler — anahtar → metin. Burada olmayan anahtarlar SDK'nın metniyle kalır. */
    private val tr: Map<SdkErrorKey, String> = mapOf(
        // Belge tarama (cihazda yakalanır)
        SdkErrorKey.DOCUMENT_NOT_DETECTED to "Lütfen T.C. kimlik kartınızı gösterin.",
        SdkErrorKey.DOCUMENT_CONTENT_MISSING to "Kartın tamamı çerçevede ve net olsun; yansıma olmamalı.",

        // Sunucu karşılaştırması — ekrana göre farklı metin için aşağıdaki [byScreenTr]'ye bakın
        SdkErrorKey.COMPARISON_FAILED to "Bilgiler doğrulanamadı, lütfen tekrar deneyin.",
        SdkErrorKey.OVD_SECURITY_ELEMENT_FAILED to "Hologram görünmedi. Kartı ışığa doğru hafifçe eğin.",

        // NFC
        SdkErrorKey.NFC_CONNECTION_LOST to "Kart telefondan uzaklaştı. Okuma bitene kadar kartı sabit tutun.",
        SdkErrorKey.NFC_WRONG_MRZ_DATA to "Kart bilgileri çip ile eşleşmedi.",
        SdkErrorKey.NFC_MAX_RETRIES_REACHED to "Çip okunamadı. Bir sonraki adıma geçiliyor.",

        // Genel
        SdkErrorKey.CONNECTION_ERROR to "İnternet bağlantınızı kontrol edip tekrar deneyin.",
        // SERVER_ERROR bilerek yok: sunucunun kendi açıklayıcı mesajı kalsın.
    )

    /**
     * Aynı anahtarın ekrana göre farklı söylenmesi. Önce buraya, bulunamazsa genel tabloya bakılır.
     * Örn. COMPARISON_FAILED kimlikte "bilgiler eşleşmedi", canlılıkta "yüz eşleşmedi" demektir.
     */
    private val byScreenTr: Map<Pair<SdkErrorKey, SdkScreen>, String> = mapOf(
        (SdkErrorKey.COMPARISON_FAILED to SdkScreen.LIVENESS) to "Yüzünüz doğrulanamadı. Işığa dönüp tekrar deneyin.",
        (SdkErrorKey.COMPARISON_FAILED to SdkScreen.SELFIE) to "Yüzünüz kimlikteki fotoğrafla eşleşmedi.",
        (SdkErrorKey.COMPARISON_FAILED to SdkScreen.ID_CARD) to "Kimlik bilgileri kayıtla eşleşmedi.",
    )

    /** İngilizce metinler — örnek olsun diye birkaç anahtar. */
    private val en: Map<SdkErrorKey, String> = mapOf(
        SdkErrorKey.DOCUMENT_NOT_DETECTED to "Please show your national ID card.",
        SdkErrorKey.CONNECTION_ERROR to "Check your internet connection and try again.",
    )

    /** `provideErrorMessageByKey` için: dönen metin ekrana yazılır, `null` → SDK'nın metni. */
    fun messageFor(error: SdkError, language: SdkLanguage): String? = when (language) {
        SdkLanguage.TR -> byScreenTr[error.key to error.screen] ?: tr[error.key]
        SdkLanguage.EN -> en[error.key]
        else -> null
    }

    /**
     * `onError` için: hata kullanıcıya gösterildiği anda, nihai metniyle çağrılır.
     *
     * Burada `error.message` ekrandaki metin (yukarıdaki tablodan geldiyse o), `error.defaultMessage`
     * ise SDK'nın/sunucunun özgün metnidir — analitikte ikisini ayrı tutmak işe yarar.
     */
    fun onError(error: SdkError) {
        Timber.tag("SampleErrors").w(
            "key=%s screen=%s shown=\"%s\" original=\"%s\" code=%s cause=%s",
            error.key, error.screen, error.message, error.defaultMessage, error.code, error.cause?.message
        )

        // Örnek: hata türüne göre kendi tepkiniz. Akışı SDK yönetir; burası yalnızca bilgi alır.
        when (error.key) {
            SdkErrorKey.CONNECTION_ERROR, SdkErrorKey.SERVER_ERROR -> {
                // ör. kendi ağ izleme / Crashlytics non-fatal kaydınız
            }
            SdkErrorKey.COMPARISON_FAILED -> {
                // ör. analytics.log("identify_comparison_failed", error.screen.name)
            }
            SdkErrorKey.CALL_MISSED -> {
                // Temsilci bağlanmadı. Ekranı SDK (ya da kendi görüşme ekranınız) gösteriyor;
                // ör. kullanıcıya randevu önermek için kendi akışınızı burada tetikleyebilirsiniz.
            }
            SdkErrorKey.CALL_CONNECTION_LOST -> {
                // Görüşmede bağlantı koptu; SDK kendiliğinden yeniden bağlanmayı dener.
            }
            else -> Unit
        }
    }
}
