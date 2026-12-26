package io.github.xfreskix.luxdtypewriter.entries.dialogue

import com.typewritermc.core.interaction.InteractionContext
import com.typewritermc.core.utils.UntickedAsync
import com.typewritermc.core.utils.launch
import com.typewritermc.engine.paper.entry.dialogue.DialogueMessenger
import com.typewritermc.engine.paper.entry.dialogue.MessengerState
import com.typewritermc.engine.paper.entry.dialogue.TickContext
import com.typewritermc.engine.paper.entry.entries.DialogueEntry
import com.typewritermc.engine.paper.interaction.startBlockingActionBar
import com.typewritermc.engine.paper.interaction.stopBlockingActionBar
import io.github.xfreskix.luxdtypewriter.LuxServices
import io.github.xfreskix.luxdtypewriter.bridge.ClickIntent
import io.github.xfreskix.luxdtypewriter.bridge.DialogueView
import io.github.xfreskix.luxdtypewriter.bridge.LuxBridge
import io.github.xfreskix.luxdtypewriter.bridge.OpenResult
import io.github.xfreskix.luxdtypewriter.bridge.clickIntent
import io.github.xfreskix.luxdtypewriter.bridge.interactAfterNativeInput
import io.github.xfreskix.luxdtypewriter.bridge.openAndConfirm
import io.github.xfreskix.luxdtypewriter.session.LuxSession
import io.github.xfreskix.luxdtypewriter.session.LuxSessionListener
import io.github.xfreskix.luxdtypewriter.session.LuxSessionRegistry
import io.github.xfreskix.luxdtypewriter.util.LuxLogger
import kotlinx.coroutines.Dispatchers
import org.bukkit.entity.Player
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Shared base of both Lux messengers.
 *
 * - Action bar: LuxDialogues renders through it and Typewriter blocks it, so the
 *   block is lifted every tick and restored in [dispose] unless the interaction ended.
 * - Input: NPC clicks come from `LuxInteractionListener`; LuxDialogues performs them.
 * - State may only change on the main thread, so [verdict] is applied in [tick].
 */
abstract class LuxMessenger<E : DialogueEntry>(
    player: Player,
    context: InteractionContext,
    entry: E,
) : DialogueMessenger<E>(player, context, entry), LuxSessionListener {

    protected val bridge: LuxBridge by lazy { LuxServices.bridge }
    protected val registry: LuxSessionRegistry by lazy { LuxServices.registry }

    @Volatile
    protected var session: LuxSession? = null

    @Volatile
    private var dialogueSent = false

    @Volatile
    protected var disposed = false
        private set

    @Volatile
    protected var verdict: MessengerState? = null

    /** The interaction ended, as opposed to handing over to the next entry. */
    private var endRan = false

    /** Once the interaction listener delivers clicks, [animationComplete] is ignored. */
    @Volatile
    private var listenerOwnsInput = false

    /** One click on an NPC can be reported twice; the second report must not count as another click. */
    private val forwarding = AtomicBoolean()

    /** Typewriter's "next" signal: late and without a button, so only a fallback. */
    override var animationComplete: Boolean
        get() = false
        set(value) {
            if (value && !listenerOwnsInput) forwardClick(select = true)
        }

    override fun init() {
        super.init()
        if (!bridge.isAvailable) {
            LuxLogger.warnLuxUnavailable()
            state = MessengerState.CANCELLED
            return
        }
        start()
    }

    /** Called once LuxDialogues is known to be available. */
    protected abstract fun start()

    /** Logged when LuxDialogues accepts the dialogue but nothing appears. */
    protected abstract val neverShownWarning: String

    /** Logged when the command cooldown outlasts every retry. */
    protected abstract val cooldownWarning: String

    /** Registers [newSession] and shows its dialogue with [open]. Returns whether it is on screen. */
    protected suspend fun show(newSession: LuxSession, open: suspend () -> OpenResult): Boolean {
        session = newSession
        registry.open(newSession)

        val opened = bridge.openAndConfirm(player, newSession.dialogueId, open)
        if (opened != OpenResult.OPENED) {
            warnNotShown(opened)
            registry.abort(newSession)
            return false
        }
        if (disposed) {
            // The sequence moved on while the window was opening.
            closeSession(newSession)
            return false
        }
        dialogueSent = true
        return true
    }

    private fun warnNotShown(opened: OpenResult) = when (opened) {
        OpenResult.NOT_SHOWN -> LuxLogger.warnOnce(key = "never-shown-${entry.id}", message = neverShownWarning)
        OpenResult.COOLDOWN -> LuxLogger.warnOnce(key = "cooldown-${entry.id}", message = cooldownWarning)
        // Already reported by the bridge.
        OpenResult.OPENED, OpenResult.UNAVAILABLE, OpenResult.FAILED -> Unit
    }

    protected open fun acceptsInput(): Boolean = !disposed

    override fun onClick(session: LuxSession, select: Boolean) {
        if (session !== this.session) return
        listenerOwnsInput = true
        forwardClick(select)
    }

    private fun forwardClick(select: Boolean) {
        val session = session
        val view = bridge.view(player)
        val intent = clickIntent(view, select)
        LuxLogger.trace(player) { "click: select=$select intent=$intent sent=$dialogueSent disposed=$disposed" }
        if (!dialogueSent || session == null || !acceptsInput()) return
        if (intent == ClickIntent.NONE || view !is DialogueView.Open) return

        if (!forwarding.compareAndSet(false, true)) return
        Dispatchers.UntickedAsync.launch {
            val forwarded = try {
                bridge.interactAfterNativeInput(player, session.dialogueId, view) { acceptsInput() }
            } finally {
                forwarding.set(false)
            }
            LuxLogger.trace(player) {
                "click: '${session.dialogueId}' page=${view.pageId} intent=$intent forwarded=$forwarded"
            }
        }
    }

    override fun tick(context: TickContext) {
        super.tick(context)
        player.stopBlockingActionBar()
        if (state != MessengerState.RUNNING) return
        val session = session
        if (dialogueSent && session != null) followWindow(session)
        verdict?.let { state = it }
    }

    /** Ends [session] when the conversation is over. */
    protected abstract fun followWindow(session: LuxSession)

    override fun end() {
        endRan = true
        super.end()
    }

    override fun dispose() {
        super.dispose()
        disposed = true
        if (!endRan) player.startBlockingActionBar()
        session?.let { release(it) }
    }

    /** Called from [dispose]; must leave a window the next entry took over. */
    protected abstract fun release(session: LuxSession)

    /** Ends [session] as aborted by us and closes its window if still shown. */
    protected suspend fun closeSession(session: LuxSession) {
        registry.abort(session)
        bridge.clearIfShowing(player, session.dialogueId)
    }
}
