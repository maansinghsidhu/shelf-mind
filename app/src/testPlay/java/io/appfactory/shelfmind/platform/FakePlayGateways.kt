package io.appfactory.shelfmind.platform

import android.app.Activity

internal class FakePlayAuthGateway(
    private var user: FirebaseUserSnapshot? = null,
    private val deleteException: Throwable? = null,
    private val onDeleteUser: () -> Unit = {},
) : PlayAuthGateway {
    var deletedUserCalled = false
    var signedOutCalled = false

    override fun isFirebaseReady(): Boolean = true

    override fun isGoogleSignInReady(): Boolean = true

    override fun currentUser(): FirebaseUserSnapshot? = user

    override suspend fun reloadCurrentUser(): FirebaseUserSnapshot? = user

    override suspend fun signInWithGoogle(activity: Activity): FirebaseUserSnapshot =
        user ?: error("No fake user configured")

    override suspend fun authenticateWithEmail(
        displayName: String,
        email: String,
        password: String,
        createAccount: Boolean,
    ): FirebaseUserSnapshot = user ?: error("No fake user configured")

    override suspend fun sendPasswordReset(email: String) = Unit

    override suspend fun reauthenticate(
        activity: Activity?,
        password: String?,
    ) = Unit

    override suspend fun deleteCurrentUser() {
        deleteException?.let { throw it }
        deletedUserCalled = true
        onDeleteUser()
        user = null
    }

    override suspend fun signOut() {
        signedOutCalled = true
        user = null
    }
}

internal class FakePlayFirestoreGateway : PlayFirestoreGateway {
    val deletedRequests = mutableListOf<Pair<String, List<String>>>()

    override fun isReady(): Boolean = true

    override suspend fun fetchBackupPayload(uid: String, docId: String): String? = null

    override suspend fun fetchPreferences(uid: String, docId: String): Map<String, Any>? = null

    override suspend fun writeBackupPayload(
        uid: String,
        docId: String,
        payload: Map<String, Any>,
    ) = Unit

    override suspend fun writePreferences(
        uid: String,
        docId: String,
        prefs: Map<String, Any>,
    ) = Unit

    override suspend fun deleteUserDocuments(uid: String, subcollections: List<String>) {
        deletedRequests += uid to subcollections
    }
}
