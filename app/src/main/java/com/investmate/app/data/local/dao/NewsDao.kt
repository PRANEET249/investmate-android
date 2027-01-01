package com.investmate.app.data.local.dao

import androidx.room.*
import com.investmate.app.data.local.entity.NewsArticleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
    @Query("SELECT * FROM news_articles WHERE isPublished = 1 ORDER BY publishTimestamp DESC")
    fun getAllPublishedArticles(): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE isPublished = 1 AND isFeatured = 1 ORDER BY publishTimestamp DESC")
    fun getFeaturedArticles(): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE articleId = :articleId LIMIT 1")
    suspend fun getArticleById(articleId: String): NewsArticleEntity?

    @Query("SELECT * FROM news_articles ORDER BY publishTimestamp DESC")
    fun getAllAdminArticles(): Flow<List<NewsArticleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateArticle(article: NewsArticleEntity)

    @Query("UPDATE news_articles SET isBookmarked = :isBookmarked WHERE articleId = :articleId")
    suspend fun updateBookmarkStatus(articleId: String, isBookmarked: Boolean)

    @Query("UPDATE news_articles SET viewCount = viewCount + 1 WHERE articleId = :articleId")
    suspend fun incrementViewCount(articleId: String)

    @Delete
    suspend fun deleteArticle(article: NewsArticleEntity)
}