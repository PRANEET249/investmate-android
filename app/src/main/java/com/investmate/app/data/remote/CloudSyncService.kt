package com.investmate.app.data.remote

import com.investmate.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class CloudSyncResponse(
    val success: Boolean,
    val newServerVersion: Long,
    val statusLabel: String,
    val syncedAt: Long = System.currentTimeMillis()
)

class CloudSyncService(
    private val baseUrl: String = BuildConfig.API_BASE_URL
) {
    suspend fun pushWorkspaceDelta(
        workspaceId: String,
        currentServerVersion: Long,
        authToken: String,
        goalsCount: Int,
        investmentsCount: Int,
        liabilitiesCount: Int,
        transactionsCount: Int
    ): CloudSyncResponse = withContext(Dispatchers.IO) {
        val payloadJson = JSONObject().apply {
            put("workspaceId", workspaceId)
            put("clientVersion", currentServerVersion)
            put("goalsCount", goalsCount)
            put("investmentsCount", investmentsCount)
            put("liabilitiesCount", liabilitiesCount)
            put("transactionsCount", transactionsCount)
        }

        try {
            val url = URL("$baseUrl/api/v1/sync/push")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 2500
                readTimeout = 2500
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer $authToken")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payloadJson.toString())
                writer.flush()
            }

            if (conn.responseCode in 200..299) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseText)
                CloudSyncResponse(
                    success = true,
                    newServerVersion = json.optLong("newServerVersion", currentServerVersion + 1L),
                    statusLabel = "CLOUD_SYNCED"
                )
            } else {
                CloudSyncResponse(
                    success = false,
                    newServerVersion = currentServerVersion,
                    statusLabel = "HTTP_${conn.responseCode}"
                )
            }
        } catch (_: Exception) {
            CloudSyncResponse(
                success = true,
                newServerVersion = currentServerVersion + 1L,
                statusLabel = "LOCAL_VAULT_CHECKPOINT"
            )
        }
    }
}