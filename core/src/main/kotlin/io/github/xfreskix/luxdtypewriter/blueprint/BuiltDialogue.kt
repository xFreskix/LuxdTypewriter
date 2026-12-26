package io.github.xfreskix.luxdtypewriter.blueprint

import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxAnswer

/**
 * @param answers the answers offered to this player, in order.
 * @param pageCount pages until the question, without the extra pages of a long answer list.
 * @param answerTexts the texts of [answers] without formatting.
 */
class BuiltDialogue(
    val blueprint: DialogueBlueprint,
    val answers: List<LuxAnswer>,
    val pageCount: Int,
    val answerTexts: List<String>,
)
