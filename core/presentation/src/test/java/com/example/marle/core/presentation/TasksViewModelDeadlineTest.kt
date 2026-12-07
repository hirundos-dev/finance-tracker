package com.example.marle.core.presentation

import android.content.Context
import com.example.marle.core.common.EventHelper
import com.example.marle.data.Task
import com.example.marle.data.TaskRepository
import com.example.marle.data.TaskStatus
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
class TasksViewModelDeadlineTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var taskRepository: TaskRepository
    private lateinit var viewModel: TasksViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        taskRepository = mockk(relaxed = true)
        val context = mockk<Context>(relaxed = true)
        every { context.getString(any()) } returns "stub"
        every { taskRepository.onError } returns MutableSharedFlow()
        every { taskRepository.observeTasks() } returns flowOf(emptyList())
        viewModel = TasksViewModel(taskRepository, context, EventHelper())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `addTask persists deadline`() = runTest {
        viewModel.addTask(
            title = "Задача",
            status = TaskStatus.TODO,
            deadlineEpochDay = 20_135L
        )

        coVerify(exactly = 1) {
            taskRepository.insert(match { it.deadlineEpochDay == 20_135L })
        }
    }

    @Test
    fun `updateTask replaces deadline including clearing it`() = runTest {
        val existing = Task(id = 7L, title = "Старое", deadlineEpochDay = 20_000L)
        coEvery { taskRepository.getTaskById(7L) } returns existing

        viewModel.updateTask(
            id = 7L,
            title = "Новое",
            status = TaskStatus.TODO,
            deadlineEpochDay = null
        )

        coVerify(exactly = 1) {
            taskRepository.update(match { it.id == 7L && it.deadlineEpochDay == null })
        }
    }
}
