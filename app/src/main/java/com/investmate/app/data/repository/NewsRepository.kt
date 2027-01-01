package com.investmate.app.data.repository

import com.investmate.app.data.local.dao.NewsDao
import com.investmate.app.data.local.entity.NewsArticleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class NewsRepository(private val newsDao: NewsDao) {
    val publishedArticles: Flow<List<NewsArticleEntity>> = newsDao.getAllPublishedArticles()
    val featuredArticles: Flow<List<NewsArticleEntity>> = newsDao.getFeaturedArticles()
    val adminArticles: Flow<List<NewsArticleEntity>> = newsDao.getAllAdminArticles()

    suspend fun getArticleById(articleId: String): NewsArticleEntity? = withContext(Dispatchers.IO) {
        newsDao.getArticleById(articleId)
    }

    suspend fun toggleBookmark(articleId: String, currentStatus: Boolean) = withContext(Dispatchers.IO) {
        newsDao.updateBookmarkStatus(articleId, !currentStatus)
    }

    suspend fun incrementView(articleId: String) = withContext(Dispatchers.IO) {
        newsDao.incrementViewCount(articleId)
    }

    suspend fun saveArticle(
        articleId: String?,
        headline: String,
        summary: String,
        fullBody: String,
        category: String,
        language: String,
        author: String,
        sourceName: String,
        sourceUrl: String,
        isFeatured: Boolean,
        isPublished: Boolean
    ) = withContext(Dispatchers.IO) {
        val id = articleId ?: "news_${UUID.randomUUID().toString().take(8)}"
        val article = NewsArticleEntity(
            articleId = id,
            headline = headline,
            summary = summary,
            fullBody = fullBody,
            category = category,
            language = language,
            author = author,
            sourceName = sourceName,
            sourceUrl = sourceUrl,
            isFeatured = isFeatured,
            isPublished = isPublished,
            publishTimestamp = System.currentTimeMillis()
        )
        newsDao.insertOrUpdateArticle(article)
    }

    suspend fun deleteArticle(article: NewsArticleEntity) = withContext(Dispatchers.IO) {
        newsDao.deleteArticle(article)
    }

    suspend fun seedInitialNewsIfEmpty() = withContext(Dispatchers.IO) {
        // Seed initial mock articles if table is empty
        val sampleId = "news_sample_1"
        val hindiSampleId = "news_sample_hi_1"
        
        newsDao.insertOrUpdateArticle(
            NewsArticleEntity(
                articleId = sampleId,
                headline = "RBI Maintains Repo Rate at 6.5% for Steady Economic Growth",
                summary = "The Reserve Bank of India's Monetary Policy Committee has voted to keep the repo rate unchanged, supporting credit growth and moderating inflation.",
                fullBody = "The Reserve Bank of India (RBI) Governor announced today that the repo rate remains unchanged at 6.5%. This decision aims to balance inflationary pressures while ensuring liquidity in commercial banks. Home loan and auto loan borrowers will continue to experience stable EMI structures. Experts recommend continuing systematic investment plans (SIPs) without interruption.",
                category = "RBI Updates",
                language = "en",
                author = "InvestMate Editorial Desk",
                sourceName = "RBI Press Release",
                sourceUrl = "https://rbi.org.in",
                isFeatured = true,
                isPublished = true
            )
        )

        newsDao.insertOrUpdateArticle(
            NewsArticleEntity(
                articleId = hindiSampleId,
                headline = "आरबीआई ने रेपो रेट को 6.5% पर स्थिर रखा",
                summary = "भारतीय रिजर्व बैंक की मौद्रिक नीति समिति ने महंगाई को नियंत्रित रखने और विकास को बढ़ावा देने के लिए रेपो दर में कोई बदलाव नहीं किया है।",
                fullBody = "भारतीय रिजर्व बैंक (RBI) ने घोषणा की है कि रेपो रेट 6.5 प्रतिशत पर स्थिर रहेगा। इस निर्णय से गृह ऋण और ऑटो ऋण की ब्याज दरें स्थिर बनी रहेंगी। विशेषज्ञों का सुझाव है कि दीर्घकालिक वित्तीय लक्ष्यों के लिए एसआईपी (SIP) निवेश जारी रखें।",
                category = "RBI Updates",
                language = "hi",
                author = "इन्वेस्टमेट संपादकीय टीम",
                sourceName = "आरबीआई प्रेस विज्ञप्ति",
                sourceUrl = "https://rbi.org.in",
                isFeatured = false,
                isPublished = true
            )
        )
    }
}