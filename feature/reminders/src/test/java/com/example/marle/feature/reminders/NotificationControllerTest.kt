package com.example.marle.feature.reminders

import android.app.NotificationManager
import android.content.Context
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class NotificationControllerTest {

    private val manager = mockk<NotificationManager>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)

    private fun controller(): NotificationController {
        every { context.getSystemService(Context.NOTIFICATION_SERVICE) } returns manager
        every { context.getSystemService(NotificationManager::class.java) } returns manager
        return NotificationController(context)
    }

    @Test
    fun `cancel removes the notification of that type`() {
        controller().cancel(ReminderType.IDLE)

        verify(exactly = 1) { manager.cancel(1001) }
    }

    @Test
    fun `cancel targets the id of the requested type`() {
        val controller = controller()

        controller.cancel(ReminderType.EMPTY_DB)
        controller.cancel(ReminderType.BACKUP)

        verify(exactly = 1) { manager.cancel(1002) }
        verify(exactly = 1) { manager.cancel(1003) }
        verify(exactly = 0) { manager.cancel(1001) }
    }

    // Возврат `show(): Boolean` здесь не проверяется осознанно: сборка уведомления
    // идёт через реальный androidx `NotificationCompat`, который в JVM требует
    // настоящий Context (на мок-контексте падает ClassCastException внутри
    // фреймворка). Последствия возврата — «недоставленное напоминание не сгорает» —
    // покрыты в `ReminderDeliveryTest`, а сам `Boolean` нужен именно там.
}
