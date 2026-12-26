package io.github.xfreskix.luxdtypewriter.entries.dialogue

import com.typewritermc.core.interaction.InteractionContext
import com.typewritermc.core.utils.UntickedAsync
import com.typewritermc.core.utils.launch
import com.typewritermc.engine.paper.entry.Modifier
import com.typewritermc.engine.paper.entry.dialogue.MessengerState
import com.typewritermc.engine.paper.entry.entries.EventTrigger
import io.github.xfreskix.luxdtypewriter.LuxServices
import io.github.xfreskix.luxdtypewriter.blueprint.BuiltDialogue
import io.github.xfreskix.luxdtypewriter.blueprint.DialogueCallbacks
import io.github.xfreskix.luxdtypewriter.blueprint.PageIds
import io.github.xfreskix.luxdtypewriter.bridge.DialogueView
import io.github.xfreskix.luxdtypewriter.session.CompletionPolicy
import io.github.xfreskix.luxdtypewriter.session.LuxSession
import io.github.xfreskix.luxdtypewriter.util.LuxLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import org.bukkit.entity.Player
import kotlin.time.Duration.Companion.milliseconds

/**
 * Messenger of generated dialogues (`lux_dialogue`, `lux_message`, `lux_option`).
 * The factory's [DialogueCallbacks] report every ending ([CompletionPolicy.EXPLICIT]).
 */
class LuxDialogueMessenger<E : LuxDialogueSource>(
    player: Player,
    context: InteractionContext,
    entry: E,
) : LuxMessenger<E>(player, context, entry), DialogueCallbacks {

    private val factory by lazy { LuxServices.factory }

    @Volatile
    private var built: BuiltDialogue? = null

    private val progress = DialogueProgress<LuxAnswer>()

    override val eventTriggers: List<EventTrigger>
        get() = entry.eventTriggers + progress.answer?.eventTriggers.orEmpty()

    override val modifiers: List<Modifier>
        get() = entry.modifiers + progress.answer?.modifiers.orEmpty()

    override fun acceptsInput(): Boolean = super.acceptsInput() && progress.answer == null

    override fun start() {
        val dialogueId = registry.generateDialogueId()
        Dispatchers.UntickedAsync.launch { open(dialogueId) }
    }

    private suspend fun open(dialogueId: String) {
        val result = runCatching {
            factory.build(entry, player, context, dialogueId, entry.speakerDisplayName.get(player, context), this)
        }.getOrElse { failure ->
            LuxLogger.error("Lux dialogue ${entry.label} could not be built, so its sequence was stopped.", failure)
            verdict = MessengerState.CANCELLED
            return
        }
        if (disposed) return
        built = result
        registry.claim(dialogueId, entry.id)

        val session = LuxSession(player.uniqueId, dialogueId, CompletionPolicy.EXPLICIT, this)
        val shown = show(session) { bridge.open(player, result.blueprint, PageIds.FIRST) }
        if (!shown) registry.forget(dialogueId)
        else if (result.blueprint.style.behaviour.npcFocus) focusSpeaker(dialogueId)
    }

    private suspend fun focusSpeaker(dialogueId: String) {
        val focused = bridge.focusIfShowing(player, dialogueId) { speakerEyeLocation(player) }
        LuxLogger.trace(player) { "focus: '$dialogueId' focused=$focused" }
    }

    override val neverShownWarning: String
        get() = "LuxDialogues accepted Lux dialogue ${entry.label} but never showed it, so its sequence was " +
            "stopped. Another plugin may own the dialogue window; '/tw luxtw trace' shows each step."

    override val cooldownWarning: String
        get() = "Lux dialogue ${entry.label} could not open while the player was on the LuxDialogues command " +
            "cooldown, so its sequence was stopped. Lower 'command-cooldown' in the LuxDialogues config."

    override fun followWindow(session: LuxSession) {
        if (progress.answer != null) {
            registry.complete(session)
        } else if (bridge.view(player) == DialogueView.None) {
            if (reachedTheEnd()) registry.complete(session) else registry.abort(session)
        }
    }

    private fun reachedTheEnd(): Boolean {
        val built = built ?: return false
        if (built.answers.isNotEmpty()) return false
        return progress.lastPage == 0 || progress.lastPage >= built.pageCount
    }

    override fun release(session: LuxSession) {
        Dispatchers.UntickedAsync.launch {
            // Gives the next entry a moment to take over the open window.
            delay(HANDOVER_GRACE)
            closeSession(session)
        }
    }

    override fun onAnswerChosen(index: Int, answer: LuxAnswer) {
        if (disposed) return
        val result = checkNotNull(built) { "Lux dialogue '${entry.id}' reported an answer before it was built." }
        val kept = progress.choose(answer) {
            context[entry, LuxDialogueContextKeys.SELECTED_ANSWER] = index
            context[entry, LuxDialogueContextKeys.SELECTED_ANSWER_TEXT] = result.answerTexts[index - 1]
        }
        if (kept) session?.markAnswered(index.toString())
    }

    override fun onReachedEnding() {
        session?.markCompleting()
    }

    override fun onPageReached(renderedPage: Int, authoredPage: Int) {
        if (disposed) return
        progress.reach(renderedPage) { context[entry, LuxDialogueContextKeys.LAST_PAGE] = authoredPage }
        session?.markPageChanged(PageIds.of(renderedPage))
    }

    override fun onEnded(session: LuxSession, completed: Boolean) {
        LuxLogger.trace(player) { "ended: completed=$completed answered=${progress.answer != null} disposed=$disposed" }
        if (disposed) return
        verdict = if (!completed && progress.answer == null) MessengerState.CANCELLED else MessengerState.FINISHED
    }

    private companion object {
        val HANDOVER_GRACE = 100.milliseconds
    }
}
