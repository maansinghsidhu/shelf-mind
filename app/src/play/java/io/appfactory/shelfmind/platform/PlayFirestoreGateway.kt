package io.appfactory.shelfmind.platform

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

internal interface PlayFirestoreGateway {
    fun isReady(): Boolean

    suspend fun fetchBackupPayload(uid: String, docId: String): String?

    suspend fun fetchPreferences(uid: String, docId: String): Map<String, Any>?

    suspend fun writeBackupPayload(
        uid: String,
        docId: String,
        payload: Map<String, Any>,
    )

    suspend fun writePreferences(
        uid: String,
        docId: String,
        prefs: Map<String, Any>,
    )

    suspend fun deleteUserDocuments(uid: String, subcollections: List<String>)
}

internal class LivePlayFirestoreGateway(context: Context) : PlayFirestoreGateway {
    private val appContext = context.applicationContext

    override fun isReady(): Boolean = PlayFirebaseEnv.isFirebaseAuthReady(appContext)

    private fun namedFirestore(): FirebaseFirestore {
        val dbId = PlayFirebaseEnv.configuredFirestoreDbId()
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    override suspend fun fetchBackupPayload(uid: String, docId: String): String? {
        val doc =
            PlayFirebaseEnv.awaitTask(
                namedFirestore().collection("users").document(uid).collection("backups").document(docId).get(),
            )
        return doc.getString("payloadJson")
    }

    override suspend fun fetchPreferences(uid: String, docId: String): Map<String, Any>? {
        val doc =
            PlayFirebaseEnv.awaitTask(
                namedFirestore().collection("users").document(uid).collection("preferences").document(docId).get(),
            )
        return doc.data
    }

    override suspend fun writeBackupPayload(
        uid: String,
        docId: String,
        payload: Map<String, Any>,
    ) {
        val ref = namedFirestore().collection("users").document(uid).collection("backups").document(docId)
        PlayFirebaseEnv.awaitTask(ref.set(payload))
    }

    override suspend fun writePreferences(
        uid: String,
        docId: String,
        prefs: Map<String, Any>,
    ) {
        val ref = namedFirestore().collection("users").document(uid).collection("preferences").document(docId)
        PlayFirebaseEnv.awaitTask(ref.set(prefs))
    }

    override suspend fun deleteUserDocuments(uid: String, subcollections: List<String>) {
        val userRef = namedFirestore().collection("users").document(uid)
        for (subcollection in subcollections) {
            val snapshot = PlayFirebaseEnv.awaitTask(userRef.collection(subcollection).get())
            for (doc in snapshot.documents) {
                PlayFirebaseEnv.awaitTask(doc.reference.delete())
            }
        }
    }
}
