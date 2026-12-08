package com.fersaiyan.cyanbridge.simple.setup

import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.OnBackPressedCallback
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.fersaiyan.cyanbridge.MainActivity
import com.fersaiyan.cyanbridge.ai.questions.GlassesQuestions
import com.fersaiyan.cyanbridge.ai.speaker.VoiceProfile
import com.fersaiyan.cyanbridge.shared.prefs.AppPrefs
import com.fersaiyan.cyanbridge.shared.prefs.get
import com.fersaiyan.cyanbridge.shared.prefs.set
import com.fersaiyan.cyanbridge.simple.GeminiSetup
import com.fersaiyan.cyanbridge.simple.SimpleTexts
import com.fersaiyan.cyanbridge.ui.WelcomeDestination
import com.fersaiyan.cyanbridge.ui.hasBluetooth
import com.fersaiyan.cyanbridge.ui.hasNotificationPermission
import com.fersaiyan.cyanbridge.ui.nav.AppRoute
import com.fersaiyan.cyanbridge.ui.nav.NavScreen
import com.fersaiyan.cyanbridge.ui.nav.viewModels
import com.fersaiyan.cyanbridge.ui.requestBluetoothPermission
import com.fersaiyan.cyanbridge.ui.voiceprofile.VoiceEnrollmentViewModel
import com.hjq.permissions.OnPermissionCallback
import com.hjq.permissions.Permission
import com.hjq.permissions.XXPermissions
import kotlinx.coroutines.launch

/**
 * "Preparar a Joaninha": the family sets up her phone in one sitting, then hands it over.
 * Flow and rules: brand/docs/flows/setup.md. Replaces the CyanBridge welcome and onboarding
 * while the simple home is on.
 */
class SetupDestination : NavScreen() {
    private val enrollment: VoiceEnrollmentViewModel by viewModels()
    private var step by mutableIntStateOf(0)
    private var state by mutableStateOf(SetupState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        step = savedInstanceState?.getInt(KEY_STEP) ?: 0
        refresh()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (step > 0) go(step - 1) else activity.moveTaskToBack(true)
            }
        })
        setContent {
            SetupScreen(
                step = step,
                state = state,
                enrollment = enrollment,
                actions = actions,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        enrollment.setMicGranted(state.microphone)
    }

    override fun onPause() {
        super.onPause()
        enrollment.cancelRecording()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_STEP, step)
    }

    private fun go(to: Int) {
        enrollment.cancelRecording()
        step = to.coerceIn(0, SetupState.STEPS - 1)
        refresh()
    }

    /** What is already done; read again whenever she comes back from Settings or the scanner. */
    private fun refresh() {
        val alarms = getSystemService(AlarmManager::class.java)
        val power = getSystemService(PowerManager::class.java)
        state = state.copy(
            bluetooth = hasBluetooth(this),
            microphone = XXPermissions.isGranted(this, Permission.RECORD_AUDIO),
            notifications = hasNotificationPermission(this),
            exactAlarms = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms(),
            battery = power.isIgnoringBatteryOptimizations(packageName),
            geminiReady = GeminiSetup.isConfigured(this),
            usesGemini = GeminiSetup.usesGemini(this),
            serverModel = GeminiSetup.currentModel(this),
            pinSet = AppPrefs.Simple.caregiverPin[this].isNotEmpty(),
            speechRate = AppPrefs.Simple.speechRate[this],
            herVoice = VoiceProfile.isEnrolled(this),
        )
    }

    private val actions = object : SetupActions {
        override fun next() = go(step + 1)
        override fun back() = go(step - 1)

        override fun findGlasses() {
            if (hasBluetooth(this@SetupDestination)) {
                startActivity(AppRoute.DEVICE_BIND.intent(this@SetupDestination))
                return
            }
            requestBluetoothPermission(activity, OnPermissionCallback { _, all ->
                refresh()
                if (all) startActivity(AppRoute.DEVICE_BIND.intent(this@SetupDestination))
            })
        }

        override fun setSpeed(rate: Float) {
            val speaker = GlassesQuestions.get(this@SetupDestination).speaker
            speaker.setSpeechRate(rate)
            refresh()
            playSample()
        }

        override fun playSample() {
            GlassesQuestions.get(this@SetupDestination).speaker
                .speak(SimpleTexts.VOICE_SAMPLE, languageTag = SimpleTexts.LANGUAGE, utteranceId = null)
        }

        override fun allowMicrophone() = ask(Permission.RECORD_AUDIO)
        override fun allowNotifications() = ask(Permission.POST_NOTIFICATIONS)

        override fun allowExactAlarms() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            }
        }

        override fun allowBattery() {
            open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }

        override fun saveKey(key: String) {
            if (key.isBlank()) return
            state = state.copy(keyCheck = KeyCheck.Checking)
            lifecycleScope.launch {
                val check = when (val result = GeminiSetup.saveKey(this@SetupDestination, key.trim())) {
                    is GeminiSetup.Result.Ready -> KeyCheck.Ready(result.model)
                    GeminiSetup.Result.BadKey -> KeyCheck.BadKey
                    GeminiSetup.Result.NoInternet -> KeyCheck.Offline
                    is GeminiSetup.Result.Failed -> KeyCheck.Failed
                }
                refresh()
                state = state.copy(keyCheck = check)
            }
        }

        override fun findOnServer(address: String, key: String) {
            state = state.copy(serverCheck = ServerCheck.Checking)
            lifecycleScope.launch {
                val check = when (val listed = GeminiSetup.listServerModels(address, key)) {
                    is GeminiSetup.ServerModels.Ok ->
                        if (listed.ids.isEmpty()) ServerCheck.Empty else ServerCheck.Listed(listed.base, listed.ids)
                    GeminiSetup.ServerModels.NeedsKey -> ServerCheck.NeedsKey
                    GeminiSetup.ServerModels.Unreachable -> ServerCheck.Unreachable
                    GeminiSetup.ServerModels.BadAddress -> ServerCheck.BadAddress
                    is GeminiSetup.ServerModels.Failed -> ServerCheck.Failed
                }
                state = state.copy(serverCheck = check)
            }
        }

        override fun saveServer(base: String, key: String, model: String) {
            GeminiSetup.saveServer(this@SetupDestination, base, key, model)
            state = state.copy(serverCheck = ServerCheck.Idle)
            refresh()
        }

        override fun savePin(pin: String): Boolean {
            if (pin.length < 4 || !pin.all(Char::isDigit)) return false
            AppPrefs.Simple.caregiverPin[this@SetupDestination] = pin
            refresh()
            return true
        }

        override fun allowMicrophoneForVoice() = allowMicrophone()
        override fun record() = enrollment.recordCurrentPhrase()
        override fun cancelRecording() = enrollment.cancelRecording()
        override fun selectPhrase(index: Int) = enrollment.selectPhrase(index)

        override fun handOver() {
            // Her recorded voice: questions are answered only when it is her speaking.
            if (VoiceProfile.isEnrolled(this@SetupDestination)) VoiceProfile.setAnswerOnlyMyVoice(this@SetupDestination, true)
            WelcomeDestination.markCompleted(this@SetupDestination)
            GlassesQuestions.get(this@SetupDestination).speaker
                .speak(SetupTexts.GREETING, languageTag = SimpleTexts.LANGUAGE, utteranceId = null)
            startActivity(Intent(this@SetupDestination, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            })
            finish()
        }
    }

    private fun ask(permission: String) {
        XXPermissions.with(activity).permission(permission).request(OnPermissionCallback { _, _ ->
            refresh()
            enrollment.setMicGranted(state.microphone)
        })
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
    }

    companion object {
        private const val KEY_STEP = "setup_step"

        fun intent(context: Context): Intent = AppRoute.JOANINHA_SETUP.intent(context)
    }
}
