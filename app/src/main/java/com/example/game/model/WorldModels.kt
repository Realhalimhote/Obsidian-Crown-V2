package com.example.game.model

import kotlinx.serialization.Serializable

@Serializable
enum class WeatherType(val displayName: String, val description: String) {
  CLEAR("Clear", "+10% Gathering Speed"),
  RAIN("Rain", "+15% Fishing Catch Chance"),
  FOG("Fog", "-8% Combat Accuracy, +10% Thieving Success"),
  SNOW("Snow", "+12% Rare Discovery in Cold Regions"),
}

@Serializable
enum class SeasonType(val displayName: String, val description: String) {
  SPRING("Spring", "+10% Resource Acquisition"),
  SUMMER("Summer", "+10% Production Speed"),
  AUTUMN("Autumn", "+10% Resource Yield"),
  WINTER("Winter", "+15% Rare Item Discovery"),
}

@Serializable
data class MiningMineralEntry(
  val itemId: String,
  val name: String,
  val requiredLevel: Int,
  val baseChancePct: Double,
  val xpPerExtract: Double,
  val isRare: Boolean = false,
)

@Serializable
data class FishingSpeciesEntry(
  val itemId: String,
  val name: String,
  val requiredLevel: Int,
  val baseChancePct: Double,
  val xpPerCatch: Double,
  val isRare: Boolean = false,
)

@Serializable
data class TreeDefinition(
  val id: String,
  val name: String,
  val logItemId: String,
  val requiredLevel: Int,
  val baseDurationMs: Long,
  val xpReward: Double,
  val rareHerbId: String,
)

@Serializable
data class CookingRecipe(
  val id: String,
  val name: String,
  val rawFoodId: String,
  val cookedFoodId: String,
  val requiredLevel: Int,
  val baseDurationMs: Long,
  val fuelUnits: Int,
  val xpReward: Double,
)

@Serializable
data class ProductionRecipe(
  val id: String,
  val skill: SkillId,
  val name: String,
  val categoryLabel: String,
  val requiredLevel: Int,
  val baseDurationMs: Long,
  val xpReward: Double,
  val inputs: Map<String, Int>,
  val outputItemId: String,
  val outputQty: Int = 1,
)

@Serializable
data class ThievingTarget(
  val id: String,
  val name: String,
  val requiredLevel: Int,
  val baseDurationMs: Long,
  val baseSuccessPct: Double,
  val xpReward: Double,
  val failDamage: Int,
  val failStunMs: Long,
  val minGold: Long,
  val maxGold: Long,
  val lootEntries: List<LootEntry>,
)

@Serializable
data class PrayerBlessing(
  val id: String,
  val name: String,
  val requiredLevel: Int,
  val devotionCost: Int,
  val durationSec: Long,
  val description: String,
  val statKey: String,
  val bonusPct: Double,
)

@Serializable
data class LootEntry(
  val itemId: String,
  val chancePct: Double,
  val minQty: Int = 1,
  val maxQty: Int = 1,
  val isEquipment: Boolean = false,
  val isRare: Boolean = false,
)

@Serializable
data class MonsterDefinition(
  val id: String,
  val name: String,
  val regionId: String,
  val level: Int,
  val maxHp: Int,
  val minDamage: Int,
  val maxDamage: Int,
  val attackIntervalMs: Long,
  val accuracy: Int,
  val defense: Int,
  val xpReward: Double,
  val minGold: Long,
  val maxGold: Long,
  val isBoss: Boolean = false,
  val hasArmorPhase: Boolean = false,
  val hasEnragePhase: Boolean = false,
  val lootTable: List<LootEntry>,
  val petDropId: String? = null,
  val petDropChancePct: Double = 0.0,
  val spriteKey: String,
)

@Serializable
data class RegionDefinition(
  val id: String,
  val name: String,
  val requiredCombatLevel: Int,
  val unlockGoldCost: Long,
  val requiredPreviousBossId: String? = null,
  val bossId: String,
  val monsterIds: List<String>,
  val description: String,
  val uniqueResourceHint: String,
)

@Serializable
data class PetDefinition(
  val id: String,
  val name: String,
  val sourceHint: String,
  val description: String,
  val bonusType: String,
  val baseBonusPct: Double,
  val spriteKey: String,
)

@Serializable
data class QuestDefinition(
  val id: String,
  val title: String,
  val category: String, // Intro, Progression, Daily, Weekly, Combat, Skill, Collection, Boss
  val description: String,
  val metricKey: String,
  val targetAmount: Long,
  val rewardGold: Long,
  val rewardItemId: String? = null,
  val rewardItemQty: Int = 0,
  val rewardSkillXpSkill: SkillId? = null,
  val rewardSkillXp: Double = 0.0,
)

@Serializable
data class AchievementDefinition(
  val id: String,
  val title: String,
  val description: String,
  val metricKey: String,
  val targetAmount: Long,
  val rewardGold: Long,
  val rewardTitle: String,
  val permanentBonusDesc: String,
  val bonusKey: String,
  val bonusPct: Double,
)

@Serializable
data class PrestigeShopUpgrade(
  val id: String,
  val name: String,
  val description: String,
  val maxLevel: Int,
  val baseCost: Int,
  val costStep: Int,
  val bonusPerLevelPct: Double,
)

@Serializable
data class TownProjectDefinition(
  val id: String,
  val name: String,
  val description: String,
  val requiredGold: Long,
  val requiredResourceId: String,
  val requiredResourceQty: Long,
  val buffDurationSec: Long,
  val bonusPct: Double,
)

@Serializable
data class RealmTrialBoss(
  val id: String,
  val name: String,
  val monsterId: String,
  val dailyAttemptLimit: Int,
  val damageMilestones: List<Long>,
  val rewardItemId: String,
  val petId: String,
)
