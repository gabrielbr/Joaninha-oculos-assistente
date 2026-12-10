package com.fersaiyan.cyanbridge.ai.live

import android.content.Context
import com.fersaiyan.cyanbridge.shared.glasses.GlassesDashboardUiState
import com.fersaiyan.cyanbridge.shared.prefs.AppPrefs
import com.fersaiyan.cyanbridge.shared.prefs.get
import com.fersaiyan.cyanbridge.shared.prefs.set
import com.fersaiyan.cyanbridge.shared.prefs.store

/**
 * Joaninha: Gemini ao vivo is off until the family turns it on in Ajustes. It runs on upstream's relay with an
 * anonymous account (GeminiLiveTokenProvider), not on the key chosen in Quem responde.
 */
object GeminiLiveGate {
    /** Spoken when a question asks for Live while it is off. */
    const val OFF_LINE = "A conversa ao vivo está desligada. A família pode ligar em Ajustes. Pode perguntar de novo."

    fun isEnabled(context: Context): Boolean = AppPrefs.Main.store(context)[AppPrefs.Main.geminiLiveEnabled]

    fun setEnabled(context: Context, enabled: Boolean) {
        AppPrefs.Main.store(context)[AppPrefs.Main.geminiLiveEnabled] = enabled
    }

    /** The glasses' own photo button asked a question: Óculos stops showing the one-tap hint. */
    fun markGlassesButtonUsed(context: Context) {
        AppPrefs.Main.store(context)[AppPrefs.Main.glassesButtonUsed] = true
    }

    /** Óculos came to the front: the parts of its state that Ajustes or the glasses may have changed. */
    fun refresh(context: Context, state: GlassesDashboardUiState): GlassesDashboardUiState = state.copy(
        answerSetupNeeded = com.fersaiyan.cyanbridge.ai.setup.AnswerSetup.needsChoice(context),
        showStartGeminiLive = isEnabled(context),
        showGlassesTapHint = !AppPrefs.Main.store(context)[AppPrefs.Main.glassesButtonUsed],
    )
}
