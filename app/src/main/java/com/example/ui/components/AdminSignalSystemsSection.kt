package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SignalFeedDoc
import com.example.domain.HistorySignalStatus
import com.example.domain.MarketSyncStatus
import com.example.ui.WingoUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

@Composable
fun AdminSignalSystemsSection(
    state: WingoUiState,
    isBn: Boolean,
    onUpdateDualSignalConfig: (
        system1Enabled: Boolean,
        system1Offset: Int,
        system2Enabled: Boolean,
        activeSignalPriority: String,
        externalDataFormat: String
    ) -> Unit,
    onSaveHistoricalPeriod: (periodId: String, resultLabel: String, resultNumber: Long) -> Unit,
    onDeleteHistoricalPeriod: (String) -> Unit,
    onSaveSignalFeed: (SignalFeedDoc) -> Unit,
    onDeleteSignalFeed: (String) -> Unit,
    onPreviewSignalFeed: (SignalFeedDoc) -> Unit,
    onRefreshExternalNow: () -> Unit,
    onUpdateDataSourceConfig: (
        historicalDataSource: String,
        authorizedApiUrl: String,
        historyAutoRefreshEnabled: Boolean
    ) -> Unit = { _, _, _ -> },
    onManualSyncNow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    var offsetInput by remember { mutableStateOf(state.system1Offset.toString()) }
    var periodIdInput by remember { mutableStateOf("") }
    var periodResultLabel by remember { mutableStateOf("BIG") }
    var periodDigitInput by remember { mutableStateOf("7") }
    var authorizedApiUrlInput by remember { mutableStateOf(state.authorizedApiUrl) }

    // External feed add/edit state
    var editingFeedId by remember { mutableStateOf("") }
    var feedNameInput by remember { mutableStateOf("") }
    var feedUrlInput by remember { mutableStateOf("") }
    var feedModeInput by remember { mutableStateOf("PUBLIC") }
    var feedHeaderRefInput by remember { mutableStateOf("") }

    LaunchedEffect(state.system1Offset) {
        offsetInput = state.system1Offset.toString()
    }
    LaunchedEffect(state.authorizedApiUrl) {
        if (state.authorizedApiUrl.isNotBlank() && authorizedApiUrlInput.isBlank()) {
            authorizedApiUrlInput = state.authorizedApiUrl
        }
    }

    val activeColor = when (state.resolvedActiveSystem) {
        "SYSTEM_1" -> ext.neonBlue
        "SYSTEM_2" -> ext.neonGreen
        else -> ext.neonRed
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active Source Resolution Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = activeColor.copy(alpha = 0.14f),
            border = BorderStroke(1.2.dp, activeColor.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "ADMIN SIGNAL SYSTEM MANAGEMENT",
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = activeColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                CyberText(
                    text = when (state.resolvedActiveSystem) {
                        "SYSTEM_1" -> if (isBn) "সক্রিয় উৎস: সিস্টেম ১ (${state.system1Offset} পিরিয়ড হিস্ট্রি সিগন্যাল)"
                        else "Active Origin: SYSTEM 1 (${state.system1Offset}-Period History)"
                        "SYSTEM_2" -> if (isBn) "সক্রিয় উৎস: সিস্টেম ২ (এক্সটার্নাল সিগন্যাল সোর্স)"
                        else "Active Origin: SYSTEM 2 (External Signal Source)"
                        else -> if (isBn) "সিগন্যাল জেনারেশন বন্ধ (উভয় সিস্টেম OFF)"
                        else "Signal Generation STOPPED (Both OFF)"
                    },
                    isBengali = isBn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                // Priority Selector when BOTH systems are ON
                if (state.system1Enabled && state.system2Enabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CyberText(
                        text = if (isBn) "উভয় সিস্টেম ON আছে — অগ্রাধিকার (Priority) নির্বাচন করুন:"
                        else "Both systems ON — choose active priority:",
                        isBengali = isBn,
                        fontSize = 10.sp,
                        color = ext.neonAmber
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM_1" to "PRIORITY: SYS 1", "SYSTEM_2" to "PRIORITY: SYS 2").forEach { (code, label) ->
                            val selected = state.activeSignalPriority == code
                            OutlinedButton(
                                onClick = {
                                    onUpdateDualSignalConfig(
                                        state.system1Enabled,
                                        state.system1Offset,
                                        state.system2Enabled,
                                        code,
                                        state.externalDataFormat
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) ext.neonAmber else ext.glassBorder),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(
                                    label,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ext.neonAmber else ext.subtleText
                                )
                            }
                        }
                    }
                }
            }
        }

        // ============================================================
        // SYSTEM 1 CARD: 20 PERIOD HISTORY SIGNAL
        // ============================================================
        GlassCard(
            borderBrush = Brush.linearGradient(
                listOf(
                    (if (state.system1Enabled) ext.neonBlue else ext.glassBorder).copy(alpha = 0.8f),
                    ext.neonPurple.copy(alpha = 0.35f)
                )
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = if (state.system1Enabled) ext.neonBlue else ext.subtleText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "SYSTEM 1",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.system1Enabled) ext.neonBlue else ext.subtleText
                        )
                        Text(
                            text = "PREVIOUS ${state.system1Offset} PERIOD SIGNAL",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Switch(
                    checked = state.system1Enabled,
                    onCheckedChange = { on ->
                        onUpdateDualSignalConfig(
                            on,
                            state.system1Offset,
                            state.system2Enabled,
                            state.activeSignalPriority,
                            state.externalDataFormat
                        )
                    },
                    modifier = Modifier.testTag("admin_system1_toggle")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Offset config row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = offsetInput,
                    onValueChange = { if (it.matches(Regex("^\\d{0,3}$"))) offsetInput = it },
                    label = { Text(if (isBn) "হিস্ট্রি অফসেট (২০)" else "Period Offset (20)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("admin_system1_offset_input")
                )
                Button(
                    onClick = {
                        val parsed = offsetInput.toIntOrNull()?.coerceIn(1, 200) ?: 20
                        onUpdateDualSignalConfig(
                            state.system1Enabled,
                            parsed,
                            state.system2Enabled,
                            state.activeSignalPriority,
                            state.externalDataFormat
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.neonBlue, contentColor = Color(0xFF04060D)),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isBn) "সেভ" else "Save", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live System 1 Lookup Inspector
            val s1 = state.system1Result
            val sigColor = when (s1.generatedSignal) {
                "BIG" -> ext.bigColor
                "SMALL" -> ext.smallColor
                else -> ext.neonAmber
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0x66060D21),
                border = BorderStroke(1.dp, sigColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    InfoRow(
                        "Current Period",
                        state.livePeriodId.ifBlank { state.currentRoundId.ifBlank { "DATA ERR / UNSYNCED" } },
                        if (state.livePeriodId.isNotBlank()) Color.White else ext.neonAmber
                    )
                    InfoRow(
                        "Remaining Time",
                        state.actualRemainingSeconds?.let { "${it}s" } ?: "—",
                        if (state.actualRemainingSeconds != null) ext.neonGreen else ext.neonAmber
                    )
                    InfoRow("Ordered Records", "${s1.availableCount} / ${s1.offset} needed", ext.neonBlue)
                    InfoRow("Source Period (${s1.offset} back)", s1.sourcePeriodId ?: "WAITING", ext.neonPurple)
                    InfoRow(
                        "Source Result",
                        s1.sourceResultLabel?.let { "$it (${s1.sourceResultNumber ?: "-"})" } ?: "—",
                        sigColor
                    )
                    InfoRow(
                        "Generated Signal",
                        if (s1.status == HistorySignalStatus.READY) "${s1.generatedSignal} [${s1.originLabel}]"
                        else s1.status.name,
                        sigColor
                    )
                    CyberText(
                        text = if (isBn) s1.messageBn else s1.messageEn,
                        isBengali = isBn,
                        fontSize = 10.sp,
                        color = ext.subtleText
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // DATA SOURCE SETTINGS (Authorized Live API & Historical Recovery)
            val syncColor = when (state.marketSyncStatus) {
                MarketSyncStatus.CONNECTED -> ext.neonGreen
                MarketSyncStatus.CONNECTING, MarketSyncStatus.RECONNECTING -> ext.neonBlue
                MarketSyncStatus.DATA_CONNECTION_ERROR, MarketSyncStatus.STALE -> ext.neonRed
                MarketSyncStatus.NOT_CONFIGURED -> ext.neonAmber
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0x66060D21),
                border = BorderStroke(1.dp, syncColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DATA SOURCE SETTINGS",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = syncColor
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AUTHORIZED_API" to "AUTHORIZED API", "ADMIN_MANUAL" to "ADMIN MANUAL").forEach { (code, label) ->
                            val selected = state.historicalDataSource == code
                            OutlinedButton(
                                onClick = {
                                    onUpdateDataSourceConfig(
                                        code,
                                        authorizedApiUrlInput.trim(),
                                        state.historyAutoRefreshEnabled
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) ext.neonBlue else ext.glassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_source_$code")
                            ) {
                                Text(
                                    label,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ext.neonBlue else ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (state.historicalDataSource == "AUTHORIZED_API") {
                        OutlinedTextField(
                            value = authorizedApiUrlInput,
                            onValueChange = { if (it.length <= 300) authorizedApiUrlInput = it },
                            label = { Text("Authorized Live Period API (https://)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_authorized_api_url_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onUpdateDataSourceConfig(
                                        "AUTHORIZED_API",
                                        authorizedApiUrlInput.trim(),
                                        state.historyAutoRefreshEnabled
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.neonBlue, contentColor = Color(0xFF04060D)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_save_api_url_button")
                            ) {
                                Text(if (isBn) "URL সেভ ও সিঙ্ক" else "Save URL & Sync", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = onManualSyncNow,
                                border = BorderStroke(1.dp, syncColor),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_manual_sync_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Manual Refresh", tint = syncColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isBn) "রিফ্রেশ" else "Refresh", fontSize = 11.sp, color = syncColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) "অটোমেটিক রিফ্রেশ" else "Automatic Refresh",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                        Switch(
                            checked = state.historyAutoRefreshEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateDataSourceConfig(
                                    state.historicalDataSource,
                                    authorizedApiUrlInput.trim(),
                                    enabled
                                )
                            },
                            modifier = Modifier.testTag("admin_history_auto_refresh_toggle")
                        )
                    }

                    InfoRow("Connection Status", state.marketSyncStatus.name, syncColor)
                    InfoRow("Last Successful Update", state.lastSuccessfulSyncTime, ext.neonBlue)
                    InfoRow("Total Historical Records", "${state.historicalPeriods.size}", ext.neonGreen)
                    InfoRow(
                        "Missing Records Count",
                        "${state.missingRecordsCount}",
                        if (state.missingRecordsCount == 0) ext.neonGreen else ext.neonAmber
                    )
                    if (state.missedPeriodsCount > 0) {
                        InfoRow("Missed Periods Detected", "${state.missedPeriodsCount}", ext.neonAmber)
                    }
                    InfoRow("Synchronization Status", state.syncStatusMessage.take(36), syncColor)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Add ordered historical period result manually
            CyberText(
                text = if (isBn) "হিস্ট্রি পিরিয়ড ফলাফল যুক্ত করুন (ক্রম অনুযায়ী নতুন → পুরাতন)"
                else "Add Ordered Completed Period Record (Newest First)",
                isBengali = isBn,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = ext.neonBlue
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = periodIdInput,
                onValueChange = { if (it.length <= 40) periodIdInput = it },
                label = { Text("Period ID (e.g. 139393932880)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_period_id_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("BIG", "SMALL").forEach { label ->
                    val selected = periodResultLabel == label
                    val c = if (label == "BIG") ext.bigColor else ext.smallColor
                    OutlinedButton(
                        onClick = { periodResultLabel = label },
                        border = BorderStroke(1.dp, if (selected) c else ext.glassBorder),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(label, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = if (selected) c else ext.subtleText)
                    }
                }
                OutlinedTextField(
                    value = periodDigitInput,
                    onValueChange = { if (it.matches(Regex("^[0-9]?$"))) periodDigitInput = it },
                    label = { Text("0-9") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(68.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val digit = periodDigitInput.toLongOrNull() ?: if (periodResultLabel == "BIG") 7L else 2L
                    onSaveHistoricalPeriod(periodIdInput, periodResultLabel, digit)
                    periodIdInput = ""
                },
                enabled = periodIdInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ext.neonBlue, contentColor = Color(0xFF04060D)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_period_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBn) "হিস্ট্রি পিরিয়ড যোগ করুন" else "Add Period Record", fontWeight = FontWeight.Bold)
            }

            if (state.historicalPeriods.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Saved Ordered Records (${state.historicalPeriods.size}) — showing latest 5",
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = ext.subtleText
                )
                Spacer(modifier = Modifier.height(4.dp))
                state.historicalPeriods.take(5).forEachIndexed { idx, rec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ext.glassSurface, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${idx + 1}  ${rec.periodId} → ${rec.resultLabel} (${rec.resultNumber})",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            color = if (rec.resultLabel == "BIG") ext.bigColor else ext.smallColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteHistoricalPeriod(rec.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete period", tint = ext.neonRed, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                }
            }

            if (state.system1SignalHistory.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "SYSTEM 1 GENERATED SIGNAL HISTORY (latest 5)",
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = ext.neonBlue
                )
                Spacer(modifier = Modifier.height(4.dp))
                state.system1SignalHistory.take(5).forEach { log ->
                    Text(
                        text = "${log.currentPeriodId} ← ${log.sourcePeriodId} (${log.sourceResult}) ⇒ ${log.generatedSignal}",
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ============================================================
        // SYSTEM 2 CARD: EXTERNAL SIGNAL SOURCE
        // ============================================================
        GlassCard(
            borderBrush = Brush.linearGradient(
                listOf(
                    (if (state.system2Enabled) ext.neonGreen else ext.glassBorder).copy(alpha = 0.8f),
                    ext.neonBlue.copy(alpha = 0.35f)
                )
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.RssFeed,
                        contentDescription = null,
                        tint = if (state.system2Enabled) ext.neonGreen else ext.subtleText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "SYSTEM 2",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.system2Enabled) ext.neonGreen else ext.subtleText
                        )
                        Text(
                            text = "EXTERNAL SIGNAL LINK",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Switch(
                    checked = state.system2Enabled,
                    onCheckedChange = { on ->
                        onUpdateDualSignalConfig(
                            state.system1Enabled,
                            state.system1Offset,
                            on,
                            state.activeSignalPriority,
                            state.externalDataFormat
                        )
                    },
                    modifier = Modifier.testTag("admin_system2_toggle")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Connection Status & Error Box
            val connColor = when (state.externalConnectionStatus) {
                "CONNECTED" -> ext.neonGreen
                "CONNECTING" -> ext.neonBlue
                "ERROR" -> ext.neonRed
                else -> ext.subtleText
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = connColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, connColor.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "STATUS: ${state.externalConnectionStatus}",
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = connColor
                        )
                        if (!state.externalLastError.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = ext.neonRed, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = state.externalLastError,
                                    fontSize = 10.sp,
                                    color = ext.neonRed,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (state.externalIncomingSignal != null) {
                            val inc = state.externalIncomingSignal
                            Text(
                                text = "Latest: ${inc.signal} • Period ${inc.periodId} • ${inc.signalTime}",
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                color = Color.White
                            )
                        }
                    }
                    IconButton(onClick = onRefreshExternalNow, modifier = Modifier.testTag("admin_refresh_external_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Fetch external signal now", tint = ext.neonGreen)
                    }
                }
            }

            if (!state.externalPreviewMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Preview: ${state.externalPreviewMessage}",
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = ext.neonBlue
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Supported Signal Data Format Selector
            CyberText(
                text = if (isBn) "সাপোর্টেড সিগন্যাল ডেটা ফরম্যাট" else "Supported Signal Data Format",
                isBengali = isBn,
                fontSize = 11.sp,
                color = ext.subtleText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("AUTO", "JSON_OBJECT", "JSON_ARRAY", "PLAIN_TEXT").forEach { fmt ->
                    val selected = state.externalDataFormat == fmt
                    OutlinedButton(
                        onClick = {
                            onUpdateDualSignalConfig(
                                state.system1Enabled,
                                state.system1Offset,
                                state.system2Enabled,
                                state.activeSignalPriority,
                                fmt
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) ext.neonGreen else ext.glassBorder)
                    ) {
                        Text(
                            fmt,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            color = if (selected) ext.neonGreen else ext.subtleText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Add / Edit Authorized External Feed Form
            CyberText(
                text = if (editingFeedId.isNotBlank()) "Edit Authorized Signal Feed URL"
                else if (isBn) "নতুন অনুমোদিত এক্সটার্নাল ফিড URL যুক্ত করুন" else "Add Authorized External Feed URL",
                isBengali = isBn,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = ext.neonGreen
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = feedNameInput,
                onValueChange = { if (it.length <= 60) feedNameInput = it },
                label = { Text(if (isBn) "ফিডের নাম" else "Feed Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = feedUrlInput,
                onValueChange = { if (it.length <= 300) feedUrlInput = it },
                label = { Text("https://authorized-feed.example/signal") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_external_feed_url_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PUBLIC", "API_HEADER_REF").forEach { mode ->
                    val selected = feedModeInput == mode
                    OutlinedButton(
                        onClick = { feedModeInput = mode },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) ext.neonBlue else ext.glassBorder),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(mode, fontFamily = MonoFontFamily, fontSize = 10.sp)
                    }
                }
            }
            if (feedModeInput == "API_HEADER_REF") {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = feedHeaderRefInput,
                    onValueChange = { if (it.length <= 60) feedHeaderRefInput = it },
                    label = { Text("Header Ref Name (no raw API secret!)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (feedNameInput.isNotBlank() && feedUrlInput.trim().startsWith("https://", ignoreCase = true)) {
                            onSaveSignalFeed(
                                SignalFeedDoc(
                                    id = editingFeedId,
                                    name = feedNameInput.trim(),
                                    feedUrl = feedUrlInput.trim(),
                                    accessMode = feedModeInput,
                                    headerRefName = feedHeaderRefInput.trim(),
                                    enabled = true
                                )
                            )
                            editingFeedId = ""
                            feedNameInput = ""
                            feedUrlInput = ""
                            feedHeaderRefInput = ""
                        }
                    },
                    enabled = feedNameInput.isNotBlank() && feedUrlInput.trim().startsWith("https://", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.neonGreen, contentColor = Color(0xFF04060D)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_save_feed_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (editingFeedId.isNotBlank()) "Update URL" else if (isBn) "URL যোগ করুন" else "Add URL",
                        fontWeight = FontWeight.Bold
                    )
                }
                if (editingFeedId.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            editingFeedId = ""
                            feedNameInput = ""
                            feedUrlInput = ""
                            feedHeaderRefInput = ""
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                }
            }

            if (state.signalFeeds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                state.signalFeeds.forEach { feed ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.glassSurface,
                        border = BorderStroke(1.dp, if (feed.enabled) ext.neonGreen.copy(alpha = 0.55f) else ext.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(feed.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                                    Text(
                                        feed.feedUrl,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 9.sp,
                                        color = ext.neonBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = feed.enabled,
                                    onCheckedChange = { on -> onSaveSignalFeed(feed.copy(enabled = on)) }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(onClick = { onPreviewSignalFeed(feed) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Test & preview feed", tint = ext.neonGreen)
                                }
                                IconButton(onClick = {
                                    editingFeedId = feed.id
                                    feedNameInput = feed.name
                                    feedUrlInput = feed.feedUrl
                                    feedModeInput = feed.accessMode
                                    feedHeaderRefInput = feed.headerRefName
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit feed", tint = ext.neonAmber)
                                }
                                IconButton(onClick = { if (feed.id.isNotBlank()) onDeleteSignalFeed(feed.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete feed", tint = ext.neonRed)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            if (state.externalSignalHistory.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "INCOMING EXTERNAL SIGNALS (latest 5)",
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = ext.neonGreen
                )
                Spacer(modifier = Modifier.height(4.dp))
                state.externalSignalHistory.take(5).forEach { sig ->
                    Text(
                        text = "${sig.signalTime} • P:${sig.periodId} • ${sig.signal} (${sig.sourceName})",
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        color = if (sig.signal == "BIG") ext.bigColor else ext.smallColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            fontSize = 9.sp,
            color = WingoTheme.colors.subtleText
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
