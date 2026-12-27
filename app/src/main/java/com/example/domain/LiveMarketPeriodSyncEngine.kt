package com.example.domain

import com.example.data.HistoricalPeriodDoc
import kotlin.math.ceil
import kotlin.math.max

enum class MarketSyncStatus {
    NOT_CONFIGURED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    STALE,
    DATA_CONNECTION_ERROR
}

data class LivePeriodSnapshot(
    val periodId: String = "",
    val endTimeMs: Long? = null,
    val serverTimestampMs: Long? = null,
    val remainingSecondsAtFetch: Int? = null,
    val receivedAtLocalMs: Long = 0L,
    val serverClockOffsetMs: Long = 0L,
    val sourceName: String = "",
    val isVerifiedLive: Boolean = false
)

data class HistoryMergeResult(
    val mergedRecords: List<HistoricalPeriodDoc>,
    val addedCount: Int,
    val duplicatesIgnored: Int,
    val invalidIgnored: Int,
    val missingForOffset: Int,
    val sequenceGapsDetected: Int
) {
    val totalMissingCount: Int get() = missingForOffset + sequenceGapsDetected
}

/**
 * Pure synchronization & verification helpers for live Wingo 30S market periods
 * and ordered historical record recovery.
 *
 * Strictly NEVER invents period IDs, NEVER runs an independent 30s local countdown,
 * and NEVER fabricates missing historical records.
 */
object LiveMarketPeriodSyncEngine {

    const val DEFAULT_STALE_THRESHOLD_MS = 18_000L
    const val MAX_MARKET_PERIOD_SECONDS = 30

    /**
     * Computes actual remaining seconds strictly from verified server timestamp / endTime
     * or server-reported remainingSeconds elapsed since fetch time.
     * Returns null when live data is unavailable — NEVER wraps back to 30 on its own.
     */
    fun computeActualRemainingSeconds(
        snapshot: LivePeriodSnapshot?,
        nowLocalMs: Long
    ): Int? {
        if (snapshot == null || snapshot.periodId.isBlank() || !snapshot.isVerifiedLive) {
            return null
        }
        val endMs = snapshot.endTimeMs
        if (endMs != null && endMs > 0L) {
            val estimatedServerNow = nowLocalMs + snapshot.serverClockOffsetMs
            val diffMs = endMs - estimatedServerNow
            if (diffMs <= 0L) return 0
            val secs = ceil(diffMs / 1000.0).toInt()
            return secs.coerceIn(0, MAX_MARKET_PERIOD_SECONDS)
        }
        val baseRemaining = snapshot.remainingSecondsAtFetch
        if (baseRemaining != null && snapshot.receivedAtLocalMs > 0L) {
            val elapsedSec = ((nowLocalMs - snapshot.receivedAtLocalMs) / 1000L).toInt().coerceAtLeast(0)
            return (baseRemaining - elapsedSec).coerceIn(0, MAX_MARKET_PERIOD_SECONDS)
        }
        return null
    }

    /**
     * Detects when server period data has stopped updating and should be treated as STALE.
     */
    fun isDataStale(
        snapshot: LivePeriodSnapshot?,
        nowLocalMs: Long,
        maxAgeMs: Long = DEFAULT_STALE_THRESHOLD_MS
    ): Boolean {
        if (snapshot == null || !snapshot.isVerifiedLive || snapshot.receivedAtLocalMs <= 0L) {
            return true
        }
        return (nowLocalMs - snapshot.receivedAtLocalMs) > maxAgeMs
    }

    /**
     * Detects whether an incoming verified period ID represents a brand-new market period.
     */
    fun isNewPeriod(previousPeriodId: String, incomingPeriodId: String): Boolean {
        val cleanIncoming = incomingPeriodId.trim()
        if (cleanIncoming.isEmpty()) return false
        val cleanPrev = previousPeriodId.trim()
        if (cleanPrev.isEmpty()) return true
        return cleanIncoming != cleanPrev
    }

    /**
     * Estimates missed periods between two numeric period IDs when reconnecting after downtime.
     * Returns 0 if period IDs are non-numeric or consecutive.
     */
    fun detectMissedPeriodCount(previousPeriodId: String, incomingPeriodId: String): Int {
        val prevNum = previousPeriodId.trim().toLongOrNull() ?: return 0
        val nextNum = incomingPeriodId.trim().toLongOrNull() ?: return 0
        val diff = nextNum - prevNum
        return if (diff > 1L) (diff - 1L).coerceAtMost(10_000L).toInt() else 0
    }

    /**
     * Validates, merges, deduplicates, and sorts historical records (newest-first).
     * Also calculates missing record count (both shortfall vs required offset and numeric sequence gaps).
     */
    fun mergeAndVerifyHistory(
        existing: List<HistoricalPeriodDoc>,
        incoming: List<HistoricalPeriodDoc>,
        requiredOffset: Int = 20
    ): HistoryMergeResult {
        val safeOffset = requiredOffset.coerceIn(1, 200)
        val byPeriodId = LinkedHashMap<String, HistoricalPeriodDoc>()
        var invalidIgnored = 0
        var duplicatesIgnored = 0
        var addedCount = 0

        fun validate(rec: HistoricalPeriodDoc): HistoricalPeriodDoc? {
            val pid = rec.periodId.trim()
            if (pid.isEmpty()) return null
            val normLabel = when (rec.resultLabel.trim().uppercase()) {
                "BIG" -> "BIG"
                "SMALL" -> "SMALL"
                else -> return null
            }
            val safeNum = rec.resultNumber.coerceIn(0L, 9L)
            return rec.copy(
                id = rec.id.ifBlank { "hp_$pid" },
                periodId = pid,
                resultLabel = normLabel,
                resultNumber = safeNum
            )
        }

        // Load existing valid records first (deduped)
        existing.forEach { raw ->
            val valid = validate(raw)
            if (valid == null) {
                invalidIgnored += 1
            } else if (!byPeriodId.containsKey(valid.periodId)) {
                byPeriodId[valid.periodId] = valid
            } else {
                duplicatesIgnored += 1
            }
        }

        // Merge incoming authorized records (prevents duplicates, recovers missing records)
        incoming.forEach { raw ->
            val valid = validate(raw)
            if (valid == null) {
                invalidIgnored += 1
            } else if (byPeriodId.containsKey(valid.periodId)) {
                duplicatesIgnored += 1
            } else {
                byPeriodId[valid.periodId] = valid
                addedCount += 1
            }
        }

        // Sort newest-first: prefer descending numeric period ID when all IDs are numeric, otherwise sequenceOrder desc
        val values = byPeriodId.values.toList()
        val allNumeric = values.isNotEmpty() && values.all { it.periodId.toLongOrNull() != null }
        val sorted = if (allNumeric) {
            values.sortedByDescending { it.periodId.toLong() }
        } else {
            values.sortedByDescending { it.sequenceOrder }
        }

        val missingForOffset = max(0, safeOffset - sorted.size)
        var gaps = 0
        if (allNumeric && sorted.size >= 2) {
            // Check gaps across the newest window needed for offset lookup
            val checkWindow = sorted.take(safeOffset)
            for (i in 0 until checkWindow.size - 1) {
                val higher = checkWindow[i].periodId.toLong()
                val lower = checkWindow[i + 1].periodId.toLong()
                val diff = higher - lower
                if (diff > 1L) {
                    gaps += (diff - 1L).coerceAtMost(500L).toInt()
                }
            }
        }

        return HistoryMergeResult(
            mergedRecords = sorted.take(300),
            addedCount = addedCount,
            duplicatesIgnored = duplicatesIgnored,
            invalidIgnored = invalidIgnored,
            missingForOffset = missingForOffset,
            sequenceGapsDetected = gaps
        )
    }

    /**
     * Restores a persisted snapshot on app reopen strictly as UNVERIFIED until server confirms,
     * while preserving period ID and clock offset metadata for seamless UI continuity.
     */
    fun restoreCachedSnapshot(
        periodId: String,
        endTimeMs: Long,
        serverClockOffsetMs: Long,
        lastSyncTime: String
    ): LivePeriodSnapshot? {
        val clean = periodId.trim()
        if (clean.isEmpty()) return null
        return LivePeriodSnapshot(
            periodId = clean,
            endTimeMs = endTimeMs.takeIf { it > 0L },
            serverClockOffsetMs = serverClockOffsetMs,
            receivedAtLocalMs = 0L,
            sourceName = "CACHED ($lastSyncTime)",
            isVerifiedLive = false
        )
    }

    /**
     * Bounded reconnect backoff: 2s -> 4s -> 8s -> 15s -> 30s.
     */
    fun nextReconnectDelayMs(attempt: Int): Long = when {
        attempt <= 0 -> 2_000L
        attempt == 1 -> 4_000L
        attempt == 2 -> 8_000L
        attempt == 3 -> 15_000L
        else -> 30_000L
    }
}
