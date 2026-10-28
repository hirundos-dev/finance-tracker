package com.example.marle.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.Test
import com.example.marle.core.common.LauncherIconController
import com.example.marle.core.common.LauncherIconState

class LauncherIconControllerTest {

    private val appliedStates = mutableListOf<Int>()

    private fun contextWithRecordingPackageManager(): Context {
        appliedStates.clear()
        val packageManager = mockk<PackageManager>()
        every {
            packageManager.setComponentEnabledSetting(any<ComponentName>(), any(), any())
        } answers {
            appliedStates += secondArg<Int>()
        }
        val context = mockk<Context>()
        every { context.packageName } returns "com.example.marle"
        every { context.packageManager } returns packageManager
        return context
    }

    @Test
    fun `apply enables the target icon before disabling the others`() {
        // Порядок важен: если процесс убьют посреди цикла, приложение должно
        // остаться хотя бы с одним ярлыком MAIN/LAUNCHER.
        LauncherIconController.apply(contextWithRecordingPackageManager(), LauncherIconState.SAD)

        appliedStates shouldHaveSize LauncherIconState.entries.size
        appliedStates.first() shouldBe PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        appliedStates.drop(1).forEach {
            it shouldBe PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
    }

    @Test
    fun `apply leaves exactly one enabled alias`() {
        LauncherIconController.apply(contextWithRecordingPackageManager(), LauncherIconState.HAPPY)

        appliedStates.count { it == PackageManager.COMPONENT_ENABLED_STATE_ENABLED } shouldBe 1
        appliedStates.count { it == PackageManager.COMPONENT_ENABLED_STATE_DISABLED } shouldBe
            LauncherIconState.entries.size - 1
    }
}
