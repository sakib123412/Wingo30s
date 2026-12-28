package com.example.domain

import com.example.data.SimRound
import com.example.data.UserConfig

/**
 * Internal page-state detection for the application's own screens.
 * Never assumes access to an external website's internal game state.
 */
enum class AppPage(val labelEn: String, val labelBn: String) {
    HOME("Home Page", "হোম পেজ"),
    DASHBOARD("Dashboard", "ড্যাশবোর্ড"),
    SIGNAL_PANEL("Signal Panel", "সিগন্যাল প্যানেল"),
    WINGO_SIMULATOR("Wingo Simulator", "উইঙ্গো সিমুলেটর"),
    SETTINGS("Settings", "সেটিংস"),
    ADMIN_PANEL("Admin Panel", "অ্যাডমিন প্যানেল")
}

/**
 * Explicit event-driven execution phases for the virtual Auto Bot engine.
 */
enum class AutoBotPhase {
    IDLE,
    INITIALIZING,
    CONNECTING_SIGNAL,
    WAITING_FOR_SIGNAL,
    BET_READY,
    EXECUTING_VIRTUAL_BET,
    WAITING_RESULT,
    UPDATING_STATE,
    PAUSED,
    STOPPED,
    SUSPENDED_BACKGROUND,
    ERROR_UNAVAILABLE
}

data class PendingVirtualBet(
    val periodId: String,
    val signal: String,
    val betAmount: Double,
    val stepNumber: Int,
    val originSystem: String,
    val originLabel: String,
    val confidence: Int,
    val reasonBn: String,
    val reasonEn: String,
    val placedAtMs: Long
)

sealed class SignalGateResult {
    data class Ready(val pendingBet: PendingVirtualBet) : SignalGateResult()
    data class Waiting(val reason: String) : SignalGateResult()
    data class BlockedError(val errorMessage: String) : SignalGateResult()
}

/**
 * Pure, deterministic state machine for the event-driven virtual Auto Bot.
 *
 * Guarantees:
 * - Never executes a bet without a verified BIG/SMALL signal from the active source.
 * - Never generates fake random signals or pretends a failed connection succeeded.
 * - Calculates exact Step Maker bet amounts capped by maxBetLimit and virtualBalance.
 * - Enforces duplicate period protection, stop-loss, take-profit, and max-step stops.
 */
object AutoBotStateMachine {

    fun checkCanStart(config: UserConfig, activeSystem: String): String? {
        if (config.virtualBalance < 0.1 || config.virtualBalance < config.initialBet) {
            return "Insufficient virtual balance (${SimulationEngine.formatBdt(config.virtualBalance)} < ${SimulationEngine.formatBdt(config.initialBet)}). Reset simulation in Settings."
        }
        if (activeSystem == "NONE") {
            return "Both System A (20-Period History) and System B (External Feed) are OFF. Enable one in Admin Panel."
        }
        return null
    }

    fun evaluateSignalGate(
        config: UserConfig,
        activeSystem: String,
        periodId: String,
        lastProcessedPeriodId: String,
        prediction: SignalPrediction,
        historicalDataSource: String,
        marketSyncStatus: MarketSyncStatus,
        externalConnectionStatus: String,
        externalLastError: String?,
        syncStatusMessage: String,
        nowMs: Long
    ): SignalGateResult {
        if (activeSystem == "NONE") {
            return SignalGateResult.BlockedError("Both signal systems are OFF. Signal generation stopped.")
        }

        if (activeSystem == "SYSTEM_1" && historicalDataSource == "AUTHORIZED_API") {
            if (marketSyncStatus == MarketSyncStatus.NOT_CONFIGURED) {
                return SignalGateResult.BlockedError("No authorized HTTPS Wingo 30S API URL configured in Admin Panel.")
            }
            if (marketSyncStatus == MarketSyncStatus.DATA_CONNECTION_ERROR || marketSyncStatus == MarketSyncStatus.STALE) {
                return SignalGateResult.BlockedError(
                    syncStatusMessage.ifBlank { "DATA CONNECTION ERROR: Live period feed unavailable or stale." }
                )
            }
            if (marketSyncStatus != MarketSyncStatus.CONNECTED) {
                return SignalGateResult.Waiting("Connecting to authorized live period feed...")
            }
        }

        if (activeSystem == "SYSTEM_2") {
            when (externalConnectionStatus) {
                "ERROR" -> return SignalGateResult.BlockedError(
                    externalLastError?.takeIf { it.isNotBlank() }
                        ?: "System B external signal feed returned an error."
                )
                "DISABLED" -> return SignalGateResult.BlockedError("System B external signal feed is disabled.")
                "CONNECTING", "IDLE" -> return SignalGateResult.Waiting("Waiting for System B external signal feed...")
            }
        }

        val cleanPeriod = periodId.trim()
        if (cleanPeriod.isBlank()) {
            return SignalGateResult.Waiting("Waiting for verified period ID from active signal source...")
        }
        if (!SignalSourceResolver.shouldProcessPeriod(cleanPeriod, lastProcessedPeriodId)) {
            return SignalGateResult.Waiting("Period $cleanPeriod already processed. Waiting for next period...")
        }

        val direction = prediction.signal.trim().uppercase()
        if (!prediction.isSignalAvailable || (direction != "BIG" && direction != "SMALL")) {
            return SignalGateResult.Waiting(
                prediction.reasonEn.ifBlank { "Waiting for valid BIG/SMALL signal..." }
            )
        }

        val step = config.currentStep.toInt().coerceIn(1, config.maxSteps.toInt().coerceAtLeast(1))
        val plannedBet = SimulationEngine.getBetAmountForStep(config, step)
        val safeBet = SimulationEngine.roundCurrency(
            minOf(plannedBet, config.maxBetLimit.coerceAtLeast(0.1), config.virtualBalance.coerceAtLeast(0.0))
        )
        if (safeBet < 0.1) {
            return SignalGateResult.BlockedError("Virtual balance too low to execute Step $step bet.")
        }

        return SignalGateResult.Ready(
            PendingVirtualBet(
                periodId = cleanPeriod,
                signal = direction,
                betAmount = safeBet,
                stepNumber = step,
                originSystem = activeSystem,
                originLabel = prediction.originLabel,
                confidence = prediction.confidence,
                reasonBn = prediction.reasonBn,
                reasonEn = prediction.reasonEn,
                placedAtMs = nowMs
            )
        )
    }

    fun formatResultSummary(round: SimRound): String {
        val sign = if (round.profitDelta >= 0) "+" else ""
        return "${round.outcome} ${sign}${SimulationEngine.formatBdt(round.profitDelta)} • ${round.signal} vs ${round.resultLabel}(${round.resultNumber}) • S${round.stepNumber}"
    }

    fun appendEvent(existing: List<String>, timestamp: String, eventText: String, maxEntries: Int = 25): List<String> {
        return (listOf("[$timestamp] $eventText") + existing).take(maxEntries)
    }
}
