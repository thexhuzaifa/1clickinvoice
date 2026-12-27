package com.invoice.oneclick.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.PrimaryRedContainer
import com.invoice.oneclick.util.CurrencyConverter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shown after a new currency is picked in Settings. Gets the live exchange rate, shows it, and
 * converts item prices and invoice amounts when the user taps Convert.
 *
 * [onConfirm] gets the rate to convert with, or null to change only the currency label
 * (offered when no rate could be found).
 */
@Composable
fun CurrencyConvertDialog(
    fromCurrency: String,
    toCurrency: String,
    onConfirm: (rate: Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val fromCode = CurrencyConverter.extractCode(fromCurrency)
    val toCode = CurrencyConverter.extractCode(toCurrency)

    var attempt by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var rate by remember { mutableStateOf<CurrencyConverter.Rate?>(null) }

    LaunchedEffect(attempt) {
        loading = true
        rate = CurrencyConverter.getRate(context, fromCurrency, toCurrency, forceRefresh = attempt > 0)
        loading = false
    }

    val current = rate
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change currency to $toCode?", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = PrimaryRed,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Getting today's exchange rate…", fontSize = 14.sp)
                    }

                    current != null -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryRedContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "1 $fromCode = ${formatRate(current.value)} $toCode",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = PrimaryRed
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = rateCaption(current),
                                    fontSize = 12.sp,
                                    color = Color(0xFF5F5F5F)
                                )
                            }
                        }
                        Text(
                            text = "Your item prices and invoice amounts will be converted from $fromCode to $toCode at this rate.",
                            fontSize = 14.sp
                        )
                        if (current.fromCache) {
                            Text(
                                text = "I couldn't reach the internet, so this is the last saved rate.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = "Couldn't get the exchange rate. Check your internet connection and try again.",
                            fontSize = 14.sp
                        )
                        Text(
                            text = "You can also change only the currency symbol. Amounts then stay as they are.",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { attempt++ }) {
                                Text("Try again", color = PrimaryRed, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { onConfirm(null) }) {
                                Text("Change symbol only", color = PrimaryRed)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { current?.let { onConfirm(it.value) } },
                enabled = !loading && current != null,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                shape = PillShape
            ) {
                Text("Convert", color = Color.White)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = PillShape) {
                Text("Cancel", color = PrimaryRed)
            }
        }
    )
}

/** 278.45, 1.0832, 0.003591: enough digits to be useful at any size. */
internal fun formatRate(value: Double): String {
    val decimals = when {
        value >= 100 -> 2
        value >= 1 -> 4
        else -> 6
    }
    return String.format(Locale.US, "%.${decimals}f", value).trimEnd('0').trimEnd('.')
}

private fun rateCaption(rate: CurrencyConverter.Rate): String {
    val date = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(rate.updatedAtMillis))
    return "Rates by ${rate.source} · updated $date"
}
