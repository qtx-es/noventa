package app.noventa

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** The hours that can be chosen for a reminder. */
val REMINDER_HOURS = listOf(9, 12, 14, 17, 20, 22)

/** The first chosen hour strictly after [now], today or tomorrow. */
fun nextReminder(now: LocalDateTime, hours: Set<Int>): LocalDateTime? =
    listOf(now.toLocalDate(), now.toLocalDate().plusDays(1))
        .flatMap { day -> hours.sorted().map { day.atTime(it, 0) } }
        .firstOrNull { it > now }

/** Sessions of [date] not ticked yet; none on rest days. */
fun pendingWorkouts(data: AppData, date: LocalDate): List<String> =
    data.workoutsOn(date).filter { it !in data.day(date).done }

/** Kept apart from the data: each phone has its own reminders. */
class ReminderSettings(context: Context) {
    private val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", true)
        set(value) = prefs.edit().putBoolean("enabled", value).apply()
    var hours: Set<Int>
        get() = prefs.getStringSet("hours", null)?.map { it.toInt() }?.toSet() ?: setOf(12, 17, 20)
        set(value) = prefs.edit().putStringSet("hours", value.map { it.toString() }.toSet()).apply()

    /** The system permission is requested only once. */
    var asked: Boolean
        get() = prefs.getBoolean("asked", false)
        set(value) = prefs.edit().putBoolean("asked", value).apply()
}

object Reminders {
    private const val WORK = "reminder"
    private const val CHANNEL = "workout"
    private const val NOTIFICATION = 1

    /** Queues the next reminder, or none if they are off. */
    fun schedule(context: Context, policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
        val settings = ReminderSettings(context)
        val manager = WorkManager.getInstance(context)
        val now = ZonedDateTime.now()
        val next = nextReminder(now.toLocalDateTime(), settings.hours).takeIf { settings.enabled }
        if (next == null) {
            manager.cancelUniqueWork(WORK)
            dismiss(context)
            return
        }
        val delay = Duration.between(now, next.atZone(now.zone)).toMillis()
        val request = OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        manager.enqueueUniqueWork(WORK, policy, request)
    }

    fun dismiss(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION)
    }

    /** A quiet notification: no sound or pop-up, and it never piles up. */
    fun show(context: Context, workouts: List<String>) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val names = workouts.joinToString(" + ") { context.workoutName(it) }
        manager.notify(
            NOTIFICATION,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_dumbbell)
                .setColor(0xFFE5431C.toInt())
                .setContentTitle(context.getString(R.string.notif_title, names))
                .setContentText(context.getString(R.string.notif_text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                // Yesterday's reminder is of no use today.
                .setTimeoutAfter(Duration.between(LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay()).toMillis())
                .build(),
        )
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = ReminderSettings(applicationContext)
        // A phone asleep may run this late; nobody wants it in the middle of the night.
        if (settings.enabled && LocalDateTime.now().hour >= 8) {
            val data = DataFile(applicationContext).read()
            val pending = data?.let { pendingWorkouts(it, LocalDate.now()) }.orEmpty()
            if (pending.isEmpty()) Reminders.dismiss(applicationContext) else Reminders.show(applicationContext, pending)
        }
        Reminders.schedule(applicationContext, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }
}
