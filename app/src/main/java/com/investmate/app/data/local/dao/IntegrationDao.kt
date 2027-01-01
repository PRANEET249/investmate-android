package com.investmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.investmate.app.data.local.entity.ExternalConsentEntity
import com.investmate.app.data.local.entity.ImportJobEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IntegrationDao {
    @Query("SELECT * FROM import_jobs WHERE workspaceId = :workspaceId ORDER BY importedAtMillis DESC")
    fun observeImportJobs(workspaceId: String): Flow<List<ImportJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImportJob(job: ImportJobEntity)

    @Query("SELECT * FROM external_consents WHERE workspaceId = :workspaceId ORDER BY updatedAtMillis DESC")
    fun observeConsents(workspaceId: String): Flow<List<ExternalConsentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsent(consent: ExternalConsentEntity)

    @Query("UPDATE external_consents SET status = 'REVOKED', updatedAtMillis = :updatedAt WHERE consentId = :consentId")
    suspend fun revokeConsent(consentId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT LOWER(name) FROM investments WHERE workspaceId = :workspaceId")
    suspend fun getExistingInvestmentNamesLower(workspaceId: String): List<String>

    @Query("SELECT LOWER(title) || '|' || CAST(ROUND(amount) AS TEXT) FROM transactions WHERE workspaceId = :workspaceId")
    suspend fun getExistingTransactionKeys(workspaceId: String): List<String>
}