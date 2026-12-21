package com.invoice.oneclick.ui.screens

import com.invoice.oneclick.util.InvoiceTemplates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight

data class TemplateInfo(
    val id: String,
    val name: String,
    val description: String,
    val accentColor: Color,
    val layout: InvoiceTemplates.Layout = InvoiceTemplates.Layout.BANNER
)

/**
 * Screen 9 - Template Picker
 * Selection screen offering 10 unique template layout styles. No "FREE" badge text.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatePickerScreen(
    onTemplateSelected: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialTemplateId: String = InvoiceTemplates.DEFAULT_ID
) {
    var selectedTemplate by remember { mutableStateOf(InvoiceTemplates.byId(initialTemplateId).id) }

    val templates = remember {
        InvoiceTemplates.all.map { TemplateInfo(it.id, it.name, it.description, Color(it.accent), it.layout) }
    }

    val currentTemplateName = templates.find { it.id == selectedTemplate }?.name ?: "Modern"
    val buttonText = "Use $currentTemplateName"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackgroundLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Choose Unique Invoice Template",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            templates.forEach { template ->
                TemplateCard(
                    template = template,
                    isSelected = selectedTemplate == template.id,
                    onClick = { selectedTemplate = template.id }
                )
            }
        }

        // Sticky bottom button
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = { onTemplateSelected(selectedTemplate) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Text(text = buttonText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun TemplateCard(
    template: TemplateInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) PrimaryRed else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sample Preview Thumbnail
            Box(
                modifier = Modifier
                    .size(50.dp, 65.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFAFAFA), RoundedCornerShape(6.dp))
                    .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.TopCenter
            ) {
                TemplateThumbnail(template)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = template.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = template.description,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = PrimaryRed)
            )
        }
    }
}

/** Small sketch of each layout so the 10 templates look different in the list, not just in color. */
@Composable
private fun TemplateThumbnail(template: TemplateInfo) {
    val accent = template.accentColor
    val bar = Color(0xFFDDDDDD)
    @Composable
    fun lines(widths: List<Float> = listOf(0.8f, 0.6f, 0.7f)) {
        widths.forEach { w ->
            Box(modifier = Modifier.fillMaxWidth(w).height(3.dp).background(bar))
            Spacer(modifier = Modifier.height(3.dp))
        }
    }
    when (template.layout) {
        InvoiceTemplates.Layout.BANNER, InvoiceTemplates.Layout.DARK -> Column {
            Box(modifier = Modifier.fillMaxWidth().height(16.dp).background(accent))
            Column(modifier = Modifier.padding(4.dp)) { lines() }
        }
        InvoiceTemplates.Layout.CLASSIC -> Column(modifier = Modifier.padding(4.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(accent))
            Spacer(modifier = Modifier.height(4.dp))
            Box(modifier = Modifier.fillMaxWidth().height(26.dp).border(1.dp, accent))
        }
        InvoiceTemplates.Layout.MINIMAL -> Row(modifier = Modifier.padding(4.dp)) {
            Box(modifier = Modifier.width(16.dp).height(6.dp).background(accent.copy(alpha = 0.6f)))
            Spacer(modifier = Modifier.width(4.dp))
            Column { lines(listOf(1f, 0.7f)) }
        }
        InvoiceTemplates.Layout.SIDEBAR -> Row {
            Box(modifier = Modifier.width(6.dp).height(65.dp).background(accent))
            Column(modifier = Modifier.padding(4.dp)) { lines() }
        }
        InvoiceTemplates.Layout.BAND -> Column(modifier = Modifier.padding(top = 4.dp)) {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) { lines(listOf(0.6f)) }
            Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(accent))
            Column(modifier = Modifier.padding(4.dp)) { lines(listOf(1f, 1f)) }
        }
        InvoiceTemplates.Layout.STRIP -> Column {
            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(accent))
            Column(modifier = Modifier.padding(4.dp), horizontalAlignment = Alignment.End) {
                Box(modifier = Modifier.width(20.dp).height(7.dp).background(accent, RoundedCornerShape(4.dp)))
                Spacer(modifier = Modifier.height(4.dp))
                lines()
            }
        }
        InvoiceTemplates.Layout.GRID -> Column {
            Box(modifier = Modifier.fillMaxWidth().height(10.dp).background(accent))
            Box(modifier = Modifier.padding(4.dp).fillMaxWidth().height(24.dp).border(1.dp, accent.copy(alpha = 0.4f)))
        }
        InvoiceTemplates.Layout.ROUNDED -> Column(modifier = Modifier.padding(4.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(14.dp).background(accent, RoundedCornerShape(5.dp)))
            Spacer(modifier = Modifier.height(4.dp))
            lines()
        }
        InvoiceTemplates.Layout.BOLD -> Column {
            Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(accent))
            Column(modifier = Modifier.padding(4.dp)) {
                Box(modifier = Modifier.fillMaxWidth(0.9f).height(8.dp).background(accent))
                Spacer(modifier = Modifier.height(4.dp))
                lines(listOf(0.7f, 0.5f))
            }
        }
    }
}
