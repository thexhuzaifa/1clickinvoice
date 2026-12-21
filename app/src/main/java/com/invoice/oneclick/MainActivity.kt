package com.invoice.oneclick

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.invoice.oneclick.data.local.AppDatabase
import com.invoice.oneclick.data.preferences.UserPreferences
import com.invoice.oneclick.ui.navigation.AppScaffold
import com.invoice.oneclick.ui.navigation.NavRoutes
import com.invoice.oneclick.ui.theme.OneClickInvoiceTheme
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val userPreferences = remember { UserPreferences(applicationContext) }
            val db = remember { AppDatabase.getDatabase(applicationContext) }
            val themeMode by userPreferences.themeMode.collectAsState(initial = "SYSTEM")
            val isDark = when (themeMode) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }

            var isProfileExists by remember { mutableStateOf<Boolean?>(null) }
            val onboardingCompleted by userPreferences.isOnboardingCompleted.collectAsState(initial = false)

            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    val biz = db.businessProfileDao().getBusinessProfileDirect()
                    isProfileExists = biz != null && biz.name.isNotBlank()
                }
            }

            OneClickInvoiceTheme(darkTheme = isDark) {
                val windowSizeClass = calculateWindowSizeClass(activity = this)
                val navController = rememberNavController()

                val profileReady = isProfileExists == true || onboardingCompleted
                if (profileReady) {
                    AppScaffold(
                        navController = navController,
                        startDestination = NavRoutes.Invoices.route,
                        widthSizeClass = windowSizeClass.widthSizeClass
                    )
                } else if (isProfileExists == false) {
                    AppScaffold(
                        navController = navController,
                        startDestination = NavRoutes.Onboarding.route,
                        widthSizeClass = windowSizeClass.widthSizeClass
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ScreenBackgroundLight),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryRed)
                    }
                }
            }
        }
    }
}
