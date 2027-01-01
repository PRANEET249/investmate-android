package com.investmate.app.data.repository

import com.investmate.app.data.local.dao.FinanceDao
import com.investmate.app.data.local.dao.IntegrationDao
import com.investmate.app.data.local.entity.ExternalConsentEntity
import com.investmate.app.data.local.entity.ImportJobEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.data.remote.AmfiNavService
import com.investmate.app.data.remote.AmfiSearchOutcome
import com.investmate.app.domain.integrations.AmfiNavRecord
import com.investmate.app.domain.integrations.StatementParseResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToLong

class IntegrationRepository(
    private val integrationDao: IntegrationDao,
    private val financeDao: FinanceDao,
    private val amfiNavService: AmfiNavService
) {
    fun observeImportJobs(workspaceId: String): Flow<List<ImportJobEntity>> =
        integrationDao.observeImportJobs(workspaceId)

    fun observeConsents(workspaceId: String): Flow<List<ExternalConsentEntity>> =
        integrationDao.observeConsents(workspaceId)

    suspend fun searchAmfiSchemes(query: String): AmfiSearchOutcome =
        amfiNavService.searchLiveAmfiNavs(query)

    suspend fun commitParsedStatement(
        workspaceId: String,
        fileName: String,
        parsed: StatementParseResult
    ): ImportJobEntity = withContext(Dispatchers.IO) {
        val existingInvNames = integrationDao.getExistingInvestmentNamesLower(workspaceId).toMutableSet()
        val existingTxnKeys = integrationDao.getExistingTransactionKeys(workspaceId).toMutableSet()

        var imported = 0
        var skipped = 0

        parsed.holdings.forEach { row ->
            val key = row.name.trim().lowercase()
            if (key in existingInvNames) {
                skipped++
            } else {
                existingInvNames.add(key)
                financeDao.insertOrUpdateInvestment(
                    InvestmentEntity(
                        investmentId = "imp_inv_${UUID.randomUUID().toString().take(8)}",
                        workspaceId = workspaceId,
                        name = row.name,
                        category = row.category,
                        investedAmount = row.investedAmount,
                        currentValue = row.currentValue,
                        interestRate = row.interestRate
                    )
                )
                imported++
            }
        }

        parsed.transactions.forEach { row ->
            val key = "${row.title.trim().lowercase()}|${row.amount.roundToLong()}"
            if (key in existingTxnKeys) {
                skipped++
            } else {
                existingTxnKeys.add(key)
                financeDao.insertTransaction(
                    TransactionEntity(
                        transactionId = "imp_txn_${UUID.randomUUID().toString().take(8)}",
                        workspaceId = workspaceId,
                        title = row.title,
                        type = row.type,
                        category = row.category,
                        amount = row.amount
                    )
                )
                imported++
            }
        }

        val sourceType = when {
            parsed.holdings.isNotEmpty() && parsed.transactions.isNotEmpty() -> "MIXED_CSV"
            parsed.holdings.isNotEmpty() -> "HOLDINGS_CSV"
            else -> "TRANSACTIONS_CSV"
        }

        val job = ImportJobEntity(
            jobId = "job_${UUID.randomUUID().toString().take(8)}",
            workspaceId = workspaceId,
            sourceType = sourceType,
            fileName = fileName,
            importedCount = imported,
            skippedDuplicates = skipped,
            status = if (imported > 0) "COMPLETED" else "NO_NEW_RECORDS"
        )
        integrationDao.insertImportJob(job)
        job
    }

    suspend fun addFundFromAmfi(
        workspaceId: String,
        record: AmfiNavRecord,
        units: Double,
        investedAmount: Double
    ): ImportJobEntity = withContext(Dispatchers.IO) {
        val currentValue = units * record.nav
        val fullName = buildString {
            append(record.schemeName)
            if (record.plan.isNotBlank()) append(" - ${record.plan}")
            if (record.option.isNotBlank()) append(" (${record.option})")
        }
        financeDao.insertOrUpdateInvestment(
            InvestmentEntity(
                investmentId = "amfi_${record.schemeCode}_${UUID.randomUUID().toString().take(4)}",
                workspaceId = workspaceId,
                name = fullName,
                category = "MUTUAL_FUND",
                investedAmount = investedAmount,
                currentValue = currentValue,
                interestRate = 12.0
            )
        )
        val job = ImportJobEntity(
            jobId = "job_${UUID.randomUUID().toString().take(8)}",
            workspaceId = workspaceId,
            sourceType = "AMFI_NAV_SYNC",
            fileName = "Scheme #${record.schemeCode} (NAV ₹${record.nav})",
            importedCount = 1,
            skippedDuplicates = 0,
            status = "COMPLETED"
        )
        integrationDao.insertImportJob(job)
        job
    }

    suspend fun createAaConsentDraft(
        workspaceId: String,
        providerName: String,
        fiTypes: String,
        validityDays: Int = 90
    ): ExternalConsentEntity = withContext(Dispatchers.IO) {
        val expiresAt = System.currentTimeMillis() + (validityDays.toLong() * 86_400_000L)
        val consent = ExternalConsentEntity(
            consentId = "aa_${UUID.randomUUID().toString().take(8)}",
            workspaceId = workspaceId,
            providerName = providerName,
            fiTypes = fiTypes,
            status = "PENDING",
            expiresAtMillis = expiresAt
        )
        integrationDao.upsertConsent(consent)
        consent
    }

    suspend fun revokeAaConsent(consentId: String) = withContext(Dispatchers.IO) {
        integrationDao.revokeConsent(consentId)
    }
}