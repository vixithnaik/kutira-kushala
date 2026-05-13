package com.kutirakushala.ui.screens.auth

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kutirakushala.ui.theme.Forest
import com.kutirakushala.ui.theme.Parchment
import com.kutirakushala.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(authViewModel: AuthViewModel, onDone: () -> Unit) {
    // Start at 0f and animate to 1f for a proper fade-in effect
    var alphaTarget by remember { mutableStateOf(0f) }
    val alpha by animateFloatAsState(
        targetValue   = alphaTarget,
        animationSpec = tween(800),
        label         = "splash_alpha"
    )

    LaunchedEffect(Unit) {
        alphaTarget = 1f                  // trigger fade-in immediately
        authViewModel.checkSession()
        delay(1500)
        onDone()
    }

    Box(
        Modifier.fillMaxSize().background(Forest),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(alpha)
        ) {
            Text("ಕುಟೀರ-ಕುಶಲ", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Parchment)
            Spacer(Modifier.height(8.dp))
            Text("Kutira-Kushala", style = MaterialTheme.typography.headlineLarge,
                color = Parchment.copy(alpha = 0.85f))
            Spacer(Modifier.height(12.dp))
            Text("Micro-Factory Showcase", style = MaterialTheme.typography.bodyLarge,
                color = Parchment.copy(alpha = 0.65f))
        }
    }
}
