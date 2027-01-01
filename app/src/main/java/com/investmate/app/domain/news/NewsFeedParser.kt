package com.investmate.app.domain.news

import com.investmate.app.data.local.entity.NewsArticleEntity
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

typealias JsonObj = Map<String, Any?>

data class RemoteNewsArticle(
    val articleId: String,
    val headline: String,
    val summary: String,
    val fullBody: String,
    val category: String,
    val language: String,
    val author: String,
    val sourceName: String,
    val sourceUrl: String,
    val imageUrl: String,
    val isFeatured: Boolean,
    val publishTimestamp: Long
)

data class RemoteNewsManifest(
    val feedVersion: Int,
    val articles: List<RemoteNewsArticle>
)

data class NewsMergeResult(
    val mergedEntities: List<NewsArticleEntity>,
    val newCount: Int,
    val updatedCount: Int,
    val preservedBookmarkCount: Int
)

object NewsFeedParser {

    fun isSafeHttpsUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > 10 && !trimmed.contains(" ")
    }

    fun sanitizeHttpsUrl(url: String): String {
        val trimmed = url.trim()
        return if (isSafeHttpsUrl(trimmed)) trimmed else ""
    }

    fun buildDeterministicGuideId(headline: String): String {
        val seed = headline.trim().lowercase(Locale.US)
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "guide_${hex.take(12)}"
    }

    fun parseTimestamp(rawDate: String?, fallbackMillis: Long): Long {
        val trimmed = rawDate?.trim().orEmpty()
        if (trimmed.isEmpty()) return fallbackMillis
        trimmed.toLongOrNull()?.let { numeric ->
            return if (numeric > 100_000_000_000L) numeric else numeric * 1000L
        }

        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = true
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(trimmed)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return fallbackMillis
    }

    fun parseHostedNewsJson(rawJson: String, nowMillis: Long = System.currentTimeMillis()): Result<RemoteNewsManifest> {
        return try {
            val cleaned = rawJson.removePrefix("﻿").trim()
            if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Hosted guides JSON is empty."))
            val root = SimpleJsonReader(cleaned).readObject()
            val feedVersion = root.int("feedVersion", 1)

            val articles = root.objList("articles").mapNotNull { item ->
                val headline = item.str("headline").trim()
                val summary = item.str("summary").trim()
                if (headline.isEmpty()) return@mapNotNull null

                val rawId = item.str("articleId").trim()
                val articleId = if (rawId.isNotEmpty()) rawId else buildDeterministicGuideId(headline)
                val fullBody = item.str("fullBody").trim().ifEmpty { summary }
                val lang = item.str("language", "EN").trim().uppercase(Locale.US)
                val ts = parseTimestamp(item.rawStrOrNum("publishTimestamp"), nowMillis)

                RemoteNewsArticle(
                    articleId = articleId,
                    headline = headline,
                    summary = summary.ifEmpty { fullBody.take(160) },
                    fullBody = fullBody,
                    category = item.str("category", "PERSONAL_FINANCE").trim().uppercase(Locale.US),
                    language = if (lang == "HI") "HI" else "EN",
                    author = item.str("author", "InvestMate Editorial").trim(),
                    sourceName = item.str("sourceName", "InvestMate").trim(),
                    sourceUrl = sanitizeHttpsUrl(item.str("sourceUrl")),
                    imageUrl = sanitizeHttpsUrl(item.str("imageUrl")),
                    isFeatured = item.bool("isFeatured", false),
                    publishTimestamp = ts
                )
            }

            Result.success(
                RemoteNewsManifest(
                    feedVersion = feedVersion,
                    articles = articles
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Failed to parse news.json: ${e.message}"))
        }
    }

    fun mergePreservingUserState(
        existingById: Map<String, NewsArticleEntity>,
        incoming: List<RemoteNewsArticle>
    ): NewsMergeResult {
        var newCount = 0
        var updatedCount = 0
        var preservedBookmarks = 0

        val uniqueIncoming = LinkedHashMap<String, RemoteNewsArticle>()
        for (item in incoming) {
            uniqueIncoming[item.articleId] = item
        }

        val merged = uniqueIncoming.values.map { item ->
            val existing = existingById[item.articleId]
            if (existing == null) {
                newCount += 1
            } else {
                updatedCount += 1
                if (existing.isBookmarked) preservedBookmarks += 1
            }
            NewsArticleEntity(
                articleId = item.articleId,
                headline = item.headline,
                summary = item.summary,
                fullBody = item.fullBody,
                category = item.category,
                language = item.language,
                author = item.author,
                sourceName = item.sourceName,
                sourceUrl = item.sourceUrl,
                imageUrl = item.imageUrl,
                isFeatured = item.isFeatured,
                isPublished = true,
                publishTimestamp = item.publishTimestamp,
                viewCount = existing?.viewCount ?: 0,
                bookmarkCount = existing?.bookmarkCount ?: 0,
                isBookmarked = existing?.isBookmarked ?: false
            )
        }

        return NewsMergeResult(
            mergedEntities = merged,
            newCount = newCount,
            updatedCount = updatedCount,
            preservedBookmarkCount = preservedBookmarks
        )
    }

    private fun JsonObj.str(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun JsonObj.rawStrOrNum(key: String): String? =
        when (val v = this[key]) {
            is String -> v
            is Number -> v.toLong().toString()
            else -> null
        }

    private fun JsonObj.int(key: String, default: Int = 0): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun JsonObj.bool(key: String, default: Boolean = false): Boolean =
        (this[key] as? Boolean) ?: default

    @Suppress("UNCHECKED_CAST")
    private fun JsonObj.objList(key: String): List<JsonObj> =
        (this[key] as? List<*>)?.mapNotNull { it as? JsonObj } ?: emptyList()

    private class SimpleJsonReader(private val input: String) {
        private var pos = 0

        fun readObject(): JsonObj {
            skipWs()
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWs()
                val key = readString()
                skipWs()
                expect(':')
                val value = readValue()
                map[key] = value
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun readArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWs()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun readValue(): Any? {
            skipWs()
            return when (val c = peek()) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> { expectLit("true"); true }
                'f' -> { expectLit("false"); false }
                'n' -> { expectLit("null"); null }
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected '$c' at $pos")
            }
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val c = input[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun readNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun expect(ch: Char) {
            if (pos >= input.length || input[pos] != ch) throw IllegalArgumentException("Expected '$ch' at $pos")
            pos++
        }

        private fun expectLit(lit: String) {
            if (!input.startsWith(lit, pos)) throw IllegalArgumentException("Expected '$lit' at $pos")
            pos += lit.length
        }

        private fun skipWs() {
            while (pos < input.length && input[pos] <= ' ') pos++
        }

        private fun peek(): Char = if (pos < input.length) input[pos] else ' '
    }
}