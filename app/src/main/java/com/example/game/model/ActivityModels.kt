package com.example.game.model

import kotlinx.serialization.Serializable

@Serializable
enum class PrimaryActivityType(val displayName: String) {
  IDLE("Idle"),
  MINING("Mining"),
  FISHING("Fishing"),
  WOODCUTTING("Woodcutting"),
  SMITHING("Smithing"),
  CRAFTING("Crafting"),
  ALCHEMY("Alchemy"),
  ENCHANTING("Enchanting"),
  PRAYER("Prayer"),
  THIEVING("Thieving"),
  COMBAT("Combat"),
  HUNTING("Hunting"),
  FORGING("Forging"),
  PRESTIGE("Skill Prestige"),
}

@Serializable
data class ActivePrimaryActivity(
  val type: PrimaryActivityType = PrimaryActivityType.IDLE,
  val targetId: String = "",
  val targetName: String = "",
  val startedAtMs: Long = 0L,
  val baseDurationMs: Long = 0L,
  val effectiveDurationMs: Long = 0L,
  val elapsedMs: Long = 0L,
  val batchRemaining: Int = 0, // -1 for continuous/auto-repeat, >0 for finite batch
  val batchTotal: Int = 0,
  val targetInstanceIds: List<String> = emptyList(), // For Forge or Enchanting
  val extraParam: String = "", // e.g., hunting stars or forge target rarity
)

@Serializable
data class ActiveCookingBatch(
  val recipeId: String,
  val foodName: String,
  val fuelLogId: String,
  val fuelUnitsPerPortion: Int,
  val totalPortions: Int,
  val completedPortions: Int = 0,
  val reservedRawFood: Int,
  val reservedLogs: Int,
  val availableFuelUnits: Int,
  val baseDurationMs: Long,
  val effectiveDurationMs: Long,
  val elapsedMs: Long = 0L,
  val startedAtMs: Long = 0L,
)

@Serializable
data class CombatEncounterState(
  val monsterId: String = "",
  val isHunting: Boolean = false,
  val huntDifficultyStars: Int = 1,
  val isRealmBoss: Boolean = false,
  val enemyCurrentHp: Int = 0,
  val enemyMaxHp: Int = 0,
  val playerAttackElapsedMs: Long = 0L,
  val enemyAttackElapsedMs: Long = 0L,
  val foodCooldownRemainingMs: Long = 0L,
  val enemyPhase: Int = 1,
  val enemyTempArmor: Int = 0,
  val killsThisSession: Int = 0,
  val stunRemainingMs: Long = 0L,
)

@Serializable
data class CombatAutomationSettings(
  val autoFight: Boolean = true,
  val autoRepeat: Boolean = true,
  val autoHeal: Boolean = true,
  val healThresholdPct: Int = 50,
  val autoPotion: Boolean = false,
  val autoLoot: Boolean = true,
  val autoEquip: Boolean = false,
  val autoSell: Boolean = false,
  val autoSellMaxRarityTier: Int = 2, // Uncommon and below
  val stopOnOutOfFood: Boolean = false,
  val stopOnOutOfAmmo: Boolean = true,
  val preferredStyle: CombatStyle = CombatStyle.MELEE,
  val meleeFocus: MeleeTrainingFocus = MeleeTrainingFocus.BALANCED,
  val rangedFocus: RangedTrainingFocus = RangedTrainingFocus.RANGED_ONLY,
  val equippedFoodId: String = "cooked_shrimp",
)

@Serializable
data class ActivePotionState(
  val potionId: String,
  val effectType: PotionEffectType,
  val strengthPct: Double,
  val expiresAtMs: Long,
)

@Serializable
data class ActiveBlessingState(
  val blessingId: String,
  val expiresAtMs: Long,
)

@Serializable
data class DerivedPlayerStats(
  val maxHp: Int,
  val attackLevel: Int,
  val strengthLevel: Int,
  val defenseLevel: Int,
  val rangedLevel: Int,
  val accuracy: Int,
  val minDamage: Int,
  val maxDamage: Int,
  val attackIntervalMs: Long,
  val defense: Int,
  val critChancePct: Double,
  val critDamagePct: Double,
  val evasionPct: Double,
  val lifestealPct: Double,
  val damageReductionPct: Double,
  val armorPenetrationPct: Double,
  val gatheringSpeedBonusPct: Double,
  val gatheringYieldBonusPct: Double,
  val productionSpeedBonusPct: Double,
  val xpBonusPct: Double,
  val goldBonusPct: Double,
  val rareFindBonusPct: Double,
)
