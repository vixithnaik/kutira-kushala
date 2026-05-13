package com.kutirakushala.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kutirakushala.ui.components.KKButton
import com.kutirakushala.ui.components.KKTextField
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.AuthState
import com.kutirakushala.viewmodel.AuthViewModel

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onBuyer:  (uid: String, name: String, location: String) -> Unit,
    onSeller: (uid: String, name: String) -> Unit
) {
    val state    by viewModel.state.collectAsState()
    var isSignUp by remember { mutableStateOf(false) }

    var email    by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name     by remember { mutableStateOf("") }
    var phone    by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var role     by remember { mutableStateOf("buyer") }

    // Default delivery address (buyer signup only)
    var addrLabel   by remember { mutableStateOf("") }
    var addrFull    by remember { mutableStateOf("") }

    val isLoading = state is AuthState.Loading

    LaunchedEffect(state) {
        when (val s = state) {
            is AuthState.SuccessBuyer  -> {
                // Save the default address if provided
                if (addrFull.isNotBlank()) {
                    viewModel.saveAddress(
                        uid         = s.uid,
                        label       = addrLabel.ifBlank { "Home" },
                        fullAddress = addrFull,
                        isDefault   = true
                    )
                }
                onBuyer(s.uid, s.name, s.location)
            }
            is AuthState.SuccessSeller -> onSeller(s.uid, s.name)
            else -> {}
        }
    }

    Box(Modifier.fillMaxSize().background(Parchment)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Kutira-Kushala", style = MaterialTheme.typography.displayMedium,
                color = Forest, fontWeight = FontWeight.Bold)
            Text("Connecting cottage industries with bulk buyers",
                style = MaterialTheme.typography.bodyMedium, color = Color(0xFF444444),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 32.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(24.dp)) {
                    // Tab toggle
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF3F3F0))
                    ) {
                        listOf("Sign In" to false, "Sign Up" to true).forEach { (label, up) ->
                            Box(
                                Modifier.weight(1f).clickable { isSignUp = up; viewModel.reset() }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSignUp == up) Forest else Color.Transparent)
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, style = MaterialTheme.typography.titleMedium,
                                    color = if (isSignUp == up) Color.White else Color(0xFF555555))
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    if (isSignUp) {
                        // Role picker — only shown at sign-up
                        Text("I am a…", style = MaterialTheme.typography.titleMedium,
                            color = Midnight, modifier = Modifier.padding(bottom = 10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            RoleCard(
                                label = "Buyer", description = "Find cottage products",
                                icon = Icons.Default.ShoppingBag, selected = role == "buyer",
                                onClick = { role = "buyer" }, modifier = Modifier.weight(1f)
                            )
                            RoleCard(
                                label = "Seller", description = "Showcase my craft",
                                icon = Icons.Default.Store, selected = role == "seller",
                                onClick = { role = "seller" }, modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        KKTextField(name,     { name     = it }, "Full Name",        leadingIcon = Icons.Default.Person)
                        Spacer(Modifier.height(12.dp))
                        KKTextField(phone,    { phone    = it }, "Phone Number",     leadingIcon = Icons.Default.Phone)
                        Spacer(Modifier.height(12.dp))
                        KKTextField(location, { location = it }, "City / District",  leadingIcon = Icons.Default.LocationOn)
                        Spacer(Modifier.height(12.dp))

                        // Buyer-only: default delivery address
                        if (role == "buyer") {
                            HorizontalDivider(color = Color(0xFFE8E0DA))
                            Spacer(Modifier.height(12.dp))
                            Text("Default Delivery Address",
                                style = MaterialTheme.typography.titleSmall,
                                color = Midnight, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 8.dp))
                            KKTextField(addrLabel, { addrLabel = it }, "Address Name  (e.g. Home, Office)",
                                leadingIcon = Icons.Default.Label)
                            Spacer(Modifier.height(12.dp))
                            KKTextField(addrFull, { addrFull = it }, "Full Address (Street, City, PIN)",
                                leadingIcon = Icons.Default.Home)
                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    KKTextField(email,    { email    = it }, "Email",    leadingIcon = Icons.Default.Email)
                    Spacer(Modifier.height(12.dp))
                    KKTextField(password, { password = it }, "Password", leadingIcon = Icons.Default.Lock, isPassword = true)
                    Spacer(Modifier.height(20.dp))

                    if (state is AuthState.Error) {
                        Text((state as AuthState.Error).message, color = ErrorRed,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 12.dp))
                    }

                    KKButton(
                        text = if (isSignUp) "Create Account" else "Sign In",
                        onClick = {
                            if (isSignUp)
                                viewModel.signUp(email, password, name, phone, role, location)
                            else
                                viewModel.signIn(email, password)
                        },
                        isLoading = isLoading,
                        modifier  = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("Supporting India's cottage industry artisans 🧺",
                style = MaterialTheme.typography.bodyMedium, color = Color(0xFF555555),
                textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RoleCard(
    label: String, description: String, icon: ImageVector,
    selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    val border = if (selected) Forest else Color(0xFFE0E0E0)
    val bg     = if (selected) Forest.copy(alpha = 0.07f) else Color.Transparent
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).border(2.dp, border, RoundedCornerShape(12.dp))
            .background(bg).clickable(onClick = onClick).padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = if (selected) Forest else Color(0xFF888888),
                modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.titleMedium,
                color = if (selected) Forest else Midnight)
            Text(description, style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF555555), textAlign = TextAlign.Center)
        }
    }
}
