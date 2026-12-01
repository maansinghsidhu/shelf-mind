package io.appfactory.shelfmind.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-network CloudSyncRepository for the 100% offline FOSS build.
 */
class FossCloudSyncRepository : CloudSyncRepository {
    private val _syncState =
        MutableStateFlow(
            CloudSyncState(
                status = CloudSyncStatus.OFFLINE_ONLY,
                message = "100% offline FOSS build — use local JSON/CSV export below.",
            ),
        )
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override suspend fun syncNow(uid: String): Result<CloudSyncState> = Result.success(_syncState.value)

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)

    override suspend fun resetLocalSyncMetadata() {
        _syncState.value =
            CloudSyncState(
                status = CloudSyncStatus.OFFLINE_ONLY,
                message = "100% offline FOSS build — use local JSON/CSV export below.",
            )
    }
}
