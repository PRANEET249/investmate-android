package com.investmate.app.ui.ads

import android.content.Context
import android.os.Bundle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.investmate.app.domain.ads.InterstitialAdPolicy

object AdaptiveBannerAdHelper {

    fun buildAdRequest(personalizedAdsAllowed: Boolean): AdRequest {
        val builder = AdRequest.Builder()
        if (!personalizedAdsAllowed) {
            val extras = Bundle().apply { putString("npa", "1") }
            builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
        }
        return builder.build()
    }

    fun resolveLargeAdaptiveAdSize(context: Context, horizontalPaddingDp: Int = 32): AdSize {
        val metrics = context.resources.displayMetrics
        val adWidthDp = InterstitialAdPolicy.computeAdaptiveBannerWidthDp(
            screenWidthPx = metrics.widthPixels,
            density = metrics.density,
            horizontalPaddingDp = horizontalPaddingDp
        )
        return try {
            val method = AdSize::class.java.getMethod(
                "getLargeAnchoredAdaptiveBannerAdSize",
                Context::class.java,
                Int::class.javaPrimitiveType
            )
            method.invoke(null, context, adWidthDp) as AdSize
        } catch (_: Throwable) {
            @Suppress("DEPRECATION")
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
        }
    }
}

@Composable
fun LargeAnchoredAdaptiveBanner(
    adUnitId: String,
    personalizedAdsAllowed: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val adSize = remember(context) {
        AdaptiveBannerAdHelper.resolveLargeAdaptiveAdSize(context)
    }
    val reservedHeightDp = remember(adSize, context) {
        val px = adSize.getHeightInPixels(context)
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        (px / density).toInt().coerceAtLeast(50).dp
    }
    val adView = remember(adUnitId, personalizedAdsAllowed, adSize) {
        AdView(context).apply {
            setAdSize(adSize)
            this.adUnitId = adUnitId
            loadAd(AdaptiveBannerAdHelper.buildAdRequest(personalizedAdsAllowed))
        }
    }

    DisposableEffect(adView) {
        onDispose { adView.destroy() }
    }

    AndroidView(
        factory = { adView },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = reservedHeightDp)
    )
}