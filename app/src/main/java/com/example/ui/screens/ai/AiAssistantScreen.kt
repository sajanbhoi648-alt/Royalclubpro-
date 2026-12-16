package com.example.ui.screens.ai

import com.example.ui.components.cinematicBackground

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.ChatMessage
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.TickerPeach
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    onBack: () -> Unit,
    viewModel: AiViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var inputQuery by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    BackHandler { onBack() }

    val messages = when (val state = uiState) {
        is AiUiState.Idle -> emptyList()
        is AiUiState.Loading -> listOf(ChatMessage("model", tr("Thinking...")))
        is AiUiState.Streaming -> state.messages
        is AiUiState.Success -> state.messages
        is AiUiState.Error -> state.messages
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = RoyalGold.copy(alpha = 0.2f),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = tr("AI Icon"),
                                    tint = RoyalGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = tr("Royal Club AI Assistant"),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MainText
                            )
                            Text(
                                text = tr("Powered by Firebase Gemini"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                    }
                },
                navigationIcon = {
                    Box(modifier = Modifier.padding(start = 10.dp)) {
                        com.example.ui.components.RoyalBackButton(onClick = onBack, testTag = "ai_back_button")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.clearChat() },
                        modifier = Modifier.testTag("ai_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = tr("Clear Chat"),
                            tint = SecondaryText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("ai_chat_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages) { message ->
                    ChatBubble(message = message)
                }

                if (uiState is AiUiState.Error) {
                    item {
                        Surface(
                            color = RoseContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr((uiState as AiUiState.Error).message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoseError,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }

            // Input Bar
            Surface(
                color = androidx.compose.ui.graphics.Color.Transparent,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputQuery,
                        onValueChange = { inputQuery = it },
                        placeholder = { Text(tr("Ask about games, rules, wallet...")) },
                        maxLines = 3,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = SecondaryText.copy(alpha = 0.4f),
                            focusedContainerColor = com.example.ui.theme.CardBackground,
                            unfocusedContainerColor = com.example.ui.theme.CardBackground,
                            focusedTextColor = MainText,
                            unfocusedTextColor = MainText,
                            focusedLabelColor = com.example.ui.theme.PurpleInk,
                            unfocusedLabelColor = SecondaryText,
                            cursorColor = RoyalGold,
                            focusedPlaceholderColor = SecondaryText,
                            unfocusedPlaceholderColor = SecondaryText
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input")
                    )

                    IconButton(
                        onClick = {
                            if (inputQuery.isNotBlank()) {
                                val query = inputQuery
                                inputQuery = ""
                                viewModel.sendMessage(query)
                            }
                        },
                        enabled = inputQuery.isNotBlank() && uiState !is AiUiState.Loading,
                        modifier = Modifier
                            .size(50.dp)
                            .background(
                                color = if (inputQuery.isNotBlank()) RoyalGold else SecondaryText.copy(alpha = 0.2f),
                                shape = CircleShape
                            )
                            .testTag("ai_send_button")
                    ) {
                        if (uiState is AiUiState.Loading) {
                            CircularProgressIndicator(
                                color = DarkPurple,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = tr("Send"),
                                tint = if (inputQuery.isNotBlank()) DarkPurple else SecondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) com.example.ui.theme.dk(DarkPurple, Color(0xFF3A3F7A)) else TickerPeach,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = if (isUser) message.text else trServer(message.text),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = if (isUser) FontWeight.Bold else FontWeight.Bold
                ),
                color = if (isUser) com.example.ui.theme.dk(MainBackground, Color.White) else MainText,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
