package com.kutirakushala.ui.screens.seller

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kutirakushala.data.model.Product
import com.kutirakushala.ui.components.*
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.BusinessViewModel
import com.kutirakushala.viewmodel.ChatViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductScreen(
    businessId: String,
    category: String,
    businessViewModel: BusinessViewModel,
    chatViewModel: ChatViewModel,
    onBack: () -> Unit
) {
    var name           by remember { mutableStateOf("") }
    var description    by remember { mutableStateOf("") }
    var material       by remember { mutableStateOf("") }
    var priceStr       by remember { mutableStateOf("") }
    var minOrderStr    by remember { mutableStateOf("1") }
    var unit           by remember { mutableStateOf("piece") }
    var aiLoading      by remember { mutableStateOf(false) }
    var priceAiLoading by remember { mutableStateOf(false) }
    var suggestedPrice by remember { mutableStateOf("") }
    var aiError        by remember { mutableStateOf("") }

    // ── Product photo ──────────────────────────────────────────────────────────
    var productImageUri  by remember { mutableStateOf<Uri?>(null) }
    var productImageUrl  by remember { mutableStateOf("") }
    var photoUploading   by remember { mutableStateOf(false) }
    var showPickerSheet  by remember { mutableStateOf(false) }

    // Stable temp ID used as the Storage filename before the Firestore doc ID exists
    val tempProductId = remember { UUID.randomUUID().toString() }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            productImageUri = uri
            photoUploading  = true
            businessViewModel.uploadProductImage(tempProductId, uri) { url ->
                productImageUrl = url
                photoUploading  = false
            }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            productImageUri = uri
            photoUploading  = true
            businessViewModel.uploadProductImage(tempProductId, uri) { url ->
                productImageUrl = url
                photoUploading  = false
            }
        }
    }

    if (showPickerSheet) {
        ModalBottomSheet(onDismissRequest = { showPickerSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    "Add Product Photo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                ListItem(
                    headlineContent = { Text("Choose from Gallery") },
                    leadingContent  = { Icon(Icons.Default.PhotoLibrary, null, tint = Forest) },
                    modifier = Modifier.clickable {
                        showPickerSheet = false
                        galleryLauncher.launch("image/*")
                    }
                )
                ListItem(
                    headlineContent = { Text("Browse Files") },
                    leadingContent  = { Icon(Icons.Default.FolderOpen, null, tint = Forest) },
                    modifier = Modifier.clickable {
                        showPickerSheet = false
                        fileLauncher.launch(arrayOf("image/*"))
                    }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    Scaffold(
        containerColor = Parchment,
        topBar = {
            TopAppBar(
                title = { Text("Add Product", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Parchment)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader("Product Details")

            // ── Product Photo Picker ───────────────────────────────────────────
            SectionHeader("Product Photo")
            Text(
                "Add a clear photo of your product to attract bulk buyers.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF555555),
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 1.5.dp,
                        color = if (productImageUri != null) Forest.copy(alpha = 0.6f)
                                else Color(0xFFCCC5BB),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .background(Color(0xFFF5F0EA))
                    .clickable { showPickerSheet = true },
                contentAlignment = Alignment.Center
            ) {
                if (productImageUri != null) {
                    AsyncImage(
                        model = productImageUri,
                        contentDescription = "Product photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    )
                    // Uploading overlay
                    if (photoUploading) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.4f))
                                .clip(RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.height(8.dp))
                                Text("Uploading…", color = Color.White,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    // Remove button (top-right)
                    if (!photoUploading) {
                        IconButton(
                            onClick = {
                                productImageUri = null
                                productImageUrl = ""
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(Icons.Default.Close, "Remove photo",
                                tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    // Empty state
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.AddAPhoto, null,
                            tint = Forest, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Tap to add photo", color = Forest,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium)
                        Text("(optional)", color = Color(0xFF888888),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFE8E0D8))

            KKTextField(name, { name = it }, "Product Name", leadingIcon = Icons.Default.Inventory2)
            KKTextField(material, { material = it }, "Material / Ingredients",
                leadingIcon = Icons.Default.Grass)

            // Description + AI button
            KKTextField(
                value = description, onValueChange = { description = it },
                label = "Description", singleLine = false, maxLines = 4
            )

            if (aiError.isNotBlank()) {
                Text(aiError, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
            }

            OutlinedButton(
                onClick = {
                    if (name.isNotBlank() && material.isNotBlank()) {
                        aiLoading = true
                        aiError   = ""
                        chatViewModel.generateDescription(name, material, category) { result ->
                            aiLoading   = false
                            if (result.startsWith("Error:")) aiError = result
                            else description = result
                        }
                    }
                },
                enabled = name.isNotBlank() && material.isNotBlank() && !aiLoading,
                shape   = RoundedCornerShape(10.dp),
                colors  = ButtonDefaults.outlinedButtonColors(contentColor = Forest),
                border  = androidx.compose.foundation.BorderStroke(1.5.dp, Forest)
            ) {
                if (aiLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp),
                        color = Forest, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = Terracotta)
                Spacer(Modifier.width(6.dp))
                Text("AI Write Description")
            }

            HorizontalDivider(color = Color(0xFFE8E0D8))
            SectionHeader("Pricing")

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KKTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it.filter { c -> c.isDigit() || c == '.' } },
                    label = "₹ Wholesale Price", modifier = Modifier.weight(1f)
                )
                KKTextField(
                    value = unit, onValueChange = { unit = it },
                    label = "Per unit", modifier = Modifier.weight(1f)
                )
            }

            if (suggestedPrice.isNotEmpty()) {
                Card(
                    shape  = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGreen)
                ) {
                    Row(Modifier.padding(12.dp)) {
                        Icon(Icons.Default.Lightbulb, null,
                            tint = Forest, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(suggestedPrice,
                            style = MaterialTheme.typography.bodyMedium, color = Midnight)
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    if (name.isNotBlank() && material.isNotBlank()) {
                        priceAiLoading = true
                        chatViewModel.suggestPrice(name, material, 2f) { result ->
                            priceAiLoading = false
                            suggestedPrice = result
                        }
                    }
                },
                enabled = name.isNotBlank() && material.isNotBlank() && !priceAiLoading,
                shape   = RoundedCornerShape(10.dp),
                colors  = ButtonDefaults.outlinedButtonColors(contentColor = Terracotta),
                border  = androidx.compose.foundation.BorderStroke(1.5.dp, Terracotta)
            ) {
                if (priceAiLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp),
                        color = Terracotta, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = White)
                Spacer(Modifier.width(6.dp))
                Text("Suggest Fair Price")
            }

            KKTextField(
                value = minOrderStr,
                onValueChange = { minOrderStr = it.filter { c -> c.isDigit() } },
                label = "Minimum Order Quantity"
            )

            Spacer(Modifier.height(8.dp))

            KKButton(
                text      = "Add to Catalog",
                enabled   = name.isNotBlank() && priceStr.isNotBlank() && !photoUploading,
                isLoading = photoUploading,
                onClick   = {
                    val product = Product(
                        businessId     = businessId,
                        name           = name,
                        description    = description,
                        category       = category,
                        imageUrl       = productImageUrl,
                        wholesalePrice = priceStr.toDoubleOrNull() ?: 0.0,
                        minOrder       = minOrderStr.toIntOrNull() ?: 1,
                        unit           = unit,
                        rawMaterials   = material
                    )
                    businessViewModel.addProduct(businessId, product)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
