package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.BtcFormatter
import com.example.domain.model.DistributionRecord
import com.example.domain.model.SimulationStatus
import com.example.ui.components.AnimatedFractionBar
import com.example.ui.components.DemoModeHeaderPill
import com.example.ui.components.FintechCard
import com.example.ui.components.SimulationNoticeBanner
import com.example.ui.components.SimulationStatusBadge
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.MonoTypography
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ActivityStatusFilter(val label: String, val status: SimulationStatus?) {
    ALL("All", null),
    COMPLETED("Completed", SimulationStatus.COMPLETED_SIMULATION),
    SIMULATED("Simulated", SimulationStatus.SIMULATED),
    PREPARED("Prepared", SimulationStatus.PREPARED),
    CANCELLED("Cancelled", SimulationStatus.CANCELLED)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    distributions: List<DistributionRecord>,
    settings: AppSettings,
    selectedRecordId: Long?,
    onSelectRecord: (Long?) -> Unit,
    onCancelPrepared: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(ActivityStatusFilter.ALL) }

    val filtered = remember(distributions, searchQuery, statusFilter) {
        distributions.filter { record ->
            val matchesStatus = statusFilter.status == null || record.status == statusFilter.status
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                record.referenceCode.contains(q, ignoreCase = true) ||
                record.method.title.contains(q, ignoreCase = true) ||
                record.notes.contains(q, ignoreCase = true) ||
                record.allocations.any {
                    it.walletName.contains(q, ignoreCase = true) ||
                        it.demoIdentifier.contains(q, ignoreCase = true)
                }
            matchesStatus && matchesQuery
        }
    }

    val inspectedRecord = remember(distributions, selectedRecordId) {
        selectedRecordId?.let { id -> distributions.firstOrNull { it.id == id } }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Simulation Activity",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${distributions.size} recorded simulation(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DemoModeHeaderPill()
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_search_input"),
                placeholder = { Text("Search ref (SIM-TX-...), method, or wallet") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.small
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ActivityStatusFilter.entries) { filter ->
                    FilterChip(
                        selected = statusFilter == filter,
                        onClick = { statusFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                FintechCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HistoryToggleOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No simulation activity found", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (distributions.isEmpty()) {
                                "Execute or prepare a simulated distribution to inspect reports here."
                            } else {
                                "No simulation records match your current search or filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { record ->
                RecentDistributionRow(
                    record = record,
                    settings = settings,
                    onClick = { onSelectRecord(record.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    inspectedRecord?.let { record ->
        ModalBottomSheet(
            onDismissRequest = { onSelectRecord(null) },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DistributionDetailSheetContent(
                record = record,
                settings = settings,
                onCancelPrepared = {
                    onCancelPrepared(record.id)
                    onSelectRecord(null)
                }
            )
        }
    }
}

@Composable
private fun DistributionDetailSheetContent(
    record: DistributionRecord,
    settings: AppSettings,
    onCancelPrepared: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy · HH:mm:ss", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SimulationNoticeBanner(text = "SIMULATION REPORT — NO BITCOIN WAS SENT.")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(record.method.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = record.referenceCode,
                    style = MonoTypography.RowAmount,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = dateFmt.format(Date(record.createdAtMillis)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SimulationStatusBadge(status = record.status)
        }

        record.ruleType?.let {
            Text(
                text = "Automated Rule: ${it.title}",
                style = MaterialTheme.typography.labelMedium,
                color = ext.goldSubtle
            )
        }
        record.scheduleSummary?.let {
            Text(
                text = "Schedule: $it",
                style = MaterialTheme.typography.labelMedium,
                color = ext.info
            )
        }
        if (record.notes.isNotBlank()) {
            Text(
                text = "Notes: ${record.notes}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = ext.subtleBorder)

        DetailRow("Source Balance Before", BtcFormatter.formatBtc(record.sourceBalanceBeforeSats, settings.btcPrecision))
        DetailRow("Total Allocated", BtcFormatter.formatBtc(record.totalAllocatedSats, settings.btcPrecision))
        if (record.unallocatedRemainderSats > 0L) {
            DetailRow("Unallocated Remainder", BtcFormatter.formatBtc(record.unallocatedRemainderSats, settings.btcPrecision))
        }
        DetailRow("Simulated Network Fee (${record.estimatedVBytes} vB)", BtcFormatter.formatSatoshis(record.simulatedFeeSats))
        DetailRow("Remaining Balance After", BtcFormatter.formatBtc(record.remainingBalanceAfterSats, settings.btcPrecision))

        HorizontalDivider(color = ext.subtleBorder)

        Text(
            text = "Recipient Breakdown (${record.allocations.size})",
            style = MaterialTheme.typography.titleMedium
        )

        record.allocations.forEachIndexed { idx, alloc ->
            val color = ext.chartColors[idx % ext.chartColors.size]
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(alloc.walletName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${alloc.demoIdentifier} · ${BtcFormatter.formatPercentFromBps(alloc.percentageBps)}",
                            style = MonoTypography.CaptionMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            BtcFormatter.formatBtc(alloc.amountSats, settings.btcPrecision),
                            style = MonoTypography.RowAmount,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (settings.showSatoshis) {
                            Text(
                                BtcFormatter.formatSatoshis(alloc.amountSats),
                                style = MonoTypography.CaptionMono,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                AnimatedFractionBar(
                    fraction = alloc.percentageBps / 10_000f,
                    color = color
                )
            }
        }

        if (record.status == SimulationStatus.PREPARED) {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onCancelPrepared,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Mark Prepared Simulation as Cancelled", color = MaterialTheme.colorScheme.error)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MonoTypography.RowAmount, color = MaterialTheme.colorScheme.onSurface)
    }
}
