package io.github.xfreskix.luxdtypewriter.blueprint

import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxAnswer

/** What a shown dialogue reports back. Called from LuxDialogues, so keep it quick. */
interface DialogueCallbacks {
    /** @param index 1-based. */
    fun onAnswerChosen(index: Int, answer: LuxAnswer)

    fun onReachedEnding()

    /** One authored page can take several rendered ones. Both are 1-based. */
    fun onPageReached(renderedPage: Int, authoredPage: Int) {}
}
