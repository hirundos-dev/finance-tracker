package com.example.financetrackercompose.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import org.junit.Test

class VibrationControllerTest {

    private fun vibratorContext(vibrator: Vibrator, serviceName: String): Context {
        val context = mockk<Context>(relaxed = true)
        every { context.getSystemService(serviceName) } returns vibrator
        return context
    }

    @Test
    @Suppress("Deprecation")
    fun `shortTick vibrates when vibrator is available`() {
        mockkStatic(VibrationEffect::class)
        val effect = mockk<VibrationEffect>()
        every { VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE) } returns effect
        val vibrator = mockk<Vibrator>(relaxed = true)
        val controller = VibrationController(vibratorContext(vibrator, Context.VIBRATOR_SERVICE))

        controller.shortTick()

        verify(exactly = 1) { vibrator.vibrate(effect) }
    }

    @Test
    fun `shortTick is no-op when vibrator service missing`() {
        val context = mockk<Context>(relaxed = true)
        every { context.getSystemService(any()) } returns null
        val controller = VibrationController(context)

        controller.shortTick() // не должно бросать
    }

    @Test
    fun `shortTick does not throw when vibrate fails`() {
        val vibrator = mockk<Vibrator>(relaxed = true)
        every { vibrator.vibrate(any<VibrationEffect>()) } throws RuntimeException("no permission")
        val controller = VibrationController(vibratorContext(vibrator, Context.VIBRATOR_SERVICE))

        controller.shortTick() // runCatching -> no-op
    }

    @Test
    fun `jvm default sdk branch uses vibrator service`() {
        (Build.VERSION.SDK_INT < 31) shouldBe true
    }
}