package com.kutirakushala.ui.screens.buyer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kutirakushala.data.model.Address
import com.kutirakushala.data.model.Order
import com.kutirakushala.data.model.Product
import com.kutirakushala.ui.components.*
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.AuthViewModel
import com.kutirakushala.viewmodel.BusinessViewModel
import com.kutirakushala.viewmodel.InAppChatViewModel
import com.kutirakushala.viewmodel.OrderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessDetailScreen(
    businessId: String,
    buyerUid: String,
    buyerName: String,
    buyerLocation: String,
    businessViewModel: BusinessViewModel,
    chatViewModel: InAppChatViewModel,
    orderViewModel: OrderViewModel,
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onOpenChat: (threadId: String, sellerName: String, sellerUid: String) -> Unit
) {
    LaunchedEffect(businessId) {
        businessViewModel.loadMyBusiness(businessId)
        businessViewModel.loadProducts(businessId)
    }
    LaunchedEffect(buyerUid) {
        if (buyerUid.isNotBlank()) authViewModel.loadAddresses(buyerUid)
    }

    val business       by businessViewModel.myBusiness.collectAsState()
    val products       by businessViewModel.products.collectAsState()
    val savedAddresses by authViewModel.addresses.collectAsState()
    var startingChat   by remember { mutableStateOf(false) }

    // Add to Bag state
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var bagQty          by remember { mutableStateOf("") }
    var bagNote         by remember { mutableStateOf("") }
    var orderPlaced     by remember { mutableStateOf(false) }

    // 2-step dialog state
    var dialogStep      by remember { mutableStateOf(1) }
    val defaultAddr = savedAddresses.firstOrNull { it.isDefault } ?: savedAddresses.firstOrNull()
    var selectedAddress by remember(savedAddresses) { mutableStateOf(defaultAddr) }
    var addingNewAddr   by remember { mutableStateOf(false) }
    var newAddrLabel    by remember { mutableStateOf("") }
    var newAddrFull     by remember { mutableStateOf("") }

    fun resetDialog() {
        selectedProduct = null; bagQty = ""; bagNote = ""
        dialogStep = 1; addingNewAddr = false; newAddrLabel = ""; newAddrFull = ""
    }

    if (selectedProduct != null) {
        val prod = selectedProduct!!
        val qty   = bagQty.toIntOrNull() ?: 0
        val total = qty * prod.wholesalePrice

        AlertDialog(
            onDismissRequest = { resetDialog() },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (dialogStep == 1) Icons.Default.ShoppingCart else Icons.Default.LocationOn,
                        null, tint = Forest
                    )
                    Column {
                        Text(
                            if (dialogStep == 1) "Add to Bag" else "Delivery Address",
                            fontWeight = FontWeight.Bold, color = Color(0xFF1C1C1E)
                        )
                        Text(
                            if (dialogStep == 1) "Step 1 of 2 — Order details"
                            else "Step 2 of 2 — Where to deliver",
                            fontSize = 12.sp, color = Color(0xFF555555)
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (dialogStep == 1) {
                        // ── Step 1: product / qty / note ──────────────────────
                        Surface(shape = RoundedCornerShape(10.dp), color = SurfaceGreen) {
                            Row(Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(prod.name, fontWeight = FontWeight.SemiBold, color = Midnight)
                                Text("₹${prod.wholesalePrice.toInt()}/${prod.unit}",
                                    color = Forest, fontWeight = FontWeight.Bold)
                            }
                        }
                        // Stock availability info
                        if (prod.stockQty > 0) {
                            val stockColor = if (prod.stockQty <= prod.reorderThreshold)
                                Color(0xFFFFB300) else Color(0xFF43A047)
                            Surface(shape = RoundedCornerShape(8.dp),
                                color = stockColor.copy(0.08f),
                                modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        if (prod.stockQty <= prod.reorderThreshold)
                                            Icons.Default.Warning else Icons.Default.CheckCircle,
                                        null, tint = stockColor, modifier = Modifier.size(14.dp))
                                    Text(
                                        if (prod.stockQty <= prod.reorderThreshold)
                                            "Only ${prod.stockQty} ${prod.unit}s available — order soon"
                                        else "${prod.stockQty} ${prod.unit}s available",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = stockColor, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        // Qty exceeded stock warning
                        if (qty > prod.stockQty && prod.stockQty > 0) {
                            Surface(shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFEF5350).copy(0.08f),
                                modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Error, null,
                                        tint = Color(0xFFEF5350), modifier = Modifier.size(14.dp))
                                    Text("Qty exceeds available stock (${prod.stockQty}). Seller may need extra production time.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFEF5350))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = bagQty,
                            onValueChange = { bagQty = it.filter { c -> c.isDigit() } },
                            label = { Text("Quantity (min ${prod.minOrder} ${prod.unit}s)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF1C1C1E), unfocusedTextColor = Color(0xFF1C1C1E),
                                unfocusedLabelColor = Color(0xFF555555), unfocusedPlaceholderColor = Color(0xFF666666),
                                focusedBorderColor = Forest, focusedLabelColor = Forest),
                            modifier = Modifier.fillMaxWidth(), singleLine = true
                        )
                        OutlinedTextField(
                            value = bagNote, onValueChange = { bagNote = it },
                            label = { Text("Note (optional)") },
                            placeholder = { Text("Special instructions…") },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF1C1C1E), unfocusedTextColor = Color(0xFF1C1C1E),
                                unfocusedLabelColor = Color(0xFF555555), unfocusedPlaceholderColor = Color(0xFF666666),
                                focusedBorderColor = Forest, focusedLabelColor = Forest),
                            modifier = Modifier.fillMaxWidth(), maxLines = 3
                        )
                        if (qty >= prod.minOrder) {
                            Surface(shape = RoundedCornerShape(10.dp),
                                color = Forest.copy(alpha = 0.08f)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total", color = Color(0xFF1C1C1E), fontWeight = FontWeight.Medium)
                                    Text("₹${total.toInt()}", color = Forest,
                                        fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                            }
                        }
                    } else {
                        // ── Step 2: address ────────────────────────────────────
                        Surface(shape = RoundedCornerShape(10.dp), color = SurfaceGreen) {
                            Row(Modifier.fillMaxWidth().padding(12.dp),
                                Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(prod.name, fontWeight = FontWeight.SemiBold, color = Midnight)
                                Text("$qty ${prod.unit}  •  ₹${total.toInt()}",
                                    color = Forest, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (savedAddresses.isEmpty() && !addingNewAddr) {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFFF3CD),
                                modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.Info, null, tint = Color(0xFF856404),
                                        modifier = Modifier.size(16.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("No delivery address saved.", color = Color(0xFF856404),
                                            fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("Add one below to complete your order.",
                                            color = Color(0xFF856404), fontSize = 12.sp)
                                    }
                                }
                            }
                            OutlinedButton(onClick = { addingNewAddr = true },
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Forest),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Forest)) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp), tint = Forest)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Delivery Address", color = Forest)
                            }
                        } else if (addingNewAddr) {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF7F4F1),
                                modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("New Delivery Address", fontWeight = FontWeight.SemiBold,
                                        color = Midnight, fontSize = 14.sp)
                                    OutlinedTextField(
                                        value = newAddrLabel, onValueChange = { newAddrLabel = it },
                                        label = { Text("Address Name *  (e.g. Home, Office)") },
                                        leadingIcon = { Icon(Icons.Default.Label, null, modifier = Modifier.size(18.dp)) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color(0xFF1C1C1E), unfocusedTextColor = Color(0xFF1C1C1E),
                                            unfocusedLabelColor = Color(0xFF6B7280),
                                            focusedBorderColor = Forest, focusedLabelColor = Forest),
                                        modifier = Modifier.fillMaxWidth(), singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = newAddrFull, onValueChange = { newAddrFull = it },
                                        label = { Text("Full Address (Street, City, PIN) *") },
                                        leadingIcon = { Icon(Icons.Default.Home, null, modifier = Modifier.size(18.dp)) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color(0xFF1C1C1E), unfocusedTextColor = Color(0xFF1C1C1E),
                                            unfocusedLabelColor = Color(0xFF6B7280),
                                            focusedBorderColor = Forest, focusedLabelColor = Forest),
                                        modifier = Modifier.fillMaxWidth(), maxLines = 2
                                    )
                                    if (savedAddresses.isNotEmpty()) {
                                        TextButton(onClick = { addingNewAddr = false; newAddrLabel = ""; newAddrFull = "" }) {
                                            Text("← Use saved address instead", color = Forest, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            // Inline selectable saved address list
                            Text("Select delivery address", style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF555555))
                            savedAddresses.forEach { addr ->
                                val isSelected = selectedAddress?.id == addr.id
                                Surface(
                                    onClick = { selectedAddress = addr },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) SurfaceGreen else Color(0xFFF7F4F1),
                                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, Forest) else null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Default.LocationOn, null,
                                            tint = if (isSelected) Forest else Color(0xFF666666),
                                            modifier = Modifier.size(18.dp))
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(addr.label, fontWeight = FontWeight.SemiBold,
                                                    color = Midnight, fontSize = 13.sp)
                                                if (addr.isDefault) {
                                                    Surface(shape = RoundedCornerShape(4.dp),
                                                        color = Forest.copy(alpha = 0.12f)) {
                                                        Text("Default", fontSize = 10.sp, color = Forest,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                                    }
                                                }
                                            }
                                            Text(addr.fullAddress, color = Color(0xFF4A3F3A),
                                                fontSize = 12.sp, maxLines = 2)
                                        }
                                        if (isSelected) Icon(Icons.Default.CheckCircle, null,
                                            tint = Forest, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            TextButton(onClick = { addingNewAddr = true }) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp), tint = Forest)
                                Spacer(Modifier.width(4.dp))
                                Text("Use a different address", color = Forest, fontSize = 13.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val biz = business
                if (dialogStep == 1) {
                    Button(
                        onClick = { dialogStep = 2 },
                        enabled = qty >= prod.minOrder && biz != null,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)
                    ) {
                        Text("Next", color = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp), tint = White)
                    }
                } else {
                    val addrReady = selectedAddress != null ||
                            (addingNewAddr && newAddrLabel.isNotBlank() && newAddrFull.isNotBlank())
                    Button(
                        onClick = {
                            if (biz != null) {
                                val addrForOrder = if (addingNewAddr && newAddrLabel.isNotBlank() && newAddrFull.isNotBlank()) {
                                    authViewModel.saveAddress(buyerUid, newAddrLabel, newAddrFull,
                                        isDefault = savedAddresses.isEmpty())
                                    "$newAddrLabel: $newAddrFull"
                                } else {
                                    "${selectedAddress?.label.orEmpty()}: ${selectedAddress?.fullAddress.orEmpty()}"
                                }
                                val order = Order(
                                    threadId        = "",
                                    buyerUid        = buyerUid,
                                    buyerName       = buyerName,
                                    sellerUid       = biz.ownerUid,
                                    sellerName      = biz.ownerName.ifBlank { biz.businessName },
                                    businessName    = biz.businessName,
                                    productName     = prod.name,
                                    quantity        = qty,
                                    unit            = prod.unit,
                                    pricePerUnit    = prod.wholesalePrice,
                                    totalPrice      = qty * prod.wholesalePrice,
                                    note            = bagNote,
                                    deliveryAddress = addrForOrder
                                )
                                orderViewModel.placeOrder(order) {}
                                orderPlaced = true
                                resetDialog()
                            }
                        },
                        enabled = addrReady && biz != null,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)
                    ) { Text("Place Order", color = Color.White) }
                }
            },
            dismissButton = {
                if (dialogStep == 2) {
                    TextButton(onClick = { dialogStep = 1 }) {
                        Icon(Icons.Default.ChevronLeft, null, modifier = Modifier.size(16.dp), tint = Forest)
                        Spacer(Modifier.width(2.dp))
                        Text("Back", color = Color(0xFF1C1C1E))
                    }
                } else {
                    TextButton(onClick = { resetDialog() }) {
                        Text("Cancel", color = Color(0xFF555555))
                    }
                }
            }
        )
    }

    Scaffold(
        containerColor = Parchment,
        topBar = {
            TopAppBar(
                title = { Text(business?.businessName ?: "Business",
                    fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Parchment)
            )
        }
    ) { padding ->
        if (business == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Forest)
            }
            return@Scaffold
        }

        val biz = business!!

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Order placed banner
            if (orderPlaced) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceGreen)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = Forest)
                            Column {
                                Text("Order placed!", fontWeight = FontWeight.SemiBold,
                                    color = Forest)
                                Text("Check the Orders tab to track it.",
                                    style = MaterialTheme.typography.bodySmall, color = Midnight)
                            }
                        }
                    }
                }
            }

            // Profile card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(16.dp))
                                    .background(SurfaceGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                if (biz.profileImageUrl.isNotEmpty()) {
                                    AsyncImage(model = biz.profileImageUrl, contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize())
                                } else {
                                    Icon(Icons.Default.Store, null, tint = Forest,
                                        modifier = Modifier.size(40.dp))
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(biz.businessName, style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold, color = Midnight)
                                Text(biz.skillArea, style = MaterialTheme.typography.bodyLarge,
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
                                color = if (biz.capacityReady) Forest.copy(0.1f)
                                else Color(0xFFF5F5F5)) {
                                Text(if (biz.capacityReady) "🟢 Ready" else "🔴 Busy",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (biz.capacityReady) Forest else Color(0xFF555555),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }

                        if (biz.bio.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(biz.bio, style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF444444))
                        }

                        Spacer(Modifier.height(16.dp))
                        CapacityMeterBar(biz.capacityThisWeek)
                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = {
                                startingChat = true
                                chatViewModel.getOrCreateThread(
                                    buyerUid    = buyerUid,
                                    buyerName   = buyerName,
                                    sellerUid   = biz.ownerUid,
                                    sellerName  = biz.ownerName.ifBlank { biz.businessName },
                                    businessName = biz.businessName,
                                    onThreadId  = { threadId ->
                                        startingChat = false
                                        onOpenChat(threadId,
                                            biz.ownerName.ifBlank { biz.businessName },
                                            biz.ownerUid)
                                    }
                                )
                            },
                            enabled = !startingChat,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            if (startingChat)
                                CircularProgressIndicator(modifier = Modifier.size(20.dp),
                                    color = Color.White, strokeWidth = 2.dp)
                            else {
                                Icon(Icons.Default.Chat, null, modifier = Modifier.size(18.dp), tint = White)
                                Spacer(Modifier.width(8.dp))
                                Text("Chat with Seller", style = MaterialTheme.typography.titleMedium, color = White)
                            }
                        }
                    }
                }
            }

            // Products
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader("Product Catalog")
                    if (products.isNotEmpty())
                        Text("${products.size} items",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF555555))
                }
                // Stock health chips
                val outCount  = products.count { it.stockQty == 0 }
                val lowCount  = products.count { it.stockQty in 1..it.reorderThreshold }
                val okCount   = products.count { it.stockQty > it.reorderThreshold }
                if (products.any { it.stockQty >= 0 }) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (okCount > 0) StockChip("$okCount In Stock", Color(0xFF43A047))
                        if (lowCount > 0) StockChip("$lowCount Low", Color(0xFFFFB300))
                        if (outCount > 0) StockChip("$outCount Out", Color(0xFFEF5350))
                    }
                }
            }

            if (products.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center) {
                        Text("No products listed yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF555555))
                    }
                }
            } else {
                items(products, key = { it.id }) { product ->
                    BuyerProductCard(
                        product = product,
                        onAddToBag = { selectedProduct = product }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun StockChip(label: String, color: Color) {
    Surface(shape = RoundedCornerShape(20.dp), color = color.copy(alpha = 0.10f)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun BuyerProductCard(product: Product, onAddToBag: () -> Unit) {
    val isOutOfStock = product.stockQty == 0
    val isLowStock   = !isOutOfStock && product.stockQty in 1..product.reorderThreshold
    val stockColor   = when {
        isOutOfStock -> Color(0xFFEF5350)
        isLowStock   -> Color(0xFFFFB300)
        else         -> Color(0xFF43A047)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOutOfStock) Color(0xFFFAFAFA) else Color.White
        ),
        elevation = CardDefaults.cardElevation(if (isOutOfStock) 0.dp else 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // ── Top status strip (only for out-of-stock or low stock) ────────
            if (isOutOfStock || isLowStock) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(stockColor.copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        if (isOutOfStock) Icons.Default.Block else Icons.Default.Warning,
                        null, tint = stockColor, modifier = Modifier.size(13.dp)
                    )
                    Text(
                        if (isOutOfStock) "Out of Stock — seller restocking soon"
                        else "Only ${product.stockQty} ${product.unit}s left",
                        style = MaterialTheme.typography.labelSmall,
                        color = stockColor, fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // ── Card body ─────────────────────────────────────────────────────
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Thumbnail
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isOutOfStock) Color(0xFFEEEEEE) else Color(0xFFF0ECDC)),
                    contentAlignment = Alignment.Center
                ) {
                    if (product.imageUrl.isNotEmpty()) {
                        AsyncImage(
                            model = product.imageUrl, contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            alpha = if (isOutOfStock) 0.4f else 1f
                        )
                    } else {
                        Icon(
                            Icons.Default.Inventory2, null,
                            tint = if (isOutOfStock) Color(0xFF888888) else Khaki,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                // ── Text column ───────────────────────────────────────────────
                Column(modifier = Modifier.weight(1f)) {
                    // Name
                    Text(
                        product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOutOfStock) Color(0xFF666666) else Midnight
                    )
                    // Description — full text, no truncation
                    if (product.description.isNotBlank()) {
                        Text(
                            product.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF555555)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    // Price + min order on one line
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "₹${product.wholesalePrice.toInt()}/${product.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isOutOfStock) Color(0xFF666666) else Forest
                        )
                        Text(
                            "Min ${product.minOrder} ${product.unit}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF555555)
                        )
                    }
                    // Stock pill on its OWN line — no overflow
                    if (!isOutOfStock && product.stockQty > 0) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = stockColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                "${product.stockQty} ${product.unit}s available",
                                style = MaterialTheme.typography.labelSmall,
                                color = stockColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    // Production time hint
                    if (product.productionTime > 0 && !isOutOfStock) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "⏱ ~${product.productionTime} days / batch",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF555555)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // Add button or Unavailable — placed inside the text column
                    // so it never squeezes the content
                    if (isOutOfStock) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEEEEEE)
                        ) {
                            Text(
                                "Unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF555555),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = onAddToBag,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.AddShoppingCart, null, modifier = Modifier.size(16.dp), tint = White
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Add to Bag", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}