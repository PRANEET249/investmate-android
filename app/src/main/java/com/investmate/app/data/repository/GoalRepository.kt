package com.investmate.app.data.repository

import com.investmate.app.data.local.dao.GoalDao
import com.investmate.app.data.local.entity.GoalEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class GoalRepository(private val goalDao: GoalDao) {
    fun getGoalsByWorkspace(workspaceId: String): Flow<List<GoalEntity>> =
        goalDao.getGoalsByWorkspace(workspaceId)

    suspend fun createInitialMockGoals(workspaceId: String) = withContext(Dispatchers.IO) {
        val childEducation = GoalEntity(
            goalId = "g_edu_1",
            workspaceId = workspaceId,
            title = "Children's Education",
            titleHindi = "बच्चों की शिक्षा",
            category = "EDUCATION",
            targetAmount = 1500000.0,
            currentAmount = 675000.0,
            deadlineTimestamp = System.currentTimeMillis() + 315360000000L // +10 Years
        )
        val retirement = GoalEntity(
            goalId = "g_ret_1",
            workspaceId = workspaceId,
            title = "Retirement",
            titleHindi = "सेवानिवृत्ति",
            category = "RETIREMENT",
            targetAmount = 15000000.0,
            currentAmount = 1500000.0,
            deadlineTimestamp = System.currentTimeMillis() + 630720000000L // +20 Years
        )
        goalDao.insertOrUpdateGoal(childEducation)
        goalDao.insertOrUpdateGoal(retirement)
    }
}