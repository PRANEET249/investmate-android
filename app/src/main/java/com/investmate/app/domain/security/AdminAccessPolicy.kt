package com.investmate.app.domain.security

object AdminAccessPolicy {

    private val authorizedAdminEmails = setOf(
        "admin@investmate.in",
        "owner@investmate.in"
    )

    fun canAccessAdminTools(
        isDebugBuild: Boolean,
        userEmail: String,
        developerUnlockEnabled: Boolean = false
    ): Boolean {
        if (isDebugBuild) return true
        if (developerUnlockEnabled) return true
        return userEmail.trim().lowercase() in authorizedAdminEmails
    }
}