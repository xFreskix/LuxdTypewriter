package io.github.xfreskix.luxdtypewriter.blueprint

/** Ids of the generated pages. */
object PageIds {
    const val FIRST = "p1"

    /** @param index 1-based. */
    fun of(index: Int): String = "p$index"
}
