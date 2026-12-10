package com.alextos.thousand.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.alextos.thousand.data.models.GameEntity
import com.alextos.thousand.data.models.GameSettingsEntity
import com.alextos.thousand.data.models.combined.GameWithRelations
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("DELETE FROM games")
    suspend fun deleteAll()

    @Query("DELETE FROM games WHERE id IN (SELECT gameId FROM players WHERE userId = :userId)")
    suspend fun deleteForUser(userId: String)

    @Transaction
    @Query("SELECT * FROM games")
    fun getAllGames(): Flow<List<GameWithRelations>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(game: GameEntity): Long

    @Transaction
    @Query("SELECT * FROM games WHERE id = :id LIMIT 1")
    suspend fun getGame(id: Long): GameWithRelations?

    @Query("SELECT finishedAt FROM games WHERE id = :id LIMIT 1")
    suspend fun getFinishedAt(id: Long): Long?

    @Update
    suspend fun upsert(game: GameEntity)

    @Upsert
    suspend fun upsert(settings: GameSettingsEntity)

    @Query("DELETE FROM games WHERE id = :gameId")
    suspend fun delete(gameId: Long)
}
