package com.investmate.app.data.remote

import com.investmate.app.domain.mf.MfProgressiveReport
import com.investmate.app.domain.mf.MfSchemeSearchItem
import com.investmate.app.domain.mf.MutualFundReportAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class MutualFundReportService {

    companion object {
        private const val BASE_URL = "https://api.mfapi.in/mf"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 12_000
        private const val MAX_BYTES = 3 * 1024 * 1024 // 3 MB cap for 5Y+ daily NAV series
        private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L // 6 hours
    }

    suspend fun searchSchemes(query: String): Result<List<MfSchemeSearchItem>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())

        try {
            val primary = fetchSearchOnce(clean)
            if (primary.isNotEmpty()) return@withContext Result.success(primary)

            // Fallback: try first 2-3 meaningful words if user's custom name has extra words
            val words = clean.split(Regex("\\s+")).filter { it.length >= 2 }
            if (words.size > 2) {
                val shortened = words.take(3).joinToString(" ")
                val retry = fetchSearchOnce(shortened)
                if (retry.isNotEmpty()) return@withContext Result.success(retry)
            }
            if (words.size >= 2) {
                val twoWords = words.take(2).joinToString(" ")
                return@withContext Result.success(fetchSearchOnce(twoWords))
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchProgressiveReport(
        schemeCode: String,
        cacheRootDir: File,
        forceRefresh: Boolean = false
    ): Result<MfProgressiveReport> = withContext(Dispatchers.IO) {
        val cleanCode = schemeCode.trim()
        if (cleanCode.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("No AMFI scheme code selected."))
        }

        val cacheDir = File(cacheRootDir, "mf_reports").apply { mkdirs() }
        val cacheFile = File(cacheDir, "scheme_${cleanCode}.json")

        val hasFreshCache = cacheFile.exists() && (System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS)
        if (!forceRefresh && hasFreshCache) {
            val cachedJson = cacheFile.readText(Charsets.UTF_8)
            val parsed = MutualFundReportAnalyzer.parseSchemeDetailJson(cachedJson, fromOfflineCache = true)
            if (parsed.isSuccess) return@withContext parsed
        }

        try {
            val liveJson = downloadHttps("$BASE_URL/$cleanCode")
            val parsed = MutualFundReportAnalyzer.parseSchemeDetailJson(liveJson, fromOfflineCache = false)
            if (parsed.isSuccess) {
                cacheFile.writeText(liveJson, Charsets.UTF_8)
                return@withContext parsed
            }
        } catch (e: Exception) {
            // Fall back to stale offline cache if phone has no internet
            if (cacheFile.exists()) {
                val cached = MutualFundReportAnalyzer.parseSchemeDetailJson(
                    cacheFile.readText(Charsets.UTF_8),
                    fromOfflineCache = true
                )
                if (cached.isSuccess) return@withContext cached
            }
            return@withContext Result.failure(IllegalStateException("Offline or MFapi unreachable: ${e.message}"))
        }

        Result.failure(IllegalStateException("Could not parse mutual fund history."))
    }

    private fun fetchSearchOnce(query: String): List<MfSchemeSearchItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val raw = downloadHttps("$BASE_URL/search?q=$encoded")
        return MutualFundReportAnalyzer.parseSearchResults(raw, limit = 15)
    }

    private fun downloadHttps(httpsUrl: String): String {
        val conn = (URL(httpsUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "InvestMate-Android/1.0")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) break
                    out.write(buf, 0, read)
                }
                return out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }
}