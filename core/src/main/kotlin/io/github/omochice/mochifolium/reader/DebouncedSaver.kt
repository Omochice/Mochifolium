package io.github.omochice.mochifolium.reader

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Saves only the latest of rapidly changing values, once they settle for [delayMillis].
 *
 * Not thread-safe: call it from a single thread, such as the main thread.
 *
 * @param delayMillis how long, in milliseconds, a value must stay unchanged before it is saved.
 */
class DebouncedSaver<T : Any>(
    private val scope: CoroutineScope,
    private val delayMillis: Long,
    private val save: suspend (T) -> Unit,
) {
    private var pending: T? = null
    private var timer: Job? = null

    /** Replaces the value waiting to be saved and restarts the delay. */
    fun update(value: T) {
        pending = value
        timer?.cancel()
        timer = scope.launch {
            delay(delayMillis)
            savePending()
        }
    }

    /** Saves the waiting value now, for when the screen may soon be destroyed. */
    fun flush() {
        timer?.cancel()
        scope.launch { savePending() }
    }

    private suspend fun savePending() {
        val value = pending ?: return
        pending = null
        save(value)
    }
}
