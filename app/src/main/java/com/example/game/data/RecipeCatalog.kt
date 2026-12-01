package com.example.game.data

import com.example.game.model.*

object RecipeCatalog {
  val miningMinerals: List<MiningMineralEntry> = listOf(
    MiningMineralEntry("coal", "Coal", 1, 34.0, 12.0),
    MiningMineralEntry("copper_ore", "Copper Ore", 5, 28.0, 18.0),
    MiningMineralEntry("tin_ore", "Tin Ore", 15, 24.0, 26.0),
    MiningMineralEntry("iron_ore", "Iron Ore", 25, 20.0, 40.0),
    MiningMineralEntry("silver_ore", "Silver Ore", 35, 16.0, 62.0),
    MiningMineralEntry("gold_ore", "Gold Ore", 45, 14.0, 90.0),
    MiningMineralEntry("zinc_ore", "Zinc Ore", 55, 13.0, 120.0),
    MiningMineralEntry("nickel_ore", "Nickel Ore", 65, 11.0, 160.0),
    MiningMineralEntry("cobalt_ore", "Cobalt Ore", 75, 10.0, 215.0),
    MiningMineralEntry("titanium_ore", "Titanium Ore", 90, 8.5, 310.0),
    MiningMineralEntry("tungsten_ore", "Tungsten Ore", 105, 7.5, 440.0),
    MiningMineralEntry("platinum_ore", "Platinum Ore", 120, 6.5, 620.0),
    // Rare discoveries in shared mining pool
    MiningMineralEntry("quartz", "Quartz", 1, 3.0, 35.0, isRare = true),
    MiningMineralEntry("fossil", "Fossil", 15, 2.2, 60.0, isRare = true),
    MiningMineralEntry("ruby", "Ruby", 20, 1.8, 90.0, isRare = true),
    MiningMineralEntry("crystal_shard", "Crystal Shard", 30, 1.6, 115.0, isRare = true),
    MiningMineralEntry("sapphire", "Sapphire", 35, 1.5, 135.0, isRare = true),
    MiningMineralEntry("treasure_chest", "Treasure Chest", 40, 1.0, 220.0, isRare = true),
    MiningMineralEntry("emerald", "Emerald", 50, 1.2, 180.0, isRare = true),
    MiningMineralEntry("diamond", "Diamond", 70, 0.8, 280.0, isRare = true),
  )

  val fishingSpecies: List<FishingSpeciesEntry> = listOf(
    FishingSpeciesEntry("raw_shrimp", "Shrimp", 1, 35.0, 12.0),
    FishingSpeciesEntry("raw_sardine", "Sardine", 5, 29.0, 18.0),
    FishingSpeciesEntry("raw_perch", "Perch", 10, 25.0, 25.0),
    FishingSpeciesEntry("raw_trout", "Trout", 15, 22.0, 34.0),
    FishingSpeciesEntry("raw_bass", "Bass", 20, 19.0, 44.0),
    FishingSpeciesEntry("raw_salmon", "Salmon", 25, 17.0, 58.0),
    FishingSpeciesEntry("raw_cod", "Cod", 35, 15.0, 80.0),
    FishingSpeciesEntry("raw_crab", "Crab", 45, 13.0, 108.0),
    FishingSpeciesEntry("raw_tuna", "Tuna", 55, 11.5, 145.0),
    FishingSpeciesEntry("raw_lobster", "Lobster", 65, 10.0, 195.0),
    FishingSpeciesEntry("raw_eel", "Eel", 75, 9.0, 255.0),
    FishingSpeciesEntry("raw_swordfish", "Swordfish", 90, 7.5, 360.0),
    FishingSpeciesEntry("raw_shark", "Shark", 105, 6.5, 510.0),
    FishingSpeciesEntry("raw_sturgeon", "Sturgeon", 120, 5.5, 720.0),
    // Rare discoveries
    FishingSpeciesEntry("sea_herb", "Sea Herb", 10, 3.2, 30.0, isRare = true),
    FishingSpeciesEntry("pearl", "Pearl", 20, 1.6, 110.0, isRare = true),
    FishingSpeciesEntry("old_chest", "Old Chest", 35, 1.0, 190.0, isRare = true),
  )

  val trees: List<TreeDefinition> = listOf(
    TreeDefinition("pine", "Pine", "pine_logs", 1, 2400L, 18.0, "meadow_herb"),
    TreeDefinition("birch", "Birch", "birch_logs", 10, 2900L, 32.0, "meadow_herb"),
    TreeDefinition("oak", "Oak", "oak_logs", 20, 3500L, 52.0, "bitter_root"),
    TreeDefinition("maple", "Maple", "maple_logs", 35, 4200L, 86.0, "bitter_root"),
    TreeDefinition("willow", "Willow", "willow_logs", 50, 4900L, 130.0, "sunleaf"),
    TreeDefinition("cedar", "Cedar", "cedar_logs", 65, 5600L, 190.0, "sunleaf"),
    TreeDefinition("mahogany", "Mahogany", "mahogany_logs", 80, 6400L, 275.0, "frost_blossom"),
    TreeDefinition("redwood", "Redwood", "redwood_logs", 100, 7400L, 420.0, "frost_blossom"),
    TreeDefinition("ebony", "Ebony", "ebony_logs", 120, 8600L, 640.0, "ember_dust"),
  )

  val cookingRecipes: List<CookingRecipe> = listOf(
    CookingRecipe("cook_shrimp", "Cooked Shrimp", "raw_shrimp", "cooked_shrimp", 1, 2000L, 1, 16.0),
    CookingRecipe("cook_chicken", "Cooked Chicken", "raw_chicken", "cooked_chicken", 1, 3000L, 1, 22.0),
    CookingRecipe("cook_sardine", "Cooked Sardine", "raw_sardine", "cooked_sardine", 3, 3000L, 1, 26.0),
    CookingRecipe("cook_lamb", "Cooked Lamb", "raw_lamb", "cooked_lamb", 4, 3500L, 1, 32.0),
    CookingRecipe("cook_beef", "Cooked Beef", "raw_beef", "cooked_beef", 5, 4000L, 2, 40.0),
    CookingRecipe("cook_perch", "Cooked Perch", "raw_perch", "cooked_perch", 8, 4000L, 2, 46.0),
    CookingRecipe("cook_trout", "Cooked Trout", "raw_trout", "cooked_trout", 10, 4000L, 2, 54.0),
    CookingRecipe("cook_pork", "Cooked Pork", "raw_pork", "cooked_pork", 15, 5000L, 2, 68.0),
    CookingRecipe("cook_bass", "Cooked Bass", "raw_bass", "cooked_bass", 18, 5000L, 2, 76.0),
    CookingRecipe("cook_salmon", "Cooked Salmon", "raw_salmon", "cooked_salmon", 20, 6000L, 3, 90.0),
    CookingRecipe("cook_meat", "Cooked Meat", "raw_meat", "cooked_meat", 22, 6000L, 3, 98.0),
    CookingRecipe("cook_cod", "Cooked Cod", "raw_cod", "cooked_cod", 30, 7000L, 3, 125.0),
    CookingRecipe("cook_crab", "Cooked Crab", "raw_crab", "cooked_crab", 40, 8000L, 4, 165.0),
    CookingRecipe("cook_tuna", "Cooked Tuna", "raw_tuna", "cooked_tuna", 50, 9000L, 4, 215.0),
    CookingRecipe("cook_lobster", "Cooked Lobster", "raw_lobster", "cooked_lobster", 60, 11000L, 5, 280.0),
    CookingRecipe("cook_eel", "Cooked Eel", "raw_eel", "cooked_eel", 70, 13000L, 5, 360.0),
    CookingRecipe("cook_swordfish", "Cooked Swordfish", "raw_swordfish", "cooked_swordfish", 85, 16000L, 6, 490.0),
    CookingRecipe("cook_shark", "Cooked Shark", "raw_shark", "cooked_shark", 100, 20000L, 8, 680.0),
    CookingRecipe("cook_sturgeon", "Cooked Sturgeon", "raw_sturgeon", "cooked_sturgeon", 115, 25000L, 10, 940.0),
  )

  val smithingRecipes: List<ProductionRecipe> by lazy { buildSmithingRecipes() }
  val craftingRecipes: List<ProductionRecipe> by lazy { buildCraftingRecipes() }
  val alchemyRecipes: List<ProductionRecipe> by lazy { buildAlchemyRecipes() }

  val thievingTargets: List<ThievingTarget> = listOf(
    ThievingTarget(
      "villager", "Villager", 1, 2200L, 55.0, 18.0, 4, 3000L, 6L, 16L,
      listOf(LootEntry("bait", 35.0, 1, 3), LootEntry("meadow_herb", 18.0, 1, 2), LootEntry("flax", 20.0, 1, 2))
    ),
    ThievingTarget(
      "farmer", "Farmer", 12, 2600L, 50.0, 32.0, 8, 3500L, 14L, 32L,
      listOf(LootEntry("raw_chicken", 25.0, 1, 2), LootEntry("wool", 25.0, 1, 3), LootEntry("bait", 30.0, 2, 5))
    ),
    ThievingTarget(
      "merchant", "Merchant", 25, 3100L, 48.0, 56.0, 14, 4000L, 28L, 65L,
      listOf(LootEntry("coal", 28.0, 2, 5), LootEntry("quartz", 12.0, 1, 1), LootEntry("bitter_root", 20.0, 1, 2))
    ),
    ThievingTarget(
      "guard", "Guard", 40, 3600L, 45.0, 92.0, 24, 4500L, 52L, 110L,
      listOf(LootEntry("iron_bar", 22.0, 1, 2), LootEntry("iron_sword", 4.0, 1, 1, isEquipment = true), LootEntry("cave_moss", 18.0, 1, 2))
    ),
    ThievingTarget(
      "blacksmith", "Blacksmith", 55, 4200L, 44.0, 145.0, 35, 5000L, 85L, 175L,
      listOf(LootEntry("steel_bar", 24.0, 1, 2), LootEntry("ruby", 10.0, 1, 1, isRare = true), LootEntry("steel_pickaxe", 3.0, 1, 1, isEquipment = true))
    ),
    ThievingTarget(
      "noble", "Noble", 70, 4800L, 42.0, 220.0, 50, 5500L, 140L, 290L,
      listOf(LootEntry("gold_bar", 20.0, 1, 2), LootEntry("sapphire", 10.0, 1, 1, isRare = true), LootEntry("sunleaf", 22.0, 1, 2))
    ),
    ThievingTarget(
      "royal_guard", "Royal Guard", 85, 5500L, 40.0, 320.0, 72, 6000L, 220L, 450L,
      listOf(LootEntry("cobalt_steel_bar", 18.0, 1, 2), LootEntry("emerald", 9.0, 1, 1, isRare = true), LootEntry("frost_blossom", 20.0, 1, 2))
    ),
    ThievingTarget(
      "collector", "Collector", 100, 6200L, 38.0, 460.0, 96, 6500L, 340L, 680L,
      listOf(LootEntry("crystal_shard", 16.0, 1, 2, isRare = true), LootEntry("diamond", 7.0, 1, 1, isRare = true), LootEntry("treasure_chest", 8.0, 1, 1, isRare = true))
    ),
    ThievingTarget(
      "treasurer", "Treasurer", 118, 7000L, 35.0, 680.0, 130, 7000L, 540L, 1100L,
      listOf(LootEntry("platinum_alloy_bar", 14.0, 1, 2), LootEntry("ember_dust", 22.0, 1, 2), LootEntry("diamond", 12.0, 1, 1, isRare = true))
    ),
  )

  val prayerBlessings: List<PrayerBlessing> = listOf(
    PrayerBlessing("blessing_damage", "Damage Boost", 1, 2, 600L, "+10% Physical Damage", "damage", 10.0),
    PrayerBlessing("blessing_defense", "Defense Boost", 8, 2, 600L, "+12% Defense", "defense", 12.0),
    PrayerBlessing("blessing_accuracy", "Accuracy Boost", 16, 3, 600L, "+12% Combat Accuracy", "accuracy", 12.0),
    PrayerBlessing("blessing_gathering", "Gathering Boost", 25, 4, 600L, "+12% Gathering Speed & Yield", "gathering", 12.0),
    PrayerBlessing("blessing_healing", "Healing Boost", 38, 4, 600L, "+15% Food Healing", "healing", 15.0),
    PrayerBlessing("blessing_xp", "Experience Boost", 50, 5, 600L, "+10% Global Experience", "xp", 10.0),
    PrayerBlessing("blessing_gold", "Gold Boost", 68, 6, 600L, "+15% Gold Earned", "gold", 15.0),
    PrayerBlessing("blessing_luck", "Luck Boost", 85, 8, 600L, "+10% Rare Discovery & Drops", "luck", 10.0),
  )

  private fun buildSmithingRecipes(): List<ProductionRecipe> {
    val list = mutableListOf<ProductionRecipe>()
    // Smelting (12 bars/alloys)
    list += ProductionRecipe("smelt_copper", SkillId.SMITHING, "Copper Bar", "Smelting", 1, 2200L, 18.0, mapOf("copper_ore" to 1, "coal" to 1), "copper_bar")
    list += ProductionRecipe("smelt_bronze", SkillId.SMITHING, "Bronze Bar", "Smelting", 10, 2600L, 30.0, mapOf("copper_ore" to 1, "tin_ore" to 1, "coal" to 1), "bronze_bar")
    list += ProductionRecipe("smelt_iron", SkillId.SMITHING, "Iron Bar", "Smelting", 20, 3000L, 48.0, mapOf("iron_ore" to 1, "coal" to 1), "iron_bar")
    list += ProductionRecipe("smelt_steel", SkillId.SMITHING, "Steel Bar", "Smelting", 35, 3600L, 76.0, mapOf("iron_ore" to 1, "coal" to 2), "steel_bar")
    list += ProductionRecipe("smelt_silver", SkillId.SMITHING, "Silver Bar", "Smelting", 35, 3400L, 72.0, mapOf("silver_ore" to 1, "coal" to 1), "silver_bar")
    list += ProductionRecipe("smelt_gold", SkillId.SMITHING, "Gold Bar", "Smelting", 45, 4000L, 105.0, mapOf("gold_ore" to 1, "coal" to 2), "gold_bar")
    list += ProductionRecipe("smelt_brass", SkillId.SMITHING, "Brass Bar", "Smelting", 55, 4000L, 120.0, mapOf("copper_ore" to 1, "zinc_ore" to 1, "coal" to 2), "brass_bar")
    list += ProductionRecipe("smelt_nickel_steel", SkillId.SMITHING, "Nickel Steel Bar", "Smelting", 50, 4500L, 155.0, mapOf("iron_ore" to 1, "nickel_ore" to 1, "coal" to 3), "nickel_steel_bar")
    list += ProductionRecipe("smelt_cobalt_steel", SkillId.SMITHING, "Cobalt Steel Bar", "Smelting", 65, 5200L, 215.0, mapOf("iron_ore" to 1, "cobalt_ore" to 1, "coal" to 3), "cobalt_steel_bar")
    list += ProductionRecipe("smelt_titanium", SkillId.SMITHING, "Titanium Bar", "Smelting", 85, 6200L, 320.0, mapOf("titanium_ore" to 1, "coal" to 4), "titanium_bar")
    list += ProductionRecipe("smelt_tungsten", SkillId.SMITHING, "Tungsten Alloy Bar", "Smelting", 105, 7400L, 470.0, mapOf("tungsten_ore" to 1, "nickel_ore" to 1, "coal" to 4), "tungsten_alloy_bar")
    list += ProductionRecipe("smelt_platinum", SkillId.SMITHING, "Platinum Alloy Bar", "Smelting", 120, 8800L, 690.0, mapOf("platinum_ore" to 1, "gold_ore" to 1, "coal" to 5), "platinum_alloy_bar")

    // Forging across all 9 melee/tool tiers
    val tiers = listOf(
      MaterialTier.COPPER, MaterialTier.BRONZE, MaterialTier.IRON,
      MaterialTier.STEEL, MaterialTier.NICKEL_STEEL, MaterialTier.COBALT_STEEL,
      MaterialTier.TITANIUM, MaterialTier.TUNGSTEN_ALLOY, MaterialTier.PLATINUM_ALLOY,
    )
    tiers.forEach { mat ->
      val key = mat.name.lowercase()
      val bar = "${key}_bar"
      val lv = mat.requiredLevel
      val baseXp = 22.0 * mat.tier * mat.tier * 0.65 + 20.0
      val dur = 2800L + mat.tier * 550L

      list += ProductionRecipe("forge_${key}_pickaxe", SkillId.SMITHING, "${mat.displayName} Pickaxe", "Tools", lv, dur, baseXp * 1.1, mapOf(bar to 2, "wooden_handle" to 1), "${key}_pickaxe")
      list += ProductionRecipe("forge_${key}_wood_axe", SkillId.SMITHING, "${mat.displayName} Wood Axe", "Tools", lv, dur, baseXp * 1.1, mapOf(bar to 2, "wooden_handle" to 1), "${key}_wood_axe")
      list += ProductionRecipe("forge_${key}_dagger", SkillId.SMITHING, "${mat.displayName} Dagger", "Weapons", lv, dur, baseXp * 0.85, mapOf(bar to 1), "${key}_dagger")
      list += ProductionRecipe("forge_${key}_sword", SkillId.SMITHING, "${mat.displayName} Sword", "Weapons", lv + 1, dur + 400L, baseXp * 1.2, mapOf(bar to 2, "wooden_handle" to 1), "${key}_sword")
      list += ProductionRecipe("forge_${key}_axe", SkillId.SMITHING, "${mat.displayName} Battle Hatchet", "Weapons", lv + 2, dur + 600L, baseXp * 1.25, mapOf(bar to 2, "wooden_handle" to 1), "${key}_axe")
      list += ProductionRecipe("forge_${key}_spear", SkillId.SMITHING, "${mat.displayName} Spear", "Weapons", lv + 2, dur + 500L, baseXp * 1.2, mapOf(bar to 2, "wooden_handle" to 2), "${key}_spear")
      list += ProductionRecipe("forge_${key}_mace", SkillId.SMITHING, "${mat.displayName} Mace", "Weapons", lv + 3, dur + 700L, baseXp * 1.3, mapOf(bar to 3, "wooden_handle" to 1), "${key}_mace")
      list += ProductionRecipe("forge_${key}_greatsword", SkillId.SMITHING, "${mat.displayName} Greatsword", "Weapons", (lv + 5).coerceAtMost(130), dur + 1200L, baseXp * 1.8, mapOf(bar to 4, "wooden_handle" to 1), "${key}_greatsword")
      list += ProductionRecipe("forge_${key}_battleaxe", SkillId.SMITHING, "${mat.displayName} Battleaxe", "Weapons", (lv + 6).coerceAtMost(130), dur + 1400L, baseXp * 1.9, mapOf(bar to 4, "wooden_handle" to 2), "${key}_battleaxe")

      list += ProductionRecipe("forge_${key}_helmet", SkillId.SMITHING, "${mat.displayName} Helmet", "Armor", lv + 1, dur, baseXp * 1.1, mapOf(bar to 2), "${key}_helmet")
      list += ProductionRecipe("forge_${key}_shield", SkillId.SMITHING, "${mat.displayName} Shield", "Armor", lv + 2, dur + 400L, baseXp * 1.3, mapOf(bar to 3), "${key}_shield")
      list += ProductionRecipe("forge_${key}_gauntlets", SkillId.SMITHING, "${mat.displayName} Gauntlets", "Armor", lv + 1, dur - 200L, baseXp * 0.9, mapOf(bar to 1), "${key}_gauntlets")
      list += ProductionRecipe("forge_${key}_boots", SkillId.SMITHING, "${mat.displayName} Boots", "Armor", lv + 1, dur - 200L, baseXp * 0.9, mapOf(bar to 1), "${key}_boots")
      list += ProductionRecipe("forge_${key}_platelegs", SkillId.SMITHING, "${mat.displayName} Greaves", "Armor", lv + 3, dur + 600L, baseXp * 1.5, mapOf(bar to 3), "${key}_platelegs")
      list += ProductionRecipe("forge_${key}_platebody", SkillId.SMITHING, "${mat.displayName} Chestplate", "Armor", (lv + 4).coerceAtMost(130), dur + 1100L, baseXp * 2.0, mapOf(bar to 5), "${key}_platebody")
    }
    return list
  }

  private fun buildCraftingRecipes(): List<ProductionRecipe> {
    val list = mutableListOf<ProductionRecipe>()
    // Material processing
    list += ProductionRecipe("craft_handle", SkillId.CRAFTING, "Wooden Handle", "Components", 1, 1500L, 12.0, mapOf("pine_logs" to 1), "wooden_handle", 2)
    list += ProductionRecipe("craft_handle_oak", SkillId.CRAFTING, "Oak Handle (x4)", "Components", 20, 2000L, 28.0, mapOf("oak_logs" to 1), "wooden_handle", 4)
    list += ProductionRecipe("craft_cloth", SkillId.CRAFTING, "Cloth", "Components", 1, 1800L, 14.0, mapOf("wool" to 2), "cloth", 1)
    list += ProductionRecipe("craft_bowstring", SkillId.CRAFTING, "Bowstring", "Components", 1, 1800L, 15.0, mapOf("flax" to 2), "bowstring", 1)
    list += ProductionRecipe("craft_bowstring_wool", SkillId.CRAFTING, "Spun Bowstring", "Components", 5, 2000L, 18.0, mapOf("wool" to 2), "bowstring", 1)
    list += ProductionRecipe("craft_leather", SkillId.CRAFTING, "Leather", "Components", 8, 2200L, 24.0, mapOf("hide" to 1), "leather", 1)
    list += ProductionRecipe("craft_hard_leather", SkillId.CRAFTING, "Hardened Leather", "Components", 20, 2800L, 42.0, mapOf("hide" to 2), "hardened_leather", 1)
    list += ProductionRecipe("craft_reinf_leather", SkillId.CRAFTING, "Reinforced Leather", "Components", 35, 3400L, 70.0, mapOf("hardened_leather" to 1, "iron_bar" to 1), "reinforced_leather", 1)
    list += ProductionRecipe("craft_bait", SkillId.CRAFTING, "Fishing Bait (x5)", "Components", 1, 1500L, 10.0, mapOf("raw_shrimp" to 1), "bait", 5)

    // Fishing rods across 9 tiers
    val metalKeys = listOf("copper", "bronze", "iron", "steel", "nickel_steel", "cobalt_steel", "titanium", "tungsten_alloy", "platinum_alloy")
    val metalNames = listOf("Copper", "Bronze", "Iron", "Steel", "Nickel Steel", "Cobalt Steel", "Titanium", "Tungsten Alloy", "Platinum Alloy")
    val woodLogs = listOf("pine_logs", "birch_logs", "oak_logs", "maple_logs", "willow_logs", "cedar_logs", "mahogany_logs", "redwood_logs", "ebony_logs")
    val woodKeys = listOf("pine", "birch", "oak", "maple", "willow", "cedar", "mahogany", "redwood", "ebony")
    val woodNames = listOf("Pine", "Birch", "Oak", "Maple", "Willow", "Cedar", "Mahogany", "Redwood", "Ebony")
    val rangedMats = listOf(
      MaterialTier.CLOTH, MaterialTier.LEATHER, MaterialTier.HARDENED_LEATHER,
      MaterialTier.REINFORCED_LEATHER, MaterialTier.WOLF_HIDE, MaterialTier.BEAR_HIDE,
      MaterialTier.CROCODILE_HIDE, MaterialTier.DRAGON_HIDE, MaterialTier.DRAGON_SCALE,
    )

    rangedMats.forEachIndexed { i, mat ->
      val tier = mat.tier
      val lv = mat.requiredLevel
      val matKey = mat.name.lowercase()
      val matInput = when (mat) {
        MaterialTier.CLOTH -> "cloth"
        MaterialTier.LEATHER -> "leather"
        MaterialTier.HARDENED_LEATHER -> "hardened_leather"
        MaterialTier.REINFORCED_LEATHER -> "reinforced_leather"
        MaterialTier.WOLF_HIDE -> "wolf_hide"
        MaterialTier.BEAR_HIDE -> "bear_hide"
        MaterialTier.CROCODILE_HIDE -> "crocodile_hide"
        MaterialTier.DRAGON_HIDE -> "dragon_hide"
        MaterialTier.DRAGON_SCALE -> "dragon_scales"
        else -> "cloth"
      }
      val logId = woodLogs[i]
      val woodKey = woodKeys[i]
      val woodName = woodNames[i]
      val metalKey = metalKeys[i]
      val metalName = metalNames[i]
      val barId = "${metalKey}_bar"
      val baseXp = 22.0 * tier * tier * 0.6 + 18.0
      val dur = 2600L + tier * 500L

      list += ProductionRecipe("craft_${metalKey}_rod", SkillId.CRAFTING, "$metalName Fishing Rod", "Tools", lv, dur, baseXp, mapOf(logId to 2, barId to 1, "bowstring" to 1), "${metalKey}_fishing_rod")
      list += ProductionRecipe("craft_${metalKey}_arrow", SkillId.CRAFTING, "$metalName Arrows (x15)", "Ammunition", lv, 2200L, baseXp * 0.7, mapOf(logId to 1, barId to 1, "feathers" to 5), "${metalKey}_arrow", 15)
      list += ProductionRecipe("craft_${metalKey}_bolt", SkillId.CRAFTING, "$metalName Bolts (x15)", "Ammunition", lv + 2, 2400L, baseXp * 0.8, mapOf(barId to 2, "feathers" to 5), "${metalKey}_bolt", 15)

      list += ProductionRecipe("craft_${woodKey}_shortbow", SkillId.CRAFTING, "$woodName Shortbow", "Ranged Weapons", lv, dur, baseXp * 1.15, mapOf(logId to 2, "bowstring" to 1), "${woodKey}_shortbow")
      list += ProductionRecipe("craft_${woodKey}_longbow", SkillId.CRAFTING, "$woodName Longbow", "Ranged Weapons", lv + 3, dur + 600L, baseXp * 1.45, mapOf(logId to 3, "bowstring" to 1), "${woodKey}_longbow")
      list += ProductionRecipe("craft_${woodKey}_crossbow", SkillId.CRAFTING, "$woodName Crossbow", "Ranged Weapons", lv + 2, dur + 500L, baseXp * 1.35, mapOf(logId to 2, barId to 1, "bowstring" to 1), "${woodKey}_crossbow")
      list += ProductionRecipe("craft_${woodKey}_heavy_xbow", SkillId.CRAFTING, "$woodName Heavy Crossbow", "Ranged Weapons", (lv + 5).coerceAtMost(130), dur + 1100L, baseXp * 1.8, mapOf(logId to 3, barId to 2, "bowstring" to 2), "${woodKey}_heavy_crossbow")
      list += ProductionRecipe("craft_${woodKey}_tknife", SkillId.CRAFTING, "${mat.displayName} Throwing Knives (x10)", "Ranged Weapons", lv + 1, 2200L, baseXp * 0.9, mapOf(barId to 1, matInput to 1), "${woodKey}_throwing_knife", 10)
      list += ProductionRecipe("craft_${woodKey}_javelin", SkillId.CRAFTING, "${mat.displayName} Javelins (x8)", "Ranged Weapons", lv + 3, 2500L, baseXp * 1.0, mapOf(logId to 1, barId to 1), "${woodKey}_javelin", 8)

      list += ProductionRecipe("craft_${matKey}_hood", SkillId.CRAFTING, "${mat.displayName} Hood", "Ranged Armor", lv + 1, dur, baseXp, mapOf(matInput to 2), "${matKey}_hood")
      list += ProductionRecipe("craft_${matKey}_tunic", SkillId.CRAFTING, "${mat.displayName} Tunic", "Ranged Armor", lv + 4, dur + 900L, baseXp * 1.7, mapOf(matInput to 4), "${matKey}_tunic")
      list += ProductionRecipe("craft_${matKey}_chaps", SkillId.CRAFTING, "${mat.displayName} Chaps", "Ranged Armor", lv + 3, dur + 500L, baseXp * 1.35, mapOf(matInput to 3), "${matKey}_chaps")
      list += ProductionRecipe("craft_${matKey}_bracers", SkillId.CRAFTING, "${mat.displayName} Bracers", "Ranged Armor", lv + 1, dur - 200L, baseXp * 0.85, mapOf(matInput to 1), "${matKey}_bracers")
      list += ProductionRecipe("craft_${matKey}_rboots", SkillId.CRAFTING, "${mat.displayName} Boots", "Ranged Armor", lv + 1, dur - 200L, baseXp * 0.85, mapOf(matInput to 1), "${matKey}_ranged_boots")
    }

    // Jewelry & Capes
    list += ProductionRecipe("craft_traveler_cape", SkillId.CRAFTING, "Traveler Cape", "Accessories", 1, 3000L, 30.0, mapOf("cloth" to 3), "traveler_cape")
    list += ProductionRecipe("craft_wolf_cloak", SkillId.CRAFTING, "Wolf Cloak", "Accessories", 25, 4500L, 95.0, mapOf("wolf_hide" to 3, "wolf_fang" to 2), "wolf_cloak")
    list += ProductionRecipe("craft_dragon_cloak", SkillId.CRAFTING, "Dragon Cloak", "Accessories", 90, 8000L, 450.0, mapOf("dragon_hide" to 4, "dragon_scales" to 2), "dragon_cloak")
    list += ProductionRecipe("craft_quartz_ring", SkillId.CRAFTING, "Silver Quartz Ring", "Accessories", 15, 3500L, 60.0, mapOf("silver_bar" to 1, "quartz" to 1), "silver_quartz_ring")
    list += ProductionRecipe("craft_ruby_ring", SkillId.CRAFTING, "Gold Ruby Ring", "Accessories", 40, 4500L, 145.0, mapOf("gold_bar" to 1, "ruby" to 1), "gold_ruby_ring")
    list += ProductionRecipe("craft_diamond_ring", SkillId.CRAFTING, "Platinum Diamond Ring", "Accessories", 95, 7500L, 520.0, mapOf("platinum_alloy_bar" to 1, "diamond" to 1), "platinum_diamond_ring")
    list += ProductionRecipe("craft_sapphire_amulet", SkillId.CRAFTING, "Silver Sapphire Amulet", "Accessories", 30, 4200L, 110.0, mapOf("silver_bar" to 1, "sapphire" to 1), "silver_sapphire_amulet")
    list += ProductionRecipe("craft_emerald_amulet", SkillId.CRAFTING, "Gold Emerald Amulet", "Accessories", 55, 5200L, 210.0, mapOf("gold_bar" to 1, "emerald" to 1), "gold_emerald_amulet")
    list += ProductionRecipe("craft_miner_lantern", SkillId.CRAFTING, "Miner Lantern", "Accessories", 15, 3800L, 75.0, mapOf("copper_bar" to 2, "quartz" to 1), "miner_lantern")

    return list
  }

  private fun buildAlchemyRecipes(): List<ProductionRecipe> {
    return listOf(
      ProductionRecipe("brew_attack", SkillId.ALCHEMY, "Attack Potion", "Combat Tonics", 1, 2800L, 26.0, mapOf("meadow_herb" to 2, "feathers" to 1), "attack_potion"),
      ProductionRecipe("brew_healing", SkillId.ALCHEMY, "Healing Potion", "Combat Tonics", 5, 3000L, 36.0, mapOf("meadow_herb" to 2, "raw_shrimp" to 1), "healing_potion"),
      ProductionRecipe("brew_strength", SkillId.ALCHEMY, "Strength Potion", "Combat Tonics", 12, 3300L, 52.0, mapOf("bitter_root" to 2, "bones" to 1), "strength_potion"),
      ProductionRecipe("brew_defense", SkillId.ALCHEMY, "Defense Potion", "Combat Tonics", 18, 3500L, 68.0, mapOf("cave_moss" to 2, "iron_ore" to 1), "defense_potion"),
      ProductionRecipe("brew_ranged", SkillId.ALCHEMY, "Ranged Potion", "Combat Tonics", 24, 3800L, 86.0, mapOf("sunleaf" to 2, "feathers" to 2), "ranged_potion"),
      ProductionRecipe("brew_mining", SkillId.ALCHEMY, "Mining Potion", "Gathering Tonics", 10, 3200L, 48.0, mapOf("cave_moss" to 1, "coal" to 2), "mining_potion"),
      ProductionRecipe("brew_fishing", SkillId.ALCHEMY, "Fishing Potion", "Gathering Tonics", 10, 3200L, 48.0, mapOf("sea_herb" to 2, "bait" to 2), "fishing_potion"),
      ProductionRecipe("brew_woodcutting", SkillId.ALCHEMY, "Woodcutting Potion", "Gathering Tonics", 14, 3200L, 56.0, mapOf("meadow_herb" to 2, "pine_logs" to 2), "woodcutting_potion"),
      ProductionRecipe("brew_cooking", SkillId.ALCHEMY, "Cooking Potion", "Production Tonics", 22, 3600L, 78.0, mapOf("sea_herb" to 2, "cooked_shrimp" to 1), "cooking_potion"),
      ProductionRecipe("brew_smithing", SkillId.ALCHEMY, "Smithing Potion", "Production Tonics", 32, 4000L, 115.0, mapOf("bitter_root" to 2, "coal" to 3), "smithing_potion"),
      ProductionRecipe("brew_crafting", SkillId.ALCHEMY, "Crafting Potion", "Production Tonics", 38, 4200L, 135.0, mapOf("sunleaf" to 2, "wool" to 2), "crafting_potion"),
      ProductionRecipe("brew_luck", SkillId.ALCHEMY, "Luck Potion", "Utility Tonics", 55, 5000L, 210.0, mapOf("frost_blossom" to 2, "quartz" to 1), "luck_potion"),
      ProductionRecipe("brew_experience", SkillId.ALCHEMY, "Experience Potion", "Utility Tonics", 75, 6200L, 340.0, mapOf("ember_dust" to 1, "crystal_shard" to 1, "sunleaf" to 2), "experience_potion"),
    )
  }
}
