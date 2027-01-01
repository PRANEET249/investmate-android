package com.investmate.app.domain.sync

enum class WorkspaceRole {
    OWNER,
    EDITOR,
    VIEWER
}

data class VersionedRecord<T>(
    val id: String,
    val updatedAtMillis: Long,
    val serverVersion: Long,
    val payload: T
)

object SyncConflictResolver {

    fun <T> resolveConflict(
        local: VersionedRecord<T>,
        remote: VersionedRecord<T>
    ): VersionedRecord<T> {
        require(local.id == remote.id) { "Cannot resolve conflict between different entity IDs" }
        return when {
            local.updatedAtMillis > remote.updatedAtMillis -> local
            remote.updatedAtMillis > local.updatedAtMillis -> remote
            local.serverVersion >= remote.serverVersion -> local
            else -> remote
        }
    }

    fun canWriteFinanceRecords(role: WorkspaceRole): Boolean {
        return role == WorkspaceRole.OWNER || role == WorkspaceRole.EDITOR
    }

    fun canManageMembersAndDeleteWorkspace(role: WorkspaceRole): Boolean {
        return role == WorkspaceRole.OWNER
    }

    fun <T> deduplicateByStableId(records: List<VersionedRecord<T>>): List<VersionedRecord<T>> {
        return records
            .groupBy { it.id }
            .map { (_, duplicates) ->
                duplicates.reduce { acc, next -> resolveConflict(acc, next) }
            }
    }
}
