package com.investmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.investmate.app.data.local.entity.AdConfigEntity
import com.investmate.app.data.local.entity.AdConsentEntity
import com.investmate.app.data.local.entity.SubscriptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonetizationDao {
    @Query("SELECT * FROM user_subscriptions WHERE userId = :userId LIMIT 1")
    fun observeSubscription(userId: String): Flow<SubscriptionEntity?>

    @Query("SELECT * FROM user_subscriptions WHERE userId = :userId LIMIT 1")
    suspend fun getSubscription(userId: String): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscription(subscription: SubscriptionEntity)

    @Query("SELECT * FROM ad_configurations WHERE configKey = 'default' LIMIT 1")
    fun observeAdConfig(): Flow<AdConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdConfig(config: AdConfigEntity)

    @Query("SELECT * FROM ad_consent_records WHERE userId = :userId LIMIT 1")
    fun observeAdConsent(userId: String): Flow<AdConsentEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdConsent(consent: AdConsentEntity)
}
