package com.example.data.demo

import com.example.data.local.AllocationEntity
import com.example.data.local.DistributionEntity
import com.example.data.local.WalletEntity
import com.example.domain.engine.DistributionEngine
import com.example.domain.model.AutomatedRuleType
import com.example.domain.model.DistributionMethod
import com.example.domain.model.SimulationStatus
import java.util.Calendar

object DemoDataGenerator {

    fun createDefaultWallets(nowMillis: Long = System.currentTimeMillis()): List<WalletEntity> {
        return listOf(
            WalletEntity(
                name = "Cold Vault Primary",
                demoIdentifier = "DEMO-WALLET-001",
                category = "Cold Vault",
                isEnabled = true,
                totalReceivedSats = 165_000_000L,
                allocationCount = 4,
                createdAtMillis = nowMillis - 95L * DAY_MS,
                notes = "Simulated deep cold-storage destination."
            ),
            WalletEntity(
                name = "Treasury Reserve",
                demoIdentifier = "DEMO-WALLET-002",
                category = "Treasury",
                isEnabled = true,
                totalReceivedSats = 122_500_000L,
                allocationCount = 4,
                createdAtMillis = nowMillis - 90L * DAY_MS,
                notes = "Simulated multi-quarter reserve allocation pool."
            ),
            WalletEntity(
                name = "Operations Liquidity",
                demoIdentifier = "DEMO-WALLET-003",
                category = "Operations",
                isEnabled = true,
                totalReceivedSats = 77_500_000L,
                allocationCount = 3,
                createdAtMillis = nowMillis - 75L * DAY_MS,
                notes = "Simulated day-to-day operational demo bucket."
            ),
            WalletEntity(
                name = "Long-Term Savings",
                demoIdentifier = "DEMO-WALLET-004",
                category = "Savings",
                isEnabled = true,
                totalReceivedSats = 65_000_000L,
                allocationCount = 3,
                createdAtMillis = nowMillis - 60L * DAY_MS,
                notes = "Simulated multi-year savings destination."
            ),
            WalletEntity(
                name = "Tax & Compliance",
                demoIdentifier = "DEMO-WALLET-005",
                category = "Compliance",
                isEnabled = true,
                totalReceivedSats = 45_000_000L,
                allocationCount = 2,
                createdAtMillis = nowMillis - 45L * DAY_MS,
                notes = "Simulated tax escrow destination."
            ),
            WalletEntity(
                name = "Legacy Sandbox (Paused)",
                demoIdentifier = "DEMO-WALLET-006",
                category = "Archive",
                isEnabled = false,
                totalReceivedSats = 0L,
                allocationCount = 0,
                createdAtMillis = nowMillis - 30L * DAY_MS,
                notes = "Disabled wallet example — excluded from active splits."
            )
        )
    }

    data class SeededDistributionBundle(
        val distribution: DistributionEntity,
        val allocations: List<AllocationEntity>
    )

    fun createSeededDistributions(
        wallets: List<WalletEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<SeededDistributionBundle> {
        if (wallets.size < 5) return emptyList()
        val w1 = wallets[0]
        val w2 = wallets[1]
        val w3 = wallets[2]
        val w4 = wallets[3]
        val w5 = wallets[4]

        fun monthAgo(months: Int, dayOffset: Int): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.MONTH, -months)
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            return cal.timeInMillis
        }

        val bundles = mutableListOf<SeededDistributionBundle>()

        // 1. 3 months ago — Equal Distribution (1.20 BTC across 4 wallets)
        bundles += buildBundle(
            ref = "SIM-TX-2409-EQ01",
            createdAt = monthAgo(3, 2),
            method = DistributionMethod.EQUAL,
            ruleType = null,
            status = SimulationStatus.COMPLETED_SIMULATION,
            sourceBefore = 620_000_000L,
            requested = 120_000_000L,
            feeSats = 2_796L,
            vBytes = 233,
            allocs = listOf(
                w1 to 30_000_000L,
                w2 to 30_000_000L,
                w3 to 30_000_000L,
                w4 to 30_000_000L
            ),
            notes = "Quarterly equal split simulation across 4 core demo wallets."
        )

        // 2. 2 months ago — Automated Rules (Weighted 40/30/20/10 on 1.50 BTC)
        bundles += buildBundle(
            ref = "SIM-TX-2410-RL02",
            createdAt = monthAgo(2, 5),
            method = DistributionMethod.AUTOMATED_RULE,
            ruleType = AutomatedRuleType.WEIGHTED,
            status = SimulationStatus.COMPLETED_SIMULATION,
            sourceBefore = 650_000_000L,
            requested = 150_000_000L,
            feeSats = 2_796L,
            vBytes = 233,
            allocs = listOf(
                w1 to 60_000_000L,
                w2 to 45_000_000L,
                w3 to 30_000_000L,
                w5 to 15_000_000L
            ),
            notes = "Weighted treasury rule (4:3:2:1) simulation."
        )

        // 3. 1 month ago — Custom Distribution (0.95 BTC)
        bundles += buildBundle(
            ref = "SIM-TX-2411-CS03",
            createdAt = monthAgo(1, 3),
            method = DistributionMethod.CUSTOM,
            ruleType = null,
            status = SimulationStatus.SIMULATED,
            sourceBefore = 595_000_000L,
            requested = 95_000_000L,
            feeSats = 2_424L,
            vBytes = 202,
            allocs = listOf(
                w1 to 40_000_000L,
                w2 to 25_000_000L,
                w5 to 30_000_000L
            ),
            notes = "Custom manual allocation with tax reserve priority."
        )

        // 4. 10 days ago — Random Seeded Distribution (0.60 BTC, seed 4201)
        bundles += buildBundle(
            ref = "SIM-TX-2412-RN04",
            createdAt = nowMillis - 10L * DAY_MS,
            method = DistributionMethod.RANDOM,
            ruleType = null,
            status = SimulationStatus.COMPLETED_SIMULATION,
            sourceBefore = 560_000_000L,
            requested = 60_000_000L,
            feeSats = 2_424L,
            vBytes = 202,
            allocs = listOf(
                w1 to 25_000_000L,
                w3 to 17_500_000L,
                w4 to 17_500_000L
            ),
            notes = "Seeded random simulation (Seed #4201)."
        )

        // 5. 3 days ago — Scheduled Simulation (0.50 BTC, 4 weekly events)
        bundles += buildBundle(
            ref = "SIM-TX-2412-SC05",
            createdAt = nowMillis - 3L * DAY_MS,
            method = DistributionMethod.SCHEDULED,
            ruleType = null,
            status = SimulationStatus.PREPARED,
            sourceBefore = 550_000_000L,
            requested = 50_000_000L,
            feeSats = 8_160L,
            vBytes = 680,
            allocs = listOf(
                w1 to 10_000_000L,
                w2 to 22_500_000L,
                w4 to 17_500_000L
            ),
            scheduleSummary = "Weekly · 4 simulated events",
            notes = "4-week recurring simulation plan."
        )

        return bundles
    }

    private fun buildBundle(
        ref: String,
        createdAt: Long,
        method: DistributionMethod,
        ruleType: AutomatedRuleType?,
        status: SimulationStatus,
        sourceBefore: Long,
        requested: Long,
        feeSats: Long,
        vBytes: Int,
        allocs: List<Pair<WalletEntity, Long>>,
        scheduleSummary: String? = null,
        notes: String = ""
    ): SeededDistributionBundle {
        val totalAlloc = allocs.sumOf { it.second }
        val remainingAfter = (sourceBefore - totalAlloc - feeSats).coerceAtLeast(0L)
        val dist = DistributionEntity(
            referenceCode = ref,
            createdAtMillis = createdAt,
            methodName = method.name,
            ruleTypeName = ruleType?.name,
            statusName = status.name,
            sourceBalanceBeforeSats = sourceBefore,
            requestedAmountSats = requested,
            totalAllocatedSats = totalAlloc,
            unallocatedRemainderSats = (requested - totalAlloc).coerceAtLeast(0L),
            simulatedFeeSats = feeSats,
            estimatedVBytes = vBytes,
            remainingBalanceAfterSats = remainingAfter,
            destinationCount = allocs.size,
            scheduleSummary = scheduleSummary,
            notes = notes
        )
        val allocationEntities = allocs.map { (wallet, amount) ->
            AllocationEntity(
                distributionId = 0L,
                walletId = wallet.id,
                walletName = wallet.name,
                demoIdentifier = wallet.demoIdentifier,
                amountSats = amount,
                percentageBps = DistributionEngine.computePercentageBps(amount, requested)
            )
        }
        return SeededDistributionBundle(dist, allocationEntities)
    }

    private const val DAY_MS = 24L * 60L * 60L * 1000L
}
