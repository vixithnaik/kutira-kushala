package com.kutirakushala.ui.screens.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kutirakushala.data.model.ChatThread
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.InAppChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInboxScreen(
    currentUserUid: String,
    currentUserRole: String,
    viewModel: InAppChatViewModel,
    onThreadClick: (threadId: String, otherPartyName: String, sellerUid: String, myName: String) -> Unit,
    onBack: () -> Unit,
    onOrders: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null
) {
    val threads by viewModel.threads.collectAsState()

    LaunchedEffect(currentUserUid) {
        if (currentUserRole == "buyer") viewModel.loadBuyerThreads(currentUserUid)
        else viewModel.loadSellerThreads(currentUserUid)
    }

    Scaffold(containerColor = Parchment,
        topBar = {
            TopAppBar(title = { Text("Messages", fontWeight = FontWeight.SemiBold, color = Midnight) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Parchment))
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = false,
                    onClick  = { onHome?.invoke() ?: onBack() },
                    icon     = { Icon(Icons.Default.Home, null) },
                    label    = { Text("Home") },
                    colors   = NavigationBarItemDefaults.colors(indicatorColor = SurfaceGreen, selectedIconColor = Forest, selectedTextColor = Forest)
                )
                NavigationBarItem(
                    selected = true,
                    onClick  = {},
                    icon     = { Icon(Icons.Default.Forum, null) },
                    label    = { Text("Messages") },
                    colors   = NavigationBarItemDefaults.colors(indicatorColor = SurfaceGreen, selectedIconColor = Forest, selectedTextColor = Forest)
                )
                NavigationBarItem(
                    selected = false,
                    onClick  = { onOrders?.invoke() },
                    icon     = { Icon(Icons.Default.ShoppingBag, null) },
                    label    = { Text("Orders") },
                    colors   = NavigationBarItemDefaults.colors(indicatorColor = SurfaceGreen, selectedIconColor = Forest, selectedTextColor = Forest)
                )
            }
        }
    ) { padding ->
        if (threads.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Forum, null, tint = Color(0xFF888888), modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("No conversations yet", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF555555))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (currentUserRole == "buyer") "Tap 'Chat with Seller' on any business profile to start"
                        else "Buyers will appear here when they message you",
                        style = MaterialTheme.typography.bodyMedium, color = Color(0xFF666666)
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(threads, key = { it.id }) { thread ->
                    val otherName  = if (currentUserRole == "buyer") thread.sellerName else thread.buyerName
                    val myName     = if (currentUserRole == "buyer") thread.buyerName  else thread.sellerName
                    val unread     = if (currentUserRole == "buyer") thread.buyerUnread else thread.sellerUnread
                    ThreadCard(thread = thread, otherName = otherName, unreadCount = unread,
                        currentRole = currentUserRole,
                        onClick = { onThreadClick(thread.id, otherName, thread.sellerUid, myName) })
                }
            }
        }
    }
}

@Composable
private fun ThreadCard(thread: ChatThread, otherName: String, unreadCount: Int, currentRole: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(if (unreadCount > 0) 3.dp else 1.dp)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(48.dp).background(
                if (currentRole == "buyer") Terracotta.copy(alpha = 0.15f) else Forest.copy(alpha = 0.15f),
                RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                Text(otherName.firstOrNull()?.toString()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (currentRole == "buyer") Terracotta else Forest,
                    fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(otherName, style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Normal, color = Midnight)
                    if (unreadCount > 0) {
                        Box(modifier = Modifier.size(20.dp).background(Forest, RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center) {
                            Text(if (unreadCount > 9) "9+" else unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(thread.businessName, style = MaterialTheme.typography.labelSmall, color = Terracotta)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (thread.lastMessageRole == "ai") {
                        Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF555555), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(thread.lastMessage, style = MaterialTheme.typography.bodyMedium,
                        color = if (unreadCount > 0) Midnight else Color(0xFF555555),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF666666), modifier = Modifier.size(20.dp))
        }
    }
}