package io.github.xfreskix.luxdtypewriter.blueprint

import io.github.xfreskix.luxdtypewriter.style.LuxStyleEntry

/** A dialogue ready to show: every text is resolved and wrapped. */
class DialogueBlueprint(
    val id: String,
    val style: LuxStyleEntry,
    val speakerName: String,
    val pages: List<PageBlueprint>,
)
