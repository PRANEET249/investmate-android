package com.investmate.app

import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.investmate.app.core.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class InvestMateApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Initialize Google Mobile Ads SDK off the main thread to prevent ANRs
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MobileAds.initialize(this@InvestMateApp) {}
            } catch (_: Exception) {
                // Safe guard when running on devices without Play Services
            }
        }
    }
}
