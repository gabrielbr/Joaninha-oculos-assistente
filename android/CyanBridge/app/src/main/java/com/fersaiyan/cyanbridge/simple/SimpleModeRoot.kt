@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.fersaiyan.cyanbridge.simple

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fersaiyan.cyanbridge.ai.questions.GlassesQuestions
import com.fersaiyan.cyanbridge.shared.glasses.GlassesDashboardUiState
import com.fersaiyan.cyanbridge.shared.prefs.AppPrefs
import com.fersaiyan.cyanbridge.shared.prefs.get
import com.fersaiyan.cyanbridge.shared.prefs.set
import com.fersaiyan.cyanbridge.shared.ui.theme.CyanBridgeExpressiveTheme
import com.fersaiyan.cyanbridge.ui.dialog.ExpressiveDialogs

/**
 * Joaninha's root: the simple home while simple mode is on, otherwise (or after the family PIN)
 * the full app's glasses screen, [full].
 *
 * It renders inside MainActivity's glasses root on purpose: that root is what creates the glasses
 * host (BLE notify listener, question host, speech), so the AI button keeps working here.
 */
@Composable
fun SimpleModeRoot(dashboard: GlassesDashboardUiState, full: @Composable () -> Unit) {
    val context = LocalContext.current
    if (!AppPrefs.Simple.enabled[context] || SimpleModeSession.unlocked) {
        // Back from the full app's home returns her to the simple home.
        BackHandler(enabled = AppPrefs.Simple.enabled[context]) { SimpleModeSession.lock() }
        full()
    } else {
        CyanBridgeExpressiveTheme(colorScheme = JoaninhaColors) { SimpleHome(dashboard) }
    }
    RelockAfterAWhile()
}

/** The family unlock lasts until back is pressed or the app has been away for [RELOCK_AFTER_MS]. */
internal object SimpleModeSession {
    var unlocked by mutableStateOf(false)
        private set
    private var stoppedAt = 0L

    fun unlock() { unlocked = true }
    fun lock() { unlocked = false }
    fun onStop() { stoppedAt = SystemClock.elapsedRealtime() }
    fun onStart() {
        if (unlocked && stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > RELOCK_AFTER_MS) lock()
    }

    const val RELOCK_AFTER_MS = 10 * 60 * 1000L
}

@Composable
private fun RelockAfterAWhile() {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> SimpleModeSession.onStop()
                Lifecycle.Event.ON_START -> SimpleModeSession.onStart()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

/**
 * High-contrast dark scheme for low vision: near-black background, white text, and bright button
 * colours with black text (all well above 7:1). Red and black, like a ladybug (joaninha).
 */
private val JoaninhaColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF8A80),
    onPrimary = Color.Black,
    background = Color(0xFF0B0B0B),
    onBackground = Color.White,
    surface = Color(0xFF0B0B0B),
    onSurface = Color.White,
    surfaceContainerHigh = Color(0xFF222222),
    onSurfaceVariant = Color(0xFFE0E0E0),
    error = Color(0xFFFF8A80),
)

private val StatusOk = Color(0xFF00C853)
private val StatusProblem = Color(0xFFFF5252)

@Composable
private fun SimpleHome(dashboard: GlassesDashboardUiState) {
    val context = LocalContext.current
    val questions = remember(context) { GlassesQuestions.get(context) }
    val connected = dashboard.connectionLabel.startsWith("Connected")
    val online = rememberOnline(context)
    val status = SimpleTexts.status(connected, dashboard.batteryPercent, online)
    fun say(text: String) = questions.speaker.speak(text, languageTag = SimpleTexts.LANGUAGE, utteranceId = null)

    SpokenStatusChanges(connected, dashboard.batteryPercent, online, ::say)

    val actions = listOf(
        HomeAction(SimpleTexts.WHAT_IS_HERE, Icons.Filled.CameraAlt, Color(0xFFFFD54F), MaterialShapes.Cookie9Sided.toShape()) {
            when {
                !connected -> say(SimpleTexts.GLASSES_OFF)
                !online -> say(SimpleTexts.NO_INTERNET_TRY_LATER)
                else -> questions.startImageQuestionFromUi()
            }
        },
        HomeAction(SimpleTexts.MEDICINES, Icons.Filled.Medication, Color(0xFF80D8FF), MaterialShapes.Pill.toShape()) {
            say(SimpleTexts.COMING_SOON)
        },
        HomeAction(SimpleTexts.BILLS, Icons.Filled.Receipt, Color(0xFFB9F6CA), MaterialShapes.Clover4Leaf.toShape()) {
            say(SimpleTexts.COMING_SOON)
        },
        HomeAction(SimpleTexts.TALK_TO_GEMINI, Icons.Filled.Mic, Color(0xFFEA80FC), MaterialShapes.Sunny.toShape()) {
            questions.external.launchPhoneAssistant()
        },
    )

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusCard(status, ok = connected && online) { say(status) }
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Unfolded Fold or tablet: a 2 x 2 grid. A phone or the Fold's cover screen: one column.
                val columns = if (maxWidth >= 600.dp) 2 else 1
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    actions.chunked(columns).forEach { row ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            row.forEach { action -> BigButton(action, Modifier.weight(1f), wide = columns == 1) }
                        }
                    }
                }
            }
            TextButton(
                onClick = { (context as? Activity)?.let(::askCaregiverPin) },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.align(Alignment.End).heightIn(min = 56.dp),
            ) { Text(SimpleTexts.FAMILY, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 20.sp) }
        }
    }
}

private class HomeAction(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val iconShape: Shape,
    val onClick: () -> Unit,
)

@Composable
private fun StatusCard(text: String, ok: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(
        targetValue = if (ok) StatusOk else StatusProblem,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "status",
    )
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = color,
        contentColor = Color.Black,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.headlineMediumEmphasized.copy(fontSize = 26.sp, lineHeight = 32.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp).semantics { heading() },
        )
    }
}

/** A big expressive button: it morphs shape when pressed, with the icon in its own shape. */
@Composable
private fun BigButton(action: HomeAction, modifier: Modifier, wide: Boolean) {
    Button(
        onClick = action.onClick,
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(containerColor = action.color, contentColor = Color.Black),
        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.LargeContainerHeight),
        modifier = modifier.fillMaxSize(),
    ) {
        val label: @Composable () -> Unit = {
            Text(
                text = action.label,
                style = MaterialTheme.typography.displaySmallEmphasized.copy(fontSize = 30.sp, lineHeight = 34.sp),
                textAlign = if (wide) TextAlign.Start else TextAlign.Center,
            )
        }
        if (wide) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                ShapedIcon(action)
                Box(Modifier.weight(1f)) { label() }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ShapedIcon(action)
                label()
            }
        }
    }
}

@Composable
private fun ShapedIcon(action: HomeAction) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(72.dp).clip(action.iconShape).background(Color.Black.copy(alpha = 0.14f)),
    ) {
        Icon(action.icon, contentDescription = null, modifier = Modifier.size(44.dp))
    }
}

/**
 * Fixed spoken phrases when something changes while she has the app open: glasses connected or
 * lost, battery low, internet lost or back. The first value seen is not announced.
 */
@Composable
private fun SpokenStatusChanges(connected: Boolean, battery: Int?, online: Boolean, say: (String) -> Unit) {
    val speak by rememberUpdatedState(say)
    val last = remember { LastStatus() }
    LaunchedEffect(connected) {
        if (last.connected != null && last.connected != connected) {
            speak(if (connected) SimpleTexts.SAY_CONNECTED else SimpleTexts.SAY_DISCONNECTED)
        }
        last.connected = connected
    }
    LaunchedEffect(online) {
        if (last.online != null && last.online != online) {
            speak(if (online) SimpleTexts.SAY_ONLINE else SimpleTexts.SAY_OFFLINE)
        }
        last.online = online
    }
    LaunchedEffect(battery != null && battery <= SimpleTexts.LOW_BATTERY_PERCENT) {
        val low = battery != null && battery <= SimpleTexts.LOW_BATTERY_PERCENT
        if (low && !last.lowBatteryAnnounced) speak(SimpleTexts.SAY_LOW_BATTERY)
        last.lowBatteryAnnounced = low
    }
}

private class LastStatus {
    var connected: Boolean? = null
    var online: Boolean? = null
    var lowBatteryAnnounced = false
}

/** Whether the phone has a validated internet connection, updated live. */
@Composable
private fun rememberOnline(context: Context): Boolean {
    val manager = remember(context) { context.getSystemService(ConnectivityManager::class.java) }
    var online by remember { mutableStateOf(manager.isOnlineNow()) }
    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = manager.isOnlineNow() }
            override fun onLost(network: Network) { online = manager.isOnlineNow() }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { online = manager.isOnlineNow() }
        }
        manager.registerDefaultNetworkCallback(callback)
        onDispose { manager.unregisterNetworkCallback(callback) }
    }
    return online
}

private fun ConnectivityManager.isOnlineNow(): Boolean =
    getNetworkCapabilities(activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

/** The family PIN: created on first use, then asked before the full app opens. */
private fun askCaregiverPin(activity: Activity) {
    val saved = AppPrefs.Simple.caregiverPin[activity]
    if (saved.isEmpty()) {
        ExpressiveDialogs.textInput(
            activity = activity,
            title = SimpleTexts.PIN_CREATE_TITLE,
            message = SimpleTexts.PIN_CREATE_MESSAGE,
            confirmLabel = SimpleTexts.SAVE,
            keyboardType = KeyboardType.NumberPassword,
            dismiss = ExpressiveDialogs.Action(SimpleTexts.CANCEL),
            onConfirm = { pin ->
                if (pin.length < 4 || !pin.all(Char::isDigit)) return@textInput SimpleTexts.PIN_TOO_SHORT
                AppPrefs.Simple.caregiverPin[activity] = pin
                SimpleModeSession.unlock()
                null
            },
        )
    } else {
        ExpressiveDialogs.textInput(
            activity = activity,
            title = SimpleTexts.PIN_TITLE,
            confirmLabel = SimpleTexts.OPEN,
            keyboardType = KeyboardType.NumberPassword,
            dismiss = ExpressiveDialogs.Action(SimpleTexts.CANCEL),
            onConfirm = { pin ->
                if (pin != saved) return@textInput SimpleTexts.PIN_WRONG
                SimpleModeSession.unlock()
                null
            },
        )
    }
}

/** Every word she sees or hears in simple mode. Plain Portuguese, no technical terms. */
internal object SimpleTexts {
    const val LANGUAGE = "pt-BR"
    const val LOW_BATTERY_PERCENT = 20

    const val WHAT_IS_HERE = "O que tem aqui?"
    const val MEDICINES = "Meus remédios"
    const val BILLS = "Contas"
    const val TALK_TO_GEMINI = "Falar com o Gemini"
    const val FAMILY = "Família"

    const val GLASSES_OFF = "Os óculos não estão conectados. Ligue os óculos e tente de novo."
    const val NO_INTERNET_TRY_LATER = "Estou sem internet agora. Tente de novo daqui a pouco."
    const val COMING_SOON = "Essa parte ainda está sendo preparada."
    const val SAY_CONNECTED = "Óculos conectados."
    const val SAY_DISCONNECTED = "Os óculos desconectaram."
    const val SAY_LOW_BATTERY = "A bateria dos óculos está fraca. Coloque para carregar."
    const val SAY_OFFLINE = "Estou sem internet agora."
    const val SAY_ONLINE = "A internet voltou."

    const val PIN_CREATE_TITLE = "Criar PIN da família"
    const val PIN_CREATE_MESSAGE = "Escolha um PIN de 4 números ou mais. Ele abre as configurações."
    const val PIN_TITLE = "PIN da família"
    const val PIN_TOO_SHORT = "Use 4 números ou mais"
    const val PIN_WRONG = "PIN errado"
    const val SAVE = "Salvar"
    const val OPEN = "Abrir"
    const val CANCEL = "Cancelar"

    fun status(connected: Boolean, battery: Int?, online: Boolean): String = when {
        !connected -> "Óculos desconectados"
        !online -> "Sem internet"
        battery == null -> "Óculos conectados"
        battery <= LOW_BATTERY_PERCENT -> "Óculos conectados · bateria fraca, $battery%"
        else -> "Óculos conectados · bateria $battery%"
    }
}
