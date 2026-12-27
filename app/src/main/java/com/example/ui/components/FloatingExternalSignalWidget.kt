package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.WingoUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

/**
 * Floating Home Screen widget for SYSTEM 2 (External Signal Source).
 * Shows real incoming BIG/SMALL signal, period number, signal time, connection status,
 * and honest error states — NEVER fabricates fake signals when unavailable.
 */
@Composable
fun FloatingExternalSignalWidget(
    state: WingoUiState,
    palette: DragonPalette,
    isVisible: Boolean,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
    onReopen: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.system2Enabled) return
    val ext = WingoTheme.colors

    if (!isVisible) {
        Surface(
            onClick = onReopen,
            shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
            color = palette.coreBg.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, ext.neonGreen.copy(alpha = 0.7f)),
            modifier = modifier
                .minimumInteractiveComponentSize()
                .testTag("external_widget_reopen_tab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.RssFeed, contentDescription = "Reopen external signal panel", tint = ext.neonGreen, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("EXT", fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ext.neonGreen)
            }
        }
        return
    }

    val statusColor = when (state.externalConnectionStatus) {
        "CONNECTED" -> ext.neonGreen
        "CONNECTING" -> ext.neonBlue
        "ERROR" -> ext.neonRed
        else -> ext.neonAmber
    }
    val inc = state.externalIncomingSignal
    val sigColor = when (inc?.signal) {
        "BIG" -> ext.bigColor
        "SMALL" -> ext.smallColor
        else -> statusColor
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.coreBg.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.8f)),
        modifier = modifier
            .widthIn(min = 190.dp, max = 250.dp)
            .shadow(14.dp, RoundedCornerShape(16.dp), ambientColor = statusColor, spotColor = statusColor)
            .testTag("floating_external_signal_widget")
    ) {
        Column(modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    PulsingStatusDot(color = statusColor, isActive = state.externalConnectionStatus == "CONNECTED", size = 7.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "SYS-2 • ${state.externalConnectionStatus}",
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("external_widget_refresh")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh external signal", tint = ext.neonGreen, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("external_widget_close")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close external signal panel", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                }
            }

            if (inc != null && state.externalConnectionStatus == "CONNECTED") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = sigColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, sigColor)
                    ) {
                        Text(
                            text = inc.signal,
                            fontFamily = MonoFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = sigColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "P: ${inc.periodId}",
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${inc.signalTime} • ${inc.sourceName}",
                            fontFamily = MonoFontFamily,
                            fontSize = 8.sp,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = state.externalLastError ?: "Waiting for external HTTPS signal (no fake data).",
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = if (state.externalConnectionStatus == "ERROR") ext.neonRed else Color.White.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }
    }
}
