package com.kutirakushala.ui.screens.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.kutirakushala.data.model.Order
import com.kutirakushala.data.model.OrderStatus
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.OrderViewModel

private data class NotifItem(
    val icon: ImageVector,
    val iconColor: Color,
    val title: String,
    val body: String,
    val time: String,
    val isUnread: Boolean = false
)

private fun ordersToNotifs(
    orders: List<Order>,
    role: String,
    unreadCount: Int
): List<NotifItem> {
    val relevant = orders.mapNotNull { order ->
        when {
            role == "buyer" && order.status == OrderStatus.ACCEPTED.name ->
                NotifItem(Icons.Default.CheckCircle, Forest,
                    "Order Accepted ✓",
                    "${order.sellerName} accepted your order for ${order.productName}.",
                    formatTs(order.clientTimestamp))
            role == "buyer" && order.status == OrderStatus.DECLINED.name ->
                NotifItem(Icons.Default.Cancel, ErrorRed,
                    "Order Declined",
                    "${order.sellerName} could not fulfil ${order.productName} right now.",
                    formatTs(order.clientTimestamp))
            role == "buyer" && order.status == OrderStatus.COMPLETED.name ->
                NotifItem(Icons.Default.Done, Color(0xFF2E7D32),
                    "Order Completed 🎉",
                    "Your order of ${order.quantity} ${order.unit} of ${order.productName} is complete!",
                    formatTs(order.clientTimestamp))
            role == "seller" && order.status == OrderStatus.PENDING.name ->
                NotifItem(Icons.Default.ShoppingCart, Terracotta,
                    "New Order Received",
                    "${order.buyerName} ordered ${order.quantity} ${order.unit} of ${order.productName}.",
                    formatTs(order.clientTimestamp))
            else -> null
        }
    }.sortedByDescending { it.time }

    // Mark the first `unreadCount` items as unread (most recent ones)
    return relevant.mapIndexed { index, item ->
        item.copy(isUnread = index < unreadCount)
    }
}

private fun formatTs(ts: Long): String {
    if (ts == 0L) return "Just now"
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000     -> "Just now"
        diff < 3_600_000  -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3_600_000}h ago"
        else              -> "${diff / 86_400_000}d ago"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    currentUserUid: String,
    currentUserRole: String,
    orderViewModel: OrderViewModel
) {
    val orders       by orderViewModel.orders.collectAsState()
    val unreadAlerts by orderViewModel.unreadAlertsCount.collectAsState()

    // No order loading here — BuyerDashboard / SellerDashboard own the load lifecycle.
    // This screen is purely a display observer of the shared OrderViewModel state.

    val notifs = remember(orders, unreadAlerts) {
        ordersToNotifs(orders, currentUserRole, unreadAlerts)
    }

    Column(Modifier.fillMaxSize()) {
        // ── Header ────────────────────────────────────────────────────────────
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Notifications", style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, color = Midnight)

                // "Mark all read" button — only visible while there are unread alerts
                if (unreadAlerts > 0) {
                    TextButton(
                        onClick = { orderViewModel.markAlertsViewed() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.DoneAll, null,
                            tint = Forest,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Mark all read",
                            color = Forest,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (notifs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Box(
                        Modifier.size(80.dp).background(SurfaceGreen, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Notifications, null,
                            tint = Forest, modifier = Modifier.size(40.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("All caught up!", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold, color = Midnight)
                    Spacer(Modifier.height(6.dp))
                    Text("Order updates will appear here",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF555555))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifs) { notif ->
                    NotifCard(notif)
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun NotifCard(notif: NotifItem) {
    val cardModifier = if (notif.isUnread)
        Modifier
            .fillMaxWidth()
            .border(1.5.dp, Forest.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    else
        Modifier.fillMaxWidth()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notif.isUnread) SurfaceGreen else Color.White
        ),
        elevation = CardDefaults.cardElevation(if (notif.isUnread) 2.dp else 1.dp),
        modifier = cardModifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(notif.iconColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(notif.icon, null, tint = notif.iconColor, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(notif.title, fontWeight = FontWeight.SemiBold,
                        color = Midnight, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Unread dot indicator
                        if (notif.isUnread) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .background(Terracotta, CircleShape)
                            )
                        }
                        Text(notif.time, style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF555555))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(notif.body, style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF444444))
            }
        }
    }
}