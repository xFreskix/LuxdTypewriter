package io.github.xfreskix.luxdtypewriter.preview

import com.typewritermc.core.utils.UntickedAsync
import com.typewritermc.core.utils.launch
import com.typewritermc.engine.paper.command.dsl.*
import com.typewritermc.engine.paper.entry.entries.DialogueEntry
import com.typewritermc.engine.paper.utils.msg
import io.github.xfreskix.luxdtypewriter.LuxServices
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxDialogueSource
import io.papermc.paper.command.brigadier.CommandSourceStack
import kotlinx.coroutines.Dispatchers
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/** `/tw luxtw preview <entry>` */
internal fun DslCommandTree<CommandSourceStack, *>.previewCommand() = literal("preview") {
    withPermission("luxdtypewriter.preview")
    entry<DialogueEntry>("dialogue", filter = { it is LuxDialogueSource }) { dialogue ->
        executePlayer { player -> openPreview(sender, player, dialogue()) }
    }
}

private fun openPreview(sender: CommandSender, player: Player, entry: DialogueEntry) {
    if (entry !is LuxDialogueSource) {
        sender.msg("<red>That entry is not a LuxdTypewriter dialogue.")
        return
    }
    sender.msg("<gray>Opening a preview of <white>${entry.name}<gray>...")
    val speakerName = entry.speaker.get()?.displayName?.get(player).orEmpty()
    val sandbox = LuxServices.sandbox
    Dispatchers.UntickedAsync.launch {
        sandbox.preview(entry, player, speakerName).failureMessage?.let { sender.msg("<red>$it") }
    }
}
