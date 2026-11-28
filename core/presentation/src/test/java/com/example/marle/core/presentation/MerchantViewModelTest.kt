package com.example.marle.core.presentation

import android.content.Context
import android.net.Uri
import app.cash.turbine.test
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.data.Merchant
import com.example.marle.data.MerchantRepository
import com.example.marle.data.VisualStore
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class MerchantViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var merchantRepository: MerchantRepository
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var visualStore: VisualStore
    private lateinit var viewModel: MerchantViewModel

    private val merchant = Merchant(
        id = 1L,
        name = "Магнит",
        keywords = "магнит",
        iconName = "Store",
        colorIndex = 1,
        imagePath = "visuals/old.jpg"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        merchantRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)
        every { context.getString(any()) } returns "stub"
        every { context.getString(any(), any()) } returns "stub"
        every { merchantRepository.observeAll() } returns flowOf(listOf(merchant))
        coEvery { merchantRepository.getAllOnce() } returns emptyList()
        coEvery { merchantRepository.getById(1L) } returns merchant
        eventHelper = EventHelper()
        visualStore = mockk(relaxed = true)
        coEvery { visualStore.save(any()) } returns "visuals/photo.jpg"
        viewModel = MerchantViewModel(merchantRepository, context, eventHelper, visualStore)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `add trims name and normalizes keywords`() = runTest {
        viewModel.add(
            name = " Магнит ",
            keywords = "Магнит, МАГНИТ; magnet\nMagnet",
            iconName = "Store",
            colorIndex = 2
        )
        coVerify {
            merchantRepository.add(match {
                it.name == "Магнит" &&
                        it.keywords == "магнит, magnet" &&
                        it.iconName == "Store" &&
                        it.colorIndex == 2 &&
                        it.isCustom &&
                        it.imagePath.isEmpty()
            })
        }
    }

    @Test
    fun `add lowercases latin I via Locale ROOT under Turkish default locale`() = runTest {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("tr-TR"))
        try {
            viewModel.add("Market", "I")
            coVerify { merchantRepository.add(match { it.keywords == "i" }) }
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `add rejects duplicate name with warning`() = runTest {
        coEvery { merchantRepository.getAllOnce() } returns listOf(merchant)
        viewModel.events.test {
            viewModel.add(" Магнит ", "магнит")
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.WARNING
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 0) { merchantRepository.add(any()) }
    }

    @Test
    fun `add returns false on duplicate and does not touch repository`() = runTest {
        coEvery { merchantRepository.getAllOnce() } returns listOf(merchant)

        viewModel.add("Магнит", "магнит") shouldBe false

        coVerify(exactly = 0) { merchantRepository.add(any()) }
    }

    @Test
    fun `add returns true on success`() = runTest {
        viewModel.add("Кофе", "кофе") shouldBe true
        coVerify(exactly = 1) { merchantRepository.add(any()) }
    }

    @Test
    fun `add returns false and shows error when repository fails`() = runTest {
        coEvery { merchantRepository.add(any()) } throws RuntimeException("boom")

        viewModel.events.test {
            viewModel.add("Кофе") shouldBe false
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `add stores empty keywords when input is blank`() = runTest {
        viewModel.add("Кофе", " , ; \n ")
        coVerify { merchantRepository.add(match { it.keywords.isEmpty() }) }
    }

    @Test
    fun `add matches duplicate name case sensitively like categories sample`() = runTest {
        coEvery { merchantRepository.getAllOnce() } returns listOf(merchant)
        viewModel.add("МАГНИТ", "магнит")
        coVerify { merchantRepository.add(match { it.name == "МАГНИТ" }) }
    }

    @Test
    fun `update returns false on duplicate and does not touch repository`() = runTest {
        coEvery { merchantRepository.getAllOnce() } returns listOf(merchant.copy(id = 2L))

        viewModel.update(merchant) shouldBe false

        coVerify(exactly = 0) { merchantRepository.update(any()) }
    }

    @Test
    fun `update returns true on success`() = runTest {
        viewModel.update(merchant) shouldBe true
        coVerify(exactly = 1) { merchantRepository.update(any()) }
    }

    @Test
    fun `update returns false and shows error when repository fails`() = runTest {
        coEvery { merchantRepository.update(any()) } throws RuntimeException("boom")

        viewModel.events.test {
            viewModel.update(merchant) shouldBe false
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `update replaces photo and deletes old file`() = runTest {
        val newUri = mockk<Uri>()
        viewModel.update(merchant, newImageUri = newUri)
        coVerify { visualStore.save(newUri) }
        coVerify { visualStore.delete("visuals/old.jpg") }
        coVerify { merchantRepository.update(match { it.imagePath == "visuals/photo.jpg" }) }
    }

    @Test
    fun `update with clearImage deletes photo`() = runTest {
        viewModel.update(merchant, clearImage = true)
        coVerify(exactly = 0) { visualStore.save(any()) }
        coVerify { visualStore.delete("visuals/old.jpg") }
        coVerify { merchantRepository.update(match { it.imagePath.isEmpty() }) }
    }

    @Test
    fun `update without new photo keeps previous path`() = runTest {
        viewModel.update(merchant.copy(imagePath = ""))
        coVerify(exactly = 0) { visualStore.save(any()) }
        coVerify(exactly = 0) { visualStore.delete(any()) }
        coVerify { merchantRepository.update(match { it.imagePath == "visuals/old.jpg" }) }
    }

    @Test
    fun `delete rejects preset`() = runTest {
        val preset = merchant.copy(isCustom = false)
        viewModel.events.test {
            viewModel.delete(preset)
            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.WARNING
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 0) { merchantRepository.delete(any()) }
        coVerify(exactly = 0) { visualStore.delete(any()) }
    }

    @Test
    fun `delete removes custom merchant and its photo`() = runTest {
        viewModel.delete(merchant)
        coVerify { merchantRepository.delete(merchant) }
        coVerify { visualStore.delete("visuals/old.jpg") }
    }

    @Test
    fun `merchants emits repository flow`() = runTest {
        viewModel.merchants.test {
            val items = awaitItem()
            items shouldHaveSize 1
            items[0].name shouldBe "Магнит"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getById delegates to repository`() = runTest {
        viewModel.getById(1L) shouldBe merchant
    }

    @Test
    fun `update marks renamed preset as custom but keeps preset key`() = runTest {
        val preset = merchant.copy(presetKey = "avito", isCustom = false)

        viewModel.update(preset.copy(name = "Новый"), newImageUri = null, clearImage = false) shouldBe true

        val slot = slot<Merchant>()
        coVerify { merchantRepository.update(capture(slot)) }
        slot.captured.name shouldBe "Новый"
        slot.captured.isCustom shouldBe true
        slot.captured.presetKey shouldBe "avito"
    }

    @Test
    fun `update keeps preset flag when only visuals change`() = runTest {
        val preset = merchant.copy(presetKey = "avito", isCustom = false)

        viewModel.update(preset) shouldBe true

        val slot = slot<Merchant>()
        coVerify { merchantRepository.update(capture(slot)) }
        slot.captured.isCustom shouldBe false
        slot.captured.presetKey shouldBe "avito"
    }
}
