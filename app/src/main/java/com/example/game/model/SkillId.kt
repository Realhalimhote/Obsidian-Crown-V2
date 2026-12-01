package com.example.game.model

import kotlinx.serialization.Serializable

@Serializable
enum class SkillCategory(val displayName: String) {
  COMBAT("Combat"),
  GATHERING("Gathering"),
  PRODUCTION("Production"),
  UTILITY("Utility"),
}

@Serializable
enum class SkillId(
  val displayName: String,
  val category: SkillCategory,
  val description: String,
) {
  ATTACK("Attack", SkillCategory.COMBAT, "Improves melee accuracy and unlocks higher melee weapon tiers."),
  STRENGTH("Strength", SkillCategory.COMBAT, "Increases melee physical damage."),
  DEFENSE("Defense", SkillCategory.COMBAT, "Reduces incoming damage, boosts evasion, and unlocks armor tiers."),
  RANGED("Ranged", SkillCategory.COMBAT, "Improves ranged accuracy, damage, and unlocks bows, crossbows, and hide armor."),
  WOODCUTTING("Woodcutting", SkillCategory.GATHERING, "Chop timber for fuel, shafts, handles, and bows."),
  MINING("Mining", SkillCategory.GATHERING, "Extract coal, metals, and rare gems from the shared mining vein."),
  FISHING("Fishing", SkillCategory.GATHERING, "Catch raw fish from the shared fishing spot."),
  COOKING("Cooking", SkillCategory.PRODUCTION, "Passive culinary station burning wood fuel to prepare healing food."),
  SMITHING("Smithing", SkillCategory.PRODUCTION, "Smelt ores into alloys and forge metal weapons, armor, and tools."),
  CRAFTING("Crafting", SkillCategory.PRODUCTION, "Process hides, wool, wood, and gems into ranged gear and jewelry."),
  ALCHEMY("Alchemy", SkillCategory.PRODUCTION, "Brew combat and skilling tonics from herbs and monster reagents."),
  ENCHANTING("Enchanting", SkillCategory.PRODUCTION, "Physically reinforce equipment using gems and crystal shards."),
  PRAYER("Prayer", SkillCategory.UTILITY, "Offer bones and remains to unlock passive realm blessings."),
  THIEVING("Thieving", SkillCategory.UTILITY, "Pickpocket villagers, merchants, guards, and nobles for gold and goods."),
  HUNTING("Hunting", SkillCategory.UTILITY, "Take on timed star-rated contracts against fierce beasts and alphas."),
}

@Serializable
data class SkillProgress(
  val xp: Double = 0.0,
  val level: Int = 1,
  val prestigeRank: Int = 0,
  val highestLevel: Int = 1,
  val lifetimeXp: Double = 0.0,
)
