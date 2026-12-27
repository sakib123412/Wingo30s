package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AuthorizedPeriodDataClient
import com.example.data.HistoricalPeriodDoc
import com.example.data.LocalPrefsStore
import com.example.domain.HistorySignalStatus
import com.example.domain.LiveMarketPeriodSyncEngine
import com.example.domain.PeriodHistorySignalEngine
import com.example.domain.SignalSourceResolver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveSyncAndHistoryTest {

    @Test
    fun test1_timerSynchronizationWithAuthorizedLivePayload_neverWrapsTo30() {
        val localNow = 1_700_000_000_000L
        // Server clock is +5s ahead of phone clock; period ends in 14s on server clock
        val serverNow = localNow + 5_000L
        val endTime = serverNow + 14_000L
        val json = """
            {
              "serverTime": $serverNow,
              "data": {
                "current": {
                  "issueNumber": "2026122700105",
                  "endTime": $endTime
                }
              }
            }
        """.trimIndent()

        val parsed = AuthorizedPeriodDataClient.parseAuthorizedPayload(
            body = json,
            nowLocalMs = localNow,
            sourceName = "Test API"
        )
        val snap = parsed.livePeriod
        assertNotNull(snap)
        assertEquals("2026122700105", snap!!.periodId)
        assertTrue(snap.isVerifiedLive)
        assertEquals(5_000L, snap.serverClockOffsetMs)

        // Exact remaining time at fetch
        assertEquals(14, LiveMarketPeriodSyncEngine.computeActualRemainingSeconds(snap, localNow))
        // 6 seconds later -> 8 seconds remaining
        assertEquals(8, LiveMarketPeriodSyncEngine.computeActualRemainingSeconds(snap, localNow + 6_000L))
        // After expiry -> MUST stay at 0 (NEVER wrap back to 30 independently!)
        assertEquals(0, LiveMarketPeriodSyncEngine.computeActualRemainingSeconds(snap, localNow + 20_000L))
    }

    @Test
    fun test2_newPeriodDetectionAndMissedPeriodsCounting() {
        assertTrue(LiveMarketPeriodSyncEngine.isNewPeriod("", "139393932881"))
        assertFalse(LiveMarketPeriodSyncEngine.isNewPeriod("139393932881", "139393932881"))
        assertTrue(LiveMarketPeriodSyncEngine.isNewPeriod("139393932881", "139393932882"))
        // Consecutive -> 0 missed
        assertEquals(0, LiveMarketPeriodSyncEngine.detectMissedPeriodCount("139393932881", "139393932882"))
        // Jump from 2881 to 2885 -> 3 missed periods (2882, 2883, 2884)
        assertEquals(3, LiveMarketPeriodSyncEngine.detectMissedPeriodCount("139393932881", "139393932885"))
    }

    @Test
    fun test3_historical20PeriodLookupUsesOrderedRecordsNotDirectSubtraction() {
        // Intentionally non-sequential IDs to prove engine never subtracts 20 from period ID
        val ordered = (20 downTo 1).map { idx ->
            HistoricalPeriodDoc(
                id = "hp_$idx",
                periodId = "900${idx * 7}", // non-contiguous!
                resultLabel = if (idx == 1) "BIG" else "SMALL",
                resultNumber = if (idx == 1) 8L else 2L,
                sequenceOrder = idx.toLong()
            )
        }
        val merged = LiveMarketPeriodSyncEngine.mergeAndVerifyHistory(
            existing = ordered,
            incoming = emptyList(),
            requiredOffset = 20
        )
        assertEquals(20, merged.mergedRecords.size)

        val eval = PeriodHistorySignalEngine.evaluate(
            enabled = true,
            offsetRaw = 20,
            currentPeriodId = "999999",
            orderedCompletedHistoryNewestFirst = PeriodHistorySignalEngine.buildOrderedRecords(
                merged.mergedRecords,
                emptyList()
            )
        )
        assertEquals(HistorySignalStatus.READY, eval.status)
        // The 20th record before current (index 19 newest-first) is period "9007" (idx=1 -> BIG)
        assertEquals("9007", eval.sourcePeriodId)
        assertEquals("BIG", eval.generatedSignal)
    }

    @Test
    fun test4_missingHistoricalDataRecoveryAndSequenceGapDetection() {
        // Initially only 3 records with a gap between 1003 and 1001 (missing 1002)
        val initial = listOf(
            HistoricalPeriodDoc(id = "hp_1", periodId = "1003", resultLabel = "BIG", resultNumber = 7, sequenceOrder = 3),
            HistoricalPeriodDoc(id = "hp_2", periodId = "1001", resultLabel = "SMALL", resultNumber = 1, sequenceOrder = 1)
        )
        val before = LiveMarketPeriodSyncEngine.mergeAndVerifyHistory(initial, emptyList(), requiredOffset = 5)
        assertEquals(2, before.mergedRecords.size)
        assertEquals(3, before.missingForOffset)
        assertEquals(1, before.sequenceGapsDetected)
        assertEquals(4, before.totalMissingCount)

        // Incoming authorized sync recovers missing 1002 plus 1004, 1005 (and includes duplicate 1003)
        val recoveryJson = """
            {
              "history": [
                {"periodId": "1005", "number": 9},
                {"periodId": "1004", "result": "SMALL", "number": 0},
                {"periodId": "1003", "result": "BIG", "number": 7},
                {"periodId": "1002", "result": "BIG", "number": 6}
              ]
            }
        """.trimIndent()
        val parsed = AuthorizedPeriodDataClient.parseAuthorizedPayload(recoveryJson, 1_000L, "API")
        val after = LiveMarketPeriodSyncEngine.mergeAndVerifyHistory(initial, parsed.historicalRecords, requiredOffset = 5)

        assertEquals(5, after.mergedRecords.size)
        assertEquals(3, after.addedCount)
        assertEquals(1, after.duplicatesIgnored)
        assertEquals(0, after.missingForOffset)
        assertEquals(0, after.sequenceGapsDetected)
        assertEquals("1005", after.mergedRecords.first().periodId)
        assertEquals("1001", after.mergedRecords.last().periodId)
    }

    @Test
    fun test5_duplicatePeriodPrevention() {
        assertFalse(SignalSourceResolver.shouldProcessPeriod("139393932881", "139393932881"))
        assertTrue(SignalSourceResolver.shouldProcessPeriod("139393932882", "139393932881"))
        assertFalse(SignalSourceResolver.shouldProcessPeriod("", "139393932881"))

        val recs = listOf(
            HistoricalPeriodDoc(id = "a", periodId = "5001", resultLabel = "BIG", resultNumber = 8, sequenceOrder = 1),
            HistoricalPeriodDoc(id = "b", periodId = "5001", resultLabel = "BIG", resultNumber = 8, sequenceOrder = 1),
            HistoricalPeriodDoc(id = "c", periodId = "5001", resultLabel = "INVALID", resultNumber = 8, sequenceOrder = 1)
        )
        val res = LiveMarketPeriodSyncEngine.mergeAndVerifyHistory(recs, emptyList(), requiredOffset = 2)
        assertEquals(1, res.mergedRecords.size)
        assertEquals(1, res.duplicatesIgnored)
        assertEquals(1, res.invalidIgnored)
    }

    @Test
    fun test6_reconnectionBackoffAndStaleDataDetection() {
        assertEquals(2_000L, LiveMarketPeriodSyncEngine.nextReconnectDelayMs(0))
        assertEquals(4_000L, LiveMarketPeriodSyncEngine.nextReconnectDelayMs(1))
        assertEquals(8_000L, LiveMarketPeriodSyncEngine.nextReconnectDelayMs(2))
        assertEquals(15_000L, LiveMarketPeriodSyncEngine.nextReconnectDelayMs(3))
        assertEquals(30_000L, LiveMarketPeriodSyncEngine.nextReconnectDelayMs(4))
        assertEquals(30_000L, LiveMarketPeriodSyncEngine.nextReconnectDelayMs(99))

        val freshJson = """
            {"current":{"periodId":"777","remainingSeconds":22}}
        """.trimIndent()
        val snap = AuthorizedPeriodDataClient.parseAuthorizedPayload(freshJson, nowLocalMs = 10_000L, sourceName = "API").livePeriod
        assertNotNull(snap)
        assertFalse(LiveMarketPeriodSyncEngine.isDataStale(snap, nowLocalMs = 20_000L))
        assertTrue(LiveMarketPeriodSyncEngine.isDataStale(snap, nowLocalMs = 35_000L))
    }

    @Test
    fun test7_timerRestorationAfterAppReopen_persistsSnapshotAsUnverifiedUntilServerConfirms() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = LocalPrefsStore(context)

        prefs.setDataSourceSettings(
            historicalDataSource = "AUTHORIZED_API",
            authorizedApiUrl = "https://example.com/wingo30s",
            historyAutoRefreshEnabled = true
        )
        prefs.saveCachedLivePeriodSnapshot(
            periodId = "2026122700999",
            endTimeMs = 1_700_000_025_000L,
            serverClockOffsetMs = 1_200L,
            lastSyncTime = "14:05:10",
            lastSyncEpochMs = 1_700_000_000_000L
        )

        assertEquals("AUTHORIZED_API", prefs.historicalDataSourceFlow.first())
        assertEquals("https://example.com/wingo30s", prefs.authorizedApiUrlFlow.first())
        assertTrue(prefs.historyAutoRefreshEnabledFlow.first())

        val restored = LiveMarketPeriodSyncEngine.restoreCachedSnapshot(
            periodId = prefs.lastKnownLivePeriodIdFlow.first(),
            endTimeMs = prefs.lastKnownEndTimeMsFlow.first(),
            serverClockOffsetMs = prefs.lastKnownServerOffsetMsFlow.first(),
            lastSyncTime = prefs.lastSuccessfulSyncTimeFlow.first()
        )
        assertNotNull(restored)
        assertEquals("2026122700999", restored!!.periodId)
        assertFalse(restored.isVerifiedLive)
        // Must return null until a fresh live response confirms the timer!
        assertNull(LiveMarketPeriodSyncEngine.computeActualRemainingSeconds(restored, 1_700_000_005_000L))
    }
}
