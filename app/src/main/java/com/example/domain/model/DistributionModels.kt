package com.example.domain.model

import com.example.ui.theme.AppThemeMode

enum class DistributionMethod(
    val title: String,
    val shortTitle: String,
    val description: String
) {
    EQUAL(
        title = "Equal Distribution",
        shortTitle = "Equal",
        description = "Splits the target BTC equally across all selected wallets with exact satoshi remainder handling."
    ),
    RANDOM(
        title = "Random Distribution",
        shortTitle = "Random",
        description = "Generates bounded randomized allocations with optional deterministic seed reproducibility."
    ),
    CUSTOM(
        title = "Custom Distribution",
        shortTitle = "Custom",
        description = "Specify exact BTC or satoshi amounts manually for every selected destination wallet."
    ),
    AUTOMATED_RULE(
        title = "Automated Rules",
        shortTitle = "Rules",
        description = "Apply percentage splits, weighted ratios, fixed amounts, or remaining-balance routing."
    ),
    SCHEDULED(
        title = "Scheduled Simulation",
        shortTitle = "Scheduled",
        description = "Generate a multi-event recurring distribution schedule preview across daily, weekly, or monthly intervals."
    )
}

enum class AutomatedRuleType(
    val title: String,
    val description: String
) {
    EQUAL_PERCENTAGES(
        title = "Equal Percentages",
        description = "Distribute 100% evenly across all chosen destinations."
    ),
    CUSTOM_PERCENTAGES(
        title = "Custom Percentages",
        description = "Assign percentage shares totaling exactly 100.00%."
    ),
    WEIGHTED(
        title = "Weighted Ratios",
        description = "Allocate proportionally using custom relative weights (e.g. 3 : 2 : 1)."
    ),
    FIXED_AMOUNT(
        title = "Fixed Amount per Wallet",
        description = "Assign exact fixed BTC amounts with remainder tracking."
    ),
    REMAINING_BALANCE(
        title = "Remaining Balance Routing",
        description = "Set fixed amounts for priority wallets and route the remainder to one designated wallet."
    )
}

enum class ScheduleFrequency(val title: String, val daysLabel: String) {
    DAILY("Daily", "Every day"),
    WEEKLY("Weekly", "Every 7 days"),
    MONTHLY("Monthly", "Monthly")
}

enum class SimulationStatus(val label: String) {
    PREPARED("Prepared"),
    SIMULATED("Simulated"),
    COMPLETED_SIMULATION("Completed (Simulation)"),
    CANCELLED("Cancelled")
}

enum class FeeTier(val title: String, val satPerVByte: Int, val description: String) {
    ECONOMY("Economy", 5, "5 sat/vB · Low priority sim"),
    STANDARD("Standard", 12, "12 sat/vB · Typical mempool sim"),
    PRIORITY("Priority", 25, "25 sat/vB · Fast confirmation sim")
}

data class DemoWallet(
    val id: Long = 0L,
    val name: String,
    val demoIdentifier: String,
    val category: String,
    val isEnabled: Boolean = true,
    val totalReceivedSats: Long = 0L,
    val allocationCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

data class WalletAllocationLine(
    val walletId: Long,
    val walletName: String,
    val demoIdentifier: String,
    val amountSats: Long,
    val percentageBps: Int
)

data class ScheduledEventPreview(
    val eventIndex: Int,
    val scheduledDateMillis: Long,
    val amountSats: Long,
    val estimatedFeeSats: Long,
    val allocations: List<WalletAllocationLine>
)

data class DistributionSimulationPlan(
    val sourceBalanceSats: Long,
    val requestedAmountSats: Long,
    val retainedAmountSats: Long,
    val method: DistributionMethod,
    val ruleType: AutomatedRuleType? = null,
    val feeTier: FeeTier = FeeTier.STANDARD,
    val estimatedVBytes: Int = 0,
    val simulatedFeeSats: Long = 0L,
    val totalRecipientAllocationsSats: Long = 0L,
    val unallocatedRemainderSats: Long = 0L,
    val totalDeductionSats: Long = 0L,
    val remainingBalanceSats: Long = 0L,
    val allocations: List<WalletAllocationLine> = emptyList(),
    val scheduledEvents: List<ScheduledEventPreview> = emptyList(),
    val scheduleFrequency: ScheduleFrequency? = null,
    val seedUsed: Long? = null,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
) {
    val isValid: Boolean get() = validationErrors.isEmpty() && allocations.isNotEmpty()
}

data class DistributionAllocationRecord(
    val id: Long = 0L,
    val distributionId: Long = 0L,
    val walletId: Long,
    val walletName: String,
    val demoIdentifier: String,
    val amountSats: Long,
    val percentageBps: Int
)

data class DistributionRecord(
    val id: Long = 0L,
    val referenceCode: String,
    val createdAtMillis: Long,
    val method: DistributionMethod,
    val ruleType: AutomatedRuleType?,
    val status: SimulationStatus,
    val sourceBalanceBeforeSats: Long,
    val requestedAmountSats: Long,
    val totalAllocatedSats: Long,
    val unallocatedRemainderSats: Long,
    val simulatedFeeSats: Long,
    val estimatedVBytes: Int,
    val remainingBalanceAfterSats: Long,
    val destinationCount: Int,
    val scheduleSummary: String? = null,
    val notes: String = "",
    val allocations: List<DistributionAllocationRecord> = emptyList()
)

data class AppSettings(
    val btcPrecision: Int = 8,
    val showSatoshis: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK_FINTECH,
    val defaultFeeTier: FeeTier = FeeTier.STANDARD,
    val availableBalanceSats: Long = BtcUnits.DEFAULT_DEMO_BALANCE_SATS
)
