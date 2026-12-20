package com.invoice.oneclick.ui.screens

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
    val accentColor: Color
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
    modifier: Modifier = Modifier
) {
    var selectedTemplate by remember { mutableStateOf("modern") }

    val templates = listOf(
        TemplateInfo("modern", "1. Modern Header", "Full colored top banner header with white typography", Color(0xFFE53935)),
        TemplateInfo("classic", "2. Classic Boxed", "Traditional formal financial statement style with boxed outlines", Color(0xFF212121)),
        TemplateInfo("minimal", "3. Minimalist Split", "Airy white space with split dual-column header", Color(0xFF607D8B)),
        TemplateInfo("executive", "4. Executive Sidebar", "Left vertical accent sidebar bar with structured metadata", Color(0xFF1A237E)),
        TemplateInfo("emerald", "5. Emerald Corporate", "Fresh professional green band with boxed totals", Color(0xFF2E7D32)),
        TemplateInfo("sunset", "6. Sunset Creative", "Warm creative orange top accent and pill badges", Color(0xFFE65100)),
        TemplateInfo("purple", "7. Royal Premium", "Elegant royal purple banner and clean grid lines", Color(0xFF4A148C)),
        TemplateInfo("slate", "8. Slate Tech", "Modern dark slate gray tech & SaaS format", Color(0xFF37474F)),
        TemplateInfo("teal", "9. Teal Ocean", "Vibrant teal ocean accent for modern agencies", Color(0xFF00796B)),
        TemplateInfo("charcoal", "10. Charcoal Bold", "Strong dark charcoal contrast, industrial bold style", Color(0xFF212121))
    )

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
                    .background(Color(0xFFFAFAFA), RoundedCornerShape(6.dp))
                    .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(modifier = Modifier.padding(4.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(10.dp).background(template.accentColor, RoundedCornerShape(2.dp)))
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.fillMaxWidth(0.8f).height(3.dp).background(Color.LightGray))
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(modifier = Modifier.fillMaxWidth(0.5f).height(3.dp).background(Color.LightGray))
                }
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
