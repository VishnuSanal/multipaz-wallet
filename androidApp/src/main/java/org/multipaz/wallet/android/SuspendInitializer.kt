package org.multipaz.wallet.android

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Initializes one shared value in [scope]. Cancelling a caller does not interrupt an attempt
 * in progress. Supply a supervisor scope so an initialization failure can be retried.
 */
internal class SuspendInitializer<T : Any>(
    private val scope: CoroutineScope,
    private val initialize: suspend () -> T
) {
    private val mutex = Mutex()
    private var attempt: Deferred<T>? = null

    suspend fun get(): T {
        val current = mutex.withLock {
            attempt?.takeUnless { it.isCancelled }
                ?: scope.async { initialize() }.also { attempt = it }
        }
        return current.await()
    }
}