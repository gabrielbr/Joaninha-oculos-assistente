package com.fersaiyan.cyanbridge.ui

import com.fersaiyan.cyanbridge.shared.ui.ascii.RadarScene
import com.fersaiyan.cyanbridge.shared.icons.AppIcon
import com.fersaiyan.cyanbridge.shared.ui.ascii.DoneScene
import com.fersaiyan.cyanbridge.ui.nav.NavScreen
import com.fersaiyan.cyanbridge.ui.nav.AppRoute
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fersaiyan.cyanbridge.MainActivity
import com.fersaiyan.cyanbridge.R
import com.fersaiyan.cyanbridge.ai.setup.AnswerSetupDialogs
import com.fersaiyan.cyanbridge.shared.ui.onboarding.FeatureOnboardingScreen
import com.fersaiyan.cyanbridge.shared.ui.onboarding.OnboardingChoice
import com.hjq.permissions.OnPermissionCallback

class OnboardingFeatureDestination : NavScreen() {

    private var featureIndex = 0
    private var glassesConnectionPermissionGranted by mutableStateOf(false)
    private var selectedAnswerId by mutableStateOf(ANSWER_GEMINI)
    private var showBluetoothSkipWarning by mutableStateOf(false)

    data class OnboardingFeature(
        val iconRes: Int,
        val titleRes: Int,
        val descriptionRes: Int,
        val detailsRes: Int,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        featureIndex = intent.getIntExtra(EXTRA_FEATURE_INDEX, 0)
        setupFeatureScreen()
    }

    override fun onResume() {
        super.onResume()
        glassesConnectionPermissionGranted = hasBluetooth(this)
    }

    private fun setupFeatureScreen() {
        val feature = featureForStep(featureIndex) ?: run {
            finishOnboarding()
            return
        }

        glassesConnectionPermissionGranted = hasBluetooth(this)
        setContent {
            FeatureOnboardingScreen(
                title = getString(feature.titleRes),
                description = getString(feature.descriptionRes),
                details = getString(feature.detailsRes),
                showGlassesConnectionPermission = featureIndex == GLASSES_CONNECTION_FEATURE_INDEX,
                glassesConnectionPermissionGranted = glassesConnectionPermissionGranted,
                // CyanBridge uses app-private storage, MediaStore and SAF; All Files Access is not requested.
                showStoragePermission = false,
                storagePermissionGranted = true,
                // The GitHub link left the last step (v0.1.27): it is for developers, not for her.
                showOpenSourceContribution = false,
                choices = if (featureIndex == ANSWER_STEP_INDEX) answerChoices() else emptyList(),
                selectedChoiceId = selectedAnswerId,
                stepIndex = featureIndex,
                stepCount = STEP_COUNT,
                hero = when (featureIndex) {
                    GLASSES_CONNECTION_FEATURE_INDEX -> RadarScene
                    OPEN_SOURCE_FEATURE_INDEX -> DoneScene
                    // Not FeaturesScene: it draws upstream's plugin and Pro list.
                    else -> null
                },
                icon = if (featureIndex == ANSWER_STEP_INDEX) AppIcon.Chat else null,
                showBluetoothSkipWarning = showBluetoothSkipWarning,
                bluetoothSkipWarningTitle = getString(R.string.onboarding_bluetooth_skip_title),
                bluetoothSkipWarningBody = getString(R.string.onboarding_bluetooth_skip_body),
                bluetoothSkipConfirmLabel = getString(R.string.onboarding_bluetooth_skip_confirm),
                bluetoothSkipCancelLabel = getString(R.string.onboarding_bluetooth_skip_cancel),
                findGlassesLabel = getString(R.string.onboarding_find_glasses),
                backLabel = getString(
                    if (featureIndex == 0) R.string.onboarding_skip_all else R.string.onboarding_back,
                ),
                nextLabel = getString(
                    if (featureIndex == LAST_STEP_INDEX) R.string.onboarding_get_started else R.string.onboarding_next,
                ),
                onRequestGlassesConnectionPermission = {
                    requestBluetoothPermission(activity, OnPermissionCallback { _, allGranted ->
                        glassesConnectionPermissionGranted = allGranted && hasBluetooth(this)
                        if (glassesConnectionPermissionGranted) openRealGlassesScanner()
                    })
                },
                onFindGlasses = ::openRealGlassesScanner,
                onRequestStoragePermission = {},
                onOpenSourceRepository = {
                    runCatching {
                        startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(GITHUB_REPOSITORY_URL)))
                    }
                },
                onChoiceSelected = { id -> selectedAnswerId = id },
                onConfirmBluetoothSkip = {
                    showBluetoothSkipWarning = false
                    goToFeature(featureIndex + 1)
                },
                onDismissBluetoothSkip = { showBluetoothSkipWarning = false },
                onBack = {
                    if (featureIndex == 0) skipAllOnboarding() else goToFeature(featureIndex - 1)
                },
                onNext = {
                    if (featureIndex == GLASSES_CONNECTION_FEATURE_INDEX && !glassesConnectionPermissionGranted) {
                        showBluetoothSkipWarning = true
                    } else {
                        if (featureIndex == ANSWER_STEP_INDEX) {
                            setUpAnswerSource()
                        } else if (featureIndex == LAST_STEP_INDEX) {
                            finishOnboarding()
                        } else {
                            goToFeature(featureIndex + 1)
                        }
                    }
                },
            )
        }
    }

    private fun goToFeature(index: Int) {
        startActivity(stepIntent(this, index))
        finish()
    }

    private fun openRealGlassesScanner() {
        startActivity(AppRoute.DEVICE_BIND.intent(this))
    }

    private fun finishOnboarding() {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("onboarding_completed", true)
            .apply()

        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
        finish()
    }

    private fun skipAllOnboarding() {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("onboarding_completed", true)
            .apply()

        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
        finish()
    }

    private fun answerChoices(): List<OnboardingChoice> = listOf(
        OnboardingChoice(ANSWER_GEMINI, getString(R.string.onboarding_answer_gemini), getString(R.string.onboarding_answer_gemini_desc)),
        OnboardingChoice(ANSWER_SERVER, getString(R.string.onboarding_answer_server), getString(R.string.onboarding_answer_server_desc)),
        OnboardingChoice(ANSWER_LATER, getString(R.string.onboarding_answer_later), getString(R.string.onboarding_answer_later_desc)),
    )

    /**
     * Gemini and another server open the same dialogs as Ajustes, Quem responde; setup moves on once the answer
     * source works and the person closes the "Pronto" message. If it fails, they stay here to try again or pick
     * "Decidir depois". A source that is already set up is kept.
     */
    private fun setUpAnswerSource() {
        val next = { goToFeature(featureIndex + 1) }
        when (selectedAnswerId) {
            ANSWER_GEMINI -> AnswerSetupDialogs.geminiKey(activity, onChanged = {}, onDone = next)
            ANSWER_SERVER -> AnswerSetupDialogs.server(activity, onChanged = {}, onDone = next)
            else -> next()
        }
    }

    companion object {
        private const val EXTRA_FEATURE_INDEX = "feature_index"
        private const val PREFS = "cyanbridge_prefs"
        private const val GLASSES_CONNECTION_FEATURE_INDEX = 0
        private const val ANSWER_STEP_INDEX = 1
        // The voice profile is not a setup step: without it every voice is answered. It lives in Ajustes.
        private const val OPEN_SOURCE_FEATURE_INDEX = 2
        private const val ANSWER_GEMINI = "gemini"
        private const val ANSWER_SERVER = "server"
        private const val ANSWER_LATER = "later"
        private const val GITHUB_REPOSITORY_URL = "https://github.com/FerSaiyan/Alternative-HeyCyan-App-and-SDK"

        private val FEATURES = listOf(
            OnboardingFeature(
                iconRes = R.drawable.ic_device_heycyan,
                titleRes = R.string.onboarding_glasses_connection_title,
                descriptionRes = R.string.onboarding_glasses_connection_desc,
                detailsRes = R.string.onboarding_glasses_connection_details,
            ),
            OnboardingFeature(
                iconRes = R.drawable.ic_device_heycyan,
                titleRes = R.string.onboarding_answer_title,
                descriptionRes = R.string.onboarding_answer_desc,
                detailsRes = R.string.onboarding_answer_details,
            ),
            OnboardingFeature(
                iconRes = R.drawable.ic_device_heycyan,
                titleRes = R.string.onboarding_open_source_title,
                descriptionRes = R.string.onboarding_open_source_desc,
                detailsRes = R.string.onboarding_open_source_details,
            ),
        )

        private val STEP_COUNT get() = FEATURES.size
        private val LAST_STEP_INDEX get() = STEP_COUNT - 1

        private fun featureForStep(step: Int): OnboardingFeature? = FEATURES.getOrNull(step)

        fun stepIntent(context: Context, index: Int): Intent =
            AppRoute.ONBOARDING_FEATURE.intent(context).putExtra(EXTRA_FEATURE_INDEX, index)

        fun launchIfNeeded(activity: AppCompatActivity) {
            val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean("onboarding_completed", false)) return
            activity.startActivity(AppRoute.ONBOARDING_FEATURE.intent(activity))
        }
    }
}
