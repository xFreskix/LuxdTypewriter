package io.github.xfreskix.luxdtypewriter.blueprint

import com.typewritermc.core.extension.annotations.Singleton
import com.typewritermc.core.interaction.InteractionContext
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxDialogueSource
import org.bukkit.entity.Player

/** Turns a dialogue entry into what one player sees. */
@Singleton
class LuxDialogueFactory {
    fun build(
        source: LuxDialogueSource,
        player: Player,
        context: InteractionContext?,
        dialogueId: String,
        speakerDisplayName: String,
        callbacks: DialogueCallbacks,
    ): BuiltDialogue = DialogueComposer(source, player, context, callbacks).compose(dialogueId, speakerDisplayName)
}
