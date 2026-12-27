package com.invoice.oneclick.util

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Small wrapper around Firebase Analytics.
 *
 * - Does nothing when the app was built without google-services.json (no Firebase project).
 * - Never sends personal data: no names, phone numbers, amounts or invoice numbers,
 *   only what happened and simple labels such as a template id or a currency code.
 */
object AppAnalytics {

    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        analytics = try {
            if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseAnalytics.getInstance(context)
        } catch (e: Exception) {
            null
        }
    }

    private fun log(event: String, params: Bundle? = null) {
        try {
            analytics?.logEvent(event, params)
        } catch (ignored: Exception) {
        }
    }

    /** Business setup finished. */
    fun setupCompleted(hasLogo: Boolean, currencyCode: String) = log("setup_completed", Bundle().apply {
        putString("has_logo", hasLogo.toString())
        putString("currency", currencyCode)
    })

    fun invoiceSaved(isNew: Boolean, isDraft: Boolean, itemCount: Int) = log(
        if (isDraft) "invoice_draft_saved" else if (isNew) "invoice_created" else "invoice_updated",
        Bundle().apply { putLong("item_count", itemCount.toLong()) }
    )

    /** method: share_sheet, save_file or print. */
    fun pdfAction(method: String, templateId: String) = log("pdf_" + method, Bundle().apply {
        putString("template", templateId)
    })

    /** app: whatsapp, whatsapp_business or share_sheet (WhatsApp not installed). */
    fun whatsAppShare(app: String, openedChat: Boolean) = log("whatsapp_share", Bundle().apply {
        putString("app", app)
        putString("opened_chat", openedChat.toString())
    })

    /** type: partial, full or mark_as_paid. */
    fun paymentRecorded(type: String) = log("payment_recorded", Bundle().apply { putString("type", type) })

    fun currencyChanged(from: String, to: String, converted: Boolean) = log("currency_changed", Bundle().apply {
        putString("from", from)
        putString("to", to)
        putString("converted", converted.toString())
    })

    /** Screen name from the navigation route, without arguments (e.g. "invoice_details"). */
    fun screenView(route: String) {
        val name = route.substringBefore('/').substringBefore('?').ifBlank { return }
        log(FirebaseAnalytics.Event.SCREEN_VIEW, Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, name)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
        })
    }
}
