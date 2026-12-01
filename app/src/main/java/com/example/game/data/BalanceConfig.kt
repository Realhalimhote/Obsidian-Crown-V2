package com.example.game.data

import com.example.game.model.Rarity
import com.example.game.model.SkillId
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

object BalanceConfig {
  const val MAX_SKILL_LEVEL = 130
  const val BASE_PLAYER_HP = 100
  const val HP_PER_DEFENSE_LEVEL = 4
  const val FOOD_COOLDOWN_MS = 2500L
  const val DEATH_RECOVERY_MS = 15_000L
  const val PRESTIGE_PROCESS_DURATION_MS = 5 * 60 * 1000L // 5 minutes
  const val BASE_OFFLINE_CAP_MS = 12L * 60L * 60L * 1000L // 12 hours
  const val OFFLINE_CAP_PER_UPGRADE_MS = 2L * 60L * 60L * 1000L // +2h per Prestige Shop level
  const val MAX_ENHANCEMENT_LEVEL = 10
  const val MIN_DURATION_RATIO = 0.35 // Never zero-duration!
  const val COOKING_UNLOCK_WC_LEVEL = 5
  const val COOKING_UNLOCK_FISH_LEVEL = 5

  // Precomputed XP table for levels 1..130 (cumulative XP required to reach level L)
  private val xpTable: DoubleArray = DoubleArray(MAX_SKILL_LEVEL + 2).apply {
    this[1] = 0.0
    var acc = 0.0
    for (lvl in 1 until MAX_SKILL_LEVEL) {
      val step = floor(75.0 * 1.105.pow((lvl - 1).toDouble()) + lvl * 28.0)
      acc += step
      this[lvl + 1] = acc
    }
    this[MAX_SKILL_LEVEL + 1] = Double.MAX_VALUE
  }

  fun xpForLevel(level: Int, prestigeRank: Int = 0): Double {
    val clamped = level.coerceIn(1, MAX_SKILL_LEVEL)
    val scale = prestigeXpScale(prestigeRank)
    return floor(xpTable[clamped] * scale)
  }

  fun prestigeXpScale(prestigeRank: Int): Double {
    // Gentle sustainable scaling: +12% per prestige rank, diminishing smoothly
    return 1.0 + prestigeRank * 0.12
  }

  fun levelForXp(xp: Double, prestigeRank: Int = 0): Int {
    val scale = prestigeXpScale(prestigeRank)
    var lvl = 1
    for (candidate in 2..MAX_SKILL_LEVEL) {
      if (xp >= floor(xpTable[candidate] * scale)) {
        lvl = candidate
      } else {
        break
      }
    }
    return lvl
  }

  fun xpProgressFraction(xp: Double, level: Int, prestigeRank: Int = 0): Float {
    if (level >= MAX_SKILL_LEVEL) return 1f
    val currentFloor = xpForLevel(level, prestigeRank)
    val nextFloor = xpForLevel(level + 1, prestigeRank)
    val span = (nextFloor - currentFloor).coerceAtLeast(1.0)
    return ((xp - currentFloor) / span).toFloat().coerceIn(0f, 1f)
  }

  fun miningBaseIntervalMs(): Long = 3000L
  fun fishingBaseIntervalMs(): Long = 3200L

  /**
   * Independent probability formula for Mining & Fishing.
   * Unlocking a higher tier never reduces previously unlocked probabilities.
   */
  fun gatheringSuccessChancePct(
    baseChancePct: Double,
    currentLevel: Int,
    requiredLevel: Int,
    equipmentBonusPct: Double,
    prestigeRank: Int,
    masteryLevel: Int,
    extraModifiersPct: Double,
    isRare: Boolean = false,
  ): Double {
    if (currentLevel < requiredLevel) return 0.0
    val levelAdvantage = (currentLevel - requiredLevel).coerceAtLeast(0) * if (isRare) 0.12 else 0.85
    val prestigeBonus = diminishingBonus(prestigeRank * 2.0, 25.0)
    val masteryBonus = diminishingBonus(masteryLevel * 0.35, 18.0)
    val raw = baseChancePct + levelAdvantage + equipmentBonusPct + prestigeBonus + masteryBonus + extraModifiersPct
    return if (isRare) {
      raw.coerceIn(0.25, 25.0)
    } else {
      raw.coerceIn(5.0, 96.0)
    }
  }

  fun thievingSuccessChancePct(
    baseSuccessPct: Double,
    currentLevel: Int,
    requiredLevel: Int,
    prestigeRank: Int,
    masteryLevel: Int,
    weatherModPct: Double,
  ): Double {
    if (currentLevel < requiredLevel) return 0.0
    val advantage = (currentLevel - requiredLevel) * 0.9
    val prestigeBonus = diminishingBonus(prestigeRank * 1.5, 15.0)
    val masteryBonus = diminishingBonus(masteryLevel * 0.3, 12.0)
    return (baseSuccessPct + advantage + prestigeBonus + masteryBonus + weatherModPct).coerceIn(15.0, 96.0)
  }

  fun masteryLevelFromXp(masteryXp: Double): Int {
    if (masteryXp <= 0.0) return 0
    return (floor(ln(1.0 + masteryXp / 25.0) * 14.0)).toInt().coerceIn(0, 99)
  }

  fun diminishingBonus(rawValue: Double, softCap: Double): Double {
    if (rawValue <= 0.0) return 0.0
    return softCap * (1.0 - kotlin.math.exp(-rawValue / softCap))
  }

  fun prestigeSkillXpBonusPct(prestigeRank: Int): Double = prestigeRank * 5.0

  fun prestigeEfficiencyBonusPct(prestigeRank: Int): Double = diminishingBonus(prestigeRank * 2.0, 40.0)

  fun prestigePointsEarned(skill: SkillId, skillPrestigeRankAfter: Int): Long {
    val base = 10L
    val rankBonus = (skillPrestigeRankAfter - 1) * 3L
    return base + rankBonus
  }

  fun effectiveDurationMs(baseDurationMs: Long, speedBonusPct: Double): Long {
    val multiplier = 1.0 / (1.0 + speedBonusPct.coerceAtLeast(0.0) / 100.0)
    val minAllowed = (baseDurationMs * MIN_DURATION_RATIO).toLong().coerceAtLeast(500L)
    return max(minAllowed, (baseDurationMs * multiplier).toLong())
  }

  fun rollEquipmentRarity(luckBonusPct: Double, random: Random): Rarity {
    // Higher luck subtly shifts weight toward higher tiers without guaranteeing top rarities
    val luckFactor = 1.0 + (luckBonusPct.coerceAtLeast(0.0) / 100.0)
    val weights = Rarity.entries.map { rarity ->
      if (rarity == Rarity.COMMON) {
        rarity.dropWeight
      } else {
        rarity.dropWeight * (1.0 + (luckFactor - 1.0) * (rarity.tier * 0.18))
      }
    }
    val total = weights.sum()
    var roll = random.nextDouble() * total
    for (i in Rarity.entries.indices) {
      roll -= weights[i]
      if (roll <= 0.0) return Rarity.entries[i]
    }
    return Rarity.COMMON
  }

  fun enhancementMultiplier(enhancementLevel: Int): Double {
    return 1.0 + enhancementLevel.coerceIn(0, MAX_ENHANCEMENT_LEVEL) * 0.06
  }

  fun computeMonsterMasteryBonusPct(kills: Long): Double {
    val milestones = listOf(100L, 500L, 1_000L, 2_500L, 5_000L, 10_000L, 25_000L, 50_000L)
    val reached = milestones.count { kills >= it }
    return reached * 3.0 // Up to +24% vs that monster
  }

  fun combatLevel(skills: Map<SkillId, Int>): Int {
    val atk = skills[SkillId.ATTACK] ?: 1
    val str = skills[SkillId.STRENGTH] ?: 1
    val def = skills[SkillId.DEFENSE] ?: 1
    val rng = skills[SkillId.RANGED] ?: 1
    val melee = (atk + str) / 2.0
    val offensive = max(melee, rng.toDouble())
    return floor((offensive * 0.65 + def * 0.35)).toInt().coerceAtLeast(1)
  }

  fun formatNumber(value: Long): String {
    return when {
      value >= 1_000_000_000L -> String.format("%.2fB", value / 1_000_000_000.0)
      value >= 1_000_000L -> String.format("%.2fM", value / 1_000_000.0)
      value >= 10_000L -> String.format("%.1fK", value / 1_000.0)
      else -> value.toString()
    }
  }
}
