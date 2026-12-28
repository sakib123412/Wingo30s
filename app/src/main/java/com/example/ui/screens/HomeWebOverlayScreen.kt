package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.AdminConfigDoc
import com.example.data.ManagedWebsiteDoc
import com.example.data.PlatformInfo
import com.example.data.SignalFeedDoc
import com.example.domain.AppPage
import com.example.domain.BotStatus
import com.example.ui.WingoUiState
import com.example.ui.components.CustomPanelLogo
import com.example.ui.components.CyberText
import com.example.ui.components.DragonPalette
import com.example.ui.components.DragonPalettes
import com.example.ui.components.FloatingAutoBot
import com.example.ui.components.FloatingExternalSignalWidget
import com.example.ui.components.FloatingSignalBot
import com.example.ui.components.MovableFloatingAiBot
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.RegisterFirstDragonCard
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WingoTheme
import kotlin.math.roundToInt

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HomeWebOverlayScreen(
    state: WingoUiState,
    userEmail: String?,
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
    onSpeakNow: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onResetSimulation: (Double) -> Unit,
    onLockApp: () -> Unit,
    onOptionalGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    isAdminSignedIn: Boolean,
    adminEmail: String?,
    onCompleteRegistration: (displayName: String) -> Unit,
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
    onSetExternalWidgetVisible: (Boolean) -> Unit,
    onPreviewDragonDesign: (themeCode: String, title: String, subtitle: String, logoStyle: String, accentHex: String) -> Unit,
    onSaveBotWidgetPosition: (Float, Float) -> Unit,
    onSetBotWidgetVisible: (Boolean) -> Unit,
    onSaveSignalBotPosition: (Float, Float) -> Unit,
    onSetSignalBotVisible: (Boolean) -> Unit,
    onSetSignalBotExpanded: (Boolean) -> Unit,
    onSaveAutoBotPosition: (Float, Float) -> Unit,
    onSetAutoBotVisible: (Boolean) -> Unit,
    onSetAutoBotExpanded: (Boolean) -> Unit,
    onActivePageChanged: (AppPage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = WingoTheme.colors
    val isBn = state.config.language != "en"
    val dragonPalette = DragonPalettes.resolve(state.dragonThemeCode, state.accentColorHex)

    // Gracefully request POST_NOTIFICATIONS on Android 13+ for supported signal alerts
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val activePlatform = if (state.config.selectedPlatform == "HGNICE") {
        PlatformInfo.HGNICE
    } else {
        PlatformInfo.DKWIN
    }
    val targetWebUrl = state.activeWebsiteUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }
        ?: activePlatform.url

    // Start collapsed so BOTH independent floating buttons (SIGNAL BOT & AUTO BOT) are visible immediately on Home Screen
    var isPanelExpanded by remember { mutableStateOf(false) }
    var adminTriggerCount by remember { mutableIntStateOf(0) }
    var forceShowAdminOverlay by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isPageError by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentLoadedUrl by remember { mutableStateOf("") }

    LaunchedEffect(isPanelExpanded, state.isRegistered, forceShowAdminOverlay) {
        if (!isPanelExpanded) {
            onActivePageChanged(AppPage.HOME)
        } else if (forceShowAdminOverlay) {
            onActivePageChanged(AppPage.ADMIN_PANEL)
        }
    }

    // Draggable minimized Dragon panel bubble offset in px
    var bubbleOffsetX by remember { mutableFloatStateOf(0f) }
    var bubbleOffsetY by remember { mutableFloatStateOf(0f) }
    var bubbleInitialized by remember { mutableStateOf(false) }

    // Separate movable floating AI Bot widget state
    var isAiBotExpanded by remember { mutableStateOf(false) }
    var botOffsetX by remember { mutableFloatStateOf(0f) }
    var botOffsetY by remember { mutableFloatStateOf(0f) }
    var botInitialized by remember { mutableStateOf(false) }

    // Independent Floating Button #1: SIGNAL BOT state (saved across restarts)
    var signalBotOffsetX by remember { mutableFloatStateOf(0f) }
    var signalBotOffsetY by remember { mutableFloatStateOf(0f) }
    var signalBotInitialized by remember { mutableStateOf(false) }

    // Independent Floating Button #2: AUTO BOT state (saved across restarts)
    var autoBotOffsetX by remember { mutableFloatStateOf(0f) }
    var autoBotOffsetY by remember { mutableFloatStateOf(0f) }
    var autoBotInitialized by remember { mutableStateOf(false) }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                }
            }
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    isPageError = false
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        isPageError = true
                    }
                }
            }
        }
    }

    LaunchedEffect(targetWebUrl) {
        if (currentLoadedUrl != targetWebUrl) {
            currentLoadedUrl = targetWebUrl
            isPageError = false
            webView.loadUrl(targetWebUrl)
        }
        webViewRef = webView
    }

    DisposableEffect(webView) {
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.destroy()
            }
        }
    }

    // Back button closes floating overlay first, then navigates WebView back
    BackHandler(enabled = isPanelExpanded || webView.canGoBack()) {
        if (isPanelExpanded) {
            isPanelExpanded = false
            forceShowAdminOverlay = false
        } else if (webView.canGoBack()) {
            webView.goBack()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val density = LocalDensity.current
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }
        val bubbleWidthPx = with(density) { 172.dp.toPx() }
        val bubbleHeightPx = with(density) { 56.dp.toPx() }
        val edgePadPx = with(density) { 12.dp.toPx() }

        val aiWidgetEstW = with(density) { (if (isAiBotExpanded) 295.dp else 185.dp).toPx() }
        val aiWidgetEstH = with(density) { (if (isAiBotExpanded) 340.dp else 54.dp).toPx() }
        val signalBotEstW = with(density) { (if (state.signalBotExpanded) 280.dp else 155.dp).toPx() }
        val signalBotEstH = with(density) { (if (state.signalBotExpanded) 230.dp else 54.dp).toPx() }
        val autoBotEstW = with(density) { (if (state.autoBotExpanded) 285.dp else 155.dp).toPx() }
        val autoBotEstH = with(density) { (if (state.autoBotExpanded) 310.dp else 54.dp).toPx() }

        LaunchedEffect(maxWpx, maxHpx, state.signalBotXFrac, state.signalBotYFrac, state.autoBotXFrac, state.autoBotYFrac) {
            if (!bubbleInitialized && maxWpx > 0f && maxHpx > 0f) {
                bubbleOffsetX = (maxWpx - bubbleWidthPx - edgePadPx).coerceAtLeast(edgePadPx)
                bubbleOffsetY = (maxHpx * 0.80f).coerceIn(edgePadPx, (maxHpx - bubbleHeightPx - edgePadPx).coerceAtLeast(edgePadPx))
                bubbleInitialized = true
            }
            if (!botInitialized && maxWpx > 0f && maxHpx > 0f) {
                botOffsetX = (state.botWidgetXFrac * (maxWpx - aiWidgetEstW).coerceAtLeast(edgePadPx))
                    .coerceIn(edgePadPx, (maxWpx - aiWidgetEstW - edgePadPx).coerceAtLeast(edgePadPx))
                botOffsetY = (state.botWidgetYFrac * (maxHpx - aiWidgetEstH).coerceAtLeast(edgePadPx))
                    .coerceIn(edgePadPx, (maxHpx - aiWidgetEstH - edgePadPx).coerceAtLeast(edgePadPx))
                botInitialized = true
            }
            if (!signalBotInitialized && maxWpx > 0f && maxHpx > 0f) {
                signalBotOffsetX = (state.signalBotXFrac * (maxWpx - signalBotEstW).coerceAtLeast(edgePadPx))
                    .coerceIn(edgePadPx, (maxWpx - signalBotEstW - edgePadPx).coerceAtLeast(edgePadPx))
                signalBotOffsetY = (state.signalBotYFrac * (maxHpx - signalBotEstH).coerceAtLeast(edgePadPx))
                    .coerceIn(edgePadPx, (maxHpx - signalBotEstH - edgePadPx).coerceAtLeast(edgePadPx))
                signalBotInitialized = true
            }
            if (!autoBotInitialized && maxWpx > 0f && maxHpx > 0f) {
                autoBotOffsetX = (state.autoBotXFrac * (maxWpx - autoBotEstW).coerceAtLeast(edgePadPx))
                    .coerceIn(edgePadPx, (maxWpx - autoBotEstW - edgePadPx).coerceAtLeast(edgePadPx))
                autoBotOffsetY = (state.autoBotYFrac * (maxHpx - autoBotEstH).coerceAtLeast(edgePadPx))
                    .coerceIn(edgePadPx, (maxHpx - autoBotEstH - edgePadPx).coerceAtLeast(edgePadPx))
                autoBotInitialized = true
            }
        }

        // Layer 1: Live DKWIN / HGNICE WebView filling the home page
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle web loading progress bar at top edge
        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                color = ext.neonBlue,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.TopCenter)
            )
        }

        // Error fallback overlay if WebView fails to load
        if (isPageError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 360.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = ext.neonAmber,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CyberText(
                        text = if (isBn) {
                            "${activePlatform.displayName} পেজটি লোড করা যায়নি। ইন্টারনেট সংযোগ যাচাই করুন।"
                        } else {
                            "Could not load ${activePlatform.displayName}. Please check your internet connection."
                        },
                        isBengali = isBn,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                isPageError = false
                                webViewRef?.reload()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.neonPurple)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "আবার চেষ্টা করুন" else "Retry")
                        }
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activePlatform.url)))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.neonBlue)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "ব্রাউজার" else "Browser")
                        }
                    }
                }
            }
        }

        // Layer 2: Draggable Minimized Floating Bubble (visible when HIDDEN)
        AnimatedVisibility(
            visible = !isPanelExpanded,
            enter = fadeIn() + scaleIn(spring()),
            exit = fadeOut() + scaleOut(spring()),
            modifier = Modifier
                .offset { IntOffset(bubbleOffsetX.roundToInt(), bubbleOffsetY.roundToInt()) }
        ) {
            FloatingMiniBubble(
                state = state,
                palette = dragonPalette,
                isBn = isBn,
                onOpen = { isPanelExpanded = true },
                onDrag = { dx, dy ->
                    bubbleOffsetX = (bubbleOffsetX + dx)
                        .coerceIn(edgePadPx, (maxWpx - bubbleWidthPx - edgePadPx).coerceAtLeast(edgePadPx))
                    bubbleOffsetY = (bubbleOffsetY + dy)
                        .coerceIn(edgePadPx, (maxHpx - bubbleHeightPx - edgePadPx).coerceAtLeast(edgePadPx))
                }
            )
        }

        // Layer 3: Expanded Floating Dragon Panel (LOCKED card until registered, full All-in-One bot once unlocked)
        AnimatedVisibility(
            visible = isPanelExpanded,
            enter = fadeIn() + scaleIn(initialScale = 0.92f, animationSpec = spring()),
            exit = fadeOut() + scaleOut(targetScale = 0.92f, animationSpec = spring()),
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = if (state.isRegistered || forceShowAdminOverlay) Alignment.BottomCenter else Alignment.Center
            ) {
                if (!state.isRegistered && !forceShowAdminOverlay) {
                    RegisterFirstDragonCard(
                        palette = dragonPalette,
                        isBengali = isBn,
                        onCompleteRegistration = onCompleteRegistration,
                        onClose = {
                            isPanelExpanded = false
                            forceShowAdminOverlay = false
                        }
                    )
                } else {
                    FloatingAllInOnePanel(
                        state = state,
                        activePlatform = activePlatform,
                        userEmail = userEmail,
                        onHidePanel = {
                            isPanelExpanded = false
                            forceShowAdminOverlay = false
                        },
                        onReloadWeb = {
                            isPageError = false
                            webViewRef?.reload()
                        },
                        onOpenExternal = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetWebUrl)))
                            }
                        },
                        onStartAutoBet = onStartAutoBet,
                        onPauseAutoBet = onPauseAutoBet,
                        onResumeAutoBet = onResumeAutoBet,
                        onStopAutoBet = onStopAutoBet,
                        onSimulateSingleRound = onSimulateSingleRound,
                        onAskGeminiAnalysis = onAskGeminiAnalysis,
                        onSendChatMessage = onSendChatMessage,
                        onClearChat = onClearChat,
                        onSaveStepConfig = onSaveStepConfig,
                        onSelectPlatform = { code ->
                            onSelectPlatform(code)
                            val fallbackUrl = if (code == "HGNICE") PlatformInfo.HGNICE.url else PlatformInfo.DKWIN.url
                            onSetActiveWebsiteUrl(fallbackUrl)
                        },
                        onToggleTheme = onToggleTheme,
                        onToggleSound = onToggleSound,
                        onToggleVoice = onToggleVoice,
                        onSelectLanguage = onSelectLanguage,
                        onResetSimulation = onResetSimulation,
                        onLockApp = onLockApp,
                        onOptionalGoogleSignIn = onOptionalGoogleSignIn,
                        onSignOut = onSignOut,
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
                        onPreviewDragonDesign = onPreviewDragonDesign,
                        adminTriggerCount = adminTriggerCount,
                        onActivePageChanged = onActivePageChanged
                    )
                }
            }
        }

        // Layer 4: Separate Movable Floating AI Bot Widget (always accessible, remembers position)
        MovableFloatingAiBot(
            state = state,
            palette = dragonPalette,
            isExpanded = isAiBotExpanded,
            isVisible = state.botWidgetVisible,
            onToggleExpand = {
                isAiBotExpanded = !isAiBotExpanded
                botOffsetX = botOffsetX.coerceIn(edgePadPx, (maxWpx - aiWidgetEstW - edgePadPx).coerceAtLeast(edgePadPx))
                botOffsetY = botOffsetY.coerceIn(edgePadPx, (maxHpx - aiWidgetEstH - edgePadPx).coerceAtLeast(edgePadPx))
            },
            onClose = {
                isAiBotExpanded = false
                onSetBotWidgetVisible(false)
            },
            onReopen = { onSetBotWidgetVisible(true) },
            onDragDelta = { dx, dy ->
                botOffsetX = (botOffsetX + dx).coerceIn(edgePadPx, (maxWpx - aiWidgetEstW - edgePadPx).coerceAtLeast(edgePadPx))
                botOffsetY = (botOffsetY + dy).coerceIn(edgePadPx, (maxHpx - aiWidgetEstH - edgePadPx).coerceAtLeast(edgePadPx))
            },
            onDragEnd = {
                val denomX = (maxWpx - aiWidgetEstW).coerceAtLeast(1f)
                val denomY = (maxHpx - aiWidgetEstH).coerceAtLeast(1f)
                onSaveBotWidgetPosition((botOffsetX / denomX).coerceIn(0f, 1f), (botOffsetY / denomY).coerceIn(0f, 1f))
            },
            onSendMessage = onSendChatMessage,
            onToggleVoice = { onToggleVoice(!state.voiceEnabled) },
            onSpeakNow = onSpeakNow,
            modifier = if (state.botWidgetVisible) {
                Modifier.offset { IntOffset(botOffsetX.roundToInt(), botOffsetY.roundToInt()) }
            } else {
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(bottom = 120.dp)
            }
        )

        // Layer 4B: Independent Floating Button #1 — SIGNAL BOT (always visible, draggable, persisted)
        FloatingSignalBot(
            state = state,
            palette = dragonPalette,
            isExpanded = state.signalBotExpanded,
            isVisible = state.signalBotVisible,
            isBn = isBn,
            onToggleExpand = {
                val next = !state.signalBotExpanded
                onSetSignalBotExpanded(next)
                val targetW = with(density) { (if (next) 280.dp else 155.dp).toPx() }
                val targetH = with(density) { (if (next) 230.dp else 54.dp).toPx() }
                signalBotOffsetX = signalBotOffsetX.coerceIn(edgePadPx, (maxWpx - targetW - edgePadPx).coerceAtLeast(edgePadPx))
                signalBotOffsetY = signalBotOffsetY.coerceIn(edgePadPx, (maxHpx - targetH - edgePadPx).coerceAtLeast(edgePadPx))
            },
            onClose = {
                onSetSignalBotExpanded(false)
                onSetSignalBotVisible(false)
            },
            onReopen = { onSetSignalBotVisible(true) },
            onRefresh = {
                if (state.resolvedActiveSystem == "SYSTEM_2") onRefreshExternalNow()
                else onManualSyncNow()
            },
            onDragDelta = { dx, dy ->
                signalBotOffsetX = (signalBotOffsetX + dx).coerceIn(edgePadPx, (maxWpx - signalBotEstW - edgePadPx).coerceAtLeast(edgePadPx))
                signalBotOffsetY = (signalBotOffsetY + dy).coerceIn(edgePadPx, (maxHpx - signalBotEstH - edgePadPx).coerceAtLeast(edgePadPx))
            },
            onDragEnd = {
                val denomX = (maxWpx - signalBotEstW).coerceAtLeast(1f)
                val denomY = (maxHpx - signalBotEstH).coerceAtLeast(1f)
                onSaveSignalBotPosition((signalBotOffsetX / denomX).coerceIn(0f, 1f), (signalBotOffsetY / denomY).coerceIn(0f, 1f))
            },
            modifier = if (state.signalBotVisible) {
                Modifier.offset { IntOffset(signalBotOffsetX.roundToInt(), signalBotOffsetY.roundToInt()) }
            } else {
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(bottom = 120.dp)
            }
        )

        // Layer 4C: Independent Floating Button #2 — AUTO BOT (always visible, draggable, persisted)
        FloatingAutoBot(
            state = state,
            palette = dragonPalette,
            isExpanded = state.autoBotExpanded,
            isVisible = state.autoBotVisible,
            isBn = isBn,
            onToggleExpand = {
                val next = !state.autoBotExpanded
                onSetAutoBotExpanded(next)
                val targetW = with(density) { (if (next) 285.dp else 155.dp).toPx() }
                val targetH = with(density) { (if (next) 310.dp else 54.dp).toPx() }
                autoBotOffsetX = autoBotOffsetX.coerceIn(edgePadPx, (maxWpx - targetW - edgePadPx).coerceAtLeast(edgePadPx))
                autoBotOffsetY = autoBotOffsetY.coerceIn(edgePadPx, (maxHpx - targetH - edgePadPx).coerceAtLeast(edgePadPx))
            },
            onClose = {
                onSetAutoBotExpanded(false)
                onSetAutoBotVisible(false)
            },
            onReopen = { onSetAutoBotVisible(true) },
            onStartBot = onStartAutoBet,
            onPauseBot = onPauseAutoBet,
            onResumeBot = onResumeAutoBet,
            onStopBot = onStopAutoBet,
            onDragDelta = { dx, dy ->
                autoBotOffsetX = (autoBotOffsetX + dx).coerceIn(edgePadPx, (maxWpx - autoBotEstW - edgePadPx).coerceAtLeast(edgePadPx))
                autoBotOffsetY = (autoBotOffsetY + dy).coerceIn(edgePadPx, (maxHpx - autoBotEstH - edgePadPx).coerceAtLeast(edgePadPx))
            },
            onDragEnd = {
                val denomX = (maxWpx - autoBotEstW).coerceAtLeast(1f)
                val denomY = (maxHpx - autoBotEstH).coerceAtLeast(1f)
                onSaveAutoBotPosition((autoBotOffsetX / denomX).coerceIn(0f, 1f), (autoBotOffsetY / denomY).coerceIn(0f, 1f))
            },
            modifier = if (state.autoBotVisible) {
                Modifier.offset { IntOffset(autoBotOffsetX.roundToInt(), autoBotOffsetY.roundToInt()) }
            } else {
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(bottom = 48.dp)
            }
        )

        // Layer 4D: System 2 External Signal Floating Widget on Home Screen
        FloatingExternalSignalWidget(
            state = state,
            palette = dragonPalette,
            isVisible = state.externalWidgetVisible,
            onRefresh = onRefreshExternalNow,
            onClose = { onSetExternalWidgetVisible(false) },
            onReopen = { onSetExternalWidgetVisible(true) },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 8.dp, start = if (state.externalWidgetVisible) 10.dp else 0.dp)
        )

        // Layer 5: Top-right '*' quick-access button to open the Admin Panel anytime
        Surface(
            onClick = {
                adminTriggerCount += 1
                forceShowAdminOverlay = true
                isPanelExpanded = true
            },
            shape = CircleShape,
            color = dragonPalette.coreBg.copy(alpha = 0.9f),
            border = BorderStroke(1.5.dp, dragonPalette.primaryGlow.copy(alpha = 0.85f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 10.dp)
                .size(48.dp)
                .shadow(12.dp, CircleShape, ambientColor = dragonPalette.primaryGlow, spotColor = dragonPalette.secondaryGlow)
                .semantics { contentDescription = "Open Admin Panel" }
                .testTag("top_right_admin_star_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "*",
                    fontFamily = MonoFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = dragonPalette.primaryGlow
                )
            }
        }
    }
}

@Composable
private fun FloatingMiniBubble(
    state: WingoUiState,
    palette: DragonPalette,
    isBn: Boolean,
    onOpen: () -> Unit,
    onDrag: (Float, Float) -> Unit
) {
    val ext = WingoTheme.colors
    val isBig = state.prediction.signal == "BIG"
    val sigColor = if (isBig) ext.bigColor else ext.smallColor

    Surface(
        shape = RoundedCornerShape(50),
        color = palette.coreBg,
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(listOf(palette.primaryGlow, sigColor, palette.secondaryGlow))
        ),
        modifier = Modifier
            .height(54.dp)
            .shadow(16.dp, RoundedCornerShape(50), ambientColor = palette.primaryGlow, spotColor = palette.secondaryGlow)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            }
            .testTag("floating_bot_open_bubble")
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CustomPanelLogo(
                logoStyle = state.logoStyle,
                palette = palette,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulsingStatusDot(
                        color = if (!state.isRegistered) palette.fireAccent else if (state.botStatus == BotStatus.RUNNING) ext.neonGreen else sigColor,
                        isActive = true,
                        size = 7.dp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (!state.isRegistered) {
                            "LOCKED"
                        } else {
                            "${state.prediction.signal} ${state.prediction.confidence}%"
                        },
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!state.isRegistered) palette.fireAccent else sigColor
                    )
                }
                val remLabel = state.actualRemainingSeconds?.let { "${it}s" } ?: "—"
                Text(
                    text = if (isBn) "খুলুন • $remLabel" else "OPEN • $remLabel",
                    fontFamily = if (isBn) BengaliFontFamily else MonoFontFamily,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}
