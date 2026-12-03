package io.appfactory.shelfmind.platform

import androidx.annotation.StringRes
import io.appfactory.shelfmind.R
import kotlinx.coroutines.flow.StateFlow

enum class CloudSyncStatus(val label: String) {
    IDLE("Ready"),
    SYNCING("Syncing"),
    SYNCED("Synced"),
    ERROR("Needs Attention"),
    OFFLINE_ONLY("Offline Only"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            IDLE -> R.string.sync_status_ready
            SYNCING -> R.string.sync_status_syncing
            SYNCED -> R.string.sync_status_synced
            ERROR -> R.string.sync_status_error
            OFFLINE_ONLY -> R.string.sync_status_offline_only
        }
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.IDLE,
    val lastSyncedAtMs: Long? = null,
    val syncedItemCount: Int = 0,
    val message: String? = null,
)

/**
 * Flavor-isolated cloud backup and sync contract.
 * - `foss`: strictly offline-only no-op (zero network requests or Firebase imports).
 * - `play`: backs up pantry, grocery, barcodes, and preferences to ShelfMind's named Firestore DB.
 */
interface CloudSyncRepository {
    val syncState: StateFlow<CloudSyncState>

    suspend fun syncNow(uid: String): Result<CloudSyncState>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>

    suspend fun resetLocalSyncMetadata()
}
