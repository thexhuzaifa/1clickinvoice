package com.invoice.oneclick.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.BuildConfig
import com.invoice.oneclick.R
import com.invoice.oneclick.domain.model.BusinessProfile
import com.invoice.oneclick.util.CurrencyConverter
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight

/**
 * Screen 5 - Settings (tab)
 * Displays active Business Profile and Invoice settings. Edit Profile sheet contains Name, Phone, Email, Address, Default tax %.
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    profile: BusinessProfile = BusinessProfile(),
    onUpdateProfile: (BusinessProfile) -> Unit = {},
    onChangeCurrency: (newCurrency: String, rate: Double?) -> Unit = { _, _ -> },
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    val context = LocalContext.current
    var showEditProfileSheet by remember { mutableStateOf(false) }
    // Set when a new currency is picked: the convert dialog then fetches the live rate.
    var pendingCurrency by remember { mutableStateOf<String?>(null) }

    // Dialog edit states
    var activeDialog by remember { mutableStateOf<String?>(null) } // "CURRENCY", "DATE_FORMAT", "PREFIX", "NOTES"
    var editValue by remember { mutableStateOf("") }

    val displayName = if (profile.name.isNotBlank()) profile.name else "Enter Business Name"
    val displayPhone = if (profile.phone.isNotBlank()) profile.phone else "Tap to add phone number"
    val initials = profile.name.split(" ").mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString("").uppercase().ifEmpty { "MB" }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackgroundLight)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Profile Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showEditProfileSheet = true },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(PrimaryRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (profile.name.isNotBlank()) Color.Black else Color.Gray
                    )
                    Text(
                        text = displayPhone,
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Edit business profile",
                        color = PrimaryRed,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // INVOICE Section
        Text(
            text = "INVOICE",
            color = PrimaryRed,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column {
                SettingsRow(
                    icon = Icons.Default.Money,
                    title = "Currency",
                    value = profile.currencyCode.ifEmpty { "$ — USD" },
                    onClick = {
                        editValue = profile.currencyCode.ifEmpty { "$ — USD" }
                        activeDialog = "CURRENCY"
                    }
                )

                SettingsRow(
                    icon = Icons.Default.CalendarToday,
                    title = "Date format",
                    value = profile.dateFormat.ifEmpty { "DD/MM/YYYY" },
                    onClick = {
                        editValue = profile.dateFormat.ifEmpty { "DD/MM/YYYY" }
                        activeDialog = "DATE_FORMAT"
                    }
                )

                SettingsRow(
                    icon = Icons.Default.Description,
                    title = "Invoice prefix",
                    value = profile.invoicePrefix.ifEmpty { "INV-" },
                    onClick = {
                        editValue = profile.invoicePrefix.ifEmpty { "INV-" }
                        activeDialog = "PREFIX"
                    }
                )

                SettingsRow(
                    icon = Icons.AutoMirrored.Filled.Note,
                    title = "Default notes & terms",
                    value = if (profile.defaultNotes.isNotBlank()) "Configured" else "None",
                    showDivider = false,
                    onClick = {
                        editValue = profile.defaultNotes
                        activeDialog = "NOTES"
                    }
                )
            }
        }

        Text(
            text = "Changing the currency converts your item prices and invoice amounts at the real exchange rate.",
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ABOUT Section
        Text(
            text = "ABOUT",
            color = PrimaryRed,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column {
                SettingsRow(
                    icon = Icons.Default.Apps,
                    title = "More apps",
                    value = "",
                    onClick = { openMoreApps(context) }
                )
                SettingsRow(
                    icon = Icons.Default.PrivacyTip,
                    title = "Privacy policy",
                    value = "",
                    showDivider = false,
                    onClick = onOpenPrivacyPolicy
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // App version, always last on the screen.
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name),
                color = Color.Gray,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    // Live exchange rate + confirm, shown after a new currency is picked.
    pendingCurrency?.let { newCurrency ->
        CurrencyConvertDialog(
            fromCurrency = profile.currencyCode.ifEmpty { "$ — USD" },
            toCurrency = newCurrency,
            onConfirm = { rate ->
                pendingCurrency = null
                onChangeCurrency(newCurrency, rate)
            },
            onDismiss = { pendingCurrency = null }
        )
    }

    // Profile Edit Sheet
    if (showEditProfileSheet) {
        EditBusinessProfileSheet(
            initialProfile = profile,
            onDismiss = { showEditProfileSheet = false },
            onSaveProfile = { updated ->
                showEditProfileSheet = false
                onUpdateProfile(updated)
            }
        )
    }

    // Dialogs for editing settings items
    activeDialog?.let { dialogType ->
        when (dialogType) {
            "CURRENCY" -> {
                val currencies = listOf(
                    "$ — USD (US Dollar)",
                    "€ — EUR (Euro)",
                    "£ — GBP (British Pound)",
                    "Rs — PKR (Pakistani Rupee)",
                    "₹ — INR (Indian Rupee)",
                    "C$ — CAD (Canadian Dollar)",
                    "A$ — AUD (Australian Dollar)",
                    "¥ — JPY (Japanese Yen)",
                    "د.إ — AED (UAE Dirham)",
                    "ر.س — SAR (Saudi Riyal)"
                )
                var selectedCurrency by remember { mutableStateOf(editValue) }
                AlertDialog(
                    onDismissRequest = { activeDialog = null },
                    title = { Text("Select Currency", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = "Changing the currency converts your item prices and invoice amounts at the real exchange rate.",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            currencies.forEach { cur ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedCurrency = cur }
                                        .padding(vertical = 8.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedCurrency == cur,
                                        onClick = { selectedCurrency = cur },
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryRed)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(cur, fontSize = 15.sp)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                activeDialog = null
                                val current = profile.currencyCode.ifEmpty { "$ — USD" }
                                if (CurrencyConverter.extractCode(selectedCurrency) == CurrencyConverter.extractCode(current)) {
                                    // Same currency, only the label may differ: nothing to convert.
                                    onUpdateProfile(profile.copy(currencyCode = selectedCurrency))
                                } else {
                                    pendingCurrency = selectedCurrency
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                            shape = PillShape
                        ) {
                            Text("Save", color = Color.White)
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { activeDialog = null }, shape = PillShape) {
                            Text("Cancel", color = PrimaryRed)
                        }
                    }
                )
            }

            "DATE_FORMAT" -> {
                val formats = listOf("DD/MM/YYYY", "MM/DD/YYYY", "YYYY-MM-DD")
                var selectedFormat by remember { mutableStateOf(editValue) }
                AlertDialog(
                    onDismissRequest = { activeDialog = null },
                    title = { Text("Select Date Format", fontWeight = FontWeight.Bold) },
                    text = {
                        Column {
                            formats.forEach { fmt ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedFormat = fmt }
                                        .padding(vertical = 8.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedFormat == fmt,
                                        onClick = { selectedFormat = fmt },
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryRed)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(fmt, fontSize = 15.sp)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                activeDialog = null
                                onUpdateProfile(profile.copy(dateFormat = selectedFormat))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                            shape = PillShape
                        ) {
                            Text("Save", color = Color.White)
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { activeDialog = null }, shape = PillShape) {
                            Text("Cancel", color = PrimaryRed)
                        }
                    }
                )
            }

            "PREFIX" -> {
                var prefixText by remember { mutableStateOf(editValue) }
                AlertDialog(
                    onDismissRequest = { activeDialog = null },
                    title = { Text("Invoice Prefix", fontWeight = FontWeight.Bold) },
                    text = {
                        OutlinedTextField(
                            value = prefixText,
                            onValueChange = { prefixText = it },
                            label = { Text("Prefix (e.g. INV-)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryRed, focusedLabelColor = PrimaryRed),
                            shape = RoundedCornerShape(12.dp)
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                activeDialog = null
                                onUpdateProfile(profile.copy(invoicePrefix = prefixText))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                            shape = PillShape
                        ) {
                            Text("Save", color = Color.White)
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { activeDialog = null }, shape = PillShape) {
                            Text("Cancel", color = PrimaryRed)
                        }
                    }
                )
            }

            "NOTES" -> {
                var notesText by remember { mutableStateOf(editValue) }
                AlertDialog(
                    onDismissRequest = { activeDialog = null },
                    title = { Text("Default Notes & Terms", fontWeight = FontWeight.Bold) },
                    text = {
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text("Notes & terms") },
                            minLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryRed, focusedLabelColor = PrimaryRed),
                            shape = RoundedCornerShape(12.dp)
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                activeDialog = null
                                onUpdateProfile(profile.copy(defaultNotes = notesText))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                            shape = PillShape
                        ) {
                            Text("Save", color = Color.White)
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { activeDialog = null }, shape = PillShape) {
                            Text("Cancel", color = PrimaryRed)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    value: String,
    showDivider: Boolean = true,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFEBEE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryRed,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = title,
                fontSize = 15.sp,
                color = Color.Black,
                modifier = Modifier.weight(1f)
            )

            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    fontSize = 14.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(max = 170.dp)
                        .padding(start = 8.dp, end = 4.dp)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.Gray
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 68.dp)
                    .height(0.5.dp)
                    .background(Color(0xFFEEEEEE))
            )
        }
    }
}

private const val DEVELOPER_SEARCH = "pub:Ladd.Tech"

/** Opens the developer's apps in the Play Store app, or in the browser if Play isn't installed. */
private fun openMoreApps(context: Context) {
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$DEVELOPER_SEARCH&c=apps"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(market)
    } catch (e: ActivityNotFoundException) {
        val web = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/search?q=$DEVELOPER_SEARCH&c=apps")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(web)
        } catch (ignored: ActivityNotFoundException) {
        }
    }
}
