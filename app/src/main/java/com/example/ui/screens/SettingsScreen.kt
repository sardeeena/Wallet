package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.FeeTier
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.DemoModeHeaderPill
import com.example.ui.components.FintechCard
import com.example.ui.components.SimulationNoticeBanner
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.MonoTypography

private enum class ResetActionType {
    BALANCE_ONLY,
    CLEAR_HISTORY,
    RESET_ALL_DEMO,
    CLEAR_ALL_EMPTY
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSetPrecision: (Int) -> Unit,
    onSetShowSatoshis: (Boolean) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetDefaultFeeTier: (FeeTier) -> Unit,
    onResetBalanceOnly: () -> Unit,
    onClearActivityHistory: () -> Unit,
    onResetAllDemoData: () -> Unit,
    onClearAllDemoDataEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    var pendingReset by remember { mutableStateOf<ResetActionType?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_list"),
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
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Display formatting, simulation defaults, and disclosures",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DemoModeHeaderPill()
            }
        }

        // Display Precision & Units
        item {
            FintechCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Display & Units", style = MaterialTheme.typography.titleMedium)

                    Text(
                        text = "BTC Decimal Precision",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2, 4, 6, 8).forEach { precision ->
                            FilterChip(
                                selected = settings.btcPrecision == precision,
                                onClick = { onSetPrecision(precision) },
                                label = { Text("$precision dec") },
                                modifier = Modifier.testTag("precision_chip_$precision"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = ext.subtleBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Satoshi Sub-Labels", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Display exact integer satoshis (1 BTC = 100,000,000 sats)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.showSatoshis,
                            onCheckedChange = onSetShowSatoshis,
                            modifier = Modifier.testTag("show_satoshis_switch")
                        )
                    }

                    HorizontalDivider(color = ext.subtleBorder)

                    Text("Default Simulated Fee Tier", style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FeeTier.entries.forEach { tier ->
                            FilterChip(
                                selected = settings.defaultFeeTier == tier,
                                onClick = { onSetDefaultFeeTier(tier) },
                                label = { Text("${tier.title} (${tier.satPerVByte})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Theme Preference
        item {
            FintechCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Appearance Theme", style = MaterialTheme.typography.titleMedium)
                    AppThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onSetThemeMode(mode) }
                                .testTag("theme_mode_${mode.name.lowercase()}"),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.elevatedSurface,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ext.subtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = { onSetThemeMode(mode) })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        // Demo Data Management
        item {
            FintechCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Demo Sandbox Management", style = MaterialTheme.typography.titleMedium)

                    OutlinedButton(
                        onClick = { pendingReset = ResetActionType.BALANCE_ONLY },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_reset_balance_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset Demo Balance (5.00000000 BTC)")
                    }

                    OutlinedButton(
                        onClick = { pendingReset = ResetActionType.CLEAR_HISTORY },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clear_history_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Activity History")
                    }

                    OutlinedButton(
                        onClick = { pendingReset = ResetActionType.RESET_ALL_DEMO },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_reset_all_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset All Demo Data (Restore Sample)")
                    }

                    OutlinedButton(
                        onClick = { pendingReset = ResetActionType.CLEAR_ALL_EMPTY },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clear_all_empty_button"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear All Wallets & History", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Simulation & Security Disclosures
        item {
            FintechCard(elevated = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = ext.goldAccent)
                        Text("Simulation & Security Disclosures", style = MaterialTheme.typography.titleMedium)
                    }

                    SimulationNoticeBanner()

                    Text(
                        text = "• Strictly Offline UI Simulation: Bitcoin Splitter does not connect to the Bitcoin network, blockchain RPC nodes, or any external servers.\n" +
                            "• No Real Transactions: All allocations, balances, fees, vByte estimates, and SIM-TX references are fictional demonstrations.\n" +
                            "• Zero Credential Storage: This app never asks for, accepts, or stores private keys, seed phrases, mnemonics, passwords, or real wallet credentials.\n" +
                            "• Exact Satoshi Math: All simulated computations use integer satoshis (1 BTC = 100,000,000 sats).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Application Information
        item {
            FintechCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = ext.info)
                        Text("Application Information", style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider(color = ext.subtleBorder)
                    InfoRow("Application", "Bitcoin Splitter")
                    InfoRow("Tagline", "One Source. Multiple Destinations.")
                    InfoRow("Release", "1.0.0 (Offline Simulation Edition)")
                    InfoRow("Persistence", "Local Room + DataStore")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    pendingReset?.let { action ->
        val (title, message, label, destructive) = when (action) {
            ResetActionType.BALANCE_ONLY -> Quad(
                "Reset Demo Balance?",
                "Restore your available simulated source balance to 5.00000000 BTC without deleting wallets or history.",
                "Reset Balance",
                false
            )
            ResetActionType.CLEAR_HISTORY -> Quad(
                "Clear Activity History?",
                "Delete all recorded simulation logs and reset wallet received totals to zero.",
                "Clear History",
                true
            )
            ResetActionType.RESET_ALL_DEMO -> Quad(
                "Reset All Demo Data?",
                "Restore initial 5.00000000 BTC balance, default fictional wallets, and sample historical simulations.",
                "Restore Defaults",
                false
            )
            ResetActionType.CLEAR_ALL_EMPTY -> Quad(
                "Clear All Wallets & History?",
                "Delete all demo wallets and simulation history, leaving an empty sandbox with 5.00000000 BTC.",
                "Clear All",
                true
            )
        }
        ConfirmDangerDialog(
            title = title,
            message = message,
            confirmLabel = label,
            isDestructive = destructive,
            onConfirm = {
                when (action) {
                    ResetActionType.BALANCE_ONLY -> onResetBalanceOnly()
                    ResetActionType.CLEAR_HISTORY -> onClearActivityHistory()
                    ResetActionType.RESET_ALL_DEMO -> onResetAllDemoData()
                    ResetActionType.CLEAR_ALL_EMPTY -> onClearAllDemoDataEmpty()
                }
                pendingReset = null
            },
            onDismiss = { pendingReset = null }
        )
    }
}

private data class Quad(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val destructive: Boolean
)

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MonoTypography.CaptionMono.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
