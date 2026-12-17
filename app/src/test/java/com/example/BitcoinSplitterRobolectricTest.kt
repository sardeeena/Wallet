package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.preferences.PreferencesManager
import com.example.data.repository.BitcoinSplitterRepository
import com.example.domain.engine.DistributionEngine
import com.example.domain.model.BtcUnits
import com.example.domain.model.FeeTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BitcoinSplitterRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var testDb: AppDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var repository: BitcoinSplitterRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        testDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesManager(context)
        repository = BitcoinSplitterRepository(
            walletDao = testDb.walletDao(),
            distributionDao = testDb.distributionDao(),
            preferencesManager = prefs
        )
    }

    @After
    fun tearDown() {
        testDb.close()
    }

    @Test
    fun `repository seeds demo data executes simulated split and resets cleanly`() = runTest {
        repository.seedInitialDemoState()

        val initialSettings = repository.settingsFlow.first()
        val initialWallets = repository.walletsFlow.first()
        val initialDists = repository.distributionsFlow.first()

        assertEquals(BtcUnits.DEFAULT_DEMO_BALANCE_SATS, initialSettings.availableBalanceSats)
        assertEquals(6, initialWallets.size)
        assertEquals(5, initialDists.size)

        val activeWallets = initialWallets.filter { it.isEnabled }.take(2)
        val plan = DistributionEngine.calculateEqual(
            sourceBalanceSats = initialSettings.availableBalanceSats,
            requestedAmountSats = 100_000_000L, // 1 BTC
            retainedAmountSats = 0L,
            wallets = activeWallets,
            feeTier = FeeTier.STANDARD
        )
        assertTrue(plan.isValid)

        val executed = repository.executeSimulatedDistribution(plan, notes = "Robolectric test run")
        assertTrue(executed.referenceCode.startsWith("SIM-TX-"))

        val afterSettings = repository.settingsFlow.first()
        val afterDists = repository.distributionsFlow.first()
        assertEquals(plan.remainingBalanceSats, afterSettings.availableBalanceSats)
        assertEquals(6, afterDists.size)

        // Reset activity history only
        repository.clearActivityHistoryOnly()
        assertEquals(0, repository.distributionsFlow.first().size)

        // Reset all demo data back to 5 BTC + defaults
        repository.seedInitialDemoState()
        assertEquals(BtcUnits.DEFAULT_DEMO_BALANCE_SATS, repository.settingsFlow.first().availableBalanceSats)
        assertEquals(6, repository.walletsFlow.first().size)
        assertEquals(5, repository.distributionsFlow.first().size)
    }

    @Test
    fun `ui launches dashboard and navigates across primary sections`() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Bitcoin Splitter").assertIsDisplayed()
        composeTestRule.onNodeWithText("DEMO MODE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_available_balance").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_wallets").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Demo Wallets").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_distribute").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Distribution Wizard").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_activity").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Simulation Activity").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_analytics").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Simulation Analytics").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Display & Units").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasText("Simulation & Security Disclosures"))
        composeTestRule.onNodeWithText("Simulation & Security Disclosures").assertIsDisplayed()
    }
}
