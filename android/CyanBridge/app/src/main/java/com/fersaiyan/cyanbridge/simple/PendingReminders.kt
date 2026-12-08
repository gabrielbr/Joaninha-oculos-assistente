package com.fersaiyan.cyanbridge.simple

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import com.fersaiyan.cyanbridge.simple.bills.BillReminders
import com.fersaiyan.cyanbridge.simple.medicines.MedicineReminders

/**
 * The reminder she has not answered yet, read from Joaninha's own notifications: while one is
 * showing, her home shows it too, with a big "Já tomei" or "Já paguei". Nothing new is stored;
 * the notification is the record, so the phone and her home always agree.
 */
internal object PendingReminders {
    enum class Kind { MEDICINE, BILL }

    /** [key] changes each time the reminder is posted again, so "Agora não" hides only this one. */
    data class Reminder(val kind: Kind, val key: String, val text: String, val billId: String?)

    fun current(context: Context): Reminder? {
        val active = runCatching { context.getSystemService(NotificationManager::class.java).activeNotifications }
            .getOrNull().orEmpty()
        // A medicine first: it repeats and matters now; a bill can wait a moment.
        active.firstOrNull { it.id == MedicineReminders.NOTIFICATION_ID }?.let {
            val text = it.notification.spokenText() ?: return@let
            return Reminder(Kind.MEDICINE, "m${it.postTime}", text, null)
        }
        active.filter { it.notification.channelId == BillReminders.CHANNEL }.minByOrNull { it.postTime }?.let {
            val id = it.notification.extras.getString(BillReminders.EXTRA_BILL) ?: return@let
            val text = it.notification.spokenText() ?: return@let
            return Reminder(Kind.BILL, "b$id${it.postTime}", text, id)
        }
        return null
    }

    fun done(context: Context, reminder: Reminder) = when (reminder.kind) {
        Kind.MEDICINE -> MedicineReminders.markTaken(context)
        Kind.BILL -> reminder.billId?.let { BillReminders.markPaid(context, it) } ?: Unit
    }

    private fun Notification.spokenText(): String? =
        (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()?.takeIf { it.isNotBlank() }

    const val TAKEN = "Já tomei"
    const val PAID = "Já paguei"
    const val HEAR_AGAIN = "Ouvir de novo"
    const val NOT_NOW = "Agora não"
    const val SAY_TAKEN = "Combinado. Anotei que você tomou."
    const val SAY_PAID = "Combinado. Tirei essa conta da sua lista."
}
