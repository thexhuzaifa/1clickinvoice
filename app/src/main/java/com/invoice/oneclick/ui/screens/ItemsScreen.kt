package com.invoice.oneclick.ui.screens

import com.invoice.oneclick.util.CurrencyFormatter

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.invoice.oneclick.domain.model.Item
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight

/**
 * Screen 4 - Items (tab)
 * Inventory items listing from database with unit prices, search, Edit, and Delete actions.
 */
@Composable
fun ItemsScreen(
    modifier: Modifier = Modifier,
    itemsList: List<Item> = emptyList(),
    showAddItemSheet: Boolean = false,
    onAddItemSheetDismiss: () -> Unit = {},
    onSaveItem: (item: Item) -> Unit = {},
    onDeleteItem: (item: Item) -> Unit = {},
    currencyCode: String = "$"
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<Item?>(null) }

    val filteredItems = itemsList.filter {
        it.name.contains(searchQuery, ignoreCase = true)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackgroundLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search items", color = Color.Gray) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryRed,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No items yet. Tap + Add Item in header to start.", color = Color.Gray, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredItems) { item ->
                        ItemCard(
                            item = item,
                            onClick = { editingItem = item },
                            onDelete = { onDeleteItem(item) },
                            currencyCode = currencyCode
                        )
                    }
                }
            }
        }
    }

    // Add new item sheet
    if (showAddItemSheet) {
        AddItemSheet(
            onDismiss = onAddItemSheetDismiss,
            onSaveItem = { name, price, unit ->
                onAddItemSheetDismiss()
                onSaveItem(Item(name = name, defaultPrice = price, unit = unit))
            }
        )
    }

    // Edit item sheet
    editingItem?.let { item ->
        AddItemSheet(
            initialName = item.name,
            initialPrice = if (item.defaultPrice > 0) CurrencyFormatter.formatPercent(item.defaultPrice) else "",
            initialUnit = item.unit,
            onDismiss = { editingItem = null },
            onSaveItem = { name, price, unit ->
                val updated = item.copy(name = name, defaultPrice = price, unit = unit)
                editingItem = null
                onSaveItem(updated)
            }
        )
    }
}

@Composable
fun ItemCard(
    item: Item,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    currencyCode: String = "$"
) {
    val initial = item.name.firstOrNull()?.uppercase() ?: "I"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFEBEE)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    color = PrimaryRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.unit,
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }

            Text(
                text = CurrencyFormatter.format(item.defaultPrice, currencyCode),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.Black
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Item",
                    tint = Color.Gray
                )
            }
        }
    }
}
