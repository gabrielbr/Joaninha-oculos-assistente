package com.fersaiyan.cyanbridge.simple.bills

import android.content.Context
import com.fersaiyan.cyanbridge.localmodels.remote.RemoteOpenAiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** The one Gemini question behind Contas, through the family's own key. */
internal object BillGemini {
    fun prompt(today: LocalDate) =
        "This photo should show a Brazilian bill: a boleto or a Pix QR code (on paper or on a screen). Today is $today. " +
            "Return JSON only, no other text: {\"kind\":\"boleto|pix|other\",\"payee\":\"...\",\"amount\":\"152.30\"," +
            "\"due_date\":\"YYYY-MM-DD\",\"digit_line\":\"...\",\"odd\":[\"...\"]}. " +
            "payee: who receives the money (beneficiário / recebedor), as printed. amount: the amount to pay. " +
            "due_date: the due date (vencimento). digit_line: the boleto's printed number line (linha digitável), digits only. " +
            "Use null for anything you cannot read clearly; never guess or complete a number. " +
            "odd: at most 3 short, calm sentences in Brazilian Portuguese about concrete things that look different from a " +
            "normal bill, only if you clearly see them: the payee name differs between parts of the paper; the amount or date " +
            "looks handwritten, covered, glued or edited; it says it is from a company but the payee is a person's name; it asks " +
            "for payment in an unusual way (gift cards, transfer to a person). Describe only what you see, never say it is a scam, " +
            "never say golpe, fraude, perigo or urgente, and use no exclamation marks. Usually odd is []. " +
            "If the photo shows no bill or is too blurry, return {\"kind\":\"other\"}."

    suspend fun read(context: Context, imagePath: String, today: LocalDate): PrintedBill? = withContext(Dispatchers.IO) {
        Bills.parsePrinted(
            RemoteOpenAiClient.chatCompletion(
                context,
                messages = listOf(mapOf("role" to "user", "content" to prompt(today))),
                maxTokens = 512,
                temperature = 0.0,
                imagePaths = listOf(imagePath),
            ),
        )
    }
}
