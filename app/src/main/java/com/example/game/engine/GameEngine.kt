package com.example.game.engine

import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.RecipeCatalog
import com.example.game.data.WorldCatalog
import com.example.game.model.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.random.Random

data class StepTickResult(
  val state: GameState,
  val events: List<String> = emptyList(),
)

object GameEngine {

  fun createNewGame(nowMs: Long): GameState {
    // Give starter copper sword & raw shrimp? Wait: let player earn everything cleanly,
    // starting with 100 Gold and 1 Copper Pickaxe + 1 Copper Wood Axe?
    // Actually, starting with basic Copper Pickaxe, Copper Wood Axe, Copper Fishing Rod, and Copper Sword
    // or starting bare-handed and crafting/earning works! Let's give 100 Gold & basic starter Copper Dagger + 5 Cooked Shrimp
    // so Combat is playable immediately while all tools/tiers are earned & upgradable!
    val starterDagger = EquipmentInstance("inst_starter_dagger", "copper_dagger", Rarity.COMMON)
    val starterPick = EquipmentInstance("inst_starter_pick", "copper_pickaxe", Rarity.COMMON)
    val starterAxe = EquipmentInstance("inst_starter_axe", "copper_wood_axe", Rarity.COMMON)
    val starterRod = EquipmentInstance("inst_starter_rod", "copper_fishing_rod", Rarity.COMMON)
    val inv = InventoryState(
      stacks = mapOf("cooked_shrimp" to 8L, "pine_logs" to 5L),
      equipment = mapOf(
        starterDagger.instanceId to starterDagger,
        starterPick.instanceId to starterPick,
        starterAxe.instanceId to starterAxe,
        starterRod.instanceId to starterRod,
      ),
    )
    val loadouts = mapOf(
      LoadoutType.MELEE to mapOf(EquipmentSlot.MAIN_HAND to starterDagger.instanceId),
      LoadoutType.RANGED to emptyMap(),
      LoadoutType.SKILLING to mapOf(EquipmentSlot.MAIN_HAND to starterPick.instanceId),
    )
    return GameState(
      createdAtMs = nowMs,
      lastActiveTimestampMs = nowMs,
      lastProcessedOfflineMs = nowMs,
      gold = 100L,
      inventory = inv,
      loadouts = loadouts,
      discoveredItemIds = setOf("copper_dagger", "copper_pickaxe", "copper_wood_axe", "copper_fishing_rod", "cooked_shrimp", "pine_logs"),
      discoveredRarities = setOf(Rarity.COMMON),
      combatLog = listOf("Welcome to Obsidian Crown. Gather resources, forge gear, and conquer the realm."),
    )
  }

  // --- INVENTORY & RESERVATION HELPERS ---

  fun availableStack(state: GameState, itemId: String): Long {
    val total = state.inventory.stacks[itemId] ?: 0L
    val reserved = state.inventory.reservedStacks[itemId] ?: 0L
    return (total - reserved).coerceAtLeast(0L)
  }

  fun isEquipmentEquipped(state: GameState, instanceId: String): Boolean {
    return state.loadouts.values.any { slotMap -> slotMap.values.contains(instanceId) }
  }

  fun addStackItem(state: GameState, itemId: String, qty: Long): GameState {
    if (qty <= 0L) return state
    val cur = state.inventory.stacks[itemId] ?: 0L
    val nextStacks = state.inventory.stacks.toMutableMap().apply { put(itemId, cur + qty) }
    return state.copy(
      inventory = state.inventory.copy(stacks = nextStacks),
      discoveredItemIds = state.discoveredItemIds + itemId,
    )
  }

  fun consumeStackItem(state: GameState, itemId: String, qty: Long, allowReserved: Boolean = false): GameState? {
    if (qty <= 0L) return state
    val total = state.inventory.stacks[itemId] ?: 0L
    val reserved = state.inventory.reservedStacks[itemId] ?: 0L
    val available = if (allowReserved) total else (total - reserved)
    if (available < qty) return null
    val nextTotal = (total - qty).coerceAtLeast(0L)
    val nextStacks = state.inventory.stacks.toMutableMap().apply {
      if (nextTotal == 0L) remove(itemId) else put(itemId, nextTotal)
    }
    val nextReserved = state.inventory.reservedStacks.toMutableMap()
    if (allowReserved && reserved > 0L) {
      val remRes = (reserved - qty).coerceAtLeast(0L)
      if (remRes == 0L) nextReserved.remove(itemId) else nextReserved[itemId] = remRes
    }
    return state.copy(inventory = state.inventory.copy(stacks = nextStacks, reservedStacks = nextReserved))
  }

  fun addEquipmentInstance(
    state: GameState,
    itemId: String,
    rarity: Rarity,
    random: Random = Random,
  ): Pair<GameState, EquipmentInstance> {
    val uid = "eq_${System.nanoTime()}_${random.nextInt(10000, 99999)}"
    val inst = EquipmentInstance(instanceId = uid, itemId = itemId, rarity = rarity)
    val nextEq = state.inventory.equipment.toMutableMap().apply { put(uid, inst) }
    var next = state.copy(
      inventory = state.inventory.copy(equipment = nextEq),
      discoveredItemIds = state.discoveredItemIds + itemId,
      discoveredRarities = state.discoveredRarities + rarity,
    )
    if (rarity.tier >= Rarity.RARE.tier) {
      next = incrementMetric(next, "discovered_rare_plus", 1L)
    }
    return next to inst
  }

  fun incrementMetric(state: GameState, key: String, delta: Long): GameState {
    if (delta == 0L) return state
    val cur = state.metrics[key] ?: 0L
    val nextMetrics = state.metrics.toMutableMap().apply { put(key, cur + delta) }
    return state.copy(metrics = nextMetrics)
  }

  // --- SKILL XP & UNLOCKS ---

  fun grantSkillXp(state: GameState, skill: SkillId, rawXp: Double, nowMs: Long): Pair<GameState, Int> {
    if (rawXp <= 0.0) return state to 0
    val sp = state.skills[skill] ?: SkillProgress()
    if (sp.level >= BalanceConfig.MAX_SKILL_LEVEL) {
      val updated = sp.copy(lifetimeXp = sp.lifetimeXp + rawXp)
      return state.copy(skills = state.skills + (skill to updated)) to 0
    }
    val stats = CombatCalculator.computeDerivedStats(state, LoadoutType.MELEE, nowMs)
    val prestigeXpBonus = BalanceConfig.prestigeSkillXpBonusPct(sp.prestigeRank)
    val totalMult = 1.0 + (stats.xpBonusPct + prestigeXpBonus) / 100.0
    val finalXp = rawXp * totalMult

    val newXp = sp.xp + finalXp
    val newLevel = BalanceConfig.levelForXp(newXp, sp.prestigeRank).coerceAtMost(BalanceConfig.MAX_SKILL_LEVEL)
    val gainedLevels = (newLevel - sp.level).coerceAtLeast(0)
    val updated = sp.copy(
      xp = newXp,
      level = newLevel,
      highestLevel = maxOf(sp.highestLevel, newLevel),
      lifetimeXp = sp.lifetimeXp + finalXp,
    )
    var next = state.copy(
      skills = state.skills + (skill to updated),
      sessionStats = state.sessionStats.copy(xpEarned = state.sessionStats.xpEarned + finalXp),
    )
    // Check Cooking unlock (Woodcutting >= 5 AND Fishing >= 5)
    if (!next.cookingUnlocked) {
      val wc = next.skills[SkillId.WOODCUTTING]?.level ?: 1
      val fish = next.skills[SkillId.FISHING]?.level ?: 1
      if (wc >= BalanceConfig.COOKING_UNLOCK_WC_LEVEL && fish >= BalanceConfig.COOKING_UNLOCK_FISH_LEVEL) {
        next = next.copy(
          cookingUnlocked = true,
          combatLog = (listOf("Cooking Station unlocked! (Woodcutting 5 & Fishing 5 reached)") + next.combatLog).take(40),
        )
      }
    }
    return next to gainedLevels
  }

  // --- MINING & FISHING PROBABILITIES ---

  fun miningExtractionChance(state: GameState, entry: MiningMineralEntry, nowMs: Long): Double {
    val miningLvl = state.skills[SkillId.MINING]?.level ?: 1
    val prestige = state.skills[SkillId.MINING]?.prestigeRank ?: 0
    val masteryLvl = BalanceConfig.masteryLevelFromXp(state.activityMasteryXp["mining"] ?: 0.0)
    val skillingStats = CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
    val tool = equippedTool(state, ToolKind.PICKAXE)
    val toolSuccess = tool?.let { inst ->
      ItemCatalog.get(inst.itemId)?.baseStats?.gatheringSuccessPct?.times(inst.rarity.percentBonusScale)
    } ?: 0.0
    val potionBonus = activePotionBonus(state, PotionEffectType.MINING, nowMs)
    val petBonus = if (state.activePetId == "pet_mole") 6.0 else 0.0
    val extra = if (entry.isRare) {
      skillingStats.rareFindBonusPct * 0.25 + petBonus * 0.25
    } else {
      potionBonus + petBonus + (skillingStats.gatheringSpeedBonusPct * 0.1)
    }
    return BalanceConfig.gatheringSuccessChancePct(
      baseChancePct = entry.baseChancePct,
      currentLevel = miningLvl,
      requiredLevel = entry.requiredLevel,
      equipmentBonusPct = toolSuccess,
      prestigeRank = prestige,
      masteryLevel = masteryLvl,
      extraModifiersPct = extra,
      isRare = entry.isRare,
    )
  }

  fun fishingCatchChance(state: GameState, entry: FishingSpeciesEntry, nowMs: Long): Double {
    val fishLvl = state.skills[SkillId.FISHING]?.level ?: 1
    val prestige = state.skills[SkillId.FISHING]?.prestigeRank ?: 0
    val masteryLvl = BalanceConfig.masteryLevelFromXp(state.activityMasteryXp["fishing"] ?: 0.0)
    val skillingStats = CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
    val tool = equippedTool(state, ToolKind.FISHING_ROD)
    val toolSuccess = tool?.let { inst ->
      ItemCatalog.get(inst.itemId)?.baseStats?.gatheringSuccessPct?.times(inst.rarity.percentBonusScale)
    } ?: 0.0
    val potionBonus = activePotionBonus(state, PotionEffectType.FISHING, nowMs)
    val weatherBonus = if (CombatCalculator.getWeather(nowMs) == WeatherType.RAIN) 15.0 else 0.0
    val baitBonus = if (state.settings.useBaitInFishing && availableStack(state, "bait") > 0L) 10.0 else 0.0
    val petBonus = if (state.activePetId == "pet_otter") 6.0 else 0.0
    val extra = if (entry.isRare) {
      skillingStats.rareFindBonusPct * 0.25 + petBonus * 0.25
    } else {
      potionBonus + weatherBonus + baitBonus + petBonus
    }
    return BalanceConfig.gatheringSuccessChancePct(
      baseChancePct = entry.baseChancePct,
      currentLevel = fishLvl,
      requiredLevel = entry.requiredLevel,
      equipmentBonusPct = toolSuccess,
      prestigeRank = prestige,
      masteryLevel = masteryLvl,
      extraModifiersPct = extra,
      isRare = entry.isRare,
    )
  }

  fun equippedTool(state: GameState, kind: ToolKind): EquipmentInstance? {
    val id = state.loadouts[LoadoutType.SKILLING]?.get(EquipmentSlot.MAIN_HAND) ?: return null
    val inst = state.inventory.equipment[id] ?: return null
    val def = ItemCatalog.get(inst.itemId) ?: return null
    return if (def.toolKind == kind) inst else null
  }

  private fun activePotionBonus(state: GameState, type: PotionEffectType, nowMs: Long): Double {
    return state.activePotions.filter { it.effectType == type && it.expiresAtMs > nowMs }
      .maxOfOrNull { it.strengthPct } ?: 0.0
  }

  // --- START / STOP ACTIVITIES ---

  fun startMining(state: GameState, nowMs: Long): GameState {
    val stats = CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
    val toolSpeed = equippedTool(state, ToolKind.PICKAXE)?.let {
      (ItemCatalog.get(it.itemId)?.baseStats?.gatheringSpeedPct ?: 0.0) * it.rarity.percentBonusScale
    } ?: 0.0
    val effDur = BalanceConfig.effectiveDurationMs(
      BalanceConfig.miningBaseIntervalMs(),
      stats.gatheringSpeedBonusPct + toolSpeed + activePotionBonus(state, PotionEffectType.MINING, nowMs),
    )
    return state.copy(
      primaryActivity = ActivePrimaryActivity(
        type = PrimaryActivityType.MINING,
        targetId = "shared_vein",
        targetName = "Shared Mining Vein",
        startedAtMs = nowMs,
        baseDurationMs = BalanceConfig.miningBaseIntervalMs(),
        effectiveDurationMs = effDur,
        batchRemaining = -1,
      ),
      sessionStats = SessionStats(startedAtMs = nowMs),
    )
  }

  fun startFishing(state: GameState, nowMs: Long): GameState {
    val stats = CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
    val toolSpeed = equippedTool(state, ToolKind.FISHING_ROD)?.let {
      (ItemCatalog.get(it.itemId)?.baseStats?.gatheringSpeedPct ?: 0.0) * it.rarity.percentBonusScale
    } ?: 0.0
    val effDur = BalanceConfig.effectiveDurationMs(
      BalanceConfig.fishingBaseIntervalMs(),
      stats.gatheringSpeedBonusPct + toolSpeed + activePotionBonus(state, PotionEffectType.FISHING, nowMs),
    )
    return state.copy(
      primaryActivity = ActivePrimaryActivity(
        type = PrimaryActivityType.FISHING,
        targetId = "shared_spot",
        targetName = "Shared Fishing Spot",
        startedAtMs = nowMs,
        baseDurationMs = BalanceConfig.fishingBaseIntervalMs(),
        effectiveDurationMs = effDur,
        batchRemaining = -1,
      ),
      sessionStats = SessionStats(startedAtMs = nowMs),
    )
  }

  fun startWoodcutting(state: GameState, treeId: String, nowMs: Long): GameState {
    val tree = RecipeCatalog.trees.find { it.id == treeId } ?: return state
    val wcLvl = state.skills[SkillId.WOODCUTTING]?.level ?: 1
    if (wcLvl < tree.requiredLevel) return state
    val stats = CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
    val toolSpeed = equippedTool(state, ToolKind.AXE)?.let {
      (ItemCatalog.get(it.itemId)?.baseStats?.gatheringSpeedPct ?: 0.0) * it.rarity.percentBonusScale
    } ?: 0.0
    val effDur = BalanceConfig.effectiveDurationMs(
      tree.baseDurationMs,
      stats.gatheringSpeedBonusPct + toolSpeed + activePotionBonus(state, PotionEffectType.WOODCUTTING, nowMs),
    )
    return state.copy(
      primaryActivity = ActivePrimaryActivity(
        type = PrimaryActivityType.WOODCUTTING,
        targetId = tree.id,
        targetName = "${tree.name} Tree",
        startedAtMs = nowMs,
        baseDurationMs = tree.baseDurationMs,
        effectiveDurationMs = effDur,
        batchRemaining = -1,
      ),
      sessionStats = SessionStats(startedAtMs = nowMs),
    )
  }

  fun startProductionBatch(state: GameState, recipeId: String, quantity: Int, nowMs: Long): Pair<GameState, String?> {
    if (quantity <= 0) return state to "Quantity must be positive."
    val recipe = (RecipeCatalog.smithingRecipes + RecipeCatalog.craftingRecipes + RecipeCatalog.alchemyRecipes)
      .find { it.id == recipeId } ?: return state to "Recipe not found."
    val skillLvl = state.skills[recipe.skill]?.level ?: 1
    if (skillLvl < recipe.requiredLevel) return state to "Requires ${recipe.skill.displayName} level ${recipe.requiredLevel}."

    // Verify at least 1 unit of materials available
    for ((matId, needed) in recipe.inputs) {
      if (availableStack(state, matId) < needed.toLong()) {
        val name = ItemCatalog.get(matId)?.name ?: matId
        return state to "Insufficient $name."
      }
    }
    val maxCraftable = recipe.inputs.minOf { (matId, needed) -> (availableStack(state, matId) / needed).toInt() }
    val actualQty = quantity.coerceAtMost(maxCraftable).coerceAtLeast(1)

    val actType = when (recipe.skill) {
      SkillId.SMITHING -> PrimaryActivityType.SMITHING
      SkillId.CRAFTING -> PrimaryActivityType.CRAFTING
      SkillId.ALCHEMY -> PrimaryActivityType.ALCHEMY
      else -> return state to "Unsupported production skill."
    }
    val stats = CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
    val potType = when (recipe.skill) {
      SkillId.SMITHING -> PotionEffectType.SMITHING
      SkillId.CRAFTING -> PotionEffectType.CRAFTING
      else -> null
    }
    val potBonus = potType?.let { activePotionBonus(state, it, nowMs) } ?: 0.0
    val effDur = BalanceConfig.effectiveDurationMs(recipe.baseDurationMs, stats.productionSpeedBonusPct + potBonus)

    return state.copy(
      primaryActivity = ActivePrimaryActivity(
        type = actType,
        targetId = recipe.id,
        targetName = recipe.name,
        startedAtMs = nowMs,
        baseDurationMs = recipe.baseDurationMs,
        effectiveDurationMs = effDur,
        batchRemaining = actualQty,
        batchTotal = actualQty,
      ),
      sessionStats = SessionStats(startedAtMs = nowMs),
    ) to null
  }

  fun startThieving(state: GameState, targetId: String, nowMs: Long): Pair<GameState, String?> {
    val target = RecipeCatalog.thievingTargets.find { it.id == targetId } ?: return state to "Target not found."
    val lvl = state.skills[SkillId.THIEVING]?.level ?: 1
    if (lvl < target.requiredLevel) return state to "Requires Thieving level ${target.requiredLevel}."
    val effDur = BalanceConfig.effectiveDurationMs(target.baseDurationMs, 0.0)
    return state.copy(
      primaryActivity = ActivePrimaryActivity(
        type = PrimaryActivityType.THIEVING,
        targetId = target.id,
        targetName = target.name,
        startedAtMs = nowMs,
        baseDurationMs = target.baseDurationMs,
        effectiveDurationMs = effDur,
        batchRemaining = -1,
      ),
      sessionStats = SessionStats(startedAtMs = nowMs),
    ) to null
  }

  fun startPrayerOffering(state: GameState, boneItemId: String, quantity: Int, nowMs: Long): Pair<GameState, String?> {
    val def = ItemCatalog.get(boneItemId) ?: return state to "Item not found."
    if (def.prayerXpValue <= 0.0) return state to "Not a valid offering."
    val avail = availableStack(state, boneItemId).toInt()
    if (avail <= 0) return state to "No ${def.name} available."
    val actual = quantity.coerceIn(1, avail)
    val baseDur = 2200L
    return state.copy(
      primaryActivity = ActivePrimaryActivity(
        type = PrimaryActivityType.PRAYER,
        targetId = boneItemId,
        targetName = "Offer ${def.name}",
        startedAtMs = nowMs,
        baseDurationMs = baseDur,
        effectiveDurationMs = baseDur,
        batchRemaining = actual,
        batchTotal = actual,
      ),
      sessionStats = SessionStats(startedAtMs = nowMs),
    ) to null
  }

  fun startEnchanting(state: GameState, instanceId: String, nowMs: Long): Pair<GameState, String?> {
    val inst = state.inventory.equipment[instanceId] ?: return state to "Item not found."
    if (inst.enhancementLevel >= BalanceConfig.MAX_ENHANCEMENT_LEVEL) {
      return state to "Already at maximum enhancement (+${BalanceConfig.MAX_ENHANCEMENT_LEVEL})."
    }
    val reqLevel = inst.enhancementLevel * 10 + 1
    val enchLvl = state.skills[SkillId.ENCHANTING]?.level ?: 1
    if (enchLvl < reqLevel) return state to "Requires Enchanting level $reqLevel."
    val shardCost = inst.enhancementLevel + 1
    val goldCost = (inst.enhancementLevel + 1) * 150L
    if (availableStack(state, "crystal_shard") < shardCost) return state to "Requires $shardCost Crystal Shards."
    if (state.gold < goldCost) return state to "Requires $goldCost Gold."
    val def = ItemCatalog.get(inst.itemId) ?: return state to "Item invalid."
    val baseDur = 4000L + inst.enhancementLevel * 1000L
    return state.copy(
      primaryActivity = ActivePrimaryActivity(
        type = PrimaryActivityType.ENCHANTING,
        targetId = inst.itemId,
        targetName = "Enhance ${def.name} (+${inst.enhancementLevel + 1})",
        startedAtMs = nowMs,
        baseDurationMs = baseDur,
        effectiveDurationMs = baseDur,
        batchRemaining = 1,
        batchTotal = 1,
        targetInstanceIds = listOf(instanceId),
      ),
    ) to null
  }

  fun startForgeUpgrade(state: GameState, instanceIds: List<String>, nowMs: Long): Pair<GameState, String?> {
    if (instanceIds.isEmpty()) return state to "Select duplicate items to forge."
    val first = state.inventory.equipment[instanceIds.first()] ?: return state to "Item missing."
    val nextRarity = first.rarity.nextTier() ?: return state to "Already at Unique rarity."
    val reqDupes = first.rarity.forgeDuplicatesRequired
    if (instanceIds.size != reqDupes) return state to "Requires exactly $reqDupes duplicates."
    val uniqueIds = instanceIds.toSet()
    if (uniqueIds.size != reqDupes) return state to "Duplicate selection error."
    val instances = instanceIds.mapNotNull { state.inventory.equipment[it] }
    if (instances.size != reqDupes || instances.any {
        it.itemId != first.itemId || it.rarity != first.rarity || it.locked || isEquipmentEquipped(state, it.instanceId)
      }) {
      return state to "All items must be unlocked, unequipped, and identical in type and rarity."
    }
    val def = ItemCatalog.get(first.itemId) ?: return state to "Invalid item."
    val goldCost = (def.sellValue * first.rarity.forgeGoldCostMultiplier * 2.0).toLong().coerceAtLeast(100L)
    if (state.gold < goldCost) return state to "Requires ${BalanceConfig.formatNumber(goldCost)} Gold."

    // Reserve items and gold up front; if cancelled, refund!
    val nextReservedEq = state.inventory.reservedEquipmentIds + uniqueIds
    val durMs = first.rarity.forgeDurationSec * 1000L
    return state.copy(
      gold = state.gold - goldCost,
      inventory = state.inventory.copy(reservedEquipmentIds = nextReservedEq),
      primaryActivity = ActivePrimaryActivity(
        type = PrimaryActivityType.FORGING,
        targetId = first.itemId,
        targetName = "Forge ${nextRarity.displayName} ${def.name}",
        startedAtMs = nowMs,
        baseDurationMs = durMs,
        effectiveDurationMs = durMs,
        batchRemaining = 1,
        batchTotal = 1,
        targetInstanceIds = instanceIds,
        extraParam = goldCost.toString(),
      ),
    ) to null
  }

  fun startSkillPrestige(state: GameState, skill: SkillId, nowMs: Long): Pair<GameState, String?> {
    val sp = state.skills[skill] ?: return state to "Skill not found."
    if (sp.level < BalanceConfig.MAX_SKILL_LEVEL) {
      return state to "${skill.displayName} must reach level ${BalanceConfig.MAX_SKILL_LEVEL} before Prestige."
    }
    val durMs = BalanceConfig.PRESTIGE_PROCESS_DURATION_MS
    return state.copy(
      primaryActivity = ActivePrimaryActivity(
        type = PrimaryActivityType.PRESTIGE,
        targetId = skill.name,
        targetName = "Prestige ${skill.displayName}",
        startedAtMs = nowMs,
        baseDurationMs = durMs,
        effectiveDurationMs = durMs,
        batchRemaining = 1,
        batchTotal = 1,
      ),
    ) to null
  }

  fun stopPrimaryActivity(state: GameState): GameState {
    val act = state.primaryActivity
    var next = state
    if (act.type == PrimaryActivityType.FORGING && act.targetInstanceIds.isNotEmpty()) {
      // Refund reserved forge equipment & gold on cancellation
      val refundGold = act.extraParam.toLongOrNull() ?: 0L
      next = next.copy(
        gold = next.gold + refundGold,
        inventory = next.inventory.copy(
          reservedEquipmentIds = next.inventory.reservedEquipmentIds - act.targetInstanceIds.toSet()
        ),
      )
    }
    return next.copy(primaryActivity = ActivePrimaryActivity())
  }

  // --- PASSIVE COOKING BATCH (CONCURRENT & RESERVATION-SAFE) ---

  fun maxCookableQuantity(state: GameState, recipeId: String, fuelLogId: String): Int {
    val recipe = RecipeCatalog.cookingRecipes.find { it.id == recipeId } ?: return 0
    val logDef = ItemCatalog.get(fuelLogId) ?: return 0
    if (logDef.fuelUnits <= 0) return 0
    val availFood = availableStack(state, recipe.rawFoodId).toInt()
    val availLogs = availableStack(state, fuelLogId)
    val totalFuelUnits = availLogs * logDef.fuelUnits
    val maxByFuel = (totalFuelUnits / recipe.fuelUnits).toInt()
    return minOf(availFood, maxByFuel)
  }

  fun startCookingBatch(
    state: GameState,
    recipeId: String,
    fuelLogId: String,
    quantity: Int,
    nowMs: Long,
  ): Pair<GameState, String?> {
    if (!state.cookingUnlocked) {
      return state to "Unlock Cooking at Woodcutting 5 and Fishing 5."
    }
    if (state.cookingBatch != null) {
      return state to "Cancel or finish the active Cooking batch first."
    }
    if (quantity <= 0) return state to "Quantity must be at least 1."
    val recipe = RecipeCatalog.cookingRecipes.find { it.id == recipeId } ?: return state to "Recipe not found."
    val cookLvl = state.skills[SkillId.COOKING]?.level ?: 1
    if (cookLvl < recipe.requiredLevel) return state to "Requires Cooking level ${recipe.requiredLevel}."
    val logDef = ItemCatalog.get(fuelLogId) ?: return state to "Select valid wood logs for fuel."
    if (logDef.fuelUnits <= 0) return state to "Invalid fuel log."

    val availFood = availableStack(state, recipe.rawFoodId).toInt()
    if (availFood < quantity) return state to "Need $quantity ${ItemCatalog.get(recipe.rawFoodId)?.name ?: "raw food"}."

    val totalFuelNeeded = quantity * recipe.fuelUnits
    val logsNeeded = ceil(totalFuelNeeded.toDouble() / logDef.fuelUnits).toInt()
    val availLogs = availableStack(state, fuelLogId).toInt()
    if (availLogs < logsNeeded) return state to "Need $logsNeeded ${logDef.name} for fuel."

    // Reserve materials up front so nothing else can consume/sell them
    val nextReserved = state.inventory.reservedStacks.toMutableMap().apply {
      put(recipe.rawFoodId, (get(recipe.rawFoodId) ?: 0L) + quantity)
      put(fuelLogId, (get(fuelLogId) ?: 0L) + logsNeeded)
    }

    val speedBonus = computeCookingSpeedBonus(state, nowMs)
    val effDur = BalanceConfig.effectiveDurationMs(recipe.baseDurationMs, speedBonus)

    val batch = ActiveCookingBatch(
      recipeId = recipe.id,
      foodName = recipe.name,
      fuelLogId = fuelLogId,
      fuelUnitsPerPortion = recipe.fuelUnits,
      totalPortions = quantity,
      completedPortions = 0,
      reservedRawFood = quantity,
      reservedLogs = logsNeeded,
      availableFuelUnits = logsNeeded * logDef.fuelUnits,
      baseDurationMs = recipe.baseDurationMs,
      effectiveDurationMs = effDur,
      elapsedMs = 0L,
      startedAtMs = nowMs,
    )
    return state.copy(
      inventory = state.inventory.copy(reservedStacks = nextReserved),
      cookingBatch = batch,
    ) to null
  }

  private fun computeCookingSpeedBonus(state: GameState, nowMs: Long): Double {
    val cookLvl = state.skills[SkillId.COOKING]?.level ?: 1
    val prestige = state.skills[SkillId.COOKING]?.prestigeRank ?: 0
    val stats = CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
    val potBonus = activePotionBonus(state, PotionEffectType.COOKING, nowMs)
    val petBonus = if (state.activePetId == "pet_hen") 6.0 else 0.0
    return (cookLvl * 0.25) + BalanceConfig.prestigeEfficiencyBonusPct(prestige) +
      stats.productionSpeedBonusPct + potBonus + petBonus
  }

  fun cancelCookingBatch(state: GameState): GameState {
    val batch = state.cookingBatch ?: return state
    val recipe = RecipeCatalog.cookingRecipes.find { it.id == batch.recipeId }
    val nextReserved = state.inventory.reservedStacks.toMutableMap()
    if (recipe != null && batch.reservedRawFood > 0) {
      val remFood = ((nextReserved[recipe.rawFoodId] ?: 0L) - batch.reservedRawFood).coerceAtLeast(0L)
      if (remFood == 0L) nextReserved.remove(recipe.rawFoodId) else nextReserved[recipe.rawFoodId] = remFood
    }
    if (batch.reservedLogs > 0) {
      val remLogs = ((nextReserved[batch.fuelLogId] ?: 0L) - batch.reservedLogs).coerceAtLeast(0L)
      if (remLogs == 0L) nextReserved.remove(batch.fuelLogId) else nextReserved[batch.fuelLogId] = remLogs
    }
    return state.copy(
      inventory = state.inventory.copy(reservedStacks = nextReserved),
      cookingBatch = null,
    )
  }

  // --- COMBAT START & ENCOUNTERS ---

  fun startCombat(
    state: GameState,
    monsterId: String,
    isHunting: Boolean = false,
    huntStars: Int = 1,
    isRealmBoss: Boolean = false,
    nowMs: Long,
  ): Pair<GameState, String?> {
    if (state.recoveryUntilMs > nowMs) {
      val sec = ((state.recoveryUntilMs - nowMs) / 1000L) + 1L
      return state to "Recovering from defeat (${sec}s remaining)."
    }
    val monster = WorldCatalog.getMonster(monsterId) ?: return state to "Monster not found."
    if (!isHunting && !isRealmBoss && monster.regionId !in state.unlockedRegions) {
      return state to "Unlock ${monster.regionId.replaceFirstChar { it.uppercase() }} region first."
    }
    if (isHunting && !state.huntingUnlocked) {
      return state to "Defeat Dragon King to unlock Hunting."
    }

    val scale = if (isHunting) 1.0 + (huntStars - 1) * 0.35 else 1.0
    val maxHp = (monster.maxHp * scale).toInt()
    val loadout = if (state.automation.preferredStyle == CombatStyle.RANGED) LoadoutType.RANGED else LoadoutType.MELEE
    val stats = CombatCalculator.computeDerivedStats(state, loadout, nowMs)
    val startHp = if (state.currentHp <= 0) stats.maxHp else state.currentHp.coerceAtMost(stats.maxHp)

    return state.copy(
      currentHp = startHp,
      primaryActivity = ActivePrimaryActivity(
        type = if (isHunting) PrimaryActivityType.HUNTING else PrimaryActivityType.COMBAT,
        targetId = monsterId,
        targetName = if (isHunting) "${monster.name} ($huntStars★)" else monster.name,
        startedAtMs = nowMs,
        baseDurationMs = stats.attackIntervalMs,
        effectiveDurationMs = stats.attackIntervalMs,
        batchRemaining = -1,
      ),
      combatEncounter = CombatEncounterState(
        monsterId = monsterId,
        isHunting = isHunting,
        huntDifficultyStars = huntStars,
        isRealmBoss = isRealmBoss,
        enemyCurrentHp = maxHp,
        enemyMaxHp = maxHp,
        killsThisSession = 0,
      ),
      sessionStats = SessionStats(startedAtMs = nowMs),
    ) to null
  }

  // --- REAL-TIME TICK ADVANCE ---

  fun advanceTick(state: GameState, deltaMs: Long, nowMs: Long, random: Random = Random): StepTickResult {
    if (deltaMs <= 0L) return StepTickResult(state)
    val nextPlaytimeMs = state.totalPlaytimeMs + deltaMs
    val expiredPotion = state.activePotions.any { it.expiresAtMs <= nowMs }
    val expiredBlessing = state.activeBlessings.any { it.expiresAtMs <= nowMs }
    var cur = state.copy(
      lastActiveTimestampMs = nowMs,
      totalPlaytimeMs = nextPlaytimeMs,
      activePotions = if (expiredPotion) state.activePotions.filter { it.expiresAtMs > nowMs } else state.activePotions,
      activeBlessings = if (expiredBlessing) state.activeBlessings.filter { it.expiresAtMs > nowMs } else state.activeBlessings,
    )
    if (cur.recoveryUntilMs in 1L..nowMs) {
      val stats = CombatCalculator.computeDerivedStats(cur, LoadoutType.MELEE, nowMs)
      cur = cur.copy(recoveryUntilMs = 0L, currentHp = stats.maxHp)
    }

    var events: MutableList<String>? = null

    // 1. Advance Passive Cooking concurrently
    if (cur.cookingBatch != null) {
      val cookRes = advanceCooking(cur, deltaMs, nowMs, random)
      cur = cookRes.state
      if (cookRes.events.isNotEmpty()) {
        events = (events ?: mutableListOf()).apply { addAll(cookRes.events) }
      }
    }

    // 2. Advance Primary Activity
    val act = cur.primaryActivity
    if (act.type != PrimaryActivityType.IDLE) {
      val primRes = when (act.type) {
        PrimaryActivityType.COMBAT, PrimaryActivityType.HUNTING -> advanceCombat(cur, deltaMs, nowMs, random)
        else -> advanceTimedPrimary(cur, deltaMs, nowMs, random)
      }
      cur = primRes.state
      if (primRes.events.isNotEmpty()) {
        events = (events ?: mutableListOf()).apply { addAll(primRes.events) }
      }
    }

    val newMinutes = cur.totalPlaytimeMs / 60_000L
    if (cur.metrics["playtime_minutes"] != newMinutes) {
      cur = cur.copy(metrics = cur.metrics + ("playtime_minutes" to newMinutes))
    }
    return StepTickResult(cur, events ?: emptyList())
  }

  private fun advanceCooking(state: GameState, deltaMs: Long, nowMs: Long, random: Random): StepTickResult {
    var cur = state
    val batch = cur.cookingBatch ?: return StepTickResult(cur)
    val recipe = RecipeCatalog.cookingRecipes.find { it.id == batch.recipeId }
      ?: return StepTickResult(cancelCookingBatch(cur))
    val logDef = ItemCatalog.get(batch.fuelLogId)
      ?: return StepTickResult(cancelCookingBatch(cur))

    var elapsed = batch.elapsedMs + deltaMs
    var completed = batch.completedPortions
    var remFood = batch.reservedRawFood
    var remLogs = batch.reservedLogs
    var availFuel = batch.availableFuelUnits
    val events = mutableListOf<String>()
    val dur = batch.effectiveDurationMs.coerceAtLeast(500L)

    val fuelSaveChancePct = (cur.prestigeShopLevels["p_fuel"] ?: 0) * 4.0

    while (elapsed >= dur && completed < batch.totalPortions && remFood > 0) {
      elapsed -= dur
      val savedFuel = random.nextDouble() * 100.0 < fuelSaveChancePct
      val fuelCost = if (savedFuel) 0 else batch.fuelUnitsPerPortion
      if (availFuel < fuelCost) {
        break
      }
      availFuel -= fuelCost
      remFood -= 1

      // Consume 1 reserved raw food
      cur = consumeStackItem(cur, recipe.rawFoodId, 1L, allowReserved = true) ?: break

      // Calculate how many whole logs are still needed for remaining availFuel
      val logsStillNeeded = ceil(availFuel.toDouble() / logDef.fuelUnits).toInt()
      val logsToConsume = (remLogs - logsStillNeeded).coerceAtLeast(0)
      if (logsToConsume > 0) {
        cur = consumeStackItem(cur, batch.fuelLogId, logsToConsume.toLong(), allowReserved = true) ?: break
        remLogs -= logsToConsume
      }

      // Bonus portion chance from Cooking level
      val cookLvl = cur.skills[SkillId.COOKING]?.level ?: 1
      val extraChance = (cookLvl * 0.15).coerceAtMost(20.0)
      val outQty = if (random.nextDouble() * 100.0 < extraChance) 2L else 1L
      cur = addStackItem(cur, recipe.cookedFoodId, outQty)
      val xpRes = grantSkillXp(cur, SkillId.COOKING, recipe.xpReward, nowMs)
      cur = xpRes.first
      cur = addMasteryXp(cur, batch.recipeId, 1.0)
      cur = incrementMetric(cur, "cooked_total", outQty)
      completed += 1
      events += "Cooked ${outQty}x ${recipe.name}"
    }

    if (completed >= batch.totalPortions || remFood <= 0) {
      // Release any leftover fuel log if saved by fuel efficiency
      if (remFood > 0 || remLogs > 0) {
        val nextRes = cur.inventory.reservedStacks.toMutableMap()
        if (remFood > 0) {
          val v = ((nextRes[recipe.rawFoodId] ?: 0L) - remFood).coerceAtLeast(0L)
          if (v == 0L) nextRes.remove(recipe.rawFoodId) else nextRes[recipe.rawFoodId] = v
        }
        if (remLogs > 0) {
          val v = ((nextRes[batch.fuelLogId] ?: 0L) - remLogs).coerceAtLeast(0L)
          if (v == 0L) nextRes.remove(batch.fuelLogId) else nextRes[batch.fuelLogId] = v
        }
        cur = cur.copy(inventory = cur.inventory.copy(reservedStacks = nextRes))
      }
      cur = cur.copy(cookingBatch = null)
      events += "Cooking batch complete (${batch.foodName})."
    } else {
      val updatedBatch = batch.copy(
        completedPortions = completed,
        reservedRawFood = remFood,
        reservedLogs = remLogs,
        availableFuelUnits = availFuel,
        elapsedMs = elapsed,
      )
      cur = cur.copy(cookingBatch = updatedBatch)
    }

    return StepTickResult(cur, events)
  }

  private fun advanceTimedPrimary(state: GameState, deltaMs: Long, nowMs: Long, random: Random): StepTickResult {
    var cur = state
    val act = cur.primaryActivity
    if (act.type == PrimaryActivityType.IDLE) return StepTickResult(cur)

    var elapsed = act.elapsedMs + deltaMs
    var remaining = act.batchRemaining
    val dur = act.effectiveDurationMs.coerceAtLeast(500L)
    val events = mutableListOf<String>()

    var guard = 0
    while (elapsed >= dur && (remaining == -1 || remaining > 0) && guard < 200) {
      guard++
      elapsed -= dur
      val completed = completeSinglePrimaryAction(cur, act, nowMs, random)
      cur = completed.first
      events += completed.second
      if (remaining > 0) remaining -= 1
      if (completed.third) {
        // Activity stopped due to low materials / completion / prestige
        return StepTickResult(cur.copy(primaryActivity = ActivePrimaryActivity()), events)
      }
    }

    return if (remaining == 0) {
      StepTickResult(cur.copy(primaryActivity = ActivePrimaryActivity()), events)
    } else {
      StepTickResult(
        cur.copy(primaryActivity = cur.primaryActivity.copy(elapsedMs = elapsed, batchRemaining = remaining)),
        events,
      )
    }
  }

  /**
   * Returns Triple(updatedState, eventMessages, shouldStopImmediately)
   */
  private fun completeSinglePrimaryAction(
    state: GameState,
    act: ActivePrimaryActivity,
    nowMs: Long,
    random: Random,
  ): Triple<GameState, List<String>, Boolean> {
    var cur = state
    val events = mutableListOf<String>()
    val skillingStats = CombatCalculator.computeDerivedStats(cur, LoadoutType.SKILLING, nowMs)

    when (act.type) {
      PrimaryActivityType.MINING -> {
        val miningLvl = cur.skills[SkillId.MINING]?.level ?: 1
        var anyExtracted = false
        var xpSum = 0.0
        val doubleYieldChance = (skillingStats.gatheringYieldBonusPct).coerceIn(0.0, 60.0)

        RecipeCatalog.miningMinerals.forEach { mineral ->
          if (miningLvl >= mineral.requiredLevel) {
            val chance = miningExtractionChance(cur, mineral, nowMs)
            if (random.nextDouble() * 100.0 < chance) {
              anyExtracted = true
              val qty = if (random.nextDouble() * 100.0 < doubleYieldChance) 2L else 1L
              cur = addStackItem(cur, mineral.itemId, qty)
              cur = incrementMetric(cur, "mined_${mineral.itemId}", qty)
              xpSum += mineral.xpPerExtract * qty
              events += "+${qty}x ${mineral.name}"
              cur = recordSessionResource(cur, mineral.itemId, qty, mineral.isRare)
            }
          }
        }
        if (!anyExtracted) {
          xpSum = 4.0 // Small XP on failed round so player never stalls
          cur = cur.copy(sessionStats = cur.sessionStats.copy(actionsFailed = cur.sessionStats.actionsFailed + 1))
        } else {
          cur = cur.copy(sessionStats = cur.sessionStats.copy(actionsCompleted = cur.sessionStats.actionsCompleted + 1))
        }
        cur = grantSkillXp(cur, SkillId.MINING, xpSum, nowMs).first
        cur = addMasteryXp(cur, "mining", 1.0)
        cur = incrementMetric(cur, "gathering_actions", 1L)
        if (random.nextDouble() * 100.0 < 0.08) {
          cur = grantPet(cur, "pet_mole", events)
        }
      }

      PrimaryActivityType.FISHING -> {
        val fishLvl = cur.skills[SkillId.FISHING]?.level ?: 1
        val usedBait = cur.settings.useBaitInFishing && availableStack(cur, "bait") > 0L
        if (usedBait) {
          cur = consumeStackItem(cur, "bait", 1L) ?: cur
        }
        var anyCaught = false
        var xpSum = 0.0
        val doubleYieldChance = (skillingStats.gatheringYieldBonusPct).coerceIn(0.0, 60.0)

        RecipeCatalog.fishingSpecies.forEach { sp ->
          if (fishLvl >= sp.requiredLevel) {
            val chance = fishingCatchChance(cur, sp, nowMs)
            if (random.nextDouble() * 100.0 < chance) {
              anyCaught = true
              val qty = if (random.nextDouble() * 100.0 < doubleYieldChance) 2L else 1L
              cur = addStackItem(cur, sp.itemId, qty)
              cur = incrementMetric(cur, "caught_${sp.itemId}", qty)
              xpSum += sp.xpPerCatch * qty
              events += "+${qty}x Raw ${sp.name}"
              cur = recordSessionResource(cur, sp.itemId, qty, sp.isRare)
            }
          }
        }
        if (!anyCaught) {
          xpSum = 4.0
          cur = cur.copy(sessionStats = cur.sessionStats.copy(actionsFailed = cur.sessionStats.actionsFailed + 1))
        } else {
          cur = cur.copy(sessionStats = cur.sessionStats.copy(actionsCompleted = cur.sessionStats.actionsCompleted + 1))
        }
        cur = grantSkillXp(cur, SkillId.FISHING, xpSum, nowMs).first
        cur = addMasteryXp(cur, "fishing", 1.0)
        cur = incrementMetric(cur, "gathering_actions", 1L)
        if (random.nextDouble() * 100.0 < 0.08) {
          cur = grantPet(cur, "pet_otter", events)
        }
      }

      PrimaryActivityType.WOODCUTTING -> {
        val tree = RecipeCatalog.trees.find { it.id == act.targetId } ?: return Triple(cur, events, true)
        val doubleChance = (skillingStats.gatheringYieldBonusPct +
          BalanceConfig.masteryLevelFromXp(cur.activityMasteryXp["tree_${tree.id}"] ?: 0.0) * 0.4).coerceIn(0.0, 65.0)
        val qty = if (random.nextDouble() * 100.0 < doubleChance) 2L else 1L
        cur = addStackItem(cur, tree.logItemId, qty)
        cur = incrementMetric(cur, "chopped_${tree.logItemId}", qty)
        cur = incrementMetric(cur, "gathering_actions", 1L)
        cur = recordSessionResource(cur, tree.logItemId, qty, false)
        events += "+${qty}x ${tree.name} Logs"

        // Rare herbs & bird nests for Alchemy / Crafting
        if (random.nextDouble() * 100.0 < (8.0 + skillingStats.rareFindBonusPct * 0.25)) {
          cur = addStackItem(cur, tree.rareHerbId, 1L)
          val herbName = ItemCatalog.get(tree.rareHerbId)?.name ?: "Herb"
          events += "Found $herbName"
        }
        if (random.nextDouble() * 100.0 < 2.5) {
          cur = addStackItem(cur, "feathers", 3L)
          cur = addStackItem(cur, "bird_nest", 1L)
          events += "Bird Nest!"
        }
        cur = grantSkillXp(cur, SkillId.WOODCUTTING, tree.xpReward, nowMs).first
        cur = addMasteryXp(cur, "tree_${tree.id}", 1.0)
        cur = cur.copy(sessionStats = cur.sessionStats.copy(actionsCompleted = cur.sessionStats.actionsCompleted + 1))
        if (random.nextDouble() * 100.0 < 0.08) {
          cur = grantPet(cur, "pet_beaver", events)
        }
      }

      PrimaryActivityType.SMITHING, PrimaryActivityType.CRAFTING, PrimaryActivityType.ALCHEMY -> {
        val recipe = (RecipeCatalog.smithingRecipes + RecipeCatalog.craftingRecipes + RecipeCatalog.alchemyRecipes)
          .find { it.id == act.targetId } ?: return Triple(cur, events, true)
        // Verify inputs
        for ((inp, qty) in recipe.inputs) {
          if (availableStack(cur, inp) < qty) {
            events += "Out of ${ItemCatalog.get(inp)?.name ?: inp}."
            return Triple(cur, events, true)
          }
        }
        for ((inp, qty) in recipe.inputs) {
          cur = consumeStackItem(cur, inp, qty.toLong()) ?: return Triple(cur, events, true)
        }
        val outDef = ItemCatalog.get(recipe.outputItemId) ?: return Triple(cur, events, true)
        if (outDef.stackable) {
          cur = addStackItem(cur, outDef.id, recipe.outputQty.toLong())
          events += "+${recipe.outputQty}x ${outDef.name}"
        } else {
          val rarity = BalanceConfig.rollEquipmentRarity(skillingStats.rareFindBonusPct, random)
          val (nextState, _) = addEquipmentInstance(cur, outDef.id, rarity, random)
          cur = nextState
          events += "Crafted ${rarity.displayName} ${outDef.name}"
        }
        if (recipe.categoryLabel == "Smelting") {
          cur = incrementMetric(cur, "smelted_bars", 1L)
          cur = incrementMetric(cur, "smelted_${outDef.id}", 1L)
        }
        cur = grantSkillXp(cur, recipe.skill, recipe.xpReward, nowMs).first
        cur = addMasteryXp(cur, recipe.id, 1.0)
        cur = cur.copy(sessionStats = cur.sessionStats.copy(actionsCompleted = cur.sessionStats.actionsCompleted + 1))
      }

      PrimaryActivityType.PRAYER -> {
        val boneDef = ItemCatalog.get(act.targetId) ?: return Triple(cur, events, true)
        cur = consumeStackItem(cur, act.targetId, 1L) ?: return Triple(cur, events + "Out of ${boneDef.name}.", true)
        cur = grantSkillXp(cur, SkillId.PRAYER, boneDef.prayerXpValue, nowMs).first
        cur = cur.copy(devotionPoints = cur.devotionPoints + boneDef.devotionPoints)
        events += "Offered ${boneDef.name} (+${boneDef.devotionPoints} Devotion)"
      }

      PrimaryActivityType.ENCHANTING -> {
        val instId = act.targetInstanceIds.firstOrNull() ?: return Triple(cur, events, true)
        val inst = cur.inventory.equipment[instId] ?: return Triple(cur, events, true)
        val shardCost = inst.enhancementLevel + 1
        val goldCost = (inst.enhancementLevel + 1) * 150L
        if (availableStack(cur, "crystal_shard") < shardCost || cur.gold < goldCost) {
          return Triple(cur, events + "Insufficient shards or gold.", true)
        }
        cur = consumeStackItem(cur, "crystal_shard", shardCost.toLong()) ?: return Triple(cur, events, true)
        val upgraded = inst.copy(enhancementLevel = (inst.enhancementLevel + 1).coerceAtMost(BalanceConfig.MAX_ENHANCEMENT_LEVEL))
        cur = cur.copy(
          gold = cur.gold - goldCost,
          inventory = cur.inventory.copy(equipment = cur.inventory.equipment + (instId to upgraded)),
        )
        cur = grantSkillXp(cur, SkillId.ENCHANTING, 65.0 * (inst.enhancementLevel + 1), nowMs).first
        events += "Enhanced to +${upgraded.enhancementLevel}!"
        return Triple(cur, events, true)
      }

      PrimaryActivityType.FORGING -> {
        val firstId = act.targetInstanceIds.firstOrNull() ?: return Triple(cur, events, true)
        val first = cur.inventory.equipment[firstId] ?: return Triple(cur, events, true)
        val nextRarity = first.rarity.nextTier() ?: return Triple(cur, events, true)
        val nextEq = cur.inventory.equipment.toMutableMap()
        act.targetInstanceIds.forEach { nextEq.remove(it) }
        val nextReserved = cur.inventory.reservedEquipmentIds - act.targetInstanceIds.toSet()
        cur = cur.copy(inventory = cur.inventory.copy(equipment = nextEq, reservedEquipmentIds = nextReserved))
        val (afterAdd, _) = addEquipmentInstance(cur, first.itemId, nextRarity, random)
        cur = afterAdd
        cur = grantSkillXp(cur, SkillId.SMITHING, 120.0 * nextRarity.tier, nowMs).first
        val def = ItemCatalog.get(first.itemId)
        events += "Forged ${nextRarity.displayName} ${def?.name ?: "Item"}!"
        return Triple(cur, events, true)
      }

      PrimaryActivityType.THIEVING -> {
        val target = RecipeCatalog.thievingTargets.find { it.id == act.targetId } ?: return Triple(cur, events, true)
        val lvl = cur.skills[SkillId.THIEVING]?.level ?: 1
        val prestige = cur.skills[SkillId.THIEVING]?.prestigeRank ?: 0
        val mastery = BalanceConfig.masteryLevelFromXp(cur.activityMasteryXp["thief_${target.id}"] ?: 0.0)
        val weatherMod = if (CombatCalculator.getWeather(nowMs) == WeatherType.FOG) 10.0 else 0.0
        val petBonus = if (cur.activePetId == "pet_fox") 6.0 else 0.0
        val chance = BalanceConfig.thievingSuccessChancePct(target.baseSuccessPct, lvl, target.requiredLevel, prestige, mastery, weatherMod + petBonus)

        if (random.nextDouble() * 100.0 < chance) {
          val stats = CombatCalculator.computeDerivedStats(cur, LoadoutType.SKILLING, nowMs)
          val goldRaw = random.nextLong(target.minGold, target.maxGold + 1)
          val goldFinal = floor(goldRaw * (1.0 + stats.goldBonusPct / 100.0)).toLong()
          cur = cur.copy(
            gold = cur.gold + goldFinal,
            sessionStats = cur.sessionStats.copy(
              actionsCompleted = cur.sessionStats.actionsCompleted + 1,
              goldEarned = cur.sessionStats.goldEarned + goldFinal,
            ),
          )
          events += "+${goldFinal}g (${target.name})"
          target.lootEntries.forEach { entry ->
            if (random.nextDouble() * 100.0 < entry.chancePct) {
              val q = if (entry.maxQty > entry.minQty) random.nextInt(entry.minQty, entry.maxQty + 1) else entry.minQty
              if (entry.isEquipment) {
                val rarity = BalanceConfig.rollEquipmentRarity(stats.rareFindBonusPct, random)
                cur = addEquipmentInstance(cur, entry.itemId, rarity, random).first
              } else {
                cur = addStackItem(cur, entry.itemId, q.toLong())
              }
              events += "+${q}x ${ItemCatalog.get(entry.itemId)?.name ?: entry.itemId}"
            }
          }
          cur = grantSkillXp(cur, SkillId.THIEVING, target.xpReward, nowMs).first
          cur = addMasteryXp(cur, "thief_${target.id}", 1.0)
          if (random.nextDouble() * 100.0 < 0.07) {
            cur = grantPet(cur, "pet_fox", events)
          }
        } else {
          val newHp = (cur.currentHp - target.failDamage).coerceAtLeast(1)
          cur = cur.copy(
            currentHp = newHp,
            sessionStats = cur.sessionStats.copy(actionsFailed = cur.sessionStats.actionsFailed + 1),
          )
          cur = grantSkillXp(cur, SkillId.THIEVING, 5.0, nowMs).first
          events += "Caught! (-${target.failDamage} HP)"
        }
      }

      PrimaryActivityType.PRESTIGE -> {
        val skill = runCatching { SkillId.valueOf(act.targetId) }.getOrNull() ?: return Triple(cur, events, true)
        val sp = cur.skills[skill] ?: return Triple(cur, events, true)
        val nextRank = sp.prestigeRank + 1
        val pts = BalanceConfig.prestigePointsEarned(skill, nextRank)
        val resetSkill = sp.copy(
          xp = 0.0,
          level = 1,
          prestigeRank = nextRank,
          highestLevel = maxOf(sp.highestLevel, BalanceConfig.MAX_SKILL_LEVEL),
        )
        cur = cur.copy(
          skills = cur.skills + (skill to resetSkill),
          prestigePoints = cur.prestigePoints + pts,
          combatLog = (listOf("${skill.displayName} Prestige Rank $nextRank complete! (+$pts Prestige Points)") + cur.combatLog).take(40),
        )
        cur = incrementMetric(cur, "prestige_completed", 1L)
        events += "${skill.displayName} Prestige $nextRank (+$pts PP)"
        return Triple(cur, events, true)
      }

      else -> return Triple(cur, events, true)
    }

    return Triple(cur, events, false)
  }

  // --- COMBAT TICK RESOLUTION ---

  private fun advanceCombat(state: GameState, deltaMs: Long, nowMs: Long, random: Random): StepTickResult {
    var cur = state
    val enc = cur.combatEncounter
    val monster = WorldCatalog.getMonster(enc.monsterId)
      ?: return StepTickResult(cur.copy(primaryActivity = ActivePrimaryActivity()))

    val style = cur.automation.preferredStyle
    val loadout = if (style == CombatStyle.RANGED) LoadoutType.RANGED else LoadoutType.MELEE
    val stats = CombatCalculator.computeDerivedStats(cur, loadout, nowMs)
    val events = mutableListOf<String>()

    var pElapsed = enc.playerAttackElapsedMs + deltaMs
    var eElapsed = enc.enemyAttackElapsedMs + deltaMs
    var foodCd = (enc.foodCooldownRemainingMs - deltaMs).coerceAtLeast(0L)
    var playerHp = cur.currentHp.coerceIn(1, stats.maxHp)
    var enemyHp = enc.enemyCurrentHp.coerceAtLeast(1)
    var phase = enc.enemyPhase
    var tempArmor = enc.enemyTempArmor
    var killsSession = enc.killsThisSession

    val huntScale = if (enc.isHunting) 1.0 + (enc.huntDifficultyStars - 1) * 0.35 else 1.0
    val enrageMult = if (monster.hasEnragePhase && enemyHp < enc.enemyMaxHp * 0.4) 0.8 else 1.0
    val enemyInterval = (monster.attackIntervalMs * enrageMult).toLong().coerceAtLeast(1000L)

    // Auto-Heal check
    if (cur.automation.autoHeal && foodCd <= 0L && playerHp <= (stats.maxHp * cur.automation.healThresholdPct / 100.0)) {
      val foodId = chooseFood(cur)
      if (foodId != null) {
        val foodDef = ItemCatalog.get(foodId)
        if (foodDef != null && foodDef.healAmount > 0) {
          cur = consumeStackItem(cur, foodId, 1L) ?: cur
          val healBonusPct = ((cur.prestigeShopLevels["p_healing"] ?: 0) * 5.0) +
            activePotionBonus(cur, PotionEffectType.HEALING, nowMs) +
            (if (cur.activePetId == "pet_hen") 6.0 else 0.0)
          val healAmt = floor(foodDef.healAmount * (1.0 + healBonusPct / 100.0)).toInt()
          playerHp = (playerHp + healAmt).coerceAtMost(stats.maxHp)
          foodCd = BalanceConfig.FOOD_COOLDOWN_MS
          events += "Ate ${foodDef.name} (+$healAmt HP)"
        }
      } else if (cur.automation.stopOnOutOfFood) {
        return StepTickResult(
          cur.copy(
            currentHp = playerHp,
            primaryActivity = ActivePrimaryActivity(),
            combatLog = (listOf("Combat stopped: out of cooked food.") + cur.combatLog).take(40),
          ),
          listOf("Out of food — combat paused."),
        )
      }
    }

    // Player Attack Check
    if (pElapsed >= stats.attackIntervalMs) {
      pElapsed -= stats.attackIntervalMs

      // Ranged ammo verification & consumption
      if (style == CombatStyle.RANGED) {
        val mainId = cur.loadouts[LoadoutType.RANGED]?.get(EquipmentSlot.MAIN_HAND)
        val mainInst = mainId?.let { cur.inventory.equipment[it] }
        val mainDef = (mainInst?.itemId ?: mainId)?.let { ItemCatalog.get(it) }
        val reqAmmo = mainDef?.weaponClass?.consumesAmmoType
        if (reqAmmo == AmmoType.THROWN && mainId != null) {
          val next = consumeStackItem(cur, mainId, 1L)
          if (next == null) {
            if (cur.automation.stopOnOutOfAmmo) {
              return StepTickResult(
                cur.copy(currentHp = playerHp, primaryActivity = ActivePrimaryActivity(),
                  combatLog = (listOf("Combat stopped: out of ${mainDef.name}.") + cur.combatLog).take(40)),
              )
            }
          } else {
            cur = next
          }
        } else if (reqAmmo != null) {
          val ammoId = cur.loadouts[LoadoutType.RANGED]?.get(EquipmentSlot.AMMUNITION)
          val ammoDef = ammoId?.let { ItemCatalog.get(it) }
          val next = if (ammoId != null && ammoDef?.ammoType == reqAmmo) consumeStackItem(cur, ammoId, 1L) else null
          if (next == null) {
            if (cur.automation.stopOnOutOfAmmo) {
              return StepTickResult(
                cur.copy(currentHp = playerHp, primaryActivity = ActivePrimaryActivity(),
                  combatLog = (listOf("Combat stopped: no compatible ${reqAmmo.displayName} equipped.") + cur.combatLog).take(40)),
              )
            }
          } else {
            cur = next
          }
        }
      }

      val masteryBonus = BalanceConfig.computeMonsterMasteryBonusPct(cur.monsterKills[monster.id] ?: 0L)
      val effAcc = stats.accuracy * (1.0 + masteryBonus / 100.0)
      val effEnemyDef = ((monster.defense * huntScale) + tempArmor) * (1.0 - stats.armorPenetrationPct / 100.0)
      val hitChance = (effAcc / (effAcc + effEnemyDef.coerceAtLeast(1.0) * 0.75)).coerceIn(0.25, 0.96)

      if (random.nextDouble() < hitChance) {
        val baseRoll = random.nextInt(stats.minDamage, stats.maxDamage + 1)
        val isCrit = random.nextDouble() * 100.0 < stats.critChancePct
        val critMult = if (isCrit) stats.critDamagePct / 100.0 else 1.0
        val dmg = floor(baseRoll * critMult * (1.0 + masteryBonus / 100.0)).toInt().coerceAtLeast(1)
        enemyHp = (enemyHp - dmg).coerceAtLeast(0)
        if (stats.lifestealPct > 0.0) {
          val steal = floor(dmg * stats.lifestealPct / 100.0).toInt()
          if (steal > 0) playerHp = (playerHp + steal).coerceAtMost(stats.maxHp)
        }
        if (isCrit) events += "Crit ${monster.name} for $dmg!"
      } else {
        events += "Missed ${monster.name}"
      }
    }

    // Victory Check
    if (enemyHp <= 0) {
      val rewardRes = handleMonsterDefeat(cur, monster, enc, stats, style, nowMs, random)
      cur = rewardRes.first
      events += rewardRes.second
      killsSession += 1

      if (cur.automation.autoRepeat && cur.automation.autoFight && !enc.isRealmBoss) {
        val nextMaxHp = (monster.maxHp * huntScale).toInt()
        cur = cur.copy(
          currentHp = playerHp,
          combatEncounter = enc.copy(
            enemyCurrentHp = nextMaxHp,
            enemyMaxHp = nextMaxHp,
            playerAttackElapsedMs = 0L,
            enemyAttackElapsedMs = 0L,
            foodCooldownRemainingMs = foodCd,
            enemyPhase = 1,
            enemyTempArmor = 0,
            killsThisSession = killsSession,
          ),
        )
      } else {
        cur = cur.copy(
          currentHp = playerHp,
          primaryActivity = ActivePrimaryActivity(),
          combatEncounter = enc.copy(enemyCurrentHp = 0, killsThisSession = killsSession),
        )
      }
      return StepTickResult(cur, events)
    }

    // Enemy Attack Check
    if (eElapsed >= enemyInterval) {
      eElapsed -= enemyInterval
      if (monster.hasArmorPhase) {
        phase = (phase % 3) + 1
        tempArmor = if (phase == 3) (monster.defense * 0.45).toInt() else 0
      }

      val enemyAcc = monster.accuracy * huntScale
      val dodgeRoll = random.nextDouble() * 100.0 < stats.evasionPct
      val enemyHitChance = (enemyAcc / (enemyAcc + stats.defense * 0.85)).coerceIn(0.12, 0.92)
      if (!dodgeRoll && random.nextDouble() < enemyHitChance) {
        val rawDmg = random.nextInt((monster.minDamage * huntScale).toInt().coerceAtLeast(1),
          (monster.maxDamage * huntScale).toInt().coerceAtLeast(2) + 1)
        val reduced = floor(rawDmg * (1.0 - stats.damageReductionPct / 100.0)).toInt().coerceAtLeast(1)
        playerHp = (playerHp - reduced).coerceAtLeast(0)
      }
    }

    // Defeat Check (stops combat, preserves earned rewards, resets encounter, applies recovery timer)
    if (playerHp <= 0) {
      val logMsg = "Defeated by ${monster.name}! All prior loot & XP retained. Recovering..."
      return StepTickResult(
        cur.copy(
          currentHp = 0,
          recoveryUntilMs = nowMs + BalanceConfig.DEATH_RECOVERY_MS,
          primaryActivity = ActivePrimaryActivity(),
          combatEncounter = enc.copy(enemyCurrentHp = enc.enemyMaxHp, playerAttackElapsedMs = 0L, enemyAttackElapsedMs = 0L),
          combatLog = (listOf(logMsg) + cur.combatLog).take(40),
        ),
        listOf(logMsg),
      )
    }

    return StepTickResult(
      cur.copy(
        currentHp = playerHp,
        combatEncounter = enc.copy(
          enemyCurrentHp = enemyHp,
          playerAttackElapsedMs = pElapsed,
          enemyAttackElapsedMs = eElapsed,
          foodCooldownRemainingMs = foodCd,
          enemyPhase = phase,
          enemyTempArmor = tempArmor,
          killsThisSession = killsSession,
        ),
      ),
      events,
    )
  }

  private fun chooseFood(state: GameState): String? {
    val pref = state.automation.equippedFoodId
    if (availableStack(state, pref) > 0L) return pref
    return state.inventory.stacks.entries
      .firstOrNull { (id, qty) -> qty > 0L && (ItemCatalog.get(id)?.healAmount ?: 0) > 0 }
      ?.key
  }

  private fun handleMonsterDefeat(
    state: GameState,
    monster: MonsterDefinition,
    enc: CombatEncounterState,
    stats: DerivedPlayerStats,
    style: CombatStyle,
    nowMs: Long,
    random: Random,
  ): Pair<GameState, List<String>> {
    var cur = state
    val events = mutableListOf<String>()
    val huntMult = if (enc.isHunting) 1.0 + (enc.huntDifficultyStars - 1) * 0.45 else 1.0

    // Grant Combat XP strictly to compatible combat skills
    val xpTotal = monster.xpReward * huntMult
    if (style == CombatStyle.RANGED) {
      when (cur.automation.rangedFocus) {
        RangedTrainingFocus.RANGED_ONLY -> cur = grantSkillXp(cur, SkillId.RANGED, xpTotal, nowMs).first
        RangedTrainingFocus.RANGED_DEFENSE -> {
          cur = grantSkillXp(cur, SkillId.RANGED, xpTotal * 0.65, nowMs).first
          cur = grantSkillXp(cur, SkillId.DEFENSE, xpTotal * 0.35, nowMs).first
        }
      }
    } else {
      when (cur.automation.meleeFocus) {
        MeleeTrainingFocus.ATTACK -> cur = grantSkillXp(cur, SkillId.ATTACK, xpTotal, nowMs).first
        MeleeTrainingFocus.STRENGTH -> cur = grantSkillXp(cur, SkillId.STRENGTH, xpTotal, nowMs).first
        MeleeTrainingFocus.DEFENSE -> cur = grantSkillXp(cur, SkillId.DEFENSE, xpTotal, nowMs).first
        MeleeTrainingFocus.BALANCED -> {
          cur = grantSkillXp(cur, SkillId.ATTACK, xpTotal / 3.0, nowMs).first
          cur = grantSkillXp(cur, SkillId.STRENGTH, xpTotal / 3.0, nowMs).first
          cur = grantSkillXp(cur, SkillId.DEFENSE, xpTotal / 3.0, nowMs).first
        }
      }
    }

    if (enc.isHunting) {
      val huntXp = xpTotal * 0.5
      cur = grantSkillXp(cur, SkillId.HUNTING, huntXp, nowMs).first
      val hpGain = (enc.huntDifficultyStars * 3L)
      cur = cur.copy(huntingPoints = cur.huntingPoints + hpGain)
      events += "+$hpGain Hunting Pts"
    }

    // Gold
    val masteryBonus = BalanceConfig.computeMonsterMasteryBonusPct(cur.monsterKills[monster.id] ?: 0L)
    val baseGold = random.nextLong(monster.minGold, monster.maxGold + 1)
    val finalGold = floor(baseGold * huntMult * (1.0 + (stats.goldBonusPct + masteryBonus * 0.5) / 100.0)).toLong()
    cur = cur.copy(
      gold = cur.gold + finalGold,
      sessionStats = cur.sessionStats.copy(goldEarned = cur.sessionStats.goldEarned + finalGold),
    )

    // Monster Loot Table (independent rolls)
    val luckMult = 1.0 + (stats.rareFindBonusPct + masteryBonus * 0.4) / 100.0
    monster.lootTable.forEach { entry ->
      val chance = (entry.chancePct * if (entry.isRare || entry.isEquipment) luckMult else 1.0).coerceAtMost(100.0)
      if (random.nextDouble() * 100.0 < chance) {
        val qty = if (entry.maxQty > entry.minQty) random.nextInt(entry.minQty, entry.maxQty + 1) else entry.minQty
        if (entry.isEquipment) {
          val rarity = BalanceConfig.rollEquipmentRarity(stats.rareFindBonusPct, random)
          cur = addEquipmentInstance(cur, entry.itemId, rarity, random).first
          val itemName = ItemCatalog.get(entry.itemId)?.name ?: entry.itemId
          val msg = "Drop: ${rarity.displayName} $itemName"
          events += msg
          if (rarity.tier >= Rarity.RARE.tier || entry.isRare) {
            cur = cur.copy(combatLog = (listOf("RARE DROP! ${rarity.displayName} $itemName from ${monster.name}") + cur.combatLog).take(40))
          }
        } else {
          cur = addStackItem(cur, entry.itemId, qty.toLong())
          cur = recordSessionResource(cur, entry.itemId, qty.toLong(), entry.isRare)
          if (entry.isRare) {
            val itemName = ItemCatalog.get(entry.itemId)?.name ?: entry.itemId
            cur = cur.copy(combatLog = (listOf("RARE DROP! ${qty}x $itemName from ${monster.name}") + cur.combatLog).take(40))
          }
        }
      }
    }

    // Pet drop
    if (monster.petDropId != null && monster.petDropChancePct > 0.0) {
      if (random.nextDouble() * 100.0 < monster.petDropChancePct * luckMult) {
        cur = grantPet(cur, monster.petDropId, events)
      }
    }

    // Kills & Boss Records
    val prevKills = cur.monsterKills[monster.id] ?: 0L
    cur = cur.copy(monsterKills = cur.monsterKills + (monster.id to (prevKills + 1L)))
    cur = incrementMetric(cur, "total_kills", 1L)
    cur = incrementMetric(cur, "kills_${monster.id}", 1L)
    if (monster.isBoss) {
      cur = incrementMetric(cur, "boss_kills", 1L)
      cur = incrementMetric(cur, "defeated_${monster.id}", 1L)
      if (monster.id !in cur.defeatedBosses) {
        cur = cur.copy(defeatedBosses = cur.defeatedBosses + monster.id)
        if (monster.id == "dragon_king" && !cur.huntingUnlocked) {
          cur = cur.copy(
            huntingUnlocked = true,
            combatLog = (listOf("Dragon King defeated! Hunting Contracts unlocked!") + cur.combatLog).take(40),
          )
        }
      }
    }

    return cur to events
  }

  private fun grantPet(state: GameState, petId: String, events: MutableList<String>): GameState {
    val petDef = WorldCatalog.getPet(petId) ?: return state
    val curRank = state.ownedPets[petId] ?: 0
    val nextRank = curRank + 1
    val msg = if (curRank == 0) "PET OBTAINED: ${petDef.name}!" else "Pet Upgraded: ${petDef.name} Rank $nextRank!"
    events += msg
    return state.copy(
      ownedPets = state.ownedPets + (petId to nextRank),
      activePetId = state.activePetId ?: petId,
      combatLog = (listOf(msg) + state.combatLog).take(40),
    )
  }

  private fun addMasteryXp(state: GameState, key: String, xp: Double): GameState {
    val cur = state.activityMasteryXp[key] ?: 0.0
    return state.copy(activityMasteryXp = state.activityMasteryXp + (key to (cur + xp)))
  }

  private fun recordSessionResource(state: GameState, itemId: String, qty: Long, isRare: Boolean): GameState {
    val curMap = state.sessionStats.resourcesObtained.toMutableMap()
    curMap[itemId] = (curMap[itemId] ?: 0L) + qty
    val drops = if (isRare) {
      val name = ItemCatalog.get(itemId)?.name ?: itemId
      (listOf("${qty}x $name") + state.sessionStats.recentDrops).take(12)
    } else {
      state.sessionStats.recentDrops
    }
    return state.copy(
      sessionStats = state.sessionStats.copy(
        resourcesObtained = curMap,
        recentDrops = drops,
      ),
    )
  }
}
