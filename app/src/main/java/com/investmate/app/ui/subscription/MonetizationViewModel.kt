package com.investmate.app.ui.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.AdConfigEntity
import com.investmate.app.data.repository.MonetizationRepository
import com.investmate.app.domain.ads.AdConsentState
import com.investmate.app.domain.ads.AdRuntimeConfig
import com.investmate.app.domain.monetization.BillingCycle
import com.investmate.app.domain.monetization.EntitlementEngine
import com.investmate.app.domain.monetization.SubscriptionTier
import com.investmate.app.domain.monetization.UserEntitlements
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MonetizationViewModel(
    private val repository: MonetizationRepository
) : ViewModel() {

    private val _entitlements = MutableStateFlow(
        EntitlementEngine.evaluate("FREE", "NONE", "ACTIVE", false, 0L)
    )
    val entitlements: StateFlow<UserEntitlements> = _entitlements.asStateFlow()

    private val _adConfig = MutableStateFlow(AdRuntimeConfig())
    val adConfig: StateFlow<AdRuntimeConfig> = _adConfig.asStateFlow()

    private val _adConsent = MutableStateFlow(AdConsentState())
    val adConsent: StateFlow<AdConsentState> = _adConsent.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var activeUserId: String = "user_rohan_123"

    fun initialize(userId: String) {
        activeUserId = userId
        viewModelScope.launch {
            repository.initializeDefaults(userId)

            launch {
                repository.observeSubscription(userId).collectLatest { sub ->
                    if (sub != null) {
                        _entitlements.value = EntitlementEngine.evaluate(
                            tierCode = sub.tierCode,
                            billingCycleCode = sub.billingCycle,
                            status = sub.status,
                            adFreeVerifiedByServer = sub.adFreeVerifiedByServer,
                            expiresAtMillis = sub.expiresAtMillis
                        )
                    }
                }
            }

            launch {
                repository.observeAdConfig().collectLatest { entity ->
                    if (entity != null) {
                        _adConfig.value = AdRuntimeConfig(
                            provider = entity.provider,
                            adsEnabled = entity.adsEnabled,
                            testMode = entity.testMode,
                            bannerUnitId = entity.bannerUnitId,
                            nativeUnitId = entity.nativeUnitId,
                            dashboardBannerEnabled = entity.dashboardBannerEnabled,
                            newsNativeEnabled = entity.newsNativeEnabled,
                            newsAdFrequency = entity.newsAdFrequency
                        )
                    }
                }
            }

            launch {
                repository.observeAdConsent(userId).collectLatest { consent ->
                    if (consent != null) {
                        _adConsent.value = AdConsentState(
                            personalizedAdsAllowed = consent.personalizedAdsAllowed,
                            umpStatus = consent.umpStatus
                        )
                    }
                }
            }
        }
    }

    fun selectAndVerifyPlan(tier: SubscriptionTier, cycle: BillingCycle) {
        viewModelScope.launch {
            val verified = repository.verifyAndActivatePlan(activeUserId, tier, cycle)
            _statusMessage.value = if (verified.adFreeVerifiedByServer) {
                "Verified ${verified.tierCode} (${verified.billingCycle}) — Ad-Free active!"
            } else {
                "Active Plan: Free Forever (Supported by non-intrusive ads)"
            }
        }
    }

    fun simulateExpiry() {
        viewModelScope.launch {
            repository.simulateSubscriptionExpiry(activeUserId)
            _statusMessage.value = "Subscription expired. All your financial records remain intact; Free-tier ads reinstated."
        }
    }

    fun updateConsent(personalizedAllowed: Boolean) {
        viewModelScope.launch {
            repository.updateConsent(activeUserId, personalizedAllowed)
        }
    }

    fun updateAdminAdConfig(updated: AdRuntimeConfig) {
        viewModelScope.launch {
            repository.saveAdminAdConfig(
                AdConfigEntity(
                    configKey = "default",
                    provider = updated.provider,
                    adsEnabled = updated.adsEnabled,
                    testMode = updated.testMode,
                    bannerUnitId = updated.bannerUnitId,
                    nativeUnitId = updated.nativeUnitId,
                    dashboardBannerEnabled = updated.dashboardBannerEnabled,
                    newsNativeEnabled = updated.newsNativeEnabled,
                    newsAdFrequency = updated.newsAdFrequency.coerceIn(2, 10)
                )
            )
            _statusMessage.value = "Advertising configuration saved."
        }
    }

    class Factory(private val repository: MonetizationRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MonetizationViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MonetizationViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
