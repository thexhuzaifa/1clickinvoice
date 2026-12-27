package com.invoice.oneclick.ui.screens

import com.invoice.oneclick.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight

data class TemplateInfo(
    val id: String,
    val name: String,
    val description: String,
    val accentColor: Color
)

/**
 * Screen 9 - Template Picker
 * 2-Column visual grid of 10 invoice templates. Dynamically displays images from app/src/main/res/drawable/ template_<id>.png if placed by user.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatePickerScreen(
    invoiceId: String = "",
    initialTemplateId: String = "modern",
    onTemplateSelected: (String) -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTemplate by remember(initialTemplateId) { mutableStateOf(initialTemplateId) }

    val templates = listOf(
        TemplateInfo("modern", "1. Modern Red", "Crimson header banner", Color(0xFFA00000)),
        TemplateInfo("classic", "2. Classic Boxed", "Traditional black & white", Color(0xFF212121)),
        TemplateInfo("minimal", "3. Minimalist Split", "Clean airy whitespace", Color(0xFF607D8B)),
        TemplateInfo("navy", "4. Executive Navy", "Deep corporate blue", Color(0xFF1A237E)),
        TemplateInfo("emerald", "5. Emerald Green", "Fresh retail green", Color(0xFF2E7D32)),
        TemplateInfo("sunset", "6. Sunset Orange", "Warm creative orange", Color(0xFFE65100)),
        TemplateInfo("purple", "7. Royal Purple", "Elegant royal purple", Color(0xFF4A148C)),
        TemplateInfo("slate", "8. Slate Tech", "Dark tech slate gray", Color(0xFF37474F)),
        TemplateInfo("teal", "9. Teal Ocean", "Vibrant agency teal", Color(0xFF00796B)),
        TemplateInfo("charcoal", "10. Charcoal Bold", "Strong dark contrast", Color(0xFF212121))
    )

    val currentTemplateName = templates.find { it.id == selectedTemplate }?.name ?: "Modern Red"
    val buttonText = "Use $currentTemplateName"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackgroundLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Templates",
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color.Black
            )
            Text(
                text = "Pick a design sample for your invoice PDF.",
                fontSize = 13.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2-Column Visual Grid of Template Card Previews (Automatic Image Lookup from res/drawable/template_<id>.png)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 90.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(templates, key = { it.id }) { template ->
                    TemplateGridCard(
                        template = template,
                        isSelected = selectedTemplate == template.id,
                        onClick = { selectedTemplate = template.id }
                    )
                }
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
                            .heightIn(min = 50.dp),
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
fun TemplateGridCard(
    template: TemplateInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val imageDrawableId = templatePreviewImage(template.id)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) PrimaryRed else Color(0xFFE0E0E0),
                    shape = RoundedCornerShape(14.dp)
                ),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFAFAFA)),
                contentAlignment = Alignment.TopCenter
            ) {
                if (imageDrawableId != 0) {
                    Image(
                        painter = painterResource(id = imageDrawableId),
                        contentDescription = template.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    TemplateMiniPreview(template = template)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = template.name,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color.Black
        )

        Text(
            text = template.description,
            fontSize = 11.sp,
            color = Color.Gray,
            maxLines = 1
        )
    }
}

@Composable
fun TemplateMiniPreview(template: TemplateInfo) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        // Document Header Simulation with Real Sample Text
        if (template.id != "classic" && template.id != "minimal") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(template.accentColor, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Acme Corp", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                    Text("INVOICE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                }
            }
        } else if (template.id == "classic") {
            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(template.accentColor))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Acme Corp", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                Text("INVOICE", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 8.sp)
            }
            Box(modifier = Modifier.fillMaxWidth().padding(top = 2.dp).height(1.dp).background(Color.DarkGray))
        } else {
            // Minimal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Acme Corp", color = template.accentColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("INVOICE", color = Color.Gray, fontSize = 8.sp)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bill To section
        Text("BILL TO", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = template.accentColor)
        Text("John Doe", fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)

        Spacer(modifier = Modifier.height(6.dp))

        // Table Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(if (template.id == "minimal") Color.Transparent else template.accentColor.copy(alpha = 0.15f), RoundedCornerShape(2.dp))
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ITEM", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                Text("AMT", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Sample Item Rows
        val sampleItems = listOf(
            "Logo Design" to "$ 150",
            "Web Dev" to "$ 1,200",
            "Consulting" to "$ 100"
        )
        sampleItems.forEach { (name, price) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(name, fontSize = 7.sp, color = Color.DarkGray, maxLines = 1)
                Text(price, fontSize = 7.sp, fontWeight = FontWeight.Medium, color = Color.Black)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Totals Box
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (template.id != "classic" && template.id != "minimal") {
                Box(
                    modifier = Modifier
                        .background(template.accentColor, RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("TOTAL $ 1,450", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                }
            } else {
                Box(
                    modifier = Modifier
                        .border(1.dp, Color.Black, RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("TOTAL $ 1,450", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                }
            }
        }
    }
}

/**
 * Sample picture for each template. Referenced directly (not looked up by name) so the release
 * build's resource shrinking keeps the pictures. Returns 0 when a template has no picture.
 */
fun templatePreviewImage(templateId: String): Int = when (templateId) {
    "modern" -> R.drawable.template_modern
    "classic" -> R.drawable.template_classic
    "minimal" -> R.drawable.template_minimal
    "executive", "navy" -> R.drawable.template_navy
    "emerald" -> R.drawable.template_emerald
    "sunset" -> R.drawable.template_sunset
    "purple" -> R.drawable.template_purple
    "slate" -> R.drawable.template_slate
    "teal" -> R.drawable.template_teal
    "charcoal" -> R.drawable.template_charcoal
    else -> 0
}
