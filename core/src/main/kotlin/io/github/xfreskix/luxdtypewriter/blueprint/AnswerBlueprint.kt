package io.github.xfreskix.luxdtypewriter.blueprint

/** @param goToPageId only for navigation answers; real ones end the dialogue. */
class AnswerBlueprint(
    val id: String,
    val text: String,
    val replyMessages: List<String> = emptyList(),
    val goToPageId: String? = null,
    val onChosen: (() -> Unit)? = null,
)
