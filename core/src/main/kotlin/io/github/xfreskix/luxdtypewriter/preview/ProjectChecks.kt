package io.github.xfreskix.luxdtypewriter.preview

import com.typewritermc.core.entries.Entry
import com.typewritermc.core.entries.Ref
import com.typewritermc.engine.paper.entry.entries.DialogueEntry
import io.github.xfreskix.luxdtypewriter.LuxServices
import io.github.xfreskix.luxdtypewriter.blueprint.cannotPageAnswers
import io.github.xfreskix.luxdtypewriter.blueprint.hasPagesAfterQuestion
import io.github.xfreskix.luxdtypewriter.bridge.LuxAvailability
import io.github.xfreskix.luxdtypewriter.bridge.MINIMUM_LUX_VERSION
import io.github.xfreskix.luxdtypewriter.citizens.CitizensStatus
import io.github.xfreskix.luxdtypewriter.citizens.CitizensSupport
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxDialogueSource
import io.github.xfreskix.luxdtypewriter.style.LuxStyleEntry
import io.github.xfreskix.luxdtypewriter.style.SoundKeys
import io.github.xfreskix.luxdtypewriter.style.StyleResolver
import io.github.xfreskix.luxdtypewriter.util.LUX_PLUGIN_NAME

// The checks of `/tw luxtw verify`. Each returns the problems of one entry.

internal fun availabilityProblems(availability: LuxAvailability): List<VerifyProblem> = when (availability) {
    LuxAvailability.AVAILABLE -> emptyList()
    LuxAvailability.NOT_REGISTERED -> listOf(
        VerifyProblem(
            LUX_PLUGIN_NAME,
            "has not finished loading, so no Lux dialogue can open and YAML dialogues were not checked. " +
                "It waits for its resource pack provider (ItemsAdder, Nexo, Oraxen...) before it registers.",
        ),
    )
    LuxAvailability.OUTDATED -> listOf(
        VerifyProblem(
            LUX_PLUGIN_NAME,
            "is older than $MINIMUM_LUX_VERSION, so Lux dialogues stop their sequence and YAML dialogues " +
                "were not checked.",
        ),
    )
}

internal fun soundProblems(style: LuxStyleEntry): List<VerifyProblem> =
    listOf(style.typingSound, style.selectionSound)
        .filter { it.isEnabled && !SoundKeys.isValid(it.key) }
        .map {
            style.problem(
                "has the sound key '${it.key}', which Minecraft cannot play. Keys are lowercase and dot separated.",
            )
        }

internal fun dialogueProblems(source: LuxDialogueSource): List<VerifyProblem> = buildList {
    val pages = source.pages
    val questionIndex = pages.indexOfFirst { it.isQuestion }

    addAll(missingStyleProblems(source, source.style))
    if (pages.isEmpty()) add(source.problem("has no pages."))
    if (hasPagesAfterQuestion(pages.size, questionIndex)) {
        add(source.problem("has pages after its question, and they are never shown."))
    }
    val answers = pages.getOrNull(questionIndex)?.answers?.size ?: 0
    if (cannotPageAnswers(answers, StyleResolver.answerRows(StyleResolver.find(source.style)))) {
        add(source.problem("offers $answers answers but shows one answer row, so only the first is used."))
    }
}

internal fun citizensSpeakerProblems(entry: DialogueEntry): List<VerifyProblem> {
    val status = CitizensSupport.status
    if (status == CitizensStatus.ACTIVE) return emptyList()
    val speaker = entry.speaker.get() ?: return emptyList()
    if (!CitizensSupport.isReferenceNpc(speaker.javaClass.name)) return emptyList()
    return listOf(
        entry.problem("speaks through a Citizens NPC, but Citizens support is ${status.description}."),
    )
}

/** YAML ids can only be checked while LuxDialogues is available. */
internal fun yamlProblems(
    entry: Entry,
    dialogueId: String,
    page: String,
    availability: LuxAvailability,
): List<VerifyProblem> {
    val bridge = LuxServices.bridge
    val message = when {
        dialogueId.isBlank() -> "has no dialogue id."
        availability != LuxAvailability.AVAILABLE -> null
        !bridge.hasDialogue(dialogueId) ->
            "points at LuxDialogues dialogue '$dialogueId', which does not exist."
        page.isNotBlank() && !bridge.hasPage(dialogueId, page) ->
            "points at page '$page', which dialogue '$dialogueId' does not have."
        else -> null
    }
    return listOfNotNull(message?.let(entry::problem))
}

internal fun missingStyleProblems(entry: Entry, style: Ref<LuxStyleEntry>): List<VerifyProblem> {
    if (!StyleResolver.isMissing(style)) return emptyList()
    return listOf(entry.problem("points at a style that no longer exists; the stock look is used."))
}

private fun Entry.problem(message: String) = VerifyProblem("'$name' ($id)", message)
