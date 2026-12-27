package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.HistoricalPeriodDoc
import com.example.data.LocalPrefsStore
import com.example.data.SignalFeedClient
import com.example.data.UserConfig
import com.example.domain.BotStatus
import com.example.domain.HistorySignalStatus
import com.example.domain.PeriodHistorySignalEngine
import com.example.domain.SignalPrediction
import com.example.domain.SignalSourceResolver
import com.example.domain.SimulationEngine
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
class SignalSystemRebuildTest {

    // TEST 1: Enable System 1 only. Verify ordered 20-period historical signal generation (NO direct subtraction).
    @Test
    fun test1_system1Only_usesOrdered20thCompletedRecordWithoutDirectSubtraction() {
        // Non-sequential period IDs prove the engine uses ordered sequence index 19, NOT (currentPeriod - 20)!
        val records = (0 until 25).map { idx ->
            val nonSequentialId = "13939393${(900 - idx * 3)}" // jumps by 3 each round
            val isTarget20th = idx == 19 // 20th completed record before current period
            HistoricalPeriodDoc(
                id = "hp_$idx",
                periodId = nonSequentialId,
                resultLabel = if (isTarget20th) "BIG" else "SMALL",
                resultNumber = if (isTarget20th) 8L else 2L,
                sequenceOrder = (1000L - idx) // index 0 = newest
            )
        }
        val ordered = PeriodHistorySignalEngine.buildOrderedRecords(records, emptyList())
        val activeSystem = SignalSourceResolver.resolveActiveSystem(
            system1Enabled = true,
            system2Enabled = false,
            priority = "SYSTEM_2"
        )
        assertEquals("SYSTEM_1", activeSystem)

        val result = PeriodHistorySignalEngine.evaluate(
            enabled = true,
            offsetRaw = 20,
            currentPeriodId = "139393932881",
            orderedCompletedHistoryNewestFirst = ordered
        )
        assertEquals(HistorySignalStatus.READY, result.status)
        assertEquals("13939393843", result.sourcePeriodId) // 900 - (19*3) = 843, NOT 2881-20=2861
        assertEquals("BIG", result.generatedSignal)
        assertEquals("BIG", result.sourceResultLabel)
        assertEquals(8L, result.sourceResultNumber)
    }

    // TEST 2: Enable System 2 only. Verify external signal parsing and strict error handling (no fake signal).
    @Test
    fun test2_system2Only_parsesValidFormatsAndRejectsInvalidWithoutFakeSignal() {
        val activeSystem = SignalSourceResolver.resolveActiveSystem(
            system1Enabled = false,
            system2Enabled = true,
            priority = "SYSTEM_1"
        )
        assertEquals("SYSTEM_2", activeSystem)

        val jsonObj = SignalFeedClient.parseBody(
            body = """{"signal":"BIG","period":"202612270088","time":"12:30:00","confidence":82}""",
            sourceName = "AuthFeed",
            formatPreference = "JSON_OBJECT"
        )
        assertNotNull(jsonObj)
        assertEquals("BIG", jsonObj?.signal)
        assertEquals("202612270088", jsonObj?.periodId)
        assertEquals("12:30:00", jsonObj?.signalTime)

        val jsonArr = SignalFeedClient.parseBody(
            body = """[{"prediction":"SMALL","issueNumber":"202612270089","signalTime":"12:30:30"}]""",
            sourceName = "AuthFeed",
            formatPreference = "JSON_ARRAY"
        )
        assertNotNull(jsonArr)
        assertEquals("SMALL", jsonArr?.signal)
        assertEquals("202612270089", jsonArr?.periodId)

        val plainText = SignalFeedClient.parseBody(
            body = "PERIOD 139393932881 RESULT BIG",
            sourceName = "TextFeed",
            formatPreference = "PLAIN_TEXT"
        )
        assertNotNull(plainText)
        assertEquals("BIG", plainText?.signal)
        assertEquals("139393932881", plainText?.periodId)

        // Malformed payload must return null — never invent a fake signal!
        val invalid = SignalFeedClient.parseBody(
            body = """{"status":"error","message":"service unavailable"}""",
            sourceName = "AuthFeed",
            formatPreference = "AUTO"
        )
        assertNull(invalid)
    }

    // TEST 3: Disable both systems. Verify signal generation stops strictly.
    @Test
    fun test3_bothDisabled_stopsSignalGeneration() {
        val activeSystem = SignalSourceResolver.resolveActiveSystem(
            system1Enabled = false,
            system2Enabled = false,
            priority = "SYSTEM_1"
        )
        assertEquals("NONE", activeSystem)

        val s1Eval = PeriodHistorySignalEngine.evaluate(
            enabled = false,
            offsetRaw = 20,
            currentPeriodId = "139393932881",
            orderedCompletedHistoryNewestFirst = emptyList()
        )
        assertEquals(HistorySignalStatus.DISABLED, s1Eval.status)
        assertNull(s1Eval.generatedSignal)
    }

    // TEST 4: Switch between both signal systems when both are ON (including back from SYS 2 -> SYS 1).
    @Test
    fun test4_switchBetweenBothSystemsWhenBothEnabled() {
        assertEquals(
            "SYSTEM_1",
            SignalSourceResolver.resolveActiveSystem(system1Enabled = true, system2Enabled = true, priority = "SYSTEM_1")
        )
        assertEquals(
            "SYSTEM_2",
            SignalSourceResolver.resolveActiveSystem(system1Enabled = true, system2Enabled = true, priority = "SYSTEM_2")
        )
        assertEquals(
            "SYSTEM_1",
            SignalSourceResolver.resolveActiveSystem(system1Enabled = true, system2Enabled = true, priority = "SYSTEM_1")
        )
    }

    // TEST 5 & TEST 6: Independent floating button positions, saved settings, last processed period & bot state survive reopen.
    @Test
    fun test5_and_test6_independentFloatingPositionsAndStatePersistAcrossReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val writer = LocalPrefsStore(context)

        writer.setDualSignalSettings(
            system1Enabled = true,
            system1Offset = 15,
            system2Enabled = true,
            activeSignalPriority = "SYSTEM_2",
            externalDataFormat = "JSON_OBJECT"
        )
        writer.setSignalBotPosition(xFrac = 0.12f, yFrac = 0.24f)
        writer.setSignalBotExpanded(true)
        writer.setSignalBotVisible(true)

        writer.setAutoBotPosition(xFrac = 0.78f, yFrac = 0.66f)
        writer.setAutoBotExpanded(false)
        writer.setAutoBotVisible(true)

        writer.setLastProcessedPeriod(periodId = "SIM-20261227-0042", updateTime = "14:22:10")
        writer.setSavedBotStatus(BotStatus.PAUSED.name)

        // Simulate reopen with fresh LocalPrefsStore instance reading same DataStore
        val reopened = LocalPrefsStore(context)
        assertEquals(true, reopened.system1EnabledFlow.first())
        assertEquals(15, reopened.system1OffsetFlow.first())
        assertEquals(true, reopened.system2EnabledFlow.first())
        assertEquals("SYSTEM_2", reopened.activeSignalPriorityFlow.first())
        assertEquals("JSON_OBJECT", reopened.externalDataFormatFlow.first())

        // Verify both buttons saved INDEPENDENT coordinates
        assertEquals(0.12f, reopened.signalBotXFracFlow.first(), 0.001f)
        assertEquals(0.24f, reopened.signalBotYFracFlow.first(), 0.001f)
        assertEquals(true, reopened.signalBotExpandedFlow.first())

        assertEquals(0.78f, reopened.autoBotXFracFlow.first(), 0.001f)
        assertEquals(0.66f, reopened.autoBotYFracFlow.first(), 0.001f)
        assertEquals(false, reopened.autoBotExpandedFlow.first())

        // Verify last processed period & bot state restored
        assertEquals("SIM-20261227-0042", reopened.lastProcessedPeriodIdFlow.first())
        assertEquals("14:22:10", reopened.lastSignalUpdateTimeFlow.first())
        assertEquals("PAUSED", reopened.savedBotStatusFlow.first())

        // Verify duplicate period guard
        assertFalse(SignalSourceResolver.shouldProcessPeriod("SIM-20261227-0042", reopened.lastProcessedPeriodIdFlow.first()))
        assertTrue(SignalSourceResolver.shouldProcessPeriod("SIM-20261227-0043", reopened.lastProcessedPeriodIdFlow.first()))
    }

    // TEST 7: Missing/insufficient historical records NEVER generate fake signals.
    @Test
    fun test7_insufficientHistoricalRecords_neverGeneratesFakeSignal() {
        val onlyTenRecords = (0 until 10).map { idx ->
            HistoricalPeriodDoc(
                id = "hp_$idx",
                periodId = "1393939328${70 - idx}",
                resultLabel = "BIG",
                resultNumber = 7L,
                sequenceOrder = (100L - idx)
            )
        }
        val ordered = PeriodHistorySignalEngine.buildOrderedRecords(onlyTenRecords, emptyList())
        val eval = PeriodHistorySignalEngine.evaluate(
            enabled = true,
            offsetRaw = 20,
            currentPeriodId = "139393932881",
            orderedCompletedHistoryNewestFirst = ordered
        )
        assertEquals(HistorySignalStatus.INSUFFICIENT_HISTORY, eval.status)
        assertEquals(10, eval.availableCount)
        assertNull(eval.generatedSignal)
        assertNull(eval.sourcePeriodId)
        assertTrue(eval.messageEn.contains("Data unavailable", ignoreCase = true))

        // Verify duplicate period IDs in history do not inflate available count
        val dupedRecords = onlyTenRecords + onlyTenRecords.map { it.copy(id = "${it.id}_dup") }
        val dedupedOrdered = PeriodHistorySignalEngine.buildOrderedRecords(dupedRecords, emptyList())
        assertEquals(10, dedupedOrdered.size)

        // Verify virtual Step Maker simulation still calculates progression properly
        val cfg = UserConfig(initialBet = 2.0, multiplier = 2.0, maxSteps = 5L, virtualBalance = 500.0)
        val seq = SimulationEngine.buildStepSequence(cfg)
        assertEquals(2.0, seq[0].amount, 0.01)
        assertEquals(4.0, seq[1].amount, 0.01)
        assertEquals(8.0, seq[2].amount, 0.01)
        val simRes = SimulationEngine.executeSimulatedRound(
            config = cfg,
            roundId = "SIM-TEST-0001",
            prediction = SignalPrediction(signal = "BIG", confidence = 100, reasonBn = "test", reasonEn = "test"),
            mode = "AUTO"
        )
        assertEquals("SIM-TEST-0001", simRes.round.roundId)
        assertEquals(1L, simRes.nextTotalBets)
    }
}
