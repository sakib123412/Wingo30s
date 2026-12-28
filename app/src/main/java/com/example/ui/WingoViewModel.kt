package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminConfigDoc
import com.example.data.AiSignalRepository
import com.example.data.AuthorizedFeedSignal
import com.example.data.AuthorizedMarketFetchResult
import com.example.data.AuthorizedPeriodDataClient
import com.example.data.ChatMessageDoc
import com.example.data.ExternalFeedFetchResult
import com.example.data.HistoricalPeriodDoc
import com.example.data.LocalPrefsStore
import com.example.data.LocalWingoStore
import com.example.data.ManagedWebsiteDoc
import com.example.data.PlatformInfo
import com.example.data.SignalFeedClient
import com.example.data.SignalFeedDoc
import com.example.data.SignalNotificationHelper
import com.example.data.SimRound
import com.example.data.SoundFeedback
import com.example.data.UserConfig
import com.example.data.VoiceAnnouncer
import com.example.data.WingoRepository
import com.example.domain.AppPage
import com.example.domain.AutoBotPhase
import com.example.domain.AutoBotStateMachine
import com.example.domain.BotStatus
import com.example.domain.HistoricalSignalLog
import com.example.domain.HistorySignalStatus
import com.example.domain.LiveMarketPeriodSyncEngine
import com.example.domain.LivePeriodSnapshot
import com.example.domain.MarketSyncStatus
import com.example.domain.PendingVirtualBet
import com.example.domain.PeriodHistorySignalEngine
import com.example.domain.PeriodHistorySignalResult
import com.example.domain.SignalGateResult
import com.example.domain.SignalPrediction
import com.example.domain.SignalSourceResolver
import com.example.domain.SimulationEngine
import com.example.domain.StepPlanItem
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "WingoViewModel"
private const val ROUND_DURATION_SEC = 30

data class WingoUiState(
    val isLoading: Boolean = true,
    val config: UserConfig = UserConfig(),
    val rounds: List<SimRound> = emptyList(),
    val chatMessages: List<ChatMessageDoc> = emptyList(),
    val stepSequence: List<StepPlanItem> = SimulationEngine.buildStepSequence(UserConfig()),
    val currentRoundId: String = "",
    val secondsRemaining: Int = 0,
    val botStatus: BotStatus = BotStatus.IDLE,
    val prediction: SignalPrediction = SignalPrediction(
        signal = "WAIT",
        confidence = 0,
        reasonBn = "সিগন্যাল যাচাই চলছে...",
        reasonEn = "Verifying active signal source...",
        isGeminiBacked = false,
        originSystem = "SYSTEM_1",
        originLabel = "INITIALIZING",
        isSignalAvailable = false
    ),
    val statusTickerBn: String = "নতুন রাউন্ড বিশ্লেষণ চলছে।",
    val statusTickerEn: String = "Analyzing next simulated round...",
    val isAiAnalyzingSignal: Boolean = false,
    val isChatStreaming: Boolean = false,
    val streamingChatDraft: String = "",
    val lastRoundBanner: SimRound? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isRegistered: Boolean = false,
    val registeredName: String = "",
    val dragonThemeCode: String = "ELECTRIC_BLUE",
    val dragonTitle: String = "WINGO AI AUTO BOT",
    val panelSubtitle: String = "30S DRAGON HACK OVERLAY",
    val logoStyle: String = "DRAGON",
    val accentColorHex: String = "#00D4FF",
    val activeWebsiteUrl: String = PlatformInfo.DKWIN.url,
    val signalSourceMode: String = "SIMULATED_LOCAL",
    val signalSourceLabel: String = "LOCAL SIM",
    val aiAssistantEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val isAiSpeaking: Boolean = false,
    // Legacy floating AI widget
    val botWidgetXFrac: Float = 0.04f,
    val botWidgetYFrac: Float = 0.62f,
    val botWidgetVisible: Boolean = true,
    // Separate floating button 1: SIGNAL BOT
    val signalBotXFrac: Float = 0.03f,
    val signalBotYFrac: Float = 0.14f,
    val signalBotVisible: Boolean = true,
    val signalBotExpanded: Boolean = false,
    // Separate floating button 2: AUTO BOT
    val autoBotXFrac: Float = 0.56f,
    val autoBotYFrac: Float = 0.28f,
    val autoBotVisible: Boolean = true,
    val autoBotExpanded: Boolean = false,
    // Background tracking & duplicate prevention
    val lastProcessedPeriodId: String = "",
    val lastSignalUpdateTime: String = "—",
    val adminConfig: AdminConfigDoc = AdminConfigDoc(),
    val managedWebsites: List<ManagedWebsiteDoc> = LocalPrefsStore.defaultManagedWebsites(),
    val signalFeeds: List<SignalFeedDoc> = emptyList(),
    val adminUsers: List<UserConfig> = emptyList(),
    // Independent Dual Signal Systems
    val system1Enabled: Boolean = true,
    val system1Offset: Int = 20,
    val system2Enabled: Boolean = false,
    val activeSignalPriority: String = "SYSTEM_1",
    val externalDataFormat: String = "AUTO",
    val resolvedActiveSystem: String = "SYSTEM_1", // "SYSTEM_1", "SYSTEM_2", or "NONE"
    val historicalPeriods: List<HistoricalPeriodDoc> = emptyList(),
    val system1Result: PeriodHistorySignalResult = PeriodHistorySignalResult(),
    val system1SignalHistory: List<HistoricalSignalLog> = emptyList(),
    val externalConnectionStatus: String = "DISABLED", // IDLE, CONNECTING, CONNECTED, ERROR, DISABLED
    val externalLastError: String? = null,
    val externalIncomingSignal: AuthorizedFeedSignal? = null,
    val externalSignalHistory: List<AuthorizedFeedSignal> = emptyList(),
    val externalPreviewMessage: String? = null,
    val externalWidgetVisible: Boolean = true,
    // Authorized live market period sync & historical recovery
    val historicalDataSource: String = "AUTHORIZED_API",
    val authorizedApiUrl: String = "",
    val historyAutoRefreshEnabled: Boolean = true,
    val marketSyncStatus: MarketSyncStatus = MarketSyncStatus.NOT_CONFIGURED,
    val livePeriodId: String = "",
    val actualRemainingSeconds: Int? = null,
    val lastSuccessfulSyncTime: String = "—",
    val missingRecordsCount: Int = 20,
    val missedPeriodsCount: Int = 0,
    val syncStatusMessage: String = "Configure an authorized HTTPS Wingo 30S API URL in Admin Panel.",
    val liveSnapshot: LivePeriodSnapshot? = null,
    // Internal page-state detection (never assumes external WebView data access)
    val activePage: AppPage = AppPage.HOME,
    // Real event-driven Auto Bot engine state
    val autoBotPhase: AutoBotPhase = AutoBotPhase.IDLE,
    val pendingVirtualBet: PendingVirtualBet? = null,
    val activeVirtualBetAmount: Double = 0.0,
    val lastSimulationResultSummary: String = "No round executed yet",
    val engineEventLog: List<String> = emptyList(),
    // Background lifecycle honesty
    val isAppInForeground: Boolean = true,
    val backgroundSuspendedNotice: String? = null
)

class WingoViewModel(
    private val userId: String?,
    private val isAdminUser: Boolean,
    private val repository: WingoRepository,
    private val localStore: LocalWingoStore,
    private val aiRepository: AiSignalRepository,
    private val prefsStore: LocalPrefsStore,
    private val soundFeedback: SoundFeedback,
    private val voiceAnnouncer: VoiceAnnouncer,
    private val notificationHelper: SignalNotificationHelper? = null
) : ViewModel() {

    private val isCloudMode: Boolean get() = !userId.isNullOrBlank()
    private val _localState = MutableStateFlow(WingoUiState())
    private var marketSyncJob: Job? = null
    private var reconnectAttempt: Int = 0
    private var lastMarketPollMs: Long = 0L
    private var lastExternalPollMs: Long = 0L
    private var externalReconnectAttempt: Int = 0
    private var isPollingMarket: Boolean = false
    private var isPollingExternal: Boolean = false
    private var lastAnnouncedLivePeriodId: String = ""
    private var backgroundPausedAtTime: String? = null
    private var autoTickLock = false
    private var lastNotifiedPeriodKey = ""
    private var latestConfig: UserConfig = UserConfig(userId = userId ?: "local")
    private var latestRounds: List<SimRound> = emptyList()
    private var latestChat: List<ChatMessageDoc> = emptyList()

    private val configFlow: StateFlow<UserConfig?> = (
        if (isCloudMode) repository.observeUserConfig(userId!!)
        else localStore.configFlow
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.e(TAG, "Config stream error", rootError)
            _localState.update { it.copy(isLoading = false, errorMessage = rootError.message ?: "Failed to sync settings.") }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val roundsFlow: StateFlow<List<SimRound>> = (
        if (isCloudMode) repository.observeRounds(userId!!)
        else localStore.roundsFlow
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.e(TAG, "Rounds stream error", rootError)
            _localState.update { it.copy(errorMessage = rootError.message ?: "Failed to load history.") }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val chatFlow: StateFlow<List<ChatMessageDoc>> = (
        if (isCloudMode) repository.observeChatMessages(userId!!)
        else localStore.chatFlow
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.e(TAG, "Chat stream error", rootError)
            _localState.update { it.copy(errorMessage = rootError.message ?: "Failed to load AI chat.") }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val globalConfigFlow: StateFlow<AdminConfigDoc?> = (
        if (isCloudMode) repository.observeGlobalConfig()
        else flowOf(null)
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Global config stream skipped", firestoreError ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val signalFeedsFlow: StateFlow<List<SignalFeedDoc>> = (
        if (isCloudMode && isAdminUser) repository.observeSignalFeeds()
        else flowOf(emptyList())
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Signal feeds stream skipped", firestoreError ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val cloudWebsitesFlow: StateFlow<List<ManagedWebsiteDoc>> = (
        if (isCloudMode) repository.observeManagedWebsites()
        else flowOf(emptyList())
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Websites stream skipped", firestoreError ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val adminUsersFlow: StateFlow<List<UserConfig>> = (
        if (isCloudMode && isAdminUser) repository.observeAllUsersForAdmin()
        else flowOf(emptyList())
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Admin users stream skipped", firestoreError ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val cloudHistoricalPeriodsFlow: StateFlow<List<HistoricalPeriodDoc>> = (
        if (isCloudMode) repository.observeHistoricalPeriods()
        else flowOf(emptyList())
        )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Historical periods stream skipped", firestoreError ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val adminBundleFlow = combine(
        globalConfigFlow,
        signalFeedsFlow,
        cloudWebsitesFlow,
        adminUsersFlow,
        cloudHistoricalPeriodsFlow
    ) { gCfg, feeds, sites, users, periods ->
        AdminBundle(gCfg, feeds, sites, users, periods)
    }

    val uiState: StateFlow<WingoUiState> = combine(
        _localState,
        configFlow,
        roundsFlow,
        chatFlow,
        adminBundleFlow
    ) { local, cfg, rounds, chat, bundle ->
        val resolvedConfig = cfg ?: latestConfig
        latestConfig = resolvedConfig
        latestRounds = rounds
        latestChat = chat
        val seq = SimulationEngine.buildStepSequence(resolvedConfig)
        val cloudGlobal = bundle.globalConfig
        val activeSites = if (bundle.cloudWebsites.isNotEmpty()) bundle.cloudWebsites else local.managedWebsites
        val activeFeeds = if (bundle.signalFeeds.isNotEmpty()) bundle.signalFeeds else local.signalFeeds
        val activePeriods = if (bundle.cloudHistoricalPeriods.isNotEmpty()) bundle.cloudHistoricalPeriods else local.historicalPeriods
        val s1On = cloudGlobal?.system1Enabled ?: local.system1Enabled
        val s1Offset = (cloudGlobal?.system1Offset?.toInt() ?: local.system1Offset).coerceIn(1, 200)
        val s2On = cloudGlobal?.system2Enabled ?: local.system2Enabled
        val priority = cloudGlobal?.activeSignalPriority?.takeIf {
            it == "SYSTEM_1" || it == "SYSTEM_2"
        } ?: local.activeSignalPriority
        val extFmt = cloudGlobal?.externalDataFormat?.takeIf {
            it in listOf("AUTO", "JSON_OBJECT", "JSON_ARRAY", "PLAIN_TEXT")
        } ?: local.externalDataFormat
        val histSource = cloudGlobal?.historicalDataSource?.takeIf {
            it == "AUTHORIZED_API" || it == "ADMIN_MANUAL"
        } ?: local.historicalDataSource
        val authApiUrl = cloudGlobal?.authorizedApiUrl?.takeIf { it.isNotBlank() } ?: local.authorizedApiUrl
        val histAutoRefresh = cloudGlobal?.historyAutoRefreshEnabled ?: local.historyAutoRefreshEnabled
        val activeSystem = resolveActiveSystem(s1On, s2On, priority)
        val effectivePeriodId = if (histSource == "AUTHORIZED_API") {
            local.livePeriodId.trim()
        } else {
            local.livePeriodId.ifBlank { SimulationEngine.generateRoundId(resolvedConfig.totalBets + 1L) }
        }
        val verifiedHistory = LiveMarketPeriodSyncEngine.mergeAndVerifyHistory(
            existing = activePeriods,
            incoming = emptyList(),
            requiredOffset = s1Offset
        )
        val orderedRecords = PeriodHistorySignalEngine.buildOrderedRecords(verifiedHistory.mergedRecords, emptyList())
        val s1Eval = PeriodHistorySignalEngine.evaluate(
            enabled = s1On,
            offsetRaw = s1Offset,
            currentPeriodId = effectivePeriodId.ifBlank { "UNSYNCED" },
            orderedCompletedHistoryNewestFirst = orderedRecords
        )
        val effectivePrediction = buildEffectivePrediction(
            activeSystem = activeSystem,
            s1Eval = s1Eval,
            extSignal = local.externalIncomingSignal,
            extStatus = local.externalConnectionStatus,
            extError = local.externalLastError,
            roundId = effectivePeriodId,
            histSource = histSource,
            marketSyncStatus = local.marketSyncStatus,
            syncStatusMessage = local.syncStatusMessage
        )
        local.copy(
            config = resolvedConfig,
            rounds = rounds,
            chatMessages = chat,
            stepSequence = seq,
            currentRoundId = effectivePeriodId,
            secondsRemaining = local.actualRemainingSeconds ?: 0,
            adminConfig = cloudGlobal ?: local.adminConfig,
            dragonThemeCode = cloudGlobal?.dragonTheme?.takeIf { it.isNotBlank() } ?: local.dragonThemeCode,
            dragonTitle = cloudGlobal?.dragonTitle?.takeIf { it.isNotBlank() } ?: local.dragonTitle,
            panelSubtitle = cloudGlobal?.panelSubtitle?.takeIf { it.isNotBlank() } ?: local.panelSubtitle,
            logoStyle = cloudGlobal?.logoStyle?.takeIf { it.isNotBlank() } ?: local.logoStyle,
            accentColorHex = cloudGlobal?.accentColorHex?.takeIf { it.isNotBlank() } ?: local.accentColorHex,
            activeWebsiteUrl = cloudGlobal?.activeWebsiteUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }
                ?: local.activeWebsiteUrl,
            signalSourceMode = cloudGlobal?.signalSourceMode?.takeIf { it.isNotBlank() } ?: local.signalSourceMode,
            aiAssistantEnabled = cloudGlobal?.aiAssistantEnabled ?: local.aiAssistantEnabled,
            managedWebsites = activeSites,
            signalFeeds = activeFeeds,
            adminUsers = bundle.adminUsers,
            system1Enabled = s1On,
            system1Offset = s1Offset,
            system2Enabled = s2On,
            activeSignalPriority = priority,
            externalDataFormat = extFmt,
            historicalDataSource = histSource,
            authorizedApiUrl = authApiUrl,
            historyAutoRefreshEnabled = histAutoRefresh,
            resolvedActiveSystem = activeSystem,
            historicalPeriods = verifiedHistory.mergedRecords,
            missingRecordsCount = verifiedHistory.totalMissingCount,
            system1Result = s1Eval,
            prediction = effectivePrediction,
            signalSourceLabel = when (activeSystem) {
                "SYSTEM_1" -> if (histSource == "AUTHORIZED_API" && local.marketSyncStatus != MarketSyncStatus.CONNECTED) {
                    "DATA ERR"
                } else {
                    "SYS-1 (${s1Offset}P HIST)"
                }
                "SYSTEM_2" -> if (local.externalConnectionStatus == "CONNECTED") "SYS-2 (EXT LIVE)" else "SYS-2 (EXT ${local.externalConnectionStatus})"
                else -> "SIGNALS OFF"
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WingoUiState())

    private data class AdminBundle(
        val globalConfig: AdminConfigDoc?,
        val signalFeeds: List<SignalFeedDoc>,
        val cloudWebsites: List<ManagedWebsiteDoc>,
        val adminUsers: List<UserConfig>,
        val cloudHistoricalPeriods: List<HistoricalPeriodDoc>
    )

    private fun resolveActiveSystem(s1: Boolean, s2: Boolean, priority: String): String =
        SignalSourceResolver.resolveActiveSystem(s1, s2, priority)

    private fun currentTimeString(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun buildEffectivePrediction(
        activeSystem: String,
        s1Eval: PeriodHistorySignalResult,
        extSignal: AuthorizedFeedSignal?,
        extStatus: String,
        extError: String?,
        roundId: String,
        histSource: String,
        marketSyncStatus: MarketSyncStatus,
        syncStatusMessage: String
    ): SignalPrediction = when (activeSystem) {
        "SYSTEM_1" -> {
            if (histSource == "AUTHORIZED_API" && marketSyncStatus != MarketSyncStatus.CONNECTED) {
                val errTitle = if (marketSyncStatus == MarketSyncStatus.NOT_CONFIGURED) {
                    "NOT CONFIGURED"
                } else {
                    "DATA CONNECTION ERROR"
                }
                SignalPrediction(
                    signal = "WAIT",
                    confidence = 0,
                    reasonBn = "$errTitle: $syncStatusMessage",
                    reasonEn = "$errTitle: $syncStatusMessage",
                    isGeminiBacked = false,
                    originSystem = "SYSTEM_1",
                    originLabel = "SYSTEM 1 • $errTitle",
                    periodId = roundId,
                    sourcePeriodId = null,
                    isSignalAvailable = false
                )
            } else if (s1Eval.status == HistorySignalStatus.READY && s1Eval.generatedSignal != null) {
                SignalPrediction(
                    signal = s1Eval.generatedSignal,
                    confidence = 100,
                    reasonBn = s1Eval.messageBn,
                    reasonEn = s1Eval.messageEn,
                    isGeminiBacked = false,
                    originSystem = "SYSTEM_1",
                    originLabel = s1Eval.originLabel,
                    periodId = roundId,
                    sourcePeriodId = s1Eval.sourcePeriodId,
                    isSignalAvailable = true
                )
            } else {
                SignalPrediction(
                    signal = "WAIT",
                    confidence = 0,
                    reasonBn = s1Eval.messageBn,
                    reasonEn = s1Eval.messageEn,
                    isGeminiBacked = false,
                    originSystem = "SYSTEM_1",
                    originLabel = "SYSTEM 1 • WAITING",
                    periodId = roundId,
                    sourcePeriodId = null,
                    isSignalAvailable = false
                )
            }
        }
        "SYSTEM_2" -> {
            if (extSignal != null && extStatus == "CONNECTED") {
                SignalPrediction(
                    signal = extSignal.signal,
                    confidence = extSignal.confidence,
                    reasonBn = "সিস্টেম ২ (${extSignal.sourceName}): পিরিয়ড ${extSignal.periodId} • সময় ${extSignal.signalTime} • ফরম্যাট ${extSignal.formatUsed}",
                    reasonEn = "System 2 (${extSignal.sourceName}): Period ${extSignal.periodId} • Time ${extSignal.signalTime} • ${extSignal.formatUsed}",
                    isGeminiBacked = false,
                    originSystem = "SYSTEM_2",
                    originLabel = "SYSTEM 2 • ${extSignal.sourceName.take(14)}",
                    periodId = extSignal.periodId.ifBlank { roundId },
                    sourcePeriodId = null,
                    isSignalAvailable = true
                )
            } else {
                val errNote = extError?.take(120) ?: "এক্সটার্নাল সিগন্যাল সোর্স সংযুক্ত নয়।"
                SignalPrediction(
                    signal = "NO DATA",
                    confidence = 0,
                    reasonBn = "সিস্টেম ২ বন্ধ বা সংযোগ ব্যর্থ: $errNote (কোনো ফেক সিগন্যাল দেখানো হয়নি।)",
                    reasonEn = "System 2 unavailable: $errNote (No fake signal generated.)",
                    isGeminiBacked = false,
                    originSystem = "SYSTEM_2",
                    originLabel = "SYSTEM 2 • $extStatus",
                    periodId = roundId,
                    sourcePeriodId = null,
                    isSignalAvailable = false
                )
            }
        }
        else -> {
            SignalPrediction(
                signal = "OFF",
                confidence = 0,
                reasonBn = "সিস্টেম ১ এবং সিস্টেম ২ উভয়ই বন্ধ। সিগন্যাল জেনারেশন বন্ধ আছে।",
                reasonEn = "Both System 1 and System 2 are OFF. Signal generation is stopped.",
                isGeminiBacked = false,
                originSystem = "NONE",
                originLabel = "SIGNALS STOPPED",
                periodId = roundId,
                sourcePeriodId = null,
                isSignalAvailable = false
            )
        }
    }

    init {
        observeLocalDragonAndRegistration()
        bootstrapUserDocument()
        startMarketSyncLoop()
    }

    private fun observeLocalDragonAndRegistration() {
        viewModelScope.launch {
            prefsStore.isRegisteredFlow.collect { registered ->
                _localState.update { it.copy(isRegistered = registered) }
            }
        }
        viewModelScope.launch {
            prefsStore.registeredNameFlow.collect { name ->
                _localState.update { it.copy(registeredName = name) }
            }
        }
        viewModelScope.launch {
            prefsStore.dragonThemeFlow.collect { themeCode ->
                _localState.update { it.copy(dragonThemeCode = themeCode) }
            }
        }
        viewModelScope.launch {
            prefsStore.dragonTitleFlow.collect { title ->
                _localState.update { it.copy(dragonTitle = title) }
            }
        }
        viewModelScope.launch {
            prefsStore.panelSubtitleFlow.collect { subtitle ->
                _localState.update { it.copy(panelSubtitle = subtitle) }
            }
        }
        viewModelScope.launch {
            prefsStore.logoStyleFlow.collect { logo ->
                _localState.update { it.copy(logoStyle = logo) }
            }
        }
        viewModelScope.launch {
            prefsStore.accentColorHexFlow.collect { hex ->
                _localState.update { it.copy(accentColorHex = hex) }
            }
        }
        viewModelScope.launch {
            prefsStore.activeWebsiteUrlFlow.collect { url ->
                _localState.update { it.copy(activeWebsiteUrl = url) }
            }
        }
        viewModelScope.launch {
            prefsStore.signalSourceModeFlow.collect { mode ->
                _localState.update {
                    it.copy(
                        signalSourceMode = mode,
                        signalSourceLabel = when (mode) {
                            "AUTHORIZED_FEED" -> "AUTHORIZED FEED"
                            "GEMINI_AI" -> "GEMINI AI"
                            else -> "LOCAL SIM"
                        }
                    )
                }
            }
        }
        viewModelScope.launch {
            prefsStore.aiAssistantEnabledFlow.collect { enabled ->
                _localState.update { it.copy(aiAssistantEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefsStore.managedWebsitesFlow.collect { sites ->
                _localState.update { it.copy(managedWebsites = sites) }
            }
        }
        viewModelScope.launch {
            prefsStore.noticeBannerBnFlow.collect { notice ->
                _localState.update { it.copy(adminConfig = it.adminConfig.copy(noticeBannerBn = notice)) }
            }
        }
        viewModelScope.launch {
            prefsStore.botWidgetXFracFlow.collect { x ->
                _localState.update { it.copy(botWidgetXFrac = x) }
            }
        }
        viewModelScope.launch {
            prefsStore.botWidgetYFracFlow.collect { y ->
                _localState.update { it.copy(botWidgetYFrac = y) }
            }
        }
        viewModelScope.launch {
            prefsStore.botWidgetVisibleFlow.collect { visible ->
                _localState.update { it.copy(botWidgetVisible = visible) }
            }
        }
        viewModelScope.launch {
            prefsStore.voiceEnabledFlow.collect { enabled ->
                _localState.update { it.copy(voiceEnabled = enabled) }
                if (!enabled) voiceAnnouncer.stop()
            }
        }
        viewModelScope.launch {
            voiceAnnouncer.isSpeaking.collect { speaking ->
                _localState.update { it.copy(isAiSpeaking = speaking) }
            }
        }
        viewModelScope.launch {
            prefsStore.system1EnabledFlow.collect { enabled ->
                _localState.update { it.copy(system1Enabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefsStore.system1OffsetFlow.collect { offset ->
                _localState.update { it.copy(system1Offset = offset) }
            }
        }
        viewModelScope.launch {
            prefsStore.system2EnabledFlow.collect { enabled ->
                _localState.update {
                    it.copy(
                        system2Enabled = enabled,
                        externalConnectionStatus = if (!enabled) "DISABLED" else if (it.externalConnectionStatus == "DISABLED") "IDLE" else it.externalConnectionStatus
                    )
                }
                if (enabled) refreshExternalSignalNow()
            }
        }
        viewModelScope.launch {
            prefsStore.activeSignalPriorityFlow.collect { priority ->
                _localState.update { it.copy(activeSignalPriority = priority) }
            }
        }
        viewModelScope.launch {
            prefsStore.externalDataFormatFlow.collect { fmt ->
                _localState.update { it.copy(externalDataFormat = fmt) }
            }
        }
        viewModelScope.launch {
            prefsStore.localSignalFeedsFlow.collect { feeds ->
                _localState.update { it.copy(signalFeeds = feeds) }
            }
        }
        viewModelScope.launch {
            prefsStore.localHistoricalPeriodsFlow.collect { periods ->
                _localState.update { it.copy(historicalPeriods = periods) }
            }
        }
        viewModelScope.launch {
            prefsStore.notificationsEnabledFlow.collect { enabled ->
                _localState.update { it.copy(notificationsEnabled = enabled) }
            }
        }
        // Independent SIGNAL BOT floating button persistence
        viewModelScope.launch {
            prefsStore.signalBotXFracFlow.collect { x ->
                _localState.update { it.copy(signalBotXFrac = x) }
            }
        }
        viewModelScope.launch {
            prefsStore.signalBotYFracFlow.collect { y ->
                _localState.update { it.copy(signalBotYFrac = y) }
            }
        }
        viewModelScope.launch {
            prefsStore.signalBotVisibleFlow.collect { visible ->
                _localState.update { it.copy(signalBotVisible = visible) }
            }
        }
        viewModelScope.launch {
            prefsStore.signalBotExpandedFlow.collect { expanded ->
                _localState.update { it.copy(signalBotExpanded = expanded) }
            }
        }
        // Independent AUTO BOT floating button persistence
        viewModelScope.launch {
            prefsStore.autoBotXFracFlow.collect { x ->
                _localState.update { it.copy(autoBotXFrac = x) }
            }
        }
        viewModelScope.launch {
            prefsStore.autoBotYFracFlow.collect { y ->
                _localState.update { it.copy(autoBotYFrac = y) }
            }
        }
        viewModelScope.launch {
            prefsStore.autoBotVisibleFlow.collect { visible ->
                _localState.update { it.copy(autoBotVisible = visible) }
            }
        }
        viewModelScope.launch {
            prefsStore.autoBotExpandedFlow.collect { expanded ->
                _localState.update { it.copy(autoBotExpanded = expanded) }
            }
        }
        // Restore authorized live period sync preferences
        viewModelScope.launch {
            prefsStore.historicalDataSourceFlow.collect { src ->
                _localState.update { it.copy(historicalDataSource = src) }
            }
        }
        viewModelScope.launch {
            prefsStore.authorizedApiUrlFlow.collect { url ->
                _localState.update { state ->
                    val nextStatus = when {
                        state.historicalDataSource == "ADMIN_MANUAL" -> MarketSyncStatus.NOT_CONFIGURED
                        !url.startsWith("https://", ignoreCase = true) -> MarketSyncStatus.NOT_CONFIGURED
                        state.marketSyncStatus == MarketSyncStatus.NOT_CONFIGURED -> MarketSyncStatus.CONNECTING
                        else -> state.marketSyncStatus
                    }
                    state.copy(authorizedApiUrl = url, marketSyncStatus = nextStatus)
                }
            }
        }
        viewModelScope.launch {
            prefsStore.historyAutoRefreshEnabledFlow.collect { enabled ->
                _localState.update { it.copy(historyAutoRefreshEnabled = enabled) }
            }
        }
        // Restore last processed period, last update time, bot status, and UNVERIFIED cached snapshot
        viewModelScope.launch {
            val lastProcessed = prefsStore.lastProcessedPeriodIdFlow.first()
            val lastUpdate = prefsStore.lastSignalUpdateTimeFlow.first()
            val savedStatusName = prefsStore.savedBotStatusFlow.first()
            val restoredStatus = runCatching { BotStatus.valueOf(savedStatusName) }.getOrDefault(BotStatus.IDLE)
            val cachedPid = prefsStore.lastKnownLivePeriodIdFlow.first()
            val cachedEndMs = prefsStore.lastKnownEndTimeMsFlow.first()
            val cachedOffsetMs = prefsStore.lastKnownServerOffsetMsFlow.first()
            val cachedSyncTime = prefsStore.lastSuccessfulSyncTimeFlow.first()
            val restoredSnapshot = LiveMarketPeriodSyncEngine.restoreCachedSnapshot(
                periodId = cachedPid,
                endTimeMs = cachedEndMs,
                serverClockOffsetMs = cachedOffsetMs,
                lastSyncTime = cachedSyncTime
            )
            _localState.update {
                it.copy(
                    lastProcessedPeriodId = lastProcessed,
                    lastSignalUpdateTime = lastUpdate,
                    lastSuccessfulSyncTime = cachedSyncTime,
                    livePeriodId = restoredSnapshot?.periodId ?: it.livePeriodId,
                    liveSnapshot = restoredSnapshot,
                    actualRemainingSeconds = null, // Never show unverified timer as live countdown
                    botStatus = if (restoredStatus == BotStatus.RUNNING) BotStatus.PAUSED else restoredStatus
                )
            }
        }
    }

    private fun speakAi(bnText: String, enText: String, flush: Boolean = true) {
        val current = _localState.value
        if (!current.voiceEnabled || !current.aiAssistantEnabled) return
        val lang = latestConfig.language
        val msg = if (lang == "en") enText else bnText
        voiceAnnouncer.speak(text = msg, enabled = true, language = lang, flush = flush)
    }

    private fun bootstrapUserDocument() {
        viewModelScope.launch {
            val lang = prefsStore.languageFlow.first()
            val dark = prefsStore.darkThemeFlow.first()
            val sound = prefsStore.soundEnabledFlow.first()
            val res = if (isCloudMode) {
                repository.ensureUserConfigExists(
                    defaultLanguage = lang,
                    defaultDarkTheme = dark,
                    defaultSoundEnabled = sound
                )
            } else {
                localStore.ensureConfigExists(
                    defaultLanguage = lang,
                    defaultDarkTheme = dark,
                    defaultSoundEnabled = sound
                )
            }
            res.onSuccess { cfg ->
                latestConfig = cfg
                prefsStore.setLanguage(cfg.language)
                prefsStore.setDarkTheme(cfg.darkTheme)
                prefsStore.setSoundEnabled(cfg.soundEnabled)
                _localState.update {
                    it.copy(
                        isLoading = false,
                        statusTickerBn = "ইঞ্জিন প্রস্তুত — সিগন্যাল সোর্স যাচাইয়ের অপেক্ষায়।",
                        statusTickerEn = "Engine initialized — waiting for verified signal source.",
                        engineEventLog = AutoBotStateMachine.appendEvent(
                            it.engineEventLog,
                            currentTimeString(),
                            "INIT: Profile loaded (Bal ${SimulationEngine.formatBdt(cfg.virtualBalance)}, Step ${cfg.currentStep}/${cfg.maxSteps})"
                        )
                    )
                }
            }.onFailure { err ->
                _localState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Failed to initialize user profile."
                    )
                }
            }
        }
    }

    /**
     * Synchronizes period ID, actual remaining time, and completed historical records strictly
     * against the admin-configured authorized live HTTPS API URL.
     *
     * NEVER runs an independent 30-second countdown or wraps 0 -> 30 locally.
     * When live period information is unavailable or stale, processing is paused and
     * DATA CONNECTION ERROR is surfaced clearly.
     */
    private fun startMarketSyncLoop() {
        marketSyncJob?.cancel()
        marketSyncJob = viewModelScope.launch {
            while (isActive) {
                val nowMs = System.currentTimeMillis()
                val state = uiState.value
                val histSource = state.historicalDataSource
                val apiUrl = state.authorizedApiUrl.trim()
                val autoRefresh = state.historyAutoRefreshEnabled

                if (histSource == "ADMIN_MANUAL") {
                    _localState.update {
                        it.copy(
                            marketSyncStatus = MarketSyncStatus.NOT_CONFIGURED,
                            actualRemainingSeconds = null,
                            secondsRemaining = 0,
                            syncStatusMessage = "Manual history mode active — no live period feed connected."
                        )
                    }
                    delay(2000L)
                    continue
                }

                if (!apiUrl.startsWith("https://", ignoreCase = true)) {
                    _localState.update {
                        it.copy(
                            marketSyncStatus = MarketSyncStatus.NOT_CONFIGURED,
                            actualRemainingSeconds = null,
                            secondsRemaining = 0,
                            botStatus = if (it.botStatus == BotStatus.RUNNING) BotStatus.PAUSED else it.botStatus,
                            syncStatusMessage = "No authorized HTTPS Wingo 30S API URL configured."
                        )
                    }
                    delay(2000L)
                    continue
                }

                // Recompute actual remaining time strictly from verified snapshot + server clock offset
                val snap = _localState.value.liveSnapshot
                val stale = LiveMarketPeriodSyncEngine.isDataStale(snap, nowMs)
                val computedRem = if (!stale) {
                    LiveMarketPeriodSyncEngine.computeActualRemainingSeconds(snap, nowMs)
                } else null

                if (snap != null && snap.isVerifiedLive && stale) {
                    _localState.update {
                        it.copy(
                            marketSyncStatus = MarketSyncStatus.DATA_CONNECTION_ERROR,
                            actualRemainingSeconds = null,
                            secondsRemaining = 0,
                            botStatus = if (it.botStatus == BotStatus.RUNNING) BotStatus.PAUSED else it.botStatus,
                            statusTickerBn = "DATA CONNECTION ERROR: লাইভ পিরিয়ড ডেটা পুরনো হয়ে গেছে।",
                            statusTickerEn = "DATA CONNECTION ERROR: Live period feed is stale.",
                            syncStatusMessage = "DATA CONNECTION ERROR: Live feed stale (>18s without server update)."
                        )
                    }
                } else if (computedRem != null) {
                    _localState.update {
                        it.copy(
                            actualRemainingSeconds = computedRem,
                            secondsRemaining = computedRem
                        )
                    }
                }

                if (autoRefresh) {
                    val activeSys = state.resolvedActiveSystem
                    if (activeSys == "SYSTEM_2" && state.system2Enabled && state.signalFeeds.any { it.enabled }) {
                        val extIntervalMs = if (externalReconnectAttempt > 0) {
                            LiveMarketPeriodSyncEngine.nextReconnectDelayMs(externalReconnectAttempt)
                        } else 5_000L
                        if (lastExternalPollMs == 0L || (nowMs - lastExternalPollMs) >= extIntervalMs) {
                            pollExternalSignalOnce(silent = true)
                        }
                    }
                    val minIntervalMs = when {
                        reconnectAttempt > 0 -> LiveMarketPeriodSyncEngine.nextReconnectDelayMs(reconnectAttempt)
                        computedRem == 0 -> 2_000L
                        else -> 4_000L
                    }
                    if (lastMarketPollMs == 0L || (nowMs - lastMarketPollMs) >= minIntervalMs) {
                        pollAuthorizedMarketOnce(apiUrl = apiUrl, forceManual = false)
                    }
                }

                // Event-driven Auto Bot cycle check (never executes on a blind timer!)
                if (_localState.value.botStatus == BotStatus.RUNNING && _localState.value.isAppInForeground && !autoTickLock) {
                    evaluateAndRunAutoBotStep()
                }

                delay(1000L)
            }
        }
    }

    private suspend fun pollExternalSignalOnce(silent: Boolean) {
        if (isPollingExternal) return
        val feeds = uiState.value.signalFeeds
        val fmt = uiState.value.externalDataFormat
        if (feeds.none { it.enabled }) return
        isPollingExternal = true
        lastExternalPollMs = System.currentTimeMillis()
        try {
            if (!silent) {
                _localState.update { it.copy(externalConnectionStatus = "CONNECTING", externalLastError = null) }
            }
            when (val res = SignalFeedClient.fetchFromFirstEnabledFeed(feeds, fmt)) {
                is ExternalFeedFetchResult.Success -> {
                    externalReconnectAttempt = 0
                    val incoming = res.signal
                    val stamp = currentTimeString()
                    val isNewExtPeriod = incoming.periodId.isNotBlank() &&
                        incoming.periodId != _localState.value.externalIncomingSignal?.periodId
                    val updatedHist = (listOf(incoming) + _localState.value.externalSignalHistory).take(30)
                    _localState.update {
                        it.copy(
                            externalConnectionStatus = "CONNECTED",
                            externalLastError = null,
                            externalIncomingSignal = incoming,
                            externalSignalHistory = updatedHist,
                            lastSignalUpdateTime = stamp,
                            externalPreviewMessage = "HTTP ${res.httpCode} • ${incoming.signal} • Period: ${incoming.periodId} • ${incoming.formatUsed}",
                            engineEventLog = if (isNewExtPeriod) {
                                AutoBotStateMachine.appendEvent(
                                    it.engineEventLog,
                                    stamp,
                                    "SYS-B SIGNAL: ${incoming.signal} for period ${incoming.periodId} (${incoming.sourceName})"
                                )
                            } else it.engineEventLog
                        )
                    }
                    if (isNewExtPeriod && _localState.value.botStatus == BotStatus.RUNNING && _localState.value.isAppInForeground && !autoTickLock) {
                        evaluateAndRunAutoBotStep()
                    }
                }
                is ExternalFeedFetchResult.Failure -> {
                    externalReconnectAttempt = (externalReconnectAttempt + 1).coerceAtMost(5)
                    val stamp = currentTimeString()
                    _localState.update {
                        it.copy(
                            externalConnectionStatus = "ERROR",
                            externalLastError = res.errorMessage,
                            lastSignalUpdateTime = stamp,
                            externalPreviewMessage = "ERROR: ${res.errorMessage}",
                            autoBotPhase = if (it.botStatus == BotStatus.RUNNING && it.resolvedActiveSystem == "SYSTEM_2") {
                                AutoBotPhase.ERROR_UNAVAILABLE
                            } else it.autoBotPhase,
                            engineEventLog = AutoBotStateMachine.appendEvent(
                                it.engineEventLog,
                                stamp,
                                "SYS-B ERROR: ${res.errorMessage.take(64)}"
                            )
                        )
                    }
                }
            }
        } finally {
            isPollingExternal = false
        }
    }

    private suspend fun pollAuthorizedMarketOnce(apiUrl: String, forceManual: Boolean) {
        if (isPollingMarket) return
        val cleanUrl = apiUrl.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            _localState.update {
                it.copy(
                    marketSyncStatus = MarketSyncStatus.NOT_CONFIGURED,
                    actualRemainingSeconds = null,
                    syncStatusMessage = "Authorized API URL must start with https://",
                    infoMessage = if (forceManual) "Authorized API URL must start with https://" else it.infoMessage
                )
            }
            return
        }

        isPollingMarket = true
        lastMarketPollMs = System.currentTimeMillis()
        try {
            _localState.update {
                it.copy(
                    marketSyncStatus = if (reconnectAttempt > 0) MarketSyncStatus.RECONNECTING else MarketSyncStatus.CONNECTING
                )
            }
            when (val res = AuthorizedPeriodDataClient.fetchLiveAndHistory(cleanUrl, sourceName = "Authorized API")) {
                is AuthorizedMarketFetchResult.Success -> {
                    val nowMs = System.currentTimeMillis()
                    val stamp = currentTimeString()
                    reconnectAttempt = 0
                    val currentHistory = _localState.value.historicalPeriods
                    val offset = _localState.value.system1Offset
                    val mergeResult = LiveMarketPeriodSyncEngine.mergeAndVerifyHistory(
                        existing = currentHistory,
                        incoming = res.payload.historicalRecords,
                        requiredOffset = offset
                    )
                    if (mergeResult.addedCount > 0 || mergeResult.mergedRecords.size != currentHistory.size) {
                        prefsStore.saveLocalHistoricalPeriods(mergeResult.mergedRecords)
                    }

                    val live = res.payload.livePeriod
                    if (live != null) {
                        val prevPid = _localState.value.livePeriodId
                        val isNew = LiveMarketPeriodSyncEngine.isNewPeriod(prevPid, live.periodId)
                        val missed = LiveMarketPeriodSyncEngine.detectMissedPeriodCount(prevPid, live.periodId)
                        val rem = LiveMarketPeriodSyncEngine.computeActualRemainingSeconds(live, nowMs)
                        prefsStore.saveCachedLivePeriodSnapshot(
                            periodId = live.periodId,
                            endTimeMs = live.endTimeMs ?: 0L,
                            serverClockOffsetMs = live.serverClockOffsetMs,
                            lastSyncTime = stamp,
                            lastSyncEpochMs = nowMs
                        )
                        val totalMissed = _localState.value.missedPeriodsCount + missed
                        val statusMsg = buildString {
                            append("Synced • ${mergeResult.mergedRecords.size} records")
                            if (mergeResult.totalMissingCount > 0) {
                                append(" (${mergeResult.totalMissingCount} missing)")
                            }
                            if (mergeResult.addedCount > 0) {
                                append(" • +${mergeResult.addedCount} recovered")
                            }
                            if (missed > 0) {
                                append(" • Missed $missed period(s)")
                            }
                        }
                        _localState.update {
                            it.copy(
                                marketSyncStatus = MarketSyncStatus.CONNECTED,
                                liveSnapshot = live,
                                livePeriodId = live.periodId,
                                currentRoundId = live.periodId,
                                actualRemainingSeconds = rem,
                                secondsRemaining = rem ?: 0,
                                lastSuccessfulSyncTime = stamp,
                                lastSignalUpdateTime = stamp,
                                historicalPeriods = mergeResult.mergedRecords,
                                missingRecordsCount = mergeResult.totalMissingCount,
                                missedPeriodsCount = totalMissed,
                                syncStatusMessage = statusMsg,
                                statusTickerBn = if (isNew) {
                                    "নতুন লাইভ পিরিয়ড: ${live.periodId}"
                                } else it.statusTickerBn,
                                statusTickerEn = if (isNew) {
                                    "New live period: ${live.periodId}"
                                } else it.statusTickerEn,
                                infoMessage = if (forceManual) statusMsg else it.infoMessage
                            )
                        }
                        if (isNew && live.periodId != lastAnnouncedLivePeriodId) {
                            lastAnnouncedLivePeriodId = live.periodId
                            val snapNow = uiState.value
                            if (snapNow.botStatus == BotStatus.RUNNING && !autoTickLock) {
                                if (SignalSourceResolver.shouldProcessPeriod(live.periodId, snapNow.lastProcessedPeriodId)) {
                                    executeRoundInternal(mode = "AUTO")
                                }
                            } else {
                                refreshActiveSignalNow(silent = true)
                            }
                        }
                    } else {
                        val msg = "DATA CONNECTION ERROR: API returned ${mergeResult.mergedRecords.size} records but no live period ID / remaining time."
                        _localState.update {
                            it.copy(
                                marketSyncStatus = MarketSyncStatus.DATA_CONNECTION_ERROR,
                                actualRemainingSeconds = null,
                                secondsRemaining = 0,
                                lastSuccessfulSyncTime = stamp,
                                historicalPeriods = mergeResult.mergedRecords,
                                missingRecordsCount = mergeResult.totalMissingCount,
                                botStatus = if (it.botStatus == BotStatus.RUNNING) BotStatus.PAUSED else it.botStatus,
                                syncStatusMessage = msg,
                                statusTickerBn = msg,
                                statusTickerEn = msg,
                                infoMessage = if (forceManual) msg else it.infoMessage
                            )
                        }
                    }
                }
                is AuthorizedMarketFetchResult.Failure -> {
                    reconnectAttempt = (reconnectAttempt + 1).coerceAtMost(5)
                    val errMsg = "DATA CONNECTION ERROR: ${res.errorMessage}"
                    _localState.update {
                        it.copy(
                            marketSyncStatus = MarketSyncStatus.DATA_CONNECTION_ERROR,
                            actualRemainingSeconds = null,
                            secondsRemaining = 0,
                            botStatus = if (it.botStatus == BotStatus.RUNNING) BotStatus.PAUSED else it.botStatus,
                            syncStatusMessage = errMsg,
                            statusTickerBn = errMsg,
                            statusTickerEn = errMsg,
                            infoMessage = if (forceManual) errMsg else it.infoMessage
                        )
                    }
                }
            }
        } finally {
            isPollingMarket = false
        }
    }

    fun onActivePageChanged(page: AppPage) {
        val prev = _localState.value.activePage
        if (prev == page) return
        val stamp = currentTimeString()
        _localState.update {
            it.copy(
                activePage = page,
                engineEventLog = AutoBotStateMachine.appendEvent(
                    it.engineEventLog,
                    stamp,
                    "PAGE: ${page.labelEn}"
                )
            )
        }
        if (page == AppPage.WINGO_SIMULATOR && _localState.value.resolvedActiveSystem != "NONE") {
            refreshActiveSignalNow(silent = true)
        }
    }

    fun onAppLifecycleChanged(inForeground: Boolean) {
        val current = _localState.value
        val stamp = currentTimeString()
        if (!inForeground) {
            backgroundPausedAtTime = stamp
            val wasRunning = current.botStatus == BotStatus.RUNNING
            viewModelScope.launch {
                prefsStore.setSavedBotStatus(current.botStatus.name)
            }
            _localState.update {
                it.copy(
                    isAppInForeground = false,
                    autoBotPhase = if (wasRunning) AutoBotPhase.SUSPENDED_BACKGROUND else it.autoBotPhase,
                    backgroundSuspendedNotice = if (wasRunning) {
                        "Background execution suspended at $stamp. Open app to resume live sync."
                    } else null,
                    engineEventLog = if (wasRunning) {
                        AutoBotStateMachine.appendEvent(it.engineEventLog, stamp, "BG: Execution suspended by Android")
                    } else it.engineEventLog
                )
            }
            if (wasRunning && current.notificationsEnabled) {
                notificationHelper?.notifyNewSignal(
                    signal = "PAUSED (BG)",
                    periodId = current.livePeriodId.ifBlank { "SYNC" },
                    originLabel = "AUTO BOT",
                    extraNote = "Background execution suspended at $stamp. Reopen app to resume."
                )
            }
        } else {
            val suspendedNote = backgroundPausedAtTime?.let {
                "Resumed after background suspension ($it → $stamp). Re-verifying signal source..."
            }
            backgroundPausedAtTime = null
            _localState.update {
                it.copy(
                    isAppInForeground = true,
                    backgroundSuspendedNotice = suspendedNote,
                    autoBotPhase = if (it.autoBotPhase == AutoBotPhase.SUSPENDED_BACKGROUND) {
                        AutoBotPhase.CONNECTING_SIGNAL
                    } else it.autoBotPhase,
                    engineEventLog = if (suspendedNote != null) {
                        AutoBotStateMachine.appendEvent(it.engineEventLog, stamp, "FG: Resumed — re-verifying data")
                    } else it.engineEventLog
                )
            }
            // Re-sync live data on resume so stale state is never trusted
            if (current.historicalDataSource == "AUTHORIZED_API" && current.authorizedApiUrl.startsWith("https://", true)) {
                lastMarketPollMs = 0L
            }
            if (current.system2Enabled) {
                lastExternalPollMs = 0L
            }
        }
    }

    fun startAutoBet() {
        val cfg = latestConfig
        val snap = uiState.value
        val stamp = currentTimeString()
        val blockReason = AutoBotStateMachine.checkCanStart(cfg, snap.resolvedActiveSystem)
        if (blockReason != null) {
            _localState.update {
                it.copy(
                    botStatus = BotStatus.STOPPED,
                    autoBotPhase = AutoBotPhase.ERROR_UNAVAILABLE,
                    errorMessage = blockReason,
                    statusTickerBn = blockReason,
                    statusTickerEn = blockReason,
                    engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, stamp, "START BLOCKED: $blockReason")
                )
            }
            return
        }
        soundFeedback.playTick(cfg.soundEnabled)
        viewModelScope.launch { prefsStore.setSavedBotStatus(BotStatus.RUNNING.name) }
        _localState.update {
            it.copy(
                botStatus = BotStatus.RUNNING,
                autoBotPhase = AutoBotPhase.INITIALIZING,
                backgroundSuspendedNotice = null,
                statusTickerBn = "ইঞ্জিন চালু হচ্ছে — সিগন্যাল সোর্সে সংযোগ করা হচ্ছে...",
                statusTickerEn = "Initializing engine — connecting to selected signal source...",
                infoMessage = if (cfg.language == "en") "Auto Bot engine initializing" else "অটো বট ইঞ্জিন চালু হচ্ছে",
                engineEventLog = AutoBotStateMachine.appendEvent(
                    it.engineEventLog,
                    stamp,
                    "START: Initializing (${snap.resolvedActiveSystem}, Bal ${SimulationEngine.formatBdt(cfg.virtualBalance)}, S${cfg.currentStep})"
                )
            )
        }
        viewModelScope.launch {
            _localState.update {
                it.copy(autoBotPhase = AutoBotPhase.CONNECTING_SIGNAL)
            }
            when (snap.resolvedActiveSystem) {
                "SYSTEM_1" -> {
                    if (snap.historicalDataSource == "AUTHORIZED_API" && snap.authorizedApiUrl.startsWith("https://", true)) {
                        pollAuthorizedMarketOnce(apiUrl = snap.authorizedApiUrl, forceManual = false)
                    }
                }
                "SYSTEM_2" -> {
                    pollExternalSignalOnce(silent = false)
                }
            }
            if (_localState.value.botStatus == BotStatus.RUNNING && !autoTickLock) {
                evaluateAndRunAutoBotStep()
            }
        }
    }

    fun pauseAutoBet() {
        soundFeedback.playTick(latestConfig.soundEnabled)
        val stamp = currentTimeString()
        viewModelScope.launch { prefsStore.setSavedBotStatus(BotStatus.PAUSED.name) }
        _localState.update {
            it.copy(
                botStatus = BotStatus.PAUSED,
                autoBotPhase = AutoBotPhase.PAUSED,
                pendingVirtualBet = null,
                activeVirtualBetAmount = 0.0,
                statusTickerBn = "সিমুলেশন বিরতিতে আছে (PAUSED)।",
                statusTickerEn = "Simulation paused.",
                engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, stamp, "PAUSED by user")
            )
        }
    }

    fun resumeAutoBet() {
        val cfg = latestConfig
        val snap = uiState.value
        val stamp = currentTimeString()
        val blockReason = AutoBotStateMachine.checkCanStart(cfg, snap.resolvedActiveSystem)
        if (blockReason != null) {
            _localState.update {
                it.copy(
                    botStatus = BotStatus.STOPPED,
                    autoBotPhase = AutoBotPhase.ERROR_UNAVAILABLE,
                    errorMessage = blockReason,
                    engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, stamp, "RESUME BLOCKED: $blockReason")
                )
            }
            return
        }
        soundFeedback.playTick(cfg.soundEnabled)
        viewModelScope.launch { prefsStore.setSavedBotStatus(BotStatus.RUNNING.name) }
        _localState.update {
            it.copy(
                botStatus = BotStatus.RUNNING,
                autoBotPhase = AutoBotPhase.CONNECTING_SIGNAL,
                backgroundSuspendedNotice = null,
                statusTickerBn = "পুনরায় সংযোগ ও সিগন্যাল যাচাই চলছে...",
                statusTickerEn = "Resumed — re-verifying signal source...",
                infoMessage = if (cfg.language == "en") "Bot resumed — checking signal" else "বট পুনরায় চালু — সিগন্যাল যাচাই চলছে",
                engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, stamp, "RESUMED: Re-connecting signal source")
            )
        }
        viewModelScope.launch {
            if (snap.resolvedActiveSystem == "SYSTEM_1" && snap.historicalDataSource == "AUTHORIZED_API") {
                pollAuthorizedMarketOnce(apiUrl = snap.authorizedApiUrl, forceManual = false)
            } else if (snap.resolvedActiveSystem == "SYSTEM_2") {
                pollExternalSignalOnce(silent = false)
            }
            if (_localState.value.botStatus == BotStatus.RUNNING && !autoTickLock) {
                evaluateAndRunAutoBotStep()
            }
        }
    }

    fun stopAutoBet() {
        soundFeedback.playTick(latestConfig.soundEnabled)
        val stamp = currentTimeString()
        viewModelScope.launch { prefsStore.setSavedBotStatus(BotStatus.STOPPED.name) }
        _localState.update {
            it.copy(
                botStatus = BotStatus.STOPPED,
                autoBotPhase = AutoBotPhase.STOPPED,
                pendingVirtualBet = null,
                activeVirtualBetAmount = 0.0,
                statusTickerBn = "অটো সিমুলেশন বন্ধ করা হয়েছে।",
                statusTickerEn = "Auto simulation stopped.",
                engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, stamp, "STOPPED by user")
            )
        }
    }

    fun simulateSingleRound() {
        if (autoTickLock) return
        viewModelScope.launch { executeRoundInternal(mode = "MANUAL") }
    }

    private suspend fun evaluateAndRunAutoBotStep() {
        if (autoTickLock) return
        val cfg = latestConfig
        val snap = uiState.value
        val stamp = currentTimeString()
        val effectivePeriodId = when (snap.resolvedActiveSystem) {
            "SYSTEM_2" -> snap.externalIncomingSignal?.periodId?.takeIf { it.isNotBlank() } ?: snap.livePeriodId
            else -> snap.livePeriodId.ifBlank { snap.currentRoundId }
        }
        val gate = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = snap.resolvedActiveSystem,
            periodId = effectivePeriodId,
            lastProcessedPeriodId = snap.lastProcessedPeriodId,
            prediction = snap.prediction,
            historicalDataSource = snap.historicalDataSource,
            marketSyncStatus = snap.marketSyncStatus,
            externalConnectionStatus = snap.externalConnectionStatus,
            externalLastError = snap.externalLastError,
            syncStatusMessage = snap.syncStatusMessage,
            nowMs = System.currentTimeMillis()
        )
        when (gate) {
            is SignalGateResult.BlockedError -> {
                _localState.update {
                    it.copy(
                        botStatus = BotStatus.PAUSED,
                        autoBotPhase = AutoBotPhase.ERROR_UNAVAILABLE,
                        activeVirtualBetAmount = 0.0,
                        pendingVirtualBet = null,
                        statusTickerBn = gate.errorMessage,
                        statusTickerEn = gate.errorMessage,
                        errorMessage = gate.errorMessage,
                        engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, stamp, "BLOCKED: ${gate.errorMessage.take(72)}")
                    )
                }
            }
            is SignalGateResult.Waiting -> {
                _localState.update {
                    it.copy(
                        autoBotPhase = AutoBotPhase.WAITING_FOR_SIGNAL,
                        activeVirtualBetAmount = 0.0,
                        statusTickerBn = gate.reason,
                        statusTickerEn = gate.reason
                    )
                }
            }
            is SignalGateResult.Ready -> {
                executePendingVirtualBet(gate.pendingBet, mode = "AUTO")
            }
        }
    }

    private suspend fun executePendingVirtualBet(pendingBet: PendingVirtualBet, mode: String) {
        autoTickLock = true
        try {
            val cfg = latestConfig
            val placeStamp = currentTimeString()
            _localState.update {
                it.copy(
                    autoBotPhase = AutoBotPhase.EXECUTING_VIRTUAL_BET,
                    pendingVirtualBet = pendingBet,
                    activeVirtualBetAmount = pendingBet.betAmount,
                    statusTickerBn = "ভার্চুয়াল বেট চলছে: ${SimulationEngine.formatBdt(pendingBet.betAmount)} → ${pendingBet.signal} (S${pendingBet.stepNumber})",
                    statusTickerEn = "Executing virtual bet: ${SimulationEngine.formatBdt(pendingBet.betAmount)} on ${pendingBet.signal} (S${pendingBet.stepNumber})",
                    engineEventLog = AutoBotStateMachine.appendEvent(
                        it.engineEventLog,
                        placeStamp,
                        "BET: ${SimulationEngine.formatBdt(pendingBet.betAmount)} on ${pendingBet.signal} [P:${pendingBet.periodId}] S${pendingBet.stepNumber}"
                    )
                )
            }

            // Explicit waiting-for-result phase (virtual simulator settlement)
            _localState.update {
                it.copy(autoBotPhase = AutoBotPhase.WAITING_RESULT)
            }
            delay(450L)

            if (_localState.value.botStatus == BotStatus.STOPPED && mode == "AUTO") {
                _localState.update {
                    it.copy(autoBotPhase = AutoBotPhase.STOPPED, pendingVirtualBet = null, activeVirtualBetAmount = 0.0)
                }
                return
            }

            val resolution = SimulationEngine.resolvePendingBet(
                config = cfg,
                pendingBet = pendingBet,
                mode = mode
            )
            _localState.update { it.copy(autoBotPhase = AutoBotPhase.UPDATING_STATE) }

            if (resolution.round.outcome == "WIN") {
                soundFeedback.playWin(cfg.soundEnabled)
            } else {
                soundFeedback.playLoss(cfg.soundEnabled)
            }

            val writeRes = if (isCloudMode) {
                repository.recordRoundAndUpdateStats(
                    round = resolution.round,
                    newBalance = resolution.nextBalance,
                    newStep = resolution.nextStep,
                    newTotalBets = resolution.nextTotalBets,
                    newTotalWins = resolution.nextTotalWins,
                    newTotalLosses = resolution.nextTotalLosses,
                    newNetProfitLoss = resolution.nextNetProfitLoss
                )
            } else {
                localStore.recordRoundAndUpdateStats(
                    round = resolution.round,
                    newBalance = resolution.nextBalance,
                    newStep = resolution.nextStep,
                    newTotalBets = resolution.nextTotalBets,
                    newTotalWins = resolution.nextTotalWins,
                    newTotalLosses = resolution.nextTotalLosses,
                    newNetProfitLoss = resolution.nextNetProfitLoss
                )
            }

            if (writeRes.isFailure) {
                val err = writeRes.exceptionOrNull()?.localizedMessage ?: "Database write failed for simulated round."
                _localState.update {
                    it.copy(
                        botStatus = if (mode == "AUTO") BotStatus.PAUSED else it.botStatus,
                        autoBotPhase = AutoBotPhase.ERROR_UNAVAILABLE,
                        pendingVirtualBet = null,
                        activeVirtualBetAmount = 0.0,
                        errorMessage = err,
                        engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, currentTimeString(), "DB ERROR: $err")
                    )
                }
                return
            }

            val doneStamp = currentTimeString()
            prefsStore.setLastProcessedPeriod(pendingBet.periodId, doneStamp)
            val resultSummary = AutoBotStateMachine.formatResultSummary(resolution.round)
            val shouldStop = resolution.stopReasonBn != null
            if (shouldStop && mode == "AUTO") {
                prefsStore.setSavedBotStatus(BotStatus.STOPPED.name)
            }

            _localState.update {
                it.copy(
                    signalSourceLabel = pendingBet.originLabel,
                    lastProcessedPeriodId = pendingBet.periodId,
                    lastSignalUpdateTime = doneStamp,
                    lastRoundBanner = resolution.round,
                    lastSimulationResultSummary = resultSummary,
                    pendingVirtualBet = null,
                    activeVirtualBetAmount = 0.0,
                    botStatus = if (shouldStop && mode == "AUTO") BotStatus.STOPPED else it.botStatus,
                    autoBotPhase = when {
                        shouldStop && mode == "AUTO" -> AutoBotPhase.STOPPED
                        mode == "AUTO" && it.botStatus == BotStatus.RUNNING -> AutoBotPhase.WAITING_FOR_SIGNAL
                        else -> it.autoBotPhase
                    },
                    statusTickerBn = if (shouldStop && mode == "AUTO") resolution.stopReasonBn!! else resultSummary,
                    statusTickerEn = if (shouldStop && mode == "AUTO") resolution.stopReasonEn ?: "Auto simulation stopped." else resultSummary,
                    infoMessage = if (shouldStop && mode == "AUTO") {
                        if (cfg.language == "en") resolution.stopReasonEn else resolution.stopReasonBn
                    } else null,
                    engineEventLog = AutoBotStateMachine.appendEvent(
                        it.engineEventLog,
                        doneStamp,
                        "RESULT: $resultSummary → Next S${resolution.nextStep}"
                    )
                )
            }

            if (_localState.value.notificationsEnabled) {
                val notifyKey = "${pendingBet.periodId}_${resolution.round.outcome}"
                if (notifyKey != lastNotifiedPeriodKey) {
                    lastNotifiedPeriodKey = notifyKey
                    notificationHelper?.notifyNewSignal(
                        signal = "${pendingBet.signal} (${resolution.round.outcome})",
                        periodId = pendingBet.periodId,
                        originLabel = pendingBet.originLabel,
                        extraNote = "Step ${resolution.round.stepNumber} • Bal ${SimulationEngine.formatBdt(resolution.nextBalance)}"
                    )
                }
            }
        } finally {
            autoTickLock = false
        }
    }

    private suspend fun executeRoundInternal(mode: String) {
        autoTickLock = true
        try {
            val cfg = latestConfig
            if (cfg.virtualBalance < 0.1) {
                val msg = if (cfg.language == "en") "Virtual balance depleted." else "ভার্চুয়াল ব্যালেন্স শেষ হয়ে গেছে।"
                _localState.update {
                    it.copy(
                        botStatus = BotStatus.STOPPED,
                        autoBotPhase = AutoBotPhase.ERROR_UNAVAILABLE,
                        errorMessage = msg,
                        engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, currentTimeString(), "MANUAL BLOCKED: $msg")
                    )
                }
                return
            }

            val snap = uiState.value
            val activeSystem = snap.resolvedActiveSystem

            // Strict live period verification for AUTO mode in AUTHORIZED_API mode
            if (mode == "AUTO" && activeSystem == "SYSTEM_1" && snap.historicalDataSource == "AUTHORIZED_API") {
                if (snap.marketSyncStatus != MarketSyncStatus.CONNECTED || snap.livePeriodId.isBlank()) {
                    val err = "DATA CONNECTION ERROR: ${snap.syncStatusMessage}"
                    _localState.update {
                        it.copy(
                            botStatus = BotStatus.PAUSED,
                            statusTickerBn = err,
                            statusTickerEn = err,
                            errorMessage = err
                        )
                    }
                    return
                }
            }

            val roundId = if (snap.historicalDataSource == "AUTHORIZED_API" && snap.livePeriodId.isNotBlank()) {
                snap.livePeriodId
            } else if (mode == "MANUAL") {
                SimulationEngine.generateRoundId(cfg.totalBets + 1L)
            } else {
                snap.livePeriodId.ifBlank { SimulationEngine.generateRoundId(cfg.totalBets + 1L) }
            }

            // Prevent duplicate processing of the exact same period during rapid auto-ticks or restarts
            if (mode == "AUTO" && !SignalSourceResolver.shouldProcessPeriod(roundId, snap.lastProcessedPeriodId)) {
                return
            }

            if (activeSystem == "NONE") {
                val msgBn = "সিস্টেম ১ এবং সিস্টেম ২ উভয়ই বন্ধ। অ্যাডমিন প্যানেল থেকে একটি সিস্টেম চালু করুন।"
                val msgEn = "Both System 1 and System 2 are OFF. Enable a signal system in Admin Panel."
                _localState.update {
                    it.copy(
                        botStatus = BotStatus.STOPPED,
                        autoBotPhase = AutoBotPhase.ERROR_UNAVAILABLE,
                        statusTickerBn = msgBn,
                        statusTickerEn = msgEn,
                        errorMessage = if (cfg.language == "en") msgEn else msgBn,
                        engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, currentTimeString(), "BLOCKED: Both systems OFF")
                    )
                }
                speakAi(msgBn, msgEn, flush = true)
                return
            }

            val currentPrediction: SignalPrediction
            val resolvedSourceLabel: String

            if (activeSystem == "SYSTEM_2") {
                val feeds = snap.signalFeeds
                _localState.update { it.copy(externalConnectionStatus = "CONNECTING") }
                when (val fetchRes = SignalFeedClient.fetchFromFirstEnabledFeed(feeds, snap.externalDataFormat)) {
                    is ExternalFeedFetchResult.Success -> {
                        val incoming = fetchRes.signal
                        val updatedExtHist = (listOf(incoming) + _localState.value.externalSignalHistory).take(30)
                        _localState.update {
                            it.copy(
                                externalConnectionStatus = "CONNECTED",
                                externalLastError = null,
                                externalIncomingSignal = incoming,
                                externalSignalHistory = updatedExtHist
                            )
                        }
                        currentPrediction = SignalPrediction(
                            signal = incoming.signal,
                            confidence = incoming.confidence,
                            reasonBn = "[SYSTEM 2 • ${incoming.sourceName} • Period: ${incoming.periodId}] ${incoming.rawNote}",
                            reasonEn = "[SYSTEM 2 • ${incoming.sourceName} • Period: ${incoming.periodId}] ${incoming.rawNote}",
                            isGeminiBacked = false,
                            originSystem = "SYSTEM_2",
                            originLabel = "SYS-2: ${incoming.sourceName.take(12)}",
                            periodId = incoming.periodId.ifBlank { roundId },
                            isSignalAvailable = true
                        )
                        resolvedSourceLabel = "SYS-2: ${incoming.sourceName.take(12)}"
                    }
                    is ExternalFeedFetchResult.Failure -> {
                        val err = fetchRes.errorMessage
                        _localState.update {
                            it.copy(
                                externalConnectionStatus = "ERROR",
                                externalLastError = err,
                                botStatus = if (mode == "AUTO") BotStatus.PAUSED else it.botStatus,
                                autoBotPhase = AutoBotPhase.ERROR_UNAVAILABLE,
                                statusTickerBn = "সিস্টেম ২ সংযোগ ব্যর্থ: $err (কোনো ফেক সিগন্যাল তৈরি হয়নি)",
                                statusTickerEn = "System 2 error: $err (No fake signal generated)",
                                errorMessage = if (cfg.language == "en") "System 2 error: $err" else "সিস্টেম ২ ত্রুটি: $err",
                                engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, currentTimeString(), "SYS B ERROR: $err")
                            )
                        }
                        speakAi(
                            bnText = "সিস্টেম ২ এক্সটার্নাল সিগন্যাল সোর্স পাওয়া যায়নি। কোনো ফেক সিগন্যাল তৈরি করা হয়নি।",
                            enText = "System 2 external signal source unavailable. No fake signal generated.",
                            flush = true
                        )
                        return
                    }
                }
            } else {
                // SYSTEM_1: Ordered historical period offset lookup (NO direct subtraction & NO fabricated rounds!)
                val verified = LiveMarketPeriodSyncEngine.mergeAndVerifyHistory(
                    existing = snap.historicalPeriods,
                    incoming = emptyList(),
                    requiredOffset = snap.system1Offset
                )
                val orderedRecords = PeriodHistorySignalEngine.buildOrderedRecords(verified.mergedRecords, emptyList())
                val s1Eval = PeriodHistorySignalEngine.evaluate(
                    enabled = true,
                    offsetRaw = snap.system1Offset,
                    currentPeriodId = roundId,
                    orderedCompletedHistoryNewestFirst = orderedRecords
                )
                if (s1Eval.status != HistorySignalStatus.READY || s1Eval.generatedSignal == null) {
                    _localState.update {
                        it.copy(
                            system1Result = s1Eval,
                            botStatus = if (mode == "AUTO") BotStatus.PAUSED else it.botStatus,
                            statusTickerBn = s1Eval.messageBn,
                            statusTickerEn = s1Eval.messageEn,
                            infoMessage = if (cfg.language == "en") s1Eval.messageEn else s1Eval.messageBn
                        )
                    }
                    speakAi(s1Eval.messageBn, s1Eval.messageEn, flush = true)
                    return
                }
                val newLog = HistoricalSignalLog(
                    id = "${roundId}_${System.currentTimeMillis()}",
                    currentPeriodId = roundId,
                    sourcePeriodId = s1Eval.sourcePeriodId ?: "N/A",
                    sourceResult = s1Eval.sourceResultLabel ?: s1Eval.generatedSignal,
                    generatedSignal = s1Eval.generatedSignal,
                    offsetUsed = s1Eval.offset,
                    originType = s1Eval.originLabel,
                    timestampMs = System.currentTimeMillis()
                )
                _localState.update {
                    it.copy(
                        system1Result = s1Eval,
                        system1SignalHistory = (listOf(newLog) + it.system1SignalHistory).take(50)
                    )
                }
                currentPrediction = SignalPrediction(
                    signal = s1Eval.generatedSignal,
                    confidence = 100,
                    reasonBn = "[SYSTEM 1 • Src: ${s1Eval.sourcePeriodId} ${s1Eval.sourceResultLabel}] ${s1Eval.messageBn}",
                    reasonEn = "[SYSTEM 1 • Src: ${s1Eval.sourcePeriodId} ${s1Eval.sourceResultLabel}] ${s1Eval.messageEn}",
                    isGeminiBacked = false,
                    originSystem = "SYSTEM_1",
                    originLabel = s1Eval.originLabel,
                    periodId = roundId,
                    sourcePeriodId = s1Eval.sourcePeriodId,
                    isSignalAvailable = true
                )
                resolvedSourceLabel = "SYS-1 (${s1Eval.offset}P HIST)"
            }

            val resolution = SimulationEngine.executeSimulatedRound(
                config = cfg,
                roundId = roundId,
                prediction = currentPrediction,
                mode = mode
            )

            if (resolution.round.outcome == "WIN") {
                soundFeedback.playWin(cfg.soundEnabled)
            } else {
                soundFeedback.playLoss(cfg.soundEnabled)
            }

            val writeRes = if (isCloudMode) {
                repository.recordRoundAndUpdateStats(
                    round = resolution.round,
                    newBalance = resolution.nextBalance,
                    newStep = resolution.nextStep,
                    newTotalBets = resolution.nextTotalBets,
                    newTotalWins = resolution.nextTotalWins,
                    newTotalLosses = resolution.nextTotalLosses,
                    newNetProfitLoss = resolution.nextNetProfitLoss
                )
            } else {
                localStore.recordRoundAndUpdateStats(
                    round = resolution.round,
                    newBalance = resolution.nextBalance,
                    newStep = resolution.nextStep,
                    newTotalBets = resolution.nextTotalBets,
                    newTotalWins = resolution.nextTotalWins,
                    newTotalLosses = resolution.nextTotalLosses,
                    newNetProfitLoss = resolution.nextNetProfitLoss
                )
            }

            if (writeRes.isFailure) {
                val err = writeRes.exceptionOrNull()?.localizedMessage ?: "Could not save simulated round."
                _localState.update {
                    it.copy(
                        autoBotPhase = AutoBotPhase.ERROR_UNAVAILABLE,
                        errorMessage = err,
                        engineEventLog = AutoBotStateMachine.appendEvent(it.engineEventLog, currentTimeString(), "DB ERROR: $err")
                    )
                }
                return
            }

            val stamp = currentTimeString()
            prefsStore.setLastProcessedPeriod(roundId, stamp)
            val resultSummary = AutoBotStateMachine.formatResultSummary(resolution.round)

            val shouldStop = resolution.stopReasonBn != null
            if (shouldStop && mode == "AUTO") {
                prefsStore.setSavedBotStatus(BotStatus.STOPPED.name)
            }
            _localState.update {
                it.copy(
                    signalSourceLabel = resolvedSourceLabel,
                    lastProcessedPeriodId = roundId,
                    lastSignalUpdateTime = stamp,
                    lastRoundBanner = resolution.round,
                    lastSimulationResultSummary = resultSummary,
                    botStatus = if (shouldStop && mode == "AUTO") BotStatus.STOPPED else it.botStatus,
                    autoBotPhase = if (shouldStop && mode == "AUTO") AutoBotPhase.STOPPED else it.autoBotPhase,
                    statusTickerBn = if (shouldStop && mode == "AUTO") {
                        resolution.stopReasonBn!!
                    } else if (resolution.round.outcome == "WIN") {
                        "জয় (WIN) +${SimulationEngine.formatBdt(resolution.round.profitDelta)}! স্টেপ ১-এ রিসেট।"
                    } else {
                        "লস (LOSS) ${SimulationEngine.formatBdt(resolution.round.profitDelta)}। পরবর্তী স্টেপ: ${resolution.nextStep}।"
                    },
                    statusTickerEn = if (shouldStop && mode == "AUTO") {
                        resolution.stopReasonEn ?: "Auto simulation stopped."
                    } else if (resolution.round.outcome == "WIN") {
                        "WIN +${SimulationEngine.formatBdt(resolution.round.profitDelta)}! Reset to Step 1."
                    } else {
                        "LOSS ${SimulationEngine.formatBdt(resolution.round.profitDelta)}. Advancing to Step ${resolution.nextStep}."
                    },
                    infoMessage = if (shouldStop && mode == "AUTO") {
                        if (cfg.language == "en") resolution.stopReasonEn else resolution.stopReasonBn
                    } else {
                        null
                    },
                    engineEventLog = AutoBotStateMachine.appendEvent(
                        it.engineEventLog,
                        stamp,
                        "MANUAL: $resultSummary → Next S${resolution.nextStep}"
                    )
                )
            }
            val nextBetAmount = SimulationEngine.getBetAmountForStep(
                cfg.copy(currentStep = resolution.nextStep),
                resolution.nextStep.toInt()
            )
            val resultBn = if (shouldStop && mode == "AUTO") {
                "${resolution.stopReasonBn} বর্তমান ভার্চুয়াল ব্যালেন্স ${SimulationEngine.formatBdt(resolution.nextBalance)}।"
            } else if (resolution.round.outcome == "WIN") {
                "রাউন্ডে জয় হয়েছে! সিগন্যাল ছিলো ${resolution.round.signal}, ফলাফল ${resolution.round.resultLabel} ${resolution.round.resultNumber}। লাভ ${SimulationEngine.formatBdt(resolution.round.profitDelta)}। স্টেপ ১ এ রিসেট হয়েছে। পরবর্তী বেট ${SimulationEngine.formatBdt(nextBetAmount)}।"
            } else {
                "রাউন্ডে লস হয়েছে। সিগন্যাল ছিলো ${resolution.round.signal}, ফলাফল ${resolution.round.resultLabel} ${resolution.round.resultNumber}। লস ${SimulationEngine.formatBdt(resolution.round.profitDelta)}। পরবর্তী ধাপ ${resolution.nextStep}, পরবর্তী বেট ${SimulationEngine.formatBdt(nextBetAmount)}।"
            }
            val resultEn = if (shouldStop && mode == "AUTO") {
                "${resolution.stopReasonEn ?: "Auto simulation stopped."} Balance is ${SimulationEngine.formatBdt(resolution.nextBalance)}."
            } else if (resolution.round.outcome == "WIN") {
                "Win! Signal ${resolution.round.signal}, result ${resolution.round.resultLabel} ${resolution.round.resultNumber}. Profit ${SimulationEngine.formatBdt(resolution.round.profitDelta)}. Reset to step 1. Next bet ${SimulationEngine.formatBdt(nextBetAmount)}."
            } else {
                "Loss. Signal ${resolution.round.signal}, result ${resolution.round.resultLabel} ${resolution.round.resultNumber}. Delta ${SimulationEngine.formatBdt(resolution.round.profitDelta)}. Advancing to step ${resolution.nextStep}, next bet ${SimulationEngine.formatBdt(nextBetAmount)}."
            }
            speakAi(bnText = resultBn, enText = resultEn, flush = true)
            if (_localState.value.notificationsEnabled) {
                val notifyKey = "${roundId}_${resolution.round.outcome}"
                if (notifyKey != lastNotifiedPeriodKey) {
                    lastNotifiedPeriodKey = notifyKey
                    notificationHelper?.notifyNewSignal(
                        signal = "${currentPrediction.signal} (${resolution.round.outcome})",
                        periodId = roundId,
                        originLabel = resolvedSourceLabel,
                        extraNote = "Step ${resolution.round.stepNumber} • Bal ${SimulationEngine.formatBdt(resolution.nextBalance)}"
                    )
                }
            }
        } finally {
            autoTickLock = false
        }
    }

    fun requestGeminiSignalAnalysis() {
        if (_localState.value.isAiAnalyzingSignal) return
        val cfg = latestConfig
        val roundId = _localState.value.livePeriodId.ifBlank { "UNSYNCED" }
        val summary = if (latestRounds.isEmpty()) {
            "No prior rounds yet."
        } else {
            latestRounds.take(15).joinToString(", ") { "${it.resultLabel}(${it.resultNumber})" }
        }

        viewModelScope.launch {
            _localState.update {
                it.copy(
                    isAiAnalyzingSignal = true,
                    statusTickerBn = "নতুন রাউন্ড বিশ্লেষণ করছি (AI)...",
                    statusTickerEn = "Analyzing recent rounds with Gemini AI..."
                )
            }
            speakAi(
                bnText = "নতুন রাউন্ড বিশ্লেষণ করছি, একটু অপেক্ষা করুন।",
                enText = "Analyzing recent rounds with AI, please wait."
            )
            val result = aiRepository.analyzeRecentRounds(
                recentHistorySummary = summary,
                roundId = roundId,
                currentStep = cfg.currentStep,
                language = cfg.language
            )
            result.onSuccess { analysis ->
                _localState.update {
                    it.copy(
                        isAiAnalyzingSignal = false,
                        prediction = SignalPrediction(
                            signal = analysis.signal,
                            confidence = analysis.confidence,
                            reasonBn = "${analysis.reasonBn}\n${analysis.warningBn}",
                            reasonEn = "${analysis.reasonEn}\n${analysis.warningEn}",
                            isGeminiBacked = true
                        ),
                        statusTickerBn = "সম্ভাব্য ${analysis.signal} সিগন্যাল পাওয়া গেছে। ${analysis.warningBn}",
                        statusTickerEn = "AI simulated ${analysis.signal} signal ready. ${analysis.warningEn}"
                    )
                }
                speakAi(
                    bnText = "এআই বিশ্লেষণ সম্পন্ন। সম্ভাব্য ${analysis.signal} সিগন্যাল পাওয়া গেছে, কনফিডেন্স ${analysis.confidence} শতাংশ। ${analysis.warningBn}",
                    enText = "AI analysis complete. Simulated ${analysis.signal} signal at ${analysis.confidence} percent confidence. ${analysis.warningEn}"
                )
            }.onFailure { err ->
                _localState.update {
                    it.copy(
                        isAiAnalyzingSignal = false,
                        errorMessage = err.localizedMessage ?: "AI analysis failed. Check connection or App Check."
                    )
                }
            }
        }
    }

    fun sendChatMessage(userText: String) {
        if (!_localState.value.aiAssistantEnabled) {
            _localState.update {
                it.copy(
                    errorMessage = if (latestConfig.language == "en") {
                        "AI Assistant is disabled by Admin."
                    } else {
                        "অ্যাডমিন AI অ্যাসিস্ট্যান্ট বন্ধ রেখেছেন।"
                    }
                )
            }
            return
        }
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _localState.value.isChatStreaming) return
        val cfg = latestConfig
        val snap = uiState.value
        val currentRoundId = snap.livePeriodId.ifBlank { "UNSYNCED" }
        val currentPred = snap.prediction

        val historyContents = latestChat.takeLast(14).map { doc ->
            content(if (doc.sender == "USER") "user" else "model") {
                text(doc.text)
            }
        }

        val recentSummary = if (latestRounds.isEmpty()) {
            "No simulated rounds yet."
        } else {
            latestRounds.take(8).joinToString("; ") {
                "${it.roundId}: sig=${it.signal}, res=${it.resultLabel}(${it.resultNumber}), ${it.outcome}, step=${it.stepNumber}, Δ=${it.profitDelta}"
            }
        }
        val stepPlanSummary = SimulationEngine.buildStepSequence(cfg)
            .joinToString(", ") { "S${it.stepNumber}:${SimulationEngine.formatBdt(it.amount)}" }

        val contextSnapshot = """
            Active Page: ${snap.activePage.labelEn}
            Period ID: $currentRoundId (Sync: ${snap.marketSyncStatus.name})
            Bot Status: ${snap.botStatus.name} | Phase: ${snap.autoBotPhase.name}
            Signal Source: ${snap.resolvedActiveSystem} | Available: ${currentPred.isSignalAvailable}
            Current Signal: ${if (currentPred.isSignalAvailable) currentPred.signal else "UNAVAILABLE (${currentPred.reasonEn})"}
            Virtual Balance: ${SimulationEngine.formatBdt(cfg.virtualBalance)} (Start: ${SimulationEngine.formatBdt(cfg.startingBalance)})
            Net P/L: ${SimulationEngine.formatBdt(cfg.netProfitLoss)} | Bets: ${cfg.totalBets} | W/L: ${cfg.totalWins}/${cfg.totalLosses}
            Current Step: ${cfg.currentStep}/${cfg.maxSteps} | Multiplier: ${cfg.multiplier}x
            Step Plan: $stepPlanSummary
            Recent Simulated Rounds: $recentSummary
        """.trimIndent()

        viewModelScope.launch {
            _localState.update { it.copy(isChatStreaming = true, streamingChatDraft = "") }
            if (isCloudMode) {
                repository.addChatMessage(sender = "USER", text = trimmed, roundContext = currentRoundId)
            } else {
                localStore.addChatMessage(sender = "USER", text = trimmed, roundContext = currentRoundId)
            }

            val aiRes = aiRepository.sendChatMessageStreaming(
                userMessage = trimmed,
                history = historyContents,
                contextSnapshot = contextSnapshot,
                language = cfg.language,
                onPartialUpdate = { partial ->
                    _localState.update { it.copy(streamingChatDraft = partial) }
                }
            )

            aiRes.onSuccess { reply ->
                if (isCloudMode) {
                    repository.addChatMessage(sender = "AI", text = reply, roundContext = currentRoundId)
                } else {
                    localStore.addChatMessage(sender = "AI", text = reply, roundContext = currentRoundId)
                }
                _localState.update { it.copy(isChatStreaming = false, streamingChatDraft = "") }
                speakAi(bnText = reply, enText = reply, flush = false)
            }.onFailure { err ->
                _localState.update {
                    it.copy(
                        isChatStreaming = false,
                        streamingChatDraft = "",
                        errorMessage = err.localizedMessage ?: "AI Assistant failed to respond."
                    )
                }
            }
        }
    }

    fun saveStepMakerConfig(
        initialBet: Double,
        maxSteps: Long,
        multiplier: Double,
        resetAmount: Double,
        maxBetLimit: Double,
        stopLossLimit: Double,
        takeProfitLimit: Double
    ) {
        viewModelScope.launch {
            val safeInitial = initialBet.coerceIn(0.1, 100_000.0)
            val safeMaxSteps = maxSteps.coerceIn(1L, 20L)
            val safeMult = multiplier.coerceIn(1.0, 10.0)
            val safeReset = resetAmount.coerceIn(0.1, 100_000.0)
            val safeCap = maxBetLimit.coerceIn(safeInitial, 1_000_000.0)
            val safeStopLoss = stopLossLimit.coerceIn(0.0, 10_000_000.0)
            val safeTakeProfit = takeProfitLimit.coerceIn(0.0, 10_000_000.0)

            val updates = mapOf(
                "initialBet" to safeInitial,
                "maxSteps" to safeMaxSteps,
                "multiplier" to safeMult,
                "resetAmount" to safeReset,
                "maxBetLimit" to safeCap,
                "stopLossLimit" to safeStopLoss,
                "takeProfitLimit" to safeTakeProfit,
                "currentStep" to latestConfig.currentStep.coerceIn(1L, safeMaxSteps)
            )
            val res = if (isCloudMode) repository.updateConfigFields(updates) else localStore.updateConfigFields(updates)
            res.onSuccess {
                _localState.update {
                    it.copy(
                        infoMessage = if (latestConfig.language == "en") {
                            "Step configuration saved!"
                        } else {
                            "স্টেপ কনফিগারেশন সংরক্ষিত হয়েছে!"
                        }
                    )
                }
            }.onFailure { err ->
                _localState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Failed to save step config.")
                }
            }
        }
    }

    private suspend fun persistConfigUpdates(updates: Map<String, Any>) {
        if (isCloudMode) repository.updateConfigFields(updates)
        else localStore.updateConfigFields(updates)
    }

    fun selectPlatform(code: String) {
        val safeCode = if (code == "HGNICE") "HGNICE" else "DKWIN"
        viewModelScope.launch {
            persistConfigUpdates(mapOf("selectedPlatform" to safeCode))
        }
    }

    fun updateDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDarkTheme(enabled)
            persistConfigUpdates(mapOf("darkTheme" to enabled))
        }
    }

    fun updateSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setSoundEnabled(enabled)
            persistConfigUpdates(mapOf("soundEnabled" to enabled))
        }
    }

    fun updateVoiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setVoiceEnabled(enabled)
            _localState.update { it.copy(voiceEnabled = enabled) }
            if (!enabled) {
                voiceAnnouncer.stop()
            } else {
                val snap = _localState.value
                val bet = SimulationEngine.getBetAmountForStep(latestConfig, latestConfig.currentStep.toInt())
                val lang = latestConfig.language
                val msg = if (lang == "en") {
                    "AI voice enabled. Signal ${snap.prediction.signal}, step ${latestConfig.currentStep}, bet ${SimulationEngine.formatBdt(bet)}."
                } else {
                    "এআই ভয়েস চালু হয়েছে। বর্তমান সিগন্যাল ${snap.prediction.signal}, ধাপ ${latestConfig.currentStep}, বেট ${SimulationEngine.formatBdt(bet)}।"
                }
                voiceAnnouncer.speak(text = msg, enabled = true, language = lang, flush = true)
            }
        }
    }

    fun announceCurrentStatus() {
        val snap = uiState.value
        val cfg = latestConfig
        val bet = SimulationEngine.getBetAmountForStep(cfg, cfg.currentStep.toInt())
        val sigText = if (snap.prediction.isSignalAvailable) {
            "signal ${snap.prediction.signal} from ${snap.resolvedActiveSystem}"
        } else {
            "no verified signal available (${snap.marketSyncStatus.name})"
        }
        val sigTextBn = if (snap.prediction.isSignalAvailable) {
            "সিগন্যাল ${snap.prediction.signal} (${snap.resolvedActiveSystem})"
        } else {
            "কোনো ভেরিফাইড সিগন্যাল নেই (${snap.marketSyncStatus.name})"
        }
        val bn = "ইঞ্জিন ফেজ ${snap.autoBotPhase.name}, $sigTextBn। ধাপ ${cfg.currentStep}, পরবর্তী বেট ${SimulationEngine.formatBdt(bet)}। ভার্চুয়াল ব্যালেন্স ${SimulationEngine.formatBdt(cfg.virtualBalance)}।"
        val en = "Engine phase ${snap.autoBotPhase.name}, $sigText. Step ${cfg.currentStep}, next bet ${SimulationEngine.formatBdt(bet)}. Virtual balance ${SimulationEngine.formatBdt(cfg.virtualBalance)}."
        val lang = cfg.language
        voiceAnnouncer.speak(text = if (lang == "en") en else bn, enabled = true, language = lang, flush = true)
    }

    fun updateLanguage(language: String) {
        val safeLang = if (language == "en") "en" else "bn"
        viewModelScope.launch {
            prefsStore.setLanguage(safeLang)
            persistConfigUpdates(mapOf("language" to safeLang))
        }
    }

    fun resetSimulation(startingBalance: Double) {
        viewModelScope.launch {
            stopAutoBet()
            val res = if (isCloudMode) {
                repository.resetSimulation(startingBalance)
            } else {
                localStore.resetSimulation(startingBalance)
            }
            res.onSuccess {
                _localState.update {
                    it.copy(
                        lastRoundBanner = null,
                        infoMessage = if (latestConfig.language == "en") {
                            "Simulation reset to ${SimulationEngine.formatBdt(startingBalance)}"
                        } else {
                            "সিমুলেশন ${SimulationEngine.formatBdt(startingBalance)} দিয়ে রিসেট হয়েছে"
                        }
                    )
                }
            }.onFailure { err ->
                _localState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Failed to reset simulation.")
                }
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            val res = if (isCloudMode) repository.clearChatHistory() else localStore.clearChatHistory()
            res.onSuccess {
                _localState.update {
                    it.copy(
                        infoMessage = if (latestConfig.language == "en") "Chat cleared" else "চ্যাট মুছে ফেলা হয়েছে"
                    )
                }
            }.onFailure { err ->
                _localState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Failed to clear chat.")
                }
            }
        }
    }

    fun completeRegistration(displayName: String) {
        val clean = displayName.trim().ifBlank { "Trader" }.take(32)
        viewModelScope.launch {
            prefsStore.setRegistered(true, clean)
            soundFeedback.playWin(latestConfig.soundEnabled)
            _localState.update {
                it.copy(
                    isRegistered = true,
                    registeredName = clean,
                    infoMessage = if (latestConfig.language == "en") {
                        "Welcome, $clean! Simulation unlocked."
                    } else {
                        "স্বাগতম, $clean! সিমুলেশন আনলক হয়েছে।"
                    }
                )
            }
        }
    }

    fun previewDragonDesign(
        themeCode: String,
        title: String,
        subtitle: String,
        logoStyle: String,
        accentHex: String
    ) {
        val cleanTitle = title.trim().take(40).ifBlank { "WINGO AI AUTO BOT" }
        val cleanSub = subtitle.trim().take(80)
        val cleanLogo = if (logoStyle in listOf("DRAGON", "BOLT", "SHIELD", "CROWN")) logoStyle else "DRAGON"
        viewModelScope.launch {
            prefsStore.setDragonDesign(themeCode, cleanTitle, cleanSub, cleanLogo, accentHex.trim())
            _localState.update {
                it.copy(
                    dragonThemeCode = themeCode,
                    dragonTitle = cleanTitle,
                    panelSubtitle = cleanSub,
                    logoStyle = cleanLogo,
                    accentColorHex = accentHex.trim()
                )
            }
        }
    }

    fun setActiveWebsiteUrl(url: String) {
        val trimmed = url.trim().take(300)
        if (!trimmed.startsWith("https://", ignoreCase = true)) {
            _localState.update { it.copy(errorMessage = "Website URL must start with https://") }
            return
        }
        viewModelScope.launch {
            prefsStore.setActiveWebsiteUrl(trimmed)
            val updatedCfg = _localState.value.adminConfig.copy(activeWebsiteUrl = trimmed)
            _localState.update {
                it.copy(
                    activeWebsiteUrl = trimmed,
                    adminConfig = updatedCfg,
                    infoMessage = if (latestConfig.language == "en") {
                        "Home page updated!"
                    } else {
                        "হোম পেজ ওয়েবসাইট আপডেট হয়েছে!"
                    }
                )
            }
            if (isCloudMode && isAdminUser) {
                repository.saveGlobalConfig(updatedCfg)
            }
        }
    }

    fun saveManagedWebsite(site: ManagedWebsiteDoc) {
        val safeUrl = site.url.trim().take(300)
        if (!safeUrl.startsWith("https://", ignoreCase = true)) {
            _localState.update { it.copy(errorMessage = "Website URL must start with https://") }
            return
        }
        val cleanId = site.id.ifBlank { "site_${System.currentTimeMillis()}" }
        val cleanSite = site.copy(
            id = cleanId,
            name = site.name.trim().take(60).ifBlank { "Platform" },
            url = safeUrl
        )
        viewModelScope.launch {
            val current = _localState.value.managedWebsites.toMutableList()
            val idx = current.indexOfFirst { it.id == cleanId }
            if (idx >= 0) current[idx] = cleanSite else current.add(cleanSite)
            prefsStore.saveManagedWebsites(current)
            _localState.update {
                it.copy(
                    managedWebsites = current,
                    infoMessage = if (latestConfig.language == "en") "Website saved!" else "ওয়েবসাইট সংরক্ষিত হয়েছে!"
                )
            }
            if (isCloudMode && isAdminUser) {
                repository.saveManagedWebsite(cleanSite).onFailure { err ->
                    _localState.update { it.copy(errorMessage = err.localizedMessage ?: "Cloud website save failed.") }
                }
            }
        }
    }

    fun deleteManagedWebsite(siteId: String) {
        viewModelScope.launch {
            val updated = _localState.value.managedWebsites.filterNot { it.id == siteId }
            prefsStore.saveManagedWebsites(updated)
            _localState.update {
                it.copy(
                    managedWebsites = updated,
                    infoMessage = if (latestConfig.language == "en") "Website removed" else "ওয়েবসাইট মুছে ফেলা হয়েছে"
                )
            }
            if (isCloudMode && isAdminUser) {
                repository.deleteManagedWebsite(siteId)
            }
        }
    }

    fun saveBotWidgetPosition(xFrac: Float, yFrac: Float) {
        viewModelScope.launch {
            prefsStore.setBotWidgetPosition(xFrac, yFrac)
        }
    }

    fun setBotWidgetVisible(visible: Boolean) {
        viewModelScope.launch {
            prefsStore.setBotWidgetVisible(visible)
            _localState.update { it.copy(botWidgetVisible = visible) }
        }
    }

    fun saveGlobalConfig(config: AdminConfigDoc) {
        val cleanTitle = config.dragonTitle.trim().take(40).ifBlank { "WINGO AI AUTO BOT" }
        val cleanUrl = config.activeWebsiteUrl.trim().take(300)
            .takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: _localState.value.activeWebsiteUrl
        val cleanDoc = config.copy(
            dragonTitle = cleanTitle,
            activeWebsiteUrl = cleanUrl
        )
        viewModelScope.launch {
            prefsStore.setDragonDesign(
                cleanDoc.dragonTheme,
                cleanDoc.dragonTitle,
                cleanDoc.panelSubtitle,
                cleanDoc.logoStyle,
                cleanDoc.accentColorHex
            )
            prefsStore.setAdminRuntimePrefs(
                activeWebsiteUrl = cleanDoc.activeWebsiteUrl,
                signalSourceMode = cleanDoc.signalSourceMode,
                aiAssistantEnabled = cleanDoc.aiAssistantEnabled,
                noticeBannerBn = cleanDoc.noticeBannerBn
            )
            prefsStore.setDualSignalSettings(
                system1Enabled = cleanDoc.system1Enabled,
                system1Offset = cleanDoc.system1Offset.toInt().coerceIn(1, 200),
                system2Enabled = cleanDoc.system2Enabled,
                activeSignalPriority = cleanDoc.activeSignalPriority,
                externalDataFormat = cleanDoc.externalDataFormat
            )
            prefsStore.setDataSourceSettings(
                historicalDataSource = cleanDoc.historicalDataSource,
                authorizedApiUrl = cleanDoc.authorizedApiUrl,
                historyAutoRefreshEnabled = cleanDoc.historyAutoRefreshEnabled
            )
            _localState.update {
                it.copy(
                    dragonThemeCode = cleanDoc.dragonTheme,
                    dragonTitle = cleanDoc.dragonTitle,
                    panelSubtitle = cleanDoc.panelSubtitle,
                    logoStyle = cleanDoc.logoStyle,
                    accentColorHex = cleanDoc.accentColorHex,
                    activeWebsiteUrl = cleanDoc.activeWebsiteUrl,
                    signalSourceMode = cleanDoc.signalSourceMode,
                    aiAssistantEnabled = cleanDoc.aiAssistantEnabled,
                    system1Enabled = cleanDoc.system1Enabled,
                    system1Offset = cleanDoc.system1Offset.toInt().coerceIn(1, 200),
                    system2Enabled = cleanDoc.system2Enabled,
                    activeSignalPriority = cleanDoc.activeSignalPriority,
                    externalDataFormat = cleanDoc.externalDataFormat,
                    historicalDataSource = cleanDoc.historicalDataSource,
                    authorizedApiUrl = cleanDoc.authorizedApiUrl,
                    historyAutoRefreshEnabled = cleanDoc.historyAutoRefreshEnabled,
                    adminConfig = cleanDoc
                )
            }
            if (isCloudMode && isAdminUser) {
                val res = repository.saveGlobalConfig(cleanDoc)
                res.onSuccess {
                    _localState.update {
                        it.copy(
                            infoMessage = if (latestConfig.language == "en") {
                                "Admin settings saved permanently to Firebase!"
                            } else {
                                "অ্যাডমিন সেটিংস স্থায়ীভাবে Firebase-এ সংরক্ষিত হয়েছে!"
                            }
                        )
                    }
                }.onFailure { err ->
                    _localState.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Failed to save cloud admin config.")
                    }
                }
            } else {
                _localState.update {
                    it.copy(
                        infoMessage = if (latestConfig.language == "en") {
                            "Saved locally! Sign in as verified Admin to sync globally."
                        } else {
                            "লোকালে সেভ হয়েছে! সবার জন্য সিঙ্ক করতে অ্যাডমিন Google সাইন ইন করুন।"
                        }
                    )
                }
            }
        }
    }

    fun updateDualSignalConfig(
        system1Enabled: Boolean,
        system1Offset: Int,
        system2Enabled: Boolean,
        activeSignalPriority: String,
        externalDataFormat: String
    ) {
        val safeOffset = system1Offset.coerceIn(1, 200)
        val safePriority = if (activeSignalPriority == "SYSTEM_2") "SYSTEM_2" else "SYSTEM_1"
        val safeFormat = if (externalDataFormat in listOf("AUTO", "JSON_OBJECT", "JSON_ARRAY", "PLAIN_TEXT")) {
            externalDataFormat
        } else "AUTO"
        viewModelScope.launch {
            prefsStore.setDualSignalSettings(
                system1Enabled = system1Enabled,
                system1Offset = safeOffset,
                system2Enabled = system2Enabled,
                activeSignalPriority = safePriority,
                externalDataFormat = safeFormat
            )
            val updatedCfg = _localState.value.adminConfig.copy(
                system1Enabled = system1Enabled,
                system1Offset = safeOffset.toLong(),
                system2Enabled = system2Enabled,
                activeSignalPriority = safePriority,
                externalDataFormat = safeFormat
            )
            _localState.update {
                it.copy(
                    system1Enabled = system1Enabled,
                    system1Offset = safeOffset,
                    system2Enabled = system2Enabled,
                    activeSignalPriority = safePriority,
                    externalDataFormat = safeFormat,
                    externalConnectionStatus = if (!system2Enabled) "DISABLED" else it.externalConnectionStatus,
                    adminConfig = updatedCfg,
                    infoMessage = if (latestConfig.language == "en") {
                        "Signal systems updated!"
                    } else {
                        "সিগন্যাল সিস্টেম সেটিংস আপডেট হয়েছে!"
                    }
                )
            }
            if (isCloudMode && isAdminUser) {
                repository.saveGlobalConfig(updatedCfg).onFailure { err ->
                    _localState.update { it.copy(errorMessage = err.localizedMessage ?: "Cloud save failed.") }
                }
            }
            if (system2Enabled) {
                refreshExternalSignalNow()
            }
            val activeSys = resolveActiveSystem(system1Enabled, system2Enabled, safePriority)
            val announceBn = when (activeSys) {
                "SYSTEM_1" -> "সিস্টেম ১ চালু রয়েছে: $safeOffset পিরিয়ড হিস্ট্রি সিগন্যাল।"
                "SYSTEM_2" -> "সিস্টেম ২ চালু রয়েছে: এক্সটার্নাল সিগন্যাল সোর্স।"
                else -> "সিস্টেম ১ এবং সিস্টেম ২ উভয়ই বন্ধ করা হয়েছে।"
            }
            val announceEn = when (activeSys) {
                "SYSTEM_1" -> "System 1 active: $safeOffset period history signal."
                "SYSTEM_2" -> "System 2 active: external signal source."
                else -> "Both System 1 and System 2 are disabled."
            }
            speakAi(announceBn, announceEn)
        }
    }

    fun updateDataSourceConfig(
        historicalDataSource: String,
        authorizedApiUrl: String,
        historyAutoRefreshEnabled: Boolean
    ) {
        val safeSource = if (historicalDataSource == "ADMIN_MANUAL") "ADMIN_MANUAL" else "AUTHORIZED_API"
        val cleanUrl = authorizedApiUrl.trim().take(300)
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            _localState.update { it.copy(errorMessage = "Authorized API URL must start with https://") }
            return
        }
        viewModelScope.launch {
            reconnectAttempt = 0
            lastMarketPollMs = 0L
            prefsStore.setDataSourceSettings(
                historicalDataSource = safeSource,
                authorizedApiUrl = cleanUrl,
                historyAutoRefreshEnabled = historyAutoRefreshEnabled
            )
            val updatedCfg = _localState.value.adminConfig.copy(
                historicalDataSource = safeSource,
                authorizedApiUrl = cleanUrl,
                historyAutoRefreshEnabled = historyAutoRefreshEnabled
            )
            _localState.update {
                it.copy(
                    historicalDataSource = safeSource,
                    authorizedApiUrl = cleanUrl,
                    historyAutoRefreshEnabled = historyAutoRefreshEnabled,
                    marketSyncStatus = if (safeSource == "AUTHORIZED_API" && cleanUrl.startsWith("https://", true)) {
                        MarketSyncStatus.CONNECTING
                    } else {
                        MarketSyncStatus.NOT_CONFIGURED
                    },
                    actualRemainingSeconds = null,
                    adminConfig = updatedCfg,
                    infoMessage = if (latestConfig.language == "en") {
                        "Data source settings saved."
                    } else {
                        "ডেটা সোর্স সেটিংস সংরক্ষিত হয়েছে।"
                    }
                )
            }
            if (isCloudMode && isAdminUser) {
                repository.saveGlobalConfig(updatedCfg).onFailure { err ->
                    _localState.update { it.copy(errorMessage = err.localizedMessage ?: "Cloud save failed.") }
                }
            }
            if (safeSource == "AUTHORIZED_API" && cleanUrl.startsWith("https://", true)) {
                pollAuthorizedMarketOnce(apiUrl = cleanUrl, forceManual = true)
            }
        }
    }

    fun triggerManualSyncNow() {
        val url = uiState.value.authorizedApiUrl.trim()
        val source = uiState.value.historicalDataSource
        if (source == "ADMIN_MANUAL") {
            refreshActiveSignalNow(silent = false)
            return
        }
        viewModelScope.launch {
            reconnectAttempt = 0
            pollAuthorizedMarketOnce(apiUrl = url, forceManual = true)
        }
    }

    fun saveHistoricalPeriodRecord(
        periodId: String,
        resultLabel: String,
        resultNumber: Long
    ) {
        val cleanId = periodId.trim().take(40)
        if (cleanId.isBlank()) {
            _localState.update { it.copy(errorMessage = "Period ID is required.") }
            return
        }
        val safeLabel = if (resultLabel.equals("BIG", ignoreCase = true)) "BIG" else "SMALL"
        val safeNum = resultNumber.coerceIn(0L, 9L)
        val newRec = HistoricalPeriodDoc(
            id = "hp_${System.currentTimeMillis()}",
            periodId = cleanId,
            resultLabel = safeLabel,
            resultNumber = safeNum,
            sequenceOrder = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val updated = (listOf(newRec) + _localState.value.historicalPeriods).take(300)
            prefsStore.saveLocalHistoricalPeriods(updated)
            _localState.update {
                it.copy(
                    historicalPeriods = updated,
                    infoMessage = if (latestConfig.language == "en") "Period $cleanId saved." else "পিরিয়ড $cleanId সংরক্ষিত হয়েছে।"
                )
            }
            if (isCloudMode && isAdminUser) {
                repository.saveHistoricalPeriod(newRec).onFailure { err ->
                    _localState.update { it.copy(errorMessage = err.localizedMessage ?: "Cloud history save failed.") }
                }
            }
        }
    }

    fun deleteHistoricalPeriodRecord(recordId: String) {
        viewModelScope.launch {
            val updated = _localState.value.historicalPeriods.filterNot { it.id == recordId }
            prefsStore.saveLocalHistoricalPeriods(updated)
            _localState.update { it.copy(historicalPeriods = updated) }
            if (isCloudMode && isAdminUser) {
                repository.deleteHistoricalPeriod(recordId)
            }
        }
    }

    fun refreshActiveSignalNow(silent: Boolean = false) {
        val snap = uiState.value
        val stamp = currentTimeString()
        when (snap.resolvedActiveSystem) {
            "SYSTEM_1" -> {
                val verified = LiveMarketPeriodSyncEngine.mergeAndVerifyHistory(
                    existing = snap.historicalPeriods,
                    incoming = emptyList(),
                    requiredOffset = snap.system1Offset
                )
                val orderedRecords = PeriodHistorySignalEngine.buildOrderedRecords(verified.mergedRecords, emptyList())
                val eval = PeriodHistorySignalEngine.evaluate(
                    enabled = true,
                    offsetRaw = snap.system1Offset,
                    currentPeriodId = snap.currentRoundId.ifBlank { "UNSYNCED" },
                    orderedCompletedHistoryNewestFirst = orderedRecords
                )
                _localState.update {
                    it.copy(
                        system1Result = eval,
                        lastSignalUpdateTime = stamp,
                        infoMessage = if (!silent) (if (latestConfig.language == "en") eval.messageEn else eval.messageBn) else it.infoMessage
                    )
                }
                if (eval.status == HistorySignalStatus.READY && eval.generatedSignal != null && _localState.value.notificationsEnabled) {
                    val key = "SYS1_${snap.currentRoundId}_${eval.sourcePeriodId}"
                    if (key != lastNotifiedPeriodKey) {
                        lastNotifiedPeriodKey = key
                        notificationHelper?.notifyNewSignal(
                            signal = eval.generatedSignal,
                            periodId = snap.currentRoundId,
                            originLabel = eval.originLabel,
                            extraNote = "Target: ${eval.sourcePeriodId}"
                        )
                    }
                }
            }
            "SYSTEM_2" -> refreshExternalSignalNow()
            else -> {
                _localState.update {
                    it.copy(
                        lastSignalUpdateTime = stamp,
                        infoMessage = if (!silent) {
                            if (latestConfig.language == "en") "Both signal systems are OFF."
                            else "সিস্টেম ১ এবং সিস্টেম ২ উভয়ই বন্ধ আছে।"
                        } else it.infoMessage
                    )
                }
            }
        }
    }

    fun refreshExternalSignalNow() {
        val feeds = uiState.value.signalFeeds
        val fmt = uiState.value.externalDataFormat
        viewModelScope.launch {
            _localState.update {
                it.copy(externalConnectionStatus = "CONNECTING", externalLastError = null)
            }
            when (val res = SignalFeedClient.fetchFromFirstEnabledFeed(feeds, fmt)) {
                is ExternalFeedFetchResult.Success -> {
                    val incoming = res.signal
                    val stamp = currentTimeString()
                    val updatedHist = (listOf(incoming) + _localState.value.externalSignalHistory).take(30)
                    _localState.update {
                        it.copy(
                            externalConnectionStatus = "CONNECTED",
                            externalLastError = null,
                            externalIncomingSignal = incoming,
                            externalSignalHistory = updatedHist,
                            lastSignalUpdateTime = stamp,
                            externalPreviewMessage = "HTTP ${res.httpCode} • ${incoming.signal} • Period: ${incoming.periodId} • ${incoming.formatUsed}"
                        )
                    }
                    if (_localState.value.notificationsEnabled) {
                        val key = "SYS2_${incoming.periodId}_${incoming.signalTime}"
                        if (key != lastNotifiedPeriodKey) {
                            lastNotifiedPeriodKey = key
                            notificationHelper?.notifyNewSignal(
                                signal = incoming.signal,
                                periodId = incoming.periodId,
                                originLabel = "SYSTEM 2 • ${incoming.sourceName}",
                                extraNote = "Time ${incoming.signalTime}"
                            )
                        }
                    }
                    speakAi(
                        bnText = "সিস্টেম ২ এক্সটার্নাল সিগন্যাল আপডেট: ${incoming.signal}, পিরিয়ড ${incoming.periodId}।",
                        enText = "System 2 external signal updated: ${incoming.signal}, period ${incoming.periodId}."
                    )
                }
                is ExternalFeedFetchResult.Failure -> {
                    _localState.update {
                        it.copy(
                            externalConnectionStatus = "ERROR",
                            externalLastError = res.errorMessage,
                            lastSignalUpdateTime = currentTimeString(),
                            externalPreviewMessage = "ERROR: ${res.errorMessage}"
                        )
                    }
                }
            }
        }
    }

    fun saveSignalBotPosition(xFrac: Float, yFrac: Float) {
        viewModelScope.launch {
            prefsStore.setSignalBotPosition(xFrac, yFrac)
        }
    }

    fun setSignalBotVisible(visible: Boolean) {
        viewModelScope.launch {
            prefsStore.setSignalBotVisible(visible)
            _localState.update { it.copy(signalBotVisible = visible) }
        }
    }

    fun setSignalBotExpanded(expanded: Boolean) {
        viewModelScope.launch {
            prefsStore.setSignalBotExpanded(expanded)
            _localState.update { it.copy(signalBotExpanded = expanded) }
        }
    }

    fun saveAutoBotPosition(xFrac: Float, yFrac: Float) {
        viewModelScope.launch {
            prefsStore.setAutoBotPosition(xFrac, yFrac)
        }
    }

    fun setAutoBotVisible(visible: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoBotVisible(visible)
            _localState.update { it.copy(autoBotVisible = visible) }
        }
    }

    fun setAutoBotExpanded(expanded: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoBotExpanded(expanded)
            _localState.update { it.copy(autoBotExpanded = expanded) }
        }
    }

    fun previewSignalFeed(feed: SignalFeedDoc) {
        val fmt = uiState.value.externalDataFormat
        viewModelScope.launch {
            _localState.update { it.copy(externalPreviewMessage = "Testing ${feed.name}...") }
            when (val res = SignalFeedClient.testSingleFeed(feed, fmt)) {
                is ExternalFeedFetchResult.Success -> {
                    val sig = res.signal
                    val updatedHist = (listOf(sig) + _localState.value.externalSignalHistory).take(30)
                    _localState.update {
                        it.copy(
                            externalConnectionStatus = "CONNECTED",
                            externalLastError = null,
                            externalIncomingSignal = sig,
                            externalSignalHistory = updatedHist,
                            externalPreviewMessage = "OK (HTTP ${res.httpCode}): ${sig.signal} | Period ${sig.periodId} | Time ${sig.signalTime} | ${sig.formatUsed}"
                        )
                    }
                }
                is ExternalFeedFetchResult.Failure -> {
                    _localState.update {
                        it.copy(
                            externalConnectionStatus = "ERROR",
                            externalLastError = res.errorMessage,
                            externalPreviewMessage = "FAILED: ${res.errorMessage}"
                        )
                    }
                }
            }
        }
    }

    fun setExternalWidgetVisible(visible: Boolean) {
        _localState.update { it.copy(externalWidgetVisible = visible) }
    }

    fun saveSignalFeed(feed: SignalFeedDoc) {
        val safeUrl = feed.feedUrl.trim().take(300)
        if (!safeUrl.startsWith("https://", ignoreCase = true)) {
            _localState.update { it.copy(errorMessage = "External feed URL must start with https://") }
            return
        }
        val cleanId = feed.id.ifBlank { "feed_${System.currentTimeMillis()}" }
        val cleanFeed = feed.copy(
            id = cleanId,
            name = feed.name.trim().take(60).ifBlank { "External Feed" },
            feedUrl = safeUrl
        )
        viewModelScope.launch {
            val current = _localState.value.signalFeeds.toMutableList()
            val idx = current.indexOfFirst { it.id == cleanId }
            if (idx >= 0) current[idx] = cleanFeed else current.add(cleanFeed)
            prefsStore.saveLocalSignalFeeds(current)
            _localState.update {
                it.copy(
                    signalFeeds = current,
                    infoMessage = if (latestConfig.language == "en") "Signal feed saved." else "এক্সটার্নাল সিগন্যাল ফিড সংরক্ষিত হয়েছে।"
                )
            }
            if (isCloudMode && isAdminUser) {
                repository.saveSignalFeed(cleanFeed).onFailure { err ->
                    _localState.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Failed to sync signal feed to Firebase.")
                    }
                }
            }
        }
    }

    fun deleteSignalFeed(feedId: String) {
        viewModelScope.launch {
            val updated = _localState.value.signalFeeds.filterNot { it.id == feedId }
            prefsStore.saveLocalSignalFeeds(updated)
            _localState.update {
                it.copy(
                    signalFeeds = updated,
                    infoMessage = if (latestConfig.language == "en") "Signal feed removed." else "সিগন্যাল ফিড মুছে ফেলা হয়েছে।"
                )
            }
            if (isCloudMode && isAdminUser) {
                repository.deleteSignalFeed(feedId).onFailure { err ->
                    _localState.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Failed to delete cloud signal feed.")
                    }
                }
            }
        }
    }

    fun clearError() {
        _localState.update { it.copy(errorMessage = null) }
    }

    fun clearInfo() {
        _localState.update { it.copy(infoMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        marketSyncJob?.cancel()
        soundFeedback.release()
        voiceAnnouncer.release()
    }
}
