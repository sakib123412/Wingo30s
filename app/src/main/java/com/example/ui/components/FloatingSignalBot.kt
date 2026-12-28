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
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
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
import com.example.domain.HistorySignalStatus
import com.example.domain.MarketSyncStatus
import com.example.ui.WingoUiState
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

/**
 * Independent Floating Button #1: SIGNAL BOT.
 *
 * Dragged, minimized, maximized, closed, and persisted completely separately from AUTO BOT.
 * Displays the active signal system, current period, target historical period (System 1),
 * source period ID (System 2), BIG/SMALL signal, source status, and last update time.
 */
@Composable
fun FloatingSignalBot(
    state: WingoUiState,
    palette: DragonPalette,
    isExpanded: Boolean,
    isVisible: Boolean,
    isBn: Boolean,
    onToggleExpand: () -> Unit,
    onClose: () -> Unit,
    onReopen: () -> Unit,
    onRefresh: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors

    val signalColor = when {
        state.resolvedActiveSystem == "NONE" -> ext.neonRed
        !state.prediction.isSignalAvailable -> ext.neonAmber
        state.prediction.signal == "BIG" -> ext.bigColor
        state.prediction.signal == "SMALL" -> ext.smallColor
        else -> ext.neonAmber
    }

    val activeSystemName = when (state.resolvedActiveSystem) {
        "SYSTEM_1" -> if (isBn) "সিস্টেম A • ${state.system1Offset} পিরিয়ড হিস্ট্রি" else "SYS A • ${state.system1Offset}P HISTORY"
        "SYSTEM_2" -> if (isBn) "সিস্টেম B • এক্সটার্নাল ফিড" else "SYS B • EXTERNAL FEED"
        else -> if (isBn) "বন্ধ (উভয় সিস্টেম OFF)" else "STOPPED (BOTH OFF)"
    }

    val remainingText = state.actualRemainingSeconds?.let { "${it}s" } ?: "—"
    val currentPeriodText = state.livePeriodId.ifBlank {
        state.currentRoundId.ifBlank { "DATA ERR" }
    }
    val syncDisconnected = state.resolvedActiveSystem == "SYSTEM_1" &&
        state.historicalDataSource == "AUTHORIZED_API" &&
        state.marketSyncStatus != MarketSyncStatus.CONNECTED

    val sourceStatusText = when (state.resolvedActiveSystem) {
        "SYSTEM_1" -> if (syncDisconnected) {
            if (state.marketSyncStatus == MarketSyncStatus.NOT_CONFIGURED) "NOT CONFIGURED"
            else "DATA CONNECTION ERROR"
        } else {
            when (state.system1Result.status) {
                HistorySignalStatus.READY -> "CONNECTED (${state.system1Result.availableCount} REC)"
                HistorySignalStatus.INSUFFICIENT_HISTORY -> "MISSING DATA (${state.system1Result.availableCount}/${state.system1Result.offset})"
                HistorySignalStatus.DISABLED -> "DISABLED"
            }
        }
        "SYSTEM_2" -> state.externalConnectionStatus
        else -> "STOPPED"
    }

    val targetPeriodText = when (state.resolvedActiveSystem) {
        "SYSTEM_1" -> state.system1Result.sourcePeriodId ?: if (isBn) "ডেটা নেই" else "UNAVAILABLE"
        "SYSTEM_2" -> state.externalIncomingSignal?.periodId?.takeIf { it.isNotBlank() } ?: "—"
        else -> "—"
    }

    val historicalResultText = when (state.resolvedActiveSystem) {
        "SYSTEM_1" -> state.system1Result.sourceResultLabel?.let { lbl ->
            "${lbl} (${state.system1Result.sourceResultNumber ?: "-"})"
        } ?: "—"
        "SYSTEM_2" -> state.externalIncomingSignal?.signal ?: "—"
        else -> "—"
    }

    val displaySignal = when {
        state.resolvedActiveSystem == "NONE" -> "OFF"
        syncDisconnected -> "DATA ERR"
        !state.prediction.isSignalAvailable -> if (state.resolvedActiveSystem == "SYSTEM_2" && state.externalConnectionStatus == "ERROR") "ERROR" else "NO DATA"
        else -> state.prediction.signal
    }

    if (!isVisible) {
        Surface(
            onClick = onReopen,
            shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
            color = palette.coreBg.copy(alpha = 0.94f),
            border = BorderStroke(1.2.dp, signalColor.copy(alpha = 0.85f)),
            modifier = modifier
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = "Reopen Signal Bot" }
                .testTag("floating_signal_bot_reopen")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Radar, contentDescription = null, tint = signalColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "SIGNAL",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = signalColor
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
                    Brush.horizontalGradient(listOf(palette.primaryGlow, signalColor))
                ),
                modifier = Modifier
                    .height(52.dp)
                    .shadow(14.dp, RoundedCornerShape(50), ambientColor = signalColor, spotColor = palette.primaryGlow)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragEnd
                        ) { change, dragAmount ->
                            change.consume()
                            onDragDelta(dragAmount.x, dragAmount.y)
                        }
                    }
                    .semantics { contentDescription = "Signal Bot Floating Button" }
                    .testTag("floating_signal_bot_button")
                    .clickable(onClick = onToggleExpand)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PulsingStatusDot(
                        color = signalColor,
                        isActive = state.prediction.isSignalAvailable && state.resolvedActiveSystem != "NONE",
                        size = 8.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "SIGNAL BOT",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "$displaySignal • $remainingText",
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = signalColor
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
                    Brush.linearGradient(listOf(palette.primaryGlow, signalColor, palette.secondaryGlow))
                ),
                modifier = Modifier
                    .widthIn(min = 255.dp, max = 300.dp)
                    .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = palette.primaryGlow, spotColor = signalColor)
                    .testTag("floating_signal_bot_panel")
            ) {
                Column(modifier = Modifier.padding(bottom = 10.dp)) {
                    // Draggable header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xAA07132B))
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
                            Icon(Icons.Filled.Radar, contentDescription = null, tint = signalColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SIGNAL BOT",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.activePage == AppPage.WINGO_SIMULATOR) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ext.neonGreen.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, ext.neonGreen.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "SIMULATOR",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.neonGreen,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("floating_signal_bot_refresh")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh Signal", tint = ext.neonBlue, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = onToggleExpand,
                                modifier = Modifier.testTag("floating_signal_bot_minimize")
                            ) {
                                Icon(Icons.Filled.CloseFullscreen, contentDescription = "Minimize Signal Bot", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("floating_signal_bot_close")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Signal Bot", tint = ext.neonRed, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Big Signal Hero Pill
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = signalColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, signalColor.copy(alpha = 0.75f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = activeSystemName,
                                        fontFamily = if (isBn) BengaliFontFamily else MonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                    Text(
                                        text = displaySignal,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = signalColor
                                    )
                                }
                                Text(
                                    text = remainingText,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.actualRemainingSeconds != null) Color.White else ext.neonAmber
                                )
                            }
                        }

                        SignalInfoLine("CURRENT PERIOD", currentPeriodText, Color.White)
                        SignalInfoLine("REMAINING TIME", remainingText, if (state.actualRemainingSeconds != null) ext.neonGreen else ext.neonAmber)
                        SignalInfoLine(
                            label = if (state.resolvedActiveSystem == "SYSTEM_2") "SOURCE PERIOD" else "HIST. SOURCE PERIOD",
                            value = targetPeriodText,
                            valueColor = ext.neonPurple
                        )
                        SignalInfoLine(
                            label = "HIST. BIG/SMALL",
                            value = historicalResultText,
                            valueColor = signalColor
                        )
                        SignalInfoLine("DATA CONNECTION", sourceStatusText, if (syncDisconnected) ext.neonRed else signalColor)
                        SignalInfoLine("LAST SYNC TIME", state.lastSuccessfulSyncTime.ifBlank { state.lastSignalUpdateTime }, ext.neonBlue)

                        if (state.resolvedActiveSystem == "SYSTEM_2" && !state.externalLastError.isNullOrBlank()) {
                            Text(
                                text = state.externalLastError,
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp,
                                color = ext.neonRed,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (!state.prediction.isSignalAvailable || state.resolvedActiveSystem == "NONE") {
                            Text(
                                text = if (isBn) state.prediction.reasonBn else state.prediction.reasonEn,
                                fontFamily = if (isBn) BengaliFontFamily else MonoFontFamily,
                                fontSize = 9.sp,
                                color = ext.neonAmber,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalInfoLine(label: String, value: String, valueColor: Color) {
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
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
