package com.identify.sample.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.identify.sdk.IdentifySdk
import com.identify.sdk.R as IdentifyR
import com.identify.sdk.core.di.SdkViewModelFactory
import com.identify.sdk.core.webrtc.AudioDeviceType
import com.identify.sdk.presentation.agentcall.AgentCallState
import com.identify.sdk.presentation.agentcall.AgentCallViewModel
import com.identify.sdk.ui.standard.agentcall.VideoRenderer

/**
 * `AgentCallScreen`'in (operatörle görüntülü görüşme) "kısmi özelleştirme" referans
 * implementasyonu — WebRTC bağlantısını, socket sinyalleşmesini ve kuyruk yönetimini SDK yapar,
 * host app yalnızca görsel katmanı yazar.
 *
 * Diğer custom ekranlardan üç farkı var:
 *
 * - **Navigasyonu ViewModel yapar.** Görüşme tamamlandığında `AgentCallViewModel` bir sonraki
 *   modüle kendisi geçer, bu yüzden bu ekran `onNext()` çağırmaz (imza uyumu için parametre
 *   duruyor). `onBack` yalnızca cevapsız çağrıdan çıkış için kullanılır.
 * - **Kamera + mikrofon izni ekran açılınca istenir.** `onAcceptCall()` izin istemez ve izne
 *   bakmaz; izin yokken çağrılırsa görüşme başlar ama temsilciye görüntü ve ses gitmez. Bu yüzden
 *   izin önce alınır. Verilmezse ya da daha önce kalıcı reddedilmişse "İzin Gerekli" penceresi
 *   çıkar ("İptal Et" / "Ayarlara Git"); hazır görüşme ekranının (3.6.3+) davranışıyla aynı.
 *   Kalıcı reddedilmiş izinde Android sistem penceresini hiç göstermediği için bu pencere olmadan
 *   "Görüşmeyi Kabul Et" sessizce hiçbir şey yapmaz.
 * - **Video karelerini SDK'nın `VideoRenderer`'ı çizer.** `SurfaceViewRenderer` yaşam döngüsünü
 *   (init/mirror/release) o yönetiyor; bize yalnızca `EglBase` context'ini vermek kalıyor:
 *   `IdentifySdk.webRtcManager`.
 *
 * ## Bağımlılık notu
 *
 * WebRTC, `sdk-core`'a `implementation` scope'unda geliyor — yani APK'ya giriyor ama host'un
 * derleme classpath'inde olmuyor. Bu ekran `VideoRenderer`'ın `VideoTrack` / `EglBase.Context`
 * imzasını çözebilmek için `app/build.gradle.kts`'e `io.github.webrtc-sdk:android` eklendi;
 * `MySelfieScreen` için CameraX'te yapılanın aynısı (bkz. `docs/dependencies.md`).
 *
 * ## İşaret dili (3.6.3+)
 *
 * - **Tercih bu ekranda sorulur.** `claimPreCallStep()` ilk composition'da çağrılır. Müşteri
 *   "Devam"a basınca `joinQueue()` ile kuyruğa girer, tercih sunucuya o anda gider. Tercih
 *   kapalıysa (`setSignLanguageEnabled(false)`) `isQueueJoined` baştan `true` olur, adım hiç
 *   görünmez. `claimPreCallStep()` çağrılmazsa SDK 300 ms sonra müşteriyi tercihsiz kuyruğa alır.
 * - **İşaret dili bilen temsilci yoksa** sunucu bunu bildirir, `noSignLanguageAgent` `true` olur.
 *   Penceredeki "Tamam" `onNoSignLanguageAgentConfirmed()`'ı çağırır: SDK kapanır, uygulamaya
 *   `onIdentifyCancelled` gelir. Sebep `IdentifySdk.result.module("AGENT_CALL")?.reason` ile
 *   okunur (`ModuleFailureReason.NO_SIGN_LANGUAGE_AGENT`). Temsilci ararsa ya da bağlantı koparsa
 *   bayrak kendiliğinden `false` olur, pencere kapanır.
 * - Metinler SDK'nın dil dosyasından gelir. Kendi metninizi aynı anahtarla kendi
 *   `strings.xml`'inizde verebilirsiniz.
 *
 * ## Sonlandır kilidi (3.6.3+)
 *
 * Panelde Sonlandır kilidi kullanan kurulumlarda temsilci kararı kaydedince `isEndCallEnabled`
 * `false` olur: müşteri görüşmeyi kendisi bitiremez, `endCall()` hiçbir şey göndermez. Bu ekran
 * görüşmedeki kapat düğmesini pasifleştirir ve görüşme sürerken geri tuşunu yutar. Kilit ViewModel
 * ömrü boyunca sürer; görüşme dışındaki düğmeler (cevapsız çağrıdaki "Çık") buna bağlanmaz.
 *
 * [SampleUiProvider]'daki `AgentCallScreen(...)` override'ı bu ekranı kullanıyor.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun MyAgentCallScreen(onNext: () -> Unit, onBack: () -> Unit) {
    val viewModel: AgentCallViewModel = viewModel(factory = SdkViewModelFactory)
    // Kuyruk öncesi işaret dili adımını bu ekran gösterecek; ilk composition'da bildirilmeli.
    // remember'ın Unit dönmesi lint hatası olduğundan blok viewModel'i geri veriyor.
    remember(viewModel) {
        viewModel.claimPreCallStep()
        viewModel
    }
    val state by viewModel.uiState.collectAsState()
    val isQueueJoined by viewModel.isQueueJoined.collectAsState()
    val signLanguageRequested by viewModel.signLanguageRequested.collectAsState()
    val noSignLanguageAgent by viewModel.noSignLanguageAgent.collectAsState()
    // 3.6.3+: Panelin Sonlandır kilidi. Kilit yalnız görüşme sürerken uygulanır: kapat düğmesi
    // pasifleşir, geri tuşu yutulur (yutulmazsa görüşme ekranı kapanırdı). Cevapsız çağrıdaki "Çık"
    // buna bağlanmaz.
    val isEndCallEnabled by viewModel.isEndCallEnabled.collectAsState()
    BackHandler(enabled = state is AgentCallState.InCall && !isEndCallEnabled) {}
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Agent ekran görüntüsü aldığında tek seferlik mesaj gelir.
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Short)
        }
    }

    // --- İzin kapısı (3.6.3+ hazır görüşme ekranıyla aynı davranış) ---
    // Ekran açılınca kamera ve mikrofon izni istenir. Verilmezse "İzin Gerekli" penceresi çıkar;
    // iki izin de eksikse pencereler sırayla gelir (önce kamera). "İptal Et" akışı bitirmez,
    // kullanıcı beklemeye devam eder; izin hâlâ eksikse pencere uygulamaya her dönüşte yeniden çıkar.
    var permissionAlertFor by remember { mutableStateOf<String?>(null) }
    var permissionDeclined by remember { mutableStateOf(false) }
    var waitingForSettings by remember { mutableStateOf(false) }
    var permissionRequestInFlight by remember { mutableStateOf(false) }
    var acceptAfterGrant by remember { mutableStateOf(false) }

    fun nextMissingPermission(after: String? = null): String? {
        val start = if (after == null) 0 else CALL_PERMISSIONS.indexOf(after) + 1
        return CALL_PERMISSIONS.drop(start).firstOrNull {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionRequestInFlight = false
        val missing = nextMissingPermission()
        permissionAlertFor = missing
        // Kabul düğmesinden gelen istekse görüşme izin verilince başlar. Çağrı bu arada düştüyse
        // (temsilci vazgeçti) kabul edilmez.
        if (missing == null && acceptAfterGrant && viewModel.uiState.value is AgentCallState.IncomingCall) {
            viewModel.onAcceptCall()
        }
        acceptAfterGrant = false
    }

    // Aynı anda tek izin isteği: sistem ikinci isteği hemen boş sonuçla kapatır, o sonuç
    // "reddedildi" sanılırdı.
    fun requestCallPermissions() {
        if (permissionRequestInFlight) return
        val missing = CALL_PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) return
        permissionRequestInFlight = true
        permissionLauncher.launch(missing.toTypedArray())
    }

    LaunchedEffect(Unit) { requestCallPermissions() }

    // Ayarlardan dönünce izin yeniden okunur; "İptal Et"ten sonra da uygulamaya her dönüşte.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event != Lifecycle.Event.ON_RESUME) return@LifecycleEventObserver
            if (waitingForSettings || (permissionDeclined && permissionAlertFor == null)) {
                waitingForSettings = false
                val next = nextMissingPermission()
                permissionDeclined = next != null
                permissionAlertFor = next
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun acceptCall() {
        if (nextMissingPermission() == null) {
            viewModel.onAcceptCall()
        } else {
            // Kalıcı reddedilmiş izinde sistem penceresi açılmaz, sonuç hemen "reddedildi" döner;
            // o zaman "İzin Gerekli" penceresi çıkar. İstek zaten sürüyorsa sonucu beklenir.
            acceptAfterGrant = true
            requestCallPermissions()
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B1120))) {
        when (val current = state) {
            is AgentCallState.Waiting -> if (isQueueJoined) {
                WaitingPanel(
                    queuePosition = current.queuePosition,
                    estimatedWaitTimeMinutes = current.estimatedWaitTimeMinutes
                )
                // İşaret dili bilen temsilci yok bildirimi yalnız kuyrukta beklerken çizilir.
                if (noSignLanguageAgent) {
                    NoSignLanguageAgentDialog(onConfirm = viewModel::onNoSignLanguageAgentConfirmed)
                }
            } else {
                // Kuyruk öncesi adım: tercih alınır, "Devam" ile kuyruğa girilir.
                PreCallPanel(
                    signLanguageRequested = signLanguageRequested,
                    onSignLanguageChanged = { viewModel.setSignLanguageRequested(it) },
                    onContinue = { viewModel.joinQueue() }
                )
            }

            is AgentCallState.IncomingCall -> IncomingCallPanel(onAccept = { acceptCall() })

            is AgentCallState.InCall -> InCallPanel(
                state = current,
                onToggleMic = { viewModel.toggleMic() },
                onSwitchCamera = { viewModel.switchCamera() },
                onSetAudioDevice = { viewModel.setAudioDevice(it) },
                isEndCallEnabled = isEndCallEnabled,
                onEndCall = { viewModel.endCall() }
            )

            is AgentCallState.ConnectionLost -> InfoPanel(
                title = "Bağlantı koptu",
                message = "İnternet bağlantınızı kontrol edip yeniden bağlanın.",
                primaryLabel = "Yeniden Bağlan",
                onPrimary = { viewModel.onReconnect() }
            )

            is AgentCallState.MissedCall -> InfoPanel(
                title = "Temsilci cevap vermedi",
                message = "Tekrar kuyruğa girebilir ya da bu adımdan çıkabilirsiniz.",
                primaryLabel = "Tekrar Dene",
                onPrimary = { viewModel.onRetryAfterMissedCall() },
                secondaryLabel = "Çık",
                onSecondary = onBack
            )
        }

        // Görüşme sırasında video tüm ekranı kapladığı için badge'i üstte ayrı katmanda tutuyoruz.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            CustomScreenBadge("PARTIAL OVERRIDE — AgentCallScreen")
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        )
    }

    // "İzin Gerekli" penceresi. Metinler SDK'nın dil dosyasından gelir; kendi strings.xml'inizdeki
    // aynı anahtarla değiştirilebilir.
    permissionAlertFor?.let { permission ->
        AlertDialog(
            // Dışarı dokunarak kapanmaz; iki düğmeden biri seçilir.
            onDismissRequest = {},
            title = { Text(stringResource(IdentifyR.string.permission_required_title)) },
            text = {
                Text(
                    stringResource(
                        if (permission == Manifest.permission.CAMERA) IdentifyR.string.camera_permission_denied
                        else IdentifyR.string.mic_permission_denied
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    permissionAlertFor = null
                    waitingForSettings = openAppSettings(context)
                    if (!waitingForSettings) permissionDeclined = true
                }) { Text(stringResource(IdentifyR.string.permission_go_to_settings)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    val next = nextMissingPermission(after = permission)
                    permissionAlertFor = next
                    permissionDeclined = next == null
                }) { Text(stringResource(IdentifyR.string.permission_cancel)) }
            }
        )
    }
}

/** Görüşmenin istediği izinler, pencerelerin gösterileceği sırayla. */
private val CALL_PERMISSIONS = listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)

/** Uygulamanın sistem ayarlarındaki sayfasını açar; açılamazsa `false` döner. */
private fun openAppSettings(context: Context): Boolean = try {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )
    true
} catch (_: ActivityNotFoundException) {
    false
}

@Composable
private fun WaitingPanel(queuePosition: Int, estimatedWaitTimeMinutes: Int) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = Color(0xFF60A5FA))
        Spacer(Modifier.height(24.dp))
        Text(
            "Temsilci bekleniyor",
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (queuePosition > 0) "Sıradaki yeriniz: $queuePosition" else "Sıraya alınıyorsunuz…",
            color = Color(0xFFCBD5E1),
            style = MaterialTheme.typography.bodyMedium
        )
        if (estimatedWaitTimeMinutes > 0) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Tahmini bekleme: ~$estimatedWaitTimeMinutes dk",
                color = Color(0xFF94A3B8),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun PreCallPanel(
    signLanguageRequested: Boolean,
    onSignLanguageChanged: (Boolean) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(IdentifyR.string.module_agent_call),
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(IdentifyR.string.wait_for_calling_desc),
            color = Color(0xFF94A3B8),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .toggleable(
                    value = signLanguageRequested,
                    role = Role.Checkbox,
                    onValueChange = onSignLanguageChanged
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = signLanguageRequested,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(0xFF60A5FA),
                    uncheckedColor = Color(0xFFCBD5E1),
                    checkmarkColor = Color.Black
                )
            )
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(IdentifyR.string.sign_checkbox_text),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF60A5FA))
        ) {
            Text(stringResource(IdentifyR.string.continue_text), color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * İşaret dili bilen temsilci yok bildirimi. Geri tuşu ve dışarı dokunuş kapatmaz; "Tamam" akışı
 * sonlandırır: SDK kapanır, uygulamaya `onIdentifyCancelled` gelir.
 */
@Composable
private fun NoSignLanguageAgentDialog(onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = { /* Kullanıcı "Tamam"a basmadan kapatamaz */ },
        text = { Text(stringResource(IdentifyR.string.call_no_sign_language_agent)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(IdentifyR.string.ok)) }
        }
    )
}

@Composable
private fun IncomingCallPanel(onAccept: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Temsilci arıyor",
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Görüşme kamera ve mikrofonla yapılır; kabul etmek için iki izin de gerekir.",
            color = Color(0xFF94A3B8),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onAccept,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
        ) {
            Text("Görüşmeyi Kabul Et", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InCallPanel(
    state: AgentCallState.InCall,
    onToggleMic: () -> Unit,
    onSwitchCamera: () -> Unit,
    onSetAudioDevice: (AudioDeviceType) -> Unit,
    isEndCallEnabled: Boolean,
    onEndCall: () -> Unit
) {
    // EglBase context ve ses cihazı listesi SDK'nın WebRtcManager'ından gelir.
    val webRtcManager = IdentifySdk.webRtcManager
    val eglContext = webRtcManager?.getEglBaseContext() ?: return
    val availableDevices by webRtcManager.availableAudioDevices.collectAsState()
    var showAudioDialog by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (state.remoteTrack != null) {
            VideoRenderer(
                videoTrack = state.remoteTrack,
                eglBaseContext = eglContext,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        }

        // Kendi görüntümüz (PIP) — ön kamerada aynalanır, arka kameraya geçilince aynalama kapanır.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
                .size(110.dp, 150.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(2.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .background(Color.DarkGray, RoundedCornerShape(12.dp))
        ) {
            VideoRenderer(
                videoTrack = state.localTrack,
                eglBaseContext = eglContext,
                modifier = Modifier.fillMaxSize(),
                isMirror = state.isFrontCamera,
                zOrderMediaOverlay = true
            )
        }

        // Flaş temsilci tarafından açılır; kullanıcıya yalnızca durum olarak gösteriyoruz.
        if (state.isFlashEnabled) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFACC15).copy(alpha = 0.9f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.FlashOn, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Flaş açık", color = Color.Black, style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CallControl(
                icon = if (state.isMicEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                description = "Mikrofon",
                background = if (state.isMicEnabled) Color.White.copy(alpha = 0.2f) else Color(0xFFDC2626),
                onClick = onToggleMic
            )
            CallControl(
                icon = Icons.Default.Cameraswitch,
                description = "Kamera değiştir",
                background = Color.White.copy(alpha = 0.2f),
                onClick = onSwitchCamera
            )
            CallControl(
                icon = Icons.Default.VolumeUp,
                description = "Ses cihazı",
                background = Color.White.copy(alpha = 0.2f),
                onClick = { showAudioDialog = true }
            )
            CallControl(
                icon = Icons.Default.CallEnd,
                description = "Görüşmeyi bitir",
                background = Color(0xFFDC2626),
                enabled = isEndCallEnabled,
                onClick = onEndCall
            )
        }

        if (showAudioDialog) {
            AlertDialog(
                onDismissRequest = { showAudioDialog = false },
                title = { Text("Ses Cihazı") },
                text = {
                    Column {
                        availableDevices.forEach { device ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetAudioDevice(device)
                                        showAudioDialog = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = state.currentAudioDevice == device.label,
                                    onClick = null
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(device.label)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAudioDialog = false }) { Text("Kapat") }
                }
            )
        }
    }
}

@Composable
private fun CallControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    background: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White)
    }
}

@Composable
private fun InfoPanel(
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            message,
            color = Color(0xFF94A3B8),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onPrimary,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF60A5FA))
        ) {
            Text(primaryLabel, color = Color.Black, fontWeight = FontWeight.Bold)
        }
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSecondary,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(secondaryLabel, color = Color.White)
            }
        }
    }
}
