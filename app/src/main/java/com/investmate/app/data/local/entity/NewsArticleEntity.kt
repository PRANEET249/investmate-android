package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "news_articles")
data class NewsArticleEntity(
    @PrimaryKey val articleId: String,
    val headline: String,
    val summary: String,
    val fullBody: String,
    val category: String,
    val language: String,
    val author: String,
    val sourceName: String,
    val sourceUrl: String,
    val imageUrl: String = "",
    val isFeatured: Boolean = false,
    val isPublished: Boolean = true,
    val publishTimestamp: Long = System.currentTimeMillis(),
    val viewCount: Int = 0,
    val bookmarkCount: Int = 0,
    val isBookmarked: Boolean = false
)
