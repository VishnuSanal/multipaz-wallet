package org.multipaz.wallet.android

import android.app.Application
import org.multipaz.context.initializeApplication

class WalletApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeApplication(this)
    }
}