package com.kutirakushala.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kutirakushala.data.model.Business
import com.kutirakushala.data.model.Product
import com.kutirakushala.ui.theme.*

// ─── KK Primary Button ────────────────────────────────────────────────────────
@Composable
fun KKButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    color: Color = Canopy
) {
    // Determine a readable text color: use White on dark backgrounds (Forest/ForestMid/ForestLight),
    // or Forest (dark) on bright backgrounds (Canopy, GoldenMoss).
    val textColor = if (color == Canopy || color == GoldenMoss || color == MintText) Forest else White
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor   = textColor,
            disabledContainerColor = color.copy(alpha = 0.5f),
            disabledContentColor   = textColor.copy(alpha = 0.5f)
        ),
        modifier = modifier.height(52.dp)
    ) {
        if (isLoading)
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = textColor,
                strokeWidth = 2.dp
            )
        else Text(text, style = MaterialTheme.typography.titleMedium, color = textColor)
    }
}

// ─── KK Outlined Button ───────────────────────────────────────────────────────
@Composable
fun KKOutlinedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = Forest,          // dark green label — visible on light AND dark surfaces
            containerColor = Color.Transparent
        ),
        border = BorderStroke(1.5.dp, Forest),
        modifier = modifier.height(52.dp)
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = Forest) }
}

// ─── KK Text Field ────────────────────────────────────────────────────────────
@Composable
fun KKTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    maxLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        maxLines = maxLines,
        visualTransformation = if (isPassword)
            androidx.compose.ui.text.input.PasswordVisualTransformation()
        else
            androidx.compose.ui.text.input.VisualTransformation.None,
        leadingIcon = if (leadingIcon != null) {
            { Icon(leadingIcon, contentDescription = null, tint = Canopy) }
        } else null,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor          = Color(0xFF1C1C1E),
            unfocusedTextColor        = Color(0xFF1C1C1E),
            unfocusedLabelColor       = Color(0xFF555555),
            unfocusedLeadingIconColor = Color(0xFF555555),
            focusedLabelColor         = Canopy,
            focusedBorderColor        = Canopy,
            cursorColor               = Canopy,
            unfocusedBorderColor      = ForestLight
        ),
        modifier = modifier.fillMaxWidth()
    )
}

// ─── Business Card ────────────────────────────────────────────────────────────
// Category → accent color mapping for the colorful top banner
private val categoryColors = mapOf(
    "Food"    to androidx.compose.ui.graphics.Color(0xFFE65100),
    "Craft"   to androidx.compose.ui.graphics.Color(0xFF5E3023),
    "Textile" to androidx.compose.ui.graphics.Color(0xFF6A1B9A),
    "Other"   to androidx.compose.ui.graphics.Color(0xFF0277BD)
)
private val categoryEmoji = mapOf(
    "Food" to "🍱", "Craft" to "🧺", "Textile" to "🧵", "Other" to "🏭"
)

@Composable
fun BusinessCard(business: Business, onClick: () -> Unit) {
    val accent = categoryColors[business.category] ?: ForestMid
    val emoji  = categoryEmoji[business.category] ?: "🏪"

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MossSurface),
        elevation = CardDefaults.cardElevation(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            // ── Colorful top banner ──────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(accent, accent.copy(alpha = 0.7f))
                        )
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(emoji, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = White.copy(alpha = 0.25f)
                        ) {
                            Text(
                                business.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    // Open/Busy pill
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (business.capacityReady)
                            androidx.compose.ui.graphics.Color(0xFF43A047)
                        else
                            androidx.compose.ui.graphics.Color(0xFF757575)
                    ) {
                        Text(
                            if (business.capacityReady) "● Open" else "● Busy",
                            style = MaterialTheme.typography.labelSmall,
                            color = White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // ── Card body ────────────────────────────────────────────────────
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Profile image / avatar
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (business.profileImageUrl.isNotEmpty()) {
                            AsyncImage(
                                model = business.profileImageUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                business.businessName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            business.businessName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = CreamText
                        )
                        Text(
                            business.skillArea,
                            style = MaterialTheme.typography.bodySmall,
                            color = MintText
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                            Icon(Icons.Default.LocationOn, null, tint = Canopy, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(business.location, style = MaterialTheme.typography.labelSmall, color = Canopy)
                            if (business.yearsInBusiness > 0) {
                                Text(" · ", style = MaterialTheme.typography.labelSmall, color = MintText)
                                Text("${business.yearsInBusiness}yr exp", style = MaterialTheme.typography.labelSmall, color = MintText)
                            }
                        }
                    }
                }

                // ── Description ──────────────────────────────────────────────
                if (business.businessDescription.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        business.businessDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MintText,
                        maxLines = 3,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                // ── Tags ─────────────────────────────────────────────────────
                if (business.tags.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tagList = business.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(5)
                        items(tagList) { tag ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = accent.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // ── Bottom row: cost range + capacity ────────────────────────
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MossSurfaceVar)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Price range
                    if (business.priceRangeMin > 0 || business.priceRangeMax > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CurrencyRupee, null, tint = Canopy, modifier = Modifier.size(14.dp))
                            val priceText = when {
                                business.priceRangeMin > 0 && business.priceRangeMax > 0 ->
                                    "₹${business.priceRangeMin.toInt()}–₹${business.priceRangeMax.toInt()} / unit"
                                business.priceRangeMin > 0 -> "From ₹${business.priceRangeMin.toInt()}"
                                else -> "Up to ₹${business.priceRangeMax.toInt()}"
                            }
                            Spacer(Modifier.width(3.dp))
                            Text(priceText, style = MaterialTheme.typography.labelMedium,
                                color = Canopy, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Inventory2, null, tint = MintText, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bulk orders", style = MaterialTheme.typography.labelSmall, color = MintText)
                        }
                    }
                    // Capacity
                    if (business.capacityReady && business.capacityThisWeek > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Speed, null, tint = accent, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("${business.capacityThisWeek} ${business.capacityUnit}/wk",
                                style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                    // View details arrow
                    Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(0.1f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("View", style = MaterialTheme.typography.labelSmall,
                                color = accent, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(3.dp))
                            Icon(Icons.Default.ArrowForward, null, tint = accent, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
    }
}

// ─── Product Card ─────────────────────────────────────────────────────────────
@Composable
fun ProductCard(product: Product, onDelete: (() -> Unit)? = null) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MossSurface),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MossSurfaceVar),
                contentAlignment = Alignment.Center
            ) {
                if (product.imageUrl.isNotEmpty()) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.Inventory2, null,
                        tint = GoldenMoss, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, style = MaterialTheme.typography.titleMedium, color = CreamText)
                Text(product.description.take(60) + if (product.description.length > 60) "…" else "",
                    style = MaterialTheme.typography.bodyMedium, color = MintText,
                    maxLines = 2)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "₹${product.wholesalePrice.toInt()}/${product.unit}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Canopy, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Min ${product.minOrder} ${product.unit}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintText
                    )
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, null, tint = ErrorRed)
                }
            }
        }
    }
}

// ─── Section Header ───────────────────────────────────────────────────────────
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        color = Color(0xFF1C1C1E),
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(vertical = 8.dp)
    )
}

// ─── Capacity Meter ───────────────────────────────────────────────────────────
@Composable
fun CapacityMeterBar(current: Int, max: Int = 500, modifier: Modifier = Modifier) {
    val fraction = (current.toFloat() / max).coerceIn(0f, 1f)
    val color = when {
        fraction > 0.6f -> CapacityHigh
        fraction > 0.3f -> CapacityMedium
        else            -> CapacityLow
    }
    Column(modifier = modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Capacity", style = MaterialTheme.typography.labelLarge, color = MintText)
            Text("$current / $max units", style = MaterialTheme.typography.labelLarge, color = color)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = MossSurfaceVar
        )
    }
}

// ─── Category Chip Row ────────────────────────────────────────────────────────
@Composable
fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) ForestMid else MossSurface,
        border = if (!selected) ButtonDefaults.outlinedButtonBorder else null,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) White else MintText,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
