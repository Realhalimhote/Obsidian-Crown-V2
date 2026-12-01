package com.example.game.persistence

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_saves")
data class SaveEntity(
  @PrimaryKey val slotId: String, // "primary" or "backup"
  val saveVersion: Int,
  val stateJson: String,
  val checksum: Long,
  val updatedAtMs: Long,
)
