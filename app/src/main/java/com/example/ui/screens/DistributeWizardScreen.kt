package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.AutomatedRuleType
import com.example.domain.model.BtcFormatter
import com.example.domain.model.DemoWallet
import com.example.domain.model.DistributionMethod
import com.example.domain.model.DistributionSimulationPlan
import com.example.domain.model.FeeTier
import com.example.domain.model.ScheduleFrequency
import com.example.ui.components.AnimatedFractionBar
import com.example.ui.components.DemoModeHeaderPill
import com.example.ui.components.FintechCard
import com.example.ui.components.SimulationNoticeBanner
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.MonoTypography
import com.example.ui.viewmodel.DistributionWizardState
import com.example.ui.viewmodel.WizardStep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DistributeWizardScreen(
    wizard: DistributionWizardState,
    plan: DistributionSimulationPlan,
    wallets: List<DemoWallet>,
    settings: AppSettings,
    onStepSelected: (WizardStep) -> Unit,
    onAmountChanged: (String) -> Unit,
    onQuickPercent: (Int) -> Unit,
    onRetainedChanged: (String) -> Unit,
    onFeeTierChanged: (FeeTier) -> Unit,
    onToggleWallet: (Long) -> Unit,
    onSelectAllWallets: () -> Unit,
    onClearWallets: () -> Unit,
    onMethodChanged: (DistributionMethod) -> Unit,
    onRandomConfigChanged: (String, String, String, Boolean) -> Unit,
    onRandomizeSeed: () -> Unit,
    onCustomAmountChanged: (Long, String) -> Unit,
    onAutoFillRemainingCustom: (Long) -> Unit,
    onRuleTypeChanged: (AutomatedRuleType) -> Unit,
    onPercentageChanged: (Long, String) -> Unit,
    onWeightChanged: (Long, String) -> Unit,
    onFixedAmountChanged: (Long, String) -> Unit,
    onRemainderWalletChanged: (Long) -> Unit,
    onScheduleConfigChanged: (Long?, ScheduleFrequency?, String?, String?) -> Unit,
    onNotesChanged: (String) -> Unit,
    onExecuteSimulation: (Boolean) -> Unit,
    onDismissReport: () -> Unit,
    onNavigateToActivity: () -> Unit,
    onNavigateToWallets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedRecord = wizard.lastCompletedRecord
    if (completedRecord != null) {
        SimulationCompletionReport(
            record = completedRecord,
            settings = settings,
            onViewActivity = {
                onDismissReport()
                onNavigateToActivity()
            },
            onNewSimulation = onDismissReport,
            modifier = modifier
        )
        return
    }

    val selectedWallets = remember(wallets, wizard.selectedWalletIds) {
        wallets.filter { it.id in wizard.selectedWalletIds }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Stepper
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Distribution Wizard",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Step ${wizard.currentStep.stepNumber} of 4 · ${wizard.currentStep.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DemoModeHeaderPill()
            }

            WizardStepperBar(
                currentStep = wizard.currentStep,
                onStepSelected = onStepSelected
            )
        }

        // Step Body
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (wizard.currentStep) {
                WizardStep.SOURCE -> {
                    item {
                        SourceStepContent(
                            wizard = wizard,
                            settings = settings,
                            onAmountChanged = onAmountChanged,
                            onQuickPercent = onQuickPercent,
                            onRetainedChanged = onRetainedChanged,
                            onFeeTierChanged = onFeeTierChanged
                        )
                    }
                }

                WizardStep.DESTINATIONS -> {
                    item {
                        DestinationsStepContent(
                            wallets = wallets,
                            selectedIds = wizard.selectedWalletIds,
                            onToggleWallet = onToggleWallet,
                            onSelectAll = onSelectAllWallets,
                            onClear = onClearWallets,
                            onManageWallets = onNavigateToWallets
                        )
                    }
                }

                WizardStep.METHOD -> {
                    item {
                        MethodStepContent(
                            wizard = wizard,
                            plan = plan,
                            selectedWallets = selectedWallets,
                            settings = settings,
                            onMethodChanged = onMethodChanged,
                            onRandomConfigChanged = onRandomConfigChanged,
                            onRandomizeSeed = onRandomizeSeed,
                            onCustomAmountChanged = onCustomAmountChanged,
                            onAutoFillRemainingCustom = onAutoFillRemainingCustom,
                            onRuleTypeChanged = onRuleTypeChanged,
                            onPercentageChanged = onPercentageChanged,
                            onWeightChanged = onWeightChanged,
                            onFixedAmountChanged = onFixedAmountChanged,
                            onRemainderWalletChanged = onRemainderWalletChanged,
                            onScheduleConfigChanged = onScheduleConfigChanged
                        )
                    }
                }

                WizardStep.PREVIEW -> {
                    item {
                        TransactionPreviewContent(
                            plan = plan,
                            settings = settings,
                            notes = wizard.simulationNotes,
                            isExecuting = wizard.isExecuting,
                            onNotesChanged = onNotesChanged,
                            onSavePrepared = { onExecuteSimulation(true) },
                            onConfirmExecute = { onExecuteSimulation(false) }
                        )
                    }
                }
            }

            // Live validation summary on Steps 1-3
            if (wizard.currentStep != WizardStep.PREVIEW && plan.validationErrors.isNotEmpty()) {
                item {
                    ValidationErrorCard(errors = plan.validationErrors)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        // Bottom Wizard Navigation Bar
        if (wizard.currentStep != WizardStep.PREVIEW) {
            WizardBottomControls(
                currentStep = wizard.currentStep,
                selectedCount = selectedWallets.size,
                onPrevious = {
                    val prev = WizardStep.entries.getOrNull(wizard.currentStep.ordinal - 1)
                    if (prev != null) onStepSelected(prev)
                },
                onNext = {
                    val next = WizardStep.entries.getOrNull(wizard.currentStep.ordinal + 1)
                    if (next != null) onStepSelected(next)
                }
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LocalExtendedColors.current.subtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    OutlinedButton(
                        onClick = { onStepSelected(WizardStep.METHOD) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back to Method")
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardStepperBar(
    currentStep: WizardStep,
    onStepSelected: (WizardStep) -> Unit
) {
    val ext = LocalExtendedColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WizardStep.entries.forEach { step ->
            val isCurrent = step == currentStep
            val isDone = step.ordinal < currentStep.ordinal
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onStepSelected(step) }
                    .testTag("wizard_step_${step.name.lowercase()}"),
                color = when {
                    isCurrent -> MaterialTheme.colorScheme.primaryContainer
                    isDone -> ext.successContainer
                    else -> MaterialTheme.colorScheme.surface
                },
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isCurrent -> MaterialTheme.colorScheme.primary
                        isDone -> ext.success.copy(alpha = 0.6f)
                        else -> ext.subtleBorder
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${step.stepNumber}",
                        style = MonoTypography.CaptionMono.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            isDone -> ext.success
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceStepContent(
    wizard: DistributionWizardState,
    settings: AppSettings,
    onAmountChanged: (String) -> Unit,
    onQuickPercent: (Int) -> Unit,
    onRetainedChanged: (String) -> Unit,
    onFeeTierChanged: (FeeTier) -> Unit
) {
    val ext = LocalExtendedColors.current
    val availSats = settings.availableBalanceSats
    val reqSats = BtcFormatter.parseBtcToSatoshis(wizard.amountToDistributeInput) ?: 0L
    val retSats = if (wizard.retainedAmountInput.isBlank()) 0L else (BtcFormatter.parseBtcToSatoshis(wizard.retainedAmountInput) ?: 0L)
    val balanceAfter = availSats - reqSats

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SimulationNoticeBanner()

        FintechCard(elevated = true) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Available Simulated BTC",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = BtcFormatter.formatBtc(availSats, settings.btcPrecision),
                    style = MonoTypography.HeroBalance,
                    color = MaterialTheme.colorScheme.primary
                )
                if (settings.showSatoshis) {
                    Text(
                        text = BtcFormatter.formatSatoshis(availSats),
                        style = MonoTypography.CaptionMono,
                        color = ext.goldSubtle
                    )
                }
            }
        }

        FintechCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Allocation Source Configuration", style = MaterialTheme.typography.titleMedium)

                OutlinedTextField(
                    value = wizard.amountToDistributeInput,
                    onValueChange = onAmountChanged,
                    label = { Text("Amount to Distribute (BTC)") },
                    suffix = { Text("BTC", style = MonoTypography.CaptionMono) },
                    supportingText = {
                        val parsed = BtcFormatter.parseBtcToSatoshis(wizard.amountToDistributeInput)
                        Text(
                            text = if (parsed != null) BtcFormatter.formatSatoshis(parsed) else "Up to 8 decimal places",
                            style = MonoTypography.CaptionMono
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_amount_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10, 25, 50, 75, 100).forEach { pct ->
                        FilterChip(
                            selected = false,
                            onClick = { onQuickPercent(pct) },
                            label = { Text("$pct%") }
                        )
                    }
                }

                OutlinedTextField(
                    value = wizard.retainedAmountInput,
                    onValueChange = onRetainedChanged,
                    label = { Text("Optional Amount to Retain (BTC)") },
                    suffix = { Text("BTC", style = MonoTypography.CaptionMono) },
                    supportingText = { Text("Minimum simulated BTC reserve to keep unspent") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_retained_input")
                )

                HorizontalDivider(color = ext.subtleBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Balance After Allocation (excl. sim fee)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = BtcFormatter.formatBtc(balanceAfter, settings.btcPrecision),
                        style = MonoTypography.RowAmount,
                        color = if (balanceAfter >= retSats && balanceAfter >= 0L) ext.success else MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        FintechCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Simulated Network Fee Rate", style = MaterialTheme.typography.titleMedium)
                FeeTier.entries.forEach { tier ->
                    val selected = wizard.feeTier == tier
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onFeeTierChanged(tier) },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.elevatedSurface,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ext.subtleBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected, onClick = { onFeeTierChanged(tier) })
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(tier.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    tier.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationsStepContent(
    wallets: List<DemoWallet>,
    selectedIds: Set<Long>,
    onToggleWallet: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    onManageWallets: () -> Unit
) {
    val ext = LocalExtendedColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FintechCard(elevated = true) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Selected Destinations", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${selectedIds.size} demo wallet(s) selected",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.goldAccent
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onSelectAll) { Text("Select All") }
                        TextButton(onClick = onClear) { Text("Clear") }
                    }
                }
            }
        }

        if (wallets.isEmpty()) {
            FintechCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No demo wallets available", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Create at least one fictional demo wallet before configuring a split.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onManageWallets) { Text("Open Wallet Manager") }
                }
            }
        } else {
            wallets.forEach { wallet ->
                val isSelected = wallet.id in selectedIds
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(enabled = wallet.isEnabled) { onToggleWallet(wallet.id) }
                        .testTag("select_wallet_${wallet.demoIdentifier}"),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        1.dp,
                        when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> ext.subtleBorder
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { if (wallet.isEnabled) onToggleWallet(wallet.id) },
                            enabled = wallet.isEnabled
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wallet.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (wallet.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${wallet.demoIdentifier} · ${wallet.category}" +
                                    if (!wallet.isEnabled) " · DISABLED" else "",
                                style = MonoTypography.CaptionMono,
                                color = if (wallet.isEnabled) ext.goldSubtle else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MethodStepContent(
    wizard: DistributionWizardState,
    plan: DistributionSimulationPlan,
    selectedWallets: List<DemoWallet>,
    settings: AppSettings,
    onMethodChanged: (DistributionMethod) -> Unit,
    onRandomConfigChanged: (String, String, String, Boolean) -> Unit,
    onRandomizeSeed: () -> Unit,
    onCustomAmountChanged: (Long, String) -> Unit,
    onAutoFillRemainingCustom: (Long) -> Unit,
    onRuleTypeChanged: (AutomatedRuleType) -> Unit,
    onPercentageChanged: (Long, String) -> Unit,
    onWeightChanged: (Long, String) -> Unit,
    onFixedAmountChanged: (Long, String) -> Unit,
    onRemainderWalletChanged: (Long) -> Unit,
    onScheduleConfigChanged: (Long?, ScheduleFrequency?, String?, String?) -> Unit
) {
    val ext = LocalExtendedColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Method selector cards
        Text("Select Distribution Method", style = MaterialTheme.typography.titleMedium)

        DistributionMethod.entries.forEach { method ->
            val selected = wizard.method == method
            val icon = methodIcon(method)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onMethodChanged(method) }
                    .testTag("method_option_${method.name.lowercase()}"),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ext.subtleBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else ext.elevatedSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else ext.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(method.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            method.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RadioButton(selected = selected, onClick = { onMethodChanged(method) })
                }
            }
        }

        // Method-specific configuration panel
        when (wizard.method) {
            DistributionMethod.EQUAL -> {
                FintechCard(elevated = true) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Equal Split Preview", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Integer satoshi division distributes exact amounts with any leftover satoshis (+1 sat) assigned sequentially.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LiveAllocationMiniList(plan = plan, settings = settings)
                    }
                }
            }

            DistributionMethod.RANDOM -> {
                FintechCard(elevated = true) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Random Distribution Bounds", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Destinations: ${selectedWallets.size} selected",
                            style = MonoTypography.CaptionMono,
                            color = ext.goldSubtle
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = wizard.randomMinInput,
                                onValueChange = {
                                    onRandomConfigChanged(it, wizard.randomMaxInput, wizard.randomSeedInput, wizard.useDeterministicSeed)
                                },
                                label = { Text("Min (BTC)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("random_min_input")
                            )
                            OutlinedTextField(
                                value = wizard.randomMaxInput,
                                onValueChange = {
                                    onRandomConfigChanged(wizard.randomMinInput, it, wizard.randomSeedInput, wizard.useDeterministicSeed)
                                },
                                label = { Text("Max (BTC)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("random_max_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Deterministic Seed (Reproducible)", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = wizard.useDeterministicSeed,
                                onCheckedChange = {
                                    onRandomConfigChanged(wizard.randomMinInput, wizard.randomMaxInput, wizard.randomSeedInput, it)
                                }
                            )
                        }

                        if (wizard.useDeterministicSeed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = wizard.randomSeedInput,
                                    onValueChange = {
                                        onRandomConfigChanged(wizard.randomMinInput, wizard.randomMaxInput, it, true)
                                    },
                                    label = { Text("Randomization Seed") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("random_seed_input")
                                )
                                OutlinedButton(
                                    onClick = onRandomizeSeed,
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = "New seed", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Roll")
                                }
                            }
                        }

                        if (plan.allocations.isNotEmpty()) {
                            LiveAllocationMiniList(plan = plan, settings = settings)
                        }
                    }
                }
            }

            DistributionMethod.CUSTOM -> {
                val targetSats = BtcFormatter.parseBtcToSatoshis(wizard.amountToDistributeInput) ?: 0L
                val currentSumSats = selectedWallets.sumOf {
                    BtcFormatter.parseBtcToSatoshis(wizard.customAmountInputs[it.id] ?: "0") ?: 0L
                }
                val remainingSats = targetSats - currentSumSats

                FintechCard(elevated = true) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Custom Manual Allocations", style = MaterialTheme.typography.titleMedium)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Allocated", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    BtcFormatter.formatBtc(currentSumSats, settings.btcPrecision),
                                    style = MonoTypography.RowAmount,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Remaining", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    BtcFormatter.formatBtc(remainingSats, settings.btcPrecision),
                                    style = MonoTypography.RowAmount,
                                    color = if (remainingSats == 0L) ext.success else ext.warning
                                )
                            }
                        }

                        val progress = if (targetSats > 0L) currentSumSats.toFloat() / targetSats.toFloat() else 0f
                        AnimatedFractionBar(
                            fraction = progress,
                            color = if (remainingSats == 0L) ext.success else MaterialTheme.colorScheme.primary
                        )

                        selectedWallets.forEach { wallet ->
                            val inputVal = wizard.customAmountInputs[wallet.id] ?: ""
                            val amtSats = BtcFormatter.parseBtcToSatoshis(inputVal) ?: 0L
                            val pctBps = if (targetSats > 0L) ((amtSats * 10_000L) / targetSats).toInt() else 0
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${wallet.name} (${BtcFormatter.formatPercentFromBps(pctBps)})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    TextButton(onClick = { onAutoFillRemainingCustom(wallet.id) }) {
                                        Text("Fill Remaining")
                                    }
                                }
                                OutlinedTextField(
                                    value = inputVal,
                                    onValueChange = { onCustomAmountChanged(wallet.id, it) },
                                    label = { Text("${wallet.demoIdentifier} (BTC)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_amount_${wallet.demoIdentifier}")
                                )
                            }
                        }
                    }
                }
            }

            DistributionMethod.AUTOMATED_RULE -> {
                FintechCard(elevated = true) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Automated Rule Mode", style = MaterialTheme.typography.titleMedium)

                        AutomatedRuleType.entries.forEach { rule ->
                            val isSelected = wizard.ruleType == rule
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onRuleTypeChanged(rule) }
                                    .testTag("rule_type_${rule.name.lowercase()}"),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else ext.subtleBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = isSelected, onClick = { onRuleTypeChanged(rule) })
                                    Column {
                                        Text(rule.title, style = MaterialTheme.typography.titleSmall)
                                        Text(rule.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = ext.subtleBorder)

                        when (wizard.ruleType) {
                            AutomatedRuleType.EQUAL_PERCENTAGES -> {
                                Text("Each selected wallet receives an equal share.", style = MaterialTheme.typography.bodySmall)
                            }
                            AutomatedRuleType.CUSTOM_PERCENTAGES -> {
                                selectedWallets.forEach { wallet ->
                                    OutlinedTextField(
                                        value = wizard.percentageInputs[wallet.id] ?: "",
                                        onValueChange = { onPercentageChanged(wallet.id, it) },
                                        label = { Text("${wallet.name} (%)") },
                                        suffix = { Text("%") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            AutomatedRuleType.WEIGHTED -> {
                                selectedWallets.forEach { wallet ->
                                    OutlinedTextField(
                                        value = wizard.weightInputs[wallet.id] ?: "",
                                        onValueChange = { onWeightChanged(wallet.id, it) },
                                        label = { Text("${wallet.name} Weight (Integer)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            AutomatedRuleType.FIXED_AMOUNT -> {
                                selectedWallets.forEach { wallet ->
                                    OutlinedTextField(
                                        value = wizard.fixedAmountInputs[wallet.id] ?: "",
                                        onValueChange = { onFixedAmountChanged(wallet.id, it) },
                                        label = { Text("${wallet.name} Fixed BTC") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            AutomatedRuleType.REMAINING_BALANCE -> {
                                Text("Choose Designated Remainder Wallet:", style = MaterialTheme.typography.labelMedium)
                                selectedWallets.forEach { wallet ->
                                    val isRem = wizard.remainderWalletId == wallet.id
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onRemainderWalletChanged(wallet.id) }
                                        ) {
                                            RadioButton(
                                                selected = isRem,
                                                onClick = { onRemainderWalletChanged(wallet.id) }
                                            )
                                            Text(
                                                text = if (isRem) "${wallet.name} (Receives Remainder)" else wallet.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isRem) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                        if (!isRem) {
                                            OutlinedTextField(
                                                value = wizard.fixedAmountInputs[wallet.id] ?: "",
                                                onValueChange = { onFixedAmountChanged(wallet.id, it) },
                                                label = { Text("Fixed BTC for ${wallet.name}") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (plan.allocations.isNotEmpty()) {
                            LiveAllocationMiniList(plan = plan, settings = settings)
                        }
                    }
                }
            }

            DistributionMethod.SCHEDULED -> {
                var showDatePicker by remember { mutableStateOf(false) }
                val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

                FintechCard(elevated = true) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Simulated Schedule Configuration", style = MaterialTheme.typography.titleMedium)

                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Start Date: ${dateFmt.format(Date(wizard.scheduleStartDateMillis))}")
                        }

                        Text("Frequency", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScheduleFrequency.entries.forEach { freq ->
                                FilterChip(
                                    selected = wizard.scheduleFrequency == freq,
                                    onClick = { onScheduleConfigChanged(null, freq, null, null) },
                                    label = { Text(freq.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = wizard.scheduleEventCountInput,
                                onValueChange = { onScheduleConfigChanged(null, null, it, null) },
                                label = { Text("Events (2–52)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = wizard.scheduleAmountPerEventInput,
                                onValueChange = { onScheduleConfigChanged(null, null, null, it) },
                                label = { Text("BTC / Event") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (plan.scheduledEvents.isNotEmpty()) {
                            HorizontalDivider(color = ext.subtleBorder)
                            Text(
                                text = "Simulated Schedule (${plan.scheduledEvents.size} events)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            plan.scheduledEvents.take(5).forEach { ev ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "#${ev.eventIndex} · ${dateFmt.format(Date(ev.scheduledDateMillis))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = BtcFormatter.formatBtc(ev.amountSats, settings.btcPrecision),
                                        style = MonoTypography.CaptionMono,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (plan.scheduledEvents.size > 5) {
                                Text(
                                    text = "+ ${plan.scheduledEvents.size - 5} more simulated events in preview",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (showDatePicker) {
                    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = wizard.scheduleStartDateMillis)
                    DatePickerDialog(
                        onDismissRequest = { showDatePicker = false },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    datePickerState.selectedDateMillis?.let {
                                        onScheduleConfigChanged(it, null, null, null)
                                    }
                                    showDatePicker = false
                                }
                            ) { Text("Select") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                        }
                    ) {
                        DatePicker(state = datePickerState)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveAllocationMiniList(
    plan: DistributionSimulationPlan,
    settings: AppSettings
) {
    val ext = LocalExtendedColors.current
    if (plan.allocations.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalDivider(color = ext.subtleBorder)
        Text("Computed Per-Wallet Preview", style = MaterialTheme.typography.labelMedium, color = ext.goldSubtle)
        plan.allocations.forEach { line ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(line.walletName, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${line.demoIdentifier} · ${BtcFormatter.formatPercentFromBps(line.percentageBps)}",
                        style = MonoTypography.CaptionMono,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        BtcFormatter.formatBtc(line.amountSats, settings.btcPrecision),
                        style = MonoTypography.RowAmount,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (settings.showSatoshis) {
                        Text(
                            BtcFormatter.formatSatoshis(line.amountSats),
                            style = MonoTypography.CaptionMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ValidationErrorCard(errors: List<String>) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Validation error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                errors.forEach { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardBottomControls(
    currentStep: WizardStep,
    selectedCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val ext = LocalExtendedColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.subtleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentStep != WizardStep.SOURCE) {
                OutlinedButton(
                    onClick = onPrevious,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back")
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            Button(
                onClick = onNext,
                enabled = !(currentStep == WizardStep.DESTINATIONS && selectedCount == 0),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("wizard_next_button")
            ) {
                Text(
                    text = if (currentStep == WizardStep.METHOD) "Review Preview" else "Continue",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun methodIcon(method: DistributionMethod): ImageVector = when (method) {
    DistributionMethod.EQUAL -> Icons.Rounded.Balance
    DistributionMethod.RANDOM -> Icons.Rounded.Casino
    DistributionMethod.CUSTOM -> Icons.Rounded.EditNote
    DistributionMethod.AUTOMATED_RULE -> Icons.Rounded.AutoAwesome
    DistributionMethod.SCHEDULED -> Icons.Rounded.Schedule
}
