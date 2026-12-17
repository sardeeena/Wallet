package com.example

import com.example.domain.engine.DistributionEngine
import com.example.domain.engine.WalletValidator
import com.example.domain.model.AutomatedRuleType
import com.example.domain.model.BtcFormatter
import com.example.domain.model.BtcUnits
import com.example.domain.model.DemoWallet
import com.example.domain.model.FeeTier
import com.example.domain.model.ScheduleFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DistributionEngineTest {

    private val w1 = DemoWallet(id = 1L, name = "Cold Vault", demoIdentifier = "DEMO-WALLET-001", category = "Cold", isEnabled = true)
    private val w2 = DemoWallet(id = 2L, name = "Treasury", demoIdentifier = "DEMO-WALLET-002", category = "Treasury", isEnabled = true)
    private val w3 = DemoWallet(id = 3L, name = "Operations", demoIdentifier = "DEMO-WALLET-003", category = "Ops", isEnabled = true)
    private val wDisabled = DemoWallet(id = 4L, name = "Paused", demoIdentifier = "DEMO-WALLET-004", category = "Archive", isEnabled = false)

    @Test
    fun `satoshi precision parsing and formatting handles 8 decimals without float loss`() {
        assertEquals(500_000_000L, BtcUnits.DEFAULT_DEMO_BALANCE_SATS)
        assertEquals(100_000_000L, BtcFormatter.parseBtcToSatoshis("1.00000000"))
        assertEquals(1L, BtcFormatter.parseBtcToSatoshis("0.00000001"))
        assertNull(BtcFormatter.parseBtcToSatoshis("0.000000001"))
        assertNull(BtcFormatter.parseBtcToSatoshis("-1.0"))
        assertEquals("5.00000000 BTC", BtcFormatter.formatBtc(500_000_000L, 8))
        assertEquals("1.23 BTC", BtcFormatter.formatBtc(123_450_000L, 2))
        assertEquals("500,000,000 sats", BtcFormatter.formatSatoshis(500_000_000L))
    }

    @Test
    fun `equal distribution handles indivisible remainder satoshis accurately`() {
        val requested = 100_000_001L // 1.00000001 BTC across 3 wallets
        val plan = DistributionEngine.calculateEqual(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = requested,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            feeTier = FeeTier.STANDARD
        )

        assertTrue(plan.isValid)
        assertEquals(3, plan.allocations.size)
        assertEquals(33_333_334L, plan.allocations[0].amountSats)
        assertEquals(33_333_334L, plan.allocations[1].amountSats)
        assertEquals(33_333_333L, plan.allocations[2].amountSats)
        assertEquals(requested, plan.totalRecipientAllocationsSats)
        assertEquals(0L, plan.unallocatedRemainderSats)
        // Balance accounting invariant:
        assertEquals(
            plan.sourceBalanceSats,
            plan.totalRecipientAllocationsSats + plan.simulatedFeeSats + plan.remainingBalanceSats
        )
    }

    @Test
    fun `random distribution is deterministic with seed and respects min max bounds`() {
        val requested = 150_000_000L
        val min = 20_000_000L
        val max = 80_000_000L

        val planA = DistributionEngine.calculateRandom(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = requested,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            minAllocationSats = min,
            maxAllocationSats = max,
            seed = 2026L
        )
        val planB = DistributionEngine.calculateRandom(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = requested,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            minAllocationSats = min,
            maxAllocationSats = max,
            seed = 2026L
        )
        val planC = DistributionEngine.calculateRandom(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = requested,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            minAllocationSats = min,
            maxAllocationSats = max,
            seed = 9999L
        )

        assertTrue(planA.isValid)
        assertEquals(requested, planA.totalRecipientAllocationsSats)
        assertEquals(planA.allocations, planB.allocations)
        assertNotEquals(planA.allocations, planC.allocations)
        assertTrue(planA.allocations.all { it.amountSats in min..max })
    }

    @Test
    fun `random distribution explains impossible min or max constraints`() {
        val impossibleMin = DistributionEngine.calculateRandom(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 50_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            minAllocationSats = 20_000_000L, // 3 * 20M = 60M > 50M
            maxAllocationSats = 40_000_000L,
            seed = 1L
        )
        assertFalse(impossibleMin.isValid)
        assertTrue(impossibleMin.validationErrors.any { it.contains("minimum allocation", ignoreCase = true) })

        val impossibleMax = DistributionEngine.calculateRandom(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            minAllocationSats = 10_000_000L,
            maxAllocationSats = 30_000_000L, // 3 * 30M = 90M < 100M
            seed = 1L
        )
        assertFalse(impossibleMax.isValid)
        assertTrue(impossibleMax.validationErrors.any { it.contains("maximum allocation", ignoreCase = true) })
    }

    @Test
    fun `custom distribution validates exact sum and rejects invalid or zero allocations`() {
        val validPlan = DistributionEngine.calculateCustom(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            customAmountsSats = mapOf(1L to 50_000_000L, 2L to 30_000_000L, 3L to 20_000_000L)
        )
        assertTrue(validPlan.isValid)
        assertEquals(100_000_000L, validPlan.totalRecipientAllocationsSats)

        val mismatchPlan = DistributionEngine.calculateCustom(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2),
            customAmountsSats = mapOf(1L to 50_000_000L, 2L to 40_000_000L)
        )
        assertFalse(mismatchPlan.isValid)

        val zeroAllocPlan = DistributionEngine.calculateCustom(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2),
            customAmountsSats = mapOf(1L to 100_000_000L, 2L to 0L)
        )
        assertFalse(zeroAllocPlan.isValid)
    }

    @Test
    fun `automated rules support percentages, weights, fixed, and remaining balance`() {
        val customPct = DistributionEngine.calculateAutomatedRule(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_003L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            ruleType = AutomatedRuleType.CUSTOM_PERCENTAGES,
            percentagesBps = mapOf(1L to 5000, 2L to 3000, 3L to 2000)
        )
        assertTrue(customPct.isValid)
        assertEquals(100_000_003L, customPct.totalRecipientAllocationsSats)

        val badPct = DistributionEngine.calculateAutomatedRule(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2),
            ruleType = AutomatedRuleType.CUSTOM_PERCENTAGES,
            percentagesBps = mapOf(1L to 6000, 2L to 3000) // 90% != 100%
        )
        assertFalse(badPct.isValid)

        val weighted = DistributionEngine.calculateAutomatedRule(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_001L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            ruleType = AutomatedRuleType.WEIGHTED,
            weights = mapOf(1L to 3, 2L to 2, 3L to 1)
        )
        assertTrue(weighted.isValid)
        assertEquals(100_000_001L, weighted.totalRecipientAllocationsSats)

        val fixedWithRemainder = DistributionEngine.calculateAutomatedRule(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2),
            ruleType = AutomatedRuleType.FIXED_AMOUNT,
            fixedAmountsSats = mapOf(1L to 30_000_000L, 2L to 20_000_000L)
        )
        assertTrue(fixedWithRemainder.isValid)
        assertEquals(50_000_000L, fixedWithRemainder.totalRecipientAllocationsSats)
        assertEquals(50_000_000L, fixedWithRemainder.unallocatedRemainderSats)
        assertEquals(
            fixedWithRemainder.requestedAmountSats,
            fixedWithRemainder.totalRecipientAllocationsSats + fixedWithRemainder.unallocatedRemainderSats
        )

        val remainingRouting = DistributionEngine.calculateAutomatedRule(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 100_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2, w3),
            ruleType = AutomatedRuleType.REMAINING_BALANCE,
            fixedAmountsSats = mapOf(1L to 25_000_000L, 2L to 15_000_000L),
            remainderWalletId = 3L
        )
        assertTrue(remainingRouting.isValid)
        assertEquals(60_000_000L, remainingRouting.allocations.first { it.walletId == 3L }.amountSats)
    }

    @Test
    fun `scheduled simulation generates events and validates total commitment with fees`() {
        val start = 1_797_500_000_000L
        val plan = DistributionEngine.calculateScheduled(
            sourceBalanceSats = 500_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2),
            startDateMillis = start,
            frequency = ScheduleFrequency.WEEKLY,
            eventCount = 4,
            amountPerEventSats = 25_000_000L
        )
        assertTrue(plan.isValid)
        assertEquals(4, plan.scheduledEvents.size)
        assertEquals(100_000_000L, plan.totalRecipientAllocationsSats)
        assertEquals(
            plan.sourceBalanceSats,
            plan.totalRecipientAllocationsSats + plan.simulatedFeeSats + plan.remainingBalanceSats
        )
        assertTrue(plan.scheduledEvents[1].scheduledDateMillis > plan.scheduledEvents[0].scheduledDateMillis)
    }

    @Test
    fun `insufficient balance including simulated fee and disabled wallets are rejected`() {
        // Balance = 1.0 BTC, requested = 1.0 BTC -> fee pushes total deduction over 1.0 BTC
        val feeOverflow = DistributionEngine.calculateEqual(
            sourceBalanceSats = 100_000_000L,
            requestedAmountSats = 100_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, w2),
            feeTier = FeeTier.STANDARD
        )
        assertFalse(feeOverflow.isValid)
        assertTrue(feeOverflow.validationErrors.any { it.contains("Insufficient", ignoreCase = true) })

        val disabledPlan = DistributionEngine.calculateEqual(
            sourceBalanceSats = 500_000_000L,
            requestedAmountSats = 50_000_000L,
            retainedAmountSats = 0L,
            wallets = listOf(w1, wDisabled)
        )
        assertFalse(disabledPlan.isValid)
        assertTrue(disabledPlan.validationErrors.any { it.contains("Disabled", ignoreCase = true) })
    }

    @Test
    fun `wallet validator rejects duplicate identifiers and real bitcoin address patterns`() {
        val dupErrors = WalletValidator.validateWalletInput(
            name = "Duplicate",
            demoIdentifier = "demo-wallet-001",
            existingWallets = listOf(w1)
        )
        assertTrue(dupErrors.any { it.contains("Duplicate", ignoreCase = true) })
        assertTrue(WalletValidator.isLikelyRealBitcoinAddress("bc1qxy2kgdygjrsqtzq2n0yrf2493p83kkfjhx0wlh"))
        assertFalse(WalletValidator.isLikelyRealBitcoinAddress("DEMO-WALLET-099"))
    }
}
