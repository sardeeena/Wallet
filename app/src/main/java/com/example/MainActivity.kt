package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DistributeWizardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WalletsScreen
import com.example.ui.theme.BitcoinSplitterTheme
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MainViewModelFactory

enum class PrimaryDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    DISTRIBUTE("distribute", "Split", Icons.AutoMirrored.Rounded.CallSplit, Icons.AutoMirrored.Outlined.CallSplit),
    WALLETS("wallets", "Wallets", Icons.Rounded.Wallet, Icons.Outlined.Wallet),
    ACTIVITY("activity", "Activity", Icons.Rounded.History, Icons.Outlined.History),
    ANALYTICS("analytics", "Stats", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as BitcoinSplitterApplication
        val factory = MainViewModelFactory(app.repository)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            BitcoinSplitterRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun BitcoinSplitterRoot(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val distributions by viewModel.distributions.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val analyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
    val wizardState by viewModel.wizardState.collectAsStateWithLifecycle()
    val currentPlan by viewModel.currentSimulationPlan.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: PrimaryDestination.DASHBOARD.route
    val snackbarHostState = remember { SnackbarHostState() }
    var inspectedDistributionId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(uiMessage) {
        uiMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUiMessage()
        }
    }

    fun navigateTo(dest: PrimaryDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BitcoinSplitterTheme(themeMode = settings.themeMode) {
        val ext = LocalExtendedColors.current
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            PrimaryDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            PrimaryDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = PrimaryDestination.DASHBOARD.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            composable(PrimaryDestination.DASHBOARD.route) {
                                DashboardScreen(
                                    state = dashboardState,
                                    settings = settings,
                                    onCreateDistribution = {
                                        viewModel.startNewDistribution()
                                        navigateTo(PrimaryDestination.DISTRIBUTE)
                                    },
                                    onNavigateToWallets = { navigateTo(PrimaryDestination.WALLETS) },
                                    onNavigateToActivity = { navigateTo(PrimaryDestination.ACTIVITY) },
                                    onOpenDistributionDetail = { recordId ->
                                        inspectedDistributionId = recordId
                                        navigateTo(PrimaryDestination.ACTIVITY)
                                    },
                                    onResetDemoData = { viewModel.resetAllDemoData() }
                                )
                            }

                            composable(PrimaryDestination.DISTRIBUTE.route) {
                                DistributeWizardScreen(
                                    wizard = wizardState,
                                    plan = currentPlan,
                                    wallets = wallets,
                                    settings = settings,
                                    onStepSelected = viewModel::setWizardStep,
                                    onAmountChanged = viewModel::updateAmountInput,
                                    onQuickPercent = viewModel::applyQuickPercentOfBalance,
                                    onRetainedChanged = viewModel::updateRetainedInput,
                                    onFeeTierChanged = viewModel::setFeeTier,
                                    onToggleWallet = viewModel::toggleWizardWalletSelection,
                                    onSelectAllWallets = viewModel::selectAllEnabledWallets,
                                    onClearWallets = viewModel::clearSelectedWallets,
                                    onMethodChanged = viewModel::setDistributionMethod,
                                    onRandomConfigChanged = viewModel::updateRandomConfig,
                                    onRandomizeSeed = viewModel::randomizeSeed,
                                    onCustomAmountChanged = viewModel::updateCustomAmountInput,
                                    onAutoFillRemainingCustom = viewModel::autoFillRemainingInCustom,
                                    onRuleTypeChanged = viewModel::setAutomatedRuleType,
                                    onPercentageChanged = viewModel::updatePercentageInput,
                                    onWeightChanged = viewModel::updateWeightInput,
                                    onFixedAmountChanged = viewModel::updateFixedAmountInput,
                                    onRemainderWalletChanged = viewModel::setRemainderWalletId,
                                    onScheduleConfigChanged = viewModel::updateScheduleConfig,
                                    onNotesChanged = viewModel::updateSimulationNotes,
                                    onExecuteSimulation = viewModel::executeSimulation,
                                    onDismissReport = viewModel::dismissCompletedReport,
                                    onNavigateToActivity = { navigateTo(PrimaryDestination.ACTIVITY) },
                                    onNavigateToWallets = { navigateTo(PrimaryDestination.WALLETS) }
                                )
                            }

                            composable(PrimaryDestination.WALLETS.route) {
                                WalletsScreen(
                                    wallets = wallets,
                                    settings = settings,
                                    observeWalletAllocations = viewModel::observeAllocationsForWallet,
                                    onAddWallet = viewModel::addWallet,
                                    onUpdateWallet = viewModel::updateWallet,
                                    onToggleEnabled = viewModel::toggleWalletEnabled,
                                    onDeleteWallet = viewModel::deleteWallet
                                )
                            }

                            composable(PrimaryDestination.ACTIVITY.route) {
                                ActivityScreen(
                                    distributions = distributions,
                                    settings = settings,
                                    selectedRecordId = inspectedDistributionId,
                                    onSelectRecord = { inspectedDistributionId = it },
                                    onCancelPrepared = viewModel::cancelDistribution
                                )
                            }

                            composable(PrimaryDestination.ANALYTICS.route) {
                                AnalyticsScreen(
                                    state = analyticsState,
                                    settings = settings
                                )
                            }

                            composable(PrimaryDestination.SETTINGS.route) {
                                SettingsScreen(
                                    settings = settings,
                                    onSetPrecision = viewModel::setBtcPrecision,
                                    onSetShowSatoshis = viewModel::setShowSatoshis,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetDefaultFeeTier = viewModel::setDefaultFeeTier,
                                    onResetBalanceOnly = viewModel::resetDemoBalanceOnly,
                                    onClearActivityHistory = viewModel::clearActivityHistoryOnly,
                                    onResetAllDemoData = viewModel::resetAllDemoData,
                                    onClearAllDemoDataEmpty = viewModel::clearAllDemoDataEmpty
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
