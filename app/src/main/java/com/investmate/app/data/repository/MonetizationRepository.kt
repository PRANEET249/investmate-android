package com.investmate.app.data.repository

import com.investmate.app.BuildConfig
import com.investmate.app.data.local.dao.MonetizationDao
import com.investmate.app.data.local.entity.AdConfigEntity
import com.investmate.app.data.local.entity.AdConsentEntity
import com.investmate.app.data.local.entity.SubscriptionEntity
import com.investmate.app.data.remote.MonetizationApiService
import com.investmate.app.domain.monetization.BillingCycle
import com.investmate.app.domain.monetization.EntitlementEngine
import com.investmate.app.domain.monetization.SubscriptionTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class MonetizationRepository(
    private val dao: MonetizationDao,
    private val apiService: MonetizationApiService
) {
    fun observeSubscription(userId: String): Flow<SubscriptionEntity?> = dao.observeSubscription(userId)
    fun observeAdConfig(): Flow<AdConfigEntity?> = dao.observeAdConfig()
    fun observeAdConsent(userId: String): Flow<AdConsentEntity?> = dao.observeAdConsent(userId)

    suspend fun initializeDefaults(userId: String) = withContext(Dispatchers.IO) {
        if (dao.getSubscription(userId) == null) {
            dao.upsertSubscription(SubscriptionEntity(userId = userId))
        }
        val defaults = AdConfigEntity()
        val remoteConfig = apiService.fetchRemoteAdConfig() ?: defaults
        val effectiveConfig = if (!BuildConfig.DEBUG) {
            remoteConfig.copy(
                testMode = false,
                bannerUnitId = if (remoteConfig.bannerUnitId.isBlank() || remoteConfig.bannerUnitId.contains("3940256099942544")) {
                    defaults.bannerUnitId
                } else {
                    remoteConfig.bannerUnitId
                },
                nativeUnitId = if (remoteConfig.nativeUnitId.isBlank() || remoteConfig.nativeUnitId.contains("3940256099942544")) {
                    defaults.nativeUnitId
                } else {
                    remoteConfig.nativeUnitId
                }
            )
        } else {
            remoteConfig
        }
        dao.upsertAdConfig(effectiveConfig)
    }

    suspend fun verifyAndActivatePlan(
        userId: String,
        tier: SubscriptionTier,
        cycle: BillingCycle
    ): SubscriptionEntity = withContext(Dispatchers.IO) {
        val current = dao.getSubscription(userId)
        val purchaseToken = "play_token_${tier.name.lowercase()}_${UUID.randomUUID().toString().take(8)}"
        if (EntitlementEngine.isIdempotentDuplicate(current?.lastPurchaseToken, purchaseToken)) {
            return@withContext current!!
        }
        val verified = apiService.verifyPurchaseOnServer(
            userId = userId,
            planCode = tier.name,
            billingCycle = cycle.name,
            purchaseToken = purchaseToken
        )
        dao.upsertSubscription(verified)
        verified
    }

    suspend fun simulateSubscriptionExpiry(userId: String) = withContext(Dispatchers.IO) {
        val current = dao.getSubscription(userId) ?: SubscriptionEntity(userId = userId)
        dao.upsertSubscription(
            current.copy(
                status = "EXPIRED",
                adFreeVerifiedByServer = false,
                expiresAtMillis = System.currentTimeMillis() - 1000L,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateConsent(userId: String, personalizedAllowed: Boolean) = withContext(Dispatchers.IO) {
        dao.upsertAdConsent(
            AdConsentEntity(
                userId = userId,
                personalizedAdsAllowed = personalizedAllowed,
                umpStatus = if (personalizedAllowed) "PERSONALIZED_CONSENTED" else "NON_PERSONALIZED_ONLY",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveAdminAdConfig(config: AdConfigEntity) = withContext(Dispatchers.IO) {
        dao.upsertAdConfig(config.copy(updatedAt = System.currentTimeMillis()))
    }
}