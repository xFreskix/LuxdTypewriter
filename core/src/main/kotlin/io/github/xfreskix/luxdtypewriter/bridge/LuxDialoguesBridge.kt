package io.github.xfreskix.luxdtypewriter.bridge

import com.typewritermc.core.extension.annotations.Singleton
import com.typewritermc.core.utils.switchContext
import com.typewritermc.engine.paper.utils.Sync
import io.github.xfreskix.luxdtypewriter.blueprint.DialogueBlueprint
import io.github.xfreskix.luxdtypewriter.util.LuxLogger
import kotlinx.coroutines.Dispatchers
import org.aselstudios.luxdialoguesapi.DialogueProvider
import org.bukkit.Location
import org.bukkit.entity.Player

/**
 * [LuxBridge] backed by the LuxDialogues API. Writes run on the main thread;
 * every failure is logged and turned into a neutral result.
 */
@Singleton
class LuxDialoguesBridge(
    private val connection: LuxDialoguesConnection,
    private val tracker: LuxDialoguesTracker,
) : LuxBridge {

    override val availability: LuxAvailability get() = connection.availability

    override suspend fun open(player: Player, dialogue: DialogueBlueprint, pageId: String): OpenResult =
        onMainThread(player, "open", OpenResult.UNAVAILABLE, OpenResult.FAILED) { provider ->
            val luxDialogue = dialogue.toLuxDialogue()
            provider.show(
                player,
                redirect = { redirectDialogue(player, luxDialogue, pageId) },
                send = { sendDialogue(player, luxDialogue, pageId) },
            )
        }

    override suspend fun openById(player: Player, dialogueId: String, pageId: String?): OpenResult =
        onMainThread(player, "openById", OpenResult.UNAVAILABLE, OpenResult.FAILED) { provider ->
            val inDialogue = provider.isInDialogue(player) == true
            val redirectPage = if (inDialogue) pageId ?: redirectPage(provider, dialogueId) else null
            if (inDialogue && redirectPage == null) {
                // Closing starts the command cooldown; the next try is a fresh open.
                provider.clearDialogue(player)
                return@onMainThread OpenResult.COOLDOWN
            }
            provider.show(
                player,
                redirect = { redirectDialogue(player, dialogueId, redirectPage) },
                send = {
                    if (pageId == null) sendDialogue(player, dialogueId)
                    else sendDialogue(player, dialogueId, pageId)
                },
            )
        }

    /** Replaces an open dialogue in place; the command cooldown only blocks fresh ones. */
    private inline fun DialogueProvider.show(
        player: Player,
        redirect: DialogueProvider.() -> Unit,
        send: DialogueProvider.() -> Unit,
    ): OpenResult {
        if (isInDialogue(player) == true) {
            redirect()
            return OpenResult.OPENED
        }
        if (isInCommandCooldown(player) == true) return OpenResult.COOLDOWN
        tracker.watch(player)
        send()
        return OpenResult.OPENED
    }

    override suspend fun clear(player: Player): Boolean =
        onMainThread(player, "clear", false, false) { provider ->
            provider.clearDialogue(player)
            true
        }

    override suspend fun clearIfShowing(player: Player, dialogueId: String): Boolean =
        onMainThread(player, "clearIfShowing", false, false) { provider ->
            if (provider.getDialogue(player)?.dialogueID == dialogueId) provider.clearDialogue(player)
            true
        }

    override suspend fun advance(player: Player): Boolean =
        onMainThread(player, "advance", false, false) { provider ->
            provider.triggerInteraction(player)
            true
        }

    override suspend fun interactIfUnchanged(
        player: Player,
        dialogueId: String,
        pageId: String,
        typing: Boolean,
        guard: () -> Boolean,
    ): Boolean = onMainThread(player, "interactIfUnchanged", false, false) { provider ->
        val unchanged = guard() &&
            provider.getDialogue(player)?.dialogueID == dialogueId &&
            provider.getCurrentPage(player)?.id == pageId &&
            (provider.isTyping(player) == true) == typing
        if (unchanged) provider.triggerInteraction(player)
        unchanged
    }

    override suspend fun focusIfShowing(player: Player, dialogueId: String, target: () -> Location?): Boolean =
        onMainThread(player, "focusIfShowing", false, false) { provider ->
            if (provider.getDialogue(player)?.dialogueID != dialogueId) return@onMainThread false
            val location = target() ?: return@onMainThread false
            provider.focusLocation(player, location)
            true
        }

    override fun view(player: Player): DialogueView = tracker.view(player)

    override suspend fun refreshView(player: Player): DialogueView =
        Dispatchers.Sync.switchContext { tracker.refresh(player) }

    override fun hasDialogue(dialogueId: String): Boolean =
        query("hasDialogue", false) { it.getDialogueById(dialogueId) != null }

    override fun hasPage(dialogueId: String, pageId: String): Boolean =
        query("hasPage", false) { provider ->
            provider.getDialogueById(dialogueId)?.pages?.values?.any { it.id == pageId } == true
        }

    /** The page to redirect to, or `null` if only a fresh open can resolve the `start-page` of [dialogueId]. */
    private fun redirectPage(provider: DialogueProvider, dialogueId: String): String? {
        val dialogue = provider.getDialogueById(dialogueId)
            ?: error("LuxDialogues has no dialogue '$dialogueId' to redirect to.")
        return fixedStartPage(dialogue.startPage, dialogue.pages.values.map { it.id })
    }

    private suspend inline fun <T> onMainThread(
        player: Player,
        operation: String,
        unavailable: T,
        failed: T,
        crossinline block: (DialogueProvider) -> T,
    ): T {
        val provider = connection.provider ?: run {
            LuxLogger.warnLuxUnavailable()
            return unavailable
        }
        return Dispatchers.Sync.switchContext {
            val result = runCatching { block(provider) }.getOrElse { failure ->
                LuxLogger.error("LuxDialogues threw while performing '$operation'.", failure)
                failed
            }
            tracker.refresh(player)
            result
        }
    }

    private inline fun <T> query(operation: String, fallback: T, block: (DialogueProvider) -> T): T {
        val provider = connection.provider ?: run {
            LuxLogger.warnLuxUnavailable()
            return fallback
        }
        return runCatching { block(provider) }.getOrElse { failure ->
            LuxLogger.error("LuxDialogues threw while reading '$operation'.", failure)
            fallback
        }
    }
}
