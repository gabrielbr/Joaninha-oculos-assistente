package com.fersaiyan.cyanbridge.simple.medicines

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
import android.media.AudioAttributes
import android.media.RingtoneManager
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
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.coroutines.resume

/**
 * Spoken medicine reminders. One exact alarm waits for the next reminder time of any medicine;
 * when it rings, a short service says every medicine due then (on the phone, and in the glasses
 * when they are the audio device), shows a notification with "Já tomei", and the reminder repeats
 * every [REPEAT_MINUTES] minutes, at most [MAX_REPEATS] times, until she taps it.
 */
object MedicineReminders {
    private const val TAG = "JoaninhaReminders"
    const val CHANNEL = "joaninha_medicines"
    const val REPEAT_MINUTES = 10L
    const val MAX_REPEATS = 3
    internal const val ACTION_FIRE = "com.fersaiyan.cyanbridge.medicines.FIRE"
    internal const val ACTION_TAKEN = "com.fersaiyan.cyanbridge.medicines.TAKEN"
    internal const val EXTRA_SLOT = "slot"
    internal const val EXTRA_ATTEMPT = "attempt"
    internal const val NOTIFICATION_ID = 0x4A4F41 // "JOA"
    private const val CODE_NEXT = 7101
    private const val CODE_REPEAT = 7102

    /** Sets the alarm for the next reminder time of any saved medicine (or clears it). */
    fun schedule(context: Context, now: LocalDateTime = LocalDateTime.now()) {
        val app = context.applicationContext
        val times = MedicineStore.all(app).flatMap { it.times }.distinct()
        val next = Medicines.nextOccurrence(times, now)
        val alarms = app.getSystemService(AlarmManager::class.java)
        val pending = fireIntent(app, CODE_NEXT, next?.toLocalTime()?.toString()?.take(5) ?: "", attempt = 0)
        if (next == null) {
            alarms.cancel(pending)
            return
        }
        setExact(app, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending)
        Log.i(TAG, "Next medicine reminder at $next")
    }

    internal fun scheduleRepeat(context: Context, slot: String, attempt: Int) {
        val at = System.currentTimeMillis() + REPEAT_MINUTES * 60_000L
        setExact(context, at, fireIntent(context, CODE_REPEAT, slot, attempt))
    }

    /** "Já tomei", from the notification or from her home: the reminder stops repeating. */
    internal fun markTaken(context: Context) {
        cancelRepeat(context)
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        context.stopService(Intent(context, MedicineReminderService::class.java))
    }

    internal fun cancelRepeat(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(fireIntent(context, CODE_REPEAT, "", 0))
    }

    private fun setExact(context: Context, atMillis: Long, pending: PendingIntent) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        if (canExact) {
            // An alarm clock: exact even in Doze, and it may start the speaking service.
            val show = PendingIntent.getActivity(
                context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName),
                PendingIntent.FLAG_IMMUTABLE,
            )
            alarms.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, show), pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
        }
    }

    private fun fireIntent(context: Context, code: Int, slot: String, attempt: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code,
            Intent(context, MedicineAlarmReceiver::class.java).setAction(ACTION_FIRE)
                .putExtra(EXTRA_SLOT, slot).putExtra(EXTRA_ATTEMPT, attempt),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    internal fun takenIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 7103,
        Intent(context, MedicineAlarmReceiver::class.java).setAction(ACTION_TAKEN),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Remédios", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Lembretes dos remédios, falados em voz alta."
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
                )
                enableVibration(true)
            },
        )
    }

    internal fun notification(context: Context, text: String): Notification =
        NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_joaninha)
            .setContentTitle("Hora do remédio")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(
                context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName),
                PendingIntent.FLAG_IMMUTABLE,
            ))
            .addAction(0, "Já tomei", takenIntent(context))
            .build()
}

/** Alarm rang, "Já tomei" tapped, or the phone restarted / changed its clock. */
class MedicineAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            MedicineReminders.ACTION_FIRE -> {
                val slot = intent.getStringExtra(MedicineReminders.EXTRA_SLOT).orEmpty()
                val attempt = intent.getIntExtra(MedicineReminders.EXTRA_ATTEMPT, 0)
                if (attempt == 0) MedicineReminders.schedule(context, LocalDateTime.now().plusMinutes(1))
                if (attempt < MedicineReminders.MAX_REPEATS) MedicineReminders.scheduleRepeat(context, slot, attempt + 1)
                val service = Intent(context, MedicineReminderService::class.java)
                    .putExtra(MedicineReminders.EXTRA_SLOT, slot)
                    .putExtra(MedicineReminders.EXTRA_ATTEMPT, attempt)
                runCatching { context.startForegroundService(service) }
                    .onFailure { Log.w("JoaninhaReminders", "Could not start the reminder voice", it) }
            }
            MedicineReminders.ACTION_TAKEN -> MedicineReminders.markTaken(context)
            else -> MedicineReminders.schedule(context) // boot, clock or time zone change, app update
        }
    }
}

/** Says the reminder out loud, then leaves the notification up until "Já tomei". */
class MedicineReminderService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val slot = intent?.getStringExtra(MedicineReminders.EXTRA_SLOT).orEmpty()
        val due = MedicineStore.all(this).filter { slot in it.times }
        val lines = due.map(Medicines::reminderLine)
        val text = lines.joinToString(" ").ifEmpty { "Hora do remédio." }
        MedicineReminders.ensureChannel(this)
        val notification = MedicineReminders.notification(this, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(MedicineReminders.NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(MedicineReminders.NOTIFICATION_ID, notification)
        }
        if (due.isEmpty()) MedicineReminders.cancelRepeat(this)
        scope.launch {
            val speaker = GlassesQuestions.get(this@MedicineReminderService).speaker
            if (speaker.awaitStarted()) {
                val spoken = text + " " + TAP_WHEN_TAKEN
                withTimeoutOrNull(20_000L + spoken.length * 120L) {
                    suspendCancellableCoroutine { done ->
                        speaker.speak(spoken, languageTag = SimpleTexts.LANGUAGE, utteranceId = null, onDone = { if (done.isActive) done.resume(Unit) })
                    }
                }
            }
            // The notification stays (with "Já tomei"); the service ends.
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TAP_WHEN_TAKEN = "Quando tomar, toque em Já tomei no telefone."
    }
}
