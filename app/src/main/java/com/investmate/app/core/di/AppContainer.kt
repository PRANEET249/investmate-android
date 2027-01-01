package com.investmate.app.core.di

import android.content.Context
import com.investmate.app.core.ads.InterstitialAdManager
import com.investmate.app.core.preferences.AppLanguageManager
import com.investmate.app.core.reminders.ReminderPreferences
import com.investmate.app.core.reminders.ReminderScheduler
import com.investmate.app.core.security.AppLockManager
import com.investmate.app.data.local.InvestMateDatabase
import com.investmate.app.data.remote.AmfiNavService
import com.investmate.app.data.remote.CloudSyncService
import com.investmate.app.data.remote.MonetizationApiService
import com.investmate.app.data.remote.RemoteNewsFeedService
import com.investmate.app.data.repository.AnalyticsRepository
import com.investmate.app.data.repository.AuthRepository
import com.investmate.app.data.repository.CrudRepository
import com.investmate.app.data.repository.FinanceRepository
import com.investmate.app.data.repository.GoalRepository
import com.investmate.app.data.repository.IntegrationRepository
import com.investmate.app.data.repository.MonetizationRepository
import com.investmate.app.data.repository.NewsFeedSyncRepository
import com.investmate.app.data.repository.NewsRepository
import com.investmate.app.data.repository.SettingsRepository
import com.investmate.app.data.repository.SyncRepository
import com.investmate.app.data.repository.TransactionRepository

class AppContainer(context: Context) {
    private val db = InvestMateDatabase.getDatabase(context)
    private val prefs = context.getSharedPreferences("investmate_settings", Context.MODE_PRIVATE)
    private val cloudSyncService = CloudSyncService()
    private val monetizationApiService = MonetizationApiService()
    private val amfiNavService = AmfiNavService()
    private val remoteNewsFeedService = RemoteNewsFeedService()

    val languageManager = AppLanguageManager(prefs)
    val appLockManager = AppLockManager(prefs)
    val interstitialAdManager = InterstitialAdManager(prefs)
    val reminderPreferences = ReminderPreferences(prefs)
    val reminderScheduler = ReminderScheduler(reminderPreferences)

    val authRepository = AuthRepository(db.userDao(), db.workspaceDao(), prefs)
    val goalRepository = GoalRepository(db.goalDao())
    val financeRepository = FinanceRepository(
        userDao = db.userDao(),
        workspaceDao = db.workspaceDao(),
        goalDao = db.goalDao(),
        financeDao = db.financeDao(),
        prefs = prefs
    )
    val newsRepository = NewsRepository(db.newsDao())
    val newsFeedSyncRepository = NewsFeedSyncRepository(db.newsSyncDao(), remoteNewsFeedService, prefs)
    val syncRepository = SyncRepository(db.syncDao(), cloudSyncService)
    val monetizationRepository = MonetizationRepository(db.monetizationDao(), monetizationApiService)
    val analyticsRepository = AnalyticsRepository(db.analyticsDao())
    val integrationRepository = IntegrationRepository(
        integrationDao = db.integrationDao(),
        financeDao = db.financeDao(),
        amfiNavService = amfiNavService
    )
    val crudRepository = CrudRepository(db.crudDao())
    val settingsRepository = SettingsRepository(db.settingsDao(), prefs)
    val transactionRepository = TransactionRepository(db.transactionDao())
}