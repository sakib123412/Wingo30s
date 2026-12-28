package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminConfigDoc
import com.example.data.ManagedWebsiteDoc
import com.example.data.PlatformInfo
import com.example.data.SignalFeedDoc
import com.example.domain.AppPage
import com.example.domain.BotStatus
import com.example.ui.WingoUiState
import com.example.ui.components.CustomPanelLogo
import com.example.ui.components.CyberText
import com.example.ui.components.DragonFrameBox
import com.example.ui.components.DragonPalettes
import com.example.ui.components.PulsingStatusDot
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme

private enum class OverlayTab(
    val route: String,
    val labelBn: String,
    val labelEn: String,
    val icon: ImageVector
) {
    SIGNAL("signal", "সিগন্যাল", "Signal", Icons.Filled.Dashboard),
    SIMULATOR("simulator", "সিমুলেটর", "Simulator", Icons.Filled.PlayArrow),
    STEPS("steps", "স্টেপ", "Steps", Icons.Filled.Layers),
    CHAT("chat", "AI চ্যাট", "AI Chat", Icons.Filled.AutoAwesome),
    HISTORY("history", "হিস্ট্রি", "History", Icons.Filled.History),
    ADMIN("admin", "অ্যাডমিন", "Admin", Icons.Filled.AdminPanelSettings),
    SETTINGS("settings", "সেটিংস", "Settings", Icons.Filled.Settings)
}

@Composable
fun FloatingAllInOnePanel(
    state: WingoUiState,
    activePlatform: PlatformInfo,
    userEmail: String?,
    onHidePanel: () -> Unit,
    onReloadWeb: () -> Unit,
    onOpenExternal: () -> Unit,
    onStartAutoBet: () -> Unit,
    onPauseAutoBet: () -> Unit,
    onResumeAutoBet: () -> Unit,
    onStopAutoBet: () -> Unit,
    onSimulateSingleRound: () -> Unit,
    onAskGeminiAnalysis: () -> Unit,
    onSendChatMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onSaveStepConfig: (
        initialBet: Double,
        maxSteps: Long,
        multiplier: Double,
        resetAmount: Double,
        maxBetLimit: Double,
        stopLossLimit: Double,
        takeProfitLimit: Double
    ) -> Unit,
    onSelectPlatform: (String) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onResetSimulation: (Double) -> Unit,
    onLockApp: () -> Unit,
    onOptionalGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    isAdminSignedIn: Boolean,
    adminEmail: String?,
    onAdminGoogleSignIn: () -> Unit,
    onSaveGlobalConfig: (AdminConfigDoc) -> Unit,
    onSaveWebsite: (ManagedWebsiteDoc) -> Unit,
    onDeleteWebsite: (String) -> Unit,
    onSetActiveWebsiteUrl: (String) -> Unit,
    onSaveSignalFeed: (SignalFeedDoc) -> Unit,
    onDeleteSignalFeed: (String) -> Unit,
    onPreviewSignalFeed: (SignalFeedDoc) -> Unit,
    onRefreshExternalNow: () -> Unit,
    onUpdateDualSignalConfig: (
        system1Enabled: Boolean,
        system1Offset: Int,
        system2Enabled: Boolean,
        activeSignalPriority: String,
        externalDataFormat: String
    ) -> Unit,
    onSaveHistoricalPeriod: (periodId: String, resultLabel: String, resultNumber: Long) -> Unit,
    onDeleteHistoricalPeriod: (String) -> Unit,
    onUpdateDataSourceConfig: (
        historicalDataSource: String,
        authorizedApiUrl: String,
        historyAutoRefreshEnabled: Boolean
    ) -> Unit = { _, _, _ -> },
    onManualSyncNow: () -> Unit = {},
    onPreviewDragonDesign: (themeCode: String, title: String, subtitle: String, logoStyle: String, accentHex: String) -> Unit,
    adminTriggerCount: Int = 0,
    onActivePageChanged: (AppPage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = WingoTheme.colors
    val isBn = state.config.language != "en"
    var activeTab by remember { mutableStateOf(if (adminTriggerCount > 0) OverlayTab.ADMIN else OverlayTab.SIGNAL) }
    LaunchedEffect(adminTriggerCount) {
        if (adminTriggerCount > 0) {
            activeTab = OverlayTab.ADMIN
        }
    }
    LaunchedEffect(activeTab) {
        val detectedPage = when (activeTab) {
            OverlayTab.SIGNAL -> AppPage.SIGNAL_PANEL
            OverlayTab.SIMULATOR -> AppPage.WINGO_SIMULATOR
            OverlayTab.STEPS -> AppPage.WINGO_SIMULATOR
            OverlayTab.CHAT -> AppPage.DASHBOARD
            OverlayTab.HISTORY -> AppPage.DASHBOARD
            OverlayTab.ADMIN -> AppPage.ADMIN_PANEL
            OverlayTab.SETTINGS -> AppPage.SETTINGS
        }
        onActivePageChanged(detectedPage)
    }
    val palette = DragonPalettes.resolve(state.dragonThemeCode, state.accentColorHex)

    DragonFrameBox(
        palette = palette,
        cornerRadius = 26.dp,
        showDragonCrest = true,
        showInnerBrackets = false,
        contentPadding = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .fillMaxHeight(0.86f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Floating Dragon Header Bar with Hide, Reload, External, Platform label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.coreBg)
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    CustomPanelLogo(
                        logoStyle = state.logoStyle,
                        palette = palette,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = state.dragonTitle.ifBlank { "WINGO AI AUTO BOT" },
                                fontFamily = DisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            PulsingStatusDot(
                                color = if (state.botStatus == BotStatus.RUNNING) ext.neonGreen else palette.primaryGlow,
                                isActive = true,
                                size = 7.dp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = state.actualRemainingSeconds?.let { "00:${it.toString().padStart(2, '0')}" } ?: "--:--",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.actualRemainingSeconds != null) palette.primaryGlow else ext.neonAmber
                            )
                        }
                        Text(
                            text = state.panelSubtitle.ifBlank { "${activePlatform.displayName} • 30S OVERLAY" },
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onReloadWeb,
                        modifier = Modifier.testTag("overlay_reload_web")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reload page",
                            tint = palette.primaryGlow,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenExternal,
                        modifier = Modifier.testTag("overlay_open_external")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in browser",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    // Hide / Collapse Button
                    Surface(
                        onClick = onHidePanel,
                        shape = RoundedCornerShape(50),
                        color = palette.primaryGlow.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.primaryGlow.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("floating_bot_hide_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = "Hide floating bot",
                                tint = palette.primaryGlow,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isBn) "লুকান" else "Hide",
                                fontFamily = if (isBn) BengaliFontFamily else MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryGlow
                            )
                        }
                    }
                }
            }

            // Dragon Hack Panel Live Telemetry Strip (AI Signal Status, BIG/SMALL, Round, Signal Source)
            val isBig = state.prediction.signal == "BIG"
            val sigColor = if (isBig) ext.bigColor else ext.smallColor
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC060C1F),
                border = BorderStroke(1.dp, palette.primaryGlow.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ORIGIN: ${state.prediction.originLabel}",
                            fontFamily = MonoFontFamily,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!state.prediction.isSignalAvailable) ext.neonAmber else palette.primaryGlow
                        )
                        Text(
                            text = "${state.prediction.periodId.ifBlank { state.currentRoundId }} • ${state.signalSourceLabel}",
                            fontFamily = MonoFontFamily,
                            fontSize = 8.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = sigColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, sigColor)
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
                            color = sigColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Internal Single-Screen Tab Bar (Signal / Steps / AI Chat / History / Admin / Settings)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OverlayTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) palette.primaryGlow.copy(alpha = 0.22f) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (selected) palette.primaryGlow else palette.primaryGlow.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("overlay_tab_${tab.route}")
                            .clickable { activeTab = tab }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.labelEn,
                                tint = if (selected) palette.primaryGlow else Color.White.copy(alpha = 0.68f),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            CyberText(
                                text = if (isBn) tab.labelBn else tab.labelEn,
                                isBengali = isBn,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) palette.primaryGlow else Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Active Tab Content (all existing screens cleanly hosted right inside the floating panel!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Crossfade(targetState = activeTab, label = "overlayTabContent") { tab ->
                    when (tab) {
                        OverlayTab.SIGNAL -> DashboardScreen(
                            state = state,
                            onStartAutoBet = onStartAutoBet,
                            onPauseAutoBet = onPauseAutoBet,
                            onResumeAutoBet = onResumeAutoBet,
                            onStopAutoBet = onStopAutoBet,
                            onSimulateSingleRound = onSimulateSingleRound,
                            onAskGeminiAnalysis = onAskGeminiAnalysis,
                            onSelectPlatform = onSelectPlatform,
                            onOpenChat = { activeTab = OverlayTab.CHAT },
                            onToggleLanguage = {
                                val next = if (state.config.language == "en") "bn" else "en"
                                onSelectLanguage(next)
                            }
                        )
                        OverlayTab.SIMULATOR -> Column(modifier = Modifier.fillMaxSize()) {
                            Surface(
                                color = ext.neonGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ext.neonGreen.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isBn) {
                                        "WINGO SIMULATOR ACTIVE • শুধুমাত্র অ্যাপের অভ্যন্তরীণ সিমুলেশন"
                                    } else {
                                        "WINGO SIMULATOR ACTIVE • Internal engine only"
                                    },
                                    fontFamily = if (isBn) BengaliFontFamily else MonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.neonGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            DashboardScreen(
                                state = state,
                                onStartAutoBet = onStartAutoBet,
                                onPauseAutoBet = onPauseAutoBet,
                                onResumeAutoBet = onResumeAutoBet,
                                onStopAutoBet = onStopAutoBet,
                                onSimulateSingleRound = onSimulateSingleRound,
                                onAskGeminiAnalysis = onAskGeminiAnalysis,
                                onSelectPlatform = onSelectPlatform,
                                onOpenChat = { activeTab = OverlayTab.CHAT },
                                onToggleLanguage = {
                                    val next = if (state.config.language == "en") "bn" else "en"
                                    onSelectLanguage(next)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OverlayTab.STEPS -> StepMakerScreen(
                            state = state,
                            onSaveConfig = onSaveStepConfig
                        )
                        OverlayTab.CHAT -> AiChatScreen(
                            state = state,
                            onSendMessage = onSendChatMessage,
                            onClearChat = onClearChat
                        )
                        OverlayTab.HISTORY -> HistoryScreen(state = state)
                        OverlayTab.ADMIN -> AdminPanelScreen(
                            state = state,
                            isAdminSignedIn = isAdminSignedIn,
                            adminEmail = adminEmail,
                            onAdminGoogleSignIn = onAdminGoogleSignIn,
                            onSaveGlobalConfig = onSaveGlobalConfig,
                            onSaveWebsite = onSaveWebsite,
                            onDeleteWebsite = onDeleteWebsite,
                            onSetActiveWebsiteUrl = onSetActiveWebsiteUrl,
                            onSaveSignalFeed = onSaveSignalFeed,
                            onDeleteSignalFeed = onDeleteSignalFeed,
                            onPreviewSignalFeed = onPreviewSignalFeed,
                            onRefreshExternalNow = onRefreshExternalNow,
                            onUpdateDualSignalConfig = onUpdateDualSignalConfig,
                            onSaveHistoricalPeriod = onSaveHistoricalPeriod,
                            onDeleteHistoricalPeriod = onDeleteHistoricalPeriod,
                            onUpdateDataSourceConfig = onUpdateDataSourceConfig,
                            onManualSyncNow = onManualSyncNow,
                            onPreviewDragonDesign = onPreviewDragonDesign
                        )
                        OverlayTab.SETTINGS -> SettingsScreen(
                            state = state,
                            userEmail = userEmail,
                            onToggleTheme = onToggleTheme,
                            onToggleSound = onToggleSound,
                            onToggleVoice = onToggleVoice,
                            onSelectLanguage = onSelectLanguage,
                            onResetSimulation = onResetSimulation,
                            onLockApp = onLockApp,
                            onOptionalGoogleSignIn = onOptionalGoogleSignIn,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}
