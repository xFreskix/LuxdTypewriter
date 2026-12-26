package io.github.xfreskix.luxdtypewriter.preview

import com.typewritermc.core.extension.annotations.TypewriterCommand
import com.typewritermc.engine.paper.command.dsl.*
import com.typewritermc.engine.paper.utils.msg
import io.github.xfreskix.luxdtypewriter.util.LuxLogger
import io.papermc.paper.command.brigadier.CommandSourceStack

private const val DEBUG_PERMISSION = "luxdtypewriter.debug"

private const val USAGE = "<white>LuxdTypewriter commands:\n" +
    "<gray>/tw luxtw preview <entry> <white>- show a dialogue without running it\n" +
    "<gray>/tw luxtw verify <white>- check the project for problems\n" +
    "<gray>/tw luxtw debug <white>- show LuxDialogues, Citizens and your session\n" +
    "<gray>/tw luxtw trace <white>- log your dialogues to the console"

/** `/tw luxtw`: preview, trace, verify and debug. */
@TypewriterCommand
fun CommandTree.luxdTypewriterCommand() = literal("luxtw") {
    withPermission("luxdtypewriter.command")
    executes { sender.msg(USAGE) }

    previewCommand()
    traceCommand()
    verifyCommand()
    debugCommand()
}

private fun DslCommandTree<CommandSourceStack, *>.traceCommand() = literal("trace") {
    withPermission(DEBUG_PERMISSION)
    executePlayer { player ->
        sender.msg(
            if (LuxLogger.toggleTrace(player.uniqueId)) {
                "<green>Tracing on for you.<gray> Every stage of your own dialogues and clicks now reports " +
                    "to the console. Run this again to turn it off."
            } else {
                "<yellow>Tracing off for you."
            },
        )
    }
}

private fun DslCommandTree<CommandSourceStack, *>.verifyCommand() = literal("verify") {
    withPermission(DEBUG_PERMISSION)
    executes { sender.msg(ProjectVerifier.verify().describe()) }
}

private fun DslCommandTree<CommandSourceStack, *>.debugCommand() = literal("debug") {
    withPermission(DEBUG_PERMISSION)
    executePlayer { player -> sender.msg(debugReport(player)) }
}
