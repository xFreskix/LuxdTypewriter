package io.github.xfreskix.luxdtypewriter.blueprint

import io.github.xfreskix.luxdtypewriter.style.LuxStyleEntry
import io.github.xfreskix.luxdtypewriter.text.TextResolver
import org.bukkit.entity.Player

/** Dialogues of a single page, without answers or callbacks. */
object SimpleDialogueBuilder {

    fun singlePage(
        player: Player,
        dialogueId: String,
        style: LuxStyleEntry,
        speakerName: String,
        text: String,
    ): DialogueBlueprint {
        val page = PageBlueprint(
            id = PageIds.FIRST,
            lines = LineRenderer.lines(TextResolver.resolve(text, player), style),
            typingLine = TextResolver.resolve(style.defaultTypingLine, player),
            steadyLine = TextResolver.resolve(style.defaultSteadyLine, player),
        )
        return DialogueBlueprint(dialogueId, style, TextResolver.resolve(speakerName, player), listOf(page))
    }
}
