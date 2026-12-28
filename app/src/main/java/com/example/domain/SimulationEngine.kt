package com.example.domain

import com.example.data.SimRound
import com.example.data.UserConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.random.Random

data class StepPlanItem(
    val stepNumber: Int,
    val amount: Double,
    val cumulativeExposure: Double,
    val isCapped: Boolean
)

data class SignalPrediction(
    val signal: String,
    val confidence: Int,
    val reasonBn: String,
    val reasonEn: String,
    val isGeminiBacked: Boolean = false,
    val originSystem: String = "SIMULATED",
    val originLabel: String = "SIMULATED",
    val periodId: String = "",
    val sourcePeriodId: String? = null,
    val isSignalAvailable: Boolean = true
)

enum class BotStatus {
    IDLE,
    ANALYZING,
    RUNNING,
    PAUSED,
    STOPPED
}

data class RoundResolution(
    val round: SimRound,
    val nextBalance: Double,
    val nextStep: Long,
    val nextTotalBets: Long,
    val nextTotalWins: Long,
    val nextTotalLosses: Long,
    val nextNetProfitLoss: Double,
    val stopReasonBn: String? = null,
    val stopReasonEn: String? = null
)

object SimulationEngine {

    private const val WIN_PAYOUT_MULTIPLIER = 0.96 // Typical 1.96x gross -> +0.96x net virtual payout

    fun buildStepSequence(config: UserConfig): List<StepPlanItem> {
        val steps = config.maxSteps.toInt().coerceIn(1, 20)
        val initial = config.initialBet.coerceAtLeast(0.1)
        val mult = config.multiplier.coerceIn(1.0, 10.0)
        val maxCap = config.maxBetLimit.coerceAtLeast(initial)

        var cumulative = 0.0
        return (1..steps).map { step ->
            val raw = initial * mult.pow((step - 1).toDouble())
            val rounded = roundCurrency(raw)
            val isCapped = rounded > maxCap
            val amount = if (isCapped) roundCurrency(maxCap) else rounded
            cumulative = roundCurrency(cumulative + amount)
            StepPlanItem(
                stepNumber = step,
                amount = amount,
                cumulativeExposure = cumulative,
                isCapped = isCapped
            )
        }
    }

    fun getBetAmountForStep(config: UserConfig, stepNumber: Int): Double {
        val seq = buildStepSequence(config)
        val idx = (stepNumber - 1).coerceIn(0, (seq.size - 1).coerceAtLeast(0))
        return seq.getOrNull(idx)?.amount ?: roundCurrency(config.initialBet)
    }

    fun generateRoundId(sequenceNumber: Long): String {
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val suffix = (sequenceNumber % 10000L).toString().padStart(4, '0')
        return "SIM-$day-$suffix"
    }

    /**
     * Generates a clearly-labeled SIMULATED statistical estimate from recent simulated rounds.
     * Never claims guaranteed accuracy.
     */
    fun computeLocalStatisticalSignal(recentRounds: List<SimRound>): SignalPrediction {
        if (recentRounds.isEmpty()) {
            val pick = if (Random.nextBoolean()) "BIG" else "SMALL"
            return SignalPrediction(
                signal = pick,
                confidence = 52,
                reasonBn = "প্রাথমিক ভার্চুয়াল সিমুলেশন শুরু হচ্ছে। পর্যাপ্ত ডেটা না থাকায় র‍্যান্ডম ভারসাম্যপূর্ণ অনুমান দেখানো হলো।",
                reasonEn = "Initial virtual simulation baseline. Balanced random estimate shown until more simulated rounds accrue.",
                isGeminiBacked = false
            )
        }

        val window = recentRounds.take(10)
        val bigCount = window.count { it.resultLabel == "BIG" }
        val smallCount = window.size - bigCount
        val lastLabel = window.first().resultLabel
        val streak = window.takeWhile { it.resultLabel == lastLabel }.size

        return when {
            streak >= 3 -> {
                val opposite = if (lastLabel == "BIG") "SMALL" else "BIG"
                val conf = (55 + streak.coerceAtMost(4) * 2).coerceIn(52, 66)
                SignalPrediction(
                    signal = opposite,
                    confidence = conf,
                    reasonBn = "গত $streak রাউন্ড ধরে টানা $lastLabel এসেছে (সিমুলেটেড)। গড়-প্রত্যাবর্তন (Mean Reversion) ধারণায় সম্ভাব্য $opposite বিশ্লেষণ করা হলো — তবে নিশ্চিত নয়।",
                    reasonEn = "Detected a simulated streak of $streak consecutive $lastLabel rounds. Mean-reversion heuristic favors $opposite (not guaranteed).",
                    isGeminiBacked = false
                )
            }
            bigCount > smallCount + 1 -> SignalPrediction(
                signal = "SMALL",
                confidence = 56,
                reasonBn = "সর্বশেষ ${window.size} রাউন্ডে BIG ($bigCount) বেশি এসেছে। ভারসাম্য অনুপাতে সম্ভাব্য SMALL ধরা হয়েছে (সিমুলেশন)।",
                reasonEn = "Recent ${window.size} simulated rounds lean BIG ($bigCount vs $smallCount). Heuristic suggests SMALL (simulated only).",
                isGeminiBacked = false
            )
            smallCount > bigCount + 1 -> SignalPrediction(
                signal = "BIG",
                confidence = 56,
                reasonBn = "সর্বশেষ ${window.size} রাউন্ডে SMALL ($smallCount) বেশি এসেছে। ভারসাম্য অনুপাতে সম্ভাব্য BIG ধরা হয়েছে (সিমুলেশন)।",
                reasonEn = "Recent ${window.size} simulated rounds lean SMALL ($smallCount vs $bigCount). Heuristic suggests BIG (simulated only).",
                isGeminiBacked = false
            )
            else -> {
                val pick = if (lastLabel == "BIG") "SMALL" else "BIG"
                SignalPrediction(
                    signal = pick,
                    confidence = 53,
                    reasonBn = "সাম্প্রতিক সিমুলেটেড ফলাফল ভারসাম্যপূর্ণ (BIG $bigCount / SMALL $smallCount)। স্বল্প আত্মবিশ্বাস সহ $pick অনুমান করা হয়েছে।",
                    reasonEn = "Recent simulated distribution is balanced (BIG $bigCount / SMALL $smallCount). Low-confidence alternating estimate: $pick.",
                    isGeminiBacked = false
                )
            }
        }
    }

    fun executeSimulatedRound(
        config: UserConfig,
        roundId: String,
        prediction: SignalPrediction,
        mode: String
    ): RoundResolution {
        val currentStep = config.currentStep.toInt().coerceIn(1, config.maxSteps.toInt().coerceAtLeast(1))
        val betAmount = minOf(
            getBetAmountForStep(config, currentStep),
            config.maxBetLimit.coerceAtLeast(0.1),
            config.virtualBalance.coerceAtLeast(0.0)
        )
        val safeBet = roundCurrency(betAmount.coerceAtLeast(0.1))

        val digit = Random.nextInt(0, 10)
        val resultLabel = if (digit >= 5) "BIG" else "SMALL"
        val isWin = resultLabel == prediction.signal
        val outcome = if (isWin) "WIN" else "LOSS"

        val profitDelta = if (isWin) {
            roundCurrency(safeBet * WIN_PAYOUT_MULTIPLIER)
        } else {
            roundCurrency(-safeBet)
        }

        val nextBalance = roundCurrency((config.virtualBalance + profitDelta).coerceAtLeast(0.0))
        val nextTotalBets = config.totalBets + 1L
        val nextTotalWins = if (isWin) config.totalWins + 1L else config.totalWins
        val nextTotalLosses = if (!isWin) config.totalLosses + 1L else config.totalLosses
        val nextNetProfitLoss = roundCurrency(config.netProfitLoss + profitDelta)

        var stopBn: String? = null
        var stopEn: String? = null

        val nextStep: Long = if (isWin) {
            1L
        } else {
            if (currentStep >= config.maxSteps.toInt()) {
                stopBn = "সর্বোচ্চ স্টেপ (${config.maxSteps}) পূর্ণ হয়েছে। ঝুঁকি নিয়ন্ত্রণে সিমুলেশন থামানো হলো।"
                stopEn = "Maximum step (${config.maxSteps}) reached. Simulation stopped for risk control."
                1L
            } else {
                (currentStep + 1).toLong()
            }
        }

        if (stopBn == null && nextBalance < config.initialBet) {
            stopBn = "ভার্চুয়াল ব্যালেন্স প্রাথমিক অ্যামাউন্টের নিচে নেমেছে।"
            stopEn = "Virtual balance dropped below the initial bet amount."
        }
        if (stopBn == null && config.stopLossLimit > 0.0 && nextNetProfitLoss <= -config.stopLossLimit) {
            stopBn = "স্টপ-লস সীমা (-${formatBdt(config.stopLossLimit)}) স্পর্শ করেছে। অটো বেট বন্ধ করা হলো।"
            stopEn = "Stop-loss limit (-${formatBdt(config.stopLossLimit)}) reached. Auto simulation stopped."
        }
        if (stopBn == null && config.takeProfitLimit > 0.0 && nextNetProfitLoss >= config.takeProfitLimit) {
            stopBn = "টেক-প্রফিট লক্ষ্য (+${formatBdt(config.takeProfitLimit)}) অর্জিত হয়েছে। অটো বেট বন্ধ করা হলো।"
            stopEn = "Take-profit target (+${formatBdt(config.takeProfitLimit)}) reached. Auto simulation stopped."
        }

        val simRound = SimRound(
            roundId = roundId,
            signal = prediction.signal,
            confidence = prediction.confidence.toLong(),
            betAmount = safeBet,
            resultNumber = digit.toLong(),
            resultLabel = resultLabel,
            outcome = outcome,
            stepNumber = currentStep.toLong(),
            balanceAfter = nextBalance,
            profitDelta = profitDelta,
            aiReason = prediction.reasonBn.take(500),
            mode = mode,
            dataSource = "SIMULATED"
        )

        return RoundResolution(
            round = simRound,
            nextBalance = nextBalance,
            nextStep = nextStep,
            nextTotalBets = nextTotalBets,
            nextTotalWins = nextTotalWins,
            nextTotalLosses = nextTotalLosses,
            nextNetProfitLoss = nextNetProfitLoss,
            stopReasonBn = stopBn,
            stopReasonEn = stopEn
        )
    }

    fun resolvePendingBet(
        config: UserConfig,
        pendingBet: PendingVirtualBet,
        mode: String,
        forcedDigit: Int? = null
    ): RoundResolution {
        val digit = (forcedDigit ?: Random.nextInt(0, 10)).coerceIn(0, 9)
        val resultLabel = if (digit >= 5) "BIG" else "SMALL"
        val isWin = resultLabel == pendingBet.signal
        val outcome = if (isWin) "WIN" else "LOSS"

        val safeBet = roundCurrency(pendingBet.betAmount.coerceAtLeast(0.1))
        val profitDelta = if (isWin) {
            roundCurrency(safeBet * WIN_PAYOUT_MULTIPLIER)
        } else {
            roundCurrency(-safeBet)
        }

        val nextBalance = roundCurrency((config.virtualBalance + profitDelta).coerceAtLeast(0.0))
        val nextTotalBets = config.totalBets + 1L
        val nextTotalWins = if (isWin) config.totalWins + 1L else config.totalWins
        val nextTotalLosses = if (!isWin) config.totalLosses + 1L else config.totalLosses
        val nextNetProfitLoss = roundCurrency(config.netProfitLoss + profitDelta)

        var stopBn: String? = null
        var stopEn: String? = null

        val nextStep: Long = if (isWin) {
            1L
        } else {
            if (pendingBet.stepNumber >= config.maxSteps.toInt()) {
                stopBn = "সর্বোচ্চ স্টেপ (${config.maxSteps}) পূর্ণ হয়েছে। ঝুঁকি নিয়ন্ত্রণে সিমুলেশন থামানো হলো।"
                stopEn = "Maximum step (${config.maxSteps}) reached. Simulation stopped for risk control."
                1L
            } else {
                (pendingBet.stepNumber + 1).toLong()
            }
        }

        if (stopBn == null && nextBalance < config.initialBet) {
            stopBn = "ভার্চুয়াল ব্যালেন্স প্রাথমিক অ্যামাউন্টের নিচে নেমেছে।"
            stopEn = "Virtual balance dropped below the initial bet amount."
        }
        if (stopBn == null && config.stopLossLimit > 0.0 && nextNetProfitLoss <= -config.stopLossLimit) {
            stopBn = "স্টপ-লস সীমা (-${formatBdt(config.stopLossLimit)}) স্পর্শ করেছে। অটো বেট বন্ধ করা হলো।"
            stopEn = "Stop-loss limit (-${formatBdt(config.stopLossLimit)}) reached. Auto simulation stopped."
        }
        if (stopBn == null && config.takeProfitLimit > 0.0 && nextNetProfitLoss >= config.takeProfitLimit) {
            stopBn = "টেক-প্রফিট লক্ষ্য (+${formatBdt(config.takeProfitLimit)}) অর্জিত হয়েছে। অটো বেট বন্ধ করা হলো।"
            stopEn = "Take-profit target (+${formatBdt(config.takeProfitLimit)}) reached. Auto simulation stopped."
        }

        val simRound = SimRound(
            roundId = pendingBet.periodId,
            signal = pendingBet.signal,
            confidence = pendingBet.confidence.toLong(),
            betAmount = safeBet,
            resultNumber = digit.toLong(),
            resultLabel = resultLabel,
            outcome = outcome,
            stepNumber = pendingBet.stepNumber.toLong(),
            balanceAfter = nextBalance,
            profitDelta = profitDelta,
            aiReason = "[${pendingBet.originLabel}] ${pendingBet.reasonEn}".take(500),
            mode = mode,
            dataSource = if (pendingBet.originSystem == "SYSTEM_2") "EXTERNAL_FEED_SIM" else "HISTORY_SIM"
        )

        return RoundResolution(
            round = simRound,
            nextBalance = nextBalance,
            nextStep = nextStep,
            nextTotalBets = nextTotalBets,
            nextTotalWins = nextTotalWins,
            nextTotalLosses = nextTotalLosses,
            nextNetProfitLoss = nextNetProfitLoss,
            stopReasonBn = stopBn,
            stopReasonEn = stopEn
        )
    }

    fun roundCurrency(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun formatBdt(value: Double): String {
        val rounded = roundCurrency(value)
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toLong()} BDT"
        } else {
            String.format(Locale.US, "%.2f BDT", rounded)
        }
    }
}
