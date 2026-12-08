package com.fersaiyan.cyanbridge.simple.bills

import android.content.Context
import com.fersaiyan.cyanbridge.simple.JoaninhaActivity
import com.fersaiyan.cyanbridge.simple.VoiceSteps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/**
 * Contas, by voice (Gabriel's choices, 2026-12-08): she holds up a boleto or a Pix code; Joaninha
 * says who it is for, how much and when it is due, mentions anything that looks different, always
 * asks her to have the family check before paying, and offers a reminder for the due date.
 * Nothing here pays or moves money.
 */
object BillFlow {
    val busy: Boolean get() = VoiceSteps.busy

    fun readBill(context: Context) = VoiceSteps.start(context) { read(it) }
    fun sayList(context: Context) = VoiceSteps.start(context) { VoiceSteps.say(it, Bills.spokenList(BillStore.all(it), LocalDate.now())) }

    private suspend fun read(context: Context) {
        VoiceSteps.say(context, Texts.HOLD_BILL)
        val photo = VoiceSteps.takePhoto(context) ?: return VoiceSteps.say(context, VoiceSteps.NO_PHOTO)
        JoaninhaActivity.thinking()
        val today = LocalDate.now()
        val (printed, codes) = try {
            val codes = withContext(Dispatchers.Default) { BillCodes.read(photo) }
            BillGemini.read(context, photo, today) to codes
        } finally {
            File(photo).delete()
        }
        val boleto = (codes.barcode ?: printed?.digitLine)?.let { Bills.boleto(it, today) }
        val pix = codes.qr?.let(Bills::pix)
        if (boleto == null && pix == null && (printed == null || printed.kind == PrintedBill.Kind.OTHER && printed.payee == null && printed.amountCents == null)) {
            return VoiceSteps.say(context, Texts.NOT_A_BILL)
        }
        val reading = Bills.combine(printed, boleto, pix)
        VoiceSteps.sayAnswer(context, Bills.spokenReading(reading, today).joinToString(" "))

        // Without a date or a payee there is nothing safe to remind her of; she hears why.
        val due = reading.due ?: return VoiceSteps.say(context, Texts.NO_DUE_DATE)
        if (due.isBefore(today)) return VoiceSteps.say(context, Texts.PAST_DUE)
        val payee = reading.payee ?: return VoiceSteps.say(context, Texts.NO_PAYEE)
        val saved = BillStore.all(context)
        if (saved.any { it.payee.equals(payee, ignoreCase = true) && it.due == due && it.amountCents == reading.amountCents }) {
            return VoiceSteps.say(context, Texts.ALREADY_SAVED)
        }
        if (!VoiceSteps.confirm(context, Texts.WANT_REMINDER)) return VoiceSteps.say(context, Texts.NO_REMINDER)
        val bill = BillStore.add(context, payee, reading.amountCents, due)
        BillReminders.schedule(context)
        val first = Bills.nextReminder(listOf(bill), java.time.LocalDateTime.now())?.toLocalDate()
        VoiceSteps.say(context, if (first == null) Texts.SAVED_DUE_TODAY else Texts.reminderSet(Bills.onDate(first, today)))
    }

    internal object Texts {
        const val HOLD_BILL = "Segure a conta na frente dos óculos, com boa luz. Vou tirar uma foto."
        const val NOT_A_BILL = "Não achei uma conta na foto. Aproxime um pouco, com mais luz, e tente de novo."
        const val WANT_REMINDER = "Quer que eu te lembre dessa conta no dia anterior e no dia do vencimento?"
        const val NO_REMINDER = "Tudo bem, não vou lembrar dessa."
        const val ALREADY_SAVED = "Essa conta já está na sua lista. Vou te lembrar."
        const val NO_DUE_DATE = "Não consegui ver o vencimento, então não vou lembrar dessa. Peça para a família conferir."
        const val PAST_DUE = "Essa conta já venceu, então não vou colocar lembrete. Peça para a família conferir."
        const val NO_PAYEE = "Não consegui ver para quem é a conta, então não vou lembrar dessa. Peça para a família conferir."
        const val SAVED_DUE_TODAY = "Pronto. Ela vence hoje e ficou na sua lista de contas."
        fun reminderSet(day: String) = "Pronto. Vou te lembrar $day, às 9 da manhã."
    }
}
