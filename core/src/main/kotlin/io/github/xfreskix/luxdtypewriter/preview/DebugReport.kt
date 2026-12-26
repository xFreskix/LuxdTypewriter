package io.github.xfreskix.luxdtypewriter.preview

import io.github.xfreskix.luxdtypewriter.LuxServices
import io.github.xfreskix.luxdtypewriter.citizens.CitizensSupport
import io.github.xfreskix.luxdtypewriter.session.LuxSession
import io.github.xfreskix.luxdtypewriter.style.LuxPackLayout
import org.bukkit.entity.Player

private val SEPARATOR = "<gray><st>${" ".repeat(30)}</st>"

/** What `/tw luxtw debug` shows to [player]. */
internal fun debugReport(player: Player): String {
    val registry = LuxServices.registry
    return listOf(
        SEPARATOR,
        "<white><b>LuxdTypewriter debug</b>",
        "<gray>LuxDialogues: <white>${LuxServices.bridge.availability}",
        "<gray>Citizens support: <white>${CitizensSupport.status.description}",
        "<gray>Pack layout: <white>${LuxPackLayout.dialogueLines ?: "?"} text rows, " +
            "${LuxPackLayout.answerLines ?: "?"} answer rows",
        "<gray>Active sessions on server: <white>${registry.activeCount}",
        describe(registry.find(player)),
        SEPARATOR,
    ).joinToString("\n")
}

private fun describe(session: LuxSession?): String {
    if (session == null) return "<gray>Your session: <yellow>none"
    return listOf(
        "<gray>Your session:",
        "  <gray>state: <white>${session.state}",
        "  <gray>dialogue: <white>${session.dialogueId}",
        "  <gray>page: <white>${session.currentPageId ?: "-"}",
        "  <gray>last answer: <white>${session.lastAnswerId ?: "-"}",
    ).joinToString("\n")
}
