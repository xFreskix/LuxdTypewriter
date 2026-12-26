package io.github.xfreskix.luxdtypewriter.blueprint

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class AnswerPlannerTest {

    private fun plan(answerCount: Int, rows: Int) =
        planAnswerSets(answerCount, rows).map { it.answers to it.navigation }

    @Test
    fun `answers that fit need no navigation`() {
        assertEquals(listOf(listOf(1, 2, 3) to AnswerNavigation.NONE), plan(answerCount = 3, rows = 3))
    }

    @Test
    fun `a long list keeps one row for the navigation answer`() {
        val expected = listOf(
            listOf(1, 2) to AnswerNavigation.MORE,
            listOf(3, 4) to AnswerNavigation.MORE,
            listOf(5) to AnswerNavigation.BACK,
        )
        assertEquals(expected, plan(answerCount = 5, rows = 3))
    }

    @Test
    fun `only a single row cannot be paged`() {
        assertTrue(cannotPageAnswers(answerCount = 2, rows = 1))
        assertFalse(cannotPageAnswers(answerCount = 1, rows = 1))
        assertFalse(cannotPageAnswers(answerCount = 9, rows = 2))
    }

    @Test
    fun `an impossible plan is rejected`() {
        assertThrows<IllegalArgumentException> { planAnswerSets(answerCount = 0, rows = 3) }
        assertThrows<IllegalArgumentException> { planAnswerSets(answerCount = 2, rows = 1) }
    }
}
