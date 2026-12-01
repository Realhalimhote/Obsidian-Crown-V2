package com.example.game.data

import com.example.game.model.*

object WorldCatalog {
  val monsters: Map<String, MonsterDefinition> by lazy { buildMonsters().associateBy { it.id } }
  val regions: List<RegionDefinition> by lazy { buildRegions() }
  val pets: List<PetDefinition> by lazy { buildPets() }
  val quests: List<QuestDefinition> by lazy { buildQuests() }
  val achievements: List<AchievementDefinition> by lazy { buildAchievements() }
  val prestigeShopUpgrades: List<PrestigeShopUpgrade> by lazy { buildPrestigeUpgrades() }
  val townProjects: List<TownProjectDefinition> by lazy { buildTownProjects() }
  val realmTrialBosses: List<RealmTrialBoss> by lazy { buildRealmTrialBosses() }

  fun getMonster(id: String): MonsterDefinition? = monsters[id]
  fun getRegion(id: String): RegionDefinition? = regions.find { it.id == id }
  fun getPet(id: String): PetDefinition? = pets.find { it.id == id }

  private fun buildMonsters(): List<MonsterDefinition> = listOf(
    // 1. FARM (Level 1)
    MonsterDefinition(
      "hen", "Hen", "farm", 1, 22, 1, 3, 2200L, 8, 2, 18.0, 4L, 10L,
      lootTable = listOf(
        LootEntry("raw_chicken", 85.0, 1, 1),
        LootEntry("feathers", 80.0, 2, 6),
        LootEntry("bones", 100.0, 1, 1),
        LootEntry("meadow_herb", 12.0, 1, 1),
      ),
      petDropId = "pet_hen", petDropChancePct = 0.6, spriteKey = "mob_hen"
    ),
    MonsterDefinition(
      "sheep", "Sheep", "farm", 3, 35, 2, 5, 2400L, 12, 5, 28.0, 8L, 18L,
      lootTable = listOf(
        LootEntry("wool", 90.0, 1, 3),
        LootEntry("raw_lamb", 75.0, 1, 1),
        LootEntry("bones", 100.0, 1, 1),
      ),
      petDropId = "pet_hen", petDropChancePct = 0.4, spriteKey = "mob_sheep"
    ),
    MonsterDefinition(
      "cow", "Cow", "farm", 6, 55, 3, 7, 2600L, 16, 8, 42.0, 12L, 26L,
      lootTable = listOf(
        LootEntry("hide", 85.0, 1, 2),
        LootEntry("raw_beef", 80.0, 1, 1),
        LootEntry("bones", 100.0, 1, 1),
        LootEntry("copper_dagger", 6.0, 1, 1, isEquipment = true),
      ),
      spriteKey = "mob_cow"
    ),
    MonsterDefinition(
      "bull", "Bull", "farm", 10, 140, 6, 13, 2500L, 26, 14, 110.0, 45L, 95L,
      isBoss = true, hasArmorPhase = true,
      lootTable = listOf(
        LootEntry("hide", 100.0, 2, 4),
        LootEntry("raw_beef", 100.0, 2, 3),
        LootEntry("large_bones", 100.0, 1, 1),
        LootEntry("boss_remains", 35.0, 1, 1, isRare = true),
        LootEntry("bronze_sword", 18.0, 1, 1, isEquipment = true, isRare = true),
      ),
      petDropId = "pet_hen", petDropChancePct = 1.5, spriteKey = "boss_bull"
    ),

    // 2. GRASSLAND (Level 10)
    MonsterDefinition(
      "rabbit", "Rabbit", "grassland", 8, 45, 3, 7, 1900L, 18, 6, 40.0, 12L, 24L,
      lootTable = listOf(
        LootEntry("hide", 70.0, 1, 1),
        LootEntry("raw_meat", 75.0, 1, 1),
        LootEntry("bones", 100.0, 1, 1),
        LootEntry("flax", 30.0, 1, 3),
      ),
      spriteKey = "mob_rabbit"
    ),
    MonsterDefinition(
      "fox", "Fox", "grassland", 12, 75, 5, 11, 2100L, 24, 11, 65.0, 20L, 42L,
      lootTable = listOf(
        LootEntry("hide", 80.0, 1, 2),
        LootEntry("raw_meat", 70.0, 1, 1),
        LootEntry("bones", 100.0, 1, 1),
        LootEntry("meadow_herb", 22.0, 1, 2),
      ),
      petDropId = "pet_fox", petDropChancePct = 0.55, spriteKey = "mob_fox"
    ),
    MonsterDefinition(
      "boar", "Boar", "grassland", 16, 110, 7, 15, 2500L, 30, 16, 95.0, 28L, 58L,
      lootTable = listOf(
        LootEntry("raw_pork", 85.0, 1, 2),
        LootEntry("hide", 75.0, 1, 2),
        LootEntry("bones", 100.0, 1, 2),
        LootEntry("bronze_helmet", 5.0, 1, 1, isEquipment = true),
      ),
      spriteKey = "mob_boar"
    ),
    MonsterDefinition(
      "giant_boar", "Giant Boar", "grassland", 22, 310, 12, 24, 2400L, 46, 25, 260.0, 90L, 185L,
      isBoss = true, hasEnragePhase = true,
      lootTable = listOf(
        LootEntry("raw_pork", 100.0, 3, 5),
        LootEntry("large_bones", 100.0, 1, 2),
        LootEntry("boss_remains", 45.0, 1, 1, isRare = true),
        LootEntry("iron_axe", 20.0, 1, 1, isEquipment = true, isRare = true),
      ),
      petDropId = "pet_fox", petDropChancePct = 1.5, spriteKey = "boss_boar"
    ),

    // 3. FOREST (Level 25)
    MonsterDefinition(
      "wolf", "Wolf", "forest", 24, 150, 10, 20, 2100L, 44, 22, 135.0, 42L, 84L,
      lootTable = listOf(
        LootEntry("wolf_hide", 55.0, 1, 2),
        LootEntry("wolf_fang", 45.0, 1, 2),
        LootEntry("raw_meat", 80.0, 1, 2),
        LootEntry("bones", 100.0, 1, 2),
      ),
      petDropId = "pet_wolf", petDropChancePct = 0.5, spriteKey = "mob_wolf"
    ),
    MonsterDefinition(
      "spider", "Spider", "forest", 28, 185, 13, 25, 2000L, 52, 26, 175.0, 54L, 105L,
      lootTable = listOf(
        LootEntry("bowstring", 45.0, 1, 2),
        LootEntry("bitter_root", 28.0, 1, 2),
        LootEntry("iron_dagger", 6.0, 1, 1, isEquipment = true),
      ),
      spriteKey = "mob_spider"
    ),
    MonsterDefinition(
      "dire_wolf", "Dire Wolf", "forest", 34, 240, 16, 30, 2050L, 62, 32, 230.0, 75L, 145L,
      lootTable = listOf(
        LootEntry("wolf_hide", 75.0, 1, 3),
        LootEntry("wolf_fang", 65.0, 1, 3),
        LootEntry("large_bones", 65.0, 1, 1),
        LootEntry("oak_shortbow", 6.0, 1, 1, isEquipment = true),
      ),
      petDropId = "pet_wolf", petDropChancePct = 0.75, spriteKey = "mob_dire_wolf"
    ),
    MonsterDefinition(
      "giant_spider", "Giant Spider", "forest", 38, 620, 20, 38, 2200L, 76, 40, 560.0, 180L, 340L,
      isBoss = true, hasArmorPhase = true, hasEnragePhase = true,
      lootTable = listOf(
        LootEntry("bowstring", 100.0, 3, 6),
        LootEntry("bitter_root", 85.0, 2, 4),
        LootEntry("boss_remains", 55.0, 1, 1, isRare = true),
        LootEntry("steel_sword", 22.0, 1, 1, isEquipment = true, isRare = true),
      ),
      petDropId = "pet_wolf", petDropChancePct = 1.6, spriteKey = "boss_spider"
    ),

    // 4. CAVE (Level 40)
    MonsterDefinition(
      "rat", "Rat", "cave", 36, 210, 14, 27, 1850L, 60, 30, 210.0, 65L, 120L,
      lootTable = listOf(
        LootEntry("bones", 100.0, 1, 2),
        LootEntry("cave_moss", 35.0, 1, 2),
        LootEntry("coal", 30.0, 1, 3),
      ),
      spriteKey = "mob_rat"
    ),
    MonsterDefinition(
      "goblin", "Goblin", "cave", 42, 290, 19, 36, 2200L, 75, 40, 295.0, 95L, 185L,
      lootTable = listOf(
        LootEntry("iron_bar", 30.0, 1, 2),
        LootEntry("copper_arrow", 40.0, 5, 15),
        LootEntry("bones", 100.0, 1, 2),
        LootEntry("steel_dagger", 7.0, 1, 1, isEquipment = true),
      ),
      spriteKey = "mob_goblin"
    ),
    MonsterDefinition(
      "bear", "Bear", "cave", 48, 390, 24, 46, 2600L, 88, 52, 410.0, 130L, 250L,
      lootTable = listOf(
        LootEntry("bear_hide", 65.0, 1, 2),
        LootEntry("raw_meat", 85.0, 2, 3),
        LootEntry("large_bones", 90.0, 1, 2),
      ),
      petDropId = "pet_bear", petDropChancePct = 0.5, spriteKey = "mob_bear"
    ),
    MonsterDefinition(
      "cave_troll", "Cave Troll", "cave", 54, 1150, 32, 60, 2650L, 112, 68, 1050.0, 320L, 620L,
      isBoss = true, hasArmorPhase = true,
      lootTable = listOf(
        LootEntry("large_bones", 100.0, 2, 4),
        LootEntry("crystal_shard", 50.0, 1, 2, isRare = true),
        LootEntry("boss_remains", 65.0, 1, 1, isRare = true),
        LootEntry("steel_greatsword", 20.0, 1, 1, isEquipment = true, isRare = true),
      ),
      petDropId = "pet_bear", petDropChancePct = 1.6, spriteKey = "boss_troll"
    ),

    // 5. SWAMP (Level 55)
    MonsterDefinition(
      "snake", "Snake", "swamp", 56, 460, 28, 52, 1950L, 105, 58, 510.0, 165L, 310L,
      lootTable = listOf(
        LootEntry("sunleaf", 38.0, 1, 2),
        LootEntry("bones", 100.0, 1, 2),
        LootEntry("leather_tunic", 5.0, 1, 1, isEquipment = true),
      ),
      spriteKey = "mob_snake"
    ),
    MonsterDefinition(
      "crocodile", "Crocodile", "swamp", 62, 610, 35, 66, 2450L, 124, 76, 680.0, 220L, 420L,
      lootTable = listOf(
        LootEntry("crocodile_hide", 70.0, 1, 2),
        LootEntry("large_bones", 80.0, 1, 2),
        LootEntry("raw_meat", 80.0, 2, 4),
      ),
      spriteKey = "mob_croc"
    ),
    MonsterDefinition(
      "giant_crocodile", "Giant Crocodile", "swamp", 68, 1850, 44, 84, 2400L, 148, 95, 1650.0, 520L, 980L,
      isBoss = true, hasArmorPhase = true, hasEnragePhase = true,
      lootTable = listOf(
        LootEntry("crocodile_hide", 100.0, 3, 5),
        LootEntry("emerald", 45.0, 1, 2, isRare = true),
        LootEntry("boss_remains", 70.0, 1, 1, isRare = true),
        LootEntry("nickel_steel_platebody", 18.0, 1, 1, isEquipment = true, isRare = true),
      ),
      spriteKey = "boss_croc"
    ),

    // 6. DESERT (Level 70)
    MonsterDefinition(
      "bandit", "Bandit", "desert", 70, 720, 40, 76, 2100L, 142, 85, 820.0, 290L, 540L,
      lootTable = listOf(
        LootEntry("steel_bar", 30.0, 1, 2),
        LootEntry("iron_arrow", 45.0, 8, 18),
        LootEntry("sunleaf", 35.0, 1, 2),
      ),
      spriteKey = "mob_bandit"
    ),
    MonsterDefinition(
      "scorpion", "Scorpion", "desert", 76, 890, 48, 90, 2200L, 160, 102, 1040.0, 340L, 650L,
      lootTable = listOf(
        LootEntry("ruby", 15.0, 1, 1, isRare = true),
        LootEntry("large_bones", 90.0, 1, 2),
        LootEntry("nickel_steel_spear", 6.0, 1, 1, isEquipment = true),
      ),
      spriteKey = "mob_scorpion"
    ),
    MonsterDefinition(
      "giant_scorpion", "Giant Scorpion", "desert", 84, 2800, 58, 112, 2300L, 190, 128, 2500.0, 780L, 1450L,
      isBoss = true, hasArmorPhase = true, hasEnragePhase = true,
      lootTable = listOf(
        LootEntry("crystal_shard", 65.0, 1, 3, isRare = true),
        LootEntry("ruby", 55.0, 1, 2, isRare = true),
        LootEntry("boss_remains", 80.0, 1, 1, isRare = true),
        LootEntry("cobalt_steel_sword", 20.0, 1, 1, isEquipment = true, isRare = true),
      ),
      spriteKey = "boss_scorpion"
    ),

    // 7. MOUNTAIN (Level 85)
    MonsterDefinition(
      "orc", "Orc", "mountain", 85, 1080, 56, 106, 2350L, 185, 120, 1320.0, 440L, 840L,
      lootTable = listOf(
        LootEntry("nickel_steel_bar", 28.0, 1, 2),
        LootEntry("large_bones", 100.0, 1, 2),
        LootEntry("cobalt_steel_axe", 6.0, 1, 1, isEquipment = true),
      ),
      spriteKey = "mob_orc"
    ),
    MonsterDefinition(
      "golem", "Golem", "mountain", 92, 1380, 64, 122, 2800L, 205, 155, 1680.0, 520L, 990L,
      lootTable = listOf(
        LootEntry("titanium_ore", 35.0, 1, 3),
        LootEntry("crystal_shard", 28.0, 1, 2),
        LootEntry("diamond", 8.0, 1, 1, isRare = true),
      ),
      spriteKey = "mob_golem"
    ),
    MonsterDefinition(
      "mountain_giant", "Mountain Giant", "mountain", 98, 4200, 76, 146, 2700L, 235, 175, 3800.0, 1150L, 2200L,
      isBoss = true, hasArmorPhase = true,
      lootTable = listOf(
        LootEntry("large_bones", 100.0, 3, 5),
        LootEntry("diamond", 40.0, 1, 2, isRare = true),
        LootEntry("boss_remains", 90.0, 1, 2, isRare = true),
        LootEntry("titanium_battleaxe", 20.0, 1, 1, isEquipment = true, isRare = true),
      ),
      spriteKey = "boss_giant"
    ),

    // 8. RUINS (Level 100)
    MonsterDefinition(
      "skeleton", "Skeleton", "ruins", 100, 1600, 74, 140, 2150L, 230, 150, 2050.0, 680L, 1250L,
      lootTable = listOf(
        LootEntry("bones", 100.0, 2, 4),
        LootEntry("large_bones", 60.0, 1, 2),
        LootEntry("steel_bolt", 45.0, 10, 20),
      ),
      spriteKey = "mob_skeleton"
    ),
    MonsterDefinition(
      "ogre", "Ogre", "ruins", 106, 2050, 86, 162, 2650L, 255, 175, 2600.0, 820L, 1580L,
      lootTable = listOf(
        LootEntry("large_bones", 100.0, 2, 3),
        LootEntry("cobalt_steel_bar", 30.0, 1, 2),
        LootEntry("titanium_mace", 7.0, 1, 1, isEquipment = true),
      ),
      spriteKey = "mob_ogre"
    ),
    MonsterDefinition(
      "skeleton_king", "Skeleton King", "ruins", 112, 6200, 98, 188, 2300L, 290, 210, 5600.0, 1750L, 3300L,
      isBoss = true, hasArmorPhase = true, hasEnragePhase = true,
      lootTable = listOf(
        LootEntry("boss_remains", 100.0, 1, 2, isRare = true),
        LootEntry("crystal_shard", 85.0, 2, 4, isRare = true),
        LootEntry("titanium_platebody", 22.0, 1, 1, isEquipment = true, isRare = true),
      ),
      spriteKey = "boss_skeleton_king"
    ),

    // 9. SNOWFIELD (Level 115)
    MonsterDefinition(
      "polar_bear", "Polar Bear", "snowfield", 114, 2400, 96, 180, 2400L, 285, 205, 3200.0, 1050L, 1950L,
      lootTable = listOf(
        LootEntry("bear_hide", 85.0, 2, 4),
        LootEntry("frost_blossom", 45.0, 1, 3),
        LootEntry("large_bones", 100.0, 2, 3),
      ),
      petDropId = "pet_bear", petDropChancePct = 0.7, spriteKey = "mob_polar_bear"
    ),
    MonsterDefinition(
      "ice_giant", "Ice Giant", "snowfield", 120, 3100, 110, 208, 2600L, 315, 235, 4100.0, 1300L, 2500L,
      lootTable = listOf(
        LootEntry("frost_blossom", 55.0, 2, 4),
        LootEntry("tungsten_alloy_bar", 25.0, 1, 2),
        LootEntry("sapphire", 30.0, 1, 2, isRare = true),
      ),
      spriteKey = "mob_ice_giant"
    ),
    MonsterDefinition(
      "ice_giant_king", "Ice Giant King", "snowfield", 126, 8800, 124, 236, 2450L, 355, 265, 8200.0, 2600L, 4900L,
      isBoss = true, hasArmorPhase = true, hasEnragePhase = true,
      lootTable = listOf(
        LootEntry("boss_remains", 100.0, 2, 3, isRare = true),
        LootEntry("diamond", 65.0, 1, 3, isRare = true),
        LootEntry("tungsten_alloy_greatsword", 22.0, 1, 1, isEquipment = true, isRare = true),
      ),
      spriteKey = "boss_ice_giant_king"
    ),

    // 10. VOLCANO (Level 130)
    MonsterDefinition(
      "dragon", "Dragon", "volcano", 128, 4600, 136, 255, 2350L, 375, 285, 6500.0, 2100L, 3900L,
      lootTable = listOf(
        LootEntry("dragon_hide", 75.0, 1, 3),
        LootEntry("dragon_scales", 65.0, 1, 3),
        LootEntry("dragon_bones", 100.0, 1, 2),
        LootEntry("dragon_claws", 45.0, 1, 2),
        LootEntry("ember_dust", 55.0, 1, 3),
      ),
      petDropId = "pet_dragon", petDropChancePct = 0.6, spriteKey = "mob_dragon"
    ),
    MonsterDefinition(
      "dragon_king", "Dragon King", "volcano", 135, 13500, 158, 300, 2250L, 425, 330, 14000.0, 4500L, 8500L,
      isBoss = true, hasArmorPhase = true, hasEnragePhase = true,
      lootTable = listOf(
        LootEntry("dragon_hide", 100.0, 3, 6),
        LootEntry("dragon_scales", 100.0, 3, 5),
        LootEntry("dragon_bones", 100.0, 2, 4),
        LootEntry("dragon_claws", 90.0, 2, 4),
        LootEntry("boss_remains", 100.0, 2, 4, isRare = true),
        LootEntry("platinum_alloy_sword", 25.0, 1, 1, isEquipment = true, isRare = true),
        LootEntry("dragon_cloak", 12.0, 1, 1, isEquipment = true, isRare = true),
      ),
      petDropId = "pet_dragon", petDropChancePct = 2.0, spriteKey = "boss_dragon_king"
    ),
  )

  private fun buildRegions(): List<RegionDefinition> = listOf(
    RegionDefinition("farm", "Farm", 1, 0L, null, "bull", listOf("hen", "sheep", "cow", "bull"), "Quiet farmlands ideal for early melee and ranged training.", "Feathers, Wool, Raw Beef, Hide"),
    RegionDefinition("grassland", "Grassland", 10, 150L, "bull", "giant_boar", listOf("rabbit", "fox", "boar", "giant_boar"), "Open plains inhabited by swift game and wild boars.", "Flax, Raw Pork, Meadow Herbs"),
    RegionDefinition("forest", "Forest", 25, 650L, "giant_boar", "giant_spider", listOf("wolf", "spider", "dire_wolf", "giant_spider"), "Dense woodland prowled by wolf packs and giant spiders.", "Wolf Hide, Wolf Fangs, Bowstrings"),
    RegionDefinition("cave", "Cave", 40, 2000L, "giant_spider", "cave_troll", listOf("rat", "goblin", "bear", "cave_troll"), "Damp subterranean caverns carved by goblins and trolls.", "Bear Hide, Cave Moss, Crystal Shards"),
    RegionDefinition("swamp", "Swamp", 55, 5500L, "cave_troll", "giant_crocodile", listOf("snake", "crocodile", "giant_crocodile"), "Misty marshland ruled by armored reptiles.", "Crocodile Hide, Sunleaf, Emeralds"),
    RegionDefinition("desert", "Desert", 70, 14000L, "giant_crocodile", "giant_scorpion", listOf("bandit", "scorpion", "giant_scorpion"), "Sun-scorched dunes guarded by bandits and scorpions.", "Rubies, Steel Bars, Arrows"),
    RegionDefinition("mountain", "Mountain", 85, 32000L, "giant_scorpion", "mountain_giant", listOf("orc", "golem", "mountain_giant"), "Craggy peaks where stone golems and orcs clash.", "Titanium Ore, Diamonds, Cobalt Gear"),
    RegionDefinition("ruins", "Ruins", 100, 75000L, "mountain_giant", "skeleton_king", listOf("skeleton", "ogre", "skeleton_king"), "Ancient stone citadel haunted by restless undead.", "Large Bones, Boss Remains, Titanium Armor"),
    RegionDefinition("snowfield", "Snowfield", 115, 160000L, "skeleton_king", "ice_giant_king", listOf("polar_bear", "ice_giant", "ice_giant_king"), "Frozen northern expanse where frost giants march.", "Frost Blossoms, Tungsten Bars, Sapphires"),
    RegionDefinition("volcano", "Volcano", 130, 350000L, "ice_giant_king", "dragon_king", listOf("dragon", "dragon_king"), "Scorching volcanic caldera housing dragons and the Dragon King.", "Dragon Hide, Dragon Scales, Dragon Bones"),
  )

  private fun buildPets(): List<PetDefinition> = listOf(
    PetDefinition("pet_beaver", "Beaver", "Woodcutting", "Increases Woodcutting speed and extra log chance.", "woodcutting", 6.0, "pet_beaver"),
    PetDefinition("pet_mole", "Mole", "Mining", "Increases Mining extraction success and rare gem find.", "mining", 6.0, "pet_mole"),
    PetDefinition("pet_otter", "Otter", "Fishing", "Increases Fishing catch probability and multi-catch chance.", "fishing", 6.0, "pet_otter"),
    PetDefinition("pet_hen", "Hen", "Farm Combat", "Improves Cooking speed and food healing efficiency.", "cooking_healing", 6.0, "pet_hen"),
    PetDefinition("pet_fox", "Fox", "Grassland & Thieving", "Boosts Thieving success rate and gold earned.", "thieving_gold", 6.0, "pet_fox"),
    PetDefinition("pet_wolf", "Wolf", "Forest Combat", "Increases Combat Accuracy and Critical Strike Chance.", "combat_accuracy_crit", 5.0, "pet_wolf"),
    PetDefinition("pet_bear", "Bear", "Cave & Snowfield", "Increases Maximum Health and Damage Reduction.", "combat_defense", 6.0, "pet_bear"),
    PetDefinition("pet_dragon", "Dragon", "Volcano & Trials", "Boosts Physical Damage and Rare Item Discovery.", "combat_damage_luck", 7.0, "pet_dragon"),
  )

  private fun buildQuests(): List<QuestDefinition> = listOf(
    QuestDefinition("q_intro_mine", "First Strike", "Intro", "Mine 20 Coal from the shared vein.", "mined_coal", 20, 120L, "copper_pickaxe", 1, SkillId.MINING, 80.0),
    QuestDefinition("q_intro_fish", "River Bounty", "Intro", "Catch 25 Raw Shrimp from the fishing spot.", "caught_raw_shrimp", 25, 140L, "bait", 25, SkillId.FISHING, 90.0),
    QuestDefinition("q_intro_chop", "Timber Supply", "Intro", "Chop 20 Pine Logs.", "chopped_pine_logs", 20, 120L, "pine_logs", 15, SkillId.WOODCUTTING, 90.0),
    QuestDefinition("q_intro_cook", "Hearth Fire", "Intro", "Cook 10 portions of food in the passive kitchen.", "cooked_total", 10, 200L, "cooked_shrimp", 10, SkillId.COOKING, 150.0),
    QuestDefinition("q_prog_smelt", "Foundry Basics", "Progression", "Smelt 25 Copper or Iron Bars.", "smelted_bars", 25, 450L, "coal", 30, SkillId.SMITHING, 300.0),
    QuestDefinition("q_prog_wolf", "Forest Hunt", "Combat", "Defeat 100 Wolves.", "kills_wolf", 100, 1200L, "wolf_hide", 10, SkillId.STRENGTH, 900.0),
    QuestDefinition("q_prog_iron", "Ironworks", "Skill", "Produce 50 Iron Bars.", "smelted_iron_bar", 50, 1500L, "iron_ore", 25, SkillId.SMITHING, 1200.0),
    QuestDefinition("q_prog_rare", "Forged Quality", "Collection", "Discover or forge a Rare (Tier 5+) piece of equipment.", "discovered_rare_plus", 1, 2000L, "crystal_shard", 5),
    QuestDefinition("q_daily_gather", "Daily Harvest", "Daily", "Complete 60 gathering actions (Mining, Fishing, or Woodcutting).", "gathering_actions", 60, 600L, "experience_potion", 2),
    QuestDefinition("q_daily_combat", "Daily Patrol", "Daily", "Defeat 40 monsters in any region.", "total_kills", 40, 750L, "healing_potion", 3),
    QuestDefinition("q_weekly_boss", "Weekly Trophy", "Weekly", "Defeat 10 Regional Bosses.", "boss_kills", 10, 4500L, "boss_remains", 4),
    QuestDefinition("q_prestige_one", "Rebirth", "Progression", "Complete 1 Skill Prestige cycle.", "prestige_completed", 1, 10000L, "obsidian_crown_signet", 1),
  )

  private fun buildAchievements(): List<AchievementDefinition> = listOf(
    AchievementDefinition("ach_lvl_25", "Apprentice", "Reach level 25 in any skill.", "max_skill_level", 25, 300L, "Apprentice", "+2% Global XP", "xp", 2.0),
    AchievementDefinition("ach_lvl_75", "Master Craftsman", "Reach level 75 in any skill.", "max_skill_level", 75, 2500L, "Master", "+4% Global XP", "xp", 4.0),
    AchievementDefinition("ach_lvl_130", "Grandmaster", "Reach level 130 in any skill.", "max_skill_level", 130, 15000L, "Grandmaster", "+6% Global XP", "xp", 6.0),
    AchievementDefinition("ach_kills_500", "Monster Slayer", "Defeat 500 monsters.", "total_kills", 500, 1200L, "Slayer", "+3% Physical Damage", "damage", 3.0),
    AchievementDefinition("ach_kills_5000", "Warlord", "Defeat 5,000 monsters.", "total_kills", 5000, 8500L, "Warlord", "+5% Physical Damage", "damage", 5.0),
    AchievementDefinition("ach_boss_dragon", "Dragon Bane", "Defeat the Dragon King in the Volcano.", "defeated_dragon_king", 1, 25000L, "Dragon Bane", "+5% Max Health", "hp", 5.0),
    AchievementDefinition("ach_gather_2000", "Prospector", "Complete 2,000 gathering actions.", "gathering_actions", 2000, 2200L, "Prospector", "+4% Gathering Speed", "gathering", 4.0),
    AchievementDefinition("ach_collect_30", "Archivist", "Discover 30 unique items in your Collection.", "discovered_count", 30, 2000L, "Archivist", "+3% Rare Discovery", "luck", 3.0),
    AchievementDefinition("ach_pet_3", "Beast Keeper", "Obtain 3 different pets.", "pets_owned", 3, 3500L, "Beast Keeper", "+3% Gathering Yield", "yield", 3.0),
    AchievementDefinition("ach_prestige_1", "Ascended", "Complete your first Skill Prestige.", "prestige_completed", 1, 8000L, "Ascended", "+5% Global XP", "xp", 5.0),
    AchievementDefinition("ach_regions_all", "World Explorer", "Unlock all 10 world regions.", "regions_unlocked", 10, 12000L, "Explorer", "+4% Gold Earned", "gold", 4.0),
    AchievementDefinition("ach_playtime_1h", "Dedicated", "Accumulate 1 hour of active or offline progression.", "playtime_minutes", 60, 500L, "Dedicated", "+2% Production Speed", "production", 2.0),
  )

  private fun buildPrestigeUpgrades(): List<PrestigeShopUpgrade> = listOf(
    PrestigeShopUpgrade("p_global_xp", "Scholar's Tome", "+5% Global Skill XP per level.", 20, 4, 2, 5.0),
    PrestigeShopUpgrade("p_gathering", "Steady Hands", "+4% Gathering Speed & Success per level.", 15, 4, 2, 4.0),
    PrestigeShopUpgrade("p_production", "Master Forge", "+4% Production Speed per level.", 15, 4, 2, 4.0),
    PrestigeShopUpgrade("p_max_hp", "Iron Constitution", "+6% Maximum Health per level.", 20, 5, 2, 6.0),
    PrestigeShopUpgrade("p_damage", "Warrior's Edge", "+5% Physical Damage per level.", 20, 5, 3, 5.0),
    PrestigeShopUpgrade("p_defense", "Bulwark Ward", "+5% Defense per level.", 20, 5, 2, 5.0),
    PrestigeShopUpgrade("p_discovery", "Treasure Sense", "+4% Item Discovery & Rarity Luck per level.", 15, 6, 3, 4.0),
    PrestigeShopUpgrade("p_healing", "Hearty Appetite", "+5% Food Healing per level.", 15, 4, 2, 5.0),
    PrestigeShopUpgrade("p_fuel", "Hearth Conservation", "+4% Chance to save wood fuel when cooking.", 12, 5, 3, 4.0),
    PrestigeShopUpgrade("p_offline", "Enduring Vigil", "+2 Hours Offline Progression Cap per level.", 6, 6, 4, 1.0),
  )

  private fun buildTownProjects(): List<TownProjectDefinition> = listOf(
    TownProjectDefinition("town_xp", "Citadel Library", "Contribute gold and pine logs for +12% Global XP (30m).", 500L, "pine_logs", 30L, 1800L, 12.0),
    TownProjectDefinition("town_gather", "Miners & Anglers Guild", "Contribute gold and coal for +15% Gathering Speed & Yield (30m).", 750L, "coal", 40L, 1800L, 15.0),
    TownProjectDefinition("town_prod", "Royal Foundry", "Contribute gold and iron ore for +15% Production Speed (30m).", 1200L, "iron_ore", 25L, 1800L, 15.0),
    TownProjectDefinition("town_luck", "Watchtower Signal", "Contribute gold and quartz for +12% Item Discovery & Gold (30m).", 1500L, "quartz", 10L, 1800L, 12.0),
  )

  private fun buildRealmTrialBosses(): List<RealmTrialBoss> = listOf(
    RealmTrialBoss("trial_iron_colossus", "Iron Colossus Trial", "mountain_giant", 3, listOf(1000L, 3500L, 8000L), "obsidian_crown_signet", "pet_bear"),
    RealmTrialBoss("trial_ash_wyrm", "Ashen Dragon Trial", "dragon_king", 3, listOf(2500L, 8000L, 18000L), "dragon_cloak", "pet_dragon"),
  )

  /**
   * Validates that every data-driven reference resolves to a real definition.
   */
  fun validateCatalog(): List<String> {
    val errors = mutableListOf<String>()
    RecipeCatalog.miningMinerals.forEach { if (ItemCatalog.get(it.itemId) == null) errors += "Missing mining item ${it.itemId}" }
    RecipeCatalog.fishingSpecies.forEach { if (ItemCatalog.get(it.itemId) == null) errors += "Missing fishing item ${it.itemId}" }
    RecipeCatalog.trees.forEach {
      if (ItemCatalog.get(it.logItemId) == null) errors += "Missing log ${it.logItemId}"
      if (ItemCatalog.get(it.rareHerbId) == null) errors += "Missing herb ${it.rareHerbId}"
    }
    RecipeCatalog.cookingRecipes.forEach {
      if (ItemCatalog.get(it.rawFoodId) == null) errors += "Missing raw food ${it.rawFoodId}"
      if (ItemCatalog.get(it.cookedFoodId) == null) errors += "Missing cooked food ${it.cookedFoodId}"
    }
    (RecipeCatalog.smithingRecipes + RecipeCatalog.craftingRecipes + RecipeCatalog.alchemyRecipes).forEach { r ->
      if (ItemCatalog.get(r.outputItemId) == null) errors += "Missing recipe output ${r.outputItemId} in ${r.id}"
      r.inputs.keys.forEach { inp ->
        if (ItemCatalog.get(inp) == null) errors += "Missing recipe input $inp in ${r.id}"
      }
    }
    monsters.values.forEach { m ->
      m.lootTable.forEach { l -> if (ItemCatalog.get(l.itemId) == null) errors += "Missing loot ${l.itemId} in ${m.id}" }
      m.petDropId?.let { if (getPet(it) == null) errors += "Missing pet $it in ${m.id}" }
    }
    regions.forEach { r ->
      if (getMonster(r.bossId) == null) errors += "Missing boss ${r.bossId} in region ${r.id}"
      r.monsterIds.forEach { mid -> if (getMonster(mid) == null) errors += "Missing monster $mid in region ${r.id}" }
    }
    return errors
  }
}
