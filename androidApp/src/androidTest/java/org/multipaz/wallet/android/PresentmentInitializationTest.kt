package org.multipaz.wallet.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PresentmentInitializationTest {
    @Test
    fun presentmentStartsWithoutProvisioningAndIsReusedByFullWallet() = runBlocking {
        val cancelledCaller = launch(start = CoroutineStart.UNDISPATCHED) { App.getPresentmentSource() }
        cancelledCaller.cancelAndJoin()

        val first = async { App.getPresentmentSource() }
        val second = async { App.getPresentmentSource() }
        val source = first.await()
        assertSame(source, second.await())

        val presentmentApp = App.getPresentmentInstance()
        assertSame(source.documentStore, presentmentApp.documentStore)
        assertThrows(UninitializedPropertyAccessException::class.java) {
            presentmentApp.provisioningModel
        }

        val fullApp = App.getInstance()
        assertSame(presentmentApp, fullApp)
        assertSame(fullApp.provisioningModel, App.getInstance().provisioningModel)
        assertSame(source, App.getPresentmentSource())
        assertSame(source.documentStore, fullApp.documentStore)
    }
}
