package io.appfactory.shelfmind.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest

internal class LivePlayAuthGateway(context: Context) : PlayAuthGateway {
    private val appContext = context.applicationContext

    override fun isFirebaseReady(): Boolean = PlayFirebaseEnv.isFirebaseAuthReady(appContext)

    override fun isGoogleSignInReady(): Boolean =
        isFirebaseReady() && PlayFirebaseEnv.resolveWebClientId(appContext).isNotBlank()

    override fun currentUser(): FirebaseUserSnapshot? =
        if (!isFirebaseReady()) null else tenantAuth().currentUser?.let { mapFirebaseUser(it) }

    override suspend fun reloadCurrentUser(): FirebaseUserSnapshot? {
        val user = tenantAuth().currentUser ?: return null
        PlayFirebaseEnv.awaitTask(user.reload())
        return tenantAuth().currentUser?.let { mapFirebaseUser(it) }
    }

    override suspend fun signInWithGoogle(activity: Activity): FirebaseUserSnapshot {
        val googleCred = requestGoogleCredential(activity, PlayFirebaseEnv.resolveWebClientId(appContext))
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        val authResult = PlayFirebaseEnv.awaitTask(tenantAuth().signInWithCredential(firebaseCred))
        val user = authResult.user ?: throw IllegalStateException("Firebase Auth returned null user.")
        val fallbackName = googleCred.displayName?.takeIf { it.isNotBlank() }
        return mapFirebaseUser(user, AuthProvider.GOOGLE_FIREBASE, fallbackName, googleCred.id)
    }

    override suspend fun authenticateWithEmail(
        displayName: String,
        email: String,
        password: String,
        createAccount: Boolean,
    ): FirebaseUserSnapshot = if (createAccount) {
        val authResult = PlayFirebaseEnv.awaitTask(tenantAuth().createUserWithEmailAndPassword(email, password))
        val user = authResult.user ?: throw IllegalStateException("Missing created user.")
        if (displayName.isNotBlank()) {
            val profileUpdate = UserProfileChangeRequest.Builder().setDisplayName(displayName).build()
            runCatching { PlayFirebaseEnv.awaitTask(user.updateProfile(profileUpdate)) }
        }
        mapFirebaseUser(user, AuthProvider.EMAIL_FIREBASE, displayName.ifBlank { null })
    } else {
        val authResult = PlayFirebaseEnv.awaitTask(tenantAuth().signInWithEmailAndPassword(email, password))
        val user = authResult.user ?: throw IllegalStateException("Missing signed-in user.")
        mapFirebaseUser(user, AuthProvider.EMAIL_FIREBASE)
    }

    override suspend fun sendPasswordReset(email: String) {
        PlayFirebaseEnv.awaitTask(tenantAuth().sendPasswordResetEmail(email))
    }

    override suspend fun reauthenticate(
        activity: Activity?,
        password: String?,
    ) {
        val user =
            tenantAuth().currentUser
                ?: throw IllegalStateException("Please sign in first before verifying your account.")
        val credential =
            if (activity != null) {
                val googleCred = requestGoogleCredential(activity, PlayFirebaseEnv.resolveWebClientId(appContext))
                GoogleAuthProvider.getCredential(googleCred.idToken, null)
            } else {
                val userEmail =
                    user.email?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("No email address associated with this account.")
                EmailAuthProvider.getCredential(userEmail, password.orEmpty())
            }
        PlayFirebaseEnv.awaitTask(user.reauthenticate(credential))
    }

    override suspend fun deleteCurrentUser() {
        val user =
            tenantAuth().currentUser
                ?: throw IllegalStateException("No signed-in cloud account found.")
        PlayFirebaseEnv.awaitTask(user.delete())
    }

    override suspend fun signOut() {
        if (isFirebaseReady()) {
            runCatching { tenantAuth().signOut() }
            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (_: ClearCredentialException) {
                // Non-fatal credential manager cache clear
            }
        }
    }
}

private fun tenantAuth(): FirebaseAuth {
    val tenantId = PlayFirebaseEnv.configuredTenantId()
    check(tenantId.isNotEmpty()) { "FIREBASE_TENANT_ID must be configured for Play flavor." }
    return FirebaseAuth.getInstance().apply {
        if (this.tenantId != tenantId) {
            setTenantId(tenantId)
        }
    }
}

private suspend fun requestGoogleCredential(
    activity: Activity,
    webClientId: String,
): GoogleIdTokenCredential {
    val googleIdOption =
        GetGoogleIdOption
            .Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    val result = CredentialManager.create(activity).getCredential(activity, request)
    val credential = result.credential as? CustomCredential
    if (credential?.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        throw IllegalStateException("Unexpected credential returned by Credential Manager.")
    }
    return GoogleIdTokenCredential.createFrom(credential.data)
}

private fun mapFirebaseUser(
    user: FirebaseUser,
    fallbackProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    overrideName: String? = null,
    fallbackEmail: String = "",
): FirebaseUserSnapshot {
    val provider =
        when {
            user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } ->
                AuthProvider.GOOGLE_FIREBASE
            user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID } ->
                AuthProvider.EMAIL_FIREBASE
            else -> fallbackProvider
        }
    val cleanEmail = user.email?.takeIf { it.isNotBlank() } ?: fallbackEmail
    val cleanName =
        overrideName
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: cleanEmail.substringBefore("@").takeIf { it.isNotBlank() }
            ?: "ShelfMind User"
    return FirebaseUserSnapshot(
        uid = user.uid,
        displayName = cleanName,
        email = cleanEmail,
        provider = provider,
        lastSignInMs = user.metadata?.lastSignInTimestamp ?: 0L,
    )
}
