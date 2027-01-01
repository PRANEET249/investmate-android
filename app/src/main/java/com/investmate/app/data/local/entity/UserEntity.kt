package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val userId: String,
    val email: String,
    val displayName: String,
    val preferredLanguage: String = "en",
    val activeWorkspaceId: String,
    val isPremium: Boolean = false,
    val subscriptionTier: String = "FREE"
)
