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
 * SYSTEM 1: Ordered Historical Period Offset Signal Generator.
 *
 * Strictly retrieves the record exactly [offset] completed rounds before the current period
 * using the ORDERED historical sequence — NEVER subtracts [offset] numerically from periodId.
 */
object PeriodHistorySignalEngine {

    fun buildOrderedRecords(
        adminRecords: List<HistoricalPeriodDoc>,
        simulatedRounds: List<SimRound>
    ): List<OrderedPeriodRecord> {
        if (adminRecords.isNotEmpty()) {
            return adminRecords
                .sortedByDescending { it.sequenceOrder }
                .map {
                    OrderedPeriodRecord(
                        periodId = it.periodId,
                        resultLabel = if (it.resultLabel.equals("BIG", ignoreCase = true)) "BIG" else "SMALL",
                        resultNumber = it.resultNumber.coerceIn(0L, 9L),
                        originType = "ADMIN_HISTORY"
                    )
                }
        }
        return simulatedRounds.map {
            OrderedPeriodRecord(
                periodId = it.roundId,
                resultLabel = if (it.resultLabel.equals("BIG", ignoreCase = true)) "BIG" else "SMALL",
                resultNumber = it.resultNumber.coerceIn(0L, 9L),
                originType = "SIMULATED_ROUND"
            )
        }
    }

    fun evaluate(
        enabled: Boolean,
        offsetRaw: Int,
        currentPeriodId: String,
        orderedCompletedHistoryNewestFirst: List<OrderedPeriodRecord>
    ): PeriodHistorySignalResult {
        val offset = offsetRaw.coerceIn(1, 200)
        if (!enabled) {
            return PeriodHistorySignalResult(
                status = HistorySignalStatus.DISABLED,
                currentPeriodId = currentPeriodId,
                offset = offset,
                availableCount = orderedCompletedHistoryNewestFirst.size,
                messageBn = "সিস্টেম ১ বন্ধ আছে।",
                messageEn = "System 1 is disabled."
            )
        }

        val targetIndex = offset - 1 // 1 round back = index 0; 20 rounds back = index 19
        if (orderedCompletedHistoryNewestFirst.size <= targetIndex) {
            val have = orderedCompletedHistoryNewestFirst.size
            return PeriodHistorySignalResult(
                status = HistorySignalStatus.INSUFFICIENT_HISTORY,
                currentPeriodId = currentPeriodId,
                offset = offset,
                availableCount = have,
                messageBn = "$offset পিরিয়ড আগের ফলাফল খুঁজতে অন্তত $offset টি সম্পন্ন রেকর্ড প্রয়োজন (বর্তমানে আছে: $have টি)। কোনো ফেক সিগন্যাল তৈরি করা হয়নি।",
                messageEn = "Need at least $offset completed ordered history records (have $have). No fake signal generated."
            )
        }

        val sourceRecord = orderedCompletedHistoryNewestFirst[targetIndex]
        val signal = if (sourceRecord.resultLabel.equals("BIG", ignoreCase = true)) "BIG" else "SMALL"
        val originTag = if (sourceRecord.originType == "ADMIN_HISTORY") {
            "ADMIN HISTORY"
        } else {
            "SIMULATED HISTORY"
        }

        return PeriodHistorySignalResult(
            status = HistorySignalStatus.READY,
            currentPeriodId = currentPeriodId,
            offset = offset,
            availableCount = orderedCompletedHistoryNewestFirst.size,
            sourcePeriodId = sourceRecord.periodId,
            sourceResultLabel = signal,
            sourceResultNumber = sourceRecord.resultNumber,
            generatedSignal = signal,
            originLabel = "SYSTEM 1 • $originTag",
            messageBn = "সিস্টেম ১ ($offset পিরিয়ড আগে): সোর্স পিরিয়ড ${sourceRecord.periodId} এর ফলাফল ছিলো $signal (${sourceRecord.resultNumber})। তাই সিগন্যাল: $signal।",
            messageEn = "System 1 ($offset rounds back): Source period ${sourceRecord.periodId} result was $signal (${sourceRecord.resultNumber}). Generated signal: $signal."
        )
    }
}
