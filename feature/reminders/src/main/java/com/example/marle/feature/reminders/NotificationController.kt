package com.example.marle.feature.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.marle.feature.reminders.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import com.example.marle.core.ui.R as CoreUiR

@Singleton
class NotificationController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val REMINDERS_CHANNEL_ID = "reminders"

    private fun ensureChannel() {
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
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val channel = manager.getNotificationChannel(REMINDERS_CHANNEL_ID) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    /**
     * Показать напоминание и честно сказать, дошло ли оно.
     *
     * Возврат `Boolean` нужен вызывающему: показ может не состояться (уведомления
     * выключены, отозвано разрешение, система отказала в публикации), и тогда
     * запоминать «напоминание показано» нельзя — иначе оно сгорит навсегда.
     */
    fun show(type: ReminderType, title: String, text: String): Boolean =
        publish(type.notificationId, title, text)

    /**
     * Напоминание о конкретной работе по машине.
     *
     * В отличие от [show], таких уведомлений может висеть несколько: у каждой работы
     * свой срок, и «просроченное масло» не должно затирать «просроченные колодки».
     * Идентификатор считаем из ключа работы, а не храним в таблице, — набор ключей
     * задан каталогом и не меняется от записи к записи.
     */
    fun showCar(workKey: String, title: String, text: String): Boolean =
        publish(carNotificationId(workKey), title, text)

    private fun publish(notificationId: Int, title: String, text: String): Boolean {
        if (!areNotificationsAvailable()) return false
        ensureChannel()

        // Launcher-интент вместо прямой ссылки на MainActivity: экран уведомлений
        // живёт в feature-модуле и не может зависеть от :app.
        val pendingIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.let { launchIntent ->
                PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

        val notification = NotificationCompat.Builder(context, REMINDERS_CHANNEL_ID)
            .setSmallIcon(CoreUiR.drawable.ic_launcher_default)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        // `POST_NOTIFICATIONS` можно отозвать в настройках системы: тогда
        // `areNotificationsEnabled()` вернёт false и сюда попасть нельзя. Явная проверка
        // остаётся как защита от гонки между проверкой и публикацией.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }.isSuccess
    }

    /**
     * Снять напоминание, условие которого перестало выполняться.
     *
     * `setAutoCancel(true)` убирает уведомление только по тапу, поэтому без явной
     * отмены «давно не было операций» продолжало висеть в шторке и после того,
     * как пользователь внёс операции.
     */
    fun cancel(type: ReminderType) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(type.notificationId)
    }

    /** Снять напоминание о работе: срок больше не подошёл (замену уже сделали). */
    fun cancelCar(workKey: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(carNotificationId(workKey))
    }

    /**
     * Идентификатор уведомления работы: 2000..2999, чтобы не пересечься с тремя
     * фиксированными id обычных напоминаний.
     */
    private fun carNotificationId(workKey: String): Int =
        2000 + (workKey.hashCode() and 0x7FFFFFFF) % 1000

    private val ReminderType.notificationId: Int
        get() = when (this) {
            ReminderType.IDLE -> 1001
            ReminderType.EMPTY_DB -> 1002
            ReminderType.BACKUP -> 1003
        }
}