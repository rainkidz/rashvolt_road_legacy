package com.example.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Runs database tasks one at a time in enqueue order so rapid profile updates cannot
 * overwrite each other out of order on Room's worker threads.
 */
internal class SerializedTaskQueue(
    scope: CoroutineScope,
    private val onError: suspend (Throwable) -> Unit = { it.printStackTrace() }
) {
    private val tasks = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (task in tasks) {
                runCatching { task() }.onFailure { failure ->
                    runCatching { onError(failure) }.onFailure { it.printStackTrace() }
                }
            }
        }
    }

    fun enqueue(task: suspend () -> Unit) {
        tasks.trySend(task)
    }
}
