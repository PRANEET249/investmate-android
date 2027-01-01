package com.investmate.app.data.repository

import android.content.SharedPreferences
import com.investmate.app.data.local.dao.NewsSyncDao
import com.investmate.app.data.remote.RemoteNewsFeedService
import com.investmate.app.domain.news.NewsFeedParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class NewsSyncUiState(
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
    val statusText: String = "Offline InvestMate guides ready"
)

class NewsFeedSyncRepository(
    private val newsSyncDao: NewsSyncDao,
    private val remoteService: RemoteNewsFeedService,
    private val prefs: SharedPreferences
) {
    companion object {
        private const val KEY_LAST_NEWS_SYNC_MS = "news_feed_last_sync_ms"
        private const val AUTO_SYNC_INTERVAL_MS = 15L * 60L * 1000L
    }

    private val syncMutex = Mutex()

    private val _syncState = MutableStateFlow(
        NewsSyncUiState(
            isSyncing = false,
            lastSyncedAtMillis = prefs.getLong(KEY_LAST_NEWS_SYNC_MS, 0L),
            statusText = "Offline InvestMate guides ready"
        )
    )
    val syncState: StateFlow<NewsSyncUiState> = _syncState.asStateFlow()

    suspend fun syncIfStale() {
        withContext(Dispatchers.IO) {
            newsSyncDao.deleteLegacyRssArticles()
        }
        val last = prefs.getLong(KEY_LAST_NEWS_SYNC_MS, 0L)
        if (System.currentTimeMillis() - last >= AUTO_SYNC_INTERVAL_MS) {
            syncNow(force = false)
        }
    }

    suspend fun syncNow(force: Boolean = true) {
        syncMutex.withLock {
            withContext(Dispatchers.IO) {
                newsSyncDao.deleteLegacyRssArticles()
            }

            val hostedUrl = RemoteNewsFeedService.DEFAULT_HOSTED_NEWS_URL
            if (hostedUrl.isBlank()) {
                _syncState.value = _syncState.value.copy(
                    isSyncing = false,
                    statusText = "Offline InvestMate guides ready"
                )
                return
            }

            _syncState.value = _syncState.value.copy(
                isSyncing = true,
                statusText = if (force) "Checking for new guides..." else "Updating guides..."
            )

            val outcome = remoteService.fetchHostedGuides(hostedUrl)
            if (outcome.articles.isNotEmpty()) {
                val mergeSummary = withContext(Dispatchers.IO) {
                    val existing = newsSyncDao.getAllArticlesOnce().associateBy { it.articleId }
                    val merged = NewsFeedParser.mergePreservingUserState(existing, outcome.articles)
                    newsSyncDao.upsertArticles(merged.mergedEntities)
                    merged
                }

                val now = System.currentTimeMillis()
                prefs.edit().putLong(KEY_LAST_NEWS_SYNC_MS, now).apply()
                _syncState.value = _syncState.value.copy(
                    isSyncing = false,
                    lastSyncedAtMillis = now,
                    statusText = "Synced ${outcome.articles.size} guides (${mergeSummary.newCount} new)"
                )
            } else {
                val hint = if (outcome.error != null) "Offline — showing cached guides" else "All guides up to date"
                _syncState.value = _syncState.value.copy(
                    isSyncing = false,
                    statusText = hint
                )
            }
        }
    }
}