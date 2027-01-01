package com.investmate.app.domain.news

import com.investmate.app.data.local.entity.NewsArticleEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsFeedParserTest {

    @Test
    fun `parseHostedNewsJson parses bilingual guides cleanly`() {
        val json = """
            {
              "feedVersion": 1,
              "articles": [
                {
                  "articleId": "guide_sip_2026",
                  "headline": "How to Review Your Mutual Fund SIP Annually",
                  "summary": "A 5-minute checklist for Indian investors.",
                  "fullBody": "Check expense ratio, overlap, and goal horizon once every year.",
                  "category": "MUTUAL_FUNDS",
                  "language": "EN",
                  "author": "InvestMate Desk",
                  "sourceName": "InvestMate",
                  "sourceUrl": "https://investmate.example.com/sip-guide",
                  "isFeatured": true,
                  "publishTimestamp": "2026-12-08T09:00:00Z"
                }
              ]
            }
        """.trimIndent()

        val manifest = NewsFeedParser.parseHostedNewsJson(json).getOrThrow()
        assertEquals(1, manifest.feedVersion)
        assertEquals(1, manifest.articles.size)
        assertEquals("guide_sip_2026", manifest.articles.first().articleId)
        assertTrue(manifest.articles.first().isFeatured)
    }

    @Test
    fun `parseHostedNewsJson drops insecure cleartext HTTP URLs`() {
        val json = """
            {
              "feedVersion": 1,
              "articles": [
                {
                  "headline": "Emergency Fund Basics",
                  "summary": "Keep 6 months of expenses liquid.",
                  "sourceUrl": "http://insecure.example.com/guide",
                  "imageUrl": "http://insecure.example.com/img.png"
                }
              ]
            }
        """.trimIndent()

        val article = NewsFeedParser.parseHostedNewsJson(json).getOrThrow().articles.first()
        assertEquals("", article.sourceUrl)
        assertEquals("", article.imageUrl)
        assertTrue(article.articleId.startsWith("guide_"))
    }

    @Test
    fun `buildDeterministicGuideId generates stable IDs for identical headlines`() {
        val id1 = NewsFeedParser.buildDeterministicGuideId("EMI Prepayment Math")
        val id2 = NewsFeedParser.buildDeterministicGuideId("  emi prepayment math  ")
        assertEquals(id1, id2)
        assertTrue(id1.startsWith("guide_"))
    }

    @Test
    fun `mergePreservingUserState keeps existing bookmarks and view counts intact`() {
        val existing = NewsArticleEntity(
            articleId = "guide_1",
            headline = "Old Headline",
            summary = "Old",
            fullBody = "Old",
            category = "TAX",
            language = "EN",
            author = "InvestMate",
            sourceName = "InvestMate",
            sourceUrl = "",
            imageUrl = "",
            isFeatured = false,
            isPublished = true,
            publishTimestamp = 100L,
            viewCount = 7,
            bookmarkCount = 1,
            isBookmarked = true
        )
        val incoming = listOf(
            RemoteNewsArticle(
                articleId = "guide_1",
                headline = "Updated Headline",
                summary = "New summary",
                fullBody = "New body",
                category = "TAX",
                language = "EN",
                author = "InvestMate",
                sourceName = "InvestMate",
                sourceUrl = "",
                imageUrl = "",
                isFeatured = true,
                publishTimestamp = 200L
            )
        )

        val merged = NewsFeedParser.mergePreservingUserState(mapOf(existing.articleId to existing), incoming)
        assertEquals(0, merged.newCount)
        assertEquals(1, merged.updatedCount)
        assertEquals(1, merged.preservedBookmarkCount)
        assertEquals("Updated Headline", merged.mergedEntities.first().headline)
        assertTrue(merged.mergedEntities.first().isBookmarked)
        assertEquals(7, merged.mergedEntities.first().viewCount)
    }

    @Test
    fun `parseTimestamp handles ISO-8601 dates and epoch timestamps`() {
        val iso = NewsFeedParser.parseTimestamp("2026-12-08T04:00:00Z", 0L)
        val epochSec = NewsFeedParser.parseTimestamp((iso / 1000L).toString(), 0L)
        assertEquals(iso, epochSec)
    }

    @Test
    fun `parseHostedNewsJson fails safely on empty or malformed JSON`() {
        assertTrue(NewsFeedParser.parseHostedNewsJson("").isFailure)
        assertTrue(NewsFeedParser.parseHostedNewsJson("{broken").isFailure)
    }
}