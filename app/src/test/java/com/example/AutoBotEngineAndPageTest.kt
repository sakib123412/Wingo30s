package com.example

import com.example.data.SimRound
import com.example.data.UserConfig
import com.example.domain.AppPage
import com.example.domain.AutoBotStateMachine
import com.example.domain.MarketSyncStatus
import com.example.domain.PendingVirtualBet
import com.example.domain.SignalGateResult
import com.example.domain.SignalPrediction
import com.example.domain.SimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutoBotEngineAndPageTest {

    private fun baseConfig(
        virtualBalance: Double = 1000.0,
        initialBet: Double = 10.0,
        maxSteps: Long = 5L,
        multiplier: Double = 2.0,
        maxBetLimit: Double = 500.0,
        stopLossLimit: Double = 200.0,
        takeProfitLimit: Double = 300.0,
        currentStep: Long = 1L,
        netProfitLoss: Double = 0.0
    ): UserConfig = UserConfig(
        virtualBalance = virtualBalance,
        initialBet = initialBet,
        maxSteps = maxSteps,
        multiplier = multiplier,
        maxBetLimit = maxBetLimit,
        stopLossLimit = stopLossLimit,
        takeProfitLimit = takeProfitLimit,
        currentStep = currentStep,
        netProfitLoss = netProfitLoss
    )

    @Test
    fun checkCanStart_blocksLowBalanceAndBothSystemsOff() {
        val lowBal = baseConfig(virtualBalance = 5.0, initialBet = 10.0)
        assertNotNull(AutoBotStateMachine.checkCanStart(lowBal, "SYSTEM_1"))

        val valid = baseConfig(virtualBalance = 100.0, initialBet = 10.0)
        assertNotNull(AutoBotStateMachine.checkCanStart(valid, "NONE"))
        assertNull(AutoBotStateMachine.checkCanStart(valid, "SYSTEM_1"))
        assertNull(AutoBotStateMachine.checkCanStart(valid, "SYSTEM_2"))
    }

    @Test
    fun evaluateSignalGate_system1_handlesNotConfiguredDisconnectedReadyAndDuplicate() {
        val cfg = baseConfig(currentStep = 2L, initialBet = 10.0, multiplier = 2.0)
        val validPrediction = SignalPrediction(
            signal = "BIG",
            confidence = 100,
            reasonBn = "20P হিস্ট্রি BIG",
            reasonEn = "20P history BIG",
            originSystem = "SYSTEM_1",
            originLabel = "SYS-1 (20P)",
            periodId = "20261227001",
            isSignalAvailable = true
        )

        val notCfg = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = "SYSTEM_1",
            periodId = "20261227001",
            lastProcessedPeriodId = "",
            prediction = validPrediction,
            historicalDataSource = "AUTHORIZED_API",
            marketSyncStatus = MarketSyncStatus.NOT_CONFIGURED,
            externalConnectionStatus = "DISABLED",
            externalLastError = null,
            syncStatusMessage = "",
            nowMs = 1000L
        )
        assertTrue(notCfg is SignalGateResult.BlockedError)

        val stale = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = "SYSTEM_1",
            periodId = "20261227001",
            lastProcessedPeriodId = "",
            prediction = validPrediction,
            historicalDataSource = "AUTHORIZED_API",
            marketSyncStatus = MarketSyncStatus.STALE,
            externalConnectionStatus = "DISABLED",
            externalLastError = null,
            syncStatusMessage = "Feed stale",
            nowMs = 1000L
        )
        assertTrue(stale is SignalGateResult.BlockedError)
        assertEquals("Feed stale", (stale as SignalGateResult.BlockedError).errorMessage)

        val ready = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = "SYSTEM_1",
            periodId = "20261227001",
            lastProcessedPeriodId = "20261227000",
            prediction = validPrediction,
            historicalDataSource = "AUTHORIZED_API",
            marketSyncStatus = MarketSyncStatus.CONNECTED,
            externalConnectionStatus = "DISABLED",
            externalLastError = null,
            syncStatusMessage = "OK",
            nowMs = 1000L
        )
        assertTrue(ready is SignalGateResult.Ready)
        val pending = (ready as SignalGateResult.Ready).pendingBet
        assertEquals("BIG", pending.signal)
        assertEquals(20.0, pending.betAmount, 0.001)
        assertEquals(2, pending.stepNumber)

        val dup = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = "SYSTEM_1",
            periodId = "20261227001",
            lastProcessedPeriodId = "20261227001",
            prediction = validPrediction,
            historicalDataSource = "AUTHORIZED_API",
            marketSyncStatus = MarketSyncStatus.CONNECTED,
            externalConnectionStatus = "DISABLED",
            externalLastError = null,
            syncStatusMessage = "OK",
            nowMs = 1000L
        )
        assertTrue(dup is SignalGateResult.Waiting)
    }

    @Test
    fun evaluateSignalGate_system2_handlesErrorDisabledWaitingAndConnected() {
        val cfg = baseConfig(maxBetLimit = 15.0, initialBet = 10.0, multiplier = 2.0, currentStep = 2L)
        val validSmall = SignalPrediction(
            signal = "SMALL",
            confidence = 85,
            reasonBn = "External SMALL",
            reasonEn = "External SMALL",
            originSystem = "SYSTEM_2",
            originLabel = "SYS-2: FeedA",
            periodId = "P-900",
            isSignalAvailable = true
        )

        val err = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = "SYSTEM_2",
            periodId = "P-900",
            lastProcessedPeriodId = "",
            prediction = validSmall,
            historicalDataSource = "MANUAL",
            marketSyncStatus = MarketSyncStatus.CONNECTED,
            externalConnectionStatus = "ERROR",
            externalLastError = "HTTP 503",
            syncStatusMessage = "",
            nowMs = 1000L
        )
        assertTrue(err is SignalGateResult.BlockedError)
        assertEquals("HTTP 503", (err as SignalGateResult.BlockedError).errorMessage)

        val disabled = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = "SYSTEM_2",
            periodId = "P-900",
            lastProcessedPeriodId = "",
            prediction = validSmall,
            historicalDataSource = "MANUAL",
            marketSyncStatus = MarketSyncStatus.CONNECTED,
            externalConnectionStatus = "DISABLED",
            externalLastError = null,
            syncStatusMessage = "",
            nowMs = 1000L
        )
        assertTrue(disabled is SignalGateResult.BlockedError)

        val waiting = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = "SYSTEM_2",
            periodId = "P-900",
            lastProcessedPeriodId = "",
            prediction = validSmall,
            historicalDataSource = "MANUAL",
            marketSyncStatus = MarketSyncStatus.CONNECTED,
            externalConnectionStatus = "CONNECTING",
            externalLastError = null,
            syncStatusMessage = "",
            nowMs = 1000L
        )
        assertTrue(waiting is SignalGateResult.Waiting)

        val ready = AutoBotStateMachine.evaluateSignalGate(
            config = cfg,
            activeSystem = "SYSTEM_2",
            periodId = "P-900",
            lastProcessedPeriodId = "",
            prediction = validSmall,
            historicalDataSource = "MANUAL",
            marketSyncStatus = MarketSyncStatus.CONNECTED,
            externalConnectionStatus = "CONNECTED",
            externalLastError = null,
            syncStatusMessage = "",
            nowMs = 1000L
        )
        assertTrue(ready is SignalGateResult.Ready)
        // Step 2 would be 20.0, capped by maxBetLimit = 15.0
        assertEquals(15.0, (ready as SignalGateResult.Ready).pendingBet.betAmount, 0.001)
    }

    @Test
    fun resolvePendingBet_updatesBalanceStepAndStopLimitsDeterministically() {
        val cfg = baseConfig(
            virtualBalance = 100.0,
            initialBet = 10.0,
            maxSteps = 3L,
            stopLossLimit = 25.0,
            takeProfitLimit = 15.0
        )
        val pendingBig = PendingVirtualBet(
            periodId = "P-101",
            signal = "BIG",
            betAmount = 20.0,
            stepNumber = 2,
            originSystem = "SYSTEM_1",
            originLabel = "SYS-1",
            confidence = 100,
            reasonBn = "BIG",
            reasonEn = "BIG",
            placedAtMs = 123L
        )

        // Forced digit 7 -> BIG -> WIN (+19.20), triggers takeProfitLimit (15.0), resets step to 1
        val winRes = SimulationEngine.resolvePendingBet(cfg, pendingBig, mode = "AUTO", forcedDigit = 7)
        assertEquals("WIN", winRes.round.outcome)
        assertEquals(19.20, winRes.round.profitDelta, 0.001)
        assertEquals(119.20, winRes.nextBalance, 0.001)
        assertEquals(1L, winRes.nextStep)
        assertNotNull(winRes.stopReasonEn)
        assertTrue(winRes.stopReasonEn!!.contains("Take-profit"))

        // Forced digit 2 -> SMALL -> LOSS (-20.00), advances step to 3
        val lossRes = SimulationEngine.resolvePendingBet(cfg, pendingBig, mode = "AUTO", forcedDigit = 2)
        assertEquals("LOSS", lossRes.round.outcome)
        assertEquals(-20.00, lossRes.round.profitDelta, 0.001)
        assertEquals(80.00, lossRes.nextBalance, 0.001)
        assertEquals(3L, lossRes.nextStep)
        assertNull(lossRes.stopReasonEn)

        // At maxStep (3) and another loss -> resets step to 1 and stops with max step reason
        val maxStepBet = pendingBig.copy(stepNumber = 3, betAmount = 30.0)
        val maxLoss = SimulationEngine.resolvePendingBet(cfg, maxStepBet, mode = "AUTO", forcedDigit = 1)
        assertEquals(1L, maxLoss.nextStep)
        assertNotNull(maxLoss.stopReasonEn)
        assertTrue(maxLoss.stopReasonEn!!.contains("Maximum step"))

        // Stop-loss trigger check
        val slCfg = baseConfig(virtualBalance = 100.0, initialBet = 10.0, maxSteps = 5L, stopLossLimit = 20.0)
        val slLoss = SimulationEngine.resolvePendingBet(slCfg, pendingBig, mode = "AUTO", forcedDigit = 0)
        assertNotNull(slLoss.stopReasonEn)
        assertTrue(slLoss.stopReasonEn!!.contains("Stop-loss"))
    }

    @Test
    fun appPagesAndEventLogRingCapAndResultSummary() {
        val expectedPages = listOf(
            AppPage.HOME,
            AppPage.DASHBOARD,
            AppPage.SIGNAL_PANEL,
            AppPage.WINGO_SIMULATOR,
            AppPage.SETTINGS,
            AppPage.ADMIN_PANEL
        )
        assertEquals(expectedPages, AppPage.entries)

        var log = emptyList<String>()
        for (i in 1..30) {
            log = AutoBotStateMachine.appendEvent(log, "12:00:$i", "Event $i", maxEntries = 25)
        }
        assertEquals(25, log.size)
        assertTrue(log.first().contains("Event 30"))
        assertTrue(log.last().contains("Event 6"))

        val round = SimRound(
            roundId = "P-5",
            signal = "BIG",
            resultNumber = 8L,
            resultLabel = "BIG",
            outcome = "WIN",
            stepNumber = 2L,
            profitDelta = 19.2
        )
        val summary = AutoBotStateMachine.formatResultSummary(round)
        assertTrue(summary.contains("WIN"))
        assertTrue(summary.contains("+19.20 BDT"))
        assertTrue(summary.contains("BIG vs BIG(8)"))
        assertTrue(summary.contains("S2"))
    }
}
