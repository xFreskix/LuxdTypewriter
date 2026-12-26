package io.github.xfreskix.luxdtypewriter.preview

import io.github.xfreskix.luxdtypewriter.citizens.CitizensSupport

/** One problem found by [ProjectVerifier]. */
class VerifyProblem(val subject: String, val message: String)

class VerifyReport(val checkedEntries: Int, val problems: List<VerifyProblem>) {

    /** The report as a chat message. */
    fun describe(): String {
        val header = "<gray>LuxdTypewriter checked <white>$checkedEntries<gray> entries. " +
            "Citizens support: <white>${CitizensSupport.status.description}<gray>."
        if (problems.isEmpty()) return "$header\n<green>No problems found."
        val lines = problems.joinToString("\n") {
            "<gray>- <white>${escape(it.subject)}<gray> ${escape(it.message)}"
        }
        return "$header\n<yellow>${problems.size} problem(s) found:\n$lines"
    }

    /** Entry names are user text. */
    private fun escape(text: String) = text.replace("<", "\\<")
}
