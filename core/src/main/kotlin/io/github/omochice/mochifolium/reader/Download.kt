package io.github.omochice.mochifolium.reader

/**
 * A download that has to finish before the book opens.
 *
 * @param progress from 0.0 to 1.0, or null before the first part has arrived.
 */
data class Download(val title: String, val progress: Float? = null) {
    /** @return this download after a part of it reported [reported]. */
    fun reaching(reported: Float): Download =
        // Parts arrive in parallel, so a smaller number may be reported after a larger one.
        copy(progress = maxOf(reported, progress ?: 0f))
}
