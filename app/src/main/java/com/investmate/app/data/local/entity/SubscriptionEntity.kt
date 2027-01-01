package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val userId: String,
    val tierCode: String = "FREE",
    val billingCycle: String = "NONE",
    val status: String = "ACTIVE",
    val expiresAtMillis: Long = 0L,
    val lastPurchaseToken: String = "",
    val adFreeVerifiedByServer: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
