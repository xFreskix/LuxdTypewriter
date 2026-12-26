package io.github.xfreskix.luxdtypewriter.bridge

import com.typewritermc.engine.paper.utils.Color
import io.github.xfreskix.luxdtypewriter.blueprint.AnswerBlueprint
import io.github.xfreskix.luxdtypewriter.blueprint.DialogueBlueprint
import io.github.xfreskix.luxdtypewriter.blueprint.PageBlueprint
import io.github.xfreskix.luxdtypewriter.style.LuxBehaviour
import io.github.xfreskix.luxdtypewriter.style.LuxImageLayer
import io.github.xfreskix.luxdtypewriter.style.LuxNamePlate
import io.github.xfreskix.luxdtypewriter.style.LuxSound
import io.github.xfreskix.luxdtypewriter.style.LuxStyleEntry
import io.github.xfreskix.luxdtypewriter.style.SoundKeys
import io.github.xfreskix.luxdtypewriter.style.StockStyle
import io.github.xfreskix.luxdtypewriter.style.StyleResolver
import io.github.xfreskix.luxdtypewriter.text.TextLayout
import org.aselstudios.luxdialoguesapi.Builders.Answer
import org.aselstudios.luxdialoguesapi.Builders.Dialogue
import org.aselstudios.luxdialoguesapi.Builders.Page

// Converts blueprints into LuxDialogues builder objects.

/** A sound that plays nothing; LuxDialogues always plays one. */
private const val SILENT_KEY = "minecraft:intentionally_empty"

/** Timer action that follows the page's `goto` instead of closing. */
private const val FOLLOW_GOTO_ON_TIMER = "@triggerGoto"

internal fun DialogueBlueprint.toLuxDialogue(): Dialogue {
    val builder = Dialogue.Builder()
        .setDialogueID(id)
        // Typewriter drives the conversation; LuxDialogues only renders it.
        .setExternallyDriven(true)
        .applyStyle(style)
        .applySpeakerName(style, speakerName)
    pages.forEach { builder.addPage(it.toLuxPage()) }
    return builder.build()
}

private fun PageBlueprint.toLuxPage(): Page {
    val builder = Page.Builder().setID(id)
    lines.forEach { builder.addLine(it) }
    builder.setTypingInfoLine(typingLine)
    builder.setSteadyInfoLine(steadyLine)
    if (timerTicks > 0) builder.setTimer(timerTicks)
    if (followGotoOnTimer) builder.addTimerAction(FOLLOW_GOTO_ON_TIMER)
    // No goto on the last page: an empty list does not close the window cleanly.
    nextPageId?.let { builder.setGoTo(listOf(it)) }
    onShown?.let { callback -> builder.addPreCallback { callback() } }
    onFinished?.let { callback -> builder.addPostCallback { callback() } }
    preventExit?.let { builder.setPreventExit(it) }
    preventSkip?.let { builder.setPreventSkip(it) }
    answers.forEach { builder.addAnswer(it.toLuxAnswer()) }
    return builder.build()
}

private fun AnswerBlueprint.toLuxAnswer(): Answer {
    val builder = Answer.Builder()
        .setAnswerID(id)
        .setAnswerText(text)
    replyMessages.forEach { builder.addReplyMessage(it) }
    // Real answers have no goto: they end the dialogue and Typewriter branches.
    // An empty list would break LuxDialogues' answer callback.
    goToPageId?.let { builder.setGoTo(listOf(it)) }
    onChosen?.let { callback -> builder.addCallback { callback() } }
    return builder.build()
}

private fun Dialogue.Builder.applyStyle(style: LuxStyleEntry): Dialogue.Builder = this
    .applyImages(style)
    .applyNamePlate(style.namePlate)
    .applyTexts(style)
    .applySounds(style)
    .applyBehaviour(style.behaviour)
    .setDialogueSpeed(StyleResolver.typingTicksPerCharacter(style))

private fun Dialogue.Builder.applyImages(style: LuxStyleEntry): Dialogue.Builder = apply {
    val background = style.background
        .orStock(StockStyle.BACKGROUND_IMAGE, StockStyle.PARCHMENT, StockStyle.BACKGROUND_OFFSET)
    setDialogueBackgroundImage(background.image, background.tint, background.offset)

    val answerBackground = style.answerBackground
        .orStock(StockStyle.ANSWER_BACKGROUND_IMAGE, StockStyle.PARCHMENT, StockStyle.ANSWER_BACKGROUND_OFFSET)
    setAnswerBackgroundImage(answerBackground.image, answerBackground.tint, answerBackground.offset)

    val arrow = style.arrow.orStock(StockStyle.ARROW_IMAGE, StockStyle.LIME, StockStyle.ARROW_OFFSET)
    setArrowImage(arrow.image, arrow.tint, arrow.offset)

    val character = style.character
    if (character.image.isNotBlank()) {
        setCharacterImage(character.image, character.color.toLuxHex(), character.offset)
    }

    setFogImage(
        style.fog.image.ifBlank { StockStyle.FOG_IMAGE },
        StyleResolver.hexOrStock(style.fog.color, StockStyle.BLACK),
    )

    style.customImages.filter { it.image.isNotBlank() }.forEach {
        addCustomImage(it.image, it.offset, it.color.toLuxHex())
    }
}

/** The stock plate is used only when all three parts are blank. */
private fun Dialogue.Builder.applyNamePlate(plate: LuxNamePlate): Dialogue.Builder {
    val tint = StyleResolver.hexOrStock(plate.color, StockStyle.PARCHMENT)
    if (plate.startImage.isNotBlank() || plate.midImage.isNotBlank() || plate.endImage.isNotBlank()) {
        return setNameImage(plate.startImage, plate.midImage, plate.endImage, tint, plate.offset)
    }
    return setNameImage(
        StockStyle.NAME_START_IMAGE,
        StockStyle.NAME_MID_IMAGE,
        StockStyle.NAME_END_IMAGE,
        StockStyle.hex(StockStyle.PARCHMENT),
        StockStyle.NAME_PLATE_OFFSET,
    )
}

private fun Dialogue.Builder.applyTexts(style: LuxStyleEntry): Dialogue.Builder = apply {
    setDialogueText(
        StyleResolver.dialogueTextColor(style),
        style.dialogueText.offset.takeIf { it != 0 } ?: StockStyle.DIALOGUE_TEXT_OFFSET,
    )
    setAnswerText(
        StyleResolver.hexOrStock(style.answerText.color, StockStyle.INK),
        style.answerText.offset.takeIf { it != 0 } ?: StockStyle.ANSWER_TEXT_OFFSET,
        StyleResolver.hexOrStock(style.answerText.selectedColor, StockStyle.INK),
    )
    setInformationText(
        StyleResolver.hexOrStock(style.informationText.color, StockStyle.INK),
        style.informationText.offset,
    )
}

/** The name plate is sized from the raw string, so formatting is stripped. */
private fun Dialogue.Builder.applySpeakerName(style: LuxStyleEntry, displayName: String): Dialogue.Builder =
    setCharacterNameText(
        TextLayout.stripFormatting(displayName),
        StyleResolver.hexOrStock(style.characterNameText.color, StockStyle.INK),
        style.characterNameText.offset,
    )

private fun Dialogue.Builder.applySounds(style: LuxStyleEntry): Dialogue.Builder = apply {
    applySound(style.typingSound) { key, source, volume, pitch -> setTypingSound(key, source, volume, pitch) }
    applySound(style.selectionSound) { key, source, volume, pitch -> setSelectionSound(key, source, volume, pitch) }
}

private inline fun applySound(sound: LuxSound, setter: (String, String, Double, Double) -> Unit) {
    if (!SoundKeys.isPlayable(sound)) setter(SILENT_KEY, "MASTER", 0.0, 1.0)
    else setter(sound.key, sound.source.name, sound.volume, sound.pitch)
}

private fun Dialogue.Builder.applyBehaviour(behaviour: LuxBehaviour): Dialogue.Builder = apply {
    setRange(behaviour.range.takeIf { it > 0.0 } ?: StockStyle.RANGE)
    setEffect(behaviour.effect.apiValue)
    setAnswerNumbers(behaviour.answerNumbers)
    setPreventExit(behaviour.preventExit)
    setPreventSkip(behaviour.preventSkip)
    setNpcFocus(behaviour.npcFocus)
    behaviour.typingPreventExit.value?.let { setTypingPreventExit(it) }
    behaviour.steadyPreventExit.value?.let { setSteadyPreventExit(it) }
}

private class ResolvedLayer(val image: String, val tint: String, val offset: Int)

/** A blank image means the whole stock layer. */
private fun LuxImageLayer.orStock(stockImage: String, stockTint: Int, stockOffset: Int): ResolvedLayer =
    if (image.isBlank()) ResolvedLayer(stockImage, StockStyle.hex(stockTint), stockOffset)
    else ResolvedLayer(image, color.toLuxHex(), offset)

private fun Color.toLuxHex(): String = StockStyle.hex(color)
