package com.investmate.app.data.local.dao

import androidx.room.*
import com.investmate.app.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun getUserById(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users LIMIT 1")
    suspend fun getAnyUserOnce(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateUser(user: UserEntity)

    @Query("UPDATE users SET activeWorkspaceId = :workspaceId WHERE userId = :userId")
    suspend fun updateActiveWorkspace(userId: String, workspaceId: String)

    @Query("DELETE FROM users")
    suspend fun clearAllUsers()
}