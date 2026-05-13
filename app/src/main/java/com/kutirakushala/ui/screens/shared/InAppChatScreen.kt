package com.kutirakushala.ui.screens.shared

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.data.model.InAppMessage
import com.kutirakushala.data.model.Address
import com.kutirakushala.data.model.Order
import com.kutirakushala.data.model.OrderStatus
import com.kutirakushala.data.model.Product
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.BusinessViewModel
import com.kutirakushala.viewmodel.InAppChatViewModel
import com.kutirakushala.viewmodel.OrderViewModel
import com.kutirakushala.viewmodel.AuthViewModel

// ─── Quick-action chip model ─────────────────────────────────────────────────
private data class QuickAction(val label: String, val icon: ImageVector, val draft: String)

private val buyerQuickActions = listOf(
    QuickAction("Place Order",    Icons.Default.ShoppingCart,  ""),
    QuickAction("Ask Price",      Icons.Default.Sell,          "What is your bulk price for "),
    QuickAction("Min. Order?",    Icons.Default.Info,          "What is your minimum order quantity?"),
    QuickAction("Request Sample", Icons.Default.Science,       "Could you send a sample before I place a bulk order?"),
    QuickAction("Delivery Time?", Icons.Default.LocalShipping, "How many days does delivery take to "),
)
private val sellerDefaultActions = listOf(
    QuickAction("Quote Price",      Icons.Default.Sell,           "For bulk orders our price is Rs per unit with a minimum order of "),
    QuickAction("Availability",     Icons.Default.EventAvailable, "I currently have  units ready this week."),
    QuickAction("Request Details",  Icons.Default.HelpOutline,    "Could you share more details - delivery address and preferred delivery date?"),
    QuickAction("Decline Politely", Icons.Default.Cancel,         "I'm sorry, I'm unable to fulfill this order at this time due to capacity constraints."),
)

// ─── Order intent detection ───────────────────────────────────────────────────
private val ORDER_INTENT_KEYWORDS = listOf(
    "need","want","order","buy","purchase","get","send","supply",
    "require","looking for","can you make","can you provide","how much for",
    "interested in","i'd like","i would like","please send","quote"
)
private fun detectsOrderIntent(text: String) =
    ORDER_INTENT_KEYWORDS.any { text.lowercase().contains(it) }

// ─── Follow-up questions (asked one-by-one by seller bot) ────────────────────
private val ACCEPT_FOLLOWUPS = listOf(
    "Great! How many units do you need?",
    "When do you need delivery by?",
    "What is your delivery address?",
    "Any special instructions or customisations? (or reply 'none')"
)

// ─── ORDER_SUMMARY wire protocol ─────────────────────────────────────────────
private const val ORDER_SUMMARY_PREFIX = "ORDER_SUMMARY_KK:"

private fun buildOrderSummaryMsg(
    product: String, qty: String, unit: String, price: Double,
    delivery: String, address: String, note: String,
    sellerUid: String, sellerName: String, bizName: String
): String {
    val q     = qty.trim().toIntOrNull() ?: 1
    val total = q * price.toInt()
    return "${ORDER_SUMMARY_PREFIX}product=$product|qty=$q|unit=$unit|price=${price.toInt()}|" +
            "delivery=$delivery|address=$address|note=$note|total=$total|" +
            "sellerUid=$sellerUid|sellerName=$sellerName|bizName=$bizName"
}

private fun parseOrderSummary(text: String): Map<String, String>? {
    if (!text.startsWith(ORDER_SUMMARY_PREFIX)) return null
    return text.removePrefix(ORDER_SUMMARY_PREFIX).split("|").mapNotNull { p ->
        val i = p.indexOf("="); if (i < 0) null else p.substring(0, i) to p.substring(i + 1)
    }.toMap()
}

// ─── Place Order Dialog (quick order from buyer's "Place Order" chip) ─────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceOrderDialog(
    products: List<Product>,
    fallbackProductName: String, fallbackPrice: Double, fallbackUnit: String,
    savedAddresses: List<Address>,
    onSaveNewAddress: (label: String, full: String) -> Unit,
    onConfirm: (productName: String, pricePerUnit: Double, unit: String, qty: Int, note: String, deliveryAddress: String) -> Unit,
    onDismiss: () -> Unit
) {
    val productList = products.ifEmpty {
        if (fallbackProductName.isNotBlank())
            listOf(Product(name = fallbackProductName, wholesalePrice = fallbackPrice, unit = fallbackUnit))
        else emptyList()
    }

    var selectedProduct   by remember(productList) { mutableStateOf(productList.firstOrNull()) }
    var dropdownExpanded  by remember { mutableStateOf(false) }
    var qtyText           by remember { mutableStateOf("") }
    var note              by remember { mutableStateOf("") }

    // ── Two-step flow ──────────────────────────────────────────────────────────
    // Step 1 = product/qty/note   Step 2 = address confirmation
    var step by remember { mutableStateOf(1) }

    // ── Address state ──────────────────────────────────────────────────────────
    val defaultAddr = savedAddresses.firstOrNull { it.isDefault } ?: savedAddresses.firstOrNull()
    var selectedAddress   by remember(savedAddresses) { mutableStateOf(defaultAddr) }
    var newAddrLabel      by remember { mutableStateOf("") }
    var newAddrFull       by remember { mutableStateOf("") }
    var addingNewAddress  by remember { mutableStateOf(false) }

    val qty   = qtyText.toIntOrNull() ?: 0
    val price = selectedProduct?.wholesalePrice ?: 0.0
    val unit  = selectedProduct?.unit ?: fallbackUnit.ifBlank { "pieces" }
    val total = qty * price

    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(if (step == 1) Icons.Default.ShoppingCart else Icons.Default.LocationOn,
                    null, tint = Forest)
                Column {
                    Text(if (step == 1) "Place Order" else "Delivery Address",
                        fontWeight = FontWeight.Bold, color = Midnight)
                    Text(if (step == 1) "Step 1 of 2 — Order details"
                         else "Step 2 of 2 — Where to deliver",
                        fontSize = 12.sp, color = Color(0xFF555555))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step == 1) {
                    // ── STEP 1: Product / Qty / Note ──────────────────────────
                    if (productList.isEmpty()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFFF3CD)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Info, null, tint = Color(0xFF856404),
                                    modifier = Modifier.size(16.dp))
                                Text("No products listed yet by this seller.",
                                    color = Color(0xFF856404), fontSize = 13.sp)
                            }
                        }
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedProduct?.name ?: "Select a product",
                                onValueChange = {}, readOnly = true,
                                label = { Text("Product") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Forest, focusedLabelColor = Forest),
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                modifier = Modifier.background(Color.White)) {
                                productList.forEach { product ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically) {
                                                Text(product.name, fontWeight = FontWeight.Medium,
                                                    color = Midnight, modifier = Modifier.weight(1f))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Rs${product.wholesalePrice.toInt()}/${product.unit}",
                                                    color = Forest, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            }
                                        },
                                        onClick = { selectedProduct = product; dropdownExpanded = false; qtyText = "" }
                                    )
                                }
                            }
                        }
                        selectedProduct?.let { prod ->
                            Surface(shape = RoundedCornerShape(10.dp), color = SurfaceGreen) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(prod.name, fontWeight = FontWeight.SemiBold, color = Midnight, fontSize = 14.sp)
                                        if (prod.description.isNotBlank())
                                            Text(prod.description, color = Color(0xFF888888), fontSize = 12.sp, maxLines = 1)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Rs${prod.wholesalePrice.toInt()}/${prod.unit}",
                                            color = Forest, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        if (prod.minOrder > 1)
                                            Text("Min: ${prod.minOrder}", color = Color(0xFF888888), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = qtyText, onValueChange = { qtyText = it.filter(Char::isDigit) },
                        label = { Text("Quantity ($unit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Forest, focusedLabelColor = Forest),
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    OutlinedTextField(
                        value = note, onValueChange = { note = it },
                        label = { Text("Note (optional)") },
                        placeholder = { Text("Special instructions...") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Forest, focusedLabelColor = Forest),
                        modifier = Modifier.fillMaxWidth(), maxLines = 3
                    )
                    if (qty > 0 && selectedProduct != null) {
                        Surface(shape = RoundedCornerShape(10.dp), color = Forest.copy(alpha = 0.08f)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween) {
                                Text("Total", color = Midnight, fontWeight = FontWeight.Medium)
                                Text("Rs${total.toInt()}", color = Forest, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                    }
                } else {
                    // ── STEP 2: Address ────────────────────────────────────────
                    // Summary of what they ordered
                    Surface(shape = RoundedCornerShape(10.dp), color = SurfaceGreen) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("${selectedProduct?.name}", fontWeight = FontWeight.SemiBold, color = Midnight)
                            Text("$qty $unit  •  Rs${total.toInt()}", color = Forest, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (savedAddresses.isEmpty() && !addingNewAddress) {
                        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFFF3CD),
                            modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Info, null, tint = Color(0xFF856404), modifier = Modifier.size(16.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("No delivery address saved.", color = Color(0xFF856404),
                                        fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Add one below to complete your order.",
                                        color = Color(0xFF856404), fontSize = 12.sp)
                                }
                            }
                        }
                        OutlinedButton(onClick = { addingNewAddress = true },
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Forest),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Forest)) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Delivery Address")
                        }
                    } else if (addingNewAddress) {
                        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF7F4F1),
                            modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("New Delivery Address", fontWeight = FontWeight.SemiBold, color = Midnight, fontSize = 14.sp)
                                OutlinedTextField(
                                    value = newAddrLabel, onValueChange = { newAddrLabel = it },
                                    label = { Text("Address Name *  (e.g. Home, Office)") },
                                    leadingIcon = { Icon(Icons.Default.Label, null, modifier = Modifier.size(18.dp)) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Forest, focusedLabelColor = Forest),
                                    modifier = Modifier.fillMaxWidth(), singleLine = true
                                )
                                OutlinedTextField(
                                    value = newAddrFull, onValueChange = { newAddrFull = it },
                                    label = { Text("Full Address (Street, City, PIN) *") },
                                    leadingIcon = { Icon(Icons.Default.Home, null, modifier = Modifier.size(18.dp)) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Forest, focusedLabelColor = Forest),
                                    modifier = Modifier.fillMaxWidth(), maxLines = 2
                                )
                                if (savedAddresses.isNotEmpty()) {
                                    TextButton(onClick = { addingNewAddress = false; newAddrLabel = ""; newAddrFull = "" }) {
                                        Text("← Use saved address instead", color = Forest, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        // Inline selectable address list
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
                        TextButton(onClick = { addingNewAddress = true }) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp), tint = Forest)
                            Spacer(Modifier.width(4.dp))
                            Text("Use a different address", color = Forest, fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = { step = 2 },
                    enabled = qty > 0 && selectedProduct != null,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)
                ) {
                    Text("Next", color = White)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp), tint = White)
                }
            } else {
                val addrReady = selectedAddress != null ||
                        (addingNewAddress && newAddrLabel.isNotBlank() && newAddrFull.isNotBlank())
                Button(
                    onClick = {
                        val p = selectedProduct ?: return@Button
                        val addrForOrder = if (addingNewAddress && newAddrLabel.isNotBlank() && newAddrFull.isNotBlank()) {
                            onSaveNewAddress(newAddrLabel, newAddrFull)
                            "$newAddrLabel: $newAddrFull"
                        } else {
                            "${selectedAddress!!.label}: ${selectedAddress!!.fullAddress}"
                        }
                        onConfirm(p.name, p.wholesalePrice, p.unit, qty, note, addrForOrder)
                    },
                    enabled = addrReady,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)
                ) { Text("Place Order", color = White) }
            }
        },
        dismissButton = {
            if (step == 2) {
                TextButton(onClick = { step = 1 }) {
                    Icon(Icons.Default.ChevronLeft, null, modifier = Modifier.size(16.dp), tint = Forest)
                    Spacer(Modifier.width(2.dp))
                    Text("Back", color = Color(0xFF555555))
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFF555555)) }
            }
        }
    )
}

// ─── Seller: Accept / Reject banner ──────────────────────────────────────────
@Composable
private fun SellerOrderIntentBanner(
    buyerMessage: String, onAccept: () -> Unit, onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGreen)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.ShoppingCart, null, tint = Forest, modifier = Modifier.size(16.dp))
                Text("Order request detected", style = MaterialTheme.typography.labelLarge,
                    color = Forest, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "\"${buyerMessage.take(80)}${if (buyerMessage.length > 80) "..." else ""}\"",
                style = MaterialTheme.typography.bodySmall, color = Midnight
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onReject, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed)
                ) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp), tint = Color(0xFF555555))
                    Spacer(Modifier.width(4.dp)); Text("Reject")
                }
                Button(
                    onClick = onAccept, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)
                ) {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp), tint = White)
                    Spacer(Modifier.width(4.dp)); Text("Accept", color = White)
                }
            }
        }
    }
}

// ─── Seller: "Send Order Summary" button (after all 4 answers collected) ──────
@Composable
private fun SendOrderSummaryButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Terracotta, contentColor = White)
    ) {
        Icon(Icons.Default.Receipt, null, modifier = Modifier.size(18.dp), tint = White)
        Spacer(Modifier.width(8.dp))
        Text("Send Order Summary to Buyer", fontWeight = FontWeight.SemiBold)
    }
}

// ─── WhatsApp-style inline option chips ──────────────────────────────────────
// Used during the buyer's follow-up answers (quick-reply options for common answers)
@Composable
private fun InlineOptionChips(options: List<String>, onSelect: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { option ->
            OutlinedButton(
                onClick = { onSelect(option) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Forest),
                border = androidx.compose.foundation.BorderStroke(1.dp, Forest.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(option, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// Quick option sets for each follow-up question
private val followUpOptions = listOf(
    // Q1: How many units?
    listOf("10 units", "25 units", "50 units", "100 units", "Custom quantity"),
    // Q2: Delivery by?
    listOf("Within 2 days", "This week", "Next week", "Within a month"),
    // Q3: Address — no chips, let them type freely
    emptyList(),
    // Q4: Special instructions?
    listOf("none", "Standard packaging please", "Handle with care", "Call before delivery")
)

// ─── Buyer: Order Summary Card (interactive) ──────────────────────────────────
@Composable
private fun BuyerOrderSummaryCard(
    data: Map<String, String>,
    buyerUid: String, buyerName: String,
    threadId: String,
    orderViewModel: OrderViewModel,
    chatViewModel: InAppChatViewModel,
    currentUserName: String, currentUserRole: String,
    onConfirmed: () -> Unit
) {
    var confirmed by remember { mutableStateOf(false) }
    var placing   by remember { mutableStateOf(false) }

    val product    = data["product"]    ?: "Product"
    val qty        = data["qty"]?.toIntOrNull() ?: 1
    val unit       = data["unit"]       ?: "pieces"
    val price      = data["price"]?.toDoubleOrNull() ?: 0.0
    val total      = data["total"]?.toIntOrNull() ?: (qty * price.toInt())
    val delivery   = data["delivery"]   ?: ""
    val address    = data["address"]    ?: ""
    val note       = data["note"]       ?: ""
    val sellerUid  = data["sellerUid"]  ?: ""
    val sellerName = data["sellerName"] ?: ""
    val bizName    = data["bizName"]    ?: ""

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (confirmed) SurfaceGreen else Color(0xFFFFF8F0)
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.5.dp, if (confirmed) Forest else Color(0xFFE8C97A)
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (confirmed) Icons.Default.CheckCircle else Icons.Default.Receipt, null,
                    tint = if (confirmed) Forest else Color(0xFFC4973A),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    if (confirmed) "Order Confirmed! 🎉" else "🧾 Order Summary",
                    fontWeight = FontWeight.Bold,
                    color = if (confirmed) Forest else Midnight, fontSize = 16.sp
                )
            }
            HorizontalDivider(color = Color(0xFFEEE5D5))
            SummaryRow("Product",    product)
            SummaryRow("Quantity",   "$qty $unit")
            SummaryRow("Price/unit", "Rs${price.toInt()}")
            if (delivery.isNotBlank()) SummaryRow("Delivery by", delivery)
            if (address.isNotBlank())  SummaryRow("Address",     address)
            if (note.isNotBlank() && note != "none") SummaryRow("Note", note)
            HorizontalDivider(color = Color(0xFFEEE5D5))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text("Total Amount", fontWeight = FontWeight.SemiBold, color = Midnight)
                Text("Rs$total", fontWeight = FontWeight.Bold, color = Forest, fontSize = 18.sp)
            }
            if (!confirmed) {
                Button(
                    onClick = {
                        placing = true
                        val fullNote = buildString {
                            if (delivery.isNotBlank()) append("Delivery: $delivery. ")
                            if (address.isNotBlank())  append("Address: $address. ")
                            if (note.isNotBlank() && note != "none") append(note)
                        }
                        val order = Order(
                            threadId     = threadId,
                            buyerUid     = buyerUid,
                            buyerName    = buyerName,
                            sellerUid    = sellerUid,
                            sellerName   = sellerName,
                            businessName = bizName,
                            productName  = product,
                            quantity     = qty,
                            unit         = unit,
                            pricePerUnit = price,
                            totalPrice   = qty * price,
                            note         = fullNote,
                            // Auto-created as ACCEPTED (seller already agreed via the flow)
                            status       = OrderStatus.ACCEPTED.name
                        )
                        orderViewModel.placeOrder(order) {
                            placing   = false
                            confirmed = true
                            chatViewModel.sendMessage(
                                threadId, buyerUid, currentUserName, currentUserRole,
                                "✅ Order confirmed! Thank you, looking forward to receiving it."
                            )
                            onConfirmed()
                        }
                    },
                    enabled = !placing,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White)
                ) {
                    if (placing) CircularProgressIndicator(Modifier.size(18.dp), Color.White, 2.dp)
                    else {
                        Icon(Icons.Default.CheckCircle, null, Modifier.size(18.dp), tint = Forest)
                        Spacer(Modifier.width(8.dp))
                        Text("Confirm Order", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF555555), modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall,
            color = Midnight, fontWeight = FontWeight.Medium, modifier = Modifier.weight(2f))
    }
}

// ─── Seller read-only "sent" summary card ─────────────────────────────────────
@Composable
private fun SellerSentSummaryCard(data: Map<String, String>) {
    val product = data["product"] ?: "Product"
    val qty     = data["qty"]     ?: "?"
    val unit    = data["unit"]    ?: "pieces"
    val total   = data["total"]   ?: "?"
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGreen),
        border = androidx.compose.foundation.BorderStroke(1.dp, Forest.copy(alpha = 0.3f))
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.Receipt, null, tint = Forest, modifier = Modifier.size(20.dp))
            Column {
                Text("🧾 Order Summary Sent", fontWeight = FontWeight.SemiBold, color = Forest, fontSize = 14.sp)
                Text("$product × $qty $unit — Total Rs$total",
                    style = MaterialTheme.typography.bodySmall, color = Midnight)
                Text("Waiting for buyer to confirm…",
                    style = MaterialTheme.typography.labelSmall, color = Forest.copy(alpha = 0.7f))
            }
        }
    }
}

// ─── Main InAppChatScreen ─────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppChatScreen(
    threadId: String,
    currentUserUid: String,
    currentUserName: String,
    currentUserRole: String,
    otherPartyName: String,
    productName: String = "",
    capacity: Int = 0,
    capacityUnit: String = "",
    price: Double = 0.0,
    sellerUid: String = "",
    sellerName: String = "",
    businessName: String = "",
    viewModel: InAppChatViewModel,
    orderViewModel: OrderViewModel,
    businessViewModel: BusinessViewModel,
    authViewModel: AuthViewModel,
    onBack: () -> Unit
) {
    val messages     by viewModel.messages.collectAsState()
    val sending      by viewModel.sending.collectAsState()
    val aiSuggestion by viewModel.aiSuggestion.collectAsState()
    val aiLoading    by viewModel.aiLoading.collectAsState()

    // ── Load seller's products for the Place Order dialog ──────────────────────
    val sellerProducts by businessViewModel.products.collectAsState()
    LaunchedEffect(sellerUid) {
        if (sellerUid.isNotBlank()) businessViewModel.loadProducts(sellerUid)
    }

    // ── Load buyer's saved addresses ───────────────────────────────────────────
    val savedAddresses by authViewModel.addresses.collectAsState()
    LaunchedEffect(currentUserUid) {
        if (currentUserRole == "buyer" && currentUserUid.isNotBlank())
            authViewModel.loadAddresses(currentUserUid)
    }

    var inputText       by remember { mutableStateOf("") }
    var showOrderDialog by remember { mutableStateOf(false) }
    var orderSuccess    by remember { mutableStateOf(false) }
    val listState       = rememberLazyListState()

    // ── Accept-flow state machine ─────────────────────────────────────────────
    //
    // KEY DESIGN: all state is LOCAL (in-memory, session only). We never
    // auto-trigger the flow from historical Firestore messages. The ONLY way
    // the flow starts is when the seller taps "Accept" on the banner.
    //
    // To distinguish "new" messages from "history", we snapshot the message
    // count at the moment the seller taps Accept and only process messages
    // that arrive AFTER that snapshot.
    //
    // flowStep:
    //   0 = idle / not started
    //   1 = Q1 sent, waiting for qty
    //   2 = Q2 sent, waiting for delivery date
    //   3 = Q3 sent, waiting for address
    //   4 = Q4 sent, waiting for note
    //   5 = all 4 answers in hand → show "Send Order Summary" button
    var flowStep          by remember { mutableIntStateOf(0) }
    var flowActive        by remember { mutableStateOf(false) }
    var flowEverStarted   by remember { mutableStateOf(false) }
    var collectedQty      by remember { mutableStateOf("") }
    var collectedDelivery by remember { mutableStateOf("") }
    var collectedAddress  by remember { mutableStateOf("") }
    var collectedNote     by remember { mutableStateOf("") }
    // Snapshot of messages.size at the moment Accept was tapped.
    // We ONLY process buyer messages that arrive at index >= this value.
    // Epoch ms when seller tapped Accept — used to ignore pre-existing messages
    var flowStartTimestamp by remember { mutableLongStateOf(0L) }
    // ID of the last buyer message we already processed, to avoid double-counting
    var lastProcessedMsgId by remember { mutableStateOf("") }

    val lastBuyerMsg = remember(messages) { messages.lastOrNull { it.senderRole == "buyer" }?.text ?: "" }

    // Banner: show ONLY when seller side, flow never started this session,
    // AND the most recent seller message in history is NOT one of our follow-up questions
    // (i.e. the flow hasn't already been completed in a prior session).
    val flowAlreadyDoneInHistory = remember(messages) {
        messages.any { it.senderRole == "seller" && it.text in ACCEPT_FOLLOWUPS }
    }
    val lastBuyerIntentMsg = remember(messages) {
        // Find the last buyer message that has order intent AND came BEFORE any follow-up question.
        // This is the original inquiry, not an answer mid-flow.
        val firstFollowUpIdx = messages.indexOfFirst {
            it.senderRole == "seller" && it.text in ACCEPT_FOLLOWUPS
        }
        val searchUntil = if (firstFollowUpIdx >= 0) firstFollowUpIdx else messages.size
        messages.take(searchUntil)
            .lastOrNull { it.senderRole == "buyer" && detectsOrderIntent(it.text) }?.text ?: ""
    }
    val showOrderBanner = currentUserRole == "seller" &&
            lastBuyerIntentMsg.isNotBlank() &&
            !flowAlreadyDoneInHistory &&
            !flowEverStarted &&
            !flowActive &&
            flowStep == 0

    // "Send Order Summary" button
    val allAnswersReady = flowStep >= 5 &&
            collectedQty.isNotBlank() &&
            collectedDelivery.isNotBlank() &&
            collectedAddress.isNotBlank() &&
            collectedNote.isNotBlank()

    // Buyer chip set index (0-based)
    val activeBuyerFollowUp = if (flowActive && flowStep in 1..4) flowStep - 1 else -1

    LaunchedEffect(threadId) {
        viewModel.loadMessages(threadId)
        viewModel.markRead(threadId, currentUserRole)
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    fun sendMsg(text: String) =
        viewModel.sendMessage(threadId, currentUserUid, currentUserName, currentUserRole, text)

    fun handleAccept() {
        if (flowEverStarted || flowActive || flowStep > 0) return
        flowEverStarted    = true
        flowActive         = true
        flowStep           = 0
        // Snapshot current time — we only act on buyer messages with timestamp > this
        flowStartTimestamp = System.currentTimeMillis()
        collectedQty = ""; collectedDelivery = ""; collectedAddress = ""; collectedNote = ""
        lastProcessedMsgId = ""
        sendMsg("I'd be happy to help with your order! Let me collect a few details.")
    }

    fun handleReject() {
        flowEverStarted = true   // suppress banner after rejection too
        sendMsg("Thank you for reaching out. Unfortunately I'm unable to fulfil this order right now. Please check back soon!")
    }

    // Step 1: send Q1 right after seller taps Accept
    LaunchedEffect(flowActive) {
        if (flowActive && flowStep == 0) {
            kotlinx.coroutines.delay(500)
            viewModel.sendMessage(
                threadId, currentUserUid, currentUserName, currentUserRole,
                ACCEPT_FOLLOWUPS[0]
            )
            flowStep = 1
        }
    }

    // Steps 1-4: react only to buyer messages whose clientTimestamp > flowStartTimestamp.
    // Using a timestamp watermark (Long) is more reliable than a count-based drop()
    // because Firestore may deliver messages out of order or in batches.
    LaunchedEffect(messages.size) {
        if (!flowActive) return@LaunchedEffect
        if (flowStep == 0 || flowStep > 4) return@LaunchedEffect
        if (flowStartTimestamp <= 0L) return@LaunchedEffect   // Accept not yet tapped

        // Only look at buyer messages that arrived strictly after Accept was tapped
        val lastBuyer = messages.lastOrNull {
            it.senderRole == "buyer" &&
                    it.senderUid != currentUserUid &&
                    it.clientTimestamp > flowStartTimestamp
        } ?: return@LaunchedEffect

        if (lastBuyer.id == lastProcessedMsgId) return@LaunchedEffect

        // GUARD: If buyer sends a new order intent mid-flow (e.g. "i need blueberry cheesecake"),
        // don't swallow it as an answer — instead send a gentle redirect and re-ask the question.
        if (detectsOrderIntent(lastBuyer.text) && flowStep <= 3) {
            lastProcessedMsgId = lastBuyer.id
            kotlinx.coroutines.delay(400)
            viewModel.sendMessage(
                threadId, currentUserUid, currentUserName, currentUserRole,
                "Let's finish your current order first! ${ACCEPT_FOLLOWUPS[flowStep - 1]}"
            )
            return@LaunchedEffect
        }

        lastProcessedMsgId = lastBuyer.id

        when (flowStep) {
            1 -> collectedQty      = lastBuyer.text
            2 -> collectedDelivery = lastBuyer.text
            3 -> collectedAddress  = lastBuyer.text
        }

        if (flowStep < 4) {
            kotlinx.coroutines.delay(400)
            viewModel.sendMessage(
                threadId, currentUserUid, currentUserName, currentUserRole,
                ACCEPT_FOLLOWUPS[flowStep]
            )
            flowStep++
        } else {
            collectedNote = lastBuyer.text
            flowActive    = false
            flowStep      = 5
        }
    }

    fun sendOrderSummary() {
        val msg = buildOrderSummaryMsg(
            product  = productName.ifBlank { "Product" },
            qty      = collectedQty,
            unit     = capacityUnit.ifBlank { "pieces" },
            price    = price,
            delivery = collectedDelivery,
            address  = collectedAddress,
            note     = collectedNote,
            sellerUid   = sellerUid,
            sellerName  = sellerName,
            bizName     = businessName
        )
        sendMsg(msg)
        // Reset flow vars — but keep flowEverStarted=true so the Accept/Reject banner
        // does NOT reappear after the summary is sent for this session.
        collectedQty = ""; collectedDelivery = ""; collectedAddress = ""
        collectedNote = ""; flowStep = 0; flowActive = false
        flowStartTimestamp = 0L; lastProcessedMsgId = ""
    }

    if (showOrderDialog && currentUserRole == "buyer") {
        PlaceOrderDialog(
            products             = sellerProducts,
            fallbackProductName  = productName.ifBlank { "" },
            fallbackPrice        = price,
            fallbackUnit         = capacityUnit.ifBlank { "pieces" },
            savedAddresses       = savedAddresses,
            onSaveNewAddress     = { label, full -> authViewModel.saveAddress(currentUserUid, label, full, savedAddresses.isEmpty()) },
            onConfirm = { chosenProduct, chosenPrice, chosenUnit, qty, note, deliveryAddress ->
                val order = Order(
                    threadId        = threadId,
                    buyerUid        = currentUserUid,
                    buyerName       = currentUserName,
                    sellerUid       = sellerUid,
                    sellerName      = sellerName,
                    businessName    = businessName,
                    productName     = chosenProduct,
                    quantity        = qty,
                    unit            = chosenUnit,
                    pricePerUnit    = chosenPrice,
                    totalPrice      = qty * chosenPrice,
                    note            = note,
                    deliveryAddress = deliveryAddress
                )
                orderViewModel.placeOrder(order) {
                    sendMsg(
                        "Order placed: $qty $chosenUnit of $chosenProduct" +
                                " — Total Rs${(qty * chosenPrice).toInt()}" +
                                if (note.isNotBlank()) "\nNote: $note" else ""
                    )
                }
                showOrderDialog = false; orderSuccess = true
            },
            onDismiss = { showOrderDialog = false }
        )
    }

    // ── Determine if buyer should see WhatsApp-style option chips ─────────────
    // Show chips when: buyer side, follow-up is in progress and waiting for buyer reply,
    // and that follow-up has predefined options (non-empty list)
    val showBuyerOptionChips = currentUserRole == "buyer" &&
            activeBuyerFollowUp >= 0 &&
            activeBuyerFollowUp < followUpOptions.size &&
            followUpOptions[activeBuyerFollowUp].isNotEmpty()

    Scaffold(
        // FIX: windowSoftInputMode must be "adjustResize" in manifest, AND
        // we use imePadding() here so the bottom bar lifts above the keyboard.
        modifier = Modifier.imePadding(),
        containerColor = Parchment,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(otherPartyName, fontWeight = FontWeight.SemiBold, color = Midnight)
                        Text(
                            if (currentUserRole == "buyer") "Seller" else "Buyer",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555)
                        )
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = {
                    if (currentUserRole == "seller" && productName.isNotBlank()) {
                        IconButton(onClick = {
                            if (lastBuyerMsg.isNotBlank())
                                viewModel.suggestSellerReply(lastBuyerMsg, productName, capacity, capacityUnit, price)
                        }) {
                            if (aiLoading) CircularProgressIndicator(Modifier.size(20.dp), Forest, 2.dp)
                            else Icon(Icons.Default.AutoAwesome, "AI Reply", tint = Forest)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Column {
                // AI suggestion card (seller only)
                AnimatedVisibility(visible = aiSuggestion != null) {
                    aiSuggestion?.let { suggestion ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceGreen)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, null, tint = Forest, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("AI Suggested Reply", style = MaterialTheme.typography.labelLarge,
                                        color = Forest, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { viewModel.clearAiSuggestion() }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.Close, null, tint = Color(0xFF555555), modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(suggestion, style = MaterialTheme.typography.bodyMedium, color = Midnight)
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { inputText = suggestion; viewModel.clearAiSuggestion() },
                                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Forest)
                                ) { Text("Use this reply") }
                            }
                        }
                    }
                }

                // Seller: Accept / Reject banner
                if (showOrderBanner) {
                    SellerOrderIntentBanner(
                        buyerMessage = lastBuyerMsg,
                        onAccept = { handleAccept() },
                        onReject = { handleReject() }
                    )
                }

                // Seller: "Send Order Summary" button — shown after all 4 answers collected
                AnimatedVisibility(
                    visible = currentUserRole == "seller" && allAnswersReady,
                    enter = fadeIn() + expandVertically(),
                    exit  = fadeOut() + shrinkVertically()
                ) {
                    SendOrderSummaryButton(onClick = { sendOrderSummary() })
                }

                // Buyer: WhatsApp-style option chips (during follow-up flow)
                AnimatedVisibility(
                    visible = showBuyerOptionChips,
                    enter = fadeIn() + expandVertically(),
                    exit  = fadeOut() + shrinkVertically()
                ) {
                    if (showBuyerOptionChips) {
                        val opts = followUpOptions[activeBuyerFollowUp]
                        InlineOptionChips(options = opts) { selected ->
                            // Tap a chip → send as message immediately (like WhatsApp quick-reply)
                            sendMsg(selected)
                        }
                    }
                }

                // Quick-action chips (always visible, horizontal scroll)
                val quickActions = if (currentUserRole == "buyer") buyerQuickActions else sellerDefaultActions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickActions.forEach { action ->
                        val isPlaceOrder = action.label == "Place Order"
                        SuggestionChip(
                            onClick = {
                                if (isPlaceOrder && currentUserRole == "buyer") showOrderDialog = true
                                else inputText = action.draft
                            },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(action.icon, null, modifier = Modifier.size(14.dp),
                                        tint = if (isPlaceOrder) Color.White else Forest)
                                    Text(action.label, fontSize = 12.sp, color = if (isPlaceOrder) Color.White else Forest)
                                }
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = if (isPlaceOrder) Forest else SurfaceGreen,
                                labelColor     = if (isPlaceOrder) Color.White else Forest
                            ),
                            border = SuggestionChipDefaults.suggestionChipBorder(
                                enabled     = true,
                                borderColor = if (isPlaceOrder) Forest else Forest.copy(alpha = 0.3f),
                                borderWidth = 1.dp
                            )
                        )
                    }
                }

                // ── Input bar ─────────────────────────────────────────────────
                // FIX: navigationBarsPadding() moved here (inside bottomBar) so the
                // bar itself lifts above the nav bar; imePadding() on Scaffold lifts
                // the whole bottom section above the soft keyboard.
                Surface(color = Color.White, shadowElevation = 8.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .navigationBarsPadding(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Type a message…") },
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor   = Forest,
                                unfocusedBorderColor = Color(0xFFDDD5CC),
                                focusedContainerColor   = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                val msg = inputText.trim()
                                if (msg.isNotEmpty() && !sending) { sendMsg(msg); inputText = "" }
                            }),
                            modifier = Modifier.weight(1f),
                            maxLines = 4
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val msg = inputText.trim()
                                if (msg.isNotEmpty() && !sending) { sendMsg(msg); inputText = "" }
                            },
                            enabled  = inputText.isNotBlank() && !sending,
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    if (inputText.isNotBlank() && !sending) Forest else Color(0xFFCCCCCC),
                                    RoundedCornerShape(50)
                                )
                        ) {
                            if (sending) CircularProgressIndicator(Modifier.size(20.dp), Color.White, 2.dp)
                            else Icon(Icons.Default.Send, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state     = listState,
            modifier  = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (orderSuccess) {
                item(key = "order_success") {
                    Card(
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceGreen)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, null, tint = Forest)
                            Text("Order placed and accepted! Check the Orders tab to track it.",
                                style = MaterialTheme.typography.bodySmall, color = Forest)
                        }
                    }
                }
            }

            if (messages.isEmpty() && !orderSuccess) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.ChatBubbleOutline, null, tint = Color(0xFF888888), modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("No messages yet", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF555555))
                            Text("Use the quick actions below or type a message",
                                style = MaterialTheme.typography.bodySmall, color = Color(0xFF666666))
                        }
                    }
                }
            }

            itemsIndexed(
                items = messages,
                key   = { index, msg -> "$index-${msg.id}-${msg.senderRole}" }
            ) { _, msg ->
                val summaryData = parseOrderSummary(msg.text)
                when {
                    summaryData != null && currentUserRole == "buyer" ->
                        BuyerOrderSummaryCard(
                            data             = summaryData,
                            buyerUid         = currentUserUid,
                            buyerName        = currentUserName,
                            threadId         = threadId,
                            orderViewModel   = orderViewModel,
                            chatViewModel    = viewModel,
                            currentUserName  = currentUserName,
                            currentUserRole  = currentUserRole,
                            onConfirmed      = { orderSuccess = true }
                        )
                    summaryData != null && currentUserRole == "seller" ->
                        SellerSentSummaryCard(data = summaryData)
                    else ->
                        InAppMessageBubble(message = msg, isOwn = msg.senderUid == currentUserUid)
                }
            }

            item(key = "bottom_spacer") { Spacer(Modifier.height(8.dp)) }
        }
    }
}

// ─── Message Bubble ───────────────────────────────────────────────────────────
@Composable
private fun InAppMessageBubble(message: InAppMessage, isOwn: Boolean) {
    val isAI    = message.senderRole == "ai"
    val isOrder = message.text.startsWith("Order placed:")

    if (isAI) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceGreen)
        ) {
            Row(Modifier.padding(12.dp)) {
                Icon(Icons.Default.AutoAwesome, null, tint = Forest, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(message.text, style = MaterialTheme.typography.bodyMedium, color = Midnight)
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOwn) Arrangement.End else Arrangement.Start
    ) {
        if (!isOwn) {
            Box(
                modifier = Modifier.size(32.dp).background(
                    if (message.senderRole == "seller") Terracotta else Color(0xFF6B8F71),
                    RoundedCornerShape(50)
                ), contentAlignment = Alignment.Center
            ) {
                Text(message.senderName.firstOrNull()?.toString() ?: "?",
                    style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(
            horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            if (!isOwn) {
                Text(message.senderName, style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF555555), modifier = Modifier.padding(bottom = 2.dp, start = 4.dp))
            }
            if (isOrder) {
                Surface(
                    shape = RoundedCornerShape(16.dp), color = Forest.copy(alpha = 0.10f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Forest.copy(alpha = 0.3f))
                ) {
                    Row(modifier = Modifier.padding(10.dp, 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.ShoppingCart, null, tint = Forest, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                        Text(message.text, style = MaterialTheme.typography.bodySmall, color = Midnight)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isOwn) Forest else Color.White,
                            shape = RoundedCornerShape(
                                topStart    = 16.dp,
                                topEnd      = 16.dp,
                                bottomStart = if (isOwn) 16.dp else 4.dp,
                                bottomEnd   = if (isOwn) 4.dp  else 16.dp
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(message.text, style = MaterialTheme.typography.bodyMedium,
                        color = if (isOwn) Color.White else Midnight)
                }
            }
        }
    }
}