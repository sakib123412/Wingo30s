package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.WingoUiState
import com.example.ui.components.CyberText
import com.example.ui.components.PulsingStatusDot
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.WingoTheme

@Composable
fun AiChatScreen(
    state: WingoUiState,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val isBn = state.config.language != "en"
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = if (isBn) {
        listOf(
            "বর্তমান সিগন্যাল ব্যাখ্যা করো",
            "স্টেপ মেকার কীভাবে কাজ করে?",
            "সাম্প্রতিক ফলাফল বিশ্লেষণ করো",
            "দায়িত্বশীল ব্যবহারের সতর্কতা বলো"
        )
    } else {
        listOf(
            "Explain current signal",
            "How does Step Maker work?",
            "Analyze recent rounds",
            "Responsible use tips"
        )
    }

    val avatarPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ai_bot_avatar_1798347903014)
    } else null

    LaunchedEffect(state.chatMessages.size, state.streamingChatDraft.length) {
        val total = state.chatMessages.size + (if (state.isChatStreaming) 1 else 0)
        if (total > 0) {
            runCatching { listState.animateScrollToItem(total - 1) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Header
        Surface(
            color = ext.glassSurfaceStrong,
            tonalElevation = 3.dp,
            border = BorderStroke(0.5.dp, ext.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ext.neonPurple, ext.neonBlue)))
                            .padding(2.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_ai_bot_avatar_1798347903014,
                            contentDescription = "AI Assistant avatar",
                            placeholder = avatarPreview,
                            error = avatarPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        CyberText(
                            text = if (isBn) "বাংলা AI সিগন্যাল অ্যাসিস্ট্যান্ট" else "AI Signal Assistant",
                            isBengali = isBn,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PulsingStatusDot(color = ext.neonGreen, isActive = true, size = 7.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                            CyberText(
                                text = if (isBn) "Gemini AI • সিমুলেশন গাইড" else "Gemini AI • Simulation Guide",
                                isBengali = isBn,
                                fontSize = 11.sp,
                                color = ext.neonGreen
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear chat history",
                        tint = ext.subtleText
                    )
                }
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.chatMessages.isEmpty() && !state.isChatStreaming) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = ext.neonPurple,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CyberText(
                            text = if (isBn) {
                                "হ্যালো! আমি WINGO AI BOT। বর্তমান সিগন্যাল, স্টেপ প্ল্যান বা সাম্প্রতিক সিমুলেশন ফলাফল সম্পর্কে আমাকে জিজ্ঞেস করুন।"
                            } else {
                                "Hello! I am WINGO AI BOT. Ask me about the current signal, step plan, or recent simulated rounds."
                            },
                            isBengali = isBn,
                            fontSize = 14.sp,
                            color = ext.subtleText
                        )
                    }
                }
            }

            items(state.chatMessages, key = { it.id.ifBlank { "${it.sender}-${it.createdAt}-${it.text.hashCode()}" } }) { msg ->
                val isUser = msg.sender == "USER"
                ChatBubble(text = msg.text, isUser = isUser, isBn = isBn)
            }

            if (state.isChatStreaming) {
                item {
                    val draft = state.streamingChatDraft.ifBlank {
                        if (isBn) "নতুন রাউন্ড বিশ্লেষণ করছি..." else "Thinking..."
                    }
                    ChatBubble(text = draft, isUser = false, isBn = isBn, isStreaming = true)
                }
            }
        }

        // Quick prompt chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.neonPurple.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ext.neonPurple.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable(enabled = !state.isChatStreaming) {
                        onSendMessage(prompt)
                    }
                ) {
                    Text(
                        text = prompt,
                        fontFamily = if (isBn) BengaliFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        fontSize = 12.sp,
                        color = ext.neonPurple,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = {
                    Text(
                        text = if (isBn) "বাংলায় প্রশ্ন লিখুন..." else "Ask AI assistant...",
                        fontFamily = if (isBn) BengaliFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        fontSize = 13.sp
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        if (!state.isChatStreaming && input.isNotBlank()) {
                            Brush.linearGradient(listOf(ext.neonPurple, ext.neonBlue))
                        } else {
                            Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.3f)))
                        }
                    )
                    .testTag("ai_chat_send_button")
                    .clickable(enabled = !state.isChatStreaming && input.isNotBlank()) {
                        val toSend = input
                        input = ""
                        onSendMessage(toSend)
                    },
                contentAlignment = Alignment.Center
            ) {
                if (state.isChatStreaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = Color(0xFF04060D),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    text: String,
    isUser: Boolean,
    isBn: Boolean,
    isStreaming: Boolean = false
) {
    val ext = WingoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) ext.neonPurple.copy(alpha = 0.24f) else ext.glassSurfaceStrong,
            border = BorderStroke(
                1.dp,
                if (isUser) ext.neonPurple.copy(alpha = 0.55f) else ext.glassBorder
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = text,
                    fontFamily = if (isBn) BengaliFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isStreaming) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) "টাইপ করছে..." else "Streaming...",
                        fontSize = 10.sp,
                        color = ext.neonBlue
                    )
                }
            }
        }
    }
}
