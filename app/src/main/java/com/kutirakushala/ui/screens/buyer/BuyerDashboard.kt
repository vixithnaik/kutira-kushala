package com.kutirakushala.ui.screens.buyer

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.kutirakushala.data.model.PRODUCT_CATEGORIES
import com.kutirakushala.ui.components.*
import com.kutirakushala.ui.screens.shared.NotificationsScreen
import com.kutirakushala.ui.screens.shared.ProfileScreen
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.AuthViewModel
import com.kutirakushala.viewmodel.BusinessViewModel
import com.kutirakushala.viewmodel.InAppChatViewModel
import com.kutirakushala.viewmodel.OrderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyerDashboard(
    buyerUid: String,
    buyerName: String,
    authViewModel: AuthViewModel,
    businessViewModel: BusinessViewModel,
    orderViewModel: OrderViewModel,
    chatViewModel: InAppChatViewModel,
    onBusinessClick: (String) -> Unit,
    onChatbot: () -> Unit,
    onInbox: () -> Unit,
    onOrders: () -> Unit,
    onSignOut: () -> Unit
) {
    val businesses  by businessViewModel.businesses.collectAsState()
    val loading     by businessViewModel.loading.collectAsState()
    val unreadCount by chatViewModel.totalUnread.collectAsState()
    val unreadAlerts by orderViewModel.unreadAlertsCount.collectAsState()

    LaunchedEffect(buyerUid) {
        chatViewModel.loadBuyerThreads(buyerUid)
        orderViewModel.loadBuyerOrders(buyerUid)
    }

    // 0=Discover, 1=Overview, 2=Orders, 3=Notifications, 4=AI Chat, 5=Profile
    var selectedTab      by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery      by remember { mutableStateOf("") }

    LaunchedEffect(selectedCategory) {
        if (selectedTab == 0)
            businessViewModel.loadAllBusinesses(
                if (selectedCategory == "All") null else selectedCategory)
    }
    LaunchedEffect(Unit) { businessViewModel.loadAllBusinesses(null) }

    val filtered = remember(businesses, searchQuery) {
        if (searchQuery.isBlank()) businesses
        else businesses.filter {
            it.businessName.contains(searchQuery, ignoreCase = true) ||
                    it.skillArea.contains(searchQuery, ignoreCase = true) ||
                    it.location.contains(searchQuery, ignoreCase = true)
        }
    }

    val readyCount = businesses.count { it.capacityReady }
    val craftCount = businesses.count { it.category == "Craft" }
    val foodCount  = businesses.count { it.category == "Food" }

    Scaffold(
        containerColor = Parchment,
        topBar = {
            if (selectedTab <= 1 || selectedTab == 5) {
                TopAppBar(
                    title = {
                        Column {
                            Text("Kutira-Kushala", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, color = Forest)
                            Text("Welcome, ${buyerName.split(" ").firstOrNull() ?: "Buyer"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF555555))
                        }
                    },
                    actions = {
                        // Messages badge
                        IconButton(onClick = onInbox) {
                            BadgedBox(badge = {
                                if (unreadCount > 0) Badge(containerColor = Terracotta) {
                                    Text(if (unreadCount > 9) "9+" else "$unreadCount",
                                        style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }) {
                                Icon(Icons.Default.Forum, "Messages", tint = Forest)
                            }
                        }
                        // Profile icon (moved from bottom nav)
                        IconButton(onClick = { selectedTab = 5 }) {
                            Icon(Icons.Default.Person, "Profile", tint = Forest)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Parchment)
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavItem(0, selectedTab, Icons.Default.Search, "Discover") { selectedTab = it }
                NavItem(1, selectedTab, Icons.Default.Dashboard, "Overview") { selectedTab = it }
                NavItem(2, selectedTab, Icons.Default.ShoppingBag, "Orders") { selectedTab = it }
                // Alerts with unread dot — clears via "Mark all read" inside the screen
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick  = { selectedTab = 3 },
                    icon = {
                        BadgedBox(badge = {
                            if (unreadAlerts > 0) Badge(
                                containerColor = Terracotta,
                                modifier = Modifier.size(8.dp)
                            )
                        }) { Icon(Icons.Default.Notifications, null) }
                    },
                    label  = { Text("Alerts", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Forest, selectedTextColor = Forest, indicatorColor = SurfaceGreen)
                )
                // AI Chat (moved from top nav)
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick  = { selectedTab = 4 },
                    icon     = { Icon(Icons.Default.SmartToy, null) },
                    label    = { Text("AI Chat", fontSize = 10.sp) },
                    colors   = NavigationBarItemDefaults.colors(
                        selectedIconColor = Forest, selectedTextColor = Forest, indicatorColor = SurfaceGreen)
                )
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> DiscoverTab(padding, loading, filtered, searchQuery,
                { searchQuery = it }, selectedCategory, { selectedCategory = it }, onBusinessClick)
            1 -> BuyerOverviewTab(padding, businesses.size, readyCount, craftCount, foodCount)
            { selectedTab = 0 }
            2 -> { onOrders(); selectedTab = 0 }
            3 -> Box(Modifier.fillMaxSize().padding(padding)) {
                NotificationsScreen(buyerUid, "buyer", orderViewModel)
            }
            4 -> { onChatbot(); selectedTab = 0 }
            5 -> Box(Modifier.fillMaxSize().padding(padding)) {
                ProfileScreen(
                    userName      = buyerName,
                    userRole      = "buyer",
                    userUid       = buyerUid,
                    authViewModel = authViewModel,
                    businessViewModel = businessViewModel,
                    onSignOut     = onSignOut,
                    onEditBusiness = {}
                )
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(
    index: Int, selected: Int, icon: ImageVector, label: String, onClick: (Int) -> Unit
) {
    NavigationBarItem(
        selected = selected == index,
        onClick  = { onClick(index) },
        icon     = { Icon(icon, null) },
        label    = { Text(label, fontSize = 10.sp) },
        colors   = NavigationBarItemDefaults.colors(
            selectedIconColor = Forest, selectedTextColor = Forest, indicatorColor = SurfaceGreen)
    )
}

@Composable
private fun DiscoverTab(
    padding: PaddingValues, loading: Boolean,
    filtered: List<com.kutirakushala.data.model.Business>,
    searchQuery: String, onSearchChange: (String) -> Unit,
    selectedCategory: String, onCategoryChange: (String) -> Unit,
    onBusinessClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery, onValueChange = onSearchChange,
                placeholder = { Text("Search by product, skill, location…") },
                leadingIcon  = { Icon(Icons.Default.Search, null, tint = Forest) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty())
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, null) }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Forest, unfocusedBorderColor = Color(0xFFDDD5CC),
                    unfocusedContainerColor = Color.White, focusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PRODUCT_CATEGORIES.forEach { cat ->
                    CategoryChip(cat, cat == selectedCategory) { onCategoryChange(cat) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("Businesses")
                if (!loading) Text("${filtered.size} found",
                    style = MaterialTheme.typography.labelLarge, color = Color(0xFF555555))
            }
        }
        if (loading) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                CircularProgressIndicator(color = Forest) } }
        } else if (filtered.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.SearchOff, null, tint = Color(0xFF888888),
                        modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No businesses found", style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF555555))
                }
            } }
        } else {
            items(filtered, key = { it.id }) { biz ->
                BusinessCard(biz) { onBusinessClick(biz.id) }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun BuyerOverviewTab(
    padding: PaddingValues, totalBiz: Int, readyCount: Int,
    craftCount: Int, foodCount: Int, onDiscover: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { SectionHeader("Platform Overview") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(Icons.Default.Store, totalBiz.toString(), "Total Businesses", Forest,
                    Modifier.weight(1f))
                StatCard(Icons.Default.CheckCircle, readyCount.toString(), "Accepting Orders",
                    Color(0xFF2E7D32), Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(Icons.Default.Handyman, craftCount.toString(), "Craft Businesses",
                    Terracotta, Modifier.weight(1f))
                StatCard(Icons.Default.Restaurant, foodCount.toString(), "Food Producers",
                    Color(0xFFE65100), Modifier.weight(1f))
            }
        }
        item { SectionHeader("Quick Actions") }
        item {
            Card(shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Text("Find suppliers now", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold, color = Midnight)
                    Spacer(Modifier.height(6.dp))
                    Text("Browse $readyCount businesses currently accepting bulk orders.",
                        style = MaterialTheme.typography.bodyMedium, color = Color(0xFF444444))
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onDiscover, shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White),
                        modifier = Modifier.fillMaxWidth()) { Text("Browse Businesses", color = White) }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun StatCard(icon: ImageVector, value: String, label: String,
                     color: Color, modifier: Modifier = Modifier) {
    Card(shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp), modifier = modifier) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(44.dp).background(color.copy(0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.height(10.dp))
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
        }
    }
}