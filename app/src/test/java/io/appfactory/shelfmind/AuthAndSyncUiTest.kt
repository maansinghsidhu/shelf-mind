package io.appfactory.shelfmind

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.appfactory.shelfmind.domain.ExpiryDateParser
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.BackupSnapshot
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.AuthProvider
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.ui.screens.AuthMode
import io.appfactory.shelfmind.ui.screens.AuthScreen
import io.appfactory.shelfmind.ui.screens.AuthViewModel
import io.appfactory.shelfmind.ui.screens.ShelfViewModel
import io.appfactory.shelfmind.ui.theme.AppFactoryTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AuthAndSyncUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var container: AppContainer
    private var composeActive by mutableStateOf(true)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context, inMemoryDb = true)
        composeActive = true
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
            container.auth.signOut()
        }
    }

    @After
    fun tearDown() {
        composeActive = false
        composeRule.waitForIdle()
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
            container.auth.signOut()
        }
        container.close()
    }

    @Test
    fun shelfViewModel_filteredStatCountsMatchZoneAndQuery() {
        val vm = ShelfViewModel(container)
        val collectScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val job = collectScope.launch { vm.state.collect {} }
        try {
            vm.loadSampleKitchen()
            awaitUntil { vm.state.value.totalCount == 6 && vm.state.value.items.size == 6 }
            assertEquals(1, vm.state.value.useToday)
            assertEquals(2, vm.state.value.use48h)
            assertEquals(1, vm.state.value.thisWeek)

            vm.setZone(StorageZone.FRIDGE)
            awaitUntil { vm.state.value.zoneFilter == StorageZone.FRIDGE && vm.state.value.items.size == 3 }
            assertEquals(1, vm.state.value.useToday)
            assertEquals(2, vm.state.value.use48h)
            assertEquals(0, vm.state.value.thisWeek)

            vm.setZone(StorageZone.PANTRY)
            awaitUntil { vm.state.value.zoneFilter == StorageZone.PANTRY && vm.state.value.items.size == 2 }
            assertEquals(0, vm.state.value.useToday)
            assertEquals(0, vm.state.value.use48h)
            assertEquals(1, vm.state.value.thisWeek)

            vm.setZone(null)
            vm.setQuery("milk")
            awaitUntil { vm.state.value.query == "milk" && vm.state.value.items.size == 1 }
            assertEquals(0, vm.state.value.useToday)
            assertEquals(1, vm.state.value.use48h)
            assertEquals(0, vm.state.value.thisWeek)
        } finally {
            job.cancel()
            collectScope.cancel()
        }
    }

    @Test
    fun expiryDateParser_rejectsPricesAndParsesValidDates() {
        val priceStrings = listOf("$12.25", "€12.25", "£9.99", "12.25", "TOTAL 12.25", "PRICE $12.25")
        priceStrings.forEach { raw ->
            assertNull("Expected null parse for $raw", ExpiryDateParser.parse(raw))
            assertNull("Expected null fragment for $raw", ExpiryDateParser.parseFragment(raw))
        }

        val today = LocalDate.of(2026, 12, 1)
        assertEquals(LocalDate.of(2027, 3, 15), ExpiryDateParser.parse("EXP 03/15/2027", today)?.date)
        assertEquals(LocalDate.of(2027, 3, 15), ExpiryDateParser.parse("MHD 15.03.2027", today)?.date)
        assertEquals(LocalDate.of(2027, 4, 2), ExpiryDateParser.parse("BB 2027-04-02", today)?.date)
        assertEquals(LocalDate.of(2027, 1, 12), ExpiryDateParser.parse("BEST BY 12 JAN 2027", today)?.date)
    }

    @Test
    fun backupRepository_mergeCloudSnapshotIsIdempotent() {
        val today = FreshnessCalculator.today()
        val snap =
            BackupSnapshot(
                items =
                listOf(
                    PantryItem(name = "Milk", zone = StorageZone.FRIDGE, addedDay = today, expiresDay = today + 4),
                    PantryItem(
                        name = "Spinach",
                        zone = StorageZone.FRIDGE,
                        addedDay = today - 2,
                        expiresDay = today,
                        consumedAt = 100L,
                    ),
                ),
                grocery =
                listOf(
                    GroceryEntry(name = "Eggs", zone = StorageZone.FRIDGE, checked = false),
                    GroceryEntry(name = "Oats", zone = StorageZone.PANTRY, checked = true),
                ),
                barcodes = listOf(BarcodeMemory("0041220576463", "Milk", StorageZone.FRIDGE, 7, "Dairy")),
            )

        val firstAdded = runBlocking { container.backupRepository.mergeCloudSnapshot(snap) }
        val secondAdded = runBlocking { container.backupRepository.mergeCloudSnapshot(snap) }
        val after = runBlocking { container.backupRepository.snapshot() }

        assertEquals(2, firstAdded)
        assertEquals(0, secondAdded)
        assertEquals(2, after.items.size)
        assertEquals(2, after.grocery.size)
        assertEquals(1, after.barcodes.size)
    }

    @Test
    fun authViewModel_validatesEmailAndPasswordInputs() {
        val vm = AuthViewModel(container)

        vm.updateEmail("bad-email")
        vm.updatePassword("secret12")
        vm.submitEmailForm()
        assertEquals("Please enter a valid email address.", vm.uiState.value.errorMessage)

        vm.updateEmail("chef@shelfmind.app")
        vm.updatePassword("   ")
        vm.submitEmailForm()
        assertEquals("Please enter your password.", vm.uiState.value.errorMessage)

        vm.switchSignInOrCreate(true)
        vm.updatePassword("12345")
        vm.submitEmailForm()
        assertEquals("Password must be at least 6 characters.", vm.uiState.value.errorMessage)

        vm.switchSignInOrCreate(false)
        vm.updateEmail("invalid")
        vm.sendPasswordReset()
        assertEquals("Enter your email address above so we can send a reset link.", vm.uiState.value.errorMessage)
    }

    @Test
    fun authViewModel_signInCreateResetAndReauthDeleteFlow() {
        val vm = AuthViewModel(container)
        vm.updateEmail("chef@shelfmind.app")
        vm.updatePassword("secret12")
        vm.submitEmailForm()

        if (DistributionInfo.IS_FOSS) {
            awaitUntil { !vm.uiState.value.isLoading && vm.uiState.value.errorMessage != null }
            assertFalse(vm.uiState.value.authCompleted)
            vm.configureMode(AuthMode.REAUTH, "maya@shelfmind.app", AuthProvider.EMAIL_FIREBASE)
            vm.updatePassword("secret12")
            vm.submitEmailForm()
            awaitUntil { !vm.uiState.value.isLoading && vm.uiState.value.errorMessage != null }
            assertFalse(vm.uiState.value.accountDeletedAfterReauth)
        } else {
            awaitUntil { vm.uiState.value.authCompleted }
            assertTrue(container.auth.accountState.value is AccountState.SignedIn)
            vm.consumeCompletion()
            runBlocking { container.auth.signOut() }

            vm.switchSignInOrCreate(true)
            vm.updateDisplayName("Maya")
            vm.updateEmail("maya@shelfmind.app")
            vm.updatePassword("secret12")
            vm.submitEmailForm()
            awaitUntil { vm.uiState.value.authCompleted }
            assertEquals("Maya", (container.auth.accountState.value as AccountState.SignedIn).displayName)
            vm.consumeCompletion()

            vm.switchSignInOrCreate(false)
            vm.sendPasswordReset()
            awaitUntil {
                vm.uiState.value.infoMessage == "Password reset instructions sent to maya@shelfmind.app."
            }

            vm.configureMode(AuthMode.REAUTH, "maya@shelfmind.app", AuthProvider.EMAIL_FIREBASE)
            vm.updatePassword("secret12")
            vm.submitEmailForm()
            awaitUntil { vm.uiState.value.accountDeletedAfterReauth }
            assertEquals(AccountState.SignedOut, container.auth.accountState.value)
        }
    }

    @Test
    fun authScreen_uiTogglePasswordAndOfflineControls() {
        val vm = AuthViewModel(container)
        var backedOffline = false
        composeRule.setContent {
            if (composeActive) {
                AppFactoryTheme {
                    AuthScreen(
                        viewModel = vm,
                        onBackOffline = { backedOffline = true },
                        onAuthCompleted = {},
                        onAccountDeleted = {},
                    )
                }
            }
        }

        waitForText("Continue with Google")
        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()

        composeRule.onNodeWithText("Create account").performScrollTo().performClick()
        waitForText("Display name (optional)")
        composeRule.onNodeWithText("Display name (optional)").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Sign in").performScrollTo().performClick()
        waitForText("Forgot password?")
        composeRule.onNodeWithText("Forgot password?").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Show password").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Hide password").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Hide password").performClick()
        composeRule.onNodeWithContentDescription("Show password").assertIsDisplayed()

        composeRule.onNodeWithText("Continue offline").performScrollTo().performClick()
        assertTrue(backedOffline)
    }

    private fun awaitUntil(timeoutMs: Long = TIMEOUT_MS, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(POLL_MS)
        }
        ShadowLooper.idleMainLooper()
        assertTrue("Timed out waiting for condition", condition())
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val POLL_MS = 15L
    }
}
