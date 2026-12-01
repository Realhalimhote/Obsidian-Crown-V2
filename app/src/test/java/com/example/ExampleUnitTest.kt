package com.example

import com.example.game.ads.AdRewardType
import com.example.game.ads.OfflineFirstRewardedAdManager
import com.example.game.ads.RewardedAdAvailability
import com.example.game.data.BalanceConfig
import com.example.game.data.RecipeCatalog
import com.example.game.data.WorldCatalog
import com.example.game.engine.CombatCalculator
import com.example.game.engine.GameActions
import com.example.game.engine.GameEngine
import com.example.game.engine.OfflineSimulator
import com.example.game.model.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

  private val baseNowMs = 1_750_000_000_000L

  @Test
  fun catalogIntegrity_hasNoBrokenReferences_andNoMagicSkill() {
    val errors = WorldCatalog.validateCatalog()
    assertTrue("Catalog validation failed: $errors", errors.isEmpty())
    assertEquals(15, SkillId.entries.size)
    assertFalse(SkillId.entries.any { it.name.contains("MAGIC", ignoreCase = true) })
  }

  @Test
  fun mining_level1AndIndependentPool_preservesOlderProbabilitiesOnLevelUp() {
    val stateLv1 = GameEngine.createNewGame(baseNowMs)
    val coal = RecipeCatalog.miningMinerals.first { it.itemId == "coal" }
    val copper = RecipeCatalog.miningMinerals.first { it.itemId == "copper_ore" }
    val tin = RecipeCatalog.miningMinerals.first { it.itemId == "tin_ore" }

    val coalChanceLv1 = GameEngine.miningExtractionChance(stateLv1, coal, baseNowMs)
    assertTrue(coalChanceLv1 > 20.0)
    assertEquals(0.0, GameEngine.miningExtractionChance(stateLv1, copper, baseNowMs), 0.001)

    val stateLv20 = stateLv1.copy(
      skills = stateLv1.skills + (SkillId.MINING to SkillProgress(level = 20, highestLevel = 20, xp = BalanceConfig.xpForLevel(20)))
    )
    val coalChanceLv20 = GameEngine.miningExtractionChance(stateLv20, coal, baseNowMs)
    val copperChanceLv20 = GameEngine.miningExtractionChance(stateLv20, copper, baseNowMs)
    val tinChanceLv20 = GameEngine.miningExtractionChance(stateLv20, tin, baseNowMs)

    assertTrue("Older resource probability must never drop on higher tier unlock", coalChanceLv20 >= coalChanceLv1)
    assertTrue(copperChanceLv20 > 20.0)
    assertTrue(tinChanceLv20 > 20.0)

    // Verify failed mining round still grants small XP and never stalls
    var miningState = GameEngine.startMining(stateLv1, baseNowMs)
    val beforeXp = miningState.skills[SkillId.MINING]!!.xp
    val afterTick = GameEngine.advanceTick(miningState, 15_000L, baseNowMs + 15_000L, Random(42)).state
    assertTrue(afterTick.skills[SkillId.MINING]!!.xp > beforeXp)
  }

  @Test
  fun fishing_level1AndIndependentPool_preservesOlderProbabilities() {
    val stateLv1 = GameEngine.createNewGame(baseNowMs)
    val shrimp = RecipeCatalog.fishingSpecies.first { it.itemId == "raw_shrimp" }
    val sardine = RecipeCatalog.fishingSpecies.first { it.itemId == "raw_sardine" }

    val shrimpLv1 = GameEngine.fishingCatchChance(stateLv1, shrimp, baseNowMs)
    assertTrue(shrimpLv1 > 20.0)
    assertEquals(0.0, GameEngine.fishingCatchChance(stateLv1, sardine, baseNowMs), 0.001)

    val stateLv15 = stateLv1.copy(
      skills = stateLv1.skills + (SkillId.FISHING to SkillProgress(level = 15, highestLevel = 15, xp = BalanceConfig.xpForLevel(15)))
    )
    val shrimpLv15 = GameEngine.fishingCatchChance(stateLv15, shrimp, baseNowMs)
    assertTrue(shrimpLv15 >= shrimpLv1)
    assertTrue(GameEngine.fishingCatchChance(stateLv15, sardine, baseNowMs) > 20.0)
  }

  @Test
  fun cooking_unlockGate_materialReservation_cancellation_and_concurrency() {
    var state = GameEngine.createNewGame(baseNowMs)
    assertFalse(state.cookingUnlocked)

    val lockedRes = GameEngine.startCookingBatch(state, "cook_shrimp", "pine_logs", 2, baseNowMs)
    assertNotNull(lockedRes.second)

    // Reach Woodcutting 5 + Fishing 5 to unlock Cooking
    state = GameEngine.grantSkillXp(state, SkillId.WOODCUTTING, BalanceConfig.xpForLevel(5) + 10.0, baseNowMs).first
    state = GameEngine.grantSkillXp(state, SkillId.FISHING, BalanceConfig.xpForLevel(5) + 10.0, baseNowMs).first
    assertTrue(state.cookingUnlocked)

    state = GameEngine.addStackItem(state, "raw_shrimp", 10L)
    state = GameEngine.addStackItem(state, "pine_logs", 10L)
    val initialShrimp = state.inventory.stacks["raw_shrimp"]!!
    val initialLogs = state.inventory.stacks["pine_logs"]!!

    // Start Mining (Primary) AND Cooking (Passive Concurrent)
    state = GameEngine.startMining(state, baseNowMs)
    val (withCook, err) = GameEngine.startCookingBatch(state, "cook_shrimp", "pine_logs", 5, baseNowMs)
    assertNull(err)
    assertNotNull(withCook.cookingBatch)
    assertEquals(PrimaryActivityType.MINING, withCook.primaryActivity.type)
    assertEquals(5L, withCook.inventory.reservedStacks["raw_shrimp"])

    // Advance 4.5s -> at least 2 shrimp cooked while Mining also progresses
    val mid = GameEngine.advanceTick(withCook, 4_500L, baseNowMs + 4_500L, Random(7)).state
    assertTrue((mid.inventory.stacks["cooked_shrimp"] ?: 0L) >= 10L) // started with 8 + cooked >= 2
    assertTrue(mid.skills[SkillId.COOKING]!!.xp > 0.0)
    assertTrue(mid.skills[SkillId.MINING]!!.xp > 0.0)

    // Cancel remaining cooking batch and verify clean reservation release without duplication
    val cancelled = GameEngine.cancelCookingBatch(mid)
    assertNull(cancelled.cookingBatch)
    assertEquals(0L, cancelled.inventory.reservedStacks["raw_shrimp"] ?: 0L)
    assertEquals(0L, cancelled.inventory.reservedStacks["pine_logs"] ?: 0L)
    val completedPortions = mid.cookingBatch!!.completedPortions.toLong()
    assertEquals(initialShrimp - completedPortions, cancelled.inventory.stacks["raw_shrimp"] ?: 0L)
    assertEquals(initialLogs - completedPortions, cancelled.inventory.stacks["pine_logs"] ?: 0L)
  }

  @Test
  fun combat_meleeAndRanged_ammoConsumption_autoHeal_and_defeatRecovery() {
    var state = GameEngine.createNewGame(baseNowMs)
    state = state.copy(
      automation = state.automation.copy(
        preferredStyle = CombatStyle.RANGED,
        autoFight = true,
        autoRepeat = true,
        autoHeal = true,
      )
    )
    val bowRes = GameEngine.addEquipmentInstance(state, "oak_shortbow", Rarity.COMMON, Random(1))
    state = bowRes.first
    state = GameEngine.addStackItem(state, "copper_arrow", 30L)
    state = state.copy(
      skills = state.skills + (SkillId.RANGED to SkillProgress(level = 20, highestLevel = 20, xp = BalanceConfig.xpForLevel(20)))
    )
    state = GameActions.equipInstance(state, bowRes.second.instanceId, LoadoutType.RANGED).first
    state = GameActions.equipStackToRanged(state, "copper_arrow").first

    val (combatState, err) = GameEngine.startCombat(state, "hen", nowMs = baseNowMs)
    assertNull(err)

    var sim = combatState
    var t = baseNowMs
    repeat(30) {
      t += 1_000L
      sim = GameEngine.advanceTick(sim, 1_000L, t, Random(it + 10)).state
    }
    assertTrue("Ranged arrows should be consumed", (sim.inventory.stacks["copper_arrow"] ?: 0L) < 30L)
    assertTrue("Ranged combat should grant Ranged/Defense XP", sim.skills[SkillId.RANGED]!!.lifetimeXp > 0.0)
    assertTrue("Kills should be recorded", (sim.monsterKills["hen"] ?: 0L) >= 1L)

    // Test defeat handling: fight Dragon King at Lv1 with 1 HP and no food
    var defeatPrep = GameEngine.createNewGame(baseNowMs).copy(
      unlockedRegions = setOf("farm", "volcano"),
      currentHp = 1,
      inventory = InventoryState(),
    )
    val (dkStart, _) = GameEngine.startCombat(defeatPrep, "dragon_king", nowMs = baseNowMs)
    var afterDefeat = dkStart
    repeat(10) {
      afterDefeat = GameEngine.advanceTick(afterDefeat, 1_000L, baseNowMs + (it + 1) * 1000L, Random(it)).state
    }
    assertEquals(PrimaryActivityType.IDLE, afterDefeat.primaryActivity.type)
    assertTrue("Recovery timer must be triggered upon defeat", afterDefeat.recoveryUntilMs > baseNowMs)
  }

  @Test
  fun forge_protectsLockedAndEquipped_and_enchantingCapsAt10() {
    var state = GameEngine.createNewGame(baseNowMs).copy(gold = 100_000L)
    val (s1, d1) = GameEngine.addEquipmentInstance(state, "copper_sword", Rarity.COMMON, Random(1))
    val (s2, d2) = GameEngine.addEquipmentInstance(s1, "copper_sword", Rarity.COMMON, Random(2))
    val (s3, d3) = GameEngine.addEquipmentInstance(s2, "copper_sword", Rarity.COMMON, Random(3))
    state = s3

    // Lock one duplicate -> Forge must reject
    val lockedState = GameActions.toggleLockEquipment(state, d1.instanceId)
    val rejected = GameEngine.startForgeUpgrade(lockedState, listOf(d1.instanceId, d2.instanceId, d3.instanceId), baseNowMs)
    assertNotNull(rejected.second)

    // Unlocked & unequipped duplicates -> Forge succeeds
    val (forging, err) = GameEngine.startForgeUpgrade(state, listOf(d1.instanceId, d2.instanceId, d3.instanceId), baseNowMs)
    assertNull(err)
    val forged = GameEngine.advanceTick(forging, 20_000L, baseNowMs + 20_000L, Random(4)).state
    val uncommonSwords = forged.inventory.equipment.values.filter { it.itemId == "copper_sword" && it.rarity == Rarity.UNCOMMON }
    assertEquals(1, uncommonSwords.size)

    // Enchanting cap +10
    val maxedSword = uncommonSwords.first().copy(enhancementLevel = 10)
    val maxedState = forged.copy(
      inventory = forged.inventory.copy(equipment = forged.inventory.equipment + (maxedSword.instanceId to maxedSword)),
      skills = forged.skills + (SkillId.ENCHANTING to SkillProgress(level = 130, highestLevel = 130)),
    )
    val enchErr = GameEngine.startEnchanting(maxedState, maxedSword.instanceId, baseNowMs)
    assertNotNull(enchErr.second)
  }

  @Test
  fun offlineSimulator_concurrentTimeline_deduplicates_and_enforcesCap() {
    var state = GameEngine.createNewGame(baseNowMs)
    state = GameEngine.grantSkillXp(state, SkillId.WOODCUTTING, BalanceConfig.xpForLevel(5) + 5.0, baseNowMs).first
    state = GameEngine.grantSkillXp(state, SkillId.FISHING, BalanceConfig.xpForLevel(5) + 5.0, baseNowMs).first
    state = GameEngine.addStackItem(state, "raw_shrimp", 50L)
    state = GameEngine.addStackItem(state, "pine_logs", 50L)
    state = GameEngine.startMining(state, baseNowMs)
    state = GameEngine.startCookingBatch(state, "cook_shrimp", "pine_logs", 25, baseNowMs).first

    // Simulate 3 hours away
    val threeHoursLater = baseNowMs + 3L * 3_600_000L
    val afterOffline = OfflineSimulator.simulateOffline(state, threeHoursLater, Random(99))
    val report = afterOffline.pendingOfflineReport
    assertNotNull(report)
    assertFalse(report!!.cappedByLimit)
    assertTrue((report.xpGained[SkillId.MINING] ?: 0.0) > 100.0)
    assertTrue((report.xpGained[SkillId.COOKING] ?: 0.0) > 100.0)
    assertTrue(report.foodCooked.isNotEmpty())

    // Deduplication check: calling simulateOffline again at same or earlier timestamp must not duplicate
    val xpBeforeDup = afterOffline.skills[SkillId.MINING]!!.xp
    val afterDup = OfflineSimulator.simulateOffline(afterOffline, threeHoursLater, Random(99))
    assertEquals(xpBeforeDup, afterDup.skills[SkillId.MINING]!!.xp, 0.001)

    // Cap enforcement check: 20 hours away should cap at 12 hours by default
    val twentyHoursLater = threeHoursLater + 20L * 3_600_000L
    val cappedState = OfflineSimulator.simulateOffline(afterOffline.copy(pendingOfflineReport = null), twentyHoursLater, Random(77))
    assertTrue(cappedState.pendingOfflineReport!!.cappedByLimit)
    assertEquals(12L * 3_600_000L, cappedState.pendingOfflineReport!!.simulatedDurationMs)
  }

  @Test
  fun skillPrestige_resetsSkillAndGrantsPrestigePoints() {
    var state = GameEngine.createNewGame(baseNowMs)
    val lv130Xp = BalanceConfig.xpForLevel(130)
    state = state.copy(
      skills = state.skills + (SkillId.WOODCUTTING to SkillProgress(xp = lv130Xp, level = 130, highestLevel = 130, lifetimeXp = lv130Xp))
    )
    val (prestigeStarted, err) = GameEngine.startSkillPrestige(state, SkillId.WOODCUTTING, baseNowMs)
    assertNull(err)

    val completed = GameEngine.advanceTick(
      prestigeStarted,
      BalanceConfig.PRESTIGE_PROCESS_DURATION_MS + 1_000L,
      baseNowMs + BalanceConfig.PRESTIGE_PROCESS_DURATION_MS + 1_000L,
    ).state

    val wc = completed.skills[SkillId.WOODCUTTING]!!
    assertEquals(1, wc.level)
    assertEquals(1, wc.prestigeRank)
    assertEquals(130, wc.highestLevel)
    assertTrue(completed.prestigePoints > 0L)
  }

  @Test
  fun rewardedAdModule_offlineFirstGrants_preventDuplicateOfflineDouble_and_enforceCap() {
    val adMgr = OfflineFirstRewardedAdManager(context = null)
    var state = GameEngine.createNewGame(baseNowMs).copy(
      currentHp = 0,
      recoveryUntilMs = baseNowMs + 15_000L,
      pendingOfflineReport = OfflineReport(
        awayDurationMs = 60_000L,
        simulatedDurationMs = 60_000L,
        cappedByLimit = false,
        xpGained = mapOf(SkillId.MINING to 200.0),
        goldEarned = 500L,
      ),
    )

    assertEquals("ca-app-pub-7863837204146938~1565024104", adMgr.config.appId)
    assertEquals("ca-app-pub-7863837204146938/7161244958", adMgr.config.unitId)
    assertEquals("ca-app-pub-7863837204146938/7161244958", state.adState.adUnitId)
    assertEquals(
      "ca-app-pub-7863837204146938/7161244958",
      adMgr.resolveAdUnitId(state.adState.copy(adUnitId = "obsidian-crown/legacy")),
    )
    assertEquals(RewardedAdAvailability.OFFLINE_CACHED_HERALD, adMgr.checkAvailability(state.adState, baseNowMs))

    assertFalse(adMgr.hasLoadedAd())
    assertFalse(adMgr.isNetworkAvailable())

    val maxHp = CombatCalculator.computeDerivedStats(state, LoadoutType.MELEE, baseNowMs).maxHp
    // 1. Extra Life Revive
    val reviveRes = adMgr.applyReward(state, AdRewardType.EXTRA_LIFE_REVIVE, maxHp, baseNowMs)
    assertTrue(reviveRes.granted)
    assertEquals(0L, reviveRes.updatedState.recoveryUntilMs)
    assertTrue(reviveRes.updatedState.currentHp >= maxHp / 2)

    // 2. Gathering Boost
    val boostRes = adMgr.applyReward(reviveRes.updatedState, AdRewardType.GATHERING_RESOURCE_BOOST, maxHp, baseNowMs)
    assertTrue(boostRes.granted)
    assertTrue(boostRes.updatedState.adState.gatheringBoostExpiresAtMs > baseNowMs)

    // 3. Double Offline Report & prevent duplicate double
    val doubleRes1 = adMgr.applyReward(boostRes.updatedState, AdRewardType.DOUBLE_OFFLINE_CLAIM, maxHp, baseNowMs)
    assertTrue(doubleRes1.granted)
    assertEquals(600L, doubleRes1.updatedState.gold) // 100 initial + 500 bonus
    val doubleRes2 = adMgr.applyReward(doubleRes1.updatedState, AdRewardType.DOUBLE_OFFLINE_CLAIM, maxHp, baseNowMs)
    assertFalse(doubleRes2.granted)

    // 4. Daily Cap enforcement
    var capped = doubleRes1.updatedState.copy(
      adState = doubleRes1.updatedState.adState.copy(
        dailyAdsWatched = adMgr.config.dailyCap,
        lastAdDayIndex = baseNowMs / (24L * 60L * 60L * 1000L),
      )
    )
    assertEquals(RewardedAdAvailability.DAILY_LIMIT_REACHED, adMgr.checkAvailability(capped.adState, baseNowMs))
    assertFalse(adMgr.applyReward(capped, AdRewardType.COMBAT_LUCK_TONIC, maxHp, baseNowMs).granted)
  }

  @Test
  fun advanceTick_preservesUnchangedBuffsAndMetrics_andPurgesExpiredOnBoundary() {
    val activePotion = ActivePotionState(
      potionId = "pot_attack_1",
      effectType = PotionEffectType.ATTACK,
      strengthPct = 10.0,
      expiresAtMs = baseNowMs + 30_000L,
    )
    val expiredPotion = ActivePotionState(
      potionId = "pot_strength_1",
      effectType = PotionEffectType.STRENGTH,
      strengthPct = 10.0,
      expiresAtMs = baseNowMs + 5_000L,
    )
    val activeBlessing = ActiveBlessingState(blessingId = "bless_valor", expiresAtMs = baseNowMs + 30_000L)
    val expiredBlessing = ActiveBlessingState(blessingId = "bless_fortune", expiresAtMs = baseNowMs + 5_000L)

    val initial = GameEngine.createNewGame(baseNowMs).copy(
      totalPlaytimeMs = 59_000L,
      metrics = mapOf("playtime_minutes" to 0L),
      activePotions = listOf(activePotion, expiredPotion),
      activeBlessings = listOf(activeBlessing, expiredBlessing),
    )

    // Sub-second tick before expiry or minute rollover preserves exact list/map references
    val tick1 = GameEngine.advanceTick(initial, 250L, baseNowMs + 250L).state
    assertSame(initial.metrics, tick1.metrics)
    assertSame(initial.activePotions, tick1.activePotions)
    assertSame(initial.activeBlessings, tick1.activeBlessings)

    // Tick crossing both minute rollover (59s -> 64s) and buff expiry (5s)
    val tick2 = GameEngine.advanceTick(initial, 5_500L, baseNowMs + 5_500L).state
    assertEquals(1L, tick2.metrics["playtime_minutes"])
    assertEquals(listOf(activePotion), tick2.activePotions)
    assertEquals(listOf(activeBlessing), tick2.activeBlessings)
  }

  @Test
  fun calculateBestGear_and_autoEquipBestGear_pickHighestScoreByStatsAndRarity() {
    var state = GameEngine.createNewGame(baseNowMs)
    state = state.copy(
      skills = state.skills +
        (SkillId.ATTACK to SkillProgress(level = 40, highestLevel = 40, xp = BalanceConfig.xpForLevel(40))) +
        (SkillId.DEFENSE to SkillProgress(level = 40, highestLevel = 40, xp = BalanceConfig.xpForLevel(40))) +
        (SkillId.RANGED to SkillProgress(level = 40, highestLevel = 40, xp = BalanceConfig.xpForLevel(40))) +
        (SkillId.MINING to SkillProgress(level = 40, highestLevel = 40, xp = BalanceConfig.xpForLevel(40))),
    )

    // Common Copper Sword vs Legendary Copper Sword vs Common Steel Sword vs Reserved Mythic Steel Sword
    val (s1, commonCopperSword) = GameEngine.addEquipmentInstance(state, "copper_sword", Rarity.COMMON, Random(1))
    val (s2, legendaryCopperSword) = GameEngine.addEquipmentInstance(s1, "copper_sword", Rarity.LEGENDARY, Random(2))
    val (s3, commonSteelSword) = GameEngine.addEquipmentInstance(s2, "steel_sword", Rarity.COMMON, Random(3))
    val (s4, reservedMythicSword) = GameEngine.addEquipmentInstance(s3, "steel_sword", Rarity.MYTHIC, Random(4))
    val (s5, platinumSwordLockedByLevel) = GameEngine.addEquipmentInstance(s4, "platinum_alloy_sword", Rarity.UNIQUE, Random(5))
    val (s6, steelShield) = GameEngine.addEquipmentInstance(s5, "steel_shield", Rarity.RARE, Random(6))
    val (s7, ironPickaxe) = GameEngine.addEquipmentInstance(s6, "iron_pickaxe", Rarity.EPIC, Random(7))
    val (s8, steelPickaxe) = GameEngine.addEquipmentInstance(s7, "steel_pickaxe", Rarity.COMMON, Random(8))
    val (s9, pineShortbow) = GameEngine.addEquipmentInstance(s8, "pine_shortbow", Rarity.RARE, Random(9))
    state = GameEngine.addStackItem(s9, "copper_arrow", 50L)
    state = GameEngine.addStackItem(state, "steel_arrow", 50L)
    state = state.copy(
      inventory = state.inventory.copy(reservedEquipmentIds = setOf(reservedMythicSword.instanceId))
    )

    val bestMelee = GameActions.calculateBestGear(state, LoadoutType.MELEE)
    // Legendary Copper Sword + Rare Steel Shield should beat Common Steel Sword, ignore Forge-reserved Mythic & Lv120 Unique Platinum
    assertEquals(legendaryCopperSword.instanceId, bestMelee[EquipmentSlot.MAIN_HAND])
    assertEquals(steelShield.instanceId, bestMelee[EquipmentSlot.OFF_HAND])
    assertNotEquals(platinumSwordLockedByLevel.instanceId, bestMelee[EquipmentSlot.MAIN_HAND])
    assertNotEquals(reservedMythicSword.instanceId, bestMelee[EquipmentSlot.MAIN_HAND])
    assertNotEquals(commonSteelSword.instanceId, bestMelee[EquipmentSlot.MAIN_HAND])
    assertNotEquals(commonCopperSword.instanceId, bestMelee[EquipmentSlot.MAIN_HAND])

    // Auto-equip all loadouts
    val (equippedState, msg) = GameActions.autoEquipBestGear(state)
    assertTrue(msg.contains("Auto-equipped"))
    assertEquals(legendaryCopperSword.instanceId, equippedState.loadouts[LoadoutType.MELEE]?.get(EquipmentSlot.MAIN_HAND))
    assertEquals(steelShield.instanceId, equippedState.loadouts[LoadoutType.MELEE]?.get(EquipmentSlot.OFF_HAND))
    assertEquals(pineShortbow.instanceId, equippedState.loadouts[LoadoutType.RANGED]?.get(EquipmentSlot.MAIN_HAND))
    assertEquals("steel_arrow", equippedState.loadouts[LoadoutType.RANGED]?.get(EquipmentSlot.AMMUNITION))
    // Epic Iron Pickaxe vs Common Steel Pickaxe: verify calculateBestGear picks whichever scored higher
    val expectedSkillingTool = if (
      GameActions.calculateGearScore(com.example.game.data.ItemCatalog.get("iron_pickaxe")!!, Rarity.EPIC, 0, LoadoutType.SKILLING) >=
      GameActions.calculateGearScore(com.example.game.data.ItemCatalog.get("steel_pickaxe")!!, Rarity.COMMON, 0, LoadoutType.SKILLING)
    ) ironPickaxe.instanceId else steelPickaxe.instanceId
    assertEquals(expectedSkillingTool, equippedState.loadouts[LoadoutType.SKILLING]?.get(EquipmentSlot.MAIN_HAND))

    // Running again when already optimal reports no changes
    val (secondPass, secondMsg) = GameActions.autoEquipBestGear(equippedState)
    assertEquals(equippedState, secondPass)
    assertEquals("Best eligible gear is already equipped.", secondMsg)
  }

  @Test
  fun rarityVisuals_coversAll21Tiers_withUniquePalettesAndProgressiveStyling() {
    assertEquals(21, Rarity.entries.size)
    val seenPairs = mutableSetOf<Pair<Long, Long>>()
    Rarity.entries.forEach { rarity ->
      val spec = com.example.game.ui.components.RarityVisuals.forRarity(rarity)
      assertEquals(rarity, spec.rarity)
      assertTrue(seenPairs.add(spec.primaryColor.value.toLong() to spec.secondaryColor.value.toLong()))
      if (rarity.tier >= 15) {
        assertNotNull("High tier ${rarity.displayName} should include tertiary gradient stop", spec.tertiaryColor)
      }
      if (rarity.tier >= 11) {
        assertTrue(spec.hasShimmerAccent)
      }
    }
    assertTrue(
      com.example.game.ui.components.RarityVisuals.forRarity(Rarity.UNIQUE).borderWidth >
        com.example.game.ui.components.RarityVisuals.forRarity(Rarity.COMMON).borderWidth
    )
  }
}
