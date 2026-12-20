package com.invoice.oneclick

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.compose.rememberNavController
import com.invoice.oneclick.data.preferences.UserPreferences
import com.invoice.oneclick.ui.navigation.AppScaffold
import com.invoice.oneclick.ui.navigation.NavRoutes
import com.invoice.oneclick.ui.theme.OneClickInvoiceTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val userPreferences = remember { UserPreferences(applicationContext) }
            val themeMode by userPreferences.themeMode.collectAsState(initial = "SYSTEM")
            val isDark = when (themeMode) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }

            OneClickInvoiceTheme(darkTheme = isDark) {
                val windowSizeClass = calculateWindowSizeClass(activity = this)
                val navController = rememberNavController()
                val onboardingCompleted by userPreferences.isOnboardingCompleted.collectAsState(initial = false)

                val startDestination = if (onboardingCompleted) {
                    NavRoutes.Invoices.route
                } else {
                    NavRoutes.Onboarding.route
                }

                AppScaffold(
                    navController = navController,
                    startDestination = startDestination,
                    widthSizeClass = windowSizeClass.widthSizeClass
                )
            }
        }
    }
}
