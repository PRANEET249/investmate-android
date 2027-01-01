package com.investmate.app.ui.ads

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.investmate.app.domain.ads.AdConsentState
import com.investmate.app.domain.ads.AdPlacement
import com.investmate.app.domain.ads.AdPlacementPolicy
import com.investmate.app.domain.ads.AdRuntimeConfig

private const val OFFICIAL_TEST_NATIVE_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"

private fun buildAdRequest(personalizedAdsAllowed: Boolean): AdRequest {
    val requestBuilder = AdRequest.Builder()
    if (!personalizedAdsAllowed) {
        val extras = Bundle().apply { putString("npa", "1") }
        requestBuilder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
    }
    return requestBuilder.build()
}

@Composable
fun InvestMateBannerAdSlot(
    placement: AdPlacement,
    isAdFreeVerified: Boolean,
    adConfig: AdRuntimeConfig,
    consentState: AdConsentState,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!AdPlacementPolicy.isPlacementPermitted(placement, isAdFreeVerified, adConfig)) {
        return
    }

    var isBannerLoaded by remember(adConfig.bannerUnitId, adConfig.testMode) { mutableStateOf(false) }

    Column(
        modifier = if (isBannerLoaded) {
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1E293B))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                .padding(8.dp)
        } else {
            modifier.fillMaxWidth()
        },
        verticalArrangement = if (isBannerLoaded) Arrangement.spacedBy(6.dp) else Arrangement.Top
    ) {
        if (isBannerLoaded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (adConfig.testMode) "ADVERTISEMENT (TEST MODE)" else "ADVERTISEMENT",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    modifier = Modifier.clickable { onUpgradeClick() },
                    text = "All Pro Features Free",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        AndroidView(
            modifier = if (isBannerLoaded) {
                Modifier.fillMaxWidth().wrapContentHeight()
            } else {
                Modifier.fillMaxWidth().height(1.dp)
            },
            factory = { context ->
                AdView(context).apply {
                    setAdSize(AdaptiveBannerAdHelper.resolveLargeAdaptiveAdSize(context))
                    adUnitId = if (adConfig.testMode) {
                        AdRuntimeConfig.OFFICIAL_TEST_BANNER_UNIT_ID
                    } else {
                        adConfig.bannerUnitId
                    }
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            isBannerLoaded = true
                        }
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isBannerLoaded = false
                        }
                    }
                    loadAd(buildAdRequest(consentState.personalizedAdsAllowed))
                }
            }
        )
    }
}

@Composable
fun InvestMateNewsNativeAdCard(
    isAdFreeVerified: Boolean,
    adConfig: AdRuntimeConfig,
    consentState: AdConsentState
) {
    if (!AdPlacementPolicy.isPlacementPermitted(AdPlacement.NEWS_NATIVE, isAdFreeVerified, adConfig)) {
        return
    }

    val context = LocalContext.current
    var loadedNativeAd by remember(adConfig.nativeUnitId, adConfig.testMode) { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(adConfig.nativeUnitId, adConfig.testMode, consentState.personalizedAdsAllowed) {
        var active = true
        val targetUnitId = if (adConfig.testMode) OFFICIAL_TEST_NATIVE_UNIT_ID else adConfig.nativeUnitId

        val loader = AdLoader.Builder(context, targetUnitId)
            .forNativeAd { nativeAd ->
                if (!active) {
                    nativeAd.destroy()
                } else {
                    loadedNativeAd?.destroy()
                    loadedNativeAd = nativeAd
                }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (active) loadedNativeAd = null
                }
            })
            .build()

        loader.loadAd(buildAdRequest(consentState.personalizedAdsAllowed))

        onDispose {
            active = false
            loadedNativeAd?.destroy()
            loadedNativeAd = null
        }
    }

    val nativeAd = loadedNativeAd ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF172033))
            .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (adConfig.testMode) "SPONSORED • TEST AD" else "SPONSORED",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary
            )
            Text(
                text = "Ad",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
            )
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth().wrapContentHeight(),
            factory = { ctx ->
                val dp = ctx.resources.displayMetrics.density
                val adView = NativeAdView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                val container = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                val headlineTv = TextView(ctx).apply {
                    setTextColor(AndroidColor.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTypeface(null, Typeface.BOLD)
                }
                val bodyTv = TextView(ctx).apply {
                    setTextColor(AndroidColor.parseColor("#CBD5E1"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setPadding(0, (4 * dp).toInt(), 0, (8 * dp).toInt())
                }
                val ctaBtn = android.widget.Button(ctx).apply {
                    setTextColor(AndroidColor.parseColor("#0F172A"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setTypeface(null, Typeface.BOLD)
                    isAllCaps = false
                    background = GradientDrawable().apply {
                        setColor(AndroidColor.parseColor("#10B981"))
                        cornerRadius = 8f * dp
                    }
                    setPadding((14 * dp).toInt(), (6 * dp).toInt(), (14 * dp).toInt(), (6 * dp).toInt())
                }

                container.addView(headlineTv)
                container.addView(bodyTv)
                container.addView(ctaBtn)
                adView.addView(container)
                adView.headlineView = headlineTv
                adView.bodyView = bodyTv
                adView.callToActionView = ctaBtn
                adView
            },
            update = { adView ->
                (adView.headlineView as? TextView)?.text = nativeAd.headline.orEmpty()
                val bodyView = adView.bodyView as? TextView
                if (nativeAd.body.isNullOrBlank()) {
                    bodyView?.visibility = android.view.View.GONE
                } else {
                    bodyView?.visibility = android.view.View.VISIBLE
                    bodyView?.text = nativeAd.body
                }
                val ctaView = adView.callToActionView as? android.widget.Button
                if (nativeAd.callToAction.isNullOrBlank()) {
                    ctaView?.visibility = android.view.View.GONE
                } else {
                    ctaView?.visibility = android.view.View.VISIBLE
                    ctaView?.text = nativeAd.callToAction
                }
                adView.setNativeAd(nativeAd)
            }
        )
    }
}