package com.example.data.repository

import com.example.data.demo.DemoDataGenerator
import com.example.data.local.AllocationEntity
import com.example.data.local.DistributionDao
import com.example.data.local.DistributionEntity
import com.example.data.local.DistributionWithAllocations
import com.example.data.local.WalletDao
import com.example.data.local.WalletEntity
import com.example.data.preferences.PreferencesManager
import com.example.domain.model.AppSettings
import com.example.domain.model.AutomatedRuleType
import com.example.domain.model.BtcUnits
import com.example.domain.model.DemoWallet
import com.example.domain.model.DistributionAllocationRecord
import com.example.domain.model.DistributionMethod
import com.example.domain.model.DistributionRecord
import com.example.domain.model.DistributionSimulationPlan
import com.example.domain.model.FeeTier
import com.example.domain.model.SimulationStatus
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class BitcoinSplitterRepository(
    private val walletDao: WalletDao,
    private val distributionDao: DistributionDao,
    private val preferencesManager: PreferencesManager
) {

    val settingsFlow: Flow<AppSettings> = preferencesManager.settingsFlow

    val walletsFlow: Flow<List<DemoWallet>> = walletDao.observeAllWallets().map { list ->
        list.map { it.toDomain() }
    }

    val distributionsFlow: Flow<List<DistributionRecord>> =
        distributionDao.observeAllDistributions().map { list ->
            list.map { it.toDomain() }
        }

    fun observeDistributionById(id: Long): Flow<DistributionRecord?> =
        distributionDao.observeDistributionById(id).map { it?.toDomain() }

    fun observeAllocationsForWallet(walletId: Long): Flow<List<DistributionAllocationRecord>> =
        distributionDao.observeAllocationsForWallet(walletId).map { list ->
            list.map { it.toDomain() }
        }

    suspend fun ensureDemoDataSeeded() {
        val alreadySeeded = preferencesManager.hasSeededDemoData()
        if (!alreadySeeded) {
            seedInitialDemoState()
        }
    }

    suspend fun seedInitialDemoState() {
        distributionDao.deleteAllAllocations()
        distributionDao.deleteAllDistributions()
        walletDao.deleteAllWallets()

        val now = System.currentTimeMillis()
        val walletEntities = DemoDataGenerator.createDefaultWallets(now)
        walletDao.insertAll(walletEntities)
        val insertedWallets = walletDao.getAllWalletsOnce()

        val seededBundles = DemoDataGenerator.createSeededDistributions(insertedWallets, now)
        for (bundle in seededBundles) {
            distributionDao.recordDistributionWithAllocations(bundle.distribution, bundle.allocations)
        }

        preferencesManager.setAvailableBalanceSats(BtcUnits.DEFAULT_DEMO_BALANCE_SATS)
        preferencesManager.markDemoDataSeeded(true)
    }

    suspend fun resetDemoBalanceOnly() {
        preferencesManager.resetDemoBalance()
    }

    suspend fun clearActivityHistoryOnly() {
        distributionDao.deleteAllAllocations()
        distributionDao.deleteAllDistributions()
        walletDao.resetAllWalletStats()
    }

    suspend fun clearAllDemoDataEmpty() {
        distributionDao.deleteAllAllocations()
        distributionDao.deleteAllDistributions()
        walletDao.deleteAllWallets()
        preferencesManager.setAvailableBalanceSats(BtcUnits.DEFAULT_DEMO_BALANCE_SATS)
        preferencesManager.markDemoDataSeeded(true)
    }

    suspend fun addWallet(
        name: String,
        demoIdentifier: String,
        category: String,
        isEnabled: Boolean,
        notes: String
    ): Long {
        val entity = WalletEntity(
            name = name.trim(),
            demoIdentifier = demoIdentifier.trim().uppercase(),
            category = category.trim().ifEmpty { "General" },
            isEnabled = isEnabled,
            notes = notes.trim(),
            createdAtMillis = System.currentTimeMillis()
        )
        return walletDao.insertWallet(entity)
    }

    suspend fun updateWallet(wallet: DemoWallet) {
        walletDao.updateWallet(
            WalletEntity(
                id = wallet.id,
                name = wallet.name.trim(),
                demoIdentifier = wallet.demoIdentifier.trim().uppercase(),
                category = wallet.category.trim().ifEmpty { "General" },
                isEnabled = wallet.isEnabled,
                totalReceivedSats = wallet.totalReceivedSats,
                allocationCount = wallet.allocationCount,
                createdAtMillis = wallet.createdAtMillis,
                notes = wallet.notes.trim()
            )
        )
    }

    suspend fun toggleWalletEnabled(wallet: DemoWallet) {
        updateWallet(wallet.copy(isEnabled = !wallet.isEnabled))
    }

    suspend fun deleteWallet(walletId: Long) {
        walletDao.deleteWalletById(walletId)
    }

    suspend fun executeSimulatedDistribution(
        plan: DistributionSimulationPlan,
        notes: String = "",
        status: SimulationStatus = SimulationStatus.COMPLETED_SIMULATION
    ): DistributionRecord {
        require(plan.isValid) { "Cannot execute an invalid simulation plan." }

        val now = System.currentTimeMillis()
        val refCode = generateSimReference(now, plan.method)
        val scheduleSummary = if (plan.scheduledEvents.isNotEmpty() && plan.scheduleFrequency != null) {
            "${plan.scheduleFrequency.title} · ${plan.scheduledEvents.size} simulated events"
        } else null

        val distEntity = DistributionEntity(
            referenceCode = refCode,
            createdAtMillis = now,
            methodName = plan.method.name,
            ruleTypeName = plan.ruleType?.name,
            statusName = status.name,
            sourceBalanceBeforeSats = plan.sourceBalanceSats,
            requestedAmountSats = plan.requestedAmountSats,
            totalAllocatedSats = plan.totalRecipientAllocationsSats,
            unallocatedRemainderSats = plan.unallocatedRemainderSats,
            simulatedFeeSats = plan.simulatedFeeSats,
            estimatedVBytes = plan.estimatedVBytes,
            remainingBalanceAfterSats = plan.remainingBalanceSats,
            destinationCount = plan.allocations.size,
            scheduleSummary = scheduleSummary,
            notes = notes.trim()
        )

        val allocationEntities = plan.allocations.map { line ->
            AllocationEntity(
                distributionId = 0L,
                walletId = line.walletId,
                walletName = line.walletName,
                demoIdentifier = line.demoIdentifier,
                amountSats = line.amountSats,
                percentageBps = line.percentageBps
            )
        }

        val insertedId = distributionDao.recordDistributionWithAllocations(distEntity, allocationEntities)

        if (status != SimulationStatus.CANCELLED) {
            for (line in plan.allocations) {
                walletDao.incrementWalletStats(line.walletId, line.amountSats)
            }
            preferencesManager.setAvailableBalanceSats(plan.remainingBalanceSats)
        }

        return distEntity.copy(id = insertedId).let { saved ->
            DistributionWithAllocations(
                distribution = saved,
                allocations = allocationEntities.map { it.copy(distributionId = insertedId) }
            ).toDomain()
        }
    }

    suspend fun cancelDistributionRecord(distributionId: Long) {
        distributionDao.updateDistributionStatus(distributionId, SimulationStatus.CANCELLED.name)
    }

    suspend fun setBtcPrecision(precision: Int) = preferencesManager.setBtcPrecision(precision)
    suspend fun setShowSatoshis(show: Boolean) = preferencesManager.setShowSatoshis(show)
    suspend fun setThemeMode(mode: AppThemeMode) = preferencesManager.setThemeMode(mode)
    suspend fun setDefaultFeeTier(tier: FeeTier) = preferencesManager.setDefaultFeeTier(tier)

    private fun generateSimReference(timestampMillis: Long, method: DistributionMethod): String {
        val datePart = SimpleDateFormat("yyMMdd", Locale.US).format(Date(timestampMillis))
        val prefix = when (method) {
            DistributionMethod.EQUAL -> "EQ"
            DistributionMethod.RANDOM -> "RN"
            DistributionMethod.CUSTOM -> "CS"
            DistributionMethod.AUTOMATED_RULE -> "RL"
            DistributionMethod.SCHEDULED -> "SC"
        }
        val suffix = Random.nextInt(1000, 9999)
        return "SIM-TX-$datePart-$prefix$suffix"
    }

    private fun WalletEntity.toDomain() = DemoWallet(
        id = id,
        name = name,
        demoIdentifier = demoIdentifier,
        category = category,
        isEnabled = isEnabled,
        totalReceivedSats = totalReceivedSats,
        allocationCount = allocationCount,
        createdAtMillis = createdAtMillis,
        notes = notes
    )

    private fun AllocationEntity.toDomain() = DistributionAllocationRecord(
        id = id,
        distributionId = distributionId,
        walletId = walletId,
        walletName = walletName,
        demoIdentifier = demoIdentifier,
        amountSats = amountSats,
        percentageBps = percentageBps
    )

    private fun DistributionWithAllocations.toDomain(): DistributionRecord {
        val d = distribution
        val method = runCatching { DistributionMethod.valueOf(d.methodName) }
            .getOrDefault(DistributionMethod.EQUAL)
        val rule = d.ruleTypeName?.let { raw ->
            runCatching { AutomatedRuleType.valueOf(raw) }.getOrNull()
        }
        val status = runCatching { SimulationStatus.valueOf(d.statusName) }
            .getOrDefault(SimulationStatus.COMPLETED_SIMULATION)

        return DistributionRecord(
            id = d.id,
            referenceCode = d.referenceCode,
            createdAtMillis = d.createdAtMillis,
            method = method,
            ruleType = rule,
            status = status,
            sourceBalanceBeforeSats = d.sourceBalanceBeforeSats,
            requestedAmountSats = d.requestedAmountSats,
            totalAllocatedSats = d.totalAllocatedSats,
            unallocatedRemainderSats = d.unallocatedRemainderSats,
            simulatedFeeSats = d.simulatedFeeSats,
            estimatedVBytes = d.estimatedVBytes,
            remainingBalanceAfterSats = d.remainingBalanceAfterSats,
            destinationCount = d.destinationCount,
            scheduleSummary = d.scheduleSummary,
            notes = d.notes,
            allocations = allocations.map { it.toDomain() }
        )
    }
}
