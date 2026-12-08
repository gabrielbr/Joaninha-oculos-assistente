package com.fersaiyan.cyanbridge.simple

import android.content.Context
import android.util.Log
import com.fersaiyan.cyanbridge.ai.questions.GlassesQuestions
import com.fersaiyan.cyanbridge.simple.medicines.Medicines
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The spoken conversations behind Meus remédios and Contas: one at a time, each step said out
 * loud and waited for. Anything but a clear "sim" is a no.
 */
internal object VoiceSteps {
    private const val TAG = "JoaninhaVoice"
    private val scope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    @Volatile private var job: Job? = null

    /** True while any conversation runs; a second button press waits for it to end. */
    val busy: Boolean get() = job?.isActive == true

    /** "Remédio 2 de 4" while a list is read; null otherwise. Shown under the dots. */
    private val progressState = MutableStateFlow<String?>(null)
    val progress: StateFlow<String?> = progressState.asStateFlow()
    fun progress(text: String?) { progressState.value = text }

    const val SAY_YES_OR_NO = "Não entendi. Diga sim ou não."
    const val NO_PHOTO = "Não consegui tirar a foto. Confira se os óculos estão ligados e tente de novo."
    const val FAILED = "Não consegui terminar agora. Tente de novo daqui a pouco."
    const val PHOTO_TAKEN = "Foto tirada. Já pode abaixar."
    const val STOPPED = "Tudo bem, parei."
    const val STOP = "Parar"

    /**
     * "Parar" on the waiting screen: ends the conversation (or the answer being read), says so,
     * and her buttons come back. An answer still on its way from the internet is dropped when it
     * arrives only if it belongs to this conversation; a photo question already sent finishes.
     */
    fun stop(context: Context) {
        job?.cancel()
        job = null
        progress(null)
        val questions = GlassesQuestions.get(context)
        questions.cancelLocalStreamingSpeech("simple_stop")
        questions.speaker.speak(STOPPED, languageTag = SimpleTexts.LANGUAGE, utteranceId = null)
        JoaninhaActivity.idle()
    }

    fun start(context: Context, block: suspend (Context) -> Unit) {
        if (busy) return
        val app = context.applicationContext
        job = scope.launch {
            try {
                block(app)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Spoken conversation failed", error)
                say(app, FAILED)
            } finally {
                progress(null)
                if (job == coroutineContext[Job]) JoaninhaActivity.done()
            }
        }
    }

    /** Speaks and waits until it was said (or a generous timeout, if the engine drops it). */
    suspend fun say(context: Context, text: String) {
        val speaker = GlassesQuestions.get(context).speaker
        withTimeoutOrNull(5_000L + text.length * 120L) {
            suspendCancellableCoroutine { done ->
                speaker.speak(text, languageTag = SimpleTexts.LANGUAGE, utteranceId = null, onDone = { if (done.isActive) done.resume(Unit) })
            }
        }
    }

    /** An answer: the dots show "Respondendo" while it is read. */
    suspend fun sayAnswer(context: Context, text: String) {
        val speaker = GlassesQuestions.get(context).speaker
        withTimeoutOrNull(10_000L + text.length * 120L) {
            suspendCancellableCoroutine { done -> speaker.speakVision(text) { if (done.isActive) done.resume(Unit) } }
        }
    }

    /** Asks up to twice; anything but a clear "sim" is a no. */
    suspend fun confirm(context: Context, question: String): Boolean {
        var prompt = question
        repeat(2) {
            when (Medicines.yesOrNo(GlassesQuestions.get(context).askShortAnswer(prompt))) {
                Medicines.Answer.YES -> return true
                Medicines.Answer.NO -> return false
                Medicines.Answer.UNCLEAR -> prompt = SAY_YES_OR_NO
            }
        }
        return false
    }

    /** A photo from the glasses, as a file path; null if none came within 30 seconds. */
    suspend fun takePhoto(context: Context): String? {
        JoaninhaActivity.thinking()
        val path = withTimeoutOrNull(30_000L) { GlassesQuestions.get(context).takePhotoForSimpleMode().await() }
        // She holds the box or paper up to the glasses; tell her when she can lower it.
        if (path != null) say(context, PHOTO_TAKEN)
        return path
    }
}
