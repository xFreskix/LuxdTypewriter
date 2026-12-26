package io.github.xfreskix.luxdtypewriter.blueprint

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PagePlannerTest {

    @Test
    fun `a long page continues in the next box`() {
        val plans = planPages(listOf(listOf("a", "b", "c"), listOf("d")), linesPerPage = 2)

        assertEquals(listOf(1, 1, 2), plans.map { it.authoredPage })
        assertEquals(listOf(listOf("a", "b"), listOf("c"), listOf("d")), plans.map { it.lines })
        assertEquals(listOf(false, false, true), plans.map { it.isLast })
    }

    @Test
    fun `a dialogue without lines is rejected`() {
        assertThrows<IllegalArgumentException> { planPages(emptyList(), linesPerPage = 5) }
        assertThrows<IllegalArgumentException> { planPages(listOf(emptyList()), linesPerPage = 5) }
        assertThrows<IllegalArgumentException> { planPages(listOf(listOf("a")), linesPerPage = 0) }
    }

    @Test
    fun `only pages behind the question are unreachable`() {
        assertTrue(hasPagesAfterQuestion(pageCount = 3, questionIndex = 1))
        assertFalse(hasPagesAfterQuestion(pageCount = 3, questionIndex = 2))
        assertFalse(hasPagesAfterQuestion(pageCount = 3, questionIndex = -1))
    }

    @Test
    fun `the timer starts after the text is typed`() {
        assertEquals(50, timer(autoAdvanceTicks = 20))
        assertEquals(90, timer(isSingleMessage = true))
        assertEquals(50, timer(autoAdvanceTicks = 20, isSingleMessage = true))
    }

    @Test
    fun `a page without a timer waits for the player`() {
        assertEquals(0, timer())
        assertEquals(0, timer(isSingleMessage = true, holdTicks = -1))
    }

    private fun timer(autoAdvanceTicks: Int = 0, isSingleMessage: Boolean = false, holdTicks: Int = 60) =
        pageTimerTicks(autoAdvanceTicks, isSingleMessage, holdTicks, typingTicks = 30)
}
