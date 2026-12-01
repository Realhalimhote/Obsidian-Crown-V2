package com.example.game.engine

import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.model.*
import kotlin.random.Random

object OfflineSimulator {

  fun offlineCapMs(state: GameState): Long {
    val upgradeLvl = state.prestigeShopLevels["p_offline"] ?: 0
    return BalanceConfig.BASE_OFFLINE_CAP_MS + upgradeLvl * BalanceConfig.OFFLINE_CAP_PER_UPGRADE_MS
  }

  /**
   * Simulates elapsed offline time using the exact same gameplay rules as online ticks,
   * advancing concurrent primary + passive cooking activities along a shared chronological timeline.
   */
  fun simulateOffline(
    state: GameState,
    nowMs: Long,
    random: Random = Random,
  ): GameState {
    // Prevent clock rollback abuse or duplicate processing of already-processed timestamps
    val anchor = maxOf(state.lastActiveTimestampMs, state.lastProcessedOfflineMs)
    if (anchor <= 0L || nowMs <= anchor) {
      return state.copy(lastActiveTimestampMs = nowMs)
    }

    val rawAwayMs = nowMs - anchor
    // Ignore sub-5-second pauses (normal app transitions)
    if (rawAwayMs < 5_000L) {
      return state.copy(lastActiveTimestampMs = nowMs)
    }

    val capMs = offlineCapMs(state)
    val capped = rawAwayMs > capMs
    val simTotalMs = rawAwayMs.coerceAtMost(capMs)

    val nothingActive = state.primaryActivity.type == PrimaryActivityType.IDLE &&
      state.cookingBatch == null
    if (nothingActive) {
      return state.copy(
        lastActiveTimestampMs = nowMs,
        lastProcessedOfflineMs = nowMs,
      )
    }

    val beforeSkills = state.skills
    val beforeStacks = state.inventory.stacks
    val beforeEqIds = state.inventory.equipment.keys
    val beforeGold = state.gold
    val beforeKills = state.monsterKills
    val beforePets = state.ownedPets
    val beforePrestige = state.skills.mapValues { it.value.prestigeRank }

    var cur = state
    var simClock = anchor
    val endClock = anchor + simTotalMs
    var stopReason = if (capped) "Reached offline progression cap (${capMs / 3_600_000L}h)" else "Continued smoothly"

    // Step in chronological chunks (1000ms) for accurate concurrent Cooking + Combat timeline!
    // Even 24h = 86,400 steps; for non-combat gathering/production with no combat & no cooking concurrency
    // or beyond 2 hours we use dynamic step size (1000ms during combat/cooking overlap, 5000ms for pure gathering)
    // while never exceeding a single action duration!
    var iterations = 0
    val maxIterations = 90_000
    while (simClock < endClock && iterations < maxIterations) {
      iterations++
      val activePrim = cur.primaryActivity.type
      val activeCook = cur.cookingBatch != null
      if (activePrim == PrimaryActivityType.IDLE && !activeCook) {
        stopReason = "Activities finished"
        break
      }

      val stepMs = when {
        activePrim == PrimaryActivityType.COMBAT || activePrim == PrimaryActivityType.HUNTING -> 1_000L
        activeCook && activePrim != PrimaryActivityType.IDLE -> 1_000L
        else -> 2_000L
      }.coerceAtMost(endClock - simClock)

      simClock += stepMs
      val res = GameEngine.advanceTick(cur, stepMs, simClock, random)
      val prevPrim = cur.primaryActivity.type
      cur = res.state
      if (prevPrim != PrimaryActivityType.IDLE && cur.primaryActivity.type == PrimaryActivityType.IDLE) {
        if (cur.recoveryUntilMs > simClock) {
          stopReason = "Defeated in combat — recovery triggered"
        } else if (!activeCook) {
          stopReason = "Primary activity completed"
        }
      }
    }

    // Build detailed OfflineReport by diffing authoritative state before & after
    val xpGained = mutableMapOf<SkillId, Double>()
    val levelsGained = mutableMapOf<SkillId, Int>()
    val prestigesCompleted = mutableListOf<SkillId>()

    SkillId.entries.forEach { skill ->
      val oldSp = beforeSkills[skill] ?: SkillProgress()
      val newSp = cur.skills[skill] ?: SkillProgress()
      val dXp = newSp.lifetimeXp - oldSp.lifetimeXp
      if (dXp > 0.01) xpGained[skill] = dXp
      val dLvl = newSp.level - oldSp.level
      if (dLvl > 0) levelsGained[skill] = dLvl
      if (newSp.prestigeRank > (beforePrestige[skill] ?: 0)) {
        prestigesCompleted += skill
      }
    }

    val resourcesGained = mutableMapOf<String, Long>()
    val materialsConsumed = mutableMapOf<String, Long>()
    val foodCooked = mutableMapOf<String, Long>()

    val allItemIds = beforeStacks.keys + cur.inventory.stacks.keys
    allItemIds.forEach { id ->
      val prev = beforeStacks[id] ?: 0L
      val nowQty = cur.inventory.stacks[id] ?: 0L
      val diff = nowQty - prev
      val def = ItemCatalog.get(id)
      val name = def?.name ?: id
      if (diff > 0L) {
        if (def?.category == ItemCategory.COOKED_FOOD) {
          foodCooked[name] = (foodCooked[name] ?: 0L) + diff
        } else {
          resourcesGained[name] = (resourcesGained[name] ?: 0L) + diff
        }
      } else if (diff < 0L) {
        materialsConsumed[name] = (materialsConsumed[name] ?: 0L) + (-diff)
      }
    }

    val equipmentAcquired = (cur.inventory.equipment.keys - beforeEqIds).mapNotNull { eqId ->
      val inst = cur.inventory.equipment[eqId] ?: return@mapNotNull null
      val name = ItemCatalog.get(inst.itemId)?.name ?: inst.itemId
      "${inst.rarity.displayName} $name"
    }

    val rareDrops = (cur.inventory.equipment.keys - beforeEqIds).mapNotNull { eqId ->
      val inst = cur.inventory.equipment[eqId] ?: return@mapNotNull null
      if (inst.rarity.tier >= Rarity.RARE.tier) {
        val name = ItemCatalog.get(inst.itemId)?.name ?: inst.itemId
        "${inst.rarity.displayName} $name"
      } else null
    }

    val monstersDefeated = mutableMapOf<String, Int>()
    cur.monsterKills.forEach { (mId, total) ->
      val diff = (total - (beforeKills[mId] ?: 0L)).toInt()
      if (diff > 0) monstersDefeated[mId] = diff
    }

    val petsObtained = mutableListOf<String>()
    cur.ownedPets.forEach { (pId, rank) ->
      if ((beforePets[pId] ?: 0) < rank) {
        petsObtained += pId
      }
    }

    val report = OfflineReport(
      awayDurationMs = rawAwayMs,
      simulatedDurationMs = simTotalMs,
      cappedByLimit = capped,
      xpGained = xpGained,
      levelsGained = levelsGained,
      prestigesCompleted = prestigesCompleted,
      resourcesGained = resourcesGained,
      materialsConsumed = materialsConsumed,
      foodCooked = foodCooked,
      monstersDefeated = monstersDefeated,
      goldEarned = (cur.gold - beforeGold).coerceAtLeast(0L),
      equipmentAcquired = equipmentAcquired,
      rareDrops = rareDrops,
      petsObtained = petsObtained,
      stopReason = stopReason,
      claimTokenId = "off_${nowMs}_${simTotalMs}",
    )

    val hasMeaningfulReport = xpGained.isNotEmpty() || resourcesGained.isNotEmpty() ||
      foodCooked.isNotEmpty() || monstersDefeated.isNotEmpty() || report.goldEarned > 0L ||
      prestigesCompleted.isNotEmpty()

    return cur.copy(
      lastActiveTimestampMs = nowMs,
      lastProcessedOfflineMs = nowMs,
      pendingOfflineReport = if (hasMeaningfulReport) report else cur.pendingOfflineReport,
    )
  }
}
