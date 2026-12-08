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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.fersaiyan.cyanbridge.simple.medicines.MedicineFlow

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
        JoaninhaTheme { SimpleHome(dashboard) }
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
    val online = rememberOnline(context)
    val status = SimpleTexts.status(connected, dashboard.batteryPercent, online)
    fun say(text: String) = questions.speaker.speak(text, languageTag = SimpleTexts.LANGUAGE, utteranceId = null)

    SpokenStatusChanges(connected, dashboard.batteryPercent, online, ::say)
    // Reminders survive app updates and clock changes; set them again whenever her home opens.
    LaunchedEffect(Unit) {
        com.fersaiyan.cyanbridge.simple.medicines.MedicineReminders.schedule(context)
        com.fersaiyan.cyanbridge.simple.bills.BillReminders.schedule(context)
    }
    val phase by JoaninhaActivity.phase.collectAsState()
    val progress by VoiceSteps.progress.collectAsState()
    val reminder = rememberPendingReminder(context)
    var dismissedReminder by rememberSaveable { mutableStateOf<String?>(null) }
    val hearAgain = rememberFreshAnswer()
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    /** Meus remédios and Contas need the glasses, the internet and the family's Gemini key. */
    fun medicineAction(run: (Context) -> Unit) {
        when {
            VoiceSteps.busy -> Unit
            !connected -> say(SimpleTexts.GLASSES_OFF)
            !online -> say(SimpleTexts.NO_INTERNET_TRY_LATER)
            !GeminiSetup.isConfigured(context) -> SimpleModeGate.sayNotReady(context)
            else -> run(context)
        }
    }

    val medicineActions = listOf(
        HomeAction(SimpleTexts.WHICH_MEDICINE, Icons.Filled.Medication, main = true, MaterialShapes.Pill.toShape()) {
            medicineAction(MedicineFlow::identifyBox)
        },
        HomeAction(SimpleTexts.READ_PRESCRIPTION, Icons.Filled.Description, main = false, MaterialShapes.Cookie9Sided.toShape()) {
            medicineAction(MedicineFlow::scanPrescription)
        },
        HomeAction(SimpleTexts.HEAR_MY_LIST, Icons.Filled.RecordVoiceOver, main = false, MaterialShapes.Clover4Leaf.toShape()) {
            if (!MedicineFlow.busy) MedicineFlow.sayList(context)
        },
        HomeAction(SimpleTexts.BACK, Icons.AutoMirrored.Filled.ArrowBack, main = false, MaterialShapes.Sunny.toShape()) {
            screen = Screen.HOME
        },
    )

    val billActions = listOf(
        HomeAction(SimpleTexts.READ_BILL, Icons.Filled.Receipt, main = true, MaterialShapes.Cookie6Sided.toShape()) {
            medicineAction(com.fersaiyan.cyanbridge.simple.bills.BillFlow::readBill)
        },
        HomeAction(SimpleTexts.HEAR_MY_BILLS, Icons.Filled.RecordVoiceOver, main = false, MaterialShapes.Clover4Leaf.toShape()) {
            if (!VoiceSteps.busy) com.fersaiyan.cyanbridge.simple.bills.BillFlow.sayList(context)
        },
        HomeAction(SimpleTexts.BACK, Icons.AutoMirrored.Filled.ArrowBack, main = false, MaterialShapes.Sunny.toShape()) {
            screen = Screen.HOME
        },
    )

    val homeActions = listOf(
        HomeAction(SimpleTexts.WHAT_IS_HERE, Icons.Filled.CameraAlt, main = true, MaterialShapes.Cookie9Sided.toShape()) {
            when {
                !connected -> say(SimpleTexts.GLASSES_OFF)
                !online -> say(SimpleTexts.NO_INTERNET_TRY_LATER)
                else -> {
                    JoaninhaActivity.thinking()
                    questions.startImageQuestionFromUi()
                }
            }
        },
        HomeAction(SimpleTexts.MEDICINES, Icons.Filled.Medication, main = false, MaterialShapes.Pill.toShape()) {
            screen = Screen.MEDICINES
            say(SimpleTexts.MEDICINES)
        },
        HomeAction(SimpleTexts.BILLS, Icons.Filled.Receipt, main = false, MaterialShapes.Cookie6Sided.toShape()) {
            screen = Screen.BILLS
            say(SimpleTexts.BILLS)
        },
        HomeAction(SimpleTexts.TALK_TO_GEMINI, Icons.Filled.Mic, main = false, MaterialShapes.Sunny.toShape()) {
            questions.external.launchPhoneAssistant()
        },
    )

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusCard(status, ok = connected && online) { say(status) }
            if (phase != JoaninhaActivity.Phase.IDLE) {
                // While Joaninha listens, thinks or speaks, the dots replace the buttons (brand device).
                // "Parar" shows for her own conversations and while an answer is read.
                val canStop = VoiceSteps.busy || phase == JoaninhaActivity.Phase.SPEAKING
                WaitingCard(
                    phase, Modifier.weight(1f).fillMaxWidth(), progress,
                    onStop = if (canStop) ({ VoiceSteps.stop(context) }) else null,
                )
            } else if (reminder != null && reminder.key != dismissedReminder) {
                // A reminder she has not answered is the one thing on her home until she does.
                Box(Modifier.weight(1f).fillMaxWidth()) { ReminderCard(
                    reminder,
                    onDone = {
                        dismissedReminder = reminder.key
                        PendingReminders.done(context, reminder)
                        say(if (reminder.kind == PendingReminders.Kind.MEDICINE) PendingReminders.SAY_TAKEN else PendingReminders.SAY_PAID)
                    },
                    onHearAgain = { say(reminder.text) },
                    onNotNow = { dismissedReminder = reminder.key },
                    modifier = Modifier.fillMaxWidth(),
                ) }
            } else BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val wideScreen = maxWidth >= 600.dp
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // For a few minutes after an answer: hear it again, no new photo or question.
                    if (hearAgain != null) {
                        CalmButton(PendingReminders.HEAR_AGAIN, Modifier.fillMaxWidth()) { questions.speaker.speakVision(hearAgain) }
                    }
                    // Unfolded Fold or tablet: a 2 x 2 grid. A phone or the Fold's cover screen: one column.
                    val columns = if (wideScreen) 2 else 1
                    val actions = when (screen) {
                        Screen.MEDICINES -> medicineActions
                        Screen.BILLS -> billActions
                        else -> homeActions
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Inside Meus remédios or Contas, the name of the place she is in.
                        if (screen != Screen.HOME) {
                            Text(
                                text = if (screen == Screen.MEDICINES) SimpleTexts.MEDICINES else SimpleTexts.BILLS,
                                style = MaterialTheme.typography.headlineMediumEmphasized.copy(fontSize = 28.sp, lineHeight = 34.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp).semantics { heading() },
                            )
                        }
                        actions.chunked(columns).forEach { row ->
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                row.forEach { action -> BigButton(action, Modifier.weight(1f), wide = columns == 1) }
                            }
                        }
                    }
                }
            }
            TextButton(
                onClick = { (context as? Activity)?.let(FamilyArea::open) },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.align(Alignment.End).heightIn(min = 56.dp),
            ) { Text(SimpleTexts.FAMILY, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 20.sp) }
        }
    }
}

/** A calm sand button for a second choice: never red, at least 72 dp tall. */
@Composable
private fun CalmButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 72.dp),
    ) { Text(label, style = MaterialTheme.typography.displaySmallEmphasized.copy(fontSize = 30.sp, lineHeight = 34.sp)) }
}

/** The last answer while it is fresh ([LastAnswer.KEEP_MS]); null once it is too old to repeat. */
@Composable
private fun rememberFreshAnswer(): String? {
    val last by LastAnswer.answer.collectAsState()
    var fresh by remember(last) { mutableStateOf(LastAnswer.fresh()) }
    LaunchedEffect(last) {
        val answer = last ?: return@LaunchedEffect
        val left = LastAnswer.KEEP_MS - (SystemClock.elapsedRealtime() - answer.at)
        if (left > 0) kotlinx.coroutines.delay(left)
        fresh = null
    }
    return fresh
}

/** Joaninha's own reminder notification still showing, checked every few seconds. */
@Composable
private fun rememberPendingReminder(context: Context): PendingReminders.Reminder? {
    var reminder by remember { mutableStateOf(PendingReminders.current(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            reminder = PendingReminders.current(context)
            kotlinx.coroutines.delay(2_000L)
        }
    }
    return reminder
}

/** The reminder, big: what it is, a red "Já tomei" or "Já paguei", and two calm choices. */
@Composable
private fun ReminderCard(
    reminder: PendingReminders.Reminder,
    onDone: () -> Unit,
    onHearAgain: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier,
) {
    val medicine = reminder.kind == PendingReminders.Kind.MEDICINE
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = reminder.text,
                style = MaterialTheme.typography.headlineMediumEmphasized.copy(fontSize = 28.sp, lineHeight = 36.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            val big = MaterialTheme.typography.displaySmallEmphasized.copy(fontSize = 30.sp, lineHeight = 34.sp)
            Button(
                onClick = onDone,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
            ) { Text(if (medicine) PendingReminders.TAKEN else PendingReminders.PAID, style = big) }
            CalmButton(PendingReminders.HEAR_AGAIN, Modifier.fillMaxWidth(), onHearAgain)
            CalmButton(PendingReminders.NOT_NOW, Modifier.fillMaxWidth(), onNotNow)
        }
    }
}

/** Which buttons her home shows; a String so it survives rotation and the Fold unfolding. */
private object Screen {
    const val HOME = "home"
    const val MEDICINES = "medicines"
    const val BILLS = "bills"
}

private class HomeAction(
    val label: String,
    val icon: ImageVector,
    /** The one red main action on the screen; the others are calm sand buttons. */
    val main: Boolean,
    val iconShape: Shape,
    val onClick: () -> Unit,
)

@Composable
private fun StatusCard(text: String, ok: Boolean, onClick: () -> Unit) {
    val extras = LocalJoaninhaExtras.current
    val container by animateColorAsState(
        targetValue = if (ok) MaterialTheme.colorScheme.surfaceContainerHigh else extras.attention,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "status",
    )
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = container,
        contentColor = if (ok) MaterialTheme.colorScheme.onSurface else extras.onAttention,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
        ) {
            // The dot repeats the words; colour never carries the status alone.
            if (ok) Box(Modifier.size(16.dp).clip(CircleShape).background(extras.ok))
            Text(
                text = text,
                style = MaterialTheme.typography.headlineMediumEmphasized.copy(fontSize = 26.sp, lineHeight = 32.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
        }
    }
}

/** A big expressive button: it morphs shape when pressed, with the icon in its own shape. */
@Composable
private fun BigButton(action: HomeAction, modifier: Modifier, wide: Boolean) {
    Button(
        onClick = action.onClick,
        // A pill in one column; in the 2 x 2 grid a pill turns into a circle, so a rounded rectangle.
        shapes = if (wide) ButtonDefaults.shapes()
            else ButtonDefaults.shapes(shape = MaterialTheme.shapes.extraLarge, pressedShape = MaterialTheme.shapes.large),
        colors = if (action.main) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = if (action.main) null else BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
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
        modifier = Modifier.size(72.dp).clip(action.iconShape).background(LocalContentColor.current.copy(alpha = 0.14f)),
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

/** Every word she sees or hears in simple mode. Plain Portuguese, no technical terms. */
internal object SimpleTexts {
    const val LANGUAGE = "pt-BR"
    const val LOW_BATTERY_PERCENT = 20

    const val WHAT_IS_HERE = "O que tem aqui?"
    const val MEDICINES = "Meus remédios"
    const val BILLS = "Contas"
    const val READ_BILL = "Ler uma conta"
    const val HEAR_MY_BILLS = "Ouvir minhas contas"
    const val TALK_TO_GEMINI = "Falar com o Gemini"
    const val FAMILY = "Família"

    const val WHICH_MEDICINE = "Que remédio é este?"
    const val READ_PRESCRIPTION = "Ler uma receita"
    const val HEAR_MY_LIST = "Ouvir minha lista"
    const val BACK = "Voltar"

    const val GLASSES_OFF = "Os óculos não estão conectados. Ligue os óculos e tente de novo."
    const val NO_INTERNET_TRY_LATER = "Estou sem internet agora. Tente de novo daqui a pouco."
    const val NEEDS_FAMILY = "Isso ainda não está pronto. Peça para alguém da família arrumar."
    const val COMING_SOON = "Isso ainda não está pronto. A família vai avisar quando estiver."
    const val SAY_CONNECTED = "Óculos conectados."
    const val SAY_DISCONNECTED = "Os óculos desligaram ou ficaram longe do telefone."
    const val SAY_LOW_BATTERY = "A bateria dos óculos está fraca. Coloque para carregar."
    const val SAY_OFFLINE = "Estou sem internet agora."
    const val SAY_ONLINE = "A internet voltou."

    const val WAIT_LISTENING = "Pode falar"
    const val WAIT_THINKING = "Um momento"
    const val WAIT_SPEAKING = "Respondendo"
    const val WAIT_DONE = "Pronto"

    const val VOICE_SAMPLE = "Assim está bom? Eu vou falar nesta velocidade."

    fun status(connected: Boolean, battery: Int?, online: Boolean): String = when {
        !connected -> "Óculos desconectados"
        !online -> "Sem internet"
        battery == null -> "Óculos conectados"
        battery <= LOW_BATTERY_PERCENT -> "Óculos conectados · bateria fraca, $battery%"
        else -> "Óculos conectados · bateria $battery%"
    }
}

/** For code outside simple mode: whether her simple home is what's on screen (family screens stay hidden). */
object SimpleModeGate {
    fun hidesFamilyScreens(context: Context): Boolean =
        AppPrefs.Simple.enabled[context] && !SimpleModeSession.unlocked

    /** Said instead of a setup screen when something only the family can fix is missing. */
    fun sayNotReady(context: Context) {
        GlassesQuestions.get(context).speaker.speak(SimpleTexts.NEEDS_FAMILY, languageTag = SimpleTexts.LANGUAGE, utteranceId = null)
    }
}

/**
 * Toast for screens and services that also run under her simple home. While simple mode is locked
 * the (English, technical) message only goes to the log: she hears what matters instead.
 */
object QuietToast {
    class Pending internal constructor(private val show: () -> Unit) {
        fun show() = show.invoke()
    }

    fun makeText(context: Context, text: CharSequence?, duration: Int): Pending = Pending {
        if (SimpleModeGate.hidesFamilyScreens(context)) android.util.Log.i("QuietToast", "Held back: $text")
        else android.widget.Toast.makeText(context, text, duration).show()
    }

    fun makeText(context: Context, resId: Int, duration: Int): Pending =
        makeText(context, context.getText(resId), duration)
}
