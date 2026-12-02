package com.example.marle.data

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TaskRepositoryImplTest {

    private val dao = mockk<TaskDao>(relaxed = true)
    private val repository = TaskRepositoryImpl(dao)

    @Test
    fun `insert delegates to dao and returns id`() = runTest {
        val slot = slot<Task>()
        coEvery { dao.insert(capture(slot)) } returns 7L

        repository.insert(Task(title = "Купить молоко")) shouldBe 7L
        slot.captured.status shouldBe TaskStatus.TODO
    }

    @Test
    fun `setStatus passes current time to dao`() = runTest {
        val before = System.currentTimeMillis()

        repository.setStatus(listOf(3), TaskStatus.IDEA)

        coVerify(exactly = 1) {
            dao.setStatus(listOf(3), TaskStatus.IDEA, match { it in before..System.currentTimeMillis() })
        }
    }

    @Test
    fun `bulk methods delegate exact arguments`() = runTest {
        repository.setDone(listOf(1, 2), true)
        repository.setStatus(listOf(3), TaskStatus.IDEA)
        repository.deleteByIds(listOf(4, 5))

        coVerify { dao.setDone(listOf(1, 2), true) }
        coVerify { dao.setStatus(listOf(3), TaskStatus.IDEA, any()) }
        coVerify { dao.deleteByIds(listOf(4, 5)) }
    }

    @Test
    fun `clearAll delegates to dao`() = runTest {
        repository.clearAll()

        coVerify(exactly = 1) { dao.deleteAll() }
    }

    @Test
    fun `insertAll returns number of actually inserted tasks`() = runTest {
        coEvery { dao.insertAll(any()) } returns listOf(1L, -1L, 2L)

        repository.insertAll(listOf(Task(title = "a"), Task(title = "b"))) shouldBe 2
    }

    @Test
    fun `getAllOnce returns dao tasks`() = runTest {
        val tasks = listOf(Task(id = 1, title = "a"), Task(id = 2, title = "b"))
        coEvery { dao.getAllOnce() } returns tasks

        repository.getAllOnce() shouldBe tasks
    }

    @Test
    fun `write errors are rethrown after logging`() = runTest {
        coEvery { dao.insert(any()) } throws IllegalStateException("db locked")

        shouldThrow<IllegalStateException> { repository.insert(Task(title = "x")) }
    }
}
