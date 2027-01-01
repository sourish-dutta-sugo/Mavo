package com.mavo.app.services

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mavo.app.MainActivity
import com.mavo.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** One notification, shown both in-app (bell/pane) and in the system shade. [key] is the
 *  identity: it embeds the figures it was raised for, so the same alert re-opened later
 *  stays read, while a changed figure is a genuinely new notification. */
data class AppNotification(
    val key: String,
    val title: String,
    val body: String,
    val action: String,
    val targetId: String = ""
)

/** Tap on a system notification lands here; MainActivity turns it into navigation. */
data class PendingNav(val action: String, val targetId: String, val key: String)

object NotificationRouter {
    val pending = MutableStateFlow<PendingNav?>(null)
    val readKeys = MutableStateFlow<Set<String>>(emptySet())
    val reminders = MutableStateFlow<List<AppNotification>>(emptyList())
}

/**
 * Local-only notifications (no server/FCM): persisted read state + inbox reminders,
 * a system-shade post per unseen alert, and an inactivity reminder alarm.
 * Read/seen/reminder state is commit()-persisted in SharedPreferences so "mark all
 * read" survives process death — the badge never resurrects an old alert.
 */
object NotificationStore {
    private const val PREFS = "mavo_notifications"
    private const val K_READ = "read_keys"
    private const val K_SEEN = "seen_keys"
    private const val K_REMINDERS = "reminders_json"
    private const val K_LAST_LAUNCH = "last_launch_at"
    private const val K_LAST_REMINDER = "last_reminder_at"
    private const val K_REMINDER_COUNT = "reminder_count"
    private const val MAX_REMINDERS = 20

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    fun readKeys(ctx: Context): Set<String> =
        prefs(ctx).getStringSet(K_READ, emptySet()).orEmpty().toSet()

    @Synchronized
    fun markRead(ctx: Context, key: String) {
        prefs(ctx).edit().putStringSet(K_READ, readKeys(ctx) + key).commit()
    }

    @Synchronized
    fun markAllRead(ctx: Context, keys: Collection<String>) {
        prefs(ctx).edit().putStringSet(K_READ, readKeys(ctx) + keys).commit()
    }

    @Synchronized
    fun isSeen(ctx: Context, key: String): Boolean =
        prefs(ctx).getStringSet(K_SEEN, emptySet())?.contains(key) == true

    @Synchronized
    fun markSeen(ctx: Context, key: String) {
        prefs(ctx).edit().putStringSet(K_SEEN, seenKeys(ctx) + key).commit()
    }

    private fun seenKeys(ctx: Context): Set<String> =
        prefs(ctx).getStringSet(K_SEEN, emptySet()).orEmpty().toSet()

    @Synchronized
    fun reminders(ctx: Context): List<AppNotification> =
        runCatching {
            val arr = JSONArray(prefs(ctx).getString(K_REMINDERS, "[]").orEmpty())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        AppNotification(
                            key = o.optString("key"), title = o.optString("title"),
                            body = o.optString("body"), action = o.optString("action"),
                            targetId = o.optString("targetId")
                        )
                    )
                }
            }.filter { it.key.isNotBlank() }
        }.getOrDefault(emptyList())

    @Synchronized
    fun addReminder(ctx: Context, n: AppNotification) {
        val list = (reminders(ctx).filter { it.key != n.key } + n).takeLast(MAX_REMINDERS)
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject()
                    .put("key", item.key).put("title", item.title).put("body", item.body)
                    .put("action", item.action).put("targetId", item.targetId)
            )
        }
        prefs(ctx).edit().putString(K_REMINDERS, arr.toString()).commit()
    }

    fun lastLaunchAt(ctx: Context): Long = prefs(ctx).getLong(K_LAST_LAUNCH, 0L)
    fun lastReminderAt(ctx: Context): Long = prefs(ctx).getLong(K_LAST_REMINDER, 0L)
    fun reminderCount(ctx: Context): Int = prefs(ctx).getInt(K_REMINDER_COUNT, 0)

    fun recordLaunch(ctx: Context, now: Long = System.currentTimeMillis()) {
        prefs(ctx).edit().putLong(K_LAST_LAUNCH, now).commit()
    }

    fun recordReminder(ctx: Context, now: Long) {
        prefs(ctx).edit()
            .putLong(K_LAST_REMINDER, now)
            .putInt(K_REMINDER_COUNT, reminderCount(ctx) + 1)
            .commit()
    }
}

object LocalNotifications {
    const val CHANNEL_ID = "mavo_alerts"
    const val EXTRA_ACTION = "mavo_notif_action"
    const val EXTRA_TARGET = "mavo_notif_target"
    const val EXTRA_KEY = "mavo_notif_key"
    const val ACTION_REMINDER = "com.mavo.app.ACTION_INACTIVITY_REMINDER"

    private const val REMINDER_REQUEST = 77001
    private const val DAY_MS = 86_400_000L
    private const val INACTIVE_AFTER_MS = 2 * DAY_MS

    private val REMINDER_MESSAGES = listOf(
        "Miss you! 👋 Your books are waiting — open Mavo to pick up where you left off.",
        "Did you forget about us? 📒 Receivables, stock and today's sales are a tap away.",
        "It's been a couple of days! 👋 Check your dashboard for dues and low-stock alerts.",
        "We kept your numbers safe 🔒 Open Mavo when you're ready — everything's just as you left it."
    )

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID, "Mavo alerts", NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Stock alerts, outstanding dues and reminders from Mavo" }
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)
    }

    fun canPost(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    /** System-shade post. Returns false when the runtime permission is denied (in-app still works). */
    fun post(ctx: Context, n: AppNotification): Boolean {
        if (!canPost(ctx)) return false
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, n.key.hashCode(),
            Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_ACTION, n.action)
                putExtra(EXTRA_TARGET, n.targetId)
                putExtra(EXTRA_KEY, n.key)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(n.title)
            .setContentText(n.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(n.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        return runCatching {
            NotificationManagerCompat.from(ctx).notify(n.key.hashCode(), notification); true
        }.getOrDefault(false)
    }

    fun cancel(ctx: Context, key: String) =
        NotificationManagerCompat.from(ctx).cancel(key.hashCode())

    fun cancel(ctx: Context, keys: Collection<String>) {
        keys.forEach { cancel(ctx, it) }
    }

    /** Post each alert to the shade once per key; repeats of a seen key never re-notify. */
    fun syncToShade(ctx: Context, alerts: List<AppNotification>) {
        alerts.forEach { n ->
            if (!NotificationStore.isSeen(ctx, n.key)) {
                post(ctx, n)
                NotificationStore.markSeen(ctx, n.key)
            }
        }
    }

    fun recordLaunch(ctx: Context) {
        NotificationStore.recordLaunch(ctx)
        scheduleInactivity(ctx)
    }

    /** Inexact alarm (setAndAllowWhileIdle): fires without SCHEDULE_EXACT_ALARM, even asleep.
     *  Trigger is ~2 days after last launch plus a deterministic 0–11h jitter so it is not
     *  always the same clock time. Called on launch (pushes it out) and on boot (alarms are
     *  cleared by reboot). */
    fun scheduleInactivity(ctx: Context) {
        val last = NotificationStore.lastLaunchAt(ctx).takeIf { it > 0L }
            ?: System.currentTimeMillis()
        val jitter = ((last / 3_600_000L) % 12) * 3_600_000L
        scheduleAt(
            ctx,
            maxOf(last + INACTIVE_AFTER_MS + jitter, System.currentTimeMillis() + 60_000L)
        )
    }

    fun scheduleAt(ctx: Context, triggerAt: Long) {
        val pi = PendingIntent.getBroadcast(
            ctx, REMINDER_REQUEST,
            Intent(ctx, NotificationAlarmReceiver::class.java).setAction(ACTION_REMINDER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarm = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        runCatching { alarm.cancel(pi) }
        runCatching { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
    }

    /** Fires from the alarm: only remind a genuinely inactive user, at most one per ~36h,
     *  then re-arm for the next window. The reminder also lands in the in-app bell list. */
    fun fireReminderIfInactive(ctx: Context) {
        val now = System.currentTimeMillis()
        val lastLaunch = NotificationStore.lastLaunchAt(ctx)
        if (lastLaunch <= 0L || now - lastLaunch < INACTIVE_AFTER_MS) {
            scheduleInactivity(ctx); return
        }
        if (now - NotificationStore.lastReminderAt(ctx) < 36 * 3_600_000L) {
            scheduleAt(ctx, now + INACTIVE_AFTER_MS); return
        }
        val index = NotificationStore.reminderCount(ctx)
        val n = AppNotification(
            key = "reminder:$now:$index",
            title = "We miss you! 👋",
            body = REMINDER_MESSAGES[index % REMINDER_MESSAGES.size],
            action = "DASHBOARD"
        )
        NotificationStore.recordReminder(ctx, now)
        NotificationStore.addReminder(ctx, n)
        post(ctx, n)
        scheduleAt(ctx, now + INACTIVE_AFTER_MS)
    }
}

class NotificationAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == LocalNotifications.ACTION_REMINDER ||
            intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            LocalNotifications.ensureChannel(context)
            if (intent.action == LocalNotifications.ACTION_REMINDER) {
                LocalNotifications.fireReminderIfInactive(context)
            } else {
                // Reboot/replace wipes alarms: re-arm the inactivity reminder.
                LocalNotifications.scheduleInactivity(context)
            }
        }
    }
}
