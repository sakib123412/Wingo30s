package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BotStatus
import com.example.domain.SimulationEngine
import com.example.ui.WingoUiState
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

/**
 * Separate movable, always-visible floating AI Bot widget with:
 * - Touch drag within screen bounds (position remembered across sessions)
 * - Minimize / Maximize live Bengali chat interface
 * - Close / Reopen edge dock control
 * - Real-time BIG/SMALL signal, current step, virtual bet, WIN/LOSS explanation
 */
@Composable
fun MovableFloatingAiBot(
    state: WingoUiState,
    palette: DragonPalette,
    isExpanded: Boolean,
    isVisible: Boolean,
    onToggleExpand: () -> Unit,
    onClose: () -> Unit,
    onReopen: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onSendMessage: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onSpeakNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val isBn = state.config.language != "en"
    val isBig = state.prediction.signal == "BIG"
    val sigColor = if (isBig) ext.bigColor else ext.smallColor
    val currentBet = SimulationEngine.getBetAmountForStep(state.config, state.config.currentStep.toInt())

    if (!isVisible) {
        // Slim edge reopen pill so user can always bring the AI Bot back
        Surface(
            onClick = onReopen,
            shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
            color = palette.coreBg,
            border = BorderStroke(1.2.dp, palette.primaryGlow.copy(alpha = 0.8f)),
            modifier = modifier
                .minimumInteractiveComponentSize()
                .shadow(12.dp, RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp), spotColor = palette.primaryGlow)
                .testTag("floating_ai_reopen_tab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Reopen AI Bot",
                    tint = palette.primaryGlow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "AI",
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryGlow
                )
            }
        }
        return
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = onDragEnd,
                onDragCancel = onDragEnd
            ) { change, dragAmount ->
                change.consume()
                onDragDelta(dragAmount.x, dragAmount.y)
            }
        }
    ) {
        AnimatedVisibility(
            visible = !isExpanded,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            // Minimized draggable AI Bot floating pill
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.coreBg,
                border = BorderStroke(
                    1.5.dp,
                    Brush.horizontalGradient(listOf(palette.primaryGlow, sigColor, palette.secondaryGlow))
                ),
                modifier = Modifier
                    .shadow(16.dp, RoundedCornerShape(50), ambientColor = palette.primaryGlow, spotColor = palette.secondaryGlow)
                    .testTag("movable_ai_bot_pill")
                    .clickable(onClick = onToggleExpand)
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CustomPanelLogo(
                        logoStyle = state.logoStyle,
                        palette = palette,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PulsingStatusDot(
                                color = if (!state.aiAssistantEnabled) ext.neonRed
                                else if (state.isAiSpeaking) ext.neonGreen
                                else if (state.botStatus == BotStatus.RUNNING) ext.neonGreen
                                else sigColor,
                                isActive = state.aiAssistantEnabled,
                                size = 6.dp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when {
                                    !state.aiAssistantEnabled -> "AI OFF"
                                    state.isAiSpeaking -> if (isBn) "কথা বলছে..." else "SPEAKING..."
                                    else -> "AI • ${state.prediction.signal}"
                                },
                                fontFamily = if (state.isAiSpeaking && isBn) BengaliFontFamily else MonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    !state.aiAssistantEnabled -> ext.neonRed
                                    state.isAiSpeaking -> ext.neonGreen
                                    else -> sigColor
                                }
                            )
                        }
                        Text(
                            text = if (isBn) "ধাপ ${state.config.currentStep} • ৳${SimulationEngine.formatBdt(currentBet).replace("৳", "")}"
                            else "S${state.config.currentStep} • ${SimulationEngine.formatBdt(currentBet)}",
                            fontFamily = if (isBn) BengaliFontFamily else MonoFontFamily,
                            fontSize = 9.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("movable_ai_bot_close_mini")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close floating AI Bot",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f)
        ) {
            // Maximized draggable floating AI Conversation Card
            var draft by remember { mutableStateOf("") }
            val listState = rememberLazyListState()

            LaunchedEffect(state.chatMessages.size, state.streamingChatDraft) {
                if (state.chatMessages.isNotEmpty()) {
                    runCatching { listState.animateScrollToItem(state.chatMessages.lastIndex) }
                }
            }

            DragonFrameBox(
                palette = palette,
                cornerRadius = 20.dp,
                showDragonCrest = false,
                showInnerBrackets = true,
                contentPadding = 10.dp,
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 326.dp)
                    .height(352.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header with drag cue, voice toggle, minimize & close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            CustomPanelLogo(
                                logoStyle = state.logoStyle,
                                palette = palette,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "LIVE AI BOT",
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primaryGlow
                                    )
                                    if (state.isAiSpeaking) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        PulsingStatusDot(color = ext.neonGreen, isActive = true, size = 6.dp)
                                    }
                                }
                                Text(
                                    text = if (state.isAiSpeaking) {
                                        if (isBn) "কথা বলছে..." else "SPEAKING..."
                                    } else {
                                        state.prediction.originLabel
                                    },
                                    fontFamily = if (state.isAiSpeaking && isBn) BengaliFontFamily else MonoFontFamily,
                                    fontSize = 8.sp,
                                    color = if (state.isAiSpeaking) ext.neonGreen else Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = onToggleVoice,
                                modifier = Modifier.testTag("movable_ai_bot_voice_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.voiceEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                    contentDescription = if (state.voiceEnabled) "Mute AI voice" else "Enable AI voice",
                                    tint = if (state.voiceEnabled) ext.neonGreen else Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleExpand,
                                modifier = Modifier.testTag("movable_ai_bot_minimize")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Minimize,
                                    contentDescription = "Minimize AI Bot",
                                    tint = palette.primaryGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("movable_ai_bot_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close AI Bot",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Live Signal + Step + Virtual Bet + Tap-to-Speak strip
                    Surface(
                        onClick = onSpeakNow,
                        shape = RoundedCornerShape(10.dp),
                        color = sigColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, sigColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("movable_ai_bot_speak_strip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (state.prediction.isSignalAvailable) {
                                    "${state.prediction.signal} ${state.prediction.confidence}%"
                                } else {
                                    state.prediction.signal
                                },
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = sigColor
                            )
                            Text(
                                text = "P:${state.prediction.periodId.takeLast(6)} • S${state.config.currentStep} • ${SimulationEngine.formatBdt(currentBet)}",
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    // Continuous Bengali announcement ticker
                    CyberText(
                        text = if (isBn) state.statusTickerBn else state.statusTickerEn,
                        isBengali = isBn,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryGlow,
                        maxLines = 2
                    )

                    if (state.lastRoundBanner != null) {
                        val last = state.lastRoundBanner
                        val won = last.outcome == "WIN"
                        val outcomeColor = if (won) ext.winColor else ext.lossColor
                        CyberText(
                            text = if (isBn) {
                                if (won) "সর্বশেষ জয়: ${last.resultLabel}(${last.resultNumber}) +${SimulationEngine.formatBdt(last.profitDelta)}"
                                else "সর্বশেষ লস: ${last.resultLabel}(${last.resultNumber}) ${SimulationEngine.formatBdt(last.profitDelta)}"
                            } else {
                                "Last ${last.outcome}: ${last.resultLabel}(${last.resultNumber}) ${SimulationEngine.formatBdt(last.profitDelta)}"
                            },
                            isBengali = isBn,
                            fontSize = 9.sp,
                            color = outcomeColor,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Conversation feed
                    if (!state.aiAssistantEnabled) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CyberText(
                                text = if (isBn) "অ্যাডমিন AI অ্যাসিস্ট্যান্ট বন্ধ রেখেছেন।"
                                else "AI Assistant is disabled by Admin.",
                                isBengali = isBn,
                                fontSize = 11.sp,
                                color = ext.neonAmber
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (state.chatMessages.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.secondaryGlow.copy(alpha = 0.16f)
                                    ) {
                                        CyberText(
                                            text = if (isBn) "পরবর্তী রাউন্ডের জন্য প্রস্তুত। সিগন্যাল, স্টেপ বা ইতিহাস নিয়ে প্রশ্ন করুন!"
                                            else "Ready for next round. Ask about signals, steps, or history!",
                                            isBengali = isBn,
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                            items(state.chatMessages.takeLast(12), key = { it.id.ifBlank { it.text.hashCode().toString() } }) { msg ->
                                val isUser = msg.sender == "USER"
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isUser) palette.primaryGlow.copy(alpha = 0.22f) else Color(0xFF10182E)
                                    ) {
                                        CyberText(
                                            text = msg.text,
                                            isBengali = isBn,
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            if (state.isChatStreaming && state.streamingChatDraft.isNotBlank()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF10182E)
                                    ) {
                                        CyberText(
                                            text = state.streamingChatDraft,
                                            isBengali = isBn,
                                            fontSize = 10.sp,
                                            color = palette.primaryGlow,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = {
                                    Text(
                                        text = if (isBn) "প্রশ্ন লিখুন..." else "Ask AI...",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.45f)
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = palette.primaryGlow,
                                    unfocusedBorderColor = palette.primaryGlow.copy(alpha = 0.35f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("movable_ai_chat_input")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = {
                                    val clean = draft.trim()
                                    if (clean.isNotEmpty() && !state.isChatStreaming) {
                                        onSendMessage(clean)
                                        draft = ""
                                    }
                                },
                                enabled = !state.isChatStreaming,
                                modifier = Modifier.testTag("movable_ai_chat_send")
                            ) {
                                if (state.isChatStreaming) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = palette.primaryGlow,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send AI message",
                                        tint = palette.primaryGlow
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
