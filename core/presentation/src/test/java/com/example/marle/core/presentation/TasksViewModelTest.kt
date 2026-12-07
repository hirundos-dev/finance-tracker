package com.example.marle.core.presentation

import android.content.Context
import app.cash.turbine.test
import com.example.marle.core.common.EventHelper
import com.example.marle.core.common.SnackbarType
import com.example.marle.core.common.UiEvent
import com.example.marle.data.Task
import com.example.marle.data.TaskRepository
import com.example.marle.data.TaskStatus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var taskRepository: TaskRepository
    private lateinit var context: Context
    private lateinit var eventHelper: EventHelper
    private lateinit var onError: MutableSharedFlow<Unit>
    private lateinit var viewModel: TasksViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        taskRepository = mockk(relaxed = true)
        context = mockk(relaxed = true)

        every { context.getString(any()) } returns "stub"
        onError = MutableSharedFlow()
        every { taskRepository.onError } returns onError
        every { taskRepository.observeTasks() } returns flowOf(emptyList())

        eventHelper = EventHelper()
        viewModel = TasksViewModel(taskRepository, context, eventHelper)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `inProgressCount counts only active in-progress tasks`() = runTest {
        val tasks = listOf(
            Task(id = 1, title = "1", status = TaskStatus.IN_PROGRESS, isDone = true),
            Task(id = 2, title = "2", status = TaskStatus.IN_PROGRESS),
            Task(id = 3, title = "3", status = TaskStatus.TODO),
            Task(id = 4, title = "4", status = TaskStatus.IDEA),
            Task(id = 5, title = "5", status = TaskStatus.IN_PROGRESS)
        )
        every { taskRepository.observeTasks() } returns flowOf(tasks)
        val vm = TasksViewModel(taskRepository, context, eventHelper)

        vm.inProgressCount.test {
            awaitItem() shouldBe 2
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `inProgressCount is zero when tasks are not loaded`() = runTest {
        every { taskRepository.observeTasks() } returns MutableSharedFlow<List<Task>>()
        val vm = TasksViewModel(taskRepository, context, eventHelper)

        vm.inProgressCount.test {
            awaitItem() shouldBe 0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addTask trims title and skips blank`() = runTest {
        viewModel.addTask("  ", TaskStatus.TODO)
        coVerify(exactly = 0) { taskRepository.insert(any()) }

        viewModel.addTask("  Купить  ", TaskStatus.IDEA)
        coVerify(exactly = 1) {
            taskRepository.insert(match {
                it.title == "Купить" && it.status == TaskStatus.IDEA && !it.isDone
            })
        }
    }

    @Test
    fun `updateTask keeps isDone and timestamps when status is unchanged`() = runTest {
        val existing = Task(
            id = 1L,
            title = "Старое",
            status = TaskStatus.TODO,
            isDone = true,
            createdAtMillis = 123L,
            statusChangedAtMillis = 456L
        )
        coEvery { taskRepository.getTaskById(1L) } returns existing

        viewModel.updateTask(1L, "  Новое  ", TaskStatus.TODO)

        coVerify(exactly = 1) {
            taskRepository.update(existing.copy(title = "Новое"))
        }
        coVerify(exactly = 0) { taskRepository.insert(any()) }
    }

    @Test
    fun `updateTask resets statusChangedAtMillis when status changes`() = runTest {
        val existing = Task(
            id = 1L,
            title = "Старое",
            status = TaskStatus.TODO,
            createdAtMillis = 123L,
            statusChangedAtMillis = 456L
        )
        coEvery { taskRepository.getTaskById(1L) } returns existing
        val before = System.currentTimeMillis()

        viewModel.updateTask(1L, "Новое", TaskStatus.IN_PROGRESS)

        coVerify(exactly = 1) {
            taskRepository.update(match {
                it.title == "Новое" && it.status == TaskStatus.IN_PROGRESS &&
                    it.createdAtMillis == 123L && it.statusChangedAtMillis in before..System.currentTimeMillis()
            })
        }
        coVerify(exactly = 0) { taskRepository.insert(any()) }
    }

    @Test
    fun `addTask and updateTask persist optional fields`() = runTest {
        viewModel.addTask(
            title = "Задача",
            status = TaskStatus.IDEA,
            description = "  Описание  ",
            tag = "  Машина  "
        )
        coVerify(exactly = 1) {
            taskRepository.insert(match {
                it.description == "Описание" && it.tag == "Машина" &&
                    it.informerTitle == null && it.informerDescription == null
            })
        }

        coEvery { taskRepository.getTaskById(7L) } returns Task(
            id = 7L,
            title = "Старое",
            informerTitle = "Старый информер"
        )
        viewModel.updateTask(
            id = 7L,
            title = "Новое",
            status = TaskStatus.TODO,
            description = "Описание",
            tag = null
        )
        coVerify(exactly = 1) {
            taskRepository.update(match {
                it.id == 7L && it.title == "Новое" && it.status == TaskStatus.TODO &&
                    it.description == "Описание" && it.tag == null &&
                    it.informerTitle == "Старый информер"
            })
        }
    }

    @Test
    fun `toggleDone preserves status`() = runTest {
        val task = Task(id = 1L, title = "Задача", status = TaskStatus.IDEA)

        viewModel.toggleDone(task)
        coVerify(exactly = 1) { taskRepository.setDone(listOf(1L), true) }

        viewModel.toggleDone(task.copy(isDone = true))
        coVerify(exactly = 1) { taskRepository.setDone(listOf(1L), false) }
        coVerify(exactly = 0) { taskRepository.setStatus(any(), any()) }
        coVerify(exactly = 0) { taskRepository.update(any()) }
    }

    @Test
    fun `moveTasks preserves done flag via status-only update`() = runTest {
        viewModel.moveTasks(listOf(1L), TaskStatus.IDEA)

        coVerify(exactly = 1) { taskRepository.setStatus(listOf(1L), TaskStatus.IDEA) }
        coVerify(exactly = 0) { taskRepository.setDone(any(), any()) }
        coVerify(exactly = 0) { taskRepository.update(any()) }
    }

    @Test
    fun `empty bulk ids are no-op`() = runTest {
        viewModel.deleteTasks(emptyList())
        viewModel.setDone(emptyList(), true)
        viewModel.moveTasks(emptyList(), TaskStatus.TODO)

        coVerify(exactly = 0) { taskRepository.deleteByIds(any()) }
        coVerify(exactly = 0) { taskRepository.setDone(any(), any()) }
        coVerify(exactly = 0) { taskRepository.setStatus(any(), any()) }
    }

    @Test
    fun `repository error emits snackbar event`() = runTest {
        val errors = MutableSharedFlow<Unit>()
        every { taskRepository.onError } returns errors
        val vm = TasksViewModel(taskRepository, context, eventHelper)

        vm.events.test {
            errors.emit(Unit)

            val event = awaitItem()
            event.shouldBeInstanceOf<UiEvent.ShowSnackbar>()
            event.type shouldBe SnackbarType.ERROR
            cancelAndIgnoreRemainingEvents()
        }
    }
}
