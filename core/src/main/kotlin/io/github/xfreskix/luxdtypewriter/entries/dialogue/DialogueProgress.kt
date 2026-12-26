package io.github.xfreskix.luxdtypewriter.entries.dialogue

/**
 * The pages reached and the answer chosen in one dialogue. LuxDialogues reports them
 * from several threads and may repeat an answer, so only one report is recorded at a time.
 */
internal class DialogueProgress<A : Any> {

    @Volatile
    var answer: A? = null
        private set

    @Volatile
    var lastPage = 0
        private set

    /** Keeps the first answer and runs [record] for it. Returns whether [chosen] was kept. */
    @Synchronized
    fun choose(chosen: A, record: () -> Unit): Boolean {
        if (answer != null) return false
        record()
        answer = chosen
        return true
    }

    /** Runs [record] for every page shown, and keeps the furthest one. */
    @Synchronized
    fun reach(page: Int, record: () -> Unit) {
        if (page > lastPage) lastPage = page
        record()
    }
}
