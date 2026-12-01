package io.appfactory.shelfmind.platform

import android.app.Activity

internal data class FirebaseUserSnapshot(
    val uid: String,
    val displayName: String,
    val email: String,
    val provider: AuthProvider,
    val lastSignInMs: Long,
)

internal interface PlayAuthGateway {
    fun isFirebaseReady(): Boolean

    fun isGoogleSignInReady(): Boolean

    fun currentUser(): FirebaseUserSnapshot?

    suspend fun reloadCurrentUser(): FirebaseUserSnapshot?

    suspend fun signInWithGoogle(activity: Activity): FirebaseUserSnapshot

    suspend fun authenticateWithEmail(
        displayName: String,
        email: String,
        password: String,
        createAccount: Boolean,
    ): FirebaseUserSnapshot

    suspend fun sendPasswordReset(email: String)

    suspend fun reauthenticate(
        activity: Activity?,
        password: String?,
    )

    suspend fun deleteCurrentUser()

    suspend fun signOut()
}
