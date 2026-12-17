package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.BtcFormatter
import com.example.domain.model.DistributionRecord
import com.example.domain.model.DistributionSimulationPlan
import com.example.ui.components.DonutAllocationChart
import com.example.ui.components.FintechCard
import com.example.ui.components.SimulationNoticeBanner
import com.example.ui.components.SimulationStatusBadge
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.MonoTypography
import com.example.ui.viewmodel.ChartSlice
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionPreviewContent(
    plan: DistributionSimulationPlan,
    settings: AppSettings,
    notes: String,
    isExecuting: Boolean,
    onNotesChanged: (String) -> Unit,
    onSavePrepared: () -> Unit,
    onConfirmExecute: () -> Unit
) {
    val ext = LocalExtendedColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SimulationNoticeBanner(text = "SIMULATION ONLY — NO BITCOIN WILL BE SENT.")

        if (plan.validationErrors.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cannot Execute Invalid Allocation",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    plan.validationErrors.forEach { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (plan.warnings.isNotEmpty()) {
            Surface(
                color = ext.elevatedSurface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, ext.subtleBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    plan.warnings.forEach { warn ->
                        Text(warn, style = MaterialTheme.typography.bodySmall, color = ext.goldSubtle)
                    }
                }
            }
        }

        // Balance & Fee Accounting Card
        FintechCard(elevated = true) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Simulated Transaction Summary", style = MaterialTheme.typography.titleMedium)
                HorizontalDivider(color = ext.subtleBorder)

                SummaryMetricRow("Method", plan.method.title + (plan.ruleType?.let { " · ${it.title}" } ?: ""))
                plan.seedUsed?.let { SummaryMetricRow("Deterministic Seed", "#$it", isMono = true) }
                SummaryMetricRow("Source Demo Balance", BtcFormatter.formatBtc(plan.sourceBalanceSats, settings.btcPrecision), isMono = true)
                SummaryMetricRow("Total Distribution", BtcFormatter.formatBtc(plan.totalRecipientAllocationsSats, settings.btcPrecision), isMono = true)
                if (plan.unallocatedRemainderSats > 0L) {
                    SummaryMetricRow("Unallocated Remainder", BtcFormatter.formatBtc(plan.unallocatedRemainderSats, settings.btcPrecision), isMono = true)
                }
                SummaryMetricRow("Destinations", "${plan.allocations.size} demo wallet(s)")
                SummaryMetricRow("Estimated Sim Size", "${plan.estimatedVBytes} vBytes", isMono = true)
                SummaryMetricRow(
                    "Simulated Network Fee (${plan.feeTier.satPerVByte} sat/vB)",
                    "${BtcFormatter.formatBtc(plan.simulatedFeeSats, 8)} (${BtcFormatter.formatSatoshis(plan.simulatedFeeSats)})",
                    isMono = true
                )
                HorizontalDivider(color = ext.subtleBorder)
                SummaryMetricRow(
                    "Total Deduction",
                    BtcFormatter.formatBtc(plan.totalDeductionSats, settings.btcPrecision),
                    isMono = true,
                    highlightColor = MaterialTheme.colorScheme.primary
                )
                SummaryMetricRow(
                    "Remaining Balance",
                    BtcFormatter.formatBtc(plan.remainingBalanceSats, settings.btcPrecision),
                    isMono = true,
                    highlightColor = if (plan.remainingBalanceSats >= 0L) ext.success else MaterialTheme.colorScheme.error
                )
            }
        }

        // Allocation Donut Chart
        if (plan.allocations.isNotEmpty() && plan.totalRecipientAllocationsSats > 0L) {
            FintechCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Allocation Breakdown Chart", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    val slices = plan.allocations.map { line ->
                        ChartSlice(
                            label = line.walletName,
                            valueSats = line.amountSats,
                            percentage = line.amountSats.toFloat() / plan.totalRecipientAllocationsSats.toFloat()
                        )
                    }
                    DonutAllocationChart(
                        slices = slices,
                        centerLabel = "Distribute",
                        centerValue = BtcFormatter.formatBtc(plan.totalRecipientAllocationsSats, precision = 2),
                        btcPrecision = settings.btcPrecision
                    )
                }
            }
        }

        // Destination Table
        FintechCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Destination Allocations", style = MaterialTheme.typography.titleMedium)
                plan.allocations.forEachIndexed { idx, line ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${line.walletName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${line.demoIdentifier} · ${BtcFormatter.formatPercentFromBps(line.percentageBps)}",
                                    style = MonoTypography.CaptionMono,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = BtcFormatter.formatBtc(line.amountSats, settings.btcPrecision),
                                    style = MonoTypography.RowAmount.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (settings.showSatoshis) {
                                    Text(
                                        text = BtcFormatter.formatSatoshis(line.amountSats),
                                        style = MonoTypography.CaptionMono,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (idx < plan.allocations.lastIndex) {
                            HorizontalDivider(
                                color = ext.subtleBorder.copy(alpha = 0.6f),
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Scheduled Events List if applicable
        if (plan.scheduledEvents.isNotEmpty()) {
            val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }
            FintechCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Simulated Schedule Events (${plan.scheduledEvents.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    plan.scheduledEvents.forEach { ev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Event #${ev.eventIndex} · ${dateFmt.format(Date(ev.scheduledDateMillis))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = BtcFormatter.formatBtc(ev.amountSats, settings.btcPrecision),
                                style = MonoTypography.CaptionMono,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChanged,
            label = { Text("Simulation Label / Notes (Optional)") },
            placeholder = { Text("e.g., Q4 cold-storage rebalance simulation") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onSavePrepared,
                enabled = plan.isValid && !isExecuting,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("save_prepared_button")
            ) {
                Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Prepared")
            }

            Button(
                onClick = onConfirmExecute,
                enabled = plan.isValid && !isExecuting,
                modifier = Modifier
                    .weight(1.3f)
                    .height(50.dp)
                    .testTag("execute_simulation_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Run Simulation")
            }
        }
    }
}

@Composable
fun SimulationCompletionReport(
    record: DistributionRecord,
    settings: AppSettings,
    onViewActivity: () -> Unit,
    onNewSimulation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy · HH:mm:ss", Locale.US) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SimulationNoticeBanner(text = "SIMULATION COMPLETED — NO REAL BITCOIN WAS TRANSFERRED.")
        }

        item {
            FintechCard(elevated = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Simulation complete",
                        tint = ext.success,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "Simulation Report Recorded",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    SimulationStatusBadge(status = record.status)
                    Text(
                        text = "Ref: ${record.referenceCode}",
                        style = MonoTypography.RowAmount,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = dateFmt.format(Date(record.createdAtMillis)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            FintechCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Balance Impact Summary", style = MaterialTheme.typography.titleMedium)
                    HorizontalDivider(color = ext.subtleBorder)
                    SummaryMetricRow("Method", record.method.title)
                    SummaryMetricRow("Source Balance Before", BtcFormatter.formatBtc(record.sourceBalanceBeforeSats, settings.btcPrecision), isMono = true)
                    SummaryMetricRow("Simulated Allocations", BtcFormatter.formatBtc(record.totalAllocatedSats, settings.btcPrecision), isMono = true)
                    SummaryMetricRow("Simulated Fee", BtcFormatter.formatSatoshis(record.simulatedFeeSats), isMono = true)
                    SummaryMetricRow(
                        "Demo Balance After",
                        BtcFormatter.formatBtc(record.remainingBalanceAfterSats, settings.btcPrecision),
                        isMono = true,
                        highlightColor = ext.success
                    )
                }
            }
        }

        item {
            FintechCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Allocated Destinations (${record.allocations.size})", style = MaterialTheme.typography.titleMedium)
                    record.allocations.forEach { alloc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(alloc.walletName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${alloc.demoIdentifier} · ${BtcFormatter.formatPercentFromBps(alloc.percentageBps)}",
                                    style = MonoTypography.CaptionMono,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                BtcFormatter.formatBtc(alloc.amountSats, settings.btcPrecision),
                                style = MonoTypography.RowAmount,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onViewActivity,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("report_view_activity_button")
                ) {
                    Text("View in Activity")
                }
                Button(
                    onClick = onNewSimulation,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("report_new_simulation_button")
                ) {
                    Text("New Simulation")
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricRow(
    label: String,
    value: String,
    isMono: Boolean = false,
    highlightColor: androidx.compose.ui.graphics.Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (isMono) MonoTypography.RowAmount else MaterialTheme.typography.bodyMedium,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
