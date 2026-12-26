package io.github.xfreskix.luxdtypewriter.blueprint

import io.github.xfreskix.luxdtypewriter.style.LuxStyleEntry
import io.github.xfreskix.luxdtypewriter.style.StyleResolver
import io.github.xfreskix.luxdtypewriter.text.TextLayout
import io.github.xfreskix.luxdtypewriter.text.TypingSafeFormat

/** Fits text to the box of a style. */
object LineRenderer {

    /** [text] wrapped and in the text format of [style]. */
    fun lines(text: String, style: LuxStyleEntry): List<String> {
        val format = style.behaviour.textFormat
        val baseColor = StyleResolver.dialogueTextColor(style)
        return TextLayout.layout(smallCaps(text, style), StyleResolver.lineWidth(style))
            .map { TypingSafeFormat.apply(format, it, baseColor) }
    }

    /** [text] in one line; [onShortened] runs when it did not fit. */
    fun answer(text: String, style: LuxStyleEntry, onShortened: () -> Unit = {}): String {
        val full = smallCaps(text, style)
        return TextLayout.fit(full, StyleResolver.answerWidth(style)).also { if (it != full) onShortened() }
    }

    private fun smallCaps(text: String, style: LuxStyleEntry): String =
        if (style.behaviour.smallCaps) TextLayout.toSmallCaps(text) else text
}
