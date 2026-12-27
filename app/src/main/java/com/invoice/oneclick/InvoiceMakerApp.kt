package com.invoice.oneclick

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.gms.ads.MobileAds
import com.invoice.oneclick.util.AppAnalytics
import com.invoice.oneclick.util.InvoiceNotificationWorker
import java.util.concurrent.TimeUnit

class InvoiceMakerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize AdMob SDK on startup
        MobileAds.initialize(this) {}
        // Firebase Analytics, only active when the app is built with google-services.json.
        AppAnalytics.init(this)

        // Schedule background work manager for unpaid / upcoming due invoice reminders (runs even when app is closed)
        val workRequest = PeriodicWorkRequestBuilder<InvoiceNotificationWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "InvoiceReminderWork",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}
