package com.invoice.oneclick.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.invoice.oneclick.R
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.PrimaryRedDark

private val CurrencyOptions = listOf(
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

/** How far the form card rides up over the red header on phones. */
private val CardOverlap = 56.dp

/**
 * Screen 1 - Set up your business.
 *
 * The screen has no top bar and draws under the status and navigation bars itself:
 * - The red header runs under the status bar.
 * - The form scrolls, and the "Get started" button is pinned at the bottom, always above the
 *   phone's navigation bar and above the keyboard when it is open.
 * - Wide screens (tablets, phones in landscape) put the welcome panel on the left and the form on the right.
 *
 * When the user taps "Get started" the profile is saved first ([onFinishOnboarding]), then on
 * Android 13+ the notification permission is requested, and only after the user answers
 * [onSetupComplete] moves on to the app.
 */
@Composable
fun OnboardingScreen(
    onFinishOnboarding: (name: String, phone: String, currency: String, defaultTax: String, logoUri: String?) -> Unit,
    onSetupComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // rememberSaveable keeps what the user typed when the phone rotates or the window is resized.
    var businessName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf(CurrencyOptions.first()) }
    var defaultTax by rememberSaveable { mutableStateOf("0") }
    var logoUri by rememberSaveable { mutableStateOf<String?>(null) }
    var nameTouched by rememberSaveable { mutableStateOf(false) }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) logoUri = uri.toString()
    }

    // Asked right after the business details are saved, not when the bell is tapped.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Granted or not, setup is finished. The Notifications screen offers to turn them on later.
        onSetupComplete()
    }

    val canSubmit = businessName.isNotBlank() && !isSubmitting

    val submit: () -> Unit = submit@{
        nameTouched = true
        if (!canSubmit) return@submit
        isSubmitting = true
        onFinishOnboarding(businessName.trim(), phone.trim(), currency, defaultTax, logoUri)

        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onSetupComplete()
        }
    }

    val form: @Composable (Modifier) -> Unit = { formModifier ->
        SetupFormCard(
            businessName = businessName,
            onBusinessNameChange = { businessName = it; nameTouched = true },
            showNameError = nameTouched && businessName.isBlank(),
            phone = phone,
            onPhoneChange = { phone = it },
            currency = currency,
            onCurrencyChange = { currency = it },
            defaultTax = defaultTax,
            onDefaultTaxChange = { input -> sanitizeTax(input)?.let { defaultTax = it } },
            logoUri = logoUri,
            onPickLogo = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDone = submit,
            modifier = formModifier
        )
    }

    val bottomBar: @Composable () -> Unit = {
        GetStartedBar(
            enabled = canSubmit,
            isSubmitting = isSubmitting,
            onClick = submit
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = (maxWidth >= 600.dp && maxWidth > maxHeight * 1.1f) || maxWidth >= 840.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                WelcomePanel(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxSize()
                        .background(heroBrush())
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 32.dp, vertical = 32.dp),
                    centered = true
                )
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        form(Modifier.widthIn(max = 520.dp).fillMaxWidth())
                    }
                    bottomBar()
                }
            }
        } else {
            val heroMinHeight: Dp = if (maxHeight < 560.dp) 120.dp else 176.dp
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WelcomePanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = heroMinHeight)
                            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                            .background(heroBrush())
                            .statusBarsPadding()
                            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = CardOverlap + 20.dp),
                        centered = false
                    )
                    form(
                        Modifier
                            .overlapUp(CardOverlap)
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                bottomBar()
            }
        }
    }
}

/**
 * Moves the content up by [amount] and takes that much less room, so it overlaps what is above it
 * without leaving an empty gap below (as Modifier.offset would).
 */
private fun Modifier.overlapUp(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = amount.roundToPx().coerceAtMost(placeable.height)
    layout(placeable.width, placeable.height - shift) {
        placeable.place(0, -shift)
    }
}

private fun heroBrush() = Brush.linearGradient(listOf(PrimaryRed, PrimaryRedDark))

/** Accepts digits and one decimal point, up to 100. Returns null to reject the keystroke. */
internal fun sanitizeTax(input: String): String? {
    if (input.isEmpty()) return ""
    if (!input.all { it.isDigit() || it == '.' } || input.count { it == '.' } > 1) return null
    if (input.length > 6) return null
    val value = input.toDoubleOrNull()
    if (value != null && value > 100.0) return null
    return input
}

@Composable
private fun WelcomePanel(modifier: Modifier, centered: Boolean) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = if (centered) Arrangement.Center else Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.setup_welcome_title),
            color = Color.White,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.setup_welcome_subtitle),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
        Spacer(modifier = Modifier.height(if (centered) 24.dp else 12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(PillShape)
                .background(Color.White.copy(alpha = 0.16f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.setup_offline_note),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupFormCard(
    businessName: String,
    onBusinessNameChange: (String) -> Unit,
    showNameError: Boolean,
    phone: String,
    onPhoneChange: (String) -> Unit,
    currency: String,
    onCurrencyChange: (String) -> Unit,
    defaultTax: String,
    onDefaultTaxChange: (String) -> Unit,
    logoUri: String?,
    onPickLogo: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var expandedCurrency by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Logo: box on the left, what it is for on the right.
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoPicker(logoUri = logoUri, onClick = onPickLogo)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(if (logoUri == null) R.string.add_your_logo else R.string.change_logo),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPickLogo)
                            .padding(vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.logo_optional_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            FormSectionDivider()

            SectionLabel(stringResource(R.string.setup_section_business))

            SetupTextField(
                value = businessName,
                onValueChange = onBusinessNameChange,
                label = stringResource(R.string.business_name),
                placeholder = stringResource(R.string.business_name_hint),
                icon = Icons.Default.Storefront,
                isError = showNameError,
                supportingText = if (showNameError) stringResource(R.string.business_name_required) else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )

            Spacer(modifier = Modifier.height(12.dp))

            SetupTextField(
                value = phone,
                onValueChange = onPhoneChange,
                label = stringResource(R.string.phone),
                placeholder = stringResource(R.string.phone_hint),
                icon = Icons.Default.Phone,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )

            FormSectionDivider()

            SectionLabel(stringResource(R.string.setup_section_invoice_defaults))

            ExposedDropdownMenuBox(
                expanded = expandedCurrency,
                onExpandedChange = { expandedCurrency = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = currency,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.currency)) },
                    leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCurrency) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                    colors = setupFieldColors(),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = expandedCurrency,
                    onDismissRequest = { expandedCurrency = false }
                ) {
                    CurrencyOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onCurrencyChange(option)
                                expandedCurrency = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SetupTextField(
                value = defaultTax,
                onValueChange = onDefaultTaxChange,
                label = stringResource(R.string.default_tax_rate),
                placeholder = "0",
                icon = Icons.Default.Percent,
                suffix = "%",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    onDone()
                })
            )
        }
    }
}

/**
 * The "Get started" button, pinned to the bottom of the screen. Its padding is the larger of the
 * navigation bar and the keyboard, so it always sits just above whichever is showing.
 */
@Composable
private fun GetStartedBar(
    enabled: Boolean,
    isSubmitting: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryRed,
                    contentColor = Color.White
                )
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.get_started),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.can_change_later),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LogoPicker(logoUri: String?, onClick: () -> Unit) {
    val logoShape = RoundedCornerShape(18.dp)
    Box(contentAlignment = Alignment.BottomEnd) {
        Box(
            modifier = Modifier
                .padding(end = 4.dp, bottom = 4.dp)
                .size(80.dp)
                .clip(logoShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(2.dp, PrimaryRed.copy(alpha = 0.6f), logoShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (logoUri != null) {
                AsyncImage(
                    model = logoUri,
                    contentDescription = stringResource(R.string.business_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = stringResource(R.string.add_your_logo),
                    tint = PrimaryRed,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(PrimaryRed)
                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ColumnScope.FormSectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 18.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, bottom = 10.dp)
    )
}

@Composable
private fun SetupTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: ImageVector,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    isError: Boolean = false,
    supportingText: String? = null,
    suffix: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        suffix = suffix?.let { { Text(it) } },
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = Modifier.fillMaxWidth(),
        colors = setupFieldColors(),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
private fun setupFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PrimaryRed,
    focusedLabelColor = PrimaryRed,
    focusedLeadingIconColor = PrimaryRed,
    cursorColor = PrimaryRed
)
