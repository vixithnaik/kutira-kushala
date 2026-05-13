package com.kutirakushala.ui.screens.seller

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun SellerDashboard(
    uid: String,
    sellerName: String,
    authViewModel: AuthViewModel,
    businessViewModel: BusinessViewModel,
    orderViewModel: OrderViewModel,
    chatViewModel: InAppChatViewModel,
    onAddProduct: () -> Unit,
    onChatbot: () -> Unit,
    onInbox: () -> Unit,
    onOrders: () -> Unit,
    onSetupProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    LaunchedEffect(uid) {
        businessViewModel.loadMyBusiness(uid)
        businessViewModel.loadProducts(uid)
        chatViewModel.loadSellerThreads(uid)
        orderViewModel.loadSellerOrders(uid)
    }

    val business by businessViewModel.myBusiness.collectAsState()
    val products by businessViewModel.products.collectAsState()
    val loading  by businessViewModel.loading.collectAsState()
    val unreadCount  by chatViewModel.totalUnread.collectAsState()
    val unreadAlerts by orderViewModel.unreadAlertsCount.collectAsState()

    // 0=Shop, 1=Dashboard, 2=Orders, 3=Notifications, 4=AI Chat, 5=Profile
    var selectedTab        by remember { mutableIntStateOf(0) }
    var showCapacityDialog by remember { mutableStateOf(false) }
    var capacityInput      by remember { mutableStateOf("") }
    var capacityReady      by remember { mutableStateOf(false) }

    LaunchedEffect(business) { business?.let { capacityReady = it.capacityReady } }

    Scaffold(
        containerColor = Parchment,
        topBar = {
            if (selectedTab <= 1 || selectedTab == 5) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                if (selectedTab == 1) "Inventory" else "My Business",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, color = Forest
                            )
                            Text("Welcome, ${sellerName.split(" ").firstOrNull() ?: "Seller"}",
                                style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
                        }
                    },
                    actions = {
                        IconButton(onClick = onInbox) {
                            BadgedBox(badge = {
                                if (unreadCount > 0) Badge(containerColor = Terracotta) {
                                    Text(if (unreadCount > 9) "9+" else "$unreadCount",
                                        style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }) { Icon(Icons.Default.Forum, "Messages", tint = Forest) }
                        }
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
                SNavItem(0, selectedTab, Icons.Default.Inventory2, "My Shop") { selectedTab = it }
                SNavItem(1, selectedTab, Icons.Default.Storefront, "Inventory") { selectedTab = it }
                SNavItem(2, selectedTab, Icons.Default.ShoppingBag, "Orders") { selectedTab = it }
                // Alerts with unread dot — clears via "Mark all read" inside the screen
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = {
                        BadgedBox(badge = {
                            if (unreadAlerts > 0) Badge(
                                containerColor = Terracotta,
                                modifier = Modifier.size(8.dp)
                            )
                        }) { Icon(Icons.Default.Notifications, null) }
                    },
                    label = { Text("Alerts", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Forest, selectedTextColor = Forest, indicatorColor = SurfaceGreen)
                )
                // AI Chat (moved from top nav)
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.SmartToy, null) },
                    label = { Text("AI Chat", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Forest, selectedTextColor = Forest, indicatorColor = SurfaceGreen)
                )
            }
        },
        floatingActionButton = {
            if (selectedTab == 0)
                ExtendedFloatingActionButton(
                    onClick = if (business == null) onSetupProfile else onAddProduct,
                    containerColor = Forest, contentColor = Color.White,
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text(if (business == null) "Setup Profile" else "Add Product") }
                )
        }
    ) { padding ->
        when (selectedTab) {
            0 -> SellerShopTab(padding, business, products, loading, onSetupProfile,
                onUpdateCapacity = {
                    business?.let { biz ->
                        capacityInput = biz.capacityThisWeek.toString()
                        capacityReady = biz.capacityReady
                    }
                    showCapacityDialog = true
                },
                onDeleteProduct = { productId ->
                    business?.let { businessViewModel.deleteProduct(it.id, productId) }
                }
            )
            1 -> SellerInventoryTab(
                padding         = padding,
                businessId      = business?.id,
                products        = products,
                loading         = loading,
                businessViewModel = businessViewModel,
                onAddProduct    = onAddProduct
            )
            2 -> { onOrders(); selectedTab = 0 }
            3 -> Box(Modifier.fillMaxSize().padding(padding)) {
                NotificationsScreen(uid, "seller", orderViewModel)
            }
            4 -> { onChatbot(); selectedTab = 0 }
            5 -> Box(Modifier.fillMaxSize().padding(padding)) {
                ProfileScreen(
                    userName = sellerName,
                    userRole = "seller",
                    userUid  = uid,
                    authViewModel = authViewModel,
                    businessViewModel = businessViewModel,
                    onSignOut = onSignOut,
                    onEditBusiness = onSetupProfile
                )
            }
        }
    }

    if (showCapacityDialog) {
        AlertDialog(
            onDismissRequest = { showCapacityDialog = false },
            title = { Text("Update Capacity", fontWeight = FontWeight.SemiBold, color = Forest) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = capacityInput,
                        onValueChange = { capacityInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Units available this week") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Forest, focusedLabelColor = Forest)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = capacityReady, onCheckedChange = { capacityReady = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Forest,
                                checkedTrackColor = Forest.copy(0.4f)))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(if (capacityReady) "Ready to accept orders"
                            else "Not available this week",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium)
                            Text(if (capacityReady) "Buyers will see you as 'Open'"
                            else "You will appear as 'Busy'",
                                style = MaterialTheme.typography.bodyMedium, color = Color(0xFF555555))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val b = business ?: return@TextButton
                    businessViewModel.updateCapacity(b.id, capacityInput.toIntOrNull() ?: 0, capacityReady)
                    showCapacityDialog = false
                }) { Text("Save", color = Forest, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showCapacityDialog = false }) { Text("Cancel", color = Color(0xFF555555)) } },
            containerColor = Color.White, shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun RowScope.SNavItem(
    index: Int, selected: Int, icon: ImageVector, label: String, onClick: (Int) -> Unit
) {
    NavigationBarItem(
        selected = selected == index, onClick = { onClick(index) },
        icon = { Icon(icon, null) },
        label = { Text(label, fontSize = 10.sp) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Forest, selectedTextColor = Forest, indicatorColor = SurfaceGreen)
    )
}

@Composable
private fun SellerShopTab(
    padding: PaddingValues,
    business: com.kutirakushala.data.model.Business?,
    products: List<com.kutirakushala.data.model.Product>,
    loading: Boolean,
    onSetupProfile: () -> Unit,
    onUpdateCapacity: () -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (business == null) {
            item {
                Card(shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp),
                    modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Store, null, tint = Forest, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(16.dp))
                        Text("Set up your business profile",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold, color = Midnight)
                        Spacer(Modifier.height(8.dp))
                        Text("Create your micro-factory profile so bulk buyers can find and message you.",
                            style = MaterialTheme.typography.bodyMedium, color = Color(0xFF444444))
                        Spacer(Modifier.height(20.dp))
                        KKButton("Get Started", onSetupProfile, Modifier.fillMaxWidth())
                    }
                }
            }
        } else {
            val biz = business
            item {
                Card(shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)) {
                    Column(Modifier.padding(20.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column {
                                Text(biz.businessName, style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold, color = Midnight)
                                Text(biz.skillArea, style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF444444))
                                Row(verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 4.dp)) {
                                    Icon(Icons.Default.LocationOn, null, tint = Terracotta,
                                        modifier = Modifier.size(14.dp))
                                    Text(biz.location, style = MaterialTheme.typography.labelMedium,
                                        color = Terracotta)
                                }
                            }
                            Surface(shape = RoundedCornerShape(10.dp),
                                color = if (biz.capacityReady) Forest.copy(0.1f) else Color(0xFFF5F5F5)) {
                                Text(if (biz.capacityReady) "🟢 Open" else "🔴 Busy",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (biz.capacityReady) Forest else Color(0xFF555555),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        CapacityMeterBar(biz.capacityThisWeek)
                        Spacer(Modifier.height(16.dp))
                        KKButton("Update Capacity", onUpdateCapacity, Modifier.fillMaxWidth(), color = Forest)
                    }
                }
            }
            item { SectionHeader("My Products (${products.size})") }
            if (products.isEmpty()) {
                item { Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                    Text("No products yet. Add your first product!",
                        style = MaterialTheme.typography.bodyMedium, color = Color(0xFF555555)) } }
            } else {
                items(products, key = { it.id }) { product ->
                    ProductCard(product, onDelete = { onDeleteProduct(product.id) })
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun SellerDashboardTab(
    padding: PaddingValues,
    business: com.kutirakushala.data.model.Business?,
    productCount: Int
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { SectionHeader("Your Business Analytics") }
        if (business == null) {
            item { Card(shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                    Text("Set up your profile to see analytics",
                        style = MaterialTheme.typography.bodyLarge, color = Color(0xFF555555)) }
            } }
        } else {
            val biz = business
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SellerStatCard(Icons.Default.Visibility, biz.profileViews.toString(),
                        "Profile Views", Forest, Modifier.weight(1f))
                    SellerStatCard(Icons.Default.Chat, biz.contactTaps.toString(),
                        "Chat Requests", Terracotta, Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SellerStatCard(Icons.Default.Inventory2, productCount.toString(),
                        "Products Listed", Color(0xFF0277BD), Modifier.weight(1f))
                    SellerStatCard(Icons.Default.Speed, "${biz.capacityThisWeek}",
                        "Weekly Capacity",
                        if (biz.capacityReady) Color(0xFF2E7D32) else Color(0xFF555555),
                        Modifier.weight(1f))
                }
            }
            item { SectionHeader("Business Status") }
            item {
                Card(shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        HealthRow("Business Profile", true)
                        HealthRow("Products Listed", productCount > 0)
                        HealthRow("Accepting Orders", biz.capacityReady)
                        HealthRow("Capacity Set", biz.capacityThisWeek > 0)
                    }
                }
            }
            item { SectionHeader("Tips to Get More Buyers") }
            item {
                Card(shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGreen)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TipRow("Add at least 3 products with photos to increase visibility")
                        TipRow("Update your capacity every Monday morning")
                        TipRow("Use AI to write professional product descriptions")
                        TipRow("Reply to buyer messages within 2 hours for best conversion")
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun SellerStatCard(icon: ImageVector, value: String, label: String,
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

@Composable
private fun HealthRow(label: String, isGood: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Midnight)
        Surface(shape = RoundedCornerShape(20.dp),
            color = if (isGood) Forest.copy(0.1f) else Color(0xFFF5F5F5)) {
            Text(if (isGood) "✓ Done" else "Pending",
                style = MaterialTheme.typography.labelSmall,
                color = if (isGood) Forest else Color(0xFF555555),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun TipRow(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(Icons.Default.Lightbulb, null, tint = Forest, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Midnight)
    }
}