package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiSignalRepository
import com.example.data.LocalPrefsStore
import com.example.data.LocalWingoStore
import com.example.data.SignalNotificationHelper
import com.example.data.SoundFeedback
import com.example.data.VoiceAnnouncer
import com.example.data.WingoRepository
import com.example.data.configureAppCheck
import com.example.ui.WingoViewModel
import com.example.ui.auth.PasscodeLockScreen
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.screens.HomeWebOverlayScreen
import com.example.ui.theme.WingoAiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            WingoAppRoot()
        }
    }
}

@Composable
private fun WingoAppRoot() {
    val context = LocalContext.current
    val prefsStore = remember { LocalPrefsStore(context.applicationContext) }
    val localDarkTheme by prefsStore.darkThemeFlow.collectAsStateWithLifecycle(initialValue = true)
    val localLanguage by prefsStore.languageFlow.collectAsStateWithLifecycle(initialValue = "bn")

    var isUnlocked by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    WingoAiTheme(darkTheme = localDarkTheme) {
        if (!isUnlocked) {
            PasscodeLockScreen(
                isBengali = localLanguage != "en",
                onUnlocked = { isUnlocked = true }
            )
        } else {
            val isAdminUser = currentUser?.email?.equals("pkboss112211@gmail.com", ignoreCase = true) == true &&
                currentUser?.isEmailVerified == true
            val activeKey = "${currentUser?.uid ?: "local_passcode_mode"}_$isAdminUser"
            key(activeKey) {
                MainWingoShell(
                    userId = currentUser?.uid,
                    userEmail = currentUser?.email,
                    isAdminUser = isAdminUser,
                    prefsStore = prefsStore,
                    onLockApp = { isUnlocked = false },
                    onCloudUserChanged = { currentUser = Firebase.auth.currentUser }
                )
            }
        }
    }
}

@Composable
private fun MainWingoShell(
    userId: String?,
    userEmail: String?,
    isAdminUser: Boolean,
    prefsStore: LocalPrefsStore,
    onLockApp: () -> Unit,
    onCloudUserChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val vmKey = "${userId ?: "local_passcode_mode"}_$isAdminUser"

    val viewModel: WingoViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                WingoViewModel(
                    userId = userId,
                    isAdminUser = isAdminUser,
                    repository = WingoRepository(context.applicationContext),
                    localStore = LocalWingoStore(context.applicationContext),
                    aiRepository = AiSignalRepository(),
                    prefsStore = prefsStore,
                    soundFeedback = SoundFeedback(),
                    voiceAnnouncer = VoiceAnnouncer(context.applicationContext),
                    notificationHelper = SignalNotificationHelper(context.applicationContext)
                )
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppLifecycleChanged(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppLifecycleChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    LaunchedEffect(state.infoMessage) {
        val msg = state.infoMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearInfo()
        }
    }

    val handleGoogleSignIn: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onCloudUserChanged,
            onAuthError = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
            scope = scope
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeWebOverlayScreen(
            state = state,
            userEmail = userEmail,
            onStartAutoBet = viewModel::startAutoBet,
            onPauseAutoBet = viewModel::pauseAutoBet,
            onResumeAutoBet = viewModel::resumeAutoBet,
            onStopAutoBet = viewModel::stopAutoBet,
            onSimulateSingleRound = viewModel::simulateSingleRound,
            onAskGeminiAnalysis = viewModel::requestGeminiSignalAnalysis,
            onSendChatMessage = viewModel::sendChatMessage,
            onClearChat = viewModel::clearChatHistory,
            onSaveStepConfig = viewModel::saveStepMakerConfig,
            onSelectPlatform = viewModel::selectPlatform,
            onToggleTheme = viewModel::updateDarkTheme,
            onToggleSound = viewModel::updateSoundEnabled,
            onToggleVoice = viewModel::updateVoiceEnabled,
            onSpeakNow = viewModel::announceCurrentStatus,
            onSelectLanguage = viewModel::updateLanguage,
            onResetSimulation = viewModel::resetSimulation,
            onLockApp = {
                viewModel.stopAutoBet()
                onLockApp()
            },
            onOptionalGoogleSignIn = handleGoogleSignIn,
            onSignOut = {
                viewModel.stopAutoBet()
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onCloudUserChanged
                )
            },
            isAdminSignedIn = isAdminUser,
            adminEmail = if (isAdminUser) userEmail else null,
            onCompleteRegistration = viewModel::completeRegistration,
            onAdminGoogleSignIn = handleGoogleSignIn,
            onSaveGlobalConfig = viewModel::saveGlobalConfig,
            onSaveWebsite = viewModel::saveManagedWebsite,
            onDeleteWebsite = viewModel::deleteManagedWebsite,
            onSetActiveWebsiteUrl = viewModel::setActiveWebsiteUrl,
            onSaveSignalFeed = viewModel::saveSignalFeed,
            onDeleteSignalFeed = viewModel::deleteSignalFeed,
            onPreviewSignalFeed = viewModel::previewSignalFeed,
            onRefreshExternalNow = { viewModel.refreshActiveSignalNow(silent = false) },
            onUpdateDualSignalConfig = viewModel::updateDualSignalConfig,
            onSaveHistoricalPeriod = viewModel::saveHistoricalPeriodRecord,
            onDeleteHistoricalPeriod = viewModel::deleteHistoricalPeriodRecord,
            onUpdateDataSourceConfig = viewModel::updateDataSourceConfig,
            onManualSyncNow = viewModel::triggerManualSyncNow,
            onSetExternalWidgetVisible = viewModel::setExternalWidgetVisible,
            onPreviewDragonDesign = viewModel::previewDragonDesign,
            onSaveBotWidgetPosition = viewModel::saveBotWidgetPosition,
            onSetBotWidgetVisible = viewModel::setBotWidgetVisible,
            onSaveSignalBotPosition = viewModel::saveSignalBotPosition,
            onSetSignalBotVisible = viewModel::setSignalBotVisible,
            onSetSignalBotExpanded = viewModel::setSignalBotExpanded,
            onSaveAutoBotPosition = viewModel::saveAutoBotPosition,
            onSetAutoBotVisible = viewModel::setAutoBotVisible,
            onSetAutoBotExpanded = viewModel::setAutoBotExpanded,
            onActivePageChanged = viewModel::onActivePageChanged
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
