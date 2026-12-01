package com.example.game.model

import kotlinx.serialization.Serializable

@Serializable
enum class ItemCategory(val displayName: String) {
  WEAPONS("Weapons"),
  ARMOR("Armor"),
  ACCESSORIES("Accessories"),
  TOOLS("Tools"),
  RESOURCES("Resources"),
  COMPONENTS("Components"),
  RAW_FOOD("Raw Food"),
  COOKED_FOOD("Cooked Food"),
  POTIONS("Potions"),
  AMMUNITION("Ammunition"),
  SPECIAL("Special"),
}

@Serializable
enum class EquipmentSlot(val displayName: String) {
  HELMET("Helmet"),
  CHEST("Chest"),
  LEGS("Legs"),
  GLOVES("Gloves"),
  BOOTS("Boots"),
  MAIN_HAND("Main Hand"),
  OFF_HAND("Off Hand"),
  CAPE("Cape"),
  AMULET("Amulet"),
  RING("Ring"),
  ACCESSORY("Accessory"),
  AMMUNITION("Ammunition"),
}

@Serializable
enum class LoadoutType(val displayName: String) {
  MELEE("Melee"),
  RANGED("Ranged"),
  SKILLING("Skilling"),
}

@Serializable
enum class CombatStyle(val displayName: String) {
  MELEE("Melee"),
  RANGED("Ranged"),
}

@Serializable
enum class MeleeTrainingFocus(val displayName: String) {
  ATTACK("Attack"),
  STRENGTH("Strength"),
  DEFENSE("Defense"),
  BALANCED("Balanced"),
}

@Serializable
enum class RangedTrainingFocus(val displayName: String) {
  RANGED_ONLY("Ranged"),
  RANGED_DEFENSE("Ranged + Defense"),
}

@Serializable
enum class WeaponClass(
  val displayName: String,
  val combatStyle: CombatStyle,
  val isTwoHanded: Boolean,
  val consumesAmmoType: AmmoType? = null,
) {
  DAGGER("Dagger", CombatStyle.MELEE, false),
  SWORD("Sword", CombatStyle.MELEE, false),
  AXE("Axe", CombatStyle.MELEE, false),
  SPEAR("Spear", CombatStyle.MELEE, false),
  MACE("Mace", CombatStyle.MELEE, false),
  GREATSWORD("Greatsword", CombatStyle.MELEE, true),
  BATTLEAXE("Battleaxe", CombatStyle.MELEE, true),
  SHORTBOW("Shortbow", CombatStyle.RANGED, true, AmmoType.ARROW),
  LONGBOW("Longbow", CombatStyle.RANGED, true, AmmoType.ARROW),
  CROSSBOW("Crossbow", CombatStyle.RANGED, false, AmmoType.BOLT),
  HEAVY_CROSSBOW("Heavy Crossbow", CombatStyle.RANGED, true, AmmoType.BOLT),
  THROWING_KNIFE("Throwing Knife", CombatStyle.RANGED, false, AmmoType.THROWN),
  JAVELIN("Javelin", CombatStyle.RANGED, false, AmmoType.THROWN),
}

@Serializable
enum class AmmoType(val displayName: String) {
  ARROW("Arrows"),
  BOLT("Bolts"),
  THROWN("Thrown"),
}

@Serializable
enum class ToolKind {
  PICKAXE,
  AXE,
  FISHING_ROD,
}

@Serializable
enum class MaterialTier(val tier: Int, val displayName: String, val requiredLevel: Int) {
  COPPER(1, "Copper", 1),
  BRONZE(2, "Bronze", 10),
  IRON(3, "Iron", 20),
  STEEL(4, "Steel", 35),
  NICKEL_STEEL(5, "Nickel Steel", 50),
  COBALT_STEEL(6, "Cobalt Steel", 65),
  TITANIUM(7, "Titanium", 85),
  TUNGSTEN_ALLOY(8, "Tungsten Alloy", 105),
  PLATINUM_ALLOY(9, "Platinum Alloy", 120),
  CLOTH(1, "Cloth", 1),
  LEATHER(2, "Leather", 10),
  HARDENED_LEATHER(3, "Hardened Leather", 20),
  REINFORCED_LEATHER(4, "Reinforced Leather", 35),
  WOLF_HIDE(5, "Wolf Hide", 50),
  BEAR_HIDE(6, "Bear Hide", 65),
  CROCODILE_HIDE(7, "Crocodile Hide", 85),
  DRAGON_HIDE(8, "Dragon Hide", 105),
  DRAGON_SCALE(9, "Dragon Scale", 120),
  NONE(0, "Standard", 1),
}

@Serializable
data class EquipmentStats(
  val minDamage: Int = 0,
  val maxDamage: Int = 0,
  val accuracy: Int = 0,
  val defense: Int = 0,
  val maxHpBonus: Int = 0,
  val attackIntervalMs: Long = 0L,
  val critChancePct: Double = 0.0,
  val critDamagePct: Double = 0.0,
  val evasionPct: Double = 0.0,
  val damageReductionPct: Double = 0.0,
  val armorPenetrationPct: Double = 0.0,
  val lifestealPct: Double = 0.0,
  val gatheringSpeedPct: Double = 0.0,
  val gatheringYieldPct: Double = 0.0,
  val gatheringSuccessPct: Double = 0.0,
  val rareFindPct: Double = 0.0,
  val productionSpeedPct: Double = 0.0,
)

@Serializable
data class ItemDefinition(
  val id: String,
  val name: String,
  val category: ItemCategory,
  val description: String,
  val sources: String,
  val uses: String,
  val sellValue: Long,
  val spriteKey: String,
  val stackable: Boolean = true,
  val healAmount: Int = 0,
  val fuelUnits: Int = 0,
  val slot: EquipmentSlot? = null,
  val weaponClass: WeaponClass? = null,
  val toolKind: ToolKind? = null,
  val ammoType: AmmoType? = null,
  val materialTier: MaterialTier = MaterialTier.NONE,
  val requiredSkill: SkillId? = null,
  val requiredLevel: Int = 1,
  val loadoutTags: Set<LoadoutType> = emptySet(),
  val baseStats: EquipmentStats = EquipmentStats(),
  val potionEffect: PotionSpec? = null,
  val prayerXpValue: Double = 0.0,
  val devotionPoints: Int = 0,
)

@Serializable
data class PotionSpec(
  val id: String,
  val name: String,
  val effectType: PotionEffectType,
  val strengthPct: Double,
  val flatHeal: Int = 0,
  val durationSec: Long,
)

@Serializable
enum class PotionEffectType(val displayName: String) {
  ATTACK("Attack"),
  STRENGTH("Strength"),
  DEFENSE("Defense"),
  RANGED("Ranged"),
  HEALING("Healing"),
  LUCK("Luck"),
  EXPERIENCE("Experience"),
  MINING("Mining"),
  FISHING("Fishing"),
  WOODCUTTING("Woodcutting"),
  SMITHING("Smithing"),
  CRAFTING("Crafting"),
  COOKING("Cooking"),
}

@Serializable
data class EquipmentInstance(
  val instanceId: String,
  val itemId: String,
  val rarity: Rarity = Rarity.COMMON,
  val enhancementLevel: Int = 0,
  val locked: Boolean = false,
)

@Serializable
data class InventoryState(
  val stacks: Map<String, Long> = emptyMap(),
  val reservedStacks: Map<String, Long> = emptyMap(),
  val equipment: Map<String, EquipmentInstance> = emptyMap(),
  val reservedEquipmentIds: Set<String> = emptySet(),
)
