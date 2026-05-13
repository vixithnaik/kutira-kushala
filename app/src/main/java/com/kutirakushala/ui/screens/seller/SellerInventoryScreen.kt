package com.kutirakushala.ui.screens.seller

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kutirakushala.data.model.Product
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.BusinessViewModel


// ═══════════════════════════════════════════════════════════════════════════════
// SELLER INVENTORY — Stock management, ingredients, production planning & alerts
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun SellerInventoryTab(
    padding: PaddingValues,
    businessId: String?,
    products: List<Product>,
    loading: Boolean,
    businessViewModel: BusinessViewModel,
    onAddProduct: () -> Unit
) {
    var activeSection   by remember { mutableIntStateOf(0) }
    var managingProduct by remember { mutableStateOf<Product?>(null) }
    var detailProduct   by remember { mutableStateOf<Product?>(null) }

    val lowStock   = products.filter { it.stockQty in 1..it.reorderThreshold }
    val outOfStock = products.filter { it.stockQty == 0 }
    val totalStock = products.sumOf { it.stockQty }
    val stockValue = products.sumOf { it.stockQty * it.wholesalePrice }

    Column(Modifier.fillMaxSize().padding(padding)) {

        // ── Tab bar ──────────────────────────────────────────────────────────
        LazyRow(
            modifier = Modifier.fillMaxWidth().background(Color.White)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                Triple("Overview",   Icons.Default.Dashboard,  0),
                Triple("Stock",      Icons.Default.Inventory2, 1),
                Triple("Materials",  Icons.Default.Grass,      2),
                Triple("Production", Icons.Default.Speed,      3)
            )
            items(tabs) { (label, icon, idx) ->
                val sel = activeSection == idx
                Surface(shape = RoundedCornerShape(12.dp),
                    color = if (sel) Forest else Color(0xFFF3F4F6),
                    modifier = Modifier.clickable { activeSection = idx }) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(icon, null,
                            tint = if (sel) Color.White else Color(0xFF6B7280),
                            modifier = Modifier.size(15.dp))
                        Text(label, style = MaterialTheme.typography.labelLarge,
                            color = if (sel) Color.White else Color(0xFF444444),
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
        HorizontalDivider(color = Color(0xFFF0EBE5))

        if (loading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = Forest)
            }
        } else {
            when (activeSection) {
                0 -> OverviewSection(products, lowStock, outOfStock, totalStock, stockValue,
                    onSelectProduct = { detailProduct = it })
                1 -> StockSection(products, businessId, businessViewModel,
                    onManage = { managingProduct = it })
                2 -> MaterialsSection(products)
                3 -> ProductionSection(products)
            }
        }
    }

    managingProduct?.let { prod ->
        StockAdjustDialog(product = prod, onDismiss = { managingProduct = null },
            onSave = { newQty, updated ->
                businessId?.let { bid ->
                    businessViewModel.updateStockQty(bid, prod.id, newQty)
                    if (updated != prod) businessViewModel.updateProduct(bid, updated)
                }
                managingProduct = null
            })
    }

    detailProduct?.let { prod ->
        ProductDetailSheet(prod,
            onDismiss     = { detailProduct = null },
            onManageStock = { managingProduct = prod; detailProduct = null })
    }
}

// ─── SECTION 0: OVERVIEW ──────────────────────────────────────────────────────
@Composable
private fun OverviewSection(
    products: List<Product>,
    lowStock: List<Product>,
    outOfStock: List<Product>,
    totalStock: Int,
    stockValue: Double,
    onSelectProduct: (Product) -> Unit
) {
    val catGroups = products.groupBy { it.category }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

        // Hero card
        item {
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(4.dp)) {
                Box(Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Forest, Color(0xFF2D7A3A))))
                    .padding(20.dp)) {
                    Column {
                        Text("Inventory Health", style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(0.75f))
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                            Column {
                                Text("₹${"%,.0f".format(stockValue)}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text("estimated stock value",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(0.65f))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$totalStock units",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold, color = Color.White)
                                Text("in stock", style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(0.65f))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OverviewPill("${products.size} SKUs", Icons.Default.Inventory2)
                            OverviewPill("${lowStock.size} low stock", Icons.Default.Warning,
                                if (lowStock.isNotEmpty()) Color(0xFFFFB300) else Color.White.copy(0.25f))
                            OverviewPill("${outOfStock.size} out", Icons.Default.Block,
                                if (outOfStock.isNotEmpty()) Color(0xFFEF5350) else Color.White.copy(0.25f))
                        }
                    }
                }
            }
        }

        // Alerts
        if (outOfStock.isNotEmpty() || lowStock.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚠️  Needs Attention", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold, color = Midnight)
                    outOfStock.forEach { prod ->
                        AlertRow(Icons.Default.Block, Color(0xFFEF5350), prod.name,
                            "OUT OF STOCK — restock immediately", prod, onSelectProduct)
                    }
                    lowStock.forEach { prod ->
                        AlertRow(Icons.Default.Warning, Color(0xFFFFB300), prod.name,
                            "Only ${prod.stockQty} ${prod.unit}s left · threshold ${prod.reorderThreshold}",
                            prod, onSelectProduct)
                    }
                }
            }
        }

        // Category value breakdown
        if (catGroups.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Stock by Category", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = Midnight)
                        catGroups.forEach { (cat, prods) ->
                            val catValue = prods.sumOf { it.stockQty * it.wholesalePrice }
                            val catStock = prods.sumOf { it.stockQty }
                            val fraction = if (stockValue > 0) (catValue / stockValue).toFloat() else 0f
                            CategoryBreakdownRow(cat, catStock, catValue, fraction, prods.size)
                        }
                    }
                }
            }
        }

        // Optimisation tips
        item {
            Card(shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceGreen),
                elevation = CardDefaults.cardElevation(1.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("💡  Optimisation Tips", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold, color = Midnight)
                    val tips = buildList {
                        if (outOfStock.isNotEmpty())
                            add("Restock ${outOfStock.take(2).joinToString { it.name }} — buyers can't order out-of-stock items.")
                        if (products.any { it.rawMaterials.isBlank() })
                            add("Add raw materials to products so you can track ingredient needs before you run out.")
                        if (products.any { it.productionTime == 0 })
                            add("Set production time per product so buyers see realistic delivery windows.")
                        if (products.any { it.reorderThreshold == 5 })
                            add("Customise reorder thresholds per product — 5 is just the default.")
                        if (isEmpty()) add("Great work! Your inventory is well-managed. Keep reorder levels updated weekly.")
                    }
                    tips.take(4).forEach { tip ->
                        Row(verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Lightbulb, null, tint = Forest,
                                modifier = Modifier.size(14.dp).padding(top = 2.dp))
                            Text(tip, style = MaterialTheme.typography.bodySmall, color = Midnight)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ─── SECTION 1: STOCK ────────────────────────────────────────────────────────
@Composable
private fun StockSection(
    products: List<Product>,
    businessId: String?,
    businessViewModel: BusinessViewModel,
    onManage: (Product) -> Unit
) {
    var filterMode by remember { mutableStateOf("All") }
    val shown = when (filterMode) {
        "Low" -> products.filter { it.stockQty in 1..it.reorderThreshold }
        "Out" -> products.filter { it.stockQty == 0 }
        "OK"  -> products.filter { it.stockQty > it.reorderThreshold }
        else  -> products
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                listOf("All", "OK", "Low", "Out").forEach { f ->
                    val color = when (f) {
                        "Out" -> Color(0xFFEF5350); "Low" -> Color(0xFFFFB300)
                        "OK"  -> Color(0xFF43A047); else -> Forest
                    }
                    FilterChip(selected = filterMode == f, onClick = { filterMode = f },
                        label = { Text(f, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color, selectedLabelColor = Color.White))
                }
                Spacer(Modifier.weight(1f))
                Text("${shown.size} items", style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF555555))
            }
        }
        if (shown.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
                    Text("No products in this filter",
                        style = MaterialTheme.typography.bodyLarge, color = Color(0xFF555555))
                }
            }
        } else {
            items(shown, key = { it.id }) { product ->
                StockCard(product, onManage = { onManage(product) })
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun StockCard(product: Product, onManage: () -> Unit) {
    val (statusLabel, statusColor, fraction) = when {
        product.stockQty == 0 ->
            Triple("Out of Stock", Color(0xFFEF5350), 0f)
        product.stockQty <= product.reorderThreshold ->
            Triple("Low Stock", Color(0xFFFFB300),
                product.stockQty.toFloat() / (product.reorderThreshold * 2).coerceAtLeast(1))
        else ->
            Triple("In Stock", Color(0xFF43A047),
                (product.stockQty.toFloat() / (product.reorderThreshold * 4).coerceAtLeast(product.stockQty)).coerceIn(0f, 1f))
    }
    Card(shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(categoryEmoji(product.category), fontSize = 18.sp)
                    Column(Modifier.weight(1f)) {
                        Text(product.name, style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold, color = Midnight,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("₹${product.wholesalePrice.toInt()}/${product.unit}",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
                    }
                }
                Surface(shape = RoundedCornerShape(20.dp), color = statusColor.copy(0.12f)) {
                    Text(statusLabel, style = MaterialTheme.typography.labelSmall,
                        color = statusColor, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${product.stockQty} ${product.unit}s on hand",
                    style = MaterialTheme.typography.labelMedium,
                    color = Midnight, fontWeight = FontWeight.Medium)
                Text("reorder at ${product.reorderThreshold}",
                    style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = statusColor, trackColor = Color(0xFFEEE8E2))

            if (product.stockQty <= product.reorderThreshold && product.batchSize > 0) {
                Spacer(Modifier.height(8.dp))
                val need = ((product.reorderThreshold * 3 - product.stockQty).coerceAtLeast(0) +
                    product.batchSize - 1) / product.batchSize
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFFF8E1)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                        Icon(Icons.Default.Refresh, null, tint = Color(0xFFFFB300),
                            modifier = Modifier.size(14.dp))
                        Text("Make $need batch${if (need > 1) "es" else ""} " +
                            "(${need * product.batchSize} ${product.unit}s) to reach safe level",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF795548))
                    }
                }
            }
            if (product.storageNote.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = SurfaceGreen) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null, tint = Forest,
                            modifier = Modifier.size(13.dp))
                        Text(product.storageNote, style = MaterialTheme.typography.labelSmall,
                            color = Midnight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = Color(0xFFF0EBE5))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onManage,
                    colors = ButtonDefaults.textButtonColors(contentColor = Forest)) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(15.dp), tint = Forest)
                    Spacer(Modifier.width(4.dp))
                    Text("Adjust Stock", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

// ─── SECTION 2: MATERIALS ────────────────────────────────────────────────────
@Composable
private fun MaterialsSection(products: List<Product>) {
    val materialMap = linkedMapOf<String, MutableList<String>>()
    products.forEach { product ->
        product.rawMaterials.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { mat ->
            val key = mat.lowercase().replaceFirstChar { it.uppercase() }
            materialMap.getOrPut(key) { mutableListOf() }.add(product.name)
        }
    }
    val noMaterials = products.filter { it.rawMaterials.isBlank() }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (materialMap.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(1.dp)) {
                    Column(Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🌿", fontSize = 40.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("No materials tracked yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = Midnight)
                        Spacer(Modifier.height(8.dp))
                        Text("Edit a product in My Shop → add raw materials or ingredients (comma separated) to track what you need before you run out.",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF444444))
                    }
                }
            }
        } else {
            item {
                Card(shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Forest),
                    elevation = CardDefaults.cardElevation(3.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryPill("${materialMap.size}", "Unique\nMaterials",
                            Icons.Default.Grass, Modifier.weight(1f))
                        SummaryPill("${products.count { it.rawMaterials.isNotBlank() }}",
                            "Products\nTracked", Icons.Default.Inventory2, Modifier.weight(1f))
                        SummaryPill("${noMaterials.size}", "Missing\nMaterials",
                            Icons.Default.Warning, Modifier.weight(1f),
                            if (noMaterials.isNotEmpty()) Color(0xFFFFB300) else Color.White)
                    }
                }
            }
            item {
                Text("Material Tracker", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, color = Midnight)
            }
            items(materialMap.entries.sortedBy { it.key }.toList()) { (mat, usedIn) ->
                Card(shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(1.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp),
                        Arrangement.spacedBy(12.dp), Alignment.Top) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                            .background(Forest.copy(0.1f)), Alignment.Center) {
                            Text("🌿", fontSize = 18.sp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(mat, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold, color = Midnight)
                            Spacer(Modifier.height(3.dp))
                            Text("Used in: ${usedIn.distinct().joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall, color = Color(0xFF444444))
                        }
                        Surface(shape = RoundedCornerShape(20.dp), color = Forest.copy(0.1f)) {
                            Text("${usedIn.size} products",
                                style = MaterialTheme.typography.labelSmall, color = Forest,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
            if (noMaterials.isNotEmpty()) {
                item {
                    Text("Products missing materials (${noMaterials.size})",
                        style = MaterialTheme.typography.titleSmall, color = Color(0xFF555555))
                }
                items(noMaterials) { prod ->
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFFF8E1)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp),
                            Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, null, tint = Color(0xFFFFB300),
                                modifier = Modifier.size(16.dp))
                            Text(prod.name, style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF795548), modifier = Modifier.weight(1f))
                            Text("add materials →",
                                style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB300))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ─── SECTION 3: PRODUCTION ───────────────────────────────────────────────────
@Composable
private fun ProductionSection(products: List<Product>) {
    val withData    = products.filter { it.productionTime > 0 || it.batchSize > 1 }
    val withoutData = products.filter { it.productionTime == 0 && it.batchSize <= 1 }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (withData.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(1.dp)) {
                    Column(Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⚙️", fontSize = 40.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("No production data yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = Midnight)
                        Spacer(Modifier.height(8.dp))
                        Text("Use the Stock tab to set batch size and production time per product. This section will then show you a production schedule.",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF444444))
                    }
                }
            }
        } else {
            item {
                val totalCapacity = withData.sumOf { it.batchSize }
                val fastest = withData.minByOrNull { it.productionTime }
                val slowest = withData.maxByOrNull { it.productionTime }
                Card(shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Forest),
                    elevation = CardDefaults.cardElevation(3.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Production Capacity", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SummaryPill("$totalCapacity", "Units/\nbatch",
                                Icons.Default.Layers, Modifier.weight(1f))
                            SummaryPill(fastest?.let { "${it.productionTime}d" } ?: "--",
                                "Fastest\nproduct", Icons.Default.Speed, Modifier.weight(1f))
                            SummaryPill(slowest?.let { "${it.productionTime}d" } ?: "--",
                                "Slowest\nproduct", Icons.Default.HourglassBottom, Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                Text("Production Schedule", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, color = Midnight)
            }
            items(withData.sortedBy { it.productionTime }) { prod ->
                ProductionCard(prod)
            }
            if (withoutData.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Not yet configured (${withoutData.size})",
                        style = MaterialTheme.typography.titleSmall, color = Color(0xFF555555))
                }
                items(withoutData) { prod ->
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFF3F4F6)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp),
                            Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            Text(categoryEmoji(prod.category), fontSize = 16.sp)
                            Text(prod.name, style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF444444), modifier = Modifier.weight(1f))
                            Text("set via Stock tab →",
                                style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun ProductionCard(product: Product) {
    val daysToSafe = if (product.batchSize > 0 && product.stockQty <= product.reorderThreshold) {
        val batches = ((product.reorderThreshold * 2 - product.stockQty).coerceAtLeast(1) +
            product.batchSize - 1) / product.batchSize
        batches * product.productionTime
    } else 0

    Card(shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(categoryEmoji(product.category), fontSize = 18.sp)
                    Text(product.name, style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold, color = Midnight,
                        modifier = Modifier.weight(1f, fill = false))
                }
                Surface(shape = RoundedCornerShape(8.dp),
                    color = categoryAccent(product.category).copy(0.1f)) {
                    Text("${product.productionTime}d / batch",
                        style = MaterialTheme.typography.labelSmall,
                        color = categoryAccent(product.category), fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            HorizontalDivider(color = Color(0xFFF0EBE5))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ProductionStat("Batch Size", "${product.batchSize} ${product.unit}s", Icons.Default.Layers)
                ProductionStat("In Stock",   "${product.stockQty} ${product.unit}s", Icons.Default.Inventory2)
                ProductionStat("Reorder At", "${product.reorderThreshold}",          Icons.Default.Warning)
            }
            if (daysToSafe > 0) {
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFFF8E1)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                        Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, null, tint = Color(0xFFFFB300),
                            modifier = Modifier.size(14.dp))
                        Text("Start production now — ready in $daysToSafe days to reach safe level",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF795548))
                    }
                }
            } else {
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFE8F5E9)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                        Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF43A047),
                            modifier = Modifier.size(14.dp))
                        Text("Stock healthy — next batch when stock drops below ${product.reorderThreshold}",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFF2E7D32))
                    }
                }
            }
        }
    }
}

// ─── STOCK ADJUST DIALOG ─────────────────────────────────────────────────────
@Composable
private fun StockAdjustDialog(
    product: Product,
    onDismiss: () -> Unit,
    onSave: (Int, Product) -> Unit
) {
    var stockStr     by remember { mutableStateOf(product.stockQty.toString()) }
    var thresholdStr by remember { mutableStateOf(product.reorderThreshold.toString()) }
    var batchStr     by remember { mutableStateOf(product.batchSize.toString()) }
    var prodTimeStr  by remember { mutableStateOf(product.productionTime.toString()) }
    var storageNote  by remember { mutableStateOf(product.storageNote) }
    var rawMaterials by remember { mutableStateOf(product.rawMaterials) }
    var adjMode      by remember { mutableStateOf("set") }
    var adjAmount    by remember { mutableStateOf("") }

    val currentStock = stockStr.toIntOrNull() ?: product.stockQty
    val previewQty = when (adjMode) {
        "add"    -> currentStock + (adjAmount.toIntOrNull() ?: 0)
        "remove" -> (currentStock - (adjAmount.toIntOrNull() ?: 0)).coerceAtLeast(0)
        else     -> stockStr.toIntOrNull() ?: currentStock
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp),
            modifier = Modifier.fillMaxWidth().padding(4.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {

                // Header
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Stock Manager", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = Midnight)
                        Text(product.name, style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF444444))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null, tint = Color(0xFF555555))
                    }
                }
                HorizontalDivider(color = Color(0xFFF0EBE5))

                // Adjust mode chips
                Text("Adjust Stock", style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF444444), fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("set" to "Set Total", "add" to "+ Add", "remove" to "- Remove").forEach { (mode, label) ->
                        FilterChip(selected = adjMode == mode,
                            onClick = { adjMode = mode; adjAmount = "" },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (mode) {
                                    "add"    -> Color(0xFF43A047)
                                    "remove" -> Color(0xFFEF5350)
                                    else     -> Forest
                                }, selectedLabelColor = Color.White))
                    }
                }
                if (adjMode == "set") {
                    OutlinedTextField(value = stockStr,
                        onValueChange = { stockStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Current Stock (${product.unit}s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Forest, focusedLabelColor = Forest),
                        modifier = Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = adjAmount,
                            onValueChange = { adjAmount = it.filter { c -> c.isDigit() } },
                            label = { Text(if (adjMode == "add") "Units to Add" else "Units to Remove") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (adjMode == "add") Color(0xFF43A047) else Color(0xFFEF5350),
                                focusedLabelColor  = if (adjMode == "add") Color(0xFF43A047) else Color(0xFFEF5350)),
                            modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(12.dp), color = Forest.copy(0.08f),
                            modifier = Modifier.size(56.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$previewQty", style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold, color = Forest)
                                    Text("new", style = MaterialTheme.typography.labelSmall, color = Forest)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFF0EBE5))
                Text("Production & Thresholds", style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF444444), fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = thresholdStr,
                        onValueChange = { thresholdStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Reorder At") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Forest, focusedLabelColor = Forest),
                        modifier = Modifier.weight(1f))
                    OutlinedTextField(value = batchStr,
                        onValueChange = { batchStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Batch Size") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Forest, focusedLabelColor = Forest),
                        modifier = Modifier.weight(1f))
                    OutlinedTextField(value = prodTimeStr,
                        onValueChange = { prodTimeStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Days/batch") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Forest, focusedLabelColor = Forest),
                        modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = rawMaterials,
                    onValueChange = { rawMaterials = it },
                    label = { Text("Raw materials / ingredients (comma separated)") },
                    singleLine = false, maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Forest, focusedLabelColor = Forest),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = storageNote,
                    onValueChange = { storageNote = it },
                    label = { Text("Storage note (e.g. keep cool, avoid moisture)") },
                    singleLine = false, maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Forest, focusedLabelColor = Forest),
                    modifier = Modifier.fillMaxWidth())

                Button(onClick = {
                    val finalQty = when (adjMode) {
                        "add"    -> currentStock + (adjAmount.toIntOrNull() ?: 0)
                        "remove" -> (currentStock - (adjAmount.toIntOrNull() ?: 0)).coerceAtLeast(0)
                        else     -> stockStr.toIntOrNull() ?: product.stockQty
                    }
                    onSave(finalQty, product.copy(
                        stockQty         = finalQty,
                        reorderThreshold = thresholdStr.toIntOrNull() ?: product.reorderThreshold,
                        batchSize        = batchStr.toIntOrNull() ?: product.batchSize,
                        productionTime   = prodTimeStr.toIntOrNull() ?: product.productionTime,
                        rawMaterials     = rawMaterials.trim(),
                        storageNote      = storageNote.trim()))
                }, shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White),
                    modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Save Changes", style = MaterialTheme.typography.titleSmall, color = White)
                }
            }
        }
    }
}

// ─── PRODUCT DETAIL SHEET ────────────────────────────────────────────────────
@Composable
private fun ProductDetailSheet(product: Product, onDismiss: () -> Unit, onManageStock: () -> Unit) {
    val statusColor = when {
        product.stockQty == 0                        -> Color(0xFFEF5350)
        product.stockQty <= product.reorderThreshold -> Color(0xFFFFB300)
        else                                         -> Color(0xFF43A047)
    }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp),
            modifier = Modifier.fillMaxWidth().padding(4.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(categoryEmoji(product.category), fontSize = 24.sp)
                        Column {
                            Text(product.name, style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, color = Midnight)
                            Text(product.category, style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF555555))
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null, tint = Color(0xFF555555))
                    }
                }
                HorizontalDivider(color = Color(0xFFF0EBE5))
                Surface(shape = RoundedCornerShape(12.dp), color = statusColor.copy(0.08f),
                    modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        DetailStat("Stock", "${product.stockQty} ${product.unit}s", statusColor)
                        DetailStat("Reorder At", "${product.reorderThreshold}", Color(0xFF444444))
                        DetailStat("Price", "₹${product.wholesalePrice.toInt()}/${product.unit}", Forest)
                    }
                }
                if (product.rawMaterials.isNotBlank()) {
                    Text("Raw Materials", style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF444444), fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val mats = product.rawMaterials.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        items(mats) { mat ->
                            Surface(shape = RoundedCornerShape(20.dp), color = Forest.copy(0.1f)) {
                                Text(mat, style = MaterialTheme.typography.labelSmall, color = Forest,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
                if (product.productionTime > 0 || product.batchSize > 1) {
                    Text("Production Info", style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF444444), fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (product.batchSize > 1)
                            InfoChip(Icons.Default.Layers, "${product.batchSize} ${product.unit}s/batch")
                        if (product.productionTime > 0)
                            InfoChip(Icons.Default.Schedule, "${product.productionTime} days/batch")
                    }
                }
                if (product.storageNote.isNotBlank()) {
                    Text("Storage Note", style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF444444), fontWeight = FontWeight.SemiBold)
                    Surface(shape = RoundedCornerShape(10.dp), color = SurfaceGreen) {
                        Row(Modifier.fillMaxWidth().padding(12.dp),
                            Arrangement.spacedBy(8.dp), Alignment.Top) {
                            Icon(Icons.Default.Info, null, tint = Forest,
                                modifier = Modifier.size(15.dp).padding(top = 1.dp))
                            Text(product.storageNote, style = MaterialTheme.typography.bodySmall,
                                color = Midnight)
                        }
                    }
                }
                Button(onClick = onManageStock, shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = White),
                    modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp), tint = White)
                    Spacer(Modifier.width(8.dp))
                    Text("Adjust Stock & Settings", color = White)
                }
            }
        }
    }
}

// ─── SMALL COMPOSABLES ───────────────────────────────────────────────────────
@Composable
private fun OverviewPill(label: String, icon: ImageVector, color: Color = Color.White.copy(0.25f)) {
    Surface(shape = RoundedCornerShape(20.dp), color = color) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(12.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun AlertRow(icon: ImageVector, color: Color, title: String,
                     subtitle: String, product: Product, onClick: (Product) -> Unit) {
    Surface(shape = RoundedCornerShape(10.dp), color = color.copy(0.07f),
        modifier = Modifier.fillMaxWidth().clickable { onClick(product) }) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold, color = Midnight)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = color)
            }
            Icon(Icons.Default.ChevronRight, null, tint = color, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CategoryBreakdownRow(cat: String, stock: Int, value: Double, fraction: Float, count: Int) {
    val accent = categoryAccent(cat)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(categoryEmoji(cat), fontSize = 13.sp)
                Text(cat, style = MaterialTheme.typography.labelLarge,
                    color = Midnight, fontWeight = FontWeight.Medium)
                Text("· $count products", style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF555555))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("₹${"%,.0f".format(value)}", style = MaterialTheme.typography.labelLarge,
                    color = accent, fontWeight = FontWeight.SemiBold)
                Text("$stock units", style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
            }
        }
        LinearProgressIndicator(progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = accent, trackColor = Color(0xFFEEE8E2))
    }
}

@Composable
private fun SummaryPill(value: String, label: String, icon: ImageVector,
                        modifier: Modifier = Modifier, valueColor: Color = Color.White) {
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(0.15f), modifier = modifier) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, null, tint = valueColor, modifier = Modifier.size(15.dp))
            Text(value, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold, color = valueColor)
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(0.7f))
        }
    }
}

@Composable
private fun ProductionStat(label: String, value: String, icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, null, tint = Forest, modifier = Modifier.size(14.dp))
        Text(value, style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold, color = Midnight)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
    }
}

@Composable
private fun DetailStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF555555))
    }
}

@Composable
private fun InfoChip(icon: ImageVector, label: String) {
    Surface(shape = RoundedCornerShape(20.dp), color = Forest.copy(0.08f)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
            Icon(icon, null, tint = Forest, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = Forest, fontWeight = FontWeight.Medium)
        }
    }
}

// ─── HELPERS ─────────────────────────────────────────────────────────────────
internal fun categoryAccent(category: String) = when (category) {
    "Food"    -> Color(0xFFE65100)
    "Craft"   -> Color(0xFF5E3023)
    "Textile" -> Color(0xFF6A1B9A)
    else      -> Color(0xFF0277BD)
}

internal fun categoryEmoji(category: String) = when (category) {
    "Food"    -> "🍱"
    "Craft"   -> "🧺"
    "Textile" -> "🧵"
    else      -> "🏭"
}
