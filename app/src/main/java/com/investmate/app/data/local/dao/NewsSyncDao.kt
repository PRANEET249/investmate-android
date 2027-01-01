package com.investmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.investmate.app.data.local.entity.NewsArticleEntity

@Dao
interface NewsSyncDao {
    @Query("SELECT * FROM news_articles")
    suspend fun getAllArticlesOnce(): List<NewsArticleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArticles(articles: List<NewsArticleEntity>)

    @Query("DELETE FROM news_articles WHERE articleId LIKE 'rss_%'")
    suspend fun deleteLegacyRssArticles(): Int
}