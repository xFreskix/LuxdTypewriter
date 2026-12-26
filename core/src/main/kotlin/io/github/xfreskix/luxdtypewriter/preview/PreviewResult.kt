package io.github.xfreskix.luxdtypewriter.preview

/** @param failureMessage what the command tells the player, `null` when the preview opened. */
enum class PreviewResult(val failureMessage: String?) {
    OPENED(null),
    LUX_UNAVAILABLE("LuxDialogues is not available."),
    IN_CONVERSATION("Finish your current dialogue first."),
    COOLDOWN("LuxDialogues is on cooldown for you; try again."),
    FAILED("The preview could not be opened. Check the console."),
}
