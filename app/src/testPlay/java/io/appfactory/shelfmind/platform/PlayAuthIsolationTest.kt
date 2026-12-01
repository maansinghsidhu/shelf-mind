package io.appfactory.shelfmind.platform

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayAuthIsolationTest {
    private lateinit var context: Context
    private val scopes = mutableListOf<CoroutineScope>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        scopes.forEach { it.cancel() }
        scopes.clear()
    }

    @Test
    fun playFirebaseEnv_defaultsTenantAndFirestoreDatabaseIds() {
        assertEquals("shelf-mind-vovp2", PlayFirebaseEnv.configuredTenantId())
        assertEquals("shelf-mind", PlayFirebaseEnv.configuredFirestoreDbId())
    }

    @Test
    fun deleteAccount_staleLoginReturnsRequiresRecentLoginBeforeCleanup() = runBlocking {
        val now = 10_000_000L
        val gateway = FakePlayAuthGateway(user = sampleUser(lastSignInMs = now - FIVE_MINUTES_MS))
        val repo = createAuthRepo(gateway, nowMs = { now })
        var cleanupCalled = false

        val result =
            repo.deleteAccount {
                cleanupCalled = true
                Result.success(Unit)
            }

        assertTrue(result is DeleteAccountResult.RequiresRecentLogin)
        assertFalse(cleanupCalled)
        assertFalse(gateway.deletedUserCalled)
    }

    @Test
    fun deleteAccount_recentLoginExceptionOnDeleteReturnsRequiresRecentLogin() = runBlocking {
        val now = 10_000_000L
        val gateway =
            FakePlayAuthGateway(
                user = sampleUser(lastSignInMs = now - ONE_MINUTE_MS),
                deleteException = FirebaseAuthRecentLoginRequiredException(
                    "ERROR_REQUIRES_RECENT_LOGIN",
                    "Please verify sign-in again",
                ),
            )
        val repo = createAuthRepo(gateway, nowMs = { now })
        var cleanupCalled = false

        val result =
            repo.deleteAccount {
                cleanupCalled = true
                Result.success(Unit)
            }

        assertTrue(cleanupCalled)
        assertTrue(result is DeleteAccountResult.RequiresRecentLogin)
    }

    @Test
    fun deleteAccount_cleanupFailureAbortsBeforeDeletingAuthUser() = runBlocking {
        val now = 10_000_000L
        val gateway = FakePlayAuthGateway(user = sampleUser(lastSignInMs = now - ONE_MINUTE_MS))
        val repo = createAuthRepo(gateway, nowMs = { now })

        val result = repo.deleteAccount { Result.failure(FirebaseNetworkException("offline")) }

        assertTrue(result is DeleteAccountResult.Failure)
        assertFalse(gateway.deletedUserCalled)
    }

    @Test
    fun deleteAccount_freshLoginDeletesCloudDataThenAuthUserAndResetsState() = runBlocking {
        val now = 10_000_000L
        val events = mutableListOf<String>()
        val gateway =
            FakePlayAuthGateway(
                user = sampleUser(lastSignInMs = now - ONE_MINUTE_MS),
                onDeleteUser = { events += "deleteAuth" },
            )
        val repo = createAuthRepo(gateway, nowMs = { now })

        val result =
            repo.deleteAccount { uid ->
                events += "deleteCloud:$uid"
                Result.success(Unit)
            }

        assertEquals(DeleteAccountResult.Success, result)
        assertEquals(listOf("deleteCloud:uid-123", "deleteAuth"), events)
        assertEquals(AccountState.SignedOut, repo.accountState.value)
        assertTrue(gateway.signedOutCalled)
    }

    @Test
    fun playAuthErrorMapper_mapsErrorsToFriendlyStringsWithoutClassNames() {
        val errors =
            listOf(
                FirebaseAuthWeakPasswordException("ERROR_WEAK_PASSWORD", "Weak", "At least 6 characters"),
                FirebaseAuthInvalidCredentialsException("ERROR_WRONG_PASSWORD", "Wrong password"),
                FirebaseNetworkException("Network unreachable"),
                GetCredentialCancellationException("Canceled by user"),
            )

        errors.forEach { err ->
            val mapped = PlayAuthErrorMapper.map(err)
            assertTrue("Expected non-blank message for $err", mapped.isNotBlank())
            assertFalse("Unexpected class name in: $mapped", mapped.contains("Exception"))
            assertFalse("Unexpected Firebase token in: $mapped", mapped.contains("Firebase"))
            assertFalse("Unexpected GetCredential token in: $mapped", mapped.contains("GetCredential"))
            assertFalse("Unexpected ERROR_ code in: $mapped", mapped.contains("ERROR_"))
        }
    }

    private fun createAuthRepo(
        gateway: FakePlayAuthGateway,
        nowMs: () -> Long,
    ): PlatformAccountAuthRepository {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined).also { scopes += it }
        return PlatformAccountAuthRepository(
            context = context,
            gateway = gateway,
            scope = scope,
            nowMs = nowMs,
        )
    }

    private fun sampleUser(lastSignInMs: Long): FirebaseUserSnapshot = FirebaseUserSnapshot(
        uid = "uid-123",
        displayName = "Alex Chef",
        email = "alex@shelfmind.app",
        provider = AuthProvider.EMAIL_FIREBASE,
        lastSignInMs = lastSignInMs,
    )

    private companion object {
        const val ONE_MINUTE_MS = 60_000L
        const val FIVE_MINUTES_MS = 5 * 60_000L
    }
}
