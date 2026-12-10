package com.fersaiyan.cyanbridge.ai.router

import android.content.Context
import com.fersaiyan.cyanbridge.agent.ProSubscriptionVerifier
import com.fersaiyan.cyanbridge.localmodels.readiness.LocalModelReadinessMonitor
import com.fersaiyan.cyanbridge.localmodels.remote.RemoteOpenAiPrefs
import com.fersaiyan.cyanbridge.localmodels.settings.LocalModelRuntime
import com.fersaiyan.cyanbridge.localmodels.settings.LocalModelSettingsRepository
import com.fersaiyan.cyanbridge.localmodels.storage.LocalModelProjectorStore
import com.fersaiyan.cyanbridge.localmodels.storage.LocalModelStorageRepository
import com.fersaiyan.cyanbridge.shared.ai.GlassesAssistantRoute
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelReadiness
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelReadinessCues
import java.util.Locale

enum class AssistantTestKind {
    VOICE,
    IMAGE,
}

enum class AssistantSetupDestination {
    LOCAL_MODELS,
    /** Ajustes, Quem responde: Gemini, another server or the phone's models. */
    ANSWER_SETUP,
}

data class AssistantSetupIssue(
    val title: String,
    val message: String,
    val actionLabel: String,
    val destination: AssistantSetupDestination,
    /** The local model is not ready ([LocalModelReadiness]); null for other setup problems. */
    val readiness: LocalModelReadiness? = null,
    /** The installed local model cannot answer photo questions. */
    val noPhotoModel: Boolean = false,
) {
    /** What the glasses say instead of answering (the question waits; it does not go to Gemini Live). */
    fun spokenCue(languageTag: String): String? = when {
        readiness != null -> LocalModelReadinessCues.spoken(readiness, languageTag)
        noPhotoModel -> LocalModelReadinessCues.noPhotoModel(languageTag)
        else -> null
    }
}

object AssistantTestReadiness {
    const val ANSWER_ACTION = "Escolher quem responde"
    const val LOCAL_ACTION = "Abrir Modelos locais"

    /** Fast metadata-only preflight. Model loading and warmup remain first-use operations. */
    fun blockingIssue(
        context: Context,
        route: GlassesAssistantRoute,
        kind: AssistantTestKind,
    ): AssistantSetupIssue? = when (route) {
        GlassesAssistantRoute.LOCAL -> localIssue(context, kind)
        GlassesAssistantRoute.PRO -> proIssue(context)
        GlassesAssistantRoute.PHONE_ASSISTANT,
        GlassesAssistantRoute.TASKER_EXTERNAL_UI -> null
    }

    /**
     * The local model must be [LocalModelReadiness.Ready]: while it downloads, is checked or prepared, failed or is
     * missing, questions wait (no fallback to Gemini Live, owner decision for 2.6.0). Photo questions also need a
     * Gemma LiteRT model or a GGUF with its projector.
     */
    private fun localIssue(context: Context, kind: AssistantTestKind): AssistantSetupIssue? {
        if (RemoteOpenAiPrefs.isActive(context)) return null

        readinessIssue(LocalModelReadinessMonitor.current(context))?.let { return it }
        val selected = LocalModelStorageRepository.resolveSelectedModel(context)
            ?: return readinessIssue(LocalModelReadiness.NotSelected)
        if (kind == AssistantTestKind.VOICE) return null

        val settings = LocalModelSettingsRepository.getForModel(context, selected.id)
        // A GGUF with its projector (mmproj) answers photos through llama.cpp, as LocalModelsProvider sends them.
        if (settings.modelRuntime == LocalModelRuntime.LLAMA_CPP && LocalModelProjectorStore.get(context, selected) != null) {
            return null
        }
        if (settings.modelRuntime != LocalModelRuntime.LITERT) {
            return AssistantSetupIssue(
                title = "Este modelo não lê fotos",
                message = "O modelo escolhido neste celular responde só por voz. Para perguntas com foto, escolha o Gemini ou um servidor seu em Quem responde.",
                actionLabel = ANSWER_ACTION,
                destination = AssistantSetupDestination.ANSWER_SETUP,
                noPhotoModel = true,
            )
        }
        val modelHint = "${selected.displayName} ${selected.catalogId.orEmpty()} ${selected.fileName}"
            .lowercase(Locale.US)
        if (!modelHint.contains("gemma")) {
            return AssistantSetupIssue(
                title = "Este modelo não lê fotos",
                message = "O modelo escolhido neste celular responde só por voz. Para perguntas com foto, escolha um modelo Gemma em Modelos locais, ou o Gemini em Quem responde.",
                actionLabel = ANSWER_ACTION,
                destination = AssistantSetupDestination.ANSWER_SETUP,
                noPhotoModel = true,
            )
        }
        return null
    }

    private fun readinessIssue(readiness: LocalModelReadiness): AssistantSetupIssue? = when (readiness) {
        LocalModelReadiness.Ready -> null
        LocalModelReadiness.NotSelected -> AssistantSetupIssue(
            title = "Ninguém responde às perguntas ainda",
            message = "Escolha quem responde: o Gemini, com a sua chave, ou um servidor seu. Leva um minuto.",
            actionLabel = ANSWER_ACTION,
            destination = AssistantSetupDestination.ANSWER_SETUP,
            readiness = readiness,
        )
        is LocalModelReadiness.Downloading -> AssistantSetupIssue(
            title = "O modelo ainda está baixando",
            message = "O modelo deste celular ainda está baixando" +
                (readiness.percent?.let { " ($it%)" } ?: "") + ". As perguntas funcionam quando terminar. Tente de novo em alguns minutos.",
            actionLabel = LOCAL_ACTION,
            destination = AssistantSetupDestination.LOCAL_MODELS,
            readiness = readiness,
        )
        LocalModelReadiness.Verifying, LocalModelReadiness.Preparing -> AssistantSetupIssue(
            title = "O modelo está quase pronto",
            message = "O modelo deste celular está sendo preparado. Tente de novo em um ou dois minutos.",
            actionLabel = LOCAL_ACTION,
            destination = AssistantSetupDestination.LOCAL_MODELS,
            readiness = readiness,
        )
        is LocalModelReadiness.Failed -> AssistantSetupIssue(
            title = "O download do modelo não terminou",
            message = "O modelo deste celular não terminou de baixar (${readiness.reason}). Baixe de novo em Modelos locais, ou escolha o Gemini em Quem responde.",
            actionLabel = LOCAL_ACTION,
            destination = AssistantSetupDestination.LOCAL_MODELS,
            readiness = readiness,
        )
        LocalModelReadiness.Unsupported -> AssistantSetupIssue(
            title = "Este celular não roda modelos próprios",
            message = "Escolha quem responde: o Gemini, com a sua chave, ou um servidor seu.",
            actionLabel = ANSWER_ACTION,
            destination = AssistantSetupDestination.ANSWER_SETUP,
            readiness = readiness,
        )
    }

    /**
     * The route is PRO only with an active plan (GlassesAssistantRoutingPolicy); without one questions answer locally,
     * never through free Gemini Live. This only catches a plan that lapsed between the route check and now.
     */
    private fun proIssue(context: Context): AssistantSetupIssue? {
        if (ProSubscriptionVerifier.localStatus(context).active) return null
        // No usable local model and no plan: the relay's free daily cloud questions (it says when they run out).
        if (FreeCloudRoute.active(context)) return null
        return AssistantSetupIssue(
            title = "Ninguém responde às perguntas ainda",
            message = "A opção escolhida não está disponível. Escolha quem responde: o Gemini, com a sua chave, ou um servidor seu.",
            actionLabel = ANSWER_ACTION,
            destination = AssistantSetupDestination.ANSWER_SETUP,
        )
    }
}
