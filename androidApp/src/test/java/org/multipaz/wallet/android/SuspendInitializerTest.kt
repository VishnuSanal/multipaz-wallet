package org.multipaz.wallet.android

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.supervisorScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

class SuspendInitializerTest {
    @Test
    fun concurrentCallersShareInitializedValue() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        var attempts = 0
        val initializer = SuspendInitializer(this) {
            attempts++
            started.complete(Unit)
            finish.await()
            Any()
        }

        val first = async { initializer.get() }
        started.await()
        val second = async(start = CoroutineStart.UNDISPATCHED) { initializer.get() }
        finish.complete(Unit)

        assertSame(first.await(), second.await())
        assertSame(first.await(), initializer.get())
        assertEquals(1, attempts)
    }

    @Test
    fun failureCanBeRetried() = runBlocking {
        supervisorScope {
            var attempts = 0
            val expected = Any()
            val initializer = SuspendInitializer(this) {
                check(++attempts > 1)
                expected
            }

            try {
                initializer.get()
                fail("The first initialization should fail")
            } catch (_: IllegalStateException) {
                // Expected on the first attempt.
            }
            assertSame(expected, initializer.get())
            assertEquals(2, attempts)
        }
    }

    @Test
    fun cancellingTheFirstCallerDoesNotInterruptInitialization() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        var attempts = 0
        val expected = Any()
        val initializer = SuspendInitializer(this) {
            attempts++
            started.complete(Unit)
            finish.await()
            expected
        }

        val first = launch { initializer.get() }
        started.await()
        val second = async(start = CoroutineStart.UNDISPATCHED) { initializer.get() }
        first.cancelAndJoin()
        finish.complete(Unit)

        assertSame(expected, second.await())
        assertSame(expected, initializer.get())
        assertEquals(1, attempts)
    }
}
