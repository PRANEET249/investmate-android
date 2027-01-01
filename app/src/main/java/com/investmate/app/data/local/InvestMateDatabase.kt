package com.investmate.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.investmate.app.data.local.dao.*
import com.investmate.app.data.local.entity.*

@Database(
    entities = [
        UserEntity::class,
        WorkspaceEntity::class,
        GoalEntity::class,
        InvestmentEntity::class,
        LiabilityEntity::class,
        TransactionEntity::class,
        NewsArticleEntity::class,
        SyncMetadataEntity::class,
        SubscriptionEntity::class,
        AdConfigEntity::class,
        AdConsentEntity::class,
        NetWorthSnapshotEntity::class,
        ImportJobEntity::class,
        ExternalConsentEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class InvestMateDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun goalDao(): GoalDao
    abstract fun financeDao(): FinanceDao
    abstract fun newsDao(): NewsDao
    abstract fun syncDao(): SyncDao
    abstract fun monetizationDao(): MonetizationDao
    abstract fun analyticsDao(): AnalyticsDao
    abstract fun integrationDao(): IntegrationDao
    abstract fun crudDao(): CrudDao
    abstract fun settingsDao(): SettingsDao
    abstract fun transactionDao(): TransactionDao
    abstract fun reminderDao(): ReminderDao
    abstract fun newsSyncDao(): NewsSyncDao

    companion object {
        @Volatile
        private var INSTANCE: InvestMateDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `investments` (
                        `investmentId` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `investedAmount` REAL NOT NULL,
                        `currentValue` REAL NOT NULL,
                        `interestRate` REAL NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`investmentId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `liabilities` (
                        `liabilityId` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `totalLoanAmount` REAL NOT NULL,
                        `outstandingAmount` REAL NOT NULL,
                        `monthlyEmi` REAL NOT NULL,
                        `interestRate` REAL NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`liabilityId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions` (
                        `transactionId` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `linkedEntityId` TEXT NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        PRIMARY KEY(`transactionId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `news_articles` (
                        `articleId` TEXT NOT NULL,
                        `headline` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `fullBody` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `author` TEXT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `imageUrl` TEXT NOT NULL,
                        `isFeatured` INTEGER NOT NULL,
                        `isPublished` INTEGER NOT NULL,
                        `publishTimestamp` INTEGER NOT NULL,
                        `viewCount` INTEGER NOT NULL,
                        `bookmarkCount` INTEGER NOT NULL,
                        `isBookmarked` INTEGER NOT NULL,
                        PRIMARY KEY(`articleId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_metadata` (
                        `workspaceId` TEXT NOT NULL,
                        `lastSyncTimestamp` INTEGER NOT NULL,
                        `serverVersion` INTEGER NOT NULL,
                        `lastSyncStatus` TEXT NOT NULL,
                        `syncedRecordsCount` INTEGER NOT NULL,
                        PRIMARY KEY(`workspaceId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_subscriptions` (
                        `userId` TEXT NOT NULL,
                        `tierCode` TEXT NOT NULL,
                        `billingCycle` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `expiresAtMillis` INTEGER NOT NULL,
                        `lastPurchaseToken` TEXT NOT NULL,
                        `adFreeVerifiedByServer` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ad_configurations` (
                        `configKey` TEXT NOT NULL,
                        `provider` TEXT NOT NULL,
                        `adsEnabled` INTEGER NOT NULL,
                        `testMode` INTEGER NOT NULL,
                        `bannerUnitId` TEXT NOT NULL,
                        `nativeUnitId` TEXT NOT NULL,
                        `dashboardBannerEnabled` INTEGER NOT NULL,
                        `newsNativeEnabled` INTEGER NOT NULL,
                        `newsAdFrequency` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`configKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ad_consent_records` (
                        `userId` TEXT NOT NULL,
                        `personalizedAdsAllowed` INTEGER NOT NULL,
                        `umpStatus` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `net_worth_snapshots` (
                        `snapshotId` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `totalAssets` REAL NOT NULL,
                        `totalLiabilities` REAL NOT NULL,
                        `netWorth` REAL NOT NULL,
                        `periodLabel` TEXT NOT NULL,
                        `recordedAtMillis` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        PRIMARY KEY(`snapshotId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `import_jobs` (
                        `jobId` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `sourceType` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `importedCount` INTEGER NOT NULL,
                        `skippedDuplicates` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `importedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`jobId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `external_consents` (
                        `consentId` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `providerName` TEXT NOT NULL,
                        `fiTypes` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `expiresAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`consentId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `liabilities` ADD COLUMN `emiDueDay` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `investments` ADD COLUMN `sipDueDay` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `investments` ADD COLUMN `monthlySipAmount` REAL NOT NULL DEFAULT 0.0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `investments` ADD COLUMN `sipFrequency` TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE `investments` ADD COLUMN `sipStartMonth` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `investments` ADD COLUMN `amfiSchemeCode` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): InvestMateDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    InvestMateDatabase::class.java,
                    "investmate_secure_db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}