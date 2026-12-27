package com.example.domain

import com.example.data.HistoricalPeriodDoc
import com.example.data.SimRound

/**
 * Ordered representation of a completed Wingo 30S period result.
 * Index 0 is ALWAYS the most recently completed round before the current active period.
 */
data class OrderedPeriodRecord(
    val periodId: String,
    val resultLabel: String, // "BIG" or "SMALL"
    val resultNumber: Long,
    val originType: String   // "ADMIN_HISTORY" or "SIMULATED_ROUND"
)

enum class HistorySignalStatus {
    DISABLED,
    INSUFFICIENT_HISTORY,
    READY
}

data class PeriodHistorySignalResult(
    val status: HistorySignalStatus = HistorySignalStatus.INSUFFICIENT_HISTORY,
    val currentPeriodId: String = "",
    val offset: Int = 20,
    val availableCount: Int = 0,
    val sourcePeriodId: String? = null,
    val sourceResultLabel: String? = null,
    val sourceResultNumber: Long? = null,
    val generatedSignal: String? = null, // "BIG" or "SMALL" when READY
    val originLabel: String = "SYSTEM 1 • HISTORY",
    val messageBn: String = "",
    val messageEn: String = ""
)

data class HistoricalSignalLog(
    val id: String,
    val currentPeriodId: String,
    val sourcePeriodId: String,
    val sourceResult: String,
    val generatedSignal: String,
    val offsetUsed: Int,
    val originType: String,
    val timestampMs: Long
)

/**
 * Pure resolution rules for choosing between independent System 1 & System 2.
 */
object SignalSourceResolver {
    fun resolveActiveSystem(
        system1Enabled: Boolean,
        system2Enabled: Boolean,
        priority: String
    ): String = when {
        system1Enabled && !system2Enabled -> "SYSTEM_1"
        !system1Enabled && system2Enabled -> "SYSTEM_2"
        !system1Enabled && !system2Enabled -> "NONE"
        else -> if (priority == "SYSTEM_2") "SYSTEM_2" else "SYSTEM_1"
    }

    /**
     * Prevents processing the exact same period twice in background or foreground cycles.
     */
    fun shouldProcessPeriod(periodId: String, lastProcessedPeriodId: String): Boolean {
        val clean = periodId.trim()
        if (clean.isEmpty()) return false
        return clean != lastProcessedPeriodId.trim()
    }
}

/**
 * SYSTEM 1: Ordered Historical Period Offset Signal Generator.
 *
 * Strictly retrieves the record exactly [offset] completed rounds before the current period
 * using the ORDERED, deduplicated historical sequence — NEVER subtracts [offset] numerically
 * from periodId and NEVER invents fake historical records when data is unavailable.
 */
object PeriodHistorySignalEngine {

    fun buildOrderedRecords(
        adminRecords: List<HistoricalPeriodDoc>,
        simulatedRounds: List<SimRound>
    ): List<OrderedPeriodRecord> {
        val rawRecords = if (adminRecords.isNotEmpty()) {
            adminRecords
                .sortedByDescending { it.sequenceOrder }
                .mapNotNull { rec ->
                    val pid = rec.periodId.trim()
                    if (pid.isEmpty()) null else {
                        val label = normalizeResultLabel(rec.resultLabel) ?: return@mapNotNull null
                        OrderedPeriodRecord(
                            periodId = pid,
                            resultLabel = label,
                            resultNumber = rec.resultNumber.coerceIn(0L, 9L),
                            originType = "ADMIN_HISTORY"
                        )
                    }
                }
        } else {
            simulatedRounds.mapNotNull { rec ->
                val pid = rec.roundId.trim()
                if (pid.isEmpty()) null else {
                    val label = normalizeResultLabel(rec.resultLabel) ?: return@mapNotNull null
                    OrderedPeriodRecord(
                        periodId = pid,
                        resultLabel = label,
                        resultNumber = rec.resultNumber.coerceIn(0L, 9L),
                        originType = "SIMULATED_ROUND"
                    )
                }
            }
        }
        // Verify uniqueness of period IDs while preserving newest-first order
        return rawRecords.distinctBy { it.periodId }
    }

    private fun normalizeResultLabel(raw: String): String? = when (raw.trim().uppercase()) {
        "BIG" -> "BIG"
        "SMALL" -> "SMALL"
        else -> null
    }

    fun evaluate(
        enabled: Boolean,
        offsetRaw: Int,
        currentPeriodId: String,
        orderedCompletedHistoryNewestFirst: List<OrderedPeriodRecord>
    ): PeriodHistorySignalResult {
        val offset = offsetRaw.coerceIn(1, 200)
        // Exclude the active period itself if it ever appears in completed list
        val verifiedCompleted = orderedCompletedHistoryNewestFirst
            .filter { it.periodId.isNotBlank() && it.periodId != currentPeriodId }
            .distinctBy { it.periodId }

        if (!enabled) {
            return PeriodHistorySignalResult(
                status = HistorySignalStatus.DISABLED,
                currentPeriodId = currentPeriodId,
                offset = offset,
                availableCount = verifiedCompleted.size,
                messageBn = "সিস্টেম ১ বন্ধ আছে।",
                messageEn = "System 1 is disabled."
            )
        }

        val targetIndex = offset - 1 // 1 completed round back = index 0; 20 rounds back = index 19
        if (verifiedCompleted.size <= targetIndex) {
            val have = verifiedCompleted.size
            return PeriodHistorySignalResult(
                status = HistorySignalStatus.INSUFFICIENT_HISTORY,
                currentPeriodId = currentPeriodId,
                offset = offset,
                availableCount = have,
                sourcePeriodId = null,
                sourceResultLabel = null,
                sourceResultNumber = null,
                generatedSignal = null,
                originLabel = "SYSTEM 1 • DATA UNAVAILABLE",
                messageBn = "ডেটা পাওয়া যায়নি: $offset পিরিয়ড আগের ফলাফল খুঁজতে অন্তত $offset টি সম্পন্ন রেকর্ড প্রয়োজন (বর্তমানে আছে: $have টি)। কোনো ফেক বা র‍্যান্ডম সিগন্যাল তৈরি করা হয়নি।",
                messageEn = "Data unavailable: Need at least $offset completed historical records (have $have). No fake or random signal generated."
            )
        }

        val sourceRecord = verifiedCompleted[targetIndex]
        val signal = normalizeResultLabel(sourceRecord.resultLabel) ?: return PeriodHistorySignalResult(
            status = HistorySignalStatus.INSUFFICIENT_HISTORY,
            currentPeriodId = currentPeriodId,
            offset = offset,
            availableCount = verifiedCompleted.size,
            originLabel = "SYSTEM 1 • INVALID RECORD",
            messageBn = "টার্গেট পিরিয়ড ${sourceRecord.periodId} এর ফলাফল যাচাই করা যায়নি। কোনো ফেক সিগন্যাল তৈরি করা হয়নি।",
            messageEn = "Target period ${sourceRecord.periodId} result could not be verified. No fake signal generated."
        )

        val originTag = if (sourceRecord.originType == "ADMIN_HISTORY") {
            "ADMIN HISTORY"
        } else {
            "SIMULATED HISTORY"
        }

        return PeriodHistorySignalResult(
            status = HistorySignalStatus.READY,
            currentPeriodId = currentPeriodId,
            offset = offset,
            availableCount = verifiedCompleted.size,
            sourcePeriodId = sourceRecord.periodId,
            sourceResultLabel = signal,
            sourceResultNumber = sourceRecord.resultNumber,
            generatedSignal = signal,
            originLabel = "SYSTEM 1 • $originTag",
            messageBn = "সিস্টেম ১ ($offset পিরিয়ড আগে): টার্গেট পিরিয়ড ${sourceRecord.periodId} এর ফলাফল ছিলো $signal (${sourceRecord.resultNumber})। তাই সিগন্যাল: $signal।",
            messageEn = "System 1 ($offset rounds back): Target period ${sourceRecord.periodId} result was $signal (${sourceRecord.resultNumber}). Signal: $signal."
        )
    }
}
