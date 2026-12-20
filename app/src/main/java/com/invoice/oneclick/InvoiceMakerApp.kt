package com.invoice.oneclick

import android.app.Application
import com.google.android.gms.ads.MobileAds

class InvoiceMakerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize AdMob SDK on startup
        MobileAds.initialize(this) {}
    }
}
