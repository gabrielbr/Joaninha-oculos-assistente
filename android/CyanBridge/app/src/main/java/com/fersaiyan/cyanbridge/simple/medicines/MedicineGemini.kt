package com.fersaiyan.cyanbridge.simple.medicines

import android.content.Context
import com.fersaiyan.cyanbridge.ai.vision.ImageQuestionDefaults
import com.fersaiyan.cyanbridge.localmodels.remote.RemoteOpenAiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The three Gemini questions behind "Meus remédios". They go through the family's own Gemini key
 * (the remote-server settings GeminiSetup fills). Prompts are in English; answers in Brazilian
 * Portuguese, read aloud as written.
 */
internal object MedicineGemini {
    const val PRESCRIPTION_PROMPT =
        "This photo should show a Brazilian medical prescription (receita). List every medicine on it as JSON only, " +
            "no other text: {\"medicines\":[{\"name\":\"...\",\"strength\":\"...\",\"dose\":\"...\",\"unclear\":false}]}. " +
            "name: the medicine name exactly as written. strength: e.g. \"50 mg\", or null. dose: how to take it, copied " +
            "word for word in Portuguese from the prescription (e.g. \"tomar 1 comprimido pela manhã\"), or null. " +
            "Never guess or complete a word you can't read: if the name, strength or dose is not clearly legible, set " +
            "\"unclear\": true. If the photo is not a prescription or is too blurry, return {\"medicines\":[]}."

    fun timesPrompt(heard: String) =
        "An elderly woman in Brazil was asked at what times she takes a medicine. She answered (speech transcript, " +
            "Portuguese): \"$heard\". Return JSON only: {\"times\":[\"HH:mm\", ...]} in 24-hour time. \"de manhã\" alone " +
            "is not a time: only return times she actually said (\"oito horas\" = 08:00, \"oito da noite\" = 20:00, " +
            "\"meio-dia\" = 12:00, \"de 8 em 8 horas a partir das 6\" = 06:00, 14:00, 22:00). If she gave no clock time, " +
            "return {\"times\":[]}."

    fun identifyPrompt(list: List<Medicine>): String = buildString {
        append("She is holding a medicine box, blister or bottle in front of the glasses. Say its name and strength, ")
        append("and read the dose instructions only if they are printed on it. ")
        if (list.isEmpty()) {
            append("She has no saved medicine list yet; don't mention a list. ")
        } else {
            append("Her saved medicine list: ")
            append(list.joinToString("; ") { listOfNotNull(it.name, it.strength).joinToString(" ") })
            append(". If this box is one of them (same active ingredient and strength; brand or generic both count), ")
            append("say \"Esse está na sua lista.\" If not, say \"Ele não está na sua lista.\" Never say whether she ")
            append("should take it. ")
        }
        append(ImageQuestionDefaults.LOW_VISION_GUIDANCE)
        append(" Answer only in Brazilian Portuguese.")
    }

    suspend fun readPrescription(context: Context, imagePath: String): List<PrescriptionItem>? = withContext(Dispatchers.IO) {
        val reply = RemoteOpenAiClient.chatCompletion(
            context,
            messages = listOf(mapOf("role" to "user", "content" to PRESCRIPTION_PROMPT)),
            maxTokens = 1024,
            temperature = 0.0,
            imagePaths = listOf(imagePath),
        )
        Medicines.parsePrescription(reply)
    }

    suspend fun readTimes(context: Context, heard: String): List<String> = withContext(Dispatchers.IO) {
        Medicines.parseTimes(
            RemoteOpenAiClient.chatCompletion(
                context,
                messages = listOf(mapOf("role" to "user", "content" to timesPrompt(heard))),
                maxTokens = 256,
                temperature = 0.0,
            ),
        )
    }

    suspend fun identifyBox(context: Context, imagePath: String, list: List<Medicine>): String = withContext(Dispatchers.IO) {
        RemoteOpenAiClient.chatCompletion(
            context,
            messages = listOf(mapOf("role" to "user", "content" to identifyPrompt(list))),
            maxTokens = 512,
            temperature = 0.2,
            imagePaths = listOf(imagePath),
        ).trim()
    }

    /** Transcribes a short spoken answer when the phone has no Portuguese speech recognizer. */
    suspend fun transcribe(context: Context, audioPath: String): String? = withContext(Dispatchers.IO) {
        RemoteOpenAiClient.chatCompletion(
            context,
            messages = listOf(mapOf("role" to "user", "content" to "Transcribe this short Brazilian Portuguese answer exactly. Reply with the words only; if nothing was said, reply with nothing.")),
            maxTokens = 128,
            temperature = 0.0,
            audioPath = audioPath,
        ).trim().takeIf { it.isNotBlank() }
    }
}
