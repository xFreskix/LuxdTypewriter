package io.github.xfreskix.luxdtypewriter.blueprint

/**
 * One page as LuxDialogues shows it.
 *
 * @param timerTicks 0 waits for the player.
 * @param nextPageId `null` on the last page.
 */
class PageBlueprint(
    val id: String,
    val lines: List<String>,
    val typingLine: String,
    val steadyLine: String,
    val timerTicks: Int = 0,
    val followGotoOnTimer: Boolean = false,
    val nextPageId: String? = null,
    val onShown: (() -> Unit)? = null,
    val onFinished: (() -> Unit)? = null,
    val preventExit: Boolean? = null,
    val preventSkip: Boolean? = null,
    val answers: List<AnswerBlueprint> = emptyList(),
)
