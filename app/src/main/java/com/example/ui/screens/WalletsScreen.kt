package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppSettings
import com.example.domain.model.BtcFormatter
import com.example.domain.model.DemoWallet
import com.example.domain.model.DistributionAllocationRecord
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.DemoModeHeaderPill
import com.example.ui.components.FintechCard
import com.example.ui.components.SimulationNoticeBanner
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.MonoTypography
import kotlinx.coroutines.flow.Flow

private enum class WalletFilter(val label: String) {
    ALL("All"),
    ENABLED("Enabled"),
    DISABLED("Disabled")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
    wallets: List<DemoWallet>,
    settings: AppSettings,
    observeWalletAllocations: (Long) -> Flow<List<DistributionAllocationRecord>>,
    onAddWallet: (name: String, demoId: String, category: String, enabled: Boolean, notes: String, () -> Unit, (List<String>) -> Unit) -> Unit,
    onUpdateWallet: (DemoWallet, () -> Unit, (List<String>) -> Unit) -> Unit,
    onToggleEnabled: (DemoWallet) -> Unit,
    onDeleteWallet: (DemoWallet) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(WalletFilter.ALL) }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<DemoWallet?>(null) }
    var deletingWallet by remember { mutableStateOf<DemoWallet?>(null) }
    var historyWallet by remember { mutableStateOf<DemoWallet?>(null) }

    val filteredWallets = remember(wallets, searchQuery, activeFilter) {
        wallets.filter { w ->
            val matchesFilter = when (activeFilter) {
                WalletFilter.ALL -> true
                WalletFilter.ENABLED -> w.isEnabled
                WalletFilter.DISABLED -> !w.isEnabled
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                w.name.contains(q, ignoreCase = true) ||
                w.demoIdentifier.contains(q, ignoreCase = true) ||
                w.category.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingWallet = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_wallet_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add demo wallet")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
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
                            text = "Demo Wallets",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${wallets.count { it.isEnabled }} enabled · ${wallets.size} total simulated destinations",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DemoModeHeaderPill()
                }
            }

            item {
                SimulationNoticeBanner(
                    text = "SIMULATED WALLETS ONLY — Identifiers such as DEMO-WALLET-001 are fictional and never real Bitcoin addresses."
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_search_input"),
                    placeholder = { Text("Search name, DEMO-WALLET-..., or category") },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalletFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            if (filteredWallets.isEmpty()) {
                item {
                    FintechCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (wallets.isEmpty()) "No demo wallets created" else "No matching demo wallets",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (wallets.isEmpty()) {
                                    "Tap + to create a simulated destination wallet (e.g., DEMO-WALLET-001)."
                                } else {
                                    "Adjust your search query or status filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredWallets, key = { it.id }) { wallet ->
                    WalletCardItem(
                        wallet = wallet,
                        settings = settings,
                        onToggleEnabled = { onToggleEnabled(wallet) },
                        onEdit = {
                            editingWallet = wallet
                            showFormDialog = true
                        },
                        onDelete = { deletingWallet = wallet },
                        onViewHistory = { historyWallet = wallet }
                    )
                }
            }
        }
    }

    if (showFormDialog) {
        val nextIndex = (wallets.size + 1).toString().padStart(3, '0')
        WalletFormDialog(
            initialWallet = editingWallet,
            suggestedDemoId = "DEMO-WALLET-$nextIndex",
            onDismiss = { showFormDialog = false },
            onSave = { name, demoId, category, enabled, notes, onValidationError ->
                val target = editingWallet
                if (target == null) {
                    onAddWallet(name, demoId, category, enabled, notes, { showFormDialog = false }, onValidationError)
                } else {
                    onUpdateWallet(
                        target.copy(
                            name = name.trim(),
                            demoIdentifier = demoId.trim().uppercase(),
                            category = category.trim(),
                            isEnabled = enabled,
                            notes = notes.trim()
                        ),
                        { showFormDialog = false },
                        onValidationError
                    )
                }
            }
        )
    }

    deletingWallet?.let { target ->
        ConfirmDangerDialog(
            title = "Delete Demo Wallet?",
            message = "Remove \"${target.name}\" (${target.demoIdentifier}) from your simulated destinations? Past activity logs remain preserved.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteWallet(target)
                deletingWallet = null
            },
            onDismiss = { deletingWallet = null }
        )
    }

    historyWallet?.let { target ->
        val allocations by observeWalletAllocations(target.id).collectAsStateWithLifecycle(initialValue = emptyList())
        ModalBottomSheet(
            onDismissRequest = { historyWallet = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "${target.name} History",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${target.demoIdentifier} · Simulated Allocations Only",
                    style = MonoTypography.CaptionMono,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (allocations.isEmpty()) {
                    Text(
                        text = "No simulated allocations recorded for this wallet yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    allocations.take(15).forEach { alloc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Sim Distribution #${alloc.distributionId}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Share: ${BtcFormatter.formatPercentFromBps(alloc.percentageBps)}",
                                    style = MonoTypography.CaptionMono,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = BtcFormatter.formatBtc(alloc.amountSats, settings.btcPrecision),
                                    style = MonoTypography.RowAmount,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (settings.showSatoshis) {
                                    Text(
                                        text = BtcFormatter.formatSatoshis(alloc.amountSats),
                                        style = MonoTypography.CaptionMono,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = LocalExtendedColors.current.subtleBorder)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun WalletCardItem(
    wallet: DemoWallet,
    settings: AppSettings,
    onToggleEnabled: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onViewHistory: () -> Unit
) {
    val ext = LocalExtendedColors.current
    FintechCard(elevated = wallet.isEnabled) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = wallet.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (wallet.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = wallet.category,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.goldSubtle,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${wallet.demoIdentifier} · SIMULATED",
                        style = MonoTypography.CaptionMono,
                        color = if (wallet.isEnabled) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = wallet.isEnabled,
                    onCheckedChange = { onToggleEnabled() },
                    modifier = Modifier.testTag("wallet_toggle_${wallet.demoIdentifier}")
                )
            }

            if (wallet.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = wallet.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = ext.subtleBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Simulated Received (${wallet.allocationCount} splits)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = BtcFormatter.formatBtc(wallet.totalReceivedSats, settings.btcPrecision),
                        style = MonoTypography.RowAmount,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onViewHistory) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Allocation history for ${wallet.name}",
                            tint = ext.info,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${wallet.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${wallet.name}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletFormDialog(
    initialWallet: DemoWallet?,
    suggestedDemoId: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        demoId: String,
        category: String,
        enabled: Boolean,
        notes: String,
        onValidationError: (List<String>) -> Unit
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialWallet?.name ?: "") }
    var demoId by remember { mutableStateOf(initialWallet?.demoIdentifier ?: suggestedDemoId) }
    var category by remember { mutableStateOf(initialWallet?.category ?: "Cold Vault") }
    var isEnabled by remember { mutableStateOf(initialWallet?.isEnabled ?: true) }
    var notes by remember { mutableStateOf(initialWallet?.notes ?: "") }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }

    val categories = listOf("Cold Vault", "Treasury", "Operations", "Savings", "Compliance", "General")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initialWallet == null) "New Demo Wallet" else "Edit Demo Wallet",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter a fictional identifier (never a real Bitcoin address).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errors = emptyList() },
                    label = { Text("Wallet Name") },
                    placeholder = { Text("e.g. Hardware Reserve") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_name_input")
                )

                OutlinedTextField(
                    value = demoId,
                    onValueChange = { demoId = it.uppercase(); errors = emptyList() },
                    label = { Text("Fictional Demo ID") },
                    placeholder = { Text("DEMO-WALLET-007") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_id_input")
                )

                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Simulation Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enabled for Distributions", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
                }

                if (errors.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.extraSmall,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            errors.forEach { err ->
                                Text(
                                    text = "• $err",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, demoId, category, isEnabled, notes) { errs ->
                        errors = errs
                    }
                },
                modifier = Modifier.testTag("save_wallet_button")
            ) {
                Text(if (initialWallet == null) "Add Wallet" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
