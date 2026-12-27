package com.invoice.oneclick.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight

const val PRIVACY_POLICY_URL = "https://sites.google.com/view/privacy-policy-1clickinvoice/home"

private data class PolicySection(val title: String, val body: String)

private val PolicySections = listOf(
    PolicySection(
        "Introduction",
        "1Click Invoice Maker respects your privacy. This policy explains what information the app " +
            "handles, where it is kept and which third-party services it uses."
    ),
    PolicySection(
        "1. Your data stays on your device",
        "Your business profile, logo, clients, items and invoices are saved only on your phone, in the " +
            "app's private database. There is no account or sign-in, and this data is not uploaded to our " +
            "servers or any cloud database. If you clear the app's storage or uninstall the app, this data " +
            "is deleted. Android's own device backup may include app data, depending on your phone's settings."
    ),
    PolicySection(
        "2. PDF invoices",
        "PDF invoices are created on your device. They are shared, saved or printed only when you choose " +
            "to do so, and only with the app or person you pick."
    ),
    PolicySection(
        "3. Permissions",
        "• Photos: when you add a business logo, Android's photo picker gives the app only the image you " +
            "choose. The app cannot see your other photos.\n" +
            "• Notifications: used only to remind you about unpaid and overdue invoices. You can turn them " +
            "off at any time in your phone's settings.\n" +
            "• Internet: used to show ads, to get currency exchange rates and to send crash reports and usage statistics."
    ),
    PolicySection(
        "4. Currency exchange rates",
        "When you change the currency in Settings, the app downloads the latest exchange rates from " +
            "ExchangeRate-API (open.er-api.com), or from the free Currency API served by jsDelivr if the first " +
            "one is unavailable. Only a request for the rate table is sent; none of your invoices, clients or " +
            "business details are included. Like any website, these services can see your device's IP address."
    ),
    PolicySection(
        "5. Ads (Google AdMob and UMP)",
        "To keep the app free, it shows ads from Google AdMob. AdMob may collect and use device " +
            "identifiers, such as the advertising ID, and information about ad interactions, as described in " +
            "Google's privacy policy. Where required (for example in the EEA and UK), the app asks for your " +
            "consent through Google's User Messaging Platform before showing personalised ads."
    ),
    PolicySection(
        "6. Crash reports and app usage (Firebase Crashlytics and Analytics)",
        "The app uses two Google Firebase services to find problems and improve the app:\n" +
            "• Firebase Crashlytics: if the app crashes, it sends a crash report with technical details " +
            "such as the error, the app version, the device model, the Android version and a random " +
            "installation ID.\n" +
            "• Firebase Analytics: it records how the app is used, for example which screens are opened and " +
            "when an invoice is created, shared or marked as paid, together with device and app information " +
            "and an app instance ID. Google may also collect the advertising ID.\n" +
            "None of this includes your invoices, client names, phone numbers, amounts or business details. " +
            "This data is processed by Google under Google's privacy policy (policies.google.com/privacy)."
    ),
    PolicySection(
        "7. Children",
        "The app is made for business owners and freelancers and is not directed at children under 13."
    ),
    PolicySection(
        "8. Changes to this policy",
        "We may update this policy from time to time. The latest version is always available on the web " +
            "using the button below."
    ),
    PolicySection(
        "9. Contact us",
        "If you have questions or suggestions about this policy, email deenmuhammad44455@gmail.com."
    )
)

/** Settings > Privacy policy: the policy inside the app, with the web version below it. */
@Composable
fun PrivacyPolicyScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackgroundLight),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Privacy Policy",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color.Black
                    )
                    Text(
                        text = "1Click Invoice Maker · Last updated December 27, 2026",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    PolicySections.forEach { section ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = section.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = PrimaryRed
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = section.body,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = Color(0xFF333333)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { openInBrowser(context, PRIVACY_POLICY_URL) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open in web", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun openInBrowser(context: Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (ignored: ActivityNotFoundException) {
    }
}
