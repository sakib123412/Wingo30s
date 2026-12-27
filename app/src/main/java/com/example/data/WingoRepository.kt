package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WingoRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    fun observeUserConfig(userId: String): Flow<UserConfig?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRounds(userId: String, limit: Long = 100L): Flow<List<SimRound>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/rounds"
        emitAll(
            db.collection("users").document(userId).collection("rounds")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SimRound::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeChatMessages(userId: String, limit: Long = 120L): Flow<List<ChatMessageDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/chatMessages"
        emitAll(
            db.collection("users").document(userId).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(limit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserConfigExists(
        defaultLanguage: String = "bn",
        defaultDarkTheme: Boolean = true,
        defaultSoundEnabled: Boolean = true
    ): Result<UserConfig> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                val cfg = existingSnap.toObject(
                    UserConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (cfg != null) return Result.success(cfg)
            }
            val safeLang = if (defaultLanguage == "en") "en" else "bn"
            val payload = mapOf(
                "userId" to uid,
                "initialBet" to 1.0,
                "maxSteps" to 7L,
                "multiplier" to 2.0,
                "resetAmount" to 1.0,
                "maxBetLimit" to 500.0,
                "stopLossLimit" to 200.0,
                "takeProfitLimit" to 300.0,
                "virtualBalance" to 1000.0,
                "startingBalance" to 1000.0,
                "language" to safeLang,
                "darkTheme" to defaultDarkTheme,
                "soundEnabled" to defaultSoundEnabled,
                "selectedPlatform" to "DKWIN",
                "currentStep" to 1L,
                "totalBets" to 0L,
                "totalWins" to 0L,
                "totalLosses" to 0L,
                "netProfitLoss" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                UserConfig(
                    id = uid,
                    userId = uid,
                    language = safeLang,
                    darkTheme = defaultDarkTheme,
                    soundEnabled = defaultSoundEnabled
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateConfigFields(updates: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val allowed = setOf(
                "initialBet", "maxSteps", "multiplier", "resetAmount",
                "maxBetLimit", "stopLossLimit", "takeProfitLimit", "virtualBalance",
                "startingBalance", "language", "darkTheme", "soundEnabled",
                "selectedPlatform", "currentStep", "totalBets", "totalWins",
                "totalLosses", "netProfitLoss"
            )
            val filtered = updates.filterKeys { it in allowed }.toMutableMap()
            filtered["updatedAt"] = FieldValue.serverTimestamp()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(filtered).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordRoundAndUpdateStats(
        round: SimRound,
        newBalance: Double,
        newStep: Long,
        newTotalBets: Long,
        newTotalWins: Long,
        newTotalLosses: Long,
        newNetProfitLoss: Double
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val roundRef = userRef.collection("rounds").document()
            docPath = roundRef.path

            val safeRoundId = round.roundId.take(40).ifBlank { "SIM-${System.currentTimeMillis()}" }
            val safeReason = round.aiReason.take(500)
            val safeSignal = if (round.signal == "BIG") "BIG" else "SMALL"
            val safeResultLabel = if (round.resultLabel == "BIG") "BIG" else "SMALL"
            val safeOutcome = if (round.outcome == "WIN") "WIN" else "LOSS"
            val safeMode = if (round.mode == "AUTO") "AUTO" else "MANUAL"

            val roundPayload = mapOf(
                "roundId" to safeRoundId,
                "signal" to safeSignal,
                "confidence" to round.confidence.coerceIn(0L, 100L),
                "betAmount" to round.betAmount.coerceIn(0.1, 1_000_000.0),
                "resultNumber" to round.resultNumber.coerceIn(0L, 9L),
                "resultLabel" to safeResultLabel,
                "outcome" to safeOutcome,
                "stepNumber" to round.stepNumber.coerceIn(1L, 20L),
                "balanceAfter" to newBalance.coerceIn(0.0, 100_000_000.0),
                "profitDelta" to round.profitDelta.coerceIn(-1_000_000.0, 1_000_000.0),
                "aiReason" to safeReason,
                "mode" to safeMode,
                "dataSource" to "SIMULATED",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val configUpdates = mapOf(
                "virtualBalance" to newBalance.coerceIn(0.0, 100_000_000.0),
                "currentStep" to newStep.coerceIn(1L, 20L),
                "totalBets" to newTotalBets.coerceIn(0L, 10_000_000L),
                "totalWins" to newTotalWins.coerceIn(0L, 10_000_000L),
                "totalLosses" to newTotalLosses.coerceIn(0L, 10_000_000L),
                "netProfitLoss" to newNetProfitLoss.coerceIn(-100_000_000.0, 100_000_000.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(roundRef, roundPayload)
            batch.update(userRef, configUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(
        sender: String,
        text: String,
        roundContext: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatMessages"
        return try {
            val uid = requireUserId()
            val safeText = text.trim().take(4000)
            if (safeText.isEmpty()) return Result.success(Unit)
            val safeSender = if (sender == "USER") "USER" else "AI"
            val ref = db.collection("users").document(uid).collection("chatMessages").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "sender" to safeSender,
                "text" to safeText,
                "roundContext" to roundContext?.take(64)?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetSimulation(startingBalance: Double): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val safeStart = startingBalance.coerceIn(1.0, 100_000_000.0)

            // Reset config counters first
            userRef.update(
                mapOf(
                    "virtualBalance" to safeStart,
                    "startingBalance" to safeStart,
                    "currentStep" to 1L,
                    "totalBets" to 0L,
                    "totalWins" to 0L,
                    "totalLosses" to 0L,
                    "netProfitLoss" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Clear rounds in batches of 400
            val roundsSnap = userRef.collection("rounds").limit(400).get().await()
            if (!roundsSnap.isEmpty) {
                val batch = db.batch()
                roundsSnap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatMessages"
        return try {
            val uid = requireUserId()
            val chatRef = db.collection("users").document(uid).collection("chatMessages")
            val snap = chatRef.limit(400).get().await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeGlobalConfig(): Flow<AdminConfigDoc?> = flow {
        val path = "appConfig/global"
        emitAll(
            db.collection("appConfig").document("global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            AdminConfigDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveGlobalConfig(config: AdminConfigDoc): Result<Unit> {
        val path = "appConfig/global"
        return try {
            requireUserId()
            val safeTheme = if (config.dragonTheme in listOf("ELECTRIC_BLUE", "NEON_PURPLE", "EMERALD_JADE", "SOLAR_GOLD")) {
                config.dragonTheme
            } else "ELECTRIC_BLUE"
            val safeLogo = if (config.logoStyle in listOf("DRAGON", "BOLT", "SHIELD", "CROWN")) {
                config.logoStyle
            } else "DRAGON"
            val safeSource = if (config.signalSourceMode in listOf("SIMULATED_LOCAL", "AUTHORIZED_FEED", "GEMINI_AI")) {
                config.signalSourceMode
            } else "SIMULATED_LOCAL"
            val safePriority = if (config.activeSignalPriority == "SYSTEM_2") "SYSTEM_2" else "SYSTEM_1"
            val safeFormat = if (config.externalDataFormat in listOf("AUTO", "JSON_OBJECT", "JSON_ARRAY", "PLAIN_TEXT")) {
                config.externalDataFormat
            } else "AUTO"
            val safeHistorySource = if (config.historicalDataSource == "ADMIN_MANUAL") {
                "ADMIN_MANUAL"
            } else "AUTHORIZED_API"
            val cleanAuthorizedUrl = config.authorizedApiUrl.trim().take(300).let {
                if (it.isEmpty() || it.startsWith("https://", ignoreCase = true)) it else ""
            }
            val payload = mapOf(
                "dragonTheme" to safeTheme,
                "dragonTitle" to config.dragonTitle.trim().take(40).ifBlank { "WINGO AI AUTO BOT" },
                "panelSubtitle" to config.panelSubtitle.trim().take(80),
                "logoStyle" to safeLogo,
                "accentColorHex" to config.accentColorHex.trim().take(16),
                "defaultPlatform" to if (config.defaultPlatform == "HGNICE") "HGNICE" else "DKWIN",
                "activeWebsiteUrl" to config.activeWebsiteUrl.trim().take(300),
                "signalSourceMode" to safeSource,
                "system1Enabled" to config.system1Enabled,
                "system1Offset" to config.system1Offset.coerceIn(1L, 200L),
                "system2Enabled" to config.system2Enabled,
                "activeSignalPriority" to safePriority,
                "externalDataFormat" to safeFormat,
                "historicalDataSource" to safeHistorySource,
                "authorizedApiUrl" to cleanAuthorizedUrl,
                "historyAutoRefreshEnabled" to config.historyAutoRefreshEnabled,
                "aiAssistantEnabled" to config.aiAssistantEnabled,
                "aiDefaultLang" to if (config.aiDefaultLang == "en") "en" else "bn",
                "simulationEnabled" to config.simulationEnabled,
                "noticeBannerBn" to config.noticeBannerBn.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("appConfig").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeManagedWebsites(): Flow<List<ManagedWebsiteDoc>> = flow {
        val path = "websites"
        emitAll(
            db.collection("websites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ManagedWebsiteDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveManagedWebsite(site: ManagedWebsiteDoc): Result<Unit> {
        var path = "websites"
        return try {
            requireUserId()
            val safeUrl = site.url.trim().take(300)
            require(safeUrl.startsWith("https://", ignoreCase = true)) {
                "Website URL must start with https://"
            }
            val ref = if (site.id.isNotBlank() && site.id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                db.collection("websites").document(site.id)
            } else {
                db.collection("websites").document()
            }
            path = ref.path
            val payload = mapOf(
                "name" to site.name.trim().take(60).ifBlank { "Platform" },
                "url" to safeUrl,
                "enabled" to site.enabled,
                "isDefault" to site.isDefault,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteManagedWebsite(siteId: String): Result<Unit> {
        val path = "websites/$siteId"
        return try {
            requireUserId()
            db.collection("websites").document(siteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(limit: Long = 50L): Flow<List<UserConfig>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .limit(limit)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSignalFeeds(): Flow<List<SignalFeedDoc>> = flow {
        val path = "signalFeeds"
        emitAll(
            db.collection("signalFeeds")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SignalFeedDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSignalFeed(feed: SignalFeedDoc): Result<Unit> {
        var path = "signalFeeds"
        return try {
            requireUserId()
            val ref = if (feed.id.isNotBlank()) {
                db.collection("signalFeeds").document(feed.id)
            } else {
                db.collection("signalFeeds").document()
            }
            path = ref.path
            val payload = mapOf(
                "name" to feed.name.trim().take(60),
                "feedUrl" to feed.feedUrl.trim().take(300),
                "accessMode" to if (feed.accessMode == "API_HEADER_REF") "API_HEADER_REF" else "PUBLIC",
                "headerRefName" to feed.headerRefName.trim().take(60),
                "enabled" to feed.enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSignalFeed(feedId: String): Result<Unit> {
        val path = "signalFeeds/$feedId"
        return try {
            requireUserId()
            db.collection("signalFeeds").document(feedId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeHistoricalPeriods(limit: Long = 200L): Flow<List<HistoricalPeriodDoc>> = flow {
        val path = "historicalPeriods"
        emitAll(
            db.collection("historicalPeriods")
                .orderBy("sequenceOrder", Query.Direction.DESCENDING)
                .limit(limit)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        HistoricalPeriodDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveHistoricalPeriod(record: HistoricalPeriodDoc): Result<Unit> {
        var path = "historicalPeriods"
        return try {
            requireUserId()
            val cleanPeriod = record.periodId.trim().take(40)
            require(cleanPeriod.isNotBlank()) { "Period ID cannot be blank" }
            val safeLabel = if (record.resultLabel.equals("BIG", ignoreCase = true)) "BIG" else "SMALL"
            val ref = if (record.id.isNotBlank() && record.id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                db.collection("historicalPeriods").document(record.id)
            } else {
                db.collection("historicalPeriods").document()
            }
            path = ref.path
            val payload = mapOf(
                "periodId" to cleanPeriod,
                "resultLabel" to safeLabel,
                "resultNumber" to record.resultNumber.coerceIn(0L, 9L),
                "sequenceOrder" to record.sequenceOrder.coerceIn(0L, 100_000_000_000_000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHistoricalPeriod(recordId: String): Result<Unit> {
        val path = "historicalPeriods/$recordId"
        return try {
            requireUserId()
            db.collection("historicalPeriods").document(recordId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
