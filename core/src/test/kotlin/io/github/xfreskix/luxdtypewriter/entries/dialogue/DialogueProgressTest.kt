package io.github.xfreskix.luxdtypewriter.entries.dialogue

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** LuxDialogues reports from several threads, sometimes the same answer twice. */
class DialogueProgressTest {

    private fun <T> atOnce(vararg tasks: () -> T): List<T> {
        val pool = Executors.newFixedThreadPool(tasks.size)
        val barrier = CyclicBarrier(tasks.size)
        try {
            return tasks.map { task -> pool.submit(Callable { barrier.await(); task() }) }.map { it.get() }
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `an answer reported twice at once is recorded once`() {
        repeat(200) {
            val progress = DialogueProgress<String>()
            val records = AtomicInteger()
            val choose = { progress.choose("yes") { records.incrementAndGet(); Thread.sleep(0, 1000) } }

            assertEquals(1, atOnce(choose, choose).count { it })
            assertEquals(1, records.get())
            assertEquals("yes", progress.answer)
        }
    }

    @Test
    fun `a page and an answer are never recorded at the same time`() {
        repeat(200) {
            val progress = DialogueProgress<String>()
            val inside = AtomicInteger()
            val record = { check(inside.incrementAndGet() == 1); Thread.sleep(0, 1000); inside.decrementAndGet(); Unit }

            atOnce<Any>({ progress.reach(2, record) }, { progress.choose("yes", record) })
        }
    }

    @Test
    fun `the answer is visible only after it was recorded`() {
        val progress = DialogueProgress<String>()
        assertTrue(progress.choose("yes") { assertEquals(null, progress.answer) })
        assertFalse(progress.choose("no") { error("recorded twice") })
        assertEquals("yes", progress.answer)
    }

    @Test
    fun `going back keeps the furthest page`() {
        val progress = DialogueProgress<String>()
        val recorded = mutableListOf<Int>()
        listOf(1, 2, 1).forEach { page -> progress.reach(page) { recorded += page } }
        assertEquals(2, progress.lastPage)
        assertEquals(listOf(1, 2, 1), recorded)
    }
}
