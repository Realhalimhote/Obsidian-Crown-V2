package com.example.game.persistence

import com.example.game.engine.GameEngine
import com.example.game.model.GameState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.zip.CRC32

class GameRepository(private val saveDao: SaveDao) {

  val json: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    coerceInputValues = true
  }

  private fun computeChecksum(payload: String): Long {
    val crc = CRC32()
    crc.update(payload.toByteArray(Charsets.UTF_8))
    return crc.value
  }

  suspend fun loadOrCreate(nowMs: Long): GameState {
    val primary = withContext(Dispatchers.IO) { saveDao.getSave("primary") }
    if (primary != null) {
      val parsed = withContext(Dispatchers.Default) { tryDecode(primary) }
      if (parsed != null) return parsed
    }
    // Corruption recovery: fall back to backup slot
    val backup = withContext(Dispatchers.IO) { saveDao.getSave("backup") }
    if (backup != null) {
      val parsed = withContext(Dispatchers.Default) { tryDecode(backup) }
      if (parsed != null) {
        save(parsed)
        return parsed
      }
    }
    val fresh = GameEngine.createNewGame(nowMs)
    save(fresh)
    return fresh
  }

  private fun tryDecode(entity: SaveEntity): GameState? {
    return try {
      if (entity.checksum != 0L && computeChecksum(entity.stateJson) != entity.checksum) {
        return null
      }
      json.decodeFromString(GameState.serializer(), entity.stateJson)
    } catch (_: Throwable) {
      null
    }
  }

  suspend fun save(state: GameState) {
    val entity = withContext(Dispatchers.Default) {
      val encoded = json.encodeToString(GameState.serializer(), state)
      val crc = computeChecksum(encoded)
      val now = state.lastActiveTimestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
      SaveEntity(
        slotId = "primary",
        saveVersion = state.saveVersion,
        stateJson = encoded,
        checksum = crc,
        updatedAtMs = now,
      )
    }
    // Write primary, then rotate backup on IO dispatcher
    withContext(Dispatchers.IO) {
      saveDao.upsertSave(entity)
      saveDao.upsertSave(entity.copy(slotId = "backup"))
    }
  }

  fun exportSaveJson(state: GameState): String {
    return json.encodeToString(GameState.serializer(), state)
  }

  fun importSaveJson(rawJson: String): Result<GameState> {
    return runCatching {
      val decoded = json.decodeFromString(GameState.serializer(), rawJson.trim())
      decoded.copy(saveVersion = 1)
    }
  }

  suspend fun resetSave(nowMs: Long): GameState {
    withContext(Dispatchers.IO) { saveDao.clearAll() }
    val fresh = GameEngine.createNewGame(nowMs)
    save(fresh)
    return fresh
  }
}
