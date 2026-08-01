package com.aparna.knitrowcounter.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aparna.knitrowcounter.MainActivity
import com.aparna.knitrowcounter.data.Counter
import com.aparna.knitrowcounter.data.Project

const val NOTIFICATION_CHANNEL_ID = "lock_screen_counter"
const val NOTIFICATION_ID = 1001

const val ACTION_INCREMENT = "com.aparna.knitrowcounter.ACTION_INCREMENT"
const val ACTION_DECREMENT = "com.aparna.knitrowcounter.ACTION_DECREMENT"
const val EXTRA_COUNTER_ID = "counterId"
const val EXTRA_DELTA = "delta"

/**
 * Builds/updates/cancels the ongoing lock-screen counter notification. Deliberately not a
 * foreground service - see plan Phase C for why (Android 14 foregroundServiceType +
 * Play Console justification requirement for the only fitting type, `specialUse`).
 */
class CounterNotifier(private val context: Context) {

    init {
        ensureChannel()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "Lock screen counter",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Ongoing counter for your active project, visible on the lock screen."
            setShowBadge(false)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(project: Project, counters: List<Counter>) {
        val primary = counters.minByOrNull { it.sortOrder } ?: return
        val others = counters.filter { it.id != primary.id }
        val subtext = others.joinToString(", ") { "${it.label} ${it.value}" }.ifBlank { null }

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setContentTitle("${project.name} — ${primary.label} ${primary.value}")
            .setContentText(subtext)
            .setContentIntent(openIntent)
            .addAction(0, "−", actionIntent(primary.id, ACTION_DECREMENT, primary.step))
            .addAction(0, "+", actionIntent(primary.id, ACTION_INCREMENT, primary.step))
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun actionIntent(counterId: Long, action: String, step: Int): PendingIntent {
        val delta = if (action == ACTION_INCREMENT) step else -step
        val intent = Intent(context, CounterActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_COUNTER_ID, counterId)
            putExtra(EXTRA_DELTA, delta)
        }
        return PendingIntent.getBroadcast(
            context,
            // Unique per (counter, action) so Android doesn't collapse - and + into one PendingIntent.
            (counterId.toString() + action).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
