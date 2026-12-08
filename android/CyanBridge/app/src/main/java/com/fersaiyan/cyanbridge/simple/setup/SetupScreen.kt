package com.fersaiyan.cyanbridge.simple.setup

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fersaiyan.cyanbridge.R
import com.fersaiyan.cyanbridge.shared.ui.onboarding.VoiceEnrollmentPhase
import com.fersaiyan.cyanbridge.shared.ui.onboarding.VoiceEnrollmentMessage
import com.fersaiyan.cyanbridge.shared.ui.onboarding.VoiceEnrollmentUiState
import com.fersaiyan.cyanbridge.simple.GeminiSetup
import com.fersaiyan.cyanbridge.simple.JoaninhaTheme
import com.fersaiyan.cyanbridge.simple.LocalJoaninhaExtras
import com.fersaiyan.cyanbridge.ui.voiceprofile.VoiceEnrollmentViewModel

internal interface SetupActions {
    fun next()
    fun back()
    fun findGlasses()
    fun setSpeed(rate: Float)
    fun playSample()
    fun allowMicrophone()
    fun allowNotifications()
    fun allowExactAlarms()
    fun allowBattery()
    fun saveKey(key: String)
    fun findOnServer(address: String, key: String)
    fun saveServer(base: String, key: String, model: String)
    fun savePin(pin: String): Boolean
    fun allowMicrophoneForVoice()
    fun record()
    fun cancelRecording()
    fun selectPhrase(index: Int)
    fun handOver()
}

internal sealed interface KeyCheck {
    data object Idle : KeyCheck
    data object Checking : KeyCheck
    data class Ready(val model: String) : KeyCheck
    data object BadKey : KeyCheck
    data object Offline : KeyCheck
    data object Failed : KeyCheck
}

/** Another OpenAI-compatible server: asking it for its list, then the one the family picked. */
internal sealed interface ServerCheck {
    data object Idle : ServerCheck
    data object Checking : ServerCheck
    data class Listed(val base: String, val ids: List<String>) : ServerCheck
    data object NeedsKey : ServerCheck
    data object Unreachable : ServerCheck
    data object BadAddress : ServerCheck
    data object Failed : ServerCheck
    data object Empty : ServerCheck
}

internal data class SetupState(
    val bluetooth: Boolean = false,
    val microphone: Boolean = false,
    val notifications: Boolean = false,
    val exactAlarms: Boolean = false,
    val battery: Boolean = false,
    val geminiReady: Boolean = false,
    val pinSet: Boolean = false,
    val speechRate: Float = 0.85f,
    val herVoice: Boolean = false,
    val keyCheck: KeyCheck = KeyCheck.Idle,
    /** False while questions go to another server instead of Gemini. */
    val usesGemini: Boolean = true,
    /** What the other server answers with, when [usesGemini] is false. */
    val serverModel: String = "",
    val serverCheck: ServerCheck = ServerCheck.Idle,
) {
    val remindersReady get() = microphone && notifications && exactAlarms && battery

    companion object {
        const val STEPS = 8
        const val VOICE_STEP = 6
    }
}

@Composable
internal fun SetupScreen(step: Int, state: SetupState, enrollment: VoiceEnrollmentViewModel, actions: SetupActions) {
    JoaninhaTheme {
        if (step == SetupState.VOICE_STEP) {
            // Her voice profile, in the same frame as every other step (the recording is shared).
            val voice by enrollment.state.collectAsState()
            HerVoice(voice, actions)
            return@JoaninhaTheme
        }
        val voiceDone = state.herVoice || enrollment.state.collectAsState().value.phase == VoiceEnrollmentPhase.DONE
        when (step) {
            0 -> Welcome(actions)
            1 -> Glasses(state, actions)
            2 -> Voice(state, actions)
            3 -> Permissions(state, actions)
            4 -> GeminiKey(state, actions)
            5 -> Pin(state, actions)
            else -> HandOver(state, voiceDone, actions)
        }
    }
}

// ---- Steps ------------------------------------------------------------------------------------

@Composable
private fun Welcome(actions: SetupActions) = StepFrame(
    step = 0,
    title = SetupTexts.WELCOME_TITLE,
    body = SetupTexts.WELCOME_BODY,
    main = SetupTexts.START to actions::next,
) {
    Image(
        painter = painterResource(R.drawable.ic_launcher_joaninha_foreground),
        contentDescription = null,
        modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally),
    )
}

@Composable
private fun Glasses(state: SetupState, actions: SetupActions) {
    var searched by rememberSaveable { mutableStateOf(false) }
    val find = { searched = true; actions.findGlasses() }
    StepFrame(
        step = 1,
        title = SetupTexts.GLASSES_TITLE,
        body = SetupTexts.GLASSES_BODY,
        main = if (searched) SetupTexts.CONTINUE to actions::next else SetupTexts.FIND_GLASSES to find,
        other = if (searched) SetupTexts.FIND_AGAIN to find else SetupTexts.LATER to actions::next,
        onBack = actions::back,
    ) {
        StatusRow(SetupTexts.BLUETOOTH, SetupTexts.BLUETOOTH_WHY, done = state.bluetooth)
    }
}

@Composable
private fun Voice(state: SetupState, actions: SetupActions) = StepFrame(
    step = 2,
    title = SetupTexts.VOICE_TITLE,
    body = SetupTexts.VOICE_BODY,
    main = SetupTexts.CONTINUE to actions::next,
    other = SetupTexts.HEAR_AGAIN to actions::playSample,
    onBack = actions::back,
) {
    val selected = SetupTexts.SPEEDS.indices.minBy { kotlin.math.abs(SetupTexts.SPEEDS[it].second - state.speechRate) }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SetupTexts.SPEEDS.forEachIndexed { index, (label, rate) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp)
                    .selectable(selected = index == selected, role = Role.RadioButton) { actions.setSpeed(rate) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = index == selected, onClick = null)
                Spacer(Modifier.size(12.dp))
                Text(label, fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun Permissions(state: SetupState, actions: SetupActions) = StepFrame(
    step = 3,
    title = SetupTexts.PERMISSIONS_TITLE,
    body = SetupTexts.PERMISSIONS_BODY,
    main = SetupTexts.CONTINUE to actions::next,
    onBack = actions::back,
) {
    PermissionRow(SetupTexts.MICROPHONE, SetupTexts.MICROPHONE_WHY, state.microphone, actions::allowMicrophone)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PermissionRow(SetupTexts.NOTIFICATIONS, SetupTexts.NOTIFICATIONS_WHY, state.notifications, actions::allowNotifications)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PermissionRow(SetupTexts.ALARMS, SetupTexts.ALARMS_WHY, state.exactAlarms, actions::allowExactAlarms)
    }
    PermissionRow(SetupTexts.BATTERY, SetupTexts.BATTERY_WHY, state.battery, actions::allowBattery)
}

@Composable
private fun GeminiKey(state: SetupState, actions: SetupActions) {
    // Gemini is the default; another server is for testing without paying for Gemini.
    var gemini by rememberSaveable { mutableStateOf(!(state.geminiReady && !state.usesGemini)) }
    if (gemini) GeminiChoice(state, actions, onServer = { gemini = false })
    else ServerChoice(state, actions, onGemini = { gemini = true })
}

/** Gemini or another server: two radio rows at the top of the step. */
@Composable
private fun AiChoice(gemini: Boolean, onGemini: () -> Unit, onServer: () -> Unit) {
    Column(Modifier.selectableGroup()) {
        listOf(SetupTexts.AI_GEMINI to true, SetupTexts.AI_SERVER to false).forEach { (label, isGemini) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp)
                    .selectable(selected = gemini == isGemini, role = Role.RadioButton) { if (isGemini) onGemini() else onServer() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = gemini == isGemini, onClick = null)
                Spacer(Modifier.size(12.dp))
                Text(label, fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun GeminiChoice(state: SetupState, actions: SetupActions, onServer: () -> Unit) {
    var key by rememberSaveable { mutableStateOf("") }
    val checking = state.keyCheck == KeyCheck.Checking
    val saved = state.geminiReady && state.usesGemini
    val ready = saved && key.isBlank()
    StepFrame(
        step = 4,
        title = SetupTexts.KEY_TITLE,
        body = SetupTexts.KEY_BODY,
        main = when {
            ready -> SetupTexts.CONTINUE to actions::next
            else -> SetupTexts.CHECK_KEY to { if (!checking) actions.saveKey(key) }
        },
        other = if (ready) null else SetupTexts.LATER to actions::next,
        onBack = actions::back,
    ) {
        AiChoice(gemini = true, onGemini = {}, onServer = onServer)
        if (saved) StatusRow(SetupTexts.KEY_READY_LABEL, SetupTexts.KEY_READY_WHY, done = true)
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text(if (saved) SetupTexts.KEY_CHANGE_LABEL else SetupTexts.KEY_LABEL) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp),
            modifier = Modifier.fillMaxWidth(),
        )
        val message = when (val check = state.keyCheck) {
            KeyCheck.Idle -> null
            KeyCheck.Checking -> SetupTexts.KEY_CHECKING
            is KeyCheck.Ready -> SetupTexts.keyReady(check.model)
            KeyCheck.BadKey -> SetupTexts.KEY_BAD
            KeyCheck.Offline -> SetupTexts.KEY_OFFLINE
            KeyCheck.Failed -> SetupTexts.KEY_FAILED
        }
        if (message != null) {
            Text(message, fontSize = 20.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        // A key that just worked is cleared from the field, so the step shows it as saved.
        androidx.compose.runtime.LaunchedEffect(state.keyCheck) { if (state.keyCheck is KeyCheck.Ready) key = "" }
    }
}

/**
 * Another OpenAI-compatible server: address and an optional key, "Procurar no servidor" lists what it can
 * answer with, the family picks one and "Usar este" saves it. A saved server shows as done with Continuar.
 */
@Composable
private fun ServerChoice(state: SetupState, actions: SetupActions, onGemini: () -> Unit) {
    var address by rememberSaveable { mutableStateOf("") }
    var key by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf("") }
    val check = state.serverCheck
    val listed = check as? ServerCheck.Listed
    val saved = state.geminiReady && !state.usesGemini
    val ready = saved && listed == null && address.isBlank()
    // Defaults over questions: one that reads photos is picked already; the family can change it.
    val choice = listed?.let { picked.takeIf(it.ids::contains) ?: GeminiSetup.suggestModel(it.ids) }
    StepFrame(
        step = 4,
        title = SetupTexts.KEY_TITLE,
        body = SetupTexts.SERVER_BODY,
        main = when {
            ready -> SetupTexts.CONTINUE to actions::next
            listed != null && choice != null -> SetupTexts.USE_THIS to { actions.saveServer(listed.base, key, choice) }
            else -> SetupTexts.FIND_ON_SERVER to { if (check != ServerCheck.Checking) actions.findOnServer(address, key) }
        },
        other = if (ready) null else SetupTexts.LATER to actions::next,
        onBack = actions::back,
    ) {
        AiChoice(gemini = false, onGemini = onGemini, onServer = {})
        if (saved && listed == null) StatusRow(SetupTexts.SERVER_READY_LABEL, SetupTexts.serverReady(state.serverModel), done = true)
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text(SetupTexts.SERVER_ADDRESS_LABEL) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text(SetupTexts.SERVER_KEY_LABEL) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp),
            modifier = Modifier.fillMaxWidth(),
        )
        val message = when (check) {
            ServerCheck.Idle, is ServerCheck.Listed -> null
            ServerCheck.Checking -> SetupTexts.SERVER_CHECKING
            ServerCheck.NeedsKey -> SetupTexts.SERVER_NEEDS_KEY
            ServerCheck.Unreachable -> SetupTexts.SERVER_UNREACHABLE
            ServerCheck.BadAddress -> SetupTexts.SERVER_BAD_ADDRESS
            ServerCheck.Failed -> SetupTexts.SERVER_FAILED
            ServerCheck.Empty -> SetupTexts.SERVER_EMPTY
        }
        if (message != null) {
            Text(message, fontSize = 20.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        if (listed != null) {
            Text(SetupTexts.SERVER_PICK, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.selectableGroup()) {
                listed.ids.forEach { id ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .selectable(selected = id == choice, role = Role.RadioButton) { picked = id },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = id == choice, onClick = null)
                        Spacer(Modifier.size(12.dp))
                        Text(id, fontSize = 20.sp)
                    }
                }
            }
        }
        // Once saved, the fields clear so the step shows the server as done.
        androidx.compose.runtime.LaunchedEffect(state.serverModel, state.usesGemini) {
            if (saved && listed == null) { address = ""; key = ""; picked = "" }
        }
    }
}

@Composable
private fun Pin(state: SetupState, actions: SetupActions) {
    var pin by rememberSaveable { mutableStateOf("") }
    var changing by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf(false) }
    val showField = !state.pinSet || changing
    StepFrame(
        step = 5,
        title = SetupTexts.PIN_TITLE,
        body = SetupTexts.PIN_BODY,
        main = if (showField) SetupTexts.SAVE_PIN to {
            error = !actions.savePin(pin)
            if (!error) { pin = ""; changing = false }
        } else SetupTexts.CONTINUE to actions::next,
        other = when {
            !state.pinSet -> SetupTexts.LATER to actions::next
            changing -> SetupTexts.CANCEL to { changing = false; pin = ""; error = false }
            else -> SetupTexts.CHANGE_PIN to { changing = true }
        },
        onBack = actions::back,
    ) {
        if (state.pinSet && !changing) StatusRow(SetupTexts.PIN_READY, SetupTexts.PIN_READY_WHY, done = true)
        if (showField) {
            OutlinedTextField(
                value = pin,
                onValueChange = { value -> pin = value.filter(Char::isDigit).take(8); error = false },
                label = { Text(SetupTexts.PIN_LABEL) },
                singleLine = true,
                isError = error,
                supportingText = if (error) ({ Text(SetupTexts.PIN_TOO_SHORT, fontSize = 18.sp) }) else null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 24.sp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Step 7: the family helps her say three short phrases. One red action that changes with the
 * moment (allow the microphone, record, stop), "Pular por agora" beside it, and the result in words.
 */
@Composable
private fun HerVoice(voice: VoiceEnrollmentUiState, actions: SetupActions) {
    val done = voice.phase == VoiceEnrollmentPhase.DONE
    val listening = voice.phase == VoiceEnrollmentPhase.LISTENING
    val main = when {
        done -> SetupTexts.CONTINUE to actions::next
        listening -> SetupTexts.VOICE_STOP to actions::cancelRecording
        voice.phase == VoiceEnrollmentPhase.CHECKING -> SetupTexts.VOICE_CHECKING to {}
        !voice.micGranted -> SetupTexts.VOICE_ALLOW_MIC to actions::allowMicrophoneForVoice
        !voice.consentGiven -> SetupTexts.VOICE_AGREE_RECORD to actions::record
        else -> SetupTexts.VOICE_RECORD to actions::record
    }
    StepFrame(
        step = SetupState.VOICE_STEP,
        title = SetupTexts.HER_VOICE,
        body = SetupTexts.HER_VOICE_BODY,
        main = main,
        other = if (done || listening) null else SetupTexts.VOICE_SKIP to actions::next,
        onBack = actions::back,
    ) {
        if (!done) {
            val phrases = SetupTexts.VOICE_PHRASES
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(SetupTexts.phraseOf(voice.currentIndex + 1, voice.phraseCount), fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "“" + phrases[voice.currentIndex.coerceIn(phrases.indices)] + "”",
                        fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            repeat(voice.phraseCount) { index ->
                if (index in voice.completed) StatusRow(SetupTexts.phraseOf(index + 1, voice.phraseCount), SetupTexts.READY, true)
            }
        }
        voice.message?.let { message ->
            Text(
                voiceMessage(message),
                fontSize = 20.sp, lineHeight = 28.sp,
                fontWeight = if (message.isError) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (done && voice.message == null) Text(SetupTexts.HER_VOICE_DONE, fontSize = 20.sp)
        if (!done) Text(SetupTexts.HER_VOICE_PRIVACY, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun voiceMessage(message: VoiceEnrollmentMessage): String = when (message) {
    VoiceEnrollmentMessage.NO_SPEECH -> SetupTexts.VOICE_NO_SPEECH
    VoiceEnrollmentMessage.TOO_SHORT -> SetupTexts.VOICE_TOO_SHORT
    VoiceEnrollmentMessage.CLIPPED -> SetupTexts.VOICE_CLIPPED
    VoiceEnrollmentMessage.INCONSISTENT -> SetupTexts.VOICE_INCONSISTENT
    VoiceEnrollmentMessage.ERROR -> SetupTexts.VOICE_DIDNT_RECORD
    VoiceEnrollmentMessage.DONE_READY -> SetupTexts.HER_VOICE_DONE
    VoiceEnrollmentMessage.DONE_MODEL_PENDING -> SetupTexts.HER_VOICE_PENDING
}

@Composable
private fun HandOver(state: SetupState, voiceDone: Boolean, actions: SetupActions) = StepFrame(
    step = 7,
    title = SetupTexts.HAND_OVER_TITLE,
    body = SetupTexts.HAND_OVER_BODY,
    main = SetupTexts.HAND_OVER to actions::handOver,
    onBack = actions::back,
) {
    StatusRow(SetupTexts.BLUETOOTH, if (state.bluetooth) SetupTexts.READY else SetupTexts.MISSING_GLASSES, state.bluetooth)
    StatusRow(SetupTexts.PERMISSIONS_TITLE, if (state.remindersReady) SetupTexts.READY else SetupTexts.MISSING_REMINDERS, state.remindersReady)
    StatusRow(
        SetupTexts.KEY_TITLE,
        when {
            !state.geminiReady -> SetupTexts.MISSING_KEY
            state.usesGemini -> SetupTexts.READY
            else -> SetupTexts.serverReady(state.serverModel)
        },
        state.geminiReady,
    )
    StatusRow(SetupTexts.PIN_TITLE, if (state.pinSet) SetupTexts.READY else SetupTexts.MISSING_PIN, state.pinSet)
    StatusRow(SetupTexts.HER_VOICE, if (voiceDone) SetupTexts.VOICE_READY else SetupTexts.MISSING_VOICE, voiceDone)
}

// ---- Building blocks --------------------------------------------------------------------------

/** One step: progress, title, body, content, then one red main action and an optional calm one. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StepFrame(
    step: Int,
    title: String,
    body: String,
    main: Pair<String, () -> Unit>,
    other: Pair<String, () -> Unit>? = null,
    onBack: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            // The same height on every step, Voltar or not, so the bar and title don't jump.
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 56.dp)) {
                Text(SetupTexts.stepOf(step + 1, SetupState.STEPS), fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                if (onBack != null) {
                    // Plain text colour: red belongs to the one main action at the bottom.
                    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 56.dp)) {
                        Text(SetupTexts.BACK, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            LinearProgressIndicator(
                progress = { (step + 1f) / SetupState.STEPS },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(body, fontSize = 20.sp, lineHeight = 28.sp)
                content()
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = main.second,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) { Text(main.first, fontSize = 22.sp, fontWeight = FontWeight.SemiBold) }
            if (other != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = other.second,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(other.first, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface) }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, why: String, done: Boolean) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Icon(
            if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) LocalJoaninhaExtras.current.ok else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp).padding(top = 2.dp),
        )
        Spacer(Modifier.size(12.dp))
        Column {
            Text(label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(why, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionRow(label: String, why: String, done: Boolean, allow: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusRow(label, if (done) SetupTexts.ALLOWED else why, done)
        if (!done) {
            OutlinedButton(
                onClick = allow,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.padding(start = 40.dp).heightIn(min = 56.dp),
            ) { Text(SetupTexts.ALLOW, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface) }
        }
    }
}
