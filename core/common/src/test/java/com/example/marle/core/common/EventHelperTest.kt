package com.example.marle.core.common

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.Test
import com.example.marle.core.common.UiEvent
import com.example.marle.core.common.SnackbarType

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class EventHelperTest {

    @Test
    fun `sendEvent returns true when event accepted`() = runTest {
        val helper = EventHelper()
        val result = helper.sendEvent(UiEvent.ShowSnackbar("ok", SnackbarType.INFO))
        result shouldBe true
    }

    @Test
    fun `events delivers buffered events before first collector in order`() = runTest {
        val helper = EventHelper()
        helper.sendEvent(UiEvent.ShowSnackbar("first", SnackbarType.INFO))
        helper.sendEvent(UiEvent.ShowSnackbar("second", SnackbarType.WARNING))

        helper.events.test {
            val first = awaitItem() as UiEvent.ShowSnackbar
            first.message shouldBe "first"
            first.type shouldBe SnackbarType.INFO

            val second = awaitItem() as UiEvent.ShowSnackbar
            second.message shouldBe "second"
            second.type shouldBe SnackbarType.WARNING

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `sendEvent returns false when channel buffer is full`() = runTest {
        val helper = EventHelper()
        repeat(ChannelCapacity) {
            helper.sendEvent(UiEvent.ShowSnackbar("event-$it", SnackbarType.INFO))
        }

        val dropped = helper.sendEvent(UiEvent.ShowSnackbar("overflow", SnackbarType.INFO))
        dropped shouldBe false
    }

    private companion object {
        const val ChannelCapacity = 64
    }
}