package com.investmate.app.domain.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncConflictResolverTest {

    @Test
    fun `resolveConflict selects record with newer timestamp`() {
        val olderLocal = VersionedRecord("goal_1", updatedAtMillis = 1000L, serverVersion = 1L, payload = "LocalOld")
        val newerRemote = VersionedRecord("goal_1", updatedAtMillis = 2000L, serverVersion = 2L, payload = "RemoteNew")

        val winner = SyncConflictResolver.resolveConflict(olderLocal, newerRemote)
        assertEquals("RemoteNew", winner.payload)
    }

    @Test
    fun `workspace RBAC allows OWNER and EDITOR to write but blocks VIEWER`() {
        assertTrue(SyncConflictResolver.canWriteFinanceRecords(WorkspaceRole.OWNER))
        assertTrue(SyncConflictResolver.canWriteFinanceRecords(WorkspaceRole.EDITOR))
        assertFalse(SyncConflictResolver.canWriteFinanceRecords(WorkspaceRole.VIEWER))
    }

    @Test
    fun `deduplicateByStableId merges duplicate IDs keeping latest modification`() {
        val items = listOf(
            VersionedRecord("txn_10", updatedAtMillis = 500L, serverVersion = 1L, payload = 1000.0),
            VersionedRecord("txn_10", updatedAtMillis = 900L, serverVersion = 2L, payload = 2500.0)
        )
        val deduplicated = SyncConflictResolver.deduplicateByStableId(items)
        assertEquals(1, deduplicated.size)
        assertEquals(2500.0, deduplicated.first().payload, 0.01)
    }
}
