package com.investmate.app.core.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.investmate.app.domain.ads.InterstitialAdPolicy
import com.investmate.app.ui.ads.AdaptiveBannerAdHelper

class InterstitialAdManager(
    private val prefs: SharedPreferences
) {
    companion object {
        private const val KEY_LAST_SHOWN_MS = "admob_last_interstitial_ms"
    }

    private var loadedAd: InterstitialAd? = null
    private var isLoading: Boolean = false
    private var shownInSession: Int = 0

    fun preload(
        context: Context,
        adUnitId: String,
        personalizedAdsAllowed: Boolean
    ) {
        if (loadedAd != null || isLoading || adUnitId.isBlank()) return
        isLoading = true
        val request = AdaptiveBannerAdHelper.buildAdRequest(personalizedAdsAllowed)
        InterstitialAd.load(
            context.applicationContext,
            adUnitId,
            request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    loadedAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadedAd = null
                    isLoading = false
                }
            }
        )
    }

    fun showIfEligible(
        context: Context,
        adsEnabled: Boolean,
        adUnitId: String,
        personalizedAdsAllowed: Boolean,
        onBeforeShow: () -> Unit = {},
        onComplete: () -> Unit
    ) {
        val now = System.currentTimeMillis()
        val lastShown = prefs.getLong(KEY_LAST_SHOWN_MS, 0L)
        val eligible = InterstitialAdPolicy.shouldShowInterstitial(
            adsEnabled = adsEnabled,
            lastShownAtMillis = lastShown,
            nowMillis = now,
            shownCountInSession = shownInSession
        )

        val activity = context.findActivity()
        val adToShow = loadedAd

        if (!eligible || activity == null || adToShow == null) {
            if (adsEnabled && loadedAd == null) {
                preload(context, adUnitId, personalizedAdsAllowed)
            }
            onComplete()
            return
        }

        adToShow.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                prefs.edit().putLong(KEY_LAST_SHOWN_MS, System.currentTimeMillis()).apply()
                shownInSession += 1
                loadedAd = null
            }

            override fun onAdDismissedFullScreenContent() {
                onComplete()
                preload(context, adUnitId, personalizedAdsAllowed)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loadedAd = null
                onComplete()
            }
        }

        onBeforeShow()
        adToShow.show(activity)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}