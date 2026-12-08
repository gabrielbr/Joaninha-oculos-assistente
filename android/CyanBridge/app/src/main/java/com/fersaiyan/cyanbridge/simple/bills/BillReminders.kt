package com.fersaiyan.cyanbridge.simple.bills

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.fersaiyan.cyanbridge.R
import com.fersaiyan.cyanbridge.ai.questions.GlassesQuestions
import com.fersaiyan.cyanbridge.simple.SimpleTexts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.coroutines.resume

/**
 * Spoken bill reminders: the day before and on the due date, at 9 in the morning. One alarm waits
 * for the next one; each bill gets its own notification with "Já paguei", which takes it off her list.
 */
object BillReminders {
    private const val TAG = "JoaninhaBills"
    const val CHANNEL = "joaninha_bills"
    internal const val ACTION_FIRE = "com.fersaiyan.cyanbridge.bills.FIRE"
    internal const val ACTION_PAID = "com.fersaiyan.cyanbridge.bills.PAID"
    internal const val EXTRA_BILL = "bill"
    private const val CODE_NEXT = 7201

    fun schedule(context: Context, now: LocalDateTime = LocalDateTime.now()) {
        val app = context.applicationContext
        val next = Bills.nextReminder(BillStore.all(app, now.toLocalDate()), now)
        val alarms = app.getSystemService(AlarmManager::class.java)
        val pending = PendingIntent.getBroadcast(
            app, CODE_NEXT, Intent(app, BillAlarmReceiver::class.java).setAction(ACTION_FIRE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (next == null) {
            alarms.cancel(pending)
            return
        }
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        if (canExact) {
            alarms.setAlarmClock(AlarmManager.AlarmClockInfo(at, openApp(app)), pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
        Log.i(TAG, "Next bill reminder at $next")
    }

    /** "Já paguei", from the notification or from her home: the bill leaves her list. */
    internal fun markPaid(context: Context, id: String) {
        BillStore.all(context).firstOrNull { it.id == id }?.let {
            context.getSystemService(NotificationManager::class.java).cancel(notificationId(it))
        }
        BillStore.remove(context, id)
        schedule(context)
    }

    internal fun notificationId(bill: Bill) = 0x4A4F0000 + (bill.id.hashCode() and 0xFFFF)

    internal fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Contas", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Lembretes das contas, falados em voz alta."
            },
        )
    }

    internal fun notification(context: Context, bill: Bill, today: LocalDate): Notification {
        val text = Bills.reminderLine(bill, today)
        val paid = PendingIntent.getBroadcast(
            context, notificationId(bill),
            Intent(context, BillAlarmReceiver::class.java).setAction(ACTION_PAID).putExtra(EXTRA_BILL, bill.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_joaninha)
            .setContentTitle("Conta para pagar")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp(context))
            .addAction(0, "Já paguei", paid)
            // Her home reads this to show the reminder with a big "Já paguei".
            .addExtras(android.os.Bundle().apply { putString(EXTRA_BILL, bill.id) })
            .build()
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE,
    )
}

/** Reminder time, "Já paguei" tapped, or the phone restarted / changed its clock. */
class BillAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            BillReminders.ACTION_FIRE -> {
                BillReminders.schedule(context, LocalDateTime.now().plusMinutes(1))
                runCatching { context.startForegroundService(Intent(context, BillReminderService::class.java)) }
                    .onFailure { Log.w("JoaninhaBills", "Could not start the bill reminder voice", it) }
            }
            BillReminders.ACTION_PAID -> BillReminders.markPaid(context, intent.getStringExtra(BillReminders.EXTRA_BILL) ?: return)
            else -> BillReminders.schedule(context)
        }
    }
}

/** Says which bills are due, then leaves one notification per bill with "Já paguei". */
class BillReminderService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val today = LocalDate.now()
        val due = Bills.dueAt(BillStore.all(this, today), today)
        BillReminders.ensureChannel(this)
        if (due.isEmpty()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val first = BillReminders.notification(this, due.first(), today)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(BillReminders.notificationId(due.first()), first, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(BillReminders.notificationId(due.first()), first)
        }
        val manager = getSystemService(NotificationManager::class.java)
        due.drop(1).forEach { manager.notify(BillReminders.notificationId(it), BillReminders.notification(this, it, today)) }
        scope.launch {
            val speaker = GlassesQuestions.get(this@BillReminderService).speaker
            if (speaker.awaitStarted()) {
                val spoken = "Lembrete de conta. " + due.joinToString(" ") { Bills.reminderLine(it, today) } + " " + Bills.ASK_FAMILY
                withTimeoutOrNull(20_000L + spoken.length * 120L) {
                    suspendCancellableCoroutine { done ->
                        speaker.speak(spoken, languageTag = SimpleTexts.LANGUAGE, utteranceId = null, onDone = { if (done.isActive) done.resume(Unit) })
                    }
                }
            }
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        super.onDestroy()
    }
}
