package com.investmate.app.data.repository

import android.content.SharedPreferences
import com.investmate.app.data.local.dao.UserDao
import com.investmate.app.data.local.dao.WorkspaceDao
import com.investmate.app.data.local.entity.UserEntity
import com.investmate.app.data.local.entity.WorkspaceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class AuthRepository(
    private val userDao: UserDao,
    private val workspaceDao: WorkspaceDao,
    private val prefs: SharedPreferences? = null
) {
    companion object {
        const val KEY_ALLOW_SAMPLE_SEED = "onboarding_allow_sample_seed"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }

    fun getCurrentUser(userId: String): Flow<UserEntity?> = userDao.getUserById(userId)

    suspend fun getExistingUserOnce(): UserEntity? = withContext(Dispatchers.IO) {
        userDao.getAnyUserOnce()
    }

    suspend fun completeOnboarding(
        displayName: String,
        email: String,
        loadSampleData: Boolean
    ): UserEntity = withContext(Dispatchers.IO) {
        val cleanName = displayName.trim().ifEmpty { "Investor" }
        val cleanEmail = email.trim().ifEmpty { "offline@investmate.local" }
        val userId = "user_${UUID.randomUUID().toString().take(8)}"
        val workspaceId = "ws_personal_${UUID.randomUUID().toString().take(8)}"

        prefs?.edit()
            ?.putBoolean(KEY_ALLOW_SAMPLE_SEED, loadSampleData)
            ?.putBoolean(KEY_ONBOARDING_COMPLETED, true)
            ?.apply()

        val workspace = WorkspaceEntity(
            workspaceId = workspaceId,
            ownerId = userId,
            name = "Personal Workspace",
            type = "PERSONAL"
        )
        val user = UserEntity(
            userId = userId,
            email = cleanEmail,
            displayName = cleanName,
            preferredLanguage = "en",
            activeWorkspaceId = workspaceId,
            isPremium = false,
            subscriptionTier = "FREE"
        )

        workspaceDao.insertWorkspace(workspace)
        userDao.insertOrUpdateUser(user)
        user
    }

    suspend fun mockAuthenticate(): UserEntity = completeOnboarding(
        displayName = "Investor",
        email = "offline@investmate.local",
        loadSampleData = true
    )

    suspend fun logout() {
        withContext(Dispatchers.IO) {
            userDao.clearAllUsers()
            prefs?.edit()?.putBoolean(KEY_ONBOARDING_COMPLETED, false)?.apply()
        }
    }
}