package io.github.xfreskix.luxdtypewriter.bridge

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class BridgeLogicTest {

    @Test
    fun `lux versions are compared numerically`() {
        assertTrue(isSupportedLuxVersion("4.1.3"))
        assertTrue(isSupportedLuxVersion("4.1.10"))
        assertTrue(isSupportedLuxVersion("4.2"))
        assertTrue(isSupportedLuxVersion("5.0.0-SNAPSHOT"))
        assertFalse(isSupportedLuxVersion("4.1.2"))
        assertFalse(isSupportedLuxVersion("4.0.0"))
        assertFalse(isSupportedLuxVersion("dev"))
    }

    private fun open(page: String? = "p1", answers: Boolean = false, typing: Boolean = false) =
        DialogueView.Open("1", page, answers, typing, 0)

    @Test
    fun `a click skips typing, turns pages and confirms answers only with select`() {
        assertEquals(ClickIntent.SKIP, clickIntent(open(typing = true), select = false))
        assertEquals(ClickIntent.TURN, clickIntent(open(), select = false))
        assertEquals(ClickIntent.CONFIRM, clickIntent(open(answers = true), select = true))
        assertEquals(ClickIntent.NONE, clickIntent(open(answers = true), select = false))
        assertEquals(ClickIntent.NONE, clickIntent(open(page = null), select = true))
        assertEquals(ClickIntent.NONE, clickIntent(DialogueView.None, select = true))
    }

    @Test
    fun `only dialogue or page changes count as moving`() {
        assertFalse(hasMoved(open(), open(typing = true)))
        assertTrue(hasMoved(open(), open(page = "p2")))
        assertTrue(hasMoved(DialogueView.None, open()))
        assertFalse(hasMoved(DialogueView.None, DialogueView.None))
    }

    @Test
    fun `an id filter accepts its dialogue, and a blank one accepts any`() {
        assertTrue(open().matches("1"))
        assertFalse(open().matches("2"))
        assertTrue(open().matches(""))
        assertFalse(DialogueView.None.matches(""))
        assertFalse(DialogueView.Unknown.matches("1"))
    }

    @Test
    fun `a dialogue starts on its start-page`() {
        assertEquals("buy", fixedStartPage(listOf("buy"), listOf("intro", "buy")))
    }

    @Test
    fun `a dialogue without a usable start-page starts on its first page`() {
        assertEquals("intro", fixedStartPage(null, listOf("intro", "buy")))
        assertEquals("intro", fixedStartPage(emptyList(), listOf("intro", "buy")))
        assertEquals("intro", fixedStartPage(listOf("missing"), listOf("intro", "buy")))
    }

    @Test
    fun `a conditional start-page is left to LuxDialogues`() {
        assertNull(fixedStartPage(listOf("@condition.%player_level%>=10 vip", "intro"), listOf("vip", "intro")))
        assertNull(fixedStartPage(listOf("missing", "@condition.%player_level%>=10 vip"), listOf("vip")))
    }

    @Test
    fun `conditions after a usable page are never reached`() {
        assertEquals("intro", fixedStartPage(listOf("intro", "@condition.%player_level%>=10 vip"), listOf("vip", "intro")))
    }

    @Test
    fun `a dialogue without pages has no start page to use`() {
        assertThrows<IllegalStateException> { fixedStartPage(null, emptyList()) }
    }
}
