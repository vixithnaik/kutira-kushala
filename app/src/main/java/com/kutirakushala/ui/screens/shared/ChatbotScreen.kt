package com.kutirakushala.ui.screens.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kutirakushala.data.model.ChatMessage
import com.kutirakushala.ui.theme.*
import com.kutirakushala.viewmodel.ChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen(viewModel: ChatViewModel, onBack: () -> Unit) {
    // FIX: Use collectAsState() — guaranteed to trigger recomposition on list change
    val messages by viewModel.messages.collectAsState()
    val isTyping by viewModel.isTyping.collectAsState()

    var input by remember { mutableStateOf("") }

    // FIX: Use LazyListState and scroll to last item whenever message count changes
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        containerColor = Parchment,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(32.dp).background(Forest, RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SmartToy, null,
                                tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Kushala AI", fontWeight = FontWeight.SemiBold, color = Midnight)
                            Text(
                                if (isTyping) "typing…" else "Powered by Gemini",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isTyping) Forest else Color(0xFF9E9E9E)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(color = Color.White, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .navigationBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value         = input,
                        onValueChange = { input = it },
                        placeholder   = { Text("Ask anything about cottage products…") },
                        shape         = RoundedCornerShape(24.dp),
                        colors        = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor      = Forest,
                            unfocusedBorderColor    = Color(0xFFDDD5CC),
                            focusedContainerColor   = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            val msg = input.trim()
                            if (msg.isNotEmpty() && !isTyping) {
                                viewModel.send(msg)
                                input = ""
                            }
                        }),
                        modifier  = Modifier.weight(1f),
                        maxLines  = 4,
                        singleLine = false
                    )
                    Spacer(Modifier.width(8.dp))
                    // FIX: Send button uses onClick handler, not just keyboard action
                    IconButton(
                        onClick = {
                            val msg = input.trim()
                            if (msg.isNotEmpty() && !isTyping) {
                                viewModel.send(msg)
                                input = ""
                            }
                        },
                        enabled  = input.isNotBlank() && !isTyping,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (input.isNotBlank() && !isTyping) Forest else Color(0xFFCCCCCC),
                                RoundedCornerShape(50)
                            )
                    ) {
                        if (isTyping)
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White, strokeWidth = 2.dp)
                        else
                            Icon(Icons.Default.Send, "Send",
                                tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    ) { padding ->
        // FIX: Use itemsIndexed with index as key — ensures Compose tracks each item uniquely
        LazyColumn(
            state   = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(
                items = messages,
                // FIX: key by index+role+first20chars — prevents stale item reuse
                key   = { index, msg -> "$index-${msg.role}-${msg.text.take(20)}" }
            ) { _, msg ->
                ChatBubble(msg)
            }

            // FIX: Typing indicator as a proper last item, tracked separately
            if (isTyping) {
                item(key = "typing_indicator") {
                    Row(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier.size(32.dp).background(Forest, RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SmartToy, null,
                                tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .background(Color.White, RoundedCornerShape(
                                    topStart = 4.dp, topEnd = 16.dp,
                                    bottomStart = 16.dp, bottomEnd = 16.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text("Thinking…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF555555))
                        }
                    }
                }
            }

            // Spacer at bottom so last bubble isn't hidden behind input bar
            item(key = "bottom_spacer") { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                Modifier.size(32.dp).background(Forest, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.SmartToy, null,
                    tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
        }
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(
                    color = if (isUser) Forest else Color.White,
                    shape = RoundedCornerShape(
                        topStart    = 16.dp,
                        topEnd      = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd   = if (isUser) 4.dp else 16.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text  = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) Color.White else Midnight
            )
        }
    }
}
