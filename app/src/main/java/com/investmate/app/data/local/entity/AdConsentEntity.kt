package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ad_consent_records")
data class AdConsentEntity(
    @PrimaryKey val userId: String,
    val personalizedAdsAllowed: Boolean = false,
    val umpStatus: String = "NON_PERSONALIZED_DEFAULT",
    val updatedAt: Long = System.currentTimeMillis()
)
