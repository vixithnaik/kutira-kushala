package com.kutirakushala.ui.screens.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.data.model.Address
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.AuthViewModel
import com.kutirakushala.viewmodel.BusinessViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userName: String,
    userRole: String,
    userUid: String,
    authViewModel: AuthViewModel,
    businessViewModel: BusinessViewModel,
    onSignOut: () -> Unit,
    onEditBusiness: () -> Unit
) {
    val business   by businessViewModel.myBusiness.collectAsState()
    val addresses  by authViewModel.addresses.collectAsState()

    // Load addresses for buyers
    LaunchedEffect(userUid) {
        if (userRole == "buyer" && userUid.isNotBlank()) authViewModel.loadAddresses(userUid)
    }

    // Add-address sheet state
    var showAddSheet   by remember { mutableStateOf(false) }
    var newAddrLabel   by remember { mutableStateOf("") }
    var newAddrFull    by remember { mutableStateOf("") }
    var newAddrDefault by remember { mutableStateOf(false) }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false; newAddrLabel = ""; newAddrFull = ""; newAddrDefault = false },
            containerColor = Color.White
        ) {
            Column(
                Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Add Delivery Address", fontWeight = FontWeight.Bold,
                    color = Midnight, style = MaterialTheme.typography.titleMedium)

                OutlinedTextField(
                    value = newAddrLabel, onValueChange = { newAddrLabel = it },
                    label = { Text("Address Name *  (e.g. Home, Office, Warehouse)") },
                    leadingIcon = { Icon(Icons.Default.Label, null, modifier = Modifier.size(18.dp)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Forest, focusedLabelColor = Forest),
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                OutlinedTextField(
                    value = newAddrFull, onValueChange = { newAddrFull = it },
                    label = { Text("Full Address (Street, City, PIN) *") },
                    leadingIcon = { Icon(Icons.Default.Home, null, modifier = Modifier.size(18.dp)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Forest, focusedLabelColor = Forest),
                    modifier = Modifier.fillMaxWidth(), maxLines = 3
                )
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(
                        checked = newAddrDefault || addresses.isEmpty(),
                        onCheckedChange = { newAddrDefault = it },
                        enabled = addresses.isNotEmpty(),
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Forest)
                    )
                    Text(
                        if (addresses.isEmpty()) "Set as default (first address is always default)"
                        else "Set as default address",
                        style = MaterialTheme.typography.bodyMedium, color = Midnight
                    )
                }

                Button(
                    onClick = {
                        if (newAddrLabel.isNotBlank() && newAddrFull.isNotBlank()) {
                            authViewModel.saveAddress(
                                uid         = userUid,
                                label       = newAddrLabel,
                                fullAddress = newAddrFull,
                                isDefault   = newAddrDefault || addresses.isEmpty()
                            )
                            showAddSheet = false; newAddrLabel = ""; newAddrFull = ""; newAddrDefault = false
                        }
                    },
                    enabled = newAddrLabel.isNotBlank() && newAddrFull.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)
                ) { Text("Save Address", color = White) }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        // Header
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text("Profile", style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, color = Midnight)
            }
        }

        Spacer(Modifier.height(20.dp))

        // Avatar + name card
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(80.dp).background(SurfaceGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        userName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                        fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Forest
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(userName, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = Midnight)
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (userRole == "seller") Forest.copy(0.12f) else Terracotta.copy(0.12f)
                ) {
                    Text(
                        if (userRole == "seller") "Seller" else "Buyer",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (userRole == "seller") Forest else Terracotta,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (userRole == "seller" && business != null) {
                    val biz = business!!
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFFF0EAE4))
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        MiniStat("Business", biz.businessName.take(12), Forest)
                        MiniStat("Category", biz.category, Terracotta)
                        MiniStat("Location", biz.location.take(10), Color(0xFF0277BD))
                    }
                }
            }
        }

        // ── Delivery Addresses (buyers only) ─────────────────────────────────
        if (userRole == "buyer") {
            Spacer(Modifier.height(20.dp))
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(36.dp).background(Terracotta.copy(0.12f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.LocationOn, null, tint = Terracotta, modifier = Modifier.size(18.dp))
                            }
                            Text("Delivery Addresses", fontWeight = FontWeight.SemiBold,
                                color = Midnight, style = MaterialTheme.typography.titleSmall)
                        }
                        TextButton(onClick = { showAddSheet = true }) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp), tint = Forest)
                            Spacer(Modifier.width(4.dp))
                            Text("Add", color = Forest, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (addresses.isEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFFF3CD),
                            modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Info, null, tint = Color(0xFF856404), modifier = Modifier.size(16.dp))
                                Text("No saved addresses yet. Add one to speed up ordering.",
                                    color = Color(0xFF856404), fontSize = 13.sp)
                            }
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        addresses.forEachIndexed { index, addr ->
                            if (index > 0) HorizontalDivider(color = Color(0xFFF0EAE4),
                                modifier = Modifier.padding(vertical = 8.dp))
                            AddressRow(
                                address   = addr,
                                onSetDefault = { authViewModel.setDefaultAddress(userUid, addr.id) },
                                onDelete     = { authViewModel.deleteAddress(userUid, addr.id) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Menu items
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(Modifier.padding(vertical = 8.dp)) {
                if (userRole == "seller") {
                    ProfileMenuItem(icon = Icons.Default.Store, label = "Edit Business Profile",
                        color = Forest, onClick = onEditBusiness)
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF0EAE4))
                }
                ProfileMenuItem(icon = Icons.Default.Info, label = "About Kutira-Kushala",
                    color = Color(0xFF0277BD), onClick = {})
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF0EAE4))
                ProfileMenuItem(icon = Icons.Default.Policy, label = "Privacy Policy",
                    color = Color(0xFF444444), onClick = {})
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color(0xFFF0EAE4))
                ProfileMenuItem(icon = Icons.Default.Logout, label = "Sign Out", color = ErrorRed,
                    onClick = { authViewModel.signOut(); onSignOut() })
            }
        }

        Spacer(Modifier.height(100.dp))
    }
}

@Composable
private fun AddressRow(address: Address, onSetDefault: () -> Unit, onDelete: () -> Unit) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            title = { Text("Delete Address?", fontWeight = FontWeight.Bold, color = Midnight) },
            text = { Text("Remove \"${address.label}\" from your saved addresses?", color = Color(0xFF4A3F3A)) },
            confirmButton = {
                Button(onClick = { onDelete(); showDeleteConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = White),
                    shape = RoundedCornerShape(10.dp)) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = Color(0xFF555555)) }
            }
        )
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(36.dp).background(
            if (address.isDefault) Forest.copy(0.12f) else Color(0xFFF0EAE4), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Default.LocationOn, null,
                tint = if (address.isDefault) Forest else Color(0xFF666666), modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(address.label, fontWeight = FontWeight.SemiBold, color = Midnight, fontSize = 14.sp)
                if (address.isDefault) {
                    Surface(shape = RoundedCornerShape(4.dp), color = Forest.copy(0.12f)) {
                        Text("Default", fontSize = 10.sp, color = Forest,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Text(address.fullAddress, color = Color(0xFF4A3F3A), fontSize = 12.sp, maxLines = 2)
        }
        // Actions
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!address.isDefault) {
                TextButton(onClick = onSetDefault, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                    Text("Set default", fontSize = 11.sp, color = Forest)
                }
            }
            IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, null, tint = ErrorRed, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, color = color, fontSize = 13.sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
    }
}

@Composable
private fun ProfileMenuItem(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.size(38.dp).background(color.copy(0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Text(label, style = MaterialTheme.typography.bodyLarge,
                color = if (label == "Sign Out") ErrorRed else Midnight,
                modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF666666), modifier = Modifier.size(20.dp))
        }
    }
}
