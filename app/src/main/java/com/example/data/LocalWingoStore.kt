package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.localWingoData: DataStore<Preferences> by preferencesDataStore(name = "wingo_local_data")

class LocalWingoStore(private val context: Context) {

    private object Keys {
        val CONFIG_JSON = stringPreferencesKey("config_json")
        val ROUNDS_JSON = stringPreferencesKey("rounds_json")
        val CHAT_JSON = stringPreferencesKey("chat_json")
    }

    val configFlow: Flow<UserConfig?> = context.localWingoData.data.map { prefs ->
        val raw = prefs[Keys.CONFIG_JSON] ?: return@map null
        runCatching { decodeConfig(JSONObject(raw)) }.getOrNull()
    }

    val roundsFlow: Flow<List<SimRound>> = context.localWingoData.data.map { prefs ->
        val raw = prefs[Keys.ROUNDS_JSON] ?: return@map emptyList()
        runCatching { decodeRounds(JSONArray(raw)) }.getOrElse { emptyList() }
    }

    val chatFlow: Flow<List<ChatMessageDoc>> = context.localWingoData.data.map { prefs ->
        val raw = prefs[Keys.CHAT_JSON] ?: return@map emptyList()
        runCatching { decodeChat(JSONArray(raw)) }.getOrElse { emptyList() }
    }

    suspend fun ensureConfigExists(
        defaultLanguage: String,
        defaultDarkTheme: Boolean,
        defaultSoundEnabled: Boolean
    ): Result<UserConfig> = runCatching {
        val existing = configFlow.first()
        if (existing != null) return@runCatching existing
        val initial = UserConfig(
            id = "local",
            userId = "local",
            language = if (defaultLanguage == "en") "en" else "bn",
            darkTheme = defaultDarkTheme,
            soundEnabled = defaultSoundEnabled
        )
        saveConfig(initial)
        initial
    }

    suspend fun updateConfigFields(updates: Map<String, Any>): Result<Unit> = runCatching {
        val current = configFlow.first() ?: UserConfig(id = "local", userId = "local")
        val updated = current.copy(
            initialBet = (updates["initialBet"] as? Number)?.toDouble() ?: current.initialBet,
            maxSteps = (updates["maxSteps"] as? Number)?.toLong() ?: current.maxSteps,
            multiplier = (updates["multiplier"] as? Number)?.toDouble() ?: current.multiplier,
            resetAmount = (updates["resetAmount"] as? Number)?.toDouble() ?: current.resetAmount,
            maxBetLimit = (updates["maxBetLimit"] as? Number)?.toDouble() ?: current.maxBetLimit,
            stopLossLimit = (updates["stopLossLimit"] as? Number)?.toDouble() ?: current.stopLossLimit,
            takeProfitLimit = (updates["takeProfitLimit"] as? Number)?.toDouble() ?: current.takeProfitLimit,
            virtualBalance = (updates["virtualBalance"] as? Number)?.toDouble() ?: current.virtualBalance,
            startingBalance = (updates["startingBalance"] as? Number)?.toDouble() ?: current.startingBalance,
            language = (updates["language"] as? String) ?: current.language,
            darkTheme = (updates["darkTheme"] as? Boolean) ?: current.darkTheme,
            soundEnabled = (updates["soundEnabled"] as? Boolean) ?: current.soundEnabled,
            selectedPlatform = (updates["selectedPlatform"] as? String) ?: current.selectedPlatform,
            currentStep = (updates["currentStep"] as? Number)?.toLong() ?: current.currentStep,
            totalBets = (updates["totalBets"] as? Number)?.toLong() ?: current.totalBets,
            totalWins = (updates["totalWins"] as? Number)?.toLong() ?: current.totalWins,
            totalLosses = (updates["totalLosses"] as? Number)?.toLong() ?: current.totalLosses,
            netProfitLoss = (updates["netProfitLoss"] as? Number)?.toDouble() ?: current.netProfitLoss
        )
        saveConfig(updated)
    }

    suspend fun recordRoundAndUpdateStats(
        round: SimRound,
        newBalance: Double,
        newStep: Long,
        newTotalBets: Long,
        newTotalWins: Long,
        newTotalLosses: Long,
        newNetProfitLoss: Double
    ): Result<Unit> = runCatching {
        val current = configFlow.first() ?: UserConfig(id = "local", userId = "local")
        val updatedCfg = current.copy(
            virtualBalance = newBalance,
            currentStep = newStep,
            totalBets = newTotalBets,
            totalWins = newTotalWins,
            totalLosses = newTotalLosses,
            netProfitLoss = newNetProfitLoss
        )
        val roundWithId = round.copy(id = "local_${System.nanoTime()}")
        val existingRounds = roundsFlow.first()
        val updatedRounds = (listOf(roundWithId) + existingRounds).take(200)

        context.localWingoData.edit { prefs ->
            prefs[Keys.CONFIG_JSON] = encodeConfig(updatedCfg).toString()
            prefs[Keys.ROUNDS_JSON] = encodeRounds(updatedRounds).toString()
        }
    }

    suspend fun addChatMessage(
        sender: String,
        text: String,
        roundContext: String?
    ): Result<Unit> = runCatching {
        val existing = chatFlow.first()
        val doc = ChatMessageDoc(
            id = "msg_${System.nanoTime()}",
            sender = if (sender == "USER") "USER" else "AI",
            text = text.trim().take(4000),
            roundContext = roundContext?.take(64)
        )
        val updated = (existing + doc).takeLast(120)
        context.localWingoData.edit { prefs ->
            prefs[Keys.CHAT_JSON] = encodeChat(updated).toString()
        }
    }

    suspend fun resetSimulation(startingBalance: Double): Result<Unit> = runCatching {
        val current = configFlow.first() ?: UserConfig(id = "local", userId = "local")
        val safeStart = startingBalance.coerceIn(1.0, 100_000_000.0)
        val resetCfg = current.copy(
            virtualBalance = safeStart,
            startingBalance = safeStart,
            currentStep = 1L,
            totalBets = 0L,
            totalWins = 0L,
            totalLosses = 0L,
            netProfitLoss = 0.0
        )
        context.localWingoData.edit { prefs ->
            prefs[Keys.CONFIG_JSON] = encodeConfig(resetCfg).toString()
            prefs[Keys.ROUNDS_JSON] = "[]"
        }
    }

    suspend fun clearChatHistory(): Result<Unit> = runCatching {
        context.localWingoData.edit { prefs ->
            prefs[Keys.CHAT_JSON] = "[]"
        }
    }

    private suspend fun saveConfig(config: UserConfig) {
        context.localWingoData.edit { prefs ->
            prefs[Keys.CONFIG_JSON] = encodeConfig(config).toString()
        }
    }

    private fun encodeConfig(c: UserConfig): JSONObject = JSONObject().apply {
        put("initialBet", c.initialBet)
        put("maxSteps", c.maxSteps)
        put("multiplier", c.multiplier)
        put("resetAmount", c.resetAmount)
        put("maxBetLimit", c.maxBetLimit)
        put("stopLossLimit", c.stopLossLimit)
        put("takeProfitLimit", c.takeProfitLimit)
        put("virtualBalance", c.virtualBalance)
        put("startingBalance", c.startingBalance)
        put("language", c.language)
        put("darkTheme", c.darkTheme)
        put("soundEnabled", c.soundEnabled)
        put("selectedPlatform", c.selectedPlatform)
        put("currentStep", c.currentStep)
        put("totalBets", c.totalBets)
        put("totalWins", c.totalWins)
        put("totalLosses", c.totalLosses)
        put("netProfitLoss", c.netProfitLoss)
    }

    private fun decodeConfig(j: JSONObject): UserConfig = UserConfig(
        id = "local",
        userId = "local",
        initialBet = j.optDouble("initialBet", 1.0),
        maxSteps = j.optLong("maxSteps", 7L),
        multiplier = j.optDouble("multiplier", 2.0),
        resetAmount = j.optDouble("resetAmount", 1.0),
        maxBetLimit = j.optDouble("maxBetLimit", 500.0),
        stopLossLimit = j.optDouble("stopLossLimit", 200.0),
        takeProfitLimit = j.optDouble("takeProfitLimit", 300.0),
        virtualBalance = j.optDouble("virtualBalance", 1000.0),
        startingBalance = j.optDouble("startingBalance", 1000.0),
        language = j.optString("language", "bn"),
        darkTheme = j.optBoolean("darkTheme", true),
        soundEnabled = j.optBoolean("soundEnabled", true),
        selectedPlatform = j.optString("selectedPlatform", "DKWIN"),
        currentStep = j.optLong("currentStep", 1L),
        totalBets = j.optLong("totalBets", 0L),
        totalWins = j.optLong("totalWins", 0L),
        totalLosses = j.optLong("totalLosses", 0L),
        netProfitLoss = j.optDouble("netProfitLoss", 0.0)
    )

    private fun encodeRounds(list: List<SimRound>): JSONArray = JSONArray().apply {
        list.forEach { r ->
            put(
                JSONObject().apply {
                    put("id", r.id)
                    put("roundId", r.roundId)
                    put("signal", r.signal)
                    put("confidence", r.confidence)
                    put("betAmount", r.betAmount)
                    put("resultNumber", r.resultNumber)
                    put("resultLabel", r.resultLabel)
                    put("outcome", r.outcome)
                    put("stepNumber", r.stepNumber)
                    put("balanceAfter", r.balanceAfter)
                    put("profitDelta", r.profitDelta)
                    put("aiReason", r.aiReason)
                    put("mode", r.mode)
                    put("dataSource", r.dataSource)
                }
            )
        }
    }

    private fun decodeRounds(arr: JSONArray): List<SimRound> = buildList {
        for (i in 0 until arr.length()) {
            val j = arr.optJSONObject(i) ?: continue
            add(
                SimRound(
                    id = j.optString("id", "local_$i"),
                    roundId = j.optString("roundId", "SIM-$i"),
                    signal = j.optString("signal", "BIG"),
                    confidence = j.optLong("confidence", 55L),
                    betAmount = j.optDouble("betAmount", 1.0),
                    resultNumber = j.optLong("resultNumber", 0L),
                    resultLabel = j.optString("resultLabel", "SMALL"),
                    outcome = j.optString("outcome", "LOSS"),
                    stepNumber = j.optLong("stepNumber", 1L),
                    balanceAfter = j.optDouble("balanceAfter", 1000.0),
                    profitDelta = j.optDouble("profitDelta", 0.0),
                    aiReason = j.optString("aiReason", ""),
                    mode = j.optString("mode", "MANUAL"),
                    dataSource = j.optString("dataSource", "SIMULATED")
                )
            )
        }
    }

    private fun encodeChat(list: List<ChatMessageDoc>): JSONArray = JSONArray().apply {
        list.forEach { m ->
            put(
                JSONObject().apply {
                    put("id", m.id)
                    put("sender", m.sender)
                    put("text", m.text)
                    if (!m.roundContext.isNullOrBlank()) put("roundContext", m.roundContext)
                }
            )
        }
    }

    private fun decodeChat(arr: JSONArray): List<ChatMessageDoc> = buildList {
        for (i in 0 until arr.length()) {
            val j = arr.optJSONObject(i) ?: continue
            add(
                ChatMessageDoc(
                    id = j.optString("id", "msg_$i"),
                    sender = j.optString("sender", "AI"),
                    text = j.optString("text", ""),
                    roundContext = j.optString("roundContext").takeIf { it.isNotBlank() }
                )
            )
        }
    }
}
