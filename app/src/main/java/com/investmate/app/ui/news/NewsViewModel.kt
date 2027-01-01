package com.investmate.app.ui.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.NewsArticleEntity
import com.investmate.app.data.repository.NewsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class NewsViewModel(private val newsRepository: NewsRepository) : ViewModel() {

    private val _publishedArticles = MutableStateFlow<List<NewsArticleEntity>>(emptyList())
    val publishedArticles: StateFlow<List<NewsArticleEntity>> = _publishedArticles.asStateFlow()

    private val _adminArticles = MutableStateFlow<List<NewsArticleEntity>>(emptyList())
    val adminArticles: StateFlow<List<NewsArticleEntity>> = _adminArticles.asStateFlow()

    private val _isHindi = MutableStateFlow(false)
    val isHindi: StateFlow<Boolean> = _isHindi.asStateFlow()

    init {
        viewModelScope.launch {
            newsRepository.seedInitialNewsIfEmpty()
            launch {
                newsRepository.publishedArticles.collectLatest { _publishedArticles.value = it }
            }
            launch {
                newsRepository.adminArticles.collectLatest { _adminArticles.value = it }
            }
        }
    }

    fun toggleLanguage(hindi: Boolean) {
        _isHindi.value = hindi
    }

    fun toggleBookmark(articleId: String, currentStatus: Boolean) {
        viewModelScope.launch {
            newsRepository.toggleBookmark(articleId, currentStatus)
        }
    }

    fun loadArticleDetail(articleId: String, onLoaded: (NewsArticleEntity?) -> Unit) {
        viewModelScope.launch {
            newsRepository.incrementView(articleId)
            val article = newsRepository.getArticleById(articleId)
            onLoaded(article)
        }
    }

    fun publishArticle(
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
    ) {
        viewModelScope.launch {
            newsRepository.saveArticle(
                articleId, headline, summary, fullBody, category, language, author, sourceName, sourceUrl, isFeatured, isPublished
            )
        }
    }

    fun deleteArticle(article: NewsArticleEntity) {
        viewModelScope.launch {
            newsRepository.deleteArticle(article)
        }
    }

    class Factory(private val newsRepository: NewsRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NewsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return NewsViewModel(newsRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}