package com.example.game.persistence

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SaveDao {
  @Query("SELECT * FROM game_saves WHERE slotId = :slotId LIMIT 1")
  suspend fun getSave(slotId: String): SaveEntity?

  @Query("SELECT * FROM game_saves WHERE slotId = 'primary' LIMIT 1")
  fun observePrimarySave(): Flow<SaveEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSave(entity: SaveEntity)

  @Query("DELETE FROM game_saves")
  suspend fun clearAll()
}
