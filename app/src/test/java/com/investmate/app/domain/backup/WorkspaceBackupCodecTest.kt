package com.investmate.app.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceBackupCodecTest {

    @Test
    fun `encode and decode round-trips all workspace records including Hindi and special chars`() {
        val original = WorkspaceBackupPayload(
            workspaceName = "Family \"Core\" Vault",
            exportedAtMillis = 1733290000000L,
            goals = listOf(
                BackupGoalItem("g1", "Child Education", "बच्चों की शिक्षा", "EDUCATION", 2500000.0, 450000.0, 1893456000000L)
            ),
            investments = listOf(
                BackupInvestmentItem("i1", "Parag Parikh Flexi Cap", "MUTUAL_FUND", 100000.0, 134500.5, 14.2, 1733290000000L)
            ),
            liabilities = listOf(
                BackupLiabilityItem("l1", "SBI Home Loan", "HOME_LOAN", 3500000.0, 2950000.0, 31200.0, 8.5, 1733290000000L)
            ),
            transactions = listOf(
                BackupTransactionItem("t1", "EMI: SBI (Principal ₹10,304)", "EMI_PAYMENT", "HOME_LOAN", 31200.0, 1733290000000L, "l1")
            ),
            snapshots = listOf(
                BackupSnapshotItem("s1", 134500.5, 2950000.0, -2815499.5, "Dec 26", 1733290000000L)
            )
        )

        val json = WorkspaceBackupCodec.encode(original)
        val decoded = WorkspaceBackupCodec.decode(json).getOrThrow()

        assertEquals(original.workspaceName, decoded.workspaceName)
        assertEquals(5, decoded.totalRecords)
        assertEquals("बच्चों की शिक्षा", decoded.goals.first().titleHindi)
        assertEquals(134500.5, decoded.investments.first().currentValue, 0.001)
        assertEquals(2950000.0, decoded.liabilities.first().outstandingAmount, 0.001)
        assertEquals(-2815499.5, decoded.snapshots.first().netWorth, 0.001)
    }

    @Test
    fun `decode rejects unsupported schema version`() {
        val badVersion = """{"schemaVersion": 99, "appName": "InvestMate", "workspaceName": "Test", "exportedAtMillis": 1}"""
        val result = WorkspaceBackupCodec.decode(badVersion)
        assertTrue(result.isFailure)
    }

    @Test
    fun `decode rejects corrupted or non-InvestMate JSON`() {
        assertTrue(WorkspaceBackupCodec.decode("not json").isFailure)
        val foreignJson = """{"schemaVersion": 1, "appName": "OtherApp", "workspaceName": "X", "exportedAtMillis": 1}"""
        assertTrue(WorkspaceBackupCodec.decode(foreignJson).isFailure)
    }

    @Test
    fun `decode handles empty arrays cleanly`() {
        val emptyBackup = WorkspaceBackupPayload(
            workspaceName = "Fresh",
            exportedAtMillis = 100L,
            goals = emptyList(),
            investments = emptyList(),
            liabilities = emptyList(),
            transactions = emptyList(),
            snapshots = emptyList()
        )
        val decoded = WorkspaceBackupCodec.decode(WorkspaceBackupCodec.encode(emptyBackup)).getOrThrow()
        assertEquals(0, decoded.totalRecords)
    }
}