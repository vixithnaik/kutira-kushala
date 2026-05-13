package com.kutirakushala.ui.screens.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.data.model.Order
import com.kutirakushala.data.model.OrderStatus
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.OrderViewModel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    currentUserUid: String,
    currentUserRole: String,
    viewModel: OrderViewModel,
    onBack: () -> Unit,
    onInbox: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null
) {
    val orders  by viewModel.orders.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val error   by viewModel.error.collectAsState()

    val tabs = listOf("All", "Pending", "Accepted", "Completed", "Declined")
    var selectedTab by remember { mutableIntStateOf(0) }

    // No order loading here — the dashboard (BuyerDashboard / SellerDashboard) owns the
    // Firestore listener lifetime. OrdersScreen is purely a display observer so status
    // updates made here (accept / decline / complete) are immediately reflected in both
    // the Orders screen and the Notifications screen via the shared StateFlow.

    val filtered = remember(orders, selectedTab) {
        when (selectedTab) {
            1    -> orders.filter { it.status == OrderStatus.PENDING.name }
            2    -> orders.filter { it.status == OrderStatus.ACCEPTED.name }
            3    -> orders.filter { it.status == OrderStatus.COMPLETED.name }
            4    -> orders.filter { it.status == OrderStatus.DECLINED.name }
            else -> orders
        }
    }

    Scaffold(containerColor = Parchment,
        topBar = {
            TopAppBar(title = { Text("Orders", fontWeight = FontWeight.Bold, color = Midnight) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = Midnight) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White))
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(selected = false, onClick = { onHome?.invoke() ?: onBack() },
                    icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = SurfaceGreen, selectedIconColor = Forest, selectedTextColor = Forest))
                NavigationBarItem(selected = false, onClick = { onInbox?.invoke() },
                    icon = { Icon(Icons.Default.Forum, null) }, label = { Text("Messages") },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = SurfaceGreen, selectedIconColor = Forest, selectedTextColor = Forest))
                NavigationBarItem(selected = true, onClick = {},
                    icon = { Icon(Icons.Default.ShoppingBag, null) }, label = { Text("Orders") },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = SurfaceGreen, selectedIconColor = Forest, selectedTextColor = Forest))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = Color.White,
                contentColor = Forest, edgePadding = 16.dp) {
                tabs.forEachIndexed { index, title ->
                    val count = when (index) {
                        1 -> orders.count { it.status == OrderStatus.PENDING.name }
                        2 -> orders.count { it.status == OrderStatus.ACCEPTED.name }
                        3 -> orders.count { it.status == OrderStatus.COMPLETED.name }
                        4 -> orders.count { it.status == OrderStatus.DECLINED.name }
                        else -> orders.size
                    }
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, fontSize = 13.sp)
                            if (count > 0 && index != 0) {
                                Box(modifier = Modifier.background(
                                    if (index == 1) Terracotta else Forest, RoundedCornerShape(50))
                                    .padding(horizontal = 5.dp, vertical = 1.dp), contentAlignment = Alignment.Center) {
                                    Text("$count", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    })
                }
            }

            error?.let {
                Snackbar(modifier = Modifier.padding(16.dp),
                    action = { TextButton(onClick = viewModel::clearError) { Text("Dismiss") } }) { Text(it) }
            }

            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Forest)
                }
                filtered.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.ShoppingBag, null, tint = Color(0xFF888888), modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("No orders yet", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF555555))
                        if (currentUserRole == "buyer")
                            Text("Chat with a seller to place your first order",
                                style = MaterialTheme.typography.bodySmall, color = Color(0xFF666666))
                    }
                }
                else -> LazyColumn(modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filtered, key = { it.id }) { order ->
                        OrderCard(order = order, currentUserRole = currentUserRole,
                            onAccept = { delivery -> viewModel.acceptOrderWithDelivery(order.id, delivery) },
                            onDecline = { viewModel.declineOrder(order.id) },
                            onComplete = { viewModel.completeOrder(order.id) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AcceptWithDeliveryDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var deliveryText by remember { mutableStateOf("") }
    val quickOptions = listOf("Tomorrow", "In 2 days", "This week", "Next week", "In 2 weeks")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.LocalShipping, null, tint = Forest)
                Text("Expected Delivery", fontWeight = FontWeight.Bold, color = Midnight)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("When can you deliver this order?", color = Color(0xFF666666), fontSize = 14.sp)

                // Quick-select chips
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickOptions.forEach { option ->
                        FilterChip(
                            selected = deliveryText == option,
                            onClick = { deliveryText = option },
                            label = { Text(option, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SurfaceGreen,
                                selectedLabelColor = Forest
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true, selected = deliveryText == option,
                                borderColor = Forest.copy(alpha = 0.3f),
                                selectedBorderColor = Forest
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = deliveryText,
                    onValueChange = { deliveryText = it },
                    label = { Text("Or type a custom date / timeframe") },
                    placeholder = { Text("e.g. 30 April 2026") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Forest, focusedLabelColor = Forest),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (deliveryText.isNotBlank()) onConfirm(deliveryText) },
                enabled = deliveryText.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)
            ) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp), tint = White)
                Spacer(Modifier.width(4.dp))
                Text("Accept Order", color = White)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFF555555)) } }
    )
}

@Composable
private fun OrderCard(
    order: Order,
    currentUserRole: String,
    onAccept: (String) -> Unit,
    onDecline: () -> Unit,
    onComplete: () -> Unit
) {
    val status = try { OrderStatus.valueOf(order.status) } catch (_: Exception) { OrderStatus.PENDING }
    val (statusColor, statusLabel, statusIcon) = when (status) {
        OrderStatus.PENDING   -> Triple(Color(0xFFF59E0B), "Pending",   Icons.Default.Schedule)
        OrderStatus.ACCEPTED  -> Triple(Forest,            "Accepted",  Icons.Default.CheckCircle)
        OrderStatus.DECLINED  -> Triple(ErrorRed,          "Declined",  Icons.Default.Cancel)
        OrderStatus.COMPLETED -> Triple(Color(0xFF6B8F71), "Completed", Icons.Default.Done)
    }

    var showAcceptDialog by remember { mutableStateOf(false) }

    if (showAcceptDialog) {
        AcceptWithDeliveryDialog(
            onConfirm = { delivery -> onAccept(delivery); showAcceptDialog = false },
            onDismiss = { showAcceptDialog = false }
        )
    }

    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(order.productName, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = Midnight, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.background(statusColor.copy(alpha = 0.12f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Icon(statusIcon, null, tint = statusColor, modifier = Modifier.size(14.dp))
                    Text(statusLabel, fontSize = 12.sp, color = statusColor, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))
            val partyLabel = if (currentUserRole == "buyer") "From: ${order.businessName}" else "Buyer: ${order.buyerName}"
            Text(partyLabel, style = MaterialTheme.typography.bodySmall, color = Color(0xFF555555))
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFFF0EAE4))
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrderDetailItem("Quantity", "${order.quantity} ${order.unit}")
                OrderDetailItem("Price/unit", "Rs${order.pricePerUnit.toInt()}")
                OrderDetailItem("Total", "Rs${order.totalPrice.toInt()}", highlight = true)
            }
            if (order.note.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = Parchment) {
                    Text("\"${order.note}\"", style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF4A3F3A), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            // ── Delivery address (shown to both buyer and seller) ──
            if (order.deliveryAddress.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFF0EAE4)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocationOn, null, tint = Terracotta, modifier = Modifier.size(16.dp))
                        Column {
                            Text(
                                if (currentUserRole == "seller") "Buyer's delivery address" else "Deliver to",
                                style = MaterialTheme.typography.labelSmall, color = Terracotta
                            )
                            Text(order.deliveryAddress, fontWeight = FontWeight.Medium,
                                color = Midnight, fontSize = 13.sp, maxLines = 2)
                        }
                    }
                }
            }
            // ── Expected delivery (shown for both buyer and seller once accepted) ──
            if (order.expectedDelivery.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = SurfaceGreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LocalShipping, null, tint = Forest, modifier = Modifier.size(16.dp))
                        Column {
                            Text("Expected Delivery", style = MaterialTheme.typography.labelSmall, color = Forest)
                            Text(order.expectedDelivery, fontWeight = FontWeight.SemiBold, color = Midnight, fontSize = 14.sp)
                        }
                    }
                }
            }
            if (currentUserRole == "seller" && status == OrderStatus.PENDING) {
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDecline, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed)) {
                        Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp), tint = ErrorRed)
                        Spacer(Modifier.width(4.dp)); Text("Decline", color = ErrorRed)
                    }
                    Button(onClick = { showAcceptDialog = true }, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)) {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp), tint = White)
                        Spacer(Modifier.width(4.dp)); Text("Accept", color = White)
                    }
                }
            }
            if (currentUserRole == "seller" && status == OrderStatus.ACCEPTED) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onComplete, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Forest),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Forest)) {
                    Icon(Icons.Default.Done, null, modifier = Modifier.size(16.dp), tint = White)
                    Spacer(Modifier.width(6.dp)); Text("Mark as Completed")
                }
            }
        }
    }
}

@Composable
private fun OrderDetailItem(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
        Text(value, style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) Forest else Midnight)
    }
}