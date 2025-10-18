package com.assistant.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.assistant.data.local.entity.UserContextEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for user context data
 */
@Dao
interface UserContextDao {

    @Query("SELECT * FROM user_context ORDER BY lastModified DESC")
    fun getAllContext(): Flow<List<UserContextEntity>>

    @Query("SELECT * FROM user_context WHERE type = :type ORDER BY lastModified DESC")
    fun getContextByType(type: String): Flow<List<UserContextEntity>>

    @Query("SELECT * FROM user_context WHERE id = :id")
    suspend fun getContextById(id: String): UserContextEntity?

    @Query("SELECT * FROM user_context WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%'")
    suspend fun searchContext(query: String): List<UserContextEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContext(context: UserContextEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContextList(contexts: List<UserContextEntity>)

    @Update
    suspend fun updateContext(context: UserContextEntity)

    @Delete
    suspend fun deleteContext(context: UserContextEntity)

    @Query("DELETE FROM user_context WHERE type = :type")
    suspend fun deleteContextByType(type: String)

    @Query("DELETE FROM user_context")
    suspend fun deleteAllContext()
}

