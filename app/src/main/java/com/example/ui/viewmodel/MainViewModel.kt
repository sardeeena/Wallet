package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.BitcoinSplitterRepository
import com.example.domain.engine.DistributionEngine
import com.example.domain.engine.WalletValidator
import com.example.domain.model.AppSettings
import com.example.domain.model.AutomatedRuleType
import com.example.domain.model.BtcFormatter
import com.example.domain.model.DemoWallet
import com.example.domain.model.DistributionAllocationRecord
import com.example.domain.model.DistributionMethod
import com.example.domain.model.DistributionRecord
import com.example.domain.model.DistributionSimulationPlan
import com.example.domain.model.FeeTier
import com.example.domain.model.ScheduleFrequency
import com.example.domain.model.SimulationStatus
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DashboardUiState(
    val isLoading: Boolean = true,
    val availableBalanceSats: Long = 0L,
    val totalAllocatedSats: Long = 0L,
    val totalSimulatedPortfolioSats: Long = 0L,
    val enabledWalletCount: Int = 0,
    val totalWalletCount: Int = 0,
    val distributionCount: Int = 0,
    val recentDistributions: List<DistributionRecord> = emptyList(),
    val walletDistributionSlices: List<ChartSlice> = emptyList()
)

data class ChartSlice(
    val label: String,
    val valueSats: Long,
    val percentage: Float
)

data class MonthlyActivityPoint(
    val monthLabel: String,
    val distributedSats: Long,
    val cumulativeSats: Long,
    val count: Int
)

data class MethodBreakdownItem(
    val method: DistributionMethod,
    val totalSats: Long,
    val count: Int,
    val percentage: Float
)

data class AnalyticsUiState(
    val totalDistributedSats: Long = 0L,
    val distributionCount: Int = 0,
    val averageAllocationSats: Long = 0L,
    val activeWalletCount: Int = 0,
    val largestAllocationSats: Long = 0L,
    val smallestAllocationSats: Long = 0L,
    val totalSimulatedFeesSats: Long = 0L,
    val methodBreakdown: List<MethodBreakdownItem> = emptyList(),
    val monthlyActivity: List<MonthlyActivityPoint> = emptyList()
)

enum class WizardStep(val stepNumber: Int, val title: String) {
    SOURCE(1, "Source"),
    DESTINATIONS(2, "Destinations"),
    METHOD(3, "Method"),
    PREVIEW(4, "Preview")
}

data class DistributionWizardState(
    val currentStep: WizardStep = WizardStep.SOURCE,
    val amountToDistributeInput: String = "1.00000000",
    val retainedAmountInput: String = "0",
    val selectedWalletIds: Set<Long> = emptySet(),
    val method: DistributionMethod = DistributionMethod.EQUAL,
    val feeTier: FeeTier = FeeTier.STANDARD,
    // Random config
    val randomMinInput: String = "0.10",
    val randomMaxInput: String = "0.60",
    val randomSeedInput: String = "2026",
    val useDeterministicSeed: Boolean = true,
    // Custom config
    val customAmountInputs: Map<Long, String> = emptyMap(),
    // Automated rules config
    val ruleType: AutomatedRuleType = AutomatedRuleType.EQUAL_PERCENTAGES,
    val percentageInputs: Map<Long, String> = emptyMap(),
    val weightInputs: Map<Long, String> = emptyMap(),
    val fixedAmountInputs: Map<Long, String> = emptyMap(),
    val remainderWalletId: Long? = null,
    // Scheduled config
    val scheduleStartDateMillis: Long = System.currentTimeMillis() + 24L * 60L * 60L * 1000L,
    val scheduleFrequency: ScheduleFrequency = ScheduleFrequency.WEEKLY,
    val scheduleEventCountInput: String = "4",
    val scheduleAmountPerEventInput: String = "0.25",
    // Execution notes & result
    val simulationNotes: String = "",
    val lastCompletedRecord: DistributionRecord? = null,
    val isExecuting: Boolean = false
)

class MainViewModel(
    private val repository: BitcoinSplitterRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    val wallets: StateFlow<List<DemoWallet>> = repository.walletsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val distributions: StateFlow<List<DistributionRecord>> = repository.distributionsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val dashboardState: StateFlow<DashboardUiState> = combine(
        settings,
        wallets,
        distributions
    ) { currentSettings, walletList, distList ->
        val activeDistributions = distList.filter { it.status != SimulationStatus.CANCELLED }
        val totalAllocated = activeDistributions.sumOf { it.totalAllocatedSats }
        val totalPortfolio = currentSettings.availableBalanceSats + totalAllocated
        val enabledCount = walletList.count { it.isEnabled }

        val walletTotals = walletList
            .filter { it.totalReceivedSats > 0L }
            .sortedByDescending { it.totalReceivedSats }
        val walletSum = walletTotals.sumOf { it.totalReceivedSats }.coerceAtLeast(1L)
        val slices = walletTotals.map { w ->
            ChartSlice(
                label = w.name,
                valueSats = w.totalReceivedSats,
                percentage = (w.totalReceivedSats.toFloat() / walletSum.toFloat())
            )
        }

        DashboardUiState(
            isLoading = false,
            availableBalanceSats = currentSettings.availableBalanceSats,
            totalAllocatedSats = totalAllocated,
            totalSimulatedPortfolioSats = totalPortfolio,
            enabledWalletCount = enabledCount,
            totalWalletCount = walletList.size,
            distributionCount = activeDistributions.size,
            recentDistributions = distList.take(4),
            walletDistributionSlices = slices
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    val analyticsState: StateFlow<AnalyticsUiState> = combine(
        wallets,
        distributions
    ) { walletList, distList ->
        val activeDists = distList.filter { it.status != SimulationStatus.CANCELLED }
        val allAllocations = activeDists.flatMap { it.allocations }
        val totalDistributed = activeDists.sumOf { it.totalAllocatedSats }
        val avgAllocation = if (allAllocations.isNotEmpty()) {
            allAllocations.sumOf { it.amountSats } / allAllocations.size
        } else 0L
        val largest = allAllocations.maxOfOrNull { it.amountSats } ?: 0L
        val smallest = allAllocations.minOfOrNull { it.amountSats } ?: 0L
        val totalFees = activeDists.sumOf { it.simulatedFeeSats }

        val methodSum = totalDistributed.coerceAtLeast(1L)
        val methodBreakdown = DistributionMethod.entries.mapNotNull { method ->
            val matching = activeDists.filter { it.method == method }
            if (matching.isEmpty()) null
            else {
                val sum = matching.sumOf { it.totalAllocatedSats }
                MethodBreakdownItem(
                    method = method,
                    totalSats = sum,
                    count = matching.size,
                    percentage = sum.toFloat() / methodSum.toFloat()
                )
            }
        }.sortedByDescending { it.totalSats }

        val monthlyPoints = buildMonthlySeries(activeDists)

        AnalyticsUiState(
            totalDistributedSats = totalDistributed,
            distributionCount = activeDists.size,
            averageAllocationSats = avgAllocation,
            activeWalletCount = walletList.count { it.isEnabled },
            largestAllocationSats = largest,
            smallestAllocationSats = smallest,
            totalSimulatedFeesSats = totalFees,
            methodBreakdown = methodBreakdown,
            monthlyActivity = monthlyPoints
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalyticsUiState()
    )

    private val _wizardState = MutableStateFlow(DistributionWizardState())
    val wizardState: StateFlow<DistributionWizardState> = _wizardState.asStateFlow()

    val currentSimulationPlan: StateFlow<DistributionSimulationPlan> = combine(
        _wizardState,
        wallets,
        settings
    ) { wizard, walletList, currentSettings ->
        computePlan(wizard, walletList, currentSettings.availableBalanceSats)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DistributionSimulationPlan(
            sourceBalanceSats = 0L,
            requestedAmountSats = 0L,
            retainedAmountSats = 0L,
            method = DistributionMethod.EQUAL
        )
    )

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDemoDataSeeded()
            // Sync default fee tier & pre-select enabled wallets once loaded
            wallets.collect { list ->
                if (_wizardState.value.selectedWalletIds.isEmpty() && list.isNotEmpty()) {
                    val enabled = list.filter { it.isEnabled }.take(3)
                    prepopulateWizardForWallets(enabled)
                }
            }
        }
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun observeDistributionById(id: Long): Flow<DistributionRecord?> =
        repository.observeDistributionById(id)

    fun observeAllocationsForWallet(walletId: Long): Flow<List<DistributionAllocationRecord>> =
        repository.observeAllocationsForWallet(walletId)

    // --- Wallet Actions ---

    fun addWallet(
        name: String,
        demoIdentifier: String,
        category: String,
        isEnabled: Boolean,
        notes: String,
        onSuccess: () -> Unit,
        onValidationError: (List<String>) -> Unit
    ) {
        val errors = WalletValidator.validateWalletInput(name, demoIdentifier, wallets.value)
        if (WalletValidator.isLikelyRealBitcoinAddress(demoIdentifier)) {
            onValidationError(listOf("Real Bitcoin address formats are not permitted. Use a clearly fictional ID such as DEMO-WALLET-007."))
            return
        }
        if (errors.isNotEmpty()) {
            onValidationError(errors)
            return
        }
        viewModelScope.launch {
            repository.addWallet(name, demoIdentifier, category, isEnabled, notes)
            _uiMessage.value = "Demo wallet \"${name.trim()}\" added."
            onSuccess()
        }
    }

    fun updateWallet(
        wallet: DemoWallet,
        onSuccess: () -> Unit,
        onValidationError: (List<String>) -> Unit
    ) {
        val errors = WalletValidator.validateWalletInput(
            name = wallet.name,
            demoIdentifier = wallet.demoIdentifier,
            existingWallets = wallets.value,
            editingWalletId = wallet.id
        )
        if (WalletValidator.isLikelyRealBitcoinAddress(wallet.demoIdentifier)) {
            onValidationError(listOf("Real Bitcoin address formats are not permitted. Use a clearly fictional ID such as DEMO-WALLET-007."))
            return
        }
        if (errors.isNotEmpty()) {
            onValidationError(errors)
            return
        }
        viewModelScope.launch {
            repository.updateWallet(wallet)
            _uiMessage.value = "Demo wallet \"${wallet.name.trim()}\" updated."
            onSuccess()
        }
    }

    fun toggleWalletEnabled(wallet: DemoWallet) {
        viewModelScope.launch {
            repository.toggleWalletEnabled(wallet)
            // Remove from wizard selection if newly disabled
            if (wallet.isEnabled) {
                _wizardState.update { state ->
                    state.copy(selectedWalletIds = state.selectedWalletIds - wallet.id)
                }
            }
        }
    }

    fun deleteWallet(wallet: DemoWallet) {
        viewModelScope.launch {
            repository.deleteWallet(wallet.id)
            _wizardState.update { state ->
                state.copy(selectedWalletIds = state.selectedWalletIds - wallet.id)
            }
            _uiMessage.value = "Removed demo wallet \"${wallet.name}\"."
        }
    }

    // --- Wizard Actions ---

    fun setWizardStep(step: WizardStep) {
        _wizardState.update { it.copy(currentStep = step) }
    }

    fun startNewDistribution(presetMethod: DistributionMethod? = null) {
        val enabled = wallets.value.filter { it.isEnabled }.take(3)
        val defaultTier = settings.value.defaultFeeTier
        _wizardState.update { state ->
            state.copy(
                currentStep = WizardStep.SOURCE,
                method = presetMethod ?: state.method,
                feeTier = defaultTier,
                lastCompletedRecord = null,
                simulationNotes = ""
            )
        }
        prepopulateWizardForWallets(enabled)
    }

    fun updateAmountInput(input: String) {
        _wizardState.update { it.copy(amountToDistributeInput = input) }
    }

    fun applyQuickPercentOfBalance(percent: Int) {
        val avail = settings.value.availableBalanceSats
        val targetSats = (avail * percent) / 100L
        _wizardState.update {
            it.copy(
                amountToDistributeInput = BtcFormatter.satoshisToEditableBtc(targetSats),
                retainedAmountInput = "0"
            )
        }
    }

    fun updateRetainedInput(input: String) {
        _wizardState.update { it.copy(retainedAmountInput = input) }
    }

    fun toggleWizardWalletSelection(walletId: Long) {
        val targetWallet = wallets.value.firstOrNull { it.id == walletId } ?: return
        if (!targetWallet.isEnabled) {
            _uiMessage.value = "Enable ${targetWallet.name} in Wallets before selecting it."
            return
        }
        _wizardState.update { state ->
            val updated = if (walletId in state.selectedWalletIds) {
                state.selectedWalletIds - walletId
            } else {
                state.selectedWalletIds + walletId
            }
            val selectedList = wallets.value.filter { it.id in updated }
            state.copy(
                selectedWalletIds = updated,
                remainderWalletId = if (state.remainderWalletId in updated) state.remainderWalletId else selectedList.lastOrNull()?.id
            )
        }
    }

    fun selectAllEnabledWallets() {
        val enabled = wallets.value.filter { it.isEnabled }
        prepopulateWizardForWallets(enabled)
    }

    fun clearSelectedWallets() {
        _wizardState.update { it.copy(selectedWalletIds = emptySet(), remainderWalletId = null) }
    }

    fun setDistributionMethod(method: DistributionMethod) {
        _wizardState.update { state ->
            val nextState = state.copy(method = method)
            if (method == DistributionMethod.CUSTOM && state.customAmountInputs.isEmpty()) {
                val selected = wallets.value.filter { it.id in state.selectedWalletIds }
                val totalSats = BtcFormatter.parseBtcToSatoshis(state.amountToDistributeInput) ?: 0L
                if (selected.isNotEmpty() && totalSats > 0L) {
                    val eq = DistributionEngine.calculateEqual(
                        settings.value.availableBalanceSats, totalSats, 0L, selected, state.feeTier
                    )
                    val prefill = eq.allocations.associate {
                        it.walletId to BtcFormatter.satoshisToEditableBtc(it.amountSats)
                    }
                    return@update nextState.copy(customAmountInputs = prefill)
                }
            }
            nextState
        }
    }

    fun setFeeTier(tier: FeeTier) {
        _wizardState.update { it.copy(feeTier = tier) }
    }

    fun updateRandomConfig(minInput: String, maxInput: String, seedInput: String, useSeed: Boolean) {
        _wizardState.update {
            it.copy(
                randomMinInput = minInput,
                randomMaxInput = maxInput,
                randomSeedInput = seedInput,
                useDeterministicSeed = useSeed
            )
        }
    }

    fun randomizeSeed() {
        val nextSeed = (1000..99999).random().toString()
        _wizardState.update { it.copy(randomSeedInput = nextSeed, useDeterministicSeed = true) }
    }

    fun updateCustomAmountInput(walletId: Long, value: String) {
        _wizardState.update { state ->
            state.copy(customAmountInputs = state.customAmountInputs + (walletId to value))
        }
    }

    fun autoFillRemainingInCustom(walletId: Long) {
        val wizard = _wizardState.value
        val targetSats = BtcFormatter.parseBtcToSatoshis(wizard.amountToDistributeInput) ?: return
        val selected = wallets.value.filter { it.id in wizard.selectedWalletIds }
        val otherSum = selected
            .filter { it.id != walletId }
            .sumOf { BtcFormatter.parseBtcToSatoshis(wizard.customAmountInputs[it.id] ?: "0") ?: 0L }
        val remaining = (targetSats - otherSum).coerceAtLeast(0L)
        updateCustomAmountInput(walletId, BtcFormatter.satoshisToEditableBtc(remaining))
    }

    fun setAutomatedRuleType(ruleType: AutomatedRuleType) {
        _wizardState.update { state ->
            val selected = wallets.value.filter { it.id in state.selectedWalletIds }
            var pctInputs = state.percentageInputs
            if (ruleType == AutomatedRuleType.CUSTOM_PERCENTAGES && pctInputs.isEmpty() && selected.isNotEmpty()) {
                val base = 100 / selected.size
                val rem = 100 % selected.size
                pctInputs = selected.mapIndexed { idx, w ->
                    w.id to (base + if (idx < rem) 1 else 0).toString()
                }.toMap()
            }
            var wInputs = state.weightInputs
            if (ruleType == AutomatedRuleType.WEIGHTED && wInputs.isEmpty() && selected.isNotEmpty()) {
                wInputs = selected.mapIndexed { idx, w ->
                    w.id to (selected.size - idx).coerceAtLeast(1).toString()
                }.toMap()
            }
            state.copy(
                ruleType = ruleType,
                percentageInputs = pctInputs,
                weightInputs = wInputs,
                remainderWalletId = state.remainderWalletId ?: selected.lastOrNull()?.id
            )
        }
    }

    fun updatePercentageInput(walletId: Long, value: String) {
        _wizardState.update { it.copy(percentageInputs = it.percentageInputs + (walletId to value)) }
    }

    fun updateWeightInput(walletId: Long, value: String) {
        _wizardState.update { it.copy(weightInputs = it.weightInputs + (walletId to value)) }
    }

    fun updateFixedAmountInput(walletId: Long, value: String) {
        _wizardState.update { it.copy(fixedAmountInputs = it.fixedAmountInputs + (walletId to value)) }
    }

    fun setRemainderWalletId(walletId: Long) {
        _wizardState.update { it.copy(remainderWalletId = walletId) }
    }

    fun updateScheduleConfig(
        startDateMillis: Long? = null,
        frequency: ScheduleFrequency? = null,
        eventCountInput: String? = null,
        amountPerEventInput: String? = null
    ) {
        _wizardState.update { state ->
            state.copy(
                scheduleStartDateMillis = startDateMillis ?: state.scheduleStartDateMillis,
                scheduleFrequency = frequency ?: state.scheduleFrequency,
                scheduleEventCountInput = eventCountInput ?: state.scheduleEventCountInput,
                scheduleAmountPerEventInput = amountPerEventInput ?: state.scheduleAmountPerEventInput
            )
        }
    }

    fun updateSimulationNotes(notes: String) {
        _wizardState.update { it.copy(simulationNotes = notes) }
    }

    fun executeSimulation(asPreparedOnly: Boolean = false) {
        val plan = currentSimulationPlan.value
        if (!plan.isValid) {
            _uiMessage.value = plan.validationErrors.firstOrNull() ?: "Simulation plan has validation errors."
            return
        }
        viewModelScope.launch {
            _wizardState.update { it.copy(isExecuting = true) }
            val status = if (asPreparedOnly) {
                SimulationStatus.PREPARED
            } else {
                SimulationStatus.COMPLETED_SIMULATION
            }
            val saved = repository.executeSimulatedDistribution(
                plan = plan,
                notes = _wizardState.value.simulationNotes,
                status = status
            )
            _wizardState.update {
                it.copy(
                    isExecuting = false,
                    lastCompletedRecord = saved
                )
            }
        }
    }

    fun dismissCompletedReport() {
        _wizardState.update {
            it.copy(
                lastCompletedRecord = null,
                currentStep = WizardStep.SOURCE
            )
        }
    }

    // --- Activity Actions ---

    fun cancelDistribution(distributionId: Long) {
        viewModelScope.launch {
            repository.cancelDistributionRecord(distributionId)
            _uiMessage.value = "Simulation record marked as Cancelled."
        }
    }

    // --- Settings & Reset Actions ---

    fun setBtcPrecision(precision: Int) {
        viewModelScope.launch { repository.setBtcPrecision(precision) }
    }

    fun setShowSatoshis(show: Boolean) {
        viewModelScope.launch { repository.setShowSatoshis(show) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDefaultFeeTier(tier: FeeTier) {
        viewModelScope.launch {
            repository.setDefaultFeeTier(tier)
            _wizardState.update { it.copy(feeTier = tier) }
        }
    }

    fun resetDemoBalanceOnly() {
        viewModelScope.launch {
            repository.resetDemoBalanceOnly()
            _uiMessage.value = "Demo balance reset to 5.00000000 BTC."
        }
    }

    fun clearActivityHistoryOnly() {
        viewModelScope.launch {
            repository.clearActivityHistoryOnly()
            _uiMessage.value = "Simulated activity history cleared."
        }
    }

    fun resetAllDemoData() {
        viewModelScope.launch {
            repository.seedInitialDemoState()
            val refreshed = wallets.value.filter { it.isEnabled }.take(3)
            prepopulateWizardForWallets(refreshed)
            _uiMessage.value = "All demo data restored to initial 5.00000000 BTC state."
        }
    }

    fun clearAllDemoDataEmpty() {
        viewModelScope.launch {
            repository.clearAllDemoDataEmpty()
            _wizardState.update { it.copy(selectedWalletIds = emptySet(), remainderWalletId = null) }
            _uiMessage.value = "All wallets and history cleared. Balance reset to 5.00000000 BTC."
        }
    }

    private fun prepopulateWizardForWallets(selected: List<DemoWallet>) {
        val ids = selected.map { it.id }.toSet()
        val equalPct = if (selected.isNotEmpty()) {
            val base = 100 / selected.size
            val rem = 100 % selected.size
            selected.mapIndexed { idx, w -> w.id to (base + if (idx < rem) 1 else 0).toString() }.toMap()
        } else emptyMap()
        val weights = selected.mapIndexed { idx, w -> w.id to (selected.size - idx).coerceAtLeast(1).toString() }.toMap()
        _wizardState.update { state ->
            state.copy(
                selectedWalletIds = ids,
                percentageInputs = equalPct,
                weightInputs = weights,
                remainderWalletId = selected.lastOrNull()?.id
            )
        }
    }

    private fun computePlan(
        wizard: DistributionWizardState,
        allWallets: List<DemoWallet>,
        availableBalanceSats: Long
    ): DistributionSimulationPlan {
        val selectedWallets = allWallets.filter { it.id in wizard.selectedWalletIds }
        val requestedSats = BtcFormatter.parseBtcToSatoshis(wizard.amountToDistributeInput) ?: -1L
        val retainedSats = if (wizard.retainedAmountInput.isBlank()) {
            0L
        } else {
            BtcFormatter.parseBtcToSatoshis(wizard.retainedAmountInput) ?: -1L
        }

        if (requestedSats < 0L && wizard.method != DistributionMethod.SCHEDULED) {
            return DistributionSimulationPlan(
                sourceBalanceSats = availableBalanceSats,
                requestedAmountSats = 0L,
                retainedAmountSats = retainedSats.coerceAtLeast(0L),
                method = wizard.method,
                feeTier = wizard.feeTier,
                validationErrors = listOf("Enter a valid BTC distribution amount (up to 8 decimal places).")
            )
        }
        if (retainedSats < 0L) {
            return DistributionSimulationPlan(
                sourceBalanceSats = availableBalanceSats,
                requestedAmountSats = requestedSats.coerceAtLeast(0L),
                retainedAmountSats = 0L,
                method = wizard.method,
                feeTier = wizard.feeTier,
                validationErrors = listOf("Enter a valid BTC retained amount (up to 8 decimal places).")
            )
        }

        return when (wizard.method) {
            DistributionMethod.EQUAL -> DistributionEngine.calculateEqual(
                sourceBalanceSats = availableBalanceSats,
                requestedAmountSats = requestedSats,
                retainedAmountSats = retainedSats,
                wallets = selectedWallets,
                feeTier = wizard.feeTier
            )

            DistributionMethod.RANDOM -> {
                val minSats = BtcFormatter.parseBtcToSatoshis(wizard.randomMinInput) ?: -1L
                val maxSats = BtcFormatter.parseBtcToSatoshis(wizard.randomMaxInput) ?: -1L
                if (minSats < 0L || maxSats < 0L) {
                    return DistributionSimulationPlan(
                        sourceBalanceSats = availableBalanceSats,
                        requestedAmountSats = requestedSats,
                        retainedAmountSats = retainedSats,
                        method = DistributionMethod.RANDOM,
                        feeTier = wizard.feeTier,
                        validationErrors = listOf("Enter valid minimum and maximum BTC bounds.")
                    )
                }
                val seed = if (wizard.useDeterministicSeed) wizard.randomSeedInput.trim().toLongOrNull() else null
                if (wizard.useDeterministicSeed && seed == null) {
                    return DistributionSimulationPlan(
                        sourceBalanceSats = availableBalanceSats,
                        requestedAmountSats = requestedSats,
                        retainedAmountSats = retainedSats,
                        method = DistributionMethod.RANDOM,
                        feeTier = wizard.feeTier,
                        validationErrors = listOf("Enter a numeric seed for reproducible random distribution.")
                    )
                }
                DistributionEngine.calculateRandom(
                    sourceBalanceSats = availableBalanceSats,
                    requestedAmountSats = requestedSats,
                    retainedAmountSats = retainedSats,
                    wallets = selectedWallets,
                    minAllocationSats = minSats,
                    maxAllocationSats = maxSats,
                    seed = seed,
                    feeTier = wizard.feeTier
                )
            }

            DistributionMethod.CUSTOM -> {
                val customMap = selectedWallets.associate { wallet ->
                    val raw = wizard.customAmountInputs[wallet.id] ?: "0"
                    val parsed = if (raw.isBlank()) 0L else (BtcFormatter.parseBtcToSatoshis(raw) ?: -1L)
                    wallet.id to parsed
                }
                if (customMap.values.any { it < 0L }) {
                    return DistributionSimulationPlan(
                        sourceBalanceSats = availableBalanceSats,
                        requestedAmountSats = requestedSats,
                        retainedAmountSats = retainedSats,
                        method = DistributionMethod.CUSTOM,
                        feeTier = wizard.feeTier,
                        validationErrors = listOf("One or more custom wallet amounts have invalid BTC formatting.")
                    )
                }
                DistributionEngine.calculateCustom(
                    sourceBalanceSats = availableBalanceSats,
                    requestedAmountSats = requestedSats,
                    retainedAmountSats = retainedSats,
                    wallets = selectedWallets,
                    customAmountsSats = customMap,
                    feeTier = wizard.feeTier
                )
            }

            DistributionMethod.AUTOMATED_RULE -> {
                val pctMap = selectedWallets.associate { w ->
                    val raw = wizard.percentageInputs[w.id]?.trim().orEmpty()
                    val bps = runCatching {
                        if (raw.isEmpty()) 0 else BigDecimal(raw).multiply(BigDecimal(100)).toInt()
                    }.getOrDefault(-1)
                    w.id to bps
                }
                val weightMap = selectedWallets.associate { w ->
                    w.id to (wizard.weightInputs[w.id]?.trim()?.toIntOrNull() ?: 0)
                }
                val fixedMap = selectedWallets.associate { w ->
                    val raw = wizard.fixedAmountInputs[w.id] ?: "0"
                    val parsed = if (raw.isBlank()) 0L else (BtcFormatter.parseBtcToSatoshis(raw) ?: -1L)
                    w.id to parsed
                }
                if (wizard.ruleType == AutomatedRuleType.FIXED_AMOUNT || wizard.ruleType == AutomatedRuleType.REMAINING_BALANCE) {
                    val relevant = if (wizard.ruleType == AutomatedRuleType.REMAINING_BALANCE) {
                        fixedMap.filterKeys { it != wizard.remainderWalletId }
                    } else fixedMap
                    if (relevant.values.any { it < 0L }) {
                        return DistributionSimulationPlan(
                            sourceBalanceSats = availableBalanceSats,
                            requestedAmountSats = requestedSats,
                            retainedAmountSats = retainedSats,
                            method = DistributionMethod.AUTOMATED_RULE,
                            ruleType = wizard.ruleType,
                            feeTier = wizard.feeTier,
                            validationErrors = listOf("Enter valid BTC amounts for fixed rule allocations.")
                        )
                    }
                }
                DistributionEngine.calculateAutomatedRule(
                    sourceBalanceSats = availableBalanceSats,
                    requestedAmountSats = requestedSats,
                    retainedAmountSats = retainedSats,
                    wallets = selectedWallets,
                    ruleType = wizard.ruleType,
                    percentagesBps = pctMap,
                    weights = weightMap,
                    fixedAmountsSats = fixedMap,
                    remainderWalletId = wizard.remainderWalletId,
                    feeTier = wizard.feeTier
                )
            }

            DistributionMethod.SCHEDULED -> {
                val eventCount = wizard.scheduleEventCountInput.trim().toIntOrNull() ?: 0
                val amountPerEventSats = BtcFormatter.parseBtcToSatoshis(wizard.scheduleAmountPerEventInput) ?: 0L
                DistributionEngine.calculateScheduled(
                    sourceBalanceSats = availableBalanceSats,
                    retainedAmountSats = retainedSats,
                    wallets = selectedWallets,
                    startDateMillis = wizard.scheduleStartDateMillis,
                    frequency = wizard.scheduleFrequency,
                    eventCount = eventCount,
                    amountPerEventSats = amountPerEventSats,
                    feeTier = wizard.feeTier
                )
            }
        }
    }

    private fun buildMonthlySeries(records: List<DistributionRecord>): List<MonthlyActivityPoint> {
        val monthFormat = SimpleDateFormat("MMM", Locale.US)
        val keyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        val cal = Calendar.getInstance()
        val lastMonths = (5 downTo 0).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -offset) }
            keyFormat.format(c.time) to monthFormat.format(c.time)
        }
        val grouped = records.groupBy { keyFormat.format(Date(it.createdAtMillis)) }
        var runningCumulative = 0L
        return lastMonths.map { (key, label) ->
            val monthRecords = grouped[key].orEmpty()
            val sum = monthRecords.sumOf { it.totalAllocatedSats }
            runningCumulative += sum
            MonthlyActivityPoint(
                monthLabel = label,
                distributedSats = sum,
                cumulativeSats = runningCumulative,
                count = monthRecords.size
            )
        }
    }
}

class MainViewModelFactory(
    private val repository: BitcoinSplitterRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
