package io.github.xfreskix.luxdtypewriter.text

/**
 * How dialogue text is sent. LuxDialogues types the raw string and applies
 * MiniMessage only at the end, so tags show while typing and the box shifts.
 */
enum class TextFormat {
    /** Colours become `#rrggbb` codes; only glyphs and `<wait.N>` pauses are kept besides. */
    TYPING_SAFE,

    /** Sent as written. */
    MINI_MESSAGE,

    /** Everything but glyphs and `<wait.N>` pauses is removed. */
    PLAIN,
}
