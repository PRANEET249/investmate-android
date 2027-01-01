package com.investmate.app.data.remote

import com.investmate.app.domain.news.NewsFeedParser
import com.investmate.app.domain.news.RemoteNewsArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class RemoteNewsFetchOutcome(
    val articles: List<RemoteNewsArticle>,
    val error: String? = null
)

class RemoteNewsFeedService {

    companion object {
        // Paste your live GitHub Pages or Firebase Hosting news.json HTTPS URL here once deployed,
        // e.g. "https://<username>.github.io/investmate-site/news.json"
        const val DEFAULT_HOSTED_NEWS_URL = "https://praneet249.github.io/news.json"

        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 8_000
        private const val MAX_RESPONSE_BYTES = 1_048_576 // 1 MB safety cap
    }

    suspend fun fetchHostedGuides(
        hostedNewsUrl: String = DEFAULT_HOSTED_NEWS_URL
    ): RemoteNewsFetchOutcome = withContext(Dispatchers.IO) {
        val cleanUrl = NewsFeedParser.sanitizeHttpsUrl(hostedNewsUrl)
        if (cleanUrl.isEmpty()) {
            return@withContext RemoteNewsFetchOutcome(articles = emptyList(), error = null)
        }

        try {
            val rawJson = downloadHttpsJson(cleanUrl)
            val parsed = NewsFeedParser.parseHostedNewsJson(rawJson)
            parsed.fold(
                onSuccess = { manifest ->
                    RemoteNewsFetchOutcome(articles = manifest.articles, error = null)
                },
                onFailure = { err ->
                    RemoteNewsFetchOutcome(articles = emptyList(), error = err.message)
                }
            )
        } catch (e: Exception) {
            RemoteNewsFetchOutcome(articles = emptyList(), error = e.message ?: "Network unavailable")
        }
    }

    private fun downloadHttpsJson(httpsUrl: String): String {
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
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_RESPONSE_BYTES) break
                    out.write(buffer, 0, read)
                }
                return out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }
}