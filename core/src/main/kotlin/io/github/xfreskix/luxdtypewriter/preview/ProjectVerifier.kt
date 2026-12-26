package io.github.xfreskix.luxdtypewriter.preview

import com.typewritermc.core.entries.Query
import io.github.xfreskix.luxdtypewriter.LuxServices
import io.github.xfreskix.luxdtypewriter.entries.action.LuxRedirectDialogueEntry
import io.github.xfreskix.luxdtypewriter.entries.cinematic.LuxDialogueCinematicEntry
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxDialogueEntry
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxDialogueRefEntry
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxDialogueSource
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxMessageEntry
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxOptionEntry
import io.github.xfreskix.luxdtypewriter.style.LuxStyleEntry

/** `/tw luxtw verify`: runs every check on the entries of the project. */
object ProjectVerifier {

    fun verify(): VerifyReport {
        val styles = Query.find<LuxStyleEntry>().toList()
        val references = Query.find<LuxDialogueRefEntry>().toList()
        val redirects = Query.find<LuxRedirectDialogueEntry>().toList()
        val cinematics = Query.find<LuxDialogueCinematicEntry>().toList()
        val dialogues: List<LuxDialogueSource> = buildList {
            addAll(Query.find<LuxDialogueEntry>())
            addAll(Query.find<LuxMessageEntry>())
            addAll(Query.find<LuxOptionEntry>())
        }

        val availability = LuxServices.bridge.availability
        val problems = buildList {
            addAll(availabilityProblems(availability))
            styles.forEach { addAll(soundProblems(it)) }
            dialogues.forEach { addAll(dialogueProblems(it)) }
            (dialogues + references).forEach { addAll(citizensSpeakerProblems(it)) }
            references.forEach { addAll(yamlProblems(it, it.dialogueId, it.page, availability)) }
            redirects.forEach { addAll(yamlProblems(it, it.dialogueId, it.page, availability)) }
            cinematics.forEach { addAll(missingStyleProblems(it, it.style)) }
        }
        val checked = styles.size + dialogues.size + references.size + redirects.size + cinematics.size
        return VerifyReport(checked, problems)
    }
}
