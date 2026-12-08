package com.fersaiyan.cyanbridge.simple.medicines

import android.content.Context
import android.util.Log
import com.fersaiyan.cyanbridge.ai.questions.GlassesQuestions
import com.fersaiyan.cyanbridge.simple.JoaninhaActivity
import com.fersaiyan.cyanbridge.simple.SimpleTexts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume

/**
 * "Meus remédios", by voice. She reads her prescription with the glasses and confirms each
 * medicine and its times by voice (Gabriel's choice, 2026-12-08: she confirms, no family check);
 * she holds up a box to hear what it is and whether it is on her list; she hears her list.
 *
 * Safety rules: nothing she did not confirm is saved; a medicine Gemini could not read clearly is
 * never offered; doses are read as printed, never advised.
 */
object MedicineFlow {
    private const val TAG = "JoaninhaMedicines"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    @Volatile private var job: Job? = null

    val busy: Boolean get() = job?.isActive == true

    fun scanPrescription(context: Context) = start(context) { scan(it) }
    fun identifyBox(context: Context) = start(context) { identify(it) }
    fun sayList(context: Context) = start(context) { say(it, Medicines.spokenList(MedicineStore.all(it))) }

    private fun start(context: Context, block: suspend (Context) -> Unit) {
        if (busy) return
        val app = context.applicationContext
        job = scope.launch {
            try {
                block(app)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Medicine flow failed", error)
                say(app, Texts.FAILED)
            } finally {
                JoaninhaActivity.done()
            }
        }
    }

    // ---- Reading a prescription -------------------------------------------------------------

    private suspend fun scan(context: Context) {
        say(context, Texts.HOLD_PRESCRIPTION)
        val photo = takePhoto(context) ?: return say(context, Texts.NO_PHOTO)
        say(context, Texts.READING)
        JoaninhaActivity.thinking()
        val items = try {
            MedicineGemini.readPrescription(context, photo)
        } finally {
            File(photo).delete()
        }
        val clear = items.orEmpty().filterNot { it.unclear }
        val unclear = items.orEmpty().size - clear.size
        if (clear.isEmpty()) {
            return say(context, if (unclear > 0) Texts.PRESCRIPTION_ALL_UNCLEAR else Texts.PRESCRIPTION_UNREADABLE)
        }
        say(context, Texts.found(clear.size))
        for (item in clear) {
            val saved = MedicineStore.all(context)
            if (saved.any { it.name.equals(item.name, ignoreCase = true) && it.strength == item.strength }) {
                say(context, Texts.alreadySaved(Medicines.spokenName(item.name, item.strength)))
                continue
            }
            if (!confirm(context, Medicines.spokenItem(item) + " " + Texts.IS_IT_RIGHT)) {
                say(context, Texts.NOT_SAVED)
                continue
            }
            val times = askTimes(context, item)
            val medicine = MedicineStore.add(context, item.name, item.strength, item.dose, times)
            MedicineReminders.schedule(context)
            say(context, if (times.isEmpty()) Texts.SAVED_NO_TIMES else Texts.saved(Medicines.spokenTimes(medicine.times)))
        }
        if (unclear > 0) say(context, Texts.someUnclear(unclear))
        say(context, Texts.DONE_PRESCRIPTION)
    }

    /** Asks up to twice; anything but a clear "sim" is a no. */
    private suspend fun confirm(context: Context, question: String): Boolean {
        var prompt = question
        repeat(2) {
            when (Medicines.yesOrNo(GlassesQuestions.get(context).askShortAnswer(prompt))) {
                Medicines.Answer.YES -> return true
                Medicines.Answer.NO -> return false
                Medicines.Answer.UNCLEAR -> prompt = Texts.SAY_YES_OR_NO
            }
        }
        return false
    }

    private suspend fun askTimes(context: Context, item: PrescriptionItem): List<String> {
        var prompt = Texts.whatTimes(item.name)
        repeat(2) {
            val heard = GlassesQuestions.get(context).askShortAnswer(prompt, timeoutMs = 10_000L)
            if (heard != null) {
                JoaninhaActivity.thinking()
                val times = MedicineGemini.readTimes(context, heard)
                if (times.isNotEmpty() && confirm(context, Texts.remindAt(Medicines.spokenTimes(times)))) return times
            }
            prompt = Texts.TIMES_AGAIN
        }
        return emptyList()
    }

    // ---- What is this box? -----------------------------------------------------------------

    private suspend fun identify(context: Context) {
        say(context, Texts.HOLD_BOX)
        val photo = takePhoto(context) ?: return say(context, Texts.NO_PHOTO)
        JoaninhaActivity.thinking()
        val answer = try {
            MedicineGemini.identifyBox(context, photo, MedicineStore.all(context))
        } finally {
            File(photo).delete()
        }
        sayAnswer(context, answer)
    }

    // ---- Helpers ---------------------------------------------------------------------------

    private suspend fun takePhoto(context: Context): String? {
        JoaninhaActivity.thinking()
        return withTimeoutOrNull(30_000L) { GlassesQuestions.get(context).takePhotoForSimpleMode().await() }
    }

    /** Speaks and waits until it was said (or a generous timeout, if the engine drops it). */
    internal suspend fun say(context: Context, text: String) {
        val speaker = GlassesQuestions.get(context).speaker
        withTimeoutOrNull(5_000L + text.length * 120L) {
            suspendCancellableCoroutine { done ->
                speaker.speak(text, languageTag = SimpleTexts.LANGUAGE, utteranceId = null, onDone = { if (done.isActive) done.resume(Unit) })
            }
        }
    }

    /** An answer: the dots show "Respondendo" while it is read. */
    private suspend fun sayAnswer(context: Context, text: String) {
        val speaker = GlassesQuestions.get(context).speaker
        withTimeoutOrNull(10_000L + text.length * 120L) {
            suspendCancellableCoroutine { done -> speaker.speakVision(text) { if (done.isActive) done.resume(Unit) } }
        }
    }

    internal object Texts {
        const val HOLD_PRESCRIPTION = "Segure a receita na frente dos óculos, com boa luz. Vou tirar uma foto."
        const val HOLD_BOX = "Segure a caixa do remédio na frente dos óculos, com o nome virado para você."
        const val NO_PHOTO = "Não consegui tirar a foto. Confira se os óculos estão ligados e tente de novo."
        const val READING = "Vou ler a receita, um momento."
        const val PRESCRIPTION_UNREADABLE = "Não consegui ler a receita. Aproxime um pouco, com mais luz, e tente de novo."
        const val PRESCRIPTION_ALL_UNCLEAR = "Não consegui ler os remédios direito. Peça ajuda para alguém da família."
        const val IS_IT_RIGHT = "Está certo?"
        const val SAY_YES_OR_NO = "Não entendi. Diga sim ou não."
        const val NOT_SAVED = "Tudo bem, não vou salvar esse."
        const val TIMES_AGAIN = "Não entendi o horário. Diga as horas, por exemplo: oito da manhã."
        const val SAVED_NO_TIMES = "Salvei esse remédio, mas sem lembrete. Peça para a família colocar os horários."
        const val DONE_PRESCRIPTION = "Terminei a receita."
        const val FAILED = "Não consegui terminar agora. Tente de novo daqui a pouco."
        fun found(n: Int) = if (n == 1) "Achei 1 remédio na receita." else "Achei $n remédios na receita. Vou falar um de cada vez."
        fun alreadySaved(name: String) = "$name já está na sua lista."
        fun whatTimes(name: String) = "Que horas você toma $name?"
        fun remindAt(times: String) = "Vou te lembrar $times. Está certo?"
        fun saved(times: String) = "Pronto. Vou te lembrar $times."
        fun someUnclear(n: Int) = if (n == 1) "Não consegui ler bem 1 remédio da receita. Peça ajuda para alguém da família."
            else "Não consegui ler bem $n remédios da receita. Peça ajuda para alguém da família."
    }
}
