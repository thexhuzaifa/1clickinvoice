package com.invoice.oneclick.ui.screens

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
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight

/**
 * Screen 3 - Clients (tab)
 * Client list from database with search bar, initial avatars, phone/email, Edit, and Delete actions.
 */
@Composable
fun ClientsScreen(
    modifier: Modifier = Modifier,
    clients: List<Client> = emptyList(),
    showAddSheet: Boolean = false,
    onAddSheetDismiss: () -> Unit = {},
    onSaveClient: (client: Client) -> Unit = {},
    onDeleteClient: (client: Client) -> Unit = {},
    onClientClick: (Long) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingClient by remember { mutableStateOf<Client?>(null) }

    val filteredClients = clients.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.phone.contains(searchQuery) || it.email.contains(searchQuery, ignoreCase = true)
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
                placeholder = { Text("Search clients", color = Color.Gray) },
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

            if (filteredClients.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No clients yet. Tap + Add Client in header to start.", color = Color.Gray, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredClients) { client ->
                        ClientCard(
                            client = client,
                            onClick = { editingClient = client },
                            onDelete = { onDeleteClient(client) }
                        )
                    }
                }
            }
        }
    }

    // Add new client sheet
    if (showAddSheet) {
        AddClientSheet(
            onDismiss = onAddSheetDismiss,
            onSaveClient = { name, phone, email, address ->
                onAddSheetDismiss()
                onSaveClient(Client(name = name, phone = phone, email = email, address = address))
            }
        )
    }

    // Edit client sheet
    editingClient?.let { client ->
        AddClientSheet(
            initialName = client.name,
            initialPhone = client.phone,
            initialEmail = client.email,
            initialAddress = client.address,
            onDismiss = { editingClient = null },
            onSaveClient = { name, phone, email, address ->
                val updated = client.copy(name = name, phone = phone, email = email, address = address)
                editingClient = null
                onSaveClient(updated)
            }
        )
    }
}

@Composable
fun ClientCard(
    client: Client,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val initials = client.name.split(" ").mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString("").uppercase().ifEmpty { "C" }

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
                    text = initials,
                    color = PrimaryRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = client.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.Black
                )
                if (client.phone.isNotEmpty() || client.email.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = client.phone.ifEmpty { client.email },
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Client",
                    tint = Color.Gray
                )
            }
        }
    }
}
