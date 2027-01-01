package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.investmate.app.BuildConfig

@Entity(tableName = "ad_configurations")
data class AdConfigEntity(
    @PrimaryKey val configKey: String = "default",
    val provider: String = "ADMOB",
    val adsEnabled: Boolean = true,
    val testMode: Boolean = BuildConfig.DEBUG,
    val bannerUnitId: String = "ca-app-pub-8348251373253280/2789996933",
    val nativeUnitId: String = "ca-app-pub-8348251373253280/6493438225",
    val dashboardBannerEnabled: Boolean = true,
    val newsNativeEnabled: Boolean = true,
    val newsAdFrequency: Int = 3,
    val updatedAt: Long = System.currentTimeMillis()
)