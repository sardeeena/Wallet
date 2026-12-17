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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.BtcFormatter
import com.example.ui.components.AnimatedFractionBar
import com.example.ui.components.CumulativeTrendLineChart
import com.example.ui.components.DemoModeHeaderPill
import com.example.ui.components.DonutAllocationChart
import com.example.ui.components.FintechCard
import com.example.ui.components.MetricStatCard
import com.example.ui.components.MonthlyBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.MonoTypography
import com.example.ui.viewmodel.AnalyticsUiState
import com.example.ui.viewmodel.ChartSlice
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    state: AnalyticsUiState,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Simulation Analytics",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Offline telemetry from local distribution records",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DemoModeHeaderPill()
            }
        }

        // KPI Grid (3 rows of 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Total Distributed",
                        value = BtcFormatter.formatBtc(state.totalDistributedSats, precision = settings.btcPrecision.coerceAtMost(4)),
                        subValue = if (settings.showSatoshis) BtcFormatter.formatSatoshis(state.totalDistributedSats) else null,
                        icon = Icons.Rounded.AutoGraph,
                        accentColor = ext.goldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Frequency",
                        value = "${state.distributionCount} Runs",
                        subValue = "${state.activeWalletCount} active wallets",
                        icon = Icons.Rounded.Repeat,
                        accentColor = ext.info,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Average Allocation",
                        value = BtcFormatter.formatBtc(state.averageAllocationSats, precision = settings.btcPrecision.coerceAtMost(4)),
                        subValue = "Per wallet output",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accentColor = ext.success,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Simulated Fees",
                        value = BtcFormatter.formatSatoshis(state.totalSimulatedFeesSats),
                        subValue = BtcFormatter.formatBtc(state.totalSimulatedFeesSats, 8),
                        icon = Icons.Rounded.LocalFireDepartment,
                        accentColor = ext.warning,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Largest Output",
                        value = BtcFormatter.formatBtc(state.largestAllocationSats, precision = settings.btcPrecision.coerceAtMost(4)),
                        subValue = if (settings.showSatoshis) BtcFormatter.formatSatoshis(state.largestAllocationSats) else null,
                        icon = Icons.Rounded.ArrowUpward,
                        accentColor = ext.goldSubtle,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Smallest Output",
                        value = BtcFormatter.formatBtc(state.smallestAllocationSats, precision = settings.btcPrecision.coerceAtMost(4)),
                        subValue = if (settings.showSatoshis) BtcFormatter.formatSatoshis(state.smallestAllocationSats) else null,
                        icon = Icons.Rounded.ArrowDownward,
                        accentColor = ext.info,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Donut Chart — Distribution Method Breakdown
        item {
            FintechCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Method Breakdown",
                        subtitle = "Volume share by simulation method"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val slices = state.methodBreakdown.map { item ->
                        ChartSlice(
                            label = item.method.shortTitle,
                            valueSats = item.totalSats,
                            percentage = item.percentage
                        )
                    }
                    DonutAllocationChart(
                        slices = slices,
                        centerLabel = "Methods",
                        centerValue = "${state.methodBreakdown.size}",
                        btcPrecision = settings.btcPrecision
                    )
                    if (state.methodBreakdown.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.methodBreakdown.forEachIndexed { idx, item ->
                                val barColor = ext.chartColors[idx % ext.chartColors.size]
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${item.method.title} (${item.count})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${BtcFormatter.formatBtc(item.totalSats, settings.btcPrecision.coerceAtMost(4))} · ${(item.percentage * 100f).roundToInt()}%",
                                            style = MonoTypography.CaptionMono,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AnimatedFractionBar(fraction = item.percentage, color = barColor)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bar Chart — Monthly Activity
        item {
            FintechCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Monthly Activity (BTC)",
                        subtitle = "6-month simulated distribution volume"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    MonthlyBarChart(points = state.monthlyActivity)
                }
            }
        }

        // Line Chart — Cumulative Simulated BTC
        item {
            FintechCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Cumulative Volume Trend",
                        subtitle = "Running total across the last 6 months"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    CumulativeTrendLineChart(points = state.monthlyActivity)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
