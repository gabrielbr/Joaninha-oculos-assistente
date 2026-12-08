package com.fersaiyan.cyanbridge.simple

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
        SimpleHome(dashboard)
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

@Composable
private fun SimpleHome(dashboard: GlassesDashboardUiState) {
    val context = LocalContext.current
    val questions = remember(context) { GlassesQuestions.get(context) }
    val connected = dashboard.connectionLabel.startsWith("Connected")
    val status = SimpleTexts.status(connected, dashboard.batteryPercent)
    fun say(text: String) = questions.speaker.speak(text, languageTag = SimpleTexts.LANGUAGE, utteranceId = null)

    val actions = listOf(
        HomeAction(SimpleTexts.WHAT_IS_HERE, Icons.Filled.CameraAlt, Color(0xFFFFD54F)) {
            if (connected) questions.startImageQuestionFromUi() else say(SimpleTexts.GLASSES_OFF)
        },
        HomeAction(SimpleTexts.MEDICINES, Icons.Filled.Medication, Color(0xFF81D4FA)) { say(SimpleTexts.COMING_SOON) },
        HomeAction(SimpleTexts.BILLS, Icons.Filled.Receipt, Color(0xFFA5D6A7)) { say(SimpleTexts.COMING_SOON) },
        HomeAction(SimpleTexts.TALK_TO_GEMINI, Icons.Filled.Mic, Color(0xFFCE93D8)) { questions.external.launchPhoneAssistant() },
    )

    Surface(color = Color.Black, contentColor = Color.White, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusCard(status, connected) { say(status) }
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Unfolded Fold or tablet: a 2 x 2 grid. A phone: one column of four.
                val columns = if (maxWidth >= 600.dp) 2 else 1
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    actions.chunked(columns).forEach { row ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            row.forEach { action -> BigButton(action, Modifier.weight(1f)) }
                        }
                    }
                }
            }
            TextButton(
                onClick = { (context as? Activity)?.let(::askCaregiverPin) },
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
            ) { Text(SimpleTexts.FAMILY, color = Color(0xFFBDBDBD), fontSize = 18.sp) }
        }
    }
}

private class HomeAction(val label: String, val icon: ImageVector, val color: Color, val onClick: () -> Unit)

@Composable
private fun StatusCard(text: String, connected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (connected) Color(0xFF1B5E20) else Color(0xFFB71C1C),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp).semantics { heading() },
        )
    }
}

@Composable
private fun BigButton(action: HomeAction, modifier: Modifier) {
    Button(
        onClick = action.onClick,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = action.color, contentColor = Color.Black),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(action.icon, contentDescription = null, modifier = Modifier.size(56.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                text = action.label,
                fontSize = 30.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp),
            )
        }
    }
}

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
    const val WHAT_IS_HERE = "O que tem aqui?"
    const val MEDICINES = "Meus remédios"
    const val BILLS = "Contas"
    const val TALK_TO_GEMINI = "Falar com o Gemini"
    const val FAMILY = "Família"
    const val GLASSES_OFF = "Os óculos não estão conectados. Ligue os óculos e tente de novo."
    const val COMING_SOON = "Essa parte ainda está sendo preparada."
    const val PIN_CREATE_TITLE = "Criar PIN da família"
    const val PIN_CREATE_MESSAGE = "Escolha um PIN de 4 números ou mais. Ele abre as configurações."
    const val PIN_TITLE = "PIN da família"
    const val PIN_TOO_SHORT = "Use 4 números ou mais"
    const val PIN_WRONG = "PIN errado"
    const val SAVE = "Salvar"
    const val OPEN = "Abrir"
    const val CANCEL = "Cancelar"

    fun status(connected: Boolean, battery: Int?): String = when {
        !connected -> "Óculos desconectados"
        battery == null -> "Óculos conectados"
        battery <= 20 -> "Óculos conectados · bateria fraca, $battery%"
        else -> "Óculos conectados · bateria $battery%"
    }
}
