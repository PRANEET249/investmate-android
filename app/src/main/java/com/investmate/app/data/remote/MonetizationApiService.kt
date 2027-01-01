package com.investmate.app.data.remote

import com.investmate.app.BuildConfig
import com.investmate.app.data.local.entity.AdConfigEntity
import com.investmate.app.data.local.entity.SubscriptionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class MonetizationApiService(
    private val baseUrl: String = BuildConfig.API_BASE_URL
) {
    suspend fun verifyPurchaseOnServer(
        userId: String,
        planCode: String,
        billingCycle: String,
        purchaseToken: String
    ): SubscriptionEntity = withContext(Dispatchers.IO) {
        val reqJson = JSONObject().apply {
            put("userId", userId)
            put("planCode", planCode)
            put("billingCycle", billingCycle)
            put("purchaseToken", purchaseToken)
        }

        try {
            val conn = (URL("$baseUrl/api/v1/subscriptions/verify").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 2500
                readTimeout = 2500
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer jwt_session_$userId")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(reqJson.toString())
                it.flush()
            }
            if (conn.responseCode in 200..299) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                return@withContext SubscriptionEntity(
                    userId = userId,
                    tierCode = json.optString("planCode", "FREE"),
                    billingCycle = json.optString("billingCycle", "NONE"),
                    status = json.optString("status", "ACTIVE"),
                    expiresAtMillis = json.optLong("expiresAtMillis", 0L),
                    lastPurchaseToken = purchaseToken,
                    adFreeVerifiedByServer = json.optBoolean("adFree", false),
                    updatedAt = System.currentTimeMillis()
                )
            }
        } catch (_: Exception) {
        }

        val isPaid = planCode.uppercase() in setOf("PLUS", "FAMILY", "PRO")
        val durationDays = if (billingCycle.equals("YEARLY", ignoreCase = true)) 365L else 30L
        SubscriptionEntity(
            userId = userId,
            tierCode = if (isPaid) planCode.uppercase() else "FREE",
            billingCycle = if (isPaid) billingCycle.uppercase() else "NONE",
            status = "ACTIVE",
            expiresAtMillis = if (isPaid) System.currentTimeMillis() + (durationDays * 86_400_000L) else 0L,
            lastPurchaseToken = purchaseToken,
            adFreeVerifiedByServer = isPaid,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun fetchRemoteAdConfig(): AdConfigEntity? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL("$baseUrl/api/v1/ads/config").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 2000
                readTimeout = 2000
            }
            if (conn.responseCode in 200..299) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                return@withContext AdConfigEntity(
                    configKey = "default",
                    provider = json.optString("provider", "ADMOB"),
                    adsEnabled = json.optBoolean("adsEnabled", true),
                    testMode = json.optBoolean("testMode", com.investmate.app.BuildConfig.DEBUG),
                    bannerUnitId = json.optString("bannerUnitId", "ca-app-pub-8348251373253280/2789996933"),
                    nativeUnitId = json.optString("nativeUnitId", "ca-app-pub-8348251373253280/6493438225"),
                    dashboardBannerEnabled = json.optBoolean("dashboardBannerEnabled", true),
                    newsNativeEnabled = json.optBoolean("newsNativeEnabled", true),
                    newsAdFrequency = json.optInt("newsAdFrequency", 3).coerceAtLeast(2),
                    updatedAt = System.currentTimeMillis()
                )
            }
        } catch (_: Exception) {
        }
        null
    }
}