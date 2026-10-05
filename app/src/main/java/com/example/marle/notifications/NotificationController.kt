package com.example.marle.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.marle.MainActivity
import com.example.marle.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val REMINDERS_CHANNEL_ID = "reminders"

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                REMINDERS_CHANNEL_ID,
                context.getString(R.string.reminders_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Дойдёт ли уведомление до пользователя.
     *
     * Две независимые блокировки, и обе должны быть сняты:
     * - переключатель уведомлений приложения выключен (в том числе отозванное
     *   `POST_NOTIFICATIONS` — на Android 13+ тумблер можно включить, а разрешение
     *   потом отозвать в настройках системы);
     * - сам канал «Напоминания» заглушен пользователем. `areNotificationsEnabled()`
     *   смотрит только переключатель приложения, поэтому канал он не ловит.
     *
     * Канала ещё может не быть — тогда он не заблокирован, и `show()` его создаст.
     */
    fun areNotificationsAvailable(): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val channel = manager.getNotificationChannel(REMINDERS_CHANNEL_ID) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun show(type: ReminderType, title: String, text: String) {
        if (!areNotificationsAvailable()) return
        ensureChannel()

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, REMINDERS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_default)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(type.notificationId, notification)
        }
    }

    private val ReminderType.notificationId: Int
        get() = when (this) {
            ReminderType.IDLE -> 1001
            ReminderType.EMPTY_DB -> 1002
            ReminderType.BACKUP -> 1003
        }
}