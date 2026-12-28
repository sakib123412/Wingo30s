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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppPage
import com.example.domain.AutoBotPhase
import com.example.domain.BotStatus
import com.example.domain.SimulationEngine
import com.example.ui.WingoUiState
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

/**
 * Independent Floating Button #2: AUTO BOT.
 *
 * Dragged, minimized, maximized, closed, and persisted completely separately from SIGNAL BOT.
 * Provides START BOT, PAUSE BOT, RESUME BOT, STOP BOT and processes the active admin-selected
 * signal system through the virtual Wingo 30S Step Maker simulator.
 */
@Composable
fun FloatingAutoBot(
    state: WingoUiState,
    palette: DragonPalette,
    isExpanded: Boolean,
    isVisible: Boolean,
    isBn: Boolean,
    onToggleExpand: () -> Unit,
    onClose: () -> Unit,
    onReopen: () -> Unit,
    onStartBot: () -> Unit,
    onPauseBot: () -> Unit,
    onResumeBot: () -> Unit,
    onStopBot: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val statusColor = when (state.botStatus) {
        BotStatus.RUNNING -> ext.neonGreen
        BotStatus.PAUSED -> ext.neonAmber
        BotStatus.STOPPED -> ext.neonRed
        else -> ext.neonBlue
    }
    val nextBet = SimulationEngine.getBetAmountForStep(state.config, state.config.currentStep.toInt())

    if (!isVisible) {
        Surface(
            onClick = onReopen,
            shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
            color = palette.coreBg.copy(alpha = 0.94f),
            border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.85f)),
            modifier = modifier
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = "Reopen Auto Bot" }
                .testTag("floating_auto_bot_reopen")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.SmartToy, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "AUTO",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
        }
        return
    }

    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = !isExpanded,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.coreBg.copy(alpha = 0.95f),
                border = BorderStroke(
                    1.6.dp,
                    Brush.horizontalGradient(listOf(statusColor, ext.neonPurple))
                ),
                modifier = Modifier
                    .height(52.dp)
                    .shadow(14.dp, RoundedCornerShape(50), ambientColor = statusColor, spotColor = ext.neonPurple)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragEnd
                        ) { change, dragAmount ->
                            change.consume()
                            onDragDelta(dragAmount.x, dragAmount.y)
                        }
                    }
                    .semantics { contentDescription = "Auto Bot Floating Button" }
                    .testTag("floating_auto_bot_button")
                    .clickable(onClick = onToggleExpand)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PulsingStatusDot(
                        color = statusColor,
                        isActive = state.botStatus == BotStatus.RUNNING,
                        size = 8.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "AUTO BOT",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "${state.botStatus.name} • S${state.config.currentStep}",
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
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
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.coreBg.copy(alpha = 0.96f),
                border = BorderStroke(
                    1.6.dp,
                    Brush.linearGradient(listOf(statusColor, ext.neonBlue, ext.neonPurple))
                ),
                modifier = Modifier
                    .widthIn(min = 260.dp, max = 305.dp)
                    .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = statusColor, spotColor = ext.neonPurple)
                    .testTag("floating_auto_bot_panel")
            ) {
                Column(modifier = Modifier.padding(bottom = 10.dp)) {
                    // Draggable header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xAA0A1024))
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragEnd = onDragEnd,
                                    onDragCancel = onDragEnd
                                ) { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount.x, dragAmount.y)
                                }
                            }
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.SmartToy, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AUTO BOT • ${state.botStatus.name}",
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onToggleExpand,
                                modifier = Modifier.testTag("floating_auto_bot_minimize")
                            ) {
                                Icon(Icons.Filled.CloseFullscreen, contentDescription = "Minimize Auto Bot", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("floating_auto_bot_close")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Auto Bot", tint = ext.neonRed, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Compact telemetry
                        AutoInfoLine(
                            "ENGINE PHASE",
                            state.autoBotPhase.name,
                            when (state.autoBotPhase) {
                                AutoBotPhase.EXECUTING_VIRTUAL_BET, AutoBotPhase.WAITING_RESULT, AutoBotPhase.UPDATING_STATE -> ext.neonGreen
                                AutoBotPhase.ERROR_UNAVAILABLE, AutoBotPhase.SUSPENDED_BACKGROUND -> ext.neonRed
                                AutoBotPhase.WAITING_FOR_SIGNAL, AutoBotPhase.CONNECTING_SIGNAL, AutoBotPhase.INITIALIZING -> ext.neonBlue
                                else -> ext.neonAmber
                            }
                        )
                        AutoInfoLine(
                            "ACTIVE PAGE",
                            if (state.activePage == AppPage.WINGO_SIMULATOR) "WINGO SIMULATOR" else state.activePage.labelEn.uppercase(),
                            if (state.activePage == AppPage.WINGO_SIMULATOR) ext.neonGreen else ext.neonBlue
                        )
                        AutoInfoLine("SOURCE", when (state.resolvedActiveSystem) {
                            "SYSTEM_1" -> "SYS A • 20P HIST"
                            "SYSTEM_2" -> "SYS B • EXT FEED"
                            else -> "OFF"
                        }, ext.neonBlue)
                        AutoInfoLine(
                            "VIRTUAL SIGNAL",
                            if (state.prediction.isSignalAvailable && state.resolvedActiveSystem != "NONE") state.prediction.signal else "WAIT / OFF",
                            if (state.prediction.signal == "BIG") ext.bigColor else if (state.prediction.signal == "SMALL") ext.smallColor else ext.neonAmber
                        )
                        AutoInfoLine(
                            "ACTIVE BET",
                            if (state.activeVirtualBetAmount > 0.0) SimulationEngine.formatBdt(state.activeVirtualBetAmount) else "—",
                            if (state.activeVirtualBetAmount > 0.0) ext.neonGreen else Color.White.copy(alpha = 0.7f)
                        )
                        AutoInfoLine(
                            "STEP / NEXT BET",
                            "S${state.config.currentStep}/${state.config.maxSteps} • ${SimulationEngine.formatBdt(nextBet)}",
                            ext.neonAmber
                        )
                        AutoInfoLine("BALANCE", SimulationEngine.formatBdt(state.config.virtualBalance), ext.neonGreen)
                        AutoInfoLine(
                            "WIN / LOSS",
                            "${state.config.totalWins}W / ${state.config.totalLosses}L (${if (state.config.netProfitLoss >= 0) "+" else ""}${SimulationEngine.formatBdt(state.config.netProfitLoss)})",
                            if (state.config.netProfitLoss >= 0) ext.neonGreen else ext.neonRed
                        )
                        AutoInfoLine(
                            "LAST RESULT",
                            state.lastSimulationResultSummary,
                            if (state.lastSimulationResultSummary.startsWith("WIN")) ext.neonGreen
                            else if (state.lastSimulationResultSummary.startsWith("LOSS")) ext.neonRed
                            else Color.White.copy(alpha = 0.78f)
                        )
                        AutoInfoLine(
                            "LAST PROCESSED",
                            state.lastProcessedPeriodId.ifBlank { "—" },
                            Color.White.copy(alpha = 0.82f)
                        )

                        if (!state.backgroundSuspendedNotice.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ext.neonAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, ext.neonAmber.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.backgroundSuspendedNotice,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ext.neonAmber,
                                    lineHeight = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // 4 Explicit Controls: START BOT / PAUSE BOT / RESUME BOT / STOP BOT
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = onStartBot,
                                enabled = state.botStatus != BotStatus.RUNNING,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.neonGreen,
                                    contentColor = Color(0xFF04060D)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auto_bot_start_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("START BOT", fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = onPauseBot,
                                enabled = state.botStatus == BotStatus.RUNNING,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.neonAmber,
                                    contentColor = Color(0xFF04060D)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auto_bot_pause_button")
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("PAUSE BOT", fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = onResumeBot,
                                enabled = state.botStatus == BotStatus.PAUSED,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.neonBlue,
                                    contentColor = Color(0xFF04060D)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auto_bot_resume_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("RESUME BOT", fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = onStopBot,
                                enabled = state.botStatus == BotStatus.RUNNING || state.botStatus == BotStatus.PAUSED,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.neonRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auto_bot_stop_button")
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("STOP BOT", fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        // Honest background limitation note
                        Text(
                            text = if (isBn) {
                                "নোট: অ্যাপ বন্ধ বা স্ক্রিন লক হলে সাপোর্টেড নোটিফিকেশন পাবেন; ব্যাকগ্রাউন্ডে অন্য ওয়েবসাইট নিয়ন্ত্রণ করা সম্ভব নয়।"
                            } else {
                                "Virtual simulation only. Background alerts use supported notifications; WebView cannot control other websites when suspended."
                            },
                            fontFamily = if (isBn) BengaliFontFamily else MonoFontFamily,
                            fontSize = 8.sp,
                            color = Color.White.copy(alpha = 0.55f),
                            lineHeight = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoInfoLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            fontSize = 8.sp,
            color = Color.White.copy(alpha = 0.62f)
        )
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
