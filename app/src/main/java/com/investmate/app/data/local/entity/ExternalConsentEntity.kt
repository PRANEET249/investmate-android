package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "external_consents")
data class ExternalConsentEntity(
    @PrimaryKey val consentId: String,
    val workspaceId: String,
    val providerName: String,
    val fiTypes: String,
    val status: String, // PENDING, ACTIVE, REVOKED, EXPIRED
    val expiresAtMillis: Long,
    val updatedAtMillis: Long = System.currentTimeMillis()
)