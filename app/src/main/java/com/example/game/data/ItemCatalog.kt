package com.example.game.data

import com.example.game.model.*

object ItemCatalog {
  val items: Map<String, ItemDefinition> by lazy { buildAllItems().associateBy { it.id } }

  fun get(id: String): ItemDefinition? = items[id]

  private fun buildAllItems(): List<ItemDefinition> {
    val list = mutableListOf<ItemDefinition>()

    // --- 1. MINING ORES & GEMS ---
    val ores = listOf(
      Triple("coal", "Coal", 4L),
      Triple("copper_ore", "Copper Ore", 6L),
      Triple("tin_ore", "Tin Ore", 8L),
      Triple("iron_ore", "Iron Ore", 14L),
      Triple("silver_ore", "Silver Ore", 24L),
      Triple("gold_ore", "Gold Ore", 36L),
      Triple("zinc_ore", "Zinc Ore", 44L),
      Triple("nickel_ore", "Nickel Ore", 58L),
      Triple("cobalt_ore", "Cobalt Ore", 76L),
      Triple("titanium_ore", "Titanium Ore", 110L),
      Triple("tungsten_ore", "Tungsten Ore", 155L),
      Triple("platinum_ore", "Platinum Ore", 220L),
    )
    ores.forEach { (id, name, valGold) ->
      list += ItemDefinition(
        id = id,
        name = name,
        category = ItemCategory.RESOURCES,
        description = "Raw mineral extracted from the shared mining vein.",
        sources = "Mining",
        uses = "Smelting bars in Smithing",
        sellValue = valGold,
        spriteKey = "ore_$id",
      )
    }

    val rareMining = listOf(
      Triple("quartz", "Quartz", 30L),
      Triple("ruby", "Ruby", 85L),
      Triple("sapphire", "Sapphire", 115L),
      Triple("emerald", "Emerald", 150L),
      Triple("diamond", "Diamond", 260L),
      Triple("fossil", "Fossil", 95L),
      Triple("treasure_chest", "Treasure Chest", 350L),
      Triple("crystal_shard", "Crystal Shard", 140L),
      Triple("pearl", "Pearl", 120L),
      Triple("old_chest", "Old Chest", 220L),
    )
    rareMining.forEach { (id, name, valGold) ->
      list += ItemDefinition(
        id = id,
        name = name,
        category = ItemCategory.SPECIAL,
        description = "Rare discovery unearthed while gathering or exploring.",
        sources = "Mining, Fishing, Monster Drops, Thieving",
        uses = "Crafting jewelry, Enchanting gear, or selling for gold",
        sellValue = valGold,
        spriteKey = "gem_$id",
      )
    }

    // --- 2. WOODCUTTING LOGS ---
    val logs = listOf(
      Triple("pine_logs", "Pine Logs", 1 to 3L),
      Triple("birch_logs", "Birch Logs", 2 to 6L),
      Triple("oak_logs", "Oak Logs", 3 to 11L),
      Triple("maple_logs", "Maple Logs", 4 to 18L),
      Triple("willow_logs", "Willow Logs", 5 to 26L),
      Triple("cedar_logs", "Cedar Logs", 6 to 38L),
      Triple("mahogany_logs", "Mahogany Logs", 8 to 54L),
      Triple("redwood_logs", "Redwood Logs", 10 to 80L),
      Triple("ebony_logs", "Ebony Logs", 12 to 115L),
    )
    logs.forEach { (id, name, fuelAndGold) ->
      list += ItemDefinition(
        id = id,
        name = name,
        category = ItemCategory.RESOURCES,
        description = "Timber providing ${fuelAndGold.first} fuel units for Cooking.",
        sources = "Woodcutting",
        uses = "Cooking fuel, Bows, Handles, Arrows",
        sellValue = fuelAndGold.second,
        spriteKey = "log_$id",
        fuelUnits = fuelAndGold.first,
      )
    }

    // --- 3. HERBS, BAIT, COMPONENTS, MONSTER MATERIALS, BONES ---
    val herbsAndComponents = listOf(
      Triple("bait", "Fishing Bait", 3L),
      Triple("meadow_herb", "Meadow Herb", 8L),
      Triple("sea_herb", "Sea Herb", 12L),
      Triple("cave_moss", "Cave Moss", 18L),
      Triple("bitter_root", "Bitter Root", 28L),
      Triple("sunleaf", "Sunleaf", 42L),
      Triple("frost_blossom", "Frost Blossom", 65L),
      Triple("ember_dust", "Ember Dust", 95L),
      Triple("feathers", "Feathers", 4L),
      Triple("wool", "Wool", 6L),
      Triple("cloth", "Cloth", 12L),
      Triple("hide", "Hide", 8L),
      Triple("leather", "Leather", 16L),
      Triple("hardened_leather", "Hardened Leather", 28L),
      Triple("reinforced_leather", "Reinforced Leather", 44L),
      Triple("wolf_hide", "Wolf Hide", 60L),
      Triple("bear_hide", "Bear Hide", 85L),
      Triple("crocodile_hide", "Crocodile Hide", 120L),
      Triple("dragon_hide", "Dragon Hide", 170L),
      Triple("dragon_scales", "Dragon Scales", 230L),
      Triple("wolf_fang", "Wolf Fang", 35L),
      Triple("dragon_claws", "Dragon Claws", 190L),
      Triple("bowstring", "Bowstring", 14L),
      Triple("wooden_handle", "Wooden Handle", 10L),
      Triple("flax", "Flax", 6L),
      Triple("bird_nest", "Bird Nest", 45L),
    )
    herbsAndComponents.forEach { (id, name, valGold) ->
      val cat = if (id in listOf("wool", "hide", "flax", "feathers")) ItemCategory.RESOURCES else ItemCategory.COMPONENTS
      list += ItemDefinition(
        id = id,
        name = name,
        category = cat,
        description = "Material used in Crafting, Alchemy, or Fishing.",
        sources = "Woodcutting, Monster Drops, Thieving, Crafting",
        uses = "Crafting gear, Brewing potions, Fishing",
        sellValue = valGold,
        spriteKey = "comp_$id",
      )
    }

    val bonesList = listOf(
      Triple("bones", "Bones", 15.0 to 1),
      Triple("large_bones", "Large Bones", 45.0 to 3),
      Triple("dragon_bones", "Dragon Bones", 140.0 to 8),
      Triple("boss_remains", "Boss Remains", 320.0 to 20),
    )
    bonesList.forEach { (id, name, xpDev) ->
      list += ItemDefinition(
        id = id,
        name = name,
        category = ItemCategory.SPECIAL,
        description = "Ceremonial remains offered during Prayer training.",
        sources = "Monster Drops, Bosses",
        uses = "Prayer offerings (+${xpDev.first.toInt()} XP, +${xpDev.second} Devotion)",
        sellValue = (xpDev.second * 12L),
        spriteKey = "bones_$id",
        prayerXpValue = xpDev.first,
        devotionPoints = xpDev.second,
      )
    }

    // --- 4. METAL BARS ---
    val bars = listOf(
      Triple("copper_bar", "Copper Bar", 14L),
      Triple("bronze_bar", "Bronze Bar", 24L),
      Triple("iron_bar", "Iron Bar", 36L),
      Triple("steel_bar", "Steel Bar", 56L),
      Triple("silver_bar", "Silver Bar", 65L),
      Triple("gold_bar", "Gold Bar", 95L),
      Triple("brass_bar", "Brass Bar", 82L),
      Triple("nickel_steel_bar", "Nickel Steel Bar", 125L),
      Triple("cobalt_steel_bar", "Cobalt Steel Bar", 175L),
      Triple("titanium_bar", "Titanium Bar", 245L),
      Triple("tungsten_alloy_bar", "Tungsten Alloy Bar", 340L),
      Triple("platinum_alloy_bar", "Platinum Alloy Bar", 480L),
    )
    bars.forEach { (id, name, valGold) ->
      list += ItemDefinition(
        id = id,
        name = name,
        category = ItemCategory.COMPONENTS,
        description = "Refined metal ingot ready for forging.",
        sources = "Smithing (Smelting), Thieving, Monster Drops",
        uses = "Forging weapons, armor, tools, and jewelry",
        sellValue = valGold,
        spriteKey = "bar_$id",
      )
    }

    // --- 5. RAW & COOKED FOOD ---
    data class FoodSpec(val rawId: String, val rawName: String, val cookedId: String, val cookedName: String, val heal: Int, val rawVal: Long, val cookedVal: Long)
    val foods = listOf(
      FoodSpec("raw_shrimp", "Raw Shrimp", "cooked_shrimp", "Cooked Shrimp", 5, 4L, 9L),
      FoodSpec("raw_chicken", "Raw Chicken", "cooked_chicken", "Cooked Chicken", 10, 5L, 12L),
      FoodSpec("raw_sardine", "Raw Sardine", "cooked_sardine", "Cooked Sardine", 15, 7L, 16L),
      FoodSpec("raw_lamb", "Raw Lamb", "cooked_lamb", "Cooked Lamb", 18, 9L, 20L),
      FoodSpec("raw_beef", "Raw Beef", "cooked_beef", "Cooked Beef", 20, 11L, 24L),
      FoodSpec("raw_perch", "Raw Perch", "cooked_perch", "Cooked Perch", 25, 13L, 29L),
      FoodSpec("raw_trout", "Raw Trout", "cooked_trout", "Cooked Trout", 30, 16L, 35L),
      FoodSpec("raw_pork", "Raw Pork", "cooked_pork", "Cooked Pork", 40, 20L, 44L),
      FoodSpec("raw_bass", "Raw Bass", "cooked_bass", "Cooked Bass", 45, 23L, 50L),
      FoodSpec("raw_salmon", "Raw Salmon", "cooked_salmon", "Cooked Salmon", 50, 28L, 62L),
      FoodSpec("raw_meat", "Raw Meat", "cooked_meat", "Cooked Meat", 55, 30L, 68L),
      FoodSpec("raw_cod", "Raw Cod", "cooked_cod", "Cooked Cod", 60, 36L, 78L),
      FoodSpec("raw_crab", "Raw Crab", "cooked_crab", "Cooked Crab", 75, 45L, 96L),
      FoodSpec("raw_tuna", "Raw Tuna", "cooked_tuna", "Cooked Tuna", 90, 56L, 120L),
      FoodSpec("raw_lobster", "Raw Lobster", "cooked_lobster", "Cooked Lobster", 110, 72L, 155L),
      FoodSpec("raw_eel", "Raw Eel", "cooked_eel", "Cooked Eel", 140, 92L, 195L),
      FoodSpec("raw_swordfish", "Raw Swordfish", "cooked_swordfish", "Cooked Swordfish", 180, 125L, 260L),
      FoodSpec("raw_shark", "Raw Shark", "cooked_shark", "Cooked Shark", 250, 175L, 360L),
      FoodSpec("raw_sturgeon", "Raw Sturgeon", "cooked_sturgeon", "Cooked Sturgeon", 350, 240L, 490L),
    )
    foods.forEach { f ->
      list += ItemDefinition(
        id = f.rawId,
        name = f.rawName,
        category = ItemCategory.RAW_FOOD,
        description = "Uncooked food that must be prepared with wood fuel in Cooking.",
        sources = "Fishing, Monster Drops",
        uses = "Cooking into ${f.cookedName}",
        sellValue = f.rawVal,
        spriteKey = "food_${f.rawId}",
      )
      list += ItemDefinition(
        id = f.cookedId,
        name = f.cookedName,
        category = ItemCategory.COOKED_FOOD,
        description = "Restores ${f.heal} Health during Combat.",
        sources = "Cooking",
        uses = "Combat healing (+${f.heal} HP)",
        sellValue = f.cookedVal,
        spriteKey = "food_${f.cookedId}",
        healAmount = f.heal,
      )
    }

    // --- 6. AMMUNITION ---
    val ammoTiers = listOf(
      Triple("copper", "Copper", 1 to 5),
      Triple("bronze", "Bronze", 10 to 9),
      Triple("iron", "Iron", 20 to 14),
      Triple("steel", "Steel", 35 to 21),
      Triple("nickel_steel", "Nickel Steel", 50 to 30),
      Triple("cobalt_steel", "Cobalt Steel", 65 to 41),
      Triple("titanium", "Titanium", 85 to 55),
      Triple("tungsten_alloy", "Tungsten", 105 to 72),
      Triple("platinum_alloy", "Platinum", 120 to 95),
    )
    ammoTiers.forEach { (key, label, lvlDmg) ->
      val (reqLvl, dmg) = lvlDmg
      list += ItemDefinition(
        id = "${key}_arrow",
        name = "$label Arrows",
        category = ItemCategory.AMMUNITION,
        description = "Arrows fired by Shortbows and Longbows (+$dmg damage).",
        sources = "Crafting",
        uses = "Ranged Combat (Bows)",
        sellValue = (reqLvl / 3L).coerceAtLeast(2L),
        spriteKey = "ammo_arrow",
        slot = EquipmentSlot.AMMUNITION,
        ammoType = AmmoType.ARROW,
        requiredSkill = SkillId.RANGED,
        requiredLevel = reqLvl,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = dmg / 2, maxDamage = dmg, accuracy = dmg),
      )
      list += ItemDefinition(
        id = "${key}_bolt",
        name = "$label Bolts",
        category = ItemCategory.AMMUNITION,
        description = "Heavy bolts fired by Crossbows (+${dmg + 2} damage, armor piercing).",
        sources = "Crafting",
        uses = "Ranged Combat (Crossbows)",
        sellValue = (reqLvl / 2L).coerceAtLeast(3L),
        spriteKey = "ammo_bolt",
        slot = EquipmentSlot.AMMUNITION,
        ammoType = AmmoType.BOLT,
        requiredSkill = SkillId.RANGED,
        requiredLevel = reqLvl,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = dmg / 2 + 1, maxDamage = dmg + 2, accuracy = dmg + 2, armorPenetrationPct = 4.0),
      )
    }

    // --- 7. TOOLS (PICKAXES, AXES, FISHING RODS) ---
    val meleeMaterials = listOf(
      MaterialTier.COPPER,
      MaterialTier.BRONZE,
      MaterialTier.IRON,
      MaterialTier.STEEL,
      MaterialTier.NICKEL_STEEL,
      MaterialTier.COBALT_STEEL,
      MaterialTier.TITANIUM,
      MaterialTier.TUNGSTEN_ALLOY,
      MaterialTier.PLATINUM_ALLOY,
    )
    meleeMaterials.forEach { mat ->
      val tier = mat.tier
      val key = mat.name.lowercase()
      val speed = tier * 4.5
      val success = tier * 2.8
      val yieldBonus = tier * 3.5
      val rareBonus = tier * 0.9

      list += ItemDefinition(
        id = "${key}_pickaxe",
        name = "${mat.displayName} Pickaxe",
        category = ItemCategory.TOOLS,
        description = "Mining pickaxe (+${speed.toInt()}% speed, +${success.toInt()}% extraction, +${yieldBonus.toInt()}% yield).",
        sources = "Smithing",
        uses = "Mining (Skilling Loadout)",
        sellValue = tier * 45L,
        spriteKey = "tool_pickaxe",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        toolKind = ToolKind.PICKAXE,
        materialTier = mat,
        requiredSkill = SkillId.MINING,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.SKILLING),
        baseStats = EquipmentStats(
          gatheringSpeedPct = speed,
          gatheringSuccessPct = success,
          gatheringYieldPct = yieldBonus,
          rareFindPct = rareBonus,
        ),
      )

      list += ItemDefinition(
        id = "${key}_wood_axe",
        name = "${mat.displayName} Wood Axe",
        category = ItemCategory.TOOLS,
        description = "Woodcutting axe (+${speed.toInt()}% chopping speed, +${yieldBonus.toInt()}% extra log chance).",
        sources = "Smithing",
        uses = "Woodcutting (Skilling Loadout)",
        sellValue = tier * 42L,
        spriteKey = "tool_axe",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        toolKind = ToolKind.AXE,
        materialTier = mat,
        requiredSkill = SkillId.WOODCUTTING,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.SKILLING),
        baseStats = EquipmentStats(
          gatheringSpeedPct = speed,
          gatheringYieldPct = yieldBonus,
          rareFindPct = rareBonus,
        ),
      )

      list += ItemDefinition(
        id = "${key}_fishing_rod",
        name = "${mat.displayName} Fishing Rod",
        category = ItemCategory.TOOLS,
        description = "Fishing rod (+${speed.toInt()}% speed, +${success.toInt()}% catch chance, +${yieldBonus.toInt()}% multi-catch).",
        sources = "Crafting",
        uses = "Fishing (Skilling Loadout)",
        sellValue = tier * 40L,
        spriteKey = "tool_rod",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        toolKind = ToolKind.FISHING_ROD,
        materialTier = mat,
        requiredSkill = SkillId.FISHING,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.SKILLING),
        baseStats = EquipmentStats(
          gatheringSpeedPct = speed,
          gatheringSuccessPct = success,
          gatheringYieldPct = yieldBonus,
          rareFindPct = rareBonus,
        ),
      )

      // --- 8. MELEE WEAPONS & ARMOR ---
      val dmgBase = 4 + tier * 7
      val accBase = 6 + tier * 8
      val defBase = 3 + tier * 6

      // Distinct weapon archetypes
      list += ItemDefinition(
        id = "${key}_dagger",
        name = "${mat.displayName} Dagger",
        category = ItemCategory.WEAPONS,
        description = "Fast one-handed blade with high critical strike chance.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Combat (Main Hand)",
        sellValue = tier * 38L,
        spriteKey = "weapon_dagger",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.DAGGER,
        materialTier = mat,
        requiredSkill = SkillId.ATTACK,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.55).toInt(), maxDamage = (dmgBase * 0.85).toInt(), accuracy = accBase, attackIntervalMs = 1500L, critChancePct = 7.0 + tier * 0.8, critDamagePct = 15.0),
      )
      list += ItemDefinition(
        id = "${key}_sword",
        name = "${mat.displayName} Sword",
        category = ItemCategory.WEAPONS,
        description = "Balanced one-handed sword pairing steady speed with reliable accuracy.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Combat (Main Hand)",
        sellValue = tier * 50L,
        spriteKey = "weapon_sword",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.SWORD,
        materialTier = mat,
        requiredSkill = SkillId.ATTACK,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.7).toInt(), maxDamage = (dmgBase * 1.15).toInt(), accuracy = accBase + 4, attackIntervalMs = 2000L, critChancePct = 4.0 + tier * 0.5),
      )
      list += ItemDefinition(
        id = "${key}_axe",
        name = "${mat.displayName} Battle Hatchet",
        category = ItemCategory.WEAPONS,
        description = "Heavy one-handed axe delivering fierce maximum hits.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Combat (Main Hand)",
        sellValue = tier * 54L,
        spriteKey = "weapon_axe",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.AXE,
        materialTier = mat,
        requiredSkill = SkillId.ATTACK,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.5).toInt(), maxDamage = (dmgBase * 1.35).toInt(), accuracy = accBase - 2, attackIntervalMs = 2250L, critChancePct = 5.0 + tier * 0.6),
      )
      list += ItemDefinition(
        id = "${key}_spear",
        name = "${mat.displayName} Spear",
        category = ItemCategory.WEAPONS,
        description = "Long-reach spear with superior accuracy and defensive parrying.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Combat (Main Hand)",
        sellValue = tier * 52L,
        spriteKey = "weapon_spear",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.SPEAR,
        materialTier = mat,
        requiredSkill = SkillId.ATTACK,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.65).toInt(), maxDamage = (dmgBase * 1.05).toInt(), accuracy = accBase + 10, defense = tier * 3, attackIntervalMs = 2100L, armorPenetrationPct = 5.0 + tier),
      )
      list += ItemDefinition(
        id = "${key}_mace",
        name = "${mat.displayName} Mace",
        category = ItemCategory.WEAPONS,
        description = "Crushing mace designed to pierce heavy monster armor.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Combat (Main Hand)",
        sellValue = tier * 55L,
        spriteKey = "weapon_mace",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.MACE,
        materialTier = mat,
        requiredSkill = SkillId.ATTACK,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.75).toInt(), maxDamage = (dmgBase * 1.15).toInt(), accuracy = accBase, attackIntervalMs = 2300L, armorPenetrationPct = 8.0 + tier * 1.5),
      )
      list += ItemDefinition(
        id = "${key}_greatsword",
        name = "${mat.displayName} Greatsword",
        category = ItemCategory.WEAPONS,
        description = "Two-handed greatsword with sweeping damage. Disables off-hand.",
        sources = "Smithing, Bosses",
        uses = "Melee Combat (Two-Handed)",
        sellValue = tier * 75L,
        spriteKey = "weapon_greatsword",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.GREATSWORD,
        materialTier = mat,
        requiredSkill = SkillId.ATTACK,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(minDamage = (dmgBase * 1.15).toInt(), maxDamage = (dmgBase * 1.85).toInt(), accuracy = accBase + 6, attackIntervalMs = 2900L, critChancePct = 6.0 + tier * 0.7, armorPenetrationPct = 6.0),
      )
      list += ItemDefinition(
        id = "${key}_battleaxe",
        name = "${mat.displayName} Battleaxe",
        category = ItemCategory.WEAPONS,
        description = "Massive two-handed battleaxe for devastating critical blows. Disables off-hand.",
        sources = "Smithing, Bosses",
        uses = "Melee Combat (Two-Handed)",
        sellValue = tier * 80L,
        spriteKey = "weapon_battleaxe",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.BATTLEAXE,
        materialTier = mat,
        requiredSkill = SkillId.ATTACK,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.95).toInt(), maxDamage = (dmgBase * 2.15).toInt(), accuracy = accBase, attackIntervalMs = 3100L, critChancePct = 8.0 + tier * 0.9, critDamagePct = 25.0),
      )

      // Shield & Plate Armor
      list += ItemDefinition(
        id = "${key}_shield",
        name = "${mat.displayName} Shield",
        category = ItemCategory.ARMOR,
        description = "Sturdy metal shield for one-handed melee or crossbow builds.",
        sources = "Smithing, Monster Drops",
        uses = "Combat Defense (Off Hand)",
        sellValue = tier * 46L,
        spriteKey = "armor_shield",
        stackable = false,
        slot = EquipmentSlot.OFF_HAND,
        materialTier = mat,
        requiredSkill = SkillId.DEFENSE,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = (defBase * 1.2).toInt(), maxHpBonus = tier * 8, damageReductionPct = 2.0 + tier * 0.6),
      )
      list += ItemDefinition(
        id = "${key}_helmet",
        name = "${mat.displayName} Helmet",
        category = ItemCategory.ARMOR,
        description = "Forged plate helm protecting the head.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Armor (Helmet)",
        sellValue = tier * 40L,
        spriteKey = "armor_helmet",
        stackable = false,
        slot = EquipmentSlot.HELMET,
        materialTier = mat,
        requiredSkill = SkillId.DEFENSE,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(defense = defBase, maxHpBonus = tier * 6),
      )
      list += ItemDefinition(
        id = "${key}_platebody",
        name = "${mat.displayName} Chestplate",
        category = ItemCategory.ARMOR,
        description = "Heavy metal breastplate offering high defense and health.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Armor (Chest)",
        sellValue = tier * 65L,
        spriteKey = "armor_chest",
        stackable = false,
        slot = EquipmentSlot.CHEST,
        materialTier = mat,
        requiredSkill = SkillId.DEFENSE,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(defense = (defBase * 1.6).toInt(), maxHpBonus = tier * 14, damageReductionPct = 1.5 + tier * 0.5),
      )
      list += ItemDefinition(
        id = "${key}_platelegs",
        name = "${mat.displayName} Greaves",
        category = ItemCategory.ARMOR,
        description = "Forged leg armor improving defense.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Armor (Legs)",
        sellValue = tier * 52L,
        spriteKey = "armor_legs",
        stackable = false,
        slot = EquipmentSlot.LEGS,
        materialTier = mat,
        requiredSkill = SkillId.DEFENSE,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(defense = (defBase * 1.3).toInt(), maxHpBonus = tier * 10),
      )
      list += ItemDefinition(
        id = "${key}_gauntlets",
        name = "${mat.displayName} Gauntlets",
        category = ItemCategory.ARMOR,
        description = "Armored gloves enhancing grip and melee power.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Armor (Gloves)",
        sellValue = tier * 35L,
        spriteKey = "armor_gloves",
        stackable = false,
        slot = EquipmentSlot.GLOVES,
        materialTier = mat,
        requiredSkill = SkillId.DEFENSE,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(defense = (defBase * 0.7).toInt(), accuracy = tier * 2, maxDamage = tier * 2),
      )
      list += ItemDefinition(
        id = "${key}_boots",
        name = "${mat.displayName} Boots",
        category = ItemCategory.ARMOR,
        description = "Reinforced war boots providing stability and evasion.",
        sources = "Smithing, Monster Drops",
        uses = "Melee Armor (Boots)",
        sellValue = tier * 35L,
        spriteKey = "armor_boots",
        stackable = false,
        slot = EquipmentSlot.BOOTS,
        materialTier = mat,
        requiredSkill = SkillId.DEFENSE,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.MELEE),
        baseStats = EquipmentStats(defense = (defBase * 0.7).toInt(), evasionPct = 0.8 + tier * 0.35),
      )
    }

    // --- 9. RANGED WEAPONS & HIDE/LEATHER ARMOR ---
    val rangedMaterials = listOf(
      MaterialTier.CLOTH,
      MaterialTier.LEATHER,
      MaterialTier.HARDENED_LEATHER,
      MaterialTier.REINFORCED_LEATHER,
      MaterialTier.WOLF_HIDE,
      MaterialTier.BEAR_HIDE,
      MaterialTier.CROCODILE_HIDE,
      MaterialTier.DRAGON_HIDE,
      MaterialTier.DRAGON_SCALE,
    )
    val bowWoodNames = listOf("Pine", "Birch", "Oak", "Maple", "Willow", "Cedar", "Mahogany", "Redwood", "Ebony")
    val bowKeys = listOf("pine", "birch", "oak", "maple", "willow", "cedar", "mahogany", "redwood", "ebony")

    rangedMaterials.forEachIndexed { idx, mat ->
      val tier = mat.tier
      val key = mat.name.lowercase()
      val woodName = bowWoodNames[idx]
      val woodKey = bowKeys[idx]
      val dmgBase = 5 + tier * 7
      val accBase = 8 + tier * 8
      val defBase = 2 + tier * 5

      list += ItemDefinition(
        id = "${woodKey}_shortbow",
        name = "$woodName Shortbow",
        category = ItemCategory.WEAPONS,
        description = "Rapid-fire two-handed bow. Consumes Arrows.",
        sources = "Crafting, Monster Drops",
        uses = "Ranged Combat (Two-Handed)",
        sellValue = tier * 46L,
        spriteKey = "weapon_shortbow",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.SHORTBOW,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.65).toInt(), maxDamage = (dmgBase * 1.1).toInt(), accuracy = accBase + 4, attackIntervalMs = 1750L, critChancePct = 5.0 + tier * 0.6),
      )
      list += ItemDefinition(
        id = "${woodKey}_longbow",
        name = "$woodName Longbow",
        category = ItemCategory.WEAPONS,
        description = "High-precision two-handed longbow. Consumes Arrows.",
        sources = "Crafting, Bosses",
        uses = "Ranged Combat (Two-Handed)",
        sellValue = tier * 64L,
        spriteKey = "weapon_longbow",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.LONGBOW,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.95).toInt(), maxDamage = (dmgBase * 1.65).toInt(), accuracy = accBase + 12, attackIntervalMs = 2500L, critChancePct = 6.5 + tier * 0.7),
      )
      list += ItemDefinition(
        id = "${woodKey}_crossbow",
        name = "$woodName Crossbow",
        category = ItemCategory.WEAPONS,
        description = "One-handed mechanical crossbow allowing a shield. Consumes Bolts.",
        sources = "Crafting",
        uses = "Ranged Combat (Main Hand)",
        sellValue = tier * 58L,
        spriteKey = "weapon_crossbow",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.CROSSBOW,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.75).toInt(), maxDamage = (dmgBase * 1.25).toInt(), accuracy = accBase + 6, attackIntervalMs = 2200L, armorPenetrationPct = 7.0 + tier),
      )
      list += ItemDefinition(
        id = "${woodKey}_heavy_crossbow",
        name = "$woodName Heavy Crossbow",
        category = ItemCategory.WEAPONS,
        description = "Two-handed siege crossbow with massive armor penetration. Consumes Bolts.",
        sources = "Crafting, Bosses",
        uses = "Ranged Combat (Two-Handed)",
        sellValue = tier * 78L,
        spriteKey = "weapon_heavy_crossbow",
        stackable = false,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.HEAVY_CROSSBOW,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = (dmgBase * 1.2).toInt(), maxDamage = (dmgBase * 1.95).toInt(), accuracy = accBase + 8, attackIntervalMs = 2950L, armorPenetrationPct = 12.0 + tier * 1.5),
      )

      // Thrown stackable weapons
      list += ItemDefinition(
        id = "${woodKey}_throwing_knife",
        name = "${mat.displayName} Throwing Knives",
        category = ItemCategory.WEAPONS,
        description = "Rapid thrown blades. Consumes 1 knife per throw.",
        sources = "Crafting, Thieving",
        uses = "Ranged Combat (Thrown Main Hand)",
        sellValue = tier * 4L,
        spriteKey = "weapon_throwing_knife",
        stackable = true,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.THROWING_KNIFE,
        ammoType = AmmoType.THROWN,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.55).toInt(), maxDamage = (dmgBase * 0.95).toInt(), accuracy = accBase + 2, attackIntervalMs = 1450L, critChancePct = 8.0),
      )
      list += ItemDefinition(
        id = "${woodKey}_javelin",
        name = "${mat.displayName} Javelins",
        category = ItemCategory.WEAPONS,
        description = "Heavy thrown spears piercing enemy armor. Consumes 1 per throw.",
        sources = "Crafting",
        uses = "Ranged Combat (Thrown Main Hand)",
        sellValue = tier * 6L,
        spriteKey = "weapon_javelin",
        stackable = true,
        slot = EquipmentSlot.MAIN_HAND,
        weaponClass = WeaponClass.JAVELIN,
        ammoType = AmmoType.THROWN,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = (dmgBase * 0.8).toInt(), maxDamage = (dmgBase * 1.4).toInt(), accuracy = accBase + 4, attackIntervalMs = 2150L, armorPenetrationPct = 10.0),
      )

      // Hide/Leather Ranged Armor
      list += ItemDefinition(
        id = "${key}_hood",
        name = "${mat.displayName} Hood",
        category = ItemCategory.ARMOR,
        description = "Light ranged headgear boosting accuracy and evasion.",
        sources = "Crafting, Monster Drops",
        uses = "Ranged Armor (Helmet)",
        sellValue = tier * 36L,
        spriteKey = "armor_hood",
        stackable = false,
        slot = EquipmentSlot.HELMET,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = defBase, accuracy = tier * 3, maxHpBonus = tier * 5, evasionPct = 0.8 + tier * 0.3),
      )
      list += ItemDefinition(
        id = "${key}_tunic",
        name = "${mat.displayName} Tunic",
        category = ItemCategory.ARMOR,
        description = "Supple ranged chest armor balancing evasion and protection.",
        sources = "Crafting, Monster Drops",
        uses = "Ranged Armor (Chest)",
        sellValue = tier * 58L,
        spriteKey = "armor_tunic",
        stackable = false,
        slot = EquipmentSlot.CHEST,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = (defBase * 1.4).toInt(), accuracy = tier * 4, maxHpBonus = tier * 11, evasionPct = 1.5 + tier * 0.5),
      )
      list += ItemDefinition(
        id = "${key}_chaps",
        name = "${mat.displayName} Chaps",
        category = ItemCategory.ARMOR,
        description = "Fitted legwear built for agile archers.",
        sources = "Crafting, Monster Drops",
        uses = "Ranged Armor (Legs)",
        sellValue = tier * 46L,
        spriteKey = "armor_chaps",
        stackable = false,
        slot = EquipmentSlot.LEGS,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = (defBase * 1.15).toInt(), maxHpBonus = tier * 8, evasionPct = 1.2 + tier * 0.4),
      )
      list += ItemDefinition(
        id = "${key}_bracers",
        name = "${mat.displayName} Bracers",
        category = ItemCategory.ARMOR,
        description = "Archery bracers steadying bowstring release.",
        sources = "Crafting, Monster Drops",
        uses = "Ranged Armor (Gloves)",
        sellValue = tier * 32L,
        spriteKey = "armor_gloves",
        stackable = false,
        slot = EquipmentSlot.GLOVES,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = (defBase * 0.6).toInt(), accuracy = tier * 3, critChancePct = 0.8 + tier * 0.25),
      )
      list += ItemDefinition(
        id = "${key}_ranged_boots",
        name = "${mat.displayName} Boots",
        category = ItemCategory.ARMOR,
        description = "Quiet stalker boots improving evasion.",
        sources = "Crafting, Monster Drops",
        uses = "Ranged Armor (Boots)",
        sellValue = tier * 32L,
        spriteKey = "armor_boots",
        stackable = false,
        slot = EquipmentSlot.BOOTS,
        materialTier = mat,
        requiredSkill = SkillId.RANGED,
        requiredLevel = mat.requiredLevel,
        loadoutTags = setOf(LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = (defBase * 0.6).toInt(), evasionPct = 1.5 + tier * 0.45),
      )
    }

    // --- 10. ACCESSORIES (CAPES, RINGS, AMULETS, ACCESSORIES) ---
    val accessories = listOf(
      ItemDefinition(
        id = "traveler_cape", name = "Traveler Cape", category = ItemCategory.ACCESSORIES,
        description = "Sturdy woolen cloak offering light defense and gathering speed.",
        sources = "Crafting", uses = "Cape Slot", sellValue = 45L, spriteKey = "acc_cape",
        stackable = false, slot = EquipmentSlot.CAPE, requiredLevel = 1,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED, LoadoutType.SKILLING),
        baseStats = EquipmentStats(defense = 4, gatheringSpeedPct = 3.0),
      ),
      ItemDefinition(
        id = "wolf_cloak", name = "Wolf Cloak", category = ItemCategory.ACCESSORIES,
        description = "Thick wolf-pelt cloak improving critical strike chance and warmth.",
        sources = "Crafting, Bosses", uses = "Cape Slot", sellValue = 220L, spriteKey = "acc_cape",
        stackable = false, slot = EquipmentSlot.CAPE, requiredLevel = 25,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = 14, maxHpBonus = 25, critChancePct = 3.5),
      ),
      ItemDefinition(
        id = "dragon_cloak", name = "Dragon Cloak", category = ItemCategory.ACCESSORIES,
        description = "Scale-lined cloak forged from Dragon King trophies.",
        sources = "Bosses, Crafting", uses = "Cape Slot", sellValue = 1200L, spriteKey = "acc_cape",
        stackable = false, slot = EquipmentSlot.CAPE, requiredLevel = 90,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = 38, maxHpBonus = 90, damageReductionPct = 4.0, critDamagePct = 18.0),
      ),
      ItemDefinition(
        id = "silver_quartz_ring", name = "Silver Quartz Ring", category = ItemCategory.ACCESSORIES,
        description = "Simple silver band set with polished quartz.",
        sources = "Crafting", uses = "Ring Slot", sellValue = 75L, spriteKey = "acc_ring",
        stackable = false, slot = EquipmentSlot.RING, requiredLevel = 15,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED, LoadoutType.SKILLING),
        baseStats = EquipmentStats(accuracy = 8, gatheringSuccessPct = 3.0, rareFindPct = 2.0),
      ),
      ItemDefinition(
        id = "gold_ruby_ring", name = "Gold Ruby Ring", category = ItemCategory.ACCESSORIES,
        description = "Gold ring increasing physical damage and crit rate.",
        sources = "Crafting", uses = "Ring Slot", sellValue = 240L, spriteKey = "acc_ring",
        stackable = false, slot = EquipmentSlot.RING, requiredLevel = 40,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED),
        baseStats = EquipmentStats(minDamage = 4, maxDamage = 10, critChancePct = 4.0),
      ),
      ItemDefinition(
        id = "platinum_diamond_ring", name = "Platinum Diamond Ring", category = ItemCategory.ACCESSORIES,
        description = "Mastercrafted ring granting lifesteal, crit damage, and luck.",
        sources = "Crafting, Hunting Shop", uses = "Ring Slot", sellValue = 950L, spriteKey = "acc_ring",
        stackable = false, slot = EquipmentSlot.RING, requiredLevel = 95,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED, LoadoutType.SKILLING),
        baseStats = EquipmentStats(accuracy = 24, maxDamage = 22, critChancePct = 6.0, lifestealPct = 2.5, rareFindPct = 6.0),
      ),
      ItemDefinition(
        id = "silver_sapphire_amulet", name = "Silver Sapphire Amulet", category = ItemCategory.ACCESSORIES,
        description = "Protective amulet boosting defense and health.",
        sources = "Crafting", uses = "Amulet Slot", sellValue = 160L, spriteKey = "acc_amulet",
        stackable = false, slot = EquipmentSlot.AMULET, requiredLevel = 30,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED),
        baseStats = EquipmentStats(defense = 12, maxHpBonus = 35, damageReductionPct = 2.0),
      ),
      ItemDefinition(
        id = "gold_emerald_amulet", name = "Gold Emerald Amulet", category = ItemCategory.ACCESSORIES,
        description = "Artisan amulet accelerating gathering and production.",
        sources = "Crafting", uses = "Amulet Slot", sellValue = 320L, spriteKey = "acc_amulet",
        stackable = false, slot = EquipmentSlot.AMULET, requiredLevel = 55,
        loadoutTags = setOf(LoadoutType.SKILLING),
        baseStats = EquipmentStats(gatheringSpeedPct = 8.0, gatheringYieldPct = 8.0, productionSpeedPct = 8.0, rareFindPct = 4.0),
      ),
      ItemDefinition(
        id = "obsidian_crown_signet", name = "Obsidian Signet", category = ItemCategory.ACCESSORIES,
        description = "Royal hunter medallion awarded by the Hunting Guild or Realm Trials.",
        sources = "Hunting Shop, Realm Trials", uses = "Accessory Slot", sellValue = 1100L, spriteKey = "acc_medallion",
        stackable = false, slot = EquipmentSlot.ACCESSORY, requiredLevel = 1,
        loadoutTags = setOf(LoadoutType.MELEE, LoadoutType.RANGED, LoadoutType.SKILLING),
        baseStats = EquipmentStats(accuracy = 15, maxDamage = 14, defense = 15, critChancePct = 3.5, rareFindPct = 5.0, gatheringSpeedPct = 5.0),
      ),
      ItemDefinition(
        id = "miner_lantern", name = "Miner Lantern", category = ItemCategory.ACCESSORIES,
        description = "Brass lantern illuminating deep ore veins.",
        sources = "Crafting, Mining Treasure", uses = "Accessory Slot (Skilling)", sellValue = 180L, spriteKey = "acc_lantern",
        stackable = false, slot = EquipmentSlot.ACCESSORY, requiredLevel = 15,
        loadoutTags = setOf(LoadoutType.SKILLING),
        baseStats = EquipmentStats(gatheringSuccessPct = 5.0, rareFindPct = 4.5, gatheringYieldPct = 5.0),
      ),
    )
    list += accessories

    // --- 11. ALCHEMY POTIONS (ALL 13 REQUESTED) ---
    val potions = listOf(
      PotionSpec("attack_potion", "Attack Potion", PotionEffectType.ATTACK, 14.0, durationSec = 300L),
      PotionSpec("strength_potion", "Strength Potion", PotionEffectType.STRENGTH, 14.0, durationSec = 300L),
      PotionSpec("defense_potion", "Defense Potion", PotionEffectType.DEFENSE, 14.0, durationSec = 300L),
      PotionSpec("ranged_potion", "Ranged Potion", PotionEffectType.RANGED, 14.0, durationSec = 300L),
      PotionSpec("healing_potion", "Healing Potion", PotionEffectType.HEALING, 15.0, flatHeal = 45, durationSec = 180L),
      PotionSpec("luck_potion", "Luck Potion", PotionEffectType.LUCK, 12.0, durationSec = 360L),
      PotionSpec("experience_potion", "Experience Potion", PotionEffectType.EXPERIENCE, 10.0, durationSec = 360L),
      PotionSpec("mining_potion", "Mining Potion", PotionEffectType.MINING, 15.0, durationSec = 360L),
      PotionSpec("fishing_potion", "Fishing Potion", PotionEffectType.FISHING, 15.0, durationSec = 360L),
      PotionSpec("woodcutting_potion", "Woodcutting Potion", PotionEffectType.WOODCUTTING, 15.0, durationSec = 360L),
      PotionSpec("smithing_potion", "Smithing Potion", PotionEffectType.SMITHING, 15.0, durationSec = 360L),
      PotionSpec("crafting_potion", "Crafting Potion", PotionEffectType.CRAFTING, 15.0, durationSec = 360L),
      PotionSpec("cooking_potion", "Cooking Potion", PotionEffectType.COOKING, 15.0, durationSec = 360L),
    )
    potions.forEach { p ->
      list += ItemDefinition(
        id = p.id,
        name = p.name,
        category = ItemCategory.POTIONS,
        description = if (p.flatHeal > 0) "Restores ${p.flatHeal} HP immediately and boosts healing by ${p.strengthPct.toInt()}% for ${p.durationSec / 60}m."
        else "Grants +${p.strengthPct.toInt()}% ${p.effectType.displayName} effectiveness for ${p.durationSec / 60}m.",
        sources = "Alchemy",
        uses = "Consumable Tonic",
        sellValue = 28L,
        spriteKey = "potion_${p.effectType.name.lowercase()}",
        potionEffect = p,
      )
    }

    return list
  }
}
