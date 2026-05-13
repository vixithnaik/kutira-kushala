package com.kutirakushala.ui.screens.seller

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.kutirakushala.data.model.Business
import com.kutirakushala.ui.components.KKButton
import com.kutirakushala.ui.components.KKTextField
import com.kutirakushala.ui.components.SectionHeader
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.BusinessViewModel

private const val MAX_TEAM_PHOTOS = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupProfileScreen(
    uid: String,
    ownerName: String,
    ownerPhone: String,
    viewModel: BusinessViewModel,
    onDone: () -> Unit
) {
    var businessName    by remember { mutableStateOf("") }
    var skillArea       by remember { mutableStateOf("") }
    var location        by remember { mutableStateOf("") }
    var category        by remember { mutableStateOf("Craft") }
    var capacityStr     by remember { mutableStateOf("") }
    var capacityUnit    by remember { mutableStateOf("pieces") }
    var bio             by remember { mutableStateOf("") }
    var businessDesc    by remember { mutableStateOf("") }
    var priceRangeMin   by remember { mutableStateOf("") }
    var priceRangeMax   by remember { mutableStateOf("") }
    var tags            by remember { mutableStateOf("") }
    var yearsInBusiness by remember { mutableStateOf("") }

    // Team / family photos — local URIs while uploading, then replaced by remote URLs
    val teamPhotoUris   = remember { mutableStateListOf<Uri?>() }   // local picks
    val teamPhotoUrls   = remember { mutableStateListOf<String>() } // uploaded URLs
    var photoUploading  by remember { mutableStateOf(false) }

    val loading by viewModel.loading.collectAsState()

    var saveTriggered by remember { mutableStateOf(false) }
    val myBiz by viewModel.myBusiness.collectAsState()

    LaunchedEffect(myBiz, saveTriggered) {
        if (saveTriggered && myBiz != null && !loading) onDone()
    }

    val categories = listOf("Food", "Craft", "Textile", "Other")

    // ── Photo pickers ──────────────────────────────────────────────────────────
    // Index of the slot currently being filled (used by both launchers)
    var pendingSlot by remember { mutableStateOf(-1) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && pendingSlot >= 0) {
            // Ensure list is large enough
            while (teamPhotoUris.size <= pendingSlot) teamPhotoUris.add(null)
            teamPhotoUris[pendingSlot] = uri
            photoUploading = true
            viewModel.uploadTeamPhoto(uid, pendingSlot, uri) { url ->
                while (teamPhotoUrls.size <= pendingSlot) teamPhotoUrls.add("")
                teamPhotoUrls[pendingSlot] = url
                photoUploading = false
            }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && pendingSlot >= 0) {
            while (teamPhotoUris.size <= pendingSlot) teamPhotoUris.add(null)
            teamPhotoUris[pendingSlot] = uri
            photoUploading = true
            viewModel.uploadTeamPhoto(uid, pendingSlot, uri) { url ->
                while (teamPhotoUrls.size <= pendingSlot) teamPhotoUrls.add("")
                teamPhotoUrls[pendingSlot] = url
                photoUploading = false
            }
        }
    }

    // Bottom sheet state for choosing gallery vs files
    var showPickerSheet by remember { mutableStateOf(false) }

    if (showPickerSheet) {
        ModalBottomSheet(onDismissRequest = { showPickerSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    "Add Team Photo",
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
                title = { Text("Business Profile", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.Default.ArrowBack, "Back") }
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
            SectionHeader("Tell buyers about your craft")

            KKTextField(businessName, { businessName = it }, "Business / Family Name",
                leadingIcon = Icons.Default.Store)
            KKTextField(skillArea, { skillArea = it }, "Skill Area (e.g. Basket Weaving)",
                leadingIcon = Icons.Default.Handyman)
            KKTextField(location, { location = it }, "City / Village / District",
                leadingIcon = Icons.Default.LocationOn)

            KKTextField(
                value = businessDesc, onValueChange = { businessDesc = it },
                label = "Business Description (shown to buyers)",
                leadingIcon = Icons.Default.Description,
                singleLine = false, maxLines = 4
            )
            Text(
                "Describe what you make, how it's crafted, and what makes your products special.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF555555),
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )

            KKTextField(
                value = tags, onValueChange = { tags = it },
                label = "Tags — comma separated (e.g. handmade, organic, bulk)",
                leadingIcon = Icons.Default.Label,
                singleLine = false, maxLines = 2
            )

            // ── Team / Family Photos ───────────────────────────────────────────
            HorizontalDivider(color = Color(0xFFE8E0D8))
            SectionHeader("Team / Family Photos")
            Text(
                "Show buyers the people behind your craft. Add up to $MAX_TEAM_PHOTOS photos.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF555555),
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Existing photo slots
                itemsIndexed(teamPhotoUris) { index, uri ->
                    TeamPhotoSlot(
                        uri = uri,
                        uploading = photoUploading && pendingSlot == index,
                        onRemove = {
                            teamPhotoUris.removeAt(index)
                            if (index < teamPhotoUrls.size) teamPhotoUrls.removeAt(index)
                        },
                        onClick = {
                            pendingSlot = index
                            showPickerSheet = true
                        }
                    )
                }
                // "Add" button — only show if under the limit
                if (teamPhotoUris.size < MAX_TEAM_PHOTOS) {
                    item {
                        AddPhotoButton(onClick = {
                            pendingSlot = teamPhotoUris.size
                            showPickerSheet = true
                        })
                    }
                }
            }

            if (photoUploading) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp),
                        color = Forest, strokeWidth = 2.dp)
                    Text("Uploading photo…", style = MaterialTheme.typography.bodySmall,
                        color = Forest)
                }
            }

            // ── Price Range ────────────────────────────────────────────────────
            HorizontalDivider(color = Color(0xFFE8E0D8))
            SectionHeader("Price Range")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KKTextField(
                    value = priceRangeMin,
                    onValueChange = { priceRangeMin = it.filter { c -> c.isDigit() } },
                    label = "₹ Min price", modifier = Modifier.weight(1f)
                )
                KKTextField(
                    value = priceRangeMax,
                    onValueChange = { priceRangeMax = it.filter { c -> c.isDigit() } },
                    label = "₹ Max price", modifier = Modifier.weight(1f)
                )
            }

            KKTextField(
                value = yearsInBusiness,
                onValueChange = { yearsInBusiness = it.filter { c -> c.isDigit() } },
                label = "Years in business (optional)",
                leadingIcon = Icons.Default.WorkHistory
            )
            KKTextField(
                value = bio, onValueChange = { bio = it },
                label = "Short bio (optional)",
                leadingIcon = Icons.Default.Info,
                singleLine = false, maxLines = 3
            )

            Text("Product Category", style = MaterialTheme.typography.titleMedium, color = Midnight)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = cat == category,
                        onClick  = { category = cat },
                        label    = { Text(cat) },
                        colors   = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Forest,
                            selectedLabelColor     = Color.White
                        )
                    )
                }
            }

            SectionHeader("Weekly Capacity")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KKTextField(
                    value = capacityStr,
                    onValueChange = { capacityStr = it.filter { c -> c.isDigit() } },
                    label = "Units this week", modifier = Modifier.weight(1f)
                )
                KKTextField(
                    value = capacityUnit, onValueChange = { capacityUnit = it },
                    label = "Unit (e.g. baskets)", modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            KKButton(
                text = "Save Profile",
                isLoading = loading,
                enabled = businessName.isNotBlank() && skillArea.isNotBlank()
                        && location.isNotBlank() && !photoUploading,
                onClick = {
                    val biz = Business(
                        id               = uid,
                        ownerUid         = uid,
                        ownerName        = ownerName,
                        ownerPhone       = ownerPhone,
                        businessName     = businessName,
                        skillArea        = skillArea,
                        location         = location,
                        category         = category,
                        capacityThisWeek = capacityStr.toIntOrNull() ?: 0,
                        capacityUnit     = capacityUnit,
                        capacityReady    = true,
                        bio              = bio,
                        businessDescription = businessDesc,
                        tags             = tags,
                        priceRangeMin    = priceRangeMin.toDoubleOrNull() ?: 0.0,
                        priceRangeMax    = priceRangeMax.toDoubleOrNull() ?: 0.0,
                        yearsInBusiness  = yearsInBusiness.toIntOrNull() ?: 0,
                        teamPhotoUrls    = teamPhotoUrls.filter { it.isNotBlank() }
                    )
                    saveTriggered = true
                    viewModel.saveBusiness(biz)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ── Small composables ──────────────────────────────────────────────────────────

@Composable
private fun TeamPhotoSlot(
    uri: Uri?,
    uploading: Boolean,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, Color(0xFFCCC5BB), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = "Team photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Default.Person, null, tint = Color(0xFFAAAAAA),
                modifier = Modifier.size(36.dp))
        }

        if (uploading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp),
                    color = Color.White, strokeWidth = 2.dp)
            }
        }

        // Remove button
        if (uri != null && !uploading) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
                Icon(Icons.Default.Close, "Remove", tint = Color.White,
                    modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun AddPhotoButton(onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.size(88.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, Forest.copy(alpha = 0.6f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.AddAPhoto, null, tint = Forest,
                    modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(4.dp))
                Text("Add", style = MaterialTheme.typography.labelSmall, color = Forest)
            }
        }
    }
}
