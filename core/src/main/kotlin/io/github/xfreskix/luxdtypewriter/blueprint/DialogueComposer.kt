package io.github.xfreskix.luxdtypewriter.blueprint

import com.typewritermc.core.interaction.InteractionContext
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxDialogueSource
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxPage
import io.github.xfreskix.luxdtypewriter.entries.dialogue.label
import io.github.xfreskix.luxdtypewriter.style.StockStyle
import io.github.xfreskix.luxdtypewriter.style.StyleResolver
import io.github.xfreskix.luxdtypewriter.text.TextLayout
import io.github.xfreskix.luxdtypewriter.text.TextMetrics
import io.github.xfreskix.luxdtypewriter.text.TextResolver
import io.github.xfreskix.luxdtypewriter.util.LuxLogger
import org.bukkit.entity.Player

/** Builds the pages of one dialogue for one player; [AnswerComposer] builds the answers. */
internal class DialogueComposer(
    private val source: LuxDialogueSource,
    private val player: Player,
    private val context: InteractionContext?,
    private val callbacks: DialogueCallbacks,
) {
    private val style = StyleResolver.resolve(source.style)
    private val answerComposer = AnswerComposer(source, style, player, context, callbacks)

    fun compose(dialogueId: String, speakerDisplayName: String): BuiltDialogue {
        val pages = reachablePages()
        val answers = answerComposer.visibleAnswers(pages.last())
        val answerTexts = answers.map { TextResolver.resolve(it.text, player, context) }
        val linesPerPage = StyleResolver.linesPerPage(style)
        LuxLogger.trace(player) {
            "build: id='$dialogueId' style='${source.style.id.ifBlank { "(none)" }}' rows=$linesPerPage " +
                "answerRows=${StyleResolver.answerRows(style)} format=${style.behaviour.textFormat} " +
                "pages=${pages.size} answers=${answers.size}"
        }

        val plans = planPages(pages.map(::renderLines), linesPerPage)
        val blueprint = DialogueBlueprint(
            id = dialogueId,
            style = style,
            speakerName = TextResolver.resolve(speakerDisplayName, player),
            pages = pageBlueprints(pages, plans, answerComposer.answerSets(answers, answerTexts, plans.size)),
        )
        return BuiltDialogue(blueprint, answers, plans.size, answerTexts.map(TextLayout::stripFormatting))
    }

    /** The authored pages up to the question; an answer ends the dialogue. */
    private fun reachablePages(): List<LuxPage> {
        val pages = source.pages
        if (pages.isEmpty()) {
            LuxLogger.warnOnce(
                key = "empty-dialogue-${source.id}",
                message = "Lux dialogue ${source.label} has no pages, so it shows one empty page.",
            )
            return listOf(LuxPage())
        }
        val questionIndex = pages.indexOfFirst { it.isQuestion }
        if (!hasPagesAfterQuestion(pages.size, questionIndex)) return pages
        LuxLogger.warnOnce(
            key = "pages-after-question-${source.id}",
            message = "Lux dialogue ${source.label} has pages after its question, and they were dropped because " +
                "an answer ends the dialogue.",
        )
        return pages.subList(0, questionIndex + 1)
    }

    private fun renderLines(page: LuxPage): List<String> =
        page.lines.flatMap { LineRenderer.lines(TextResolver.resolve(it, player, context), style) }
            .ifEmpty { listOf(TextLayout.BLANK_LINE) }

    /** The first answer set goes on the last page; the others get a copy of that page each. */
    private fun pageBlueprints(
        pages: List<LuxPage>,
        plans: List<PagePlan>,
        answerSets: List<List<AnswerBlueprint>>,
    ): List<PageBlueprint> {
        val asksQuestion = answerSets.isNotEmpty()
        val isSingleMessage = pages.size == 1 && !asksQuestion
        val shown = plans + answerSets.drop(1).map { plans.last() }
        return shown.mapIndexed { index, plan ->
            val page = pages[plan.authoredPage - 1]
            val waitsForAnswer = asksQuestion && plan.authoredPage == pages.size
            pageBlueprint(
                page = page,
                plan = plan,
                renderedPage = index + 1,
                timerTicks = if (waitsForAnswer) 0 else timerTicks(page, plan, isSingleMessage),
                answers = answerSets.getOrElse(index - plans.lastIndex) { emptyList() },
            )
        }
    }

    private fun pageBlueprint(
        page: LuxPage,
        plan: PagePlan,
        renderedPage: Int,
        timerTicks: Int,
        answers: List<AnswerBlueprint>,
    ) = PageBlueprint(
        id = PageIds.of(renderedPage),
        lines = plan.lines,
        typingLine = TextResolver.resolve(page.typingLine.ifBlank { style.defaultTypingLine }, player),
        steadyLine = TextResolver.resolve(page.steadyLine.ifBlank { style.defaultSteadyLine }, player),
        timerTicks = timerTicks,
        followGotoOnTimer = timerTicks > 0 && !plan.isLast,
        nextPageId = if (plan.isLast) null else PageIds.of(renderedPage + 1),
        onShown = { callbacks.onPageReached(renderedPage, plan.authoredPage) },
        onFinished = if (plan.isLast && answers.isEmpty()) callbacks::onReachedEnding else null,
        preventExit = page.preventExit.value,
        preventSkip = page.preventSkip.value,
        answers = answers,
    )

    private fun timerTicks(page: LuxPage, plan: PagePlan, isSingleMessage: Boolean): Int = pageTimerTicks(
        autoAdvanceTicks = page.autoAdvanceTicks,
        isSingleMessage = isSingleMessage,
        holdTicks = style.behaviour.messageHoldTicks.takeIf { it != 0 } ?: StockStyle.MESSAGE_HOLD_TICKS,
        typingTicks = plan.lines.sumOf(TextMetrics::visibleLength) * StyleResolver.typingTicksPerCharacter(style) +
            plan.lines.sumOf(TextMetrics::pauseTicks),
    )
}
