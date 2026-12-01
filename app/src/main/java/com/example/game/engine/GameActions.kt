package com.example.game.engine

import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.RecipeCatalog
import com.example.game.data.WorldCatalog
import com.example.game.model.*

object GameActions {

  fun equipInstance(state: GameState, instanceId: String, loadout: LoadoutType): Pair<GameState, String?> {
    val inst = state.inventory.equipment[instanceId] ?: return state to "Item not found."
    if (instanceId in state.inventory.reservedEquipmentIds) return state to "Item is reserved in Forge."
    val def = ItemCatalog.get(inst.itemId) ?: return state to "Invalid item."
    val slot = def.slot ?: return state to "Item cannot be equipped."
    if (loadout !in def.loadoutTags && def.loadoutTags.isNotEmpty()) {
      return state to "${def.name} belongs to ${def.loadoutTags.joinToString { it.displayName }} loadout."
    }

    // Historical highest skill level satisfies equipment requirements across Prestige cycles
    def.requiredSkill?.let { reqSkill ->
      val highest = state.skills[reqSkill]?.highestLevel ?: 1
      if (highest < def.requiredLevel) {
        return state to "Requires ${reqSkill.displayName} level ${def.requiredLevel} (highest: $highest)."
      }
    }

    val currentLoadout = state.loadouts[loadout].orEmpty().toMutableMap()
    currentLoadout[slot] = instanceId

    // Two-handed weapons disable incompatible Off Hand equipment
    if (slot == EquipmentSlot.MAIN_HAND && def.weaponClass?.isTwoHanded == true) {
      currentLoadout.remove(EquipmentSlot.OFF_HAND)
    }
    // Equipping Off Hand while holding a Two-Handed weapon removes the Two-Handed weapon
    if (slot == EquipmentSlot.OFF_HAND) {
      val mainId = currentLoadout[EquipmentSlot.MAIN_HAND]
      val mainDef = mainId?.let { state.inventory.equipment[it]?.itemId }?.let { ItemCatalog.get(it) }
      if (mainDef?.weaponClass?.isTwoHanded == true) {
        currentLoadout.remove(EquipmentSlot.MAIN_HAND)
      }
    }

    return state.copy(loadouts = state.loadouts + (loadout to currentLoadout)) to null
  }

  fun equipStackToRanged(state: GameState, itemId: String): Pair<GameState, String?> {
    val def = ItemCatalog.get(itemId) ?: return state to "Item not found."
    val slot = def.slot ?: return state to "Not equippable."
    if ((state.inventory.stacks[itemId] ?: 0L) <= 0L) return state to "None owned."
    def.requiredSkill?.let { reqSkill ->
      val highest = state.skills[reqSkill]?.highestLevel ?: 1
      if (highest < def.requiredLevel) {
        return state to "Requires ${reqSkill.displayName} level ${def.requiredLevel}."
      }
    }
    val currentLoadout = state.loadouts[LoadoutType.RANGED].orEmpty().toMutableMap()
    currentLoadout[slot] = itemId
    return state.copy(loadouts = state.loadouts + (LoadoutType.RANGED to currentLoadout)) to null
  }

  fun unequipSlot(state: GameState, loadout: LoadoutType, slot: EquipmentSlot): GameState {
    val map = state.loadouts[loadout].orEmpty().toMutableMap()
    map.remove(slot)
    return state.copy(loadouts = state.loadouts + (loadout to map))
  }

  private data class ScoredGearCandidate(
    val idOrInstance: String,
    val def: ItemDefinition,
    val score: Double,
    val rarityTier: Int,
    val enhancementLevel: Int,
    val isCurrentlyEquipped: Boolean,
  )

  /**
   * Computes a deterministic power score for an equipment item from its base stats,
   * rarity multipliers, and enhancement level for the target [loadout].
   */
  fun calculateGearScore(
    def: ItemDefinition,
    rarity: Rarity = Rarity.COMMON,
    enhancementLevel: Int = 0,
    loadout: LoadoutType = LoadoutType.MELEE,
  ): Double {
    val s = def.baseStats
    val totalMult = rarity.statMultiplier * BalanceConfig.enhancementMultiplier(enhancementLevel)
    val pctScale = rarity.percentBonusScale

    val avgDamage = ((s.minDamage + s.maxDamage) / 2.0) * totalMult
    val speedFactor = if (s.attackIntervalMs > 0L) 2400.0 / s.attackIntervalMs.toDouble() else 1.0
    val combatScore =
      avgDamage * speedFactor * 3.0 +
        (s.accuracy * totalMult) * 0.5 +
        (s.defense * totalMult) * 1.0 +
        (s.maxHpBonus * totalMult) * 0.4 +
        (s.critChancePct * pctScale) * 2.5 +
        (s.critDamagePct * pctScale) * 0.6 +
        (s.evasionPct * pctScale) * 2.0 +
        (s.damageReductionPct * pctScale) * 3.0 +
        (s.armorPenetrationPct * pctScale) * 1.8 +
        (s.lifestealPct * pctScale) * 3.0

    val skillingScore =
      (s.gatheringSpeedPct * 2.5 +
        s.gatheringYieldPct * 2.5 +
        s.gatheringSuccessPct * 2.0 +
        s.productionSpeedPct * 2.0 +
        s.rareFindPct * 2.5) * pctScale

    val primaryScore = if (loadout == LoadoutType.SKILLING) {
      skillingScore + combatScore * 0.05
    } else {
      combatScore + skillingScore * 0.1
    }
    return primaryScore + rarity.tier * 0.01
  }

  private fun isBetterCandidate(candidate: ScoredGearCandidate, current: ScoredGearCandidate?): Boolean {
    if (current == null) return true
    if (candidate.score != current.score) return candidate.score > current.score
    if (candidate.rarityTier != current.rarityTier) return candidate.rarityTier > current.rarityTier
    if (candidate.enhancementLevel != current.enhancementLevel) return candidate.enhancementLevel > current.enhancementLevel
    if (candidate.isCurrentlyEquipped != current.isCurrentlyEquipped) return candidate.isCurrentlyEquipped
    return candidate.idOrInstance < current.idOrInstance
  }

  /**
   * Calculates the highest-scoring eligible gear per slot for [loadout] based on
   * base stats, rarity, enhancement level, skill requirements, and 2H/Off-Hand trade-offs.
   */
  fun calculateBestGear(state: GameState, loadout: LoadoutType): Map<EquipmentSlot, String> {
    val currentLoadout = state.loadouts[loadout].orEmpty()
    val bestBySlot = mutableMapOf<EquipmentSlot, ScoredGearCandidate>()
    var bestOneHand: ScoredGearCandidate? = null
    var bestTwoHand: ScoredGearCandidate? = null

    fun meetsSkillRequirement(def: ItemDefinition): Boolean {
      val reqSkill = def.requiredSkill ?: return true
      val highest = state.skills[reqSkill]?.highestLevel ?: 1
      return highest >= def.requiredLevel
    }

    for ((instanceId, inst) in state.inventory.equipment) {
      if (instanceId in state.inventory.reservedEquipmentIds) continue
      val def = ItemCatalog.get(inst.itemId) ?: continue
      val slot = def.slot ?: continue
      if (loadout !in def.loadoutTags && def.loadoutTags.isNotEmpty()) continue
      if (!meetsSkillRequirement(def)) continue

      val candidate = ScoredGearCandidate(
        idOrInstance = instanceId,
        def = def,
        score = calculateGearScore(def, inst.rarity, inst.enhancementLevel, loadout),
        rarityTier = inst.rarity.tier,
        enhancementLevel = inst.enhancementLevel,
        isCurrentlyEquipped = currentLoadout[slot] == instanceId,
      )

      if (slot == EquipmentSlot.MAIN_HAND) {
        if (def.weaponClass?.isTwoHanded == true) {
          if (isBetterCandidate(candidate, bestTwoHand)) bestTwoHand = candidate
        } else {
          if (isBetterCandidate(candidate, bestOneHand)) bestOneHand = candidate
        }
      } else if (slot != EquipmentSlot.AMMUNITION) {
        if (isBetterCandidate(candidate, bestBySlot[slot])) {
          bestBySlot[slot] = candidate
        }
      }
    }

    // Consider stackable thrown weapons for Ranged Main Hand
    if (loadout == LoadoutType.RANGED) {
      for ((itemId, qty) in state.inventory.stacks) {
        if (qty <= 0L) continue
        val avail = qty - (state.inventory.reservedStacks[itemId] ?: 0L)
        if (avail <= 0L) continue
        val def = ItemCatalog.get(itemId) ?: continue
        if (def.slot != EquipmentSlot.MAIN_HAND || !def.stackable) continue
        if (LoadoutType.RANGED !in def.loadoutTags && def.loadoutTags.isNotEmpty()) continue
        if (!meetsSkillRequirement(def)) continue

        val candidate = ScoredGearCandidate(
          idOrInstance = itemId,
          def = def,
          score = calculateGearScore(def, Rarity.COMMON, 0, loadout),
          rarityTier = Rarity.COMMON.tier,
          enhancementLevel = 0,
          isCurrentlyEquipped = currentLoadout[EquipmentSlot.MAIN_HAND] == itemId,
        )
        if (def.weaponClass?.isTwoHanded == true) {
          if (isBetterCandidate(candidate, bestTwoHand)) bestTwoHand = candidate
        } else {
          if (isBetterCandidate(candidate, bestOneHand)) bestOneHand = candidate
        }
      }
    }

    val bestOffHand = bestBySlot.remove(EquipmentSlot.OFF_HAND)
    val oneHandTotal = (bestOneHand?.score ?: 0.0) + (bestOffHand?.score ?: 0.0)
    val twoHandTotal = bestTwoHand?.score ?: 0.0

    val result = mutableMapOf<EquipmentSlot, String>()
    for ((slot, cand) in bestBySlot) {
      result[slot] = cand.idOrInstance
    }

    val chosenMainHand = if (bestTwoHand != null && twoHandTotal > oneHandTotal) {
      result[EquipmentSlot.MAIN_HAND] = bestTwoHand.idOrInstance
      bestTwoHand
    } else {
      if (bestOneHand != null) {
        result[EquipmentSlot.MAIN_HAND] = bestOneHand.idOrInstance
      }
      if (bestOffHand != null) {
        result[EquipmentSlot.OFF_HAND] = bestOffHand.idOrInstance
      }
      bestOneHand
    }

    // Equip best compatible stackable ammunition for Ranged loadout
    if (loadout == LoadoutType.RANGED) {
      val requiredAmmo = chosenMainHand?.def?.weaponClass?.consumesAmmoType
      if (chosenMainHand == null || requiredAmmo == AmmoType.ARROW || requiredAmmo == AmmoType.BOLT) {
        var bestAmmo: ScoredGearCandidate? = null
        for ((itemId, qty) in state.inventory.stacks) {
          if (qty <= 0L) continue
          val avail = qty - (state.inventory.reservedStacks[itemId] ?: 0L)
          if (avail <= 0L) continue
          val def = ItemCatalog.get(itemId) ?: continue
          if (def.slot != EquipmentSlot.AMMUNITION) continue
          if (requiredAmmo != null && def.ammoType != requiredAmmo) continue
          if (!meetsSkillRequirement(def)) continue

          val candidate = ScoredGearCandidate(
            idOrInstance = itemId,
            def = def,
            score = calculateGearScore(def, Rarity.COMMON, 0, LoadoutType.RANGED),
            rarityTier = Rarity.COMMON.tier,
            enhancementLevel = 0,
            isCurrentlyEquipped = currentLoadout[EquipmentSlot.AMMUNITION] == itemId,
          )
          if (isBetterCandidate(candidate, bestAmmo)) {
            bestAmmo = candidate
          }
        }
        if (bestAmmo != null) {
          result[EquipmentSlot.AMMUNITION] = bestAmmo.idOrInstance
        }
      }
    }

    return result
  }

  /**
   * Automatically equips the best available gear for [loadout], or across all loadouts if null.
   */
  fun autoEquipBestGear(state: GameState, loadout: LoadoutType? = null): Pair<GameState, String> {
    val targetLoadouts = loadout?.let { listOf(it) } ?: LoadoutType.entries
    val nextLoadouts = state.loadouts.toMutableMap()
    var changedSlots = 0

    for (lt in targetLoadouts) {
      val prevMap = state.loadouts[lt].orEmpty()
      val bestMap = calculateBestGear(state, lt)
      if (bestMap.isEmpty()) continue

      val merged = prevMap.toMutableMap()
      // Clear Off Hand if Auto-Equip chose a two-handed weapon
      val mainHandId = bestMap[EquipmentSlot.MAIN_HAND]
      val mainHandDef = mainHandId?.let { state.inventory.equipment[it]?.itemId ?: it }?.let { ItemCatalog.get(it) }
      if (mainHandDef?.weaponClass?.isTwoHanded == true) {
        if (merged.remove(EquipmentSlot.OFF_HAND) != null) {
          changedSlots++
        }
      }
      for ((slot, id) in bestMap) {
        if (merged[slot] != id) {
          merged[slot] = id
          changedSlots++
        }
      }
      nextLoadouts[lt] = merged
    }

    if (changedSlots == 0) {
      return state to "Best eligible gear is already equipped."
    }
    val scopeLabel = loadout?.displayName ?: "all loadouts"
    return state.copy(loadouts = nextLoadouts) to
      "Auto-equipped $changedSlots best gear slot${if (changedSlots == 1) "" else "s"} across $scopeLabel!"
  }

  fun toggleLockEquipment(state: GameState, instanceId: String): GameState {
    val inst = state.inventory.equipment[instanceId] ?: return state
    val next = inst.copy(locked = !inst.locked)
    return state.copy(inventory = state.inventory.copy(equipment = state.inventory.equipment + (instanceId to next)))
  }

  fun sellEquipment(state: GameState, instanceId: String): Pair<GameState, String?> {
    val inst = state.inventory.equipment[instanceId] ?: return state to "Item not found."
    if (inst.locked) return state to "Item is locked."
    if (GameEngine.isEquipmentEquipped(state, instanceId)) return state to "Unequip item before selling."
    if (instanceId in state.inventory.reservedEquipmentIds) return state to "Item is reserved in Forge."
    val def = ItemCatalog.get(inst.itemId) ?: return state to "Invalid item."
    val price = (def.sellValue * inst.rarity.valueMultiplier * BalanceConfig.enhancementMultiplier(inst.enhancementLevel)).toLong().coerceAtLeast(1L)
    val nextEq = state.inventory.equipment.toMutableMap().apply { remove(instanceId) }
    return state.copy(
      gold = state.gold + price,
      inventory = state.inventory.copy(equipment = nextEq),
    ) to "Sold ${inst.rarity.displayName} ${def.name} for ${BalanceConfig.formatNumber(price)}g."
  }

  fun bulkSellUnprotectedEquipment(state: GameState, maxRarityTier: Int): Pair<GameState, String> {
    var totalGold = 0L
    var count = 0
    val remaining = mutableMapOf<String, EquipmentInstance>()
    state.inventory.equipment.forEach { (id, inst) ->
      val canSell = !inst.locked &&
        !GameEngine.isEquipmentEquipped(state, id) &&
        id !in state.inventory.reservedEquipmentIds &&
        inst.rarity.tier <= maxRarityTier
      if (canSell) {
        val def = ItemCatalog.get(inst.itemId)
        val price = ((def?.sellValue ?: 5L) * inst.rarity.valueMultiplier).toLong().coerceAtLeast(1L)
        totalGold += price
        count++
      } else {
        remaining[id] = inst
      }
    }
    return state.copy(
      gold = state.gold + totalGold,
      inventory = state.inventory.copy(equipment = remaining),
    ) to if (count > 0) "Bulk sold $count items for ${BalanceConfig.formatNumber(totalGold)}g." else "No unlocked unequipped items matched."
  }

  fun sellStackItem(state: GameState, itemId: String, quantity: Long): Pair<GameState, String?> {
    val def = ItemCatalog.get(itemId) ?: return state to "Item not found."
    val avail = GameEngine.availableStack(state, itemId)
    val qty = quantity.coerceIn(0L, avail)
    if (qty <= 0L) return state to "No unreserved items to sell."
    val next = GameEngine.consumeStackItem(state, itemId, qty) ?: return state to "Insufficient items."
    val gain = qty * def.sellValue
    return next.copy(gold = next.gold + gain) to "Sold ${qty}x ${def.name} for ${BalanceConfig.formatNumber(gain)}g."
  }

  fun drinkPotion(state: GameState, potionId: String, nowMs: Long): Pair<GameState, String?> {
    val def = ItemCatalog.get(potionId) ?: return state to "Potion not found."
    val spec = def.potionEffect ?: return state to "Not a potion."
    val next = GameEngine.consumeStackItem(state, potionId, 1L) ?: return state to "No ${def.name} in inventory."
    val stats = CombatCalculator.computeDerivedStats(next, LoadoutType.MELEE, nowMs)
    val healedHp = if (spec.flatHeal > 0) (next.currentHp + spec.flatHeal).coerceAtMost(stats.maxHp) else next.currentHp
    val newActive = next.activePotions.filterNot { it.effectType == spec.effectType } +
      ActivePotionState(potionId, spec.effectType, spec.strengthPct, nowMs + spec.durationSec * 1000L)
    return next.copy(currentHp = healedHp, activePotions = newActive) to "${def.name} active!"
  }

  fun activateBlessing(state: GameState, blessingId: String, nowMs: Long): Pair<GameState, String?> {
    val b = RecipeCatalog.prayerBlessings.find { it.id == blessingId } ?: return state to "Blessing not found."
    val prayerLvl = state.skills[SkillId.PRAYER]?.level ?: 1
    if (prayerLvl < b.requiredLevel) return state to "Requires Prayer level ${b.requiredLevel}."
    if (state.devotionPoints < b.devotionCost) return state to "Requires ${b.devotionCost} Devotion Points."
    val filtered = state.activeBlessings.filterNot { it.blessingId == blessingId }
    val nextBlessings = filtered + ActiveBlessingState(blessingId, nowMs + b.durationSec * 1000L)
    return state.copy(
      devotionPoints = state.devotionPoints - b.devotionCost,
      activeBlessings = nextBlessings,
    ) to "${b.name} activated!"
  }

  fun unlockRegion(state: GameState, regionId: String): Pair<GameState, String?> {
    if (regionId in state.unlockedRegions) return state to "Already unlocked."
    val region = WorldCatalog.getRegion(regionId) ?: return state to "Region not found."
    val combatLvl = BalanceConfig.combatLevel(state.skills.mapValues { it.value.level })
    if (combatLvl < region.requiredCombatLevel) {
      return state to "Requires Combat Level ${region.requiredCombatLevel} (current: $combatLvl)."
    }
    if (region.requiredPreviousBossId != null && region.requiredPreviousBossId !in state.defeatedBosses) {
      val bossName = WorldCatalog.getMonster(region.requiredPreviousBossId)?.name ?: "previous boss"
      return state to "Defeat $bossName first."
    }
    if (state.gold < region.unlockGoldCost) {
      return state to "Requires ${BalanceConfig.formatNumber(region.unlockGoldCost)} Gold."
    }
    val next = state.copy(
      gold = state.gold - region.unlockGoldCost,
      unlockedRegions = state.unlockedRegions + regionId,
    )
    return next to "${region.name} unlocked!"
  }

  fun claimQuest(state: GameState, questId: String, nowMs: Long): Pair<GameState, String?> {
    if (questId in state.claimedQuests) return state to "Already claimed."
    val q = WorldCatalog.quests.find { it.id == questId } ?: return state to "Quest not found."
    val prog = metricValue(state, q.metricKey)
    if (prog < q.targetAmount) return state to "Quest not yet completed ($prog/${q.targetAmount})."

    var cur = state.copy(
      gold = state.gold + q.rewardGold,
      claimedQuests = state.claimedQuests + questId,
    )
    if (q.rewardItemId != null && q.rewardItemQty > 0) {
      val itemDef = ItemCatalog.get(q.rewardItemId)
      if (itemDef != null) {
        if (itemDef.stackable) {
          cur = GameEngine.addStackItem(cur, itemDef.id, q.rewardItemQty.toLong())
        } else {
          repeat(q.rewardItemQty) {
            cur = GameEngine.addEquipmentInstance(cur, itemDef.id, Rarity.UNCOMMON).first
          }
        }
      }
    }
    if (q.rewardSkillXpSkill != null && q.rewardSkillXp > 0.0) {
      cur = GameEngine.grantSkillXp(cur, q.rewardSkillXpSkill, q.rewardSkillXp, nowMs).first
    }
    return cur to "Quest '${q.title}' claimed!"
  }

  fun claimAchievement(state: GameState, achievementId: String): Pair<GameState, String?> {
    if (achievementId in state.claimedAchievements) return state to "Already claimed."
    val ach = WorldCatalog.achievements.find { it.id == achievementId } ?: return state to "Achievement not found."
    val prog = metricValue(state, ach.metricKey)
    if (prog < ach.targetAmount) return state to "Requirement not yet met ($prog/${ach.targetAmount})."
    return state.copy(
      gold = state.gold + ach.rewardGold,
      activeTitle = ach.rewardTitle,
      claimedAchievements = state.claimedAchievements + achievementId,
    ) to "Achievement '${ach.title}' claimed! Title: ${ach.rewardTitle}"
  }

  fun metricValue(state: GameState, key: String): Long {
    return when (key) {
      "max_skill_level" -> state.skills.values.maxOfOrNull { it.highestLevel }?.toLong() ?: 1L
      "discovered_count" -> state.discoveredItemIds.size.toLong()
      "pets_owned" -> state.ownedPets.size.toLong()
      "regions_unlocked" -> state.unlockedRegions.size.toLong()
      "playtime_minutes" -> state.totalPlaytimeMs / 60_000L
      else -> state.metrics[key] ?: 0L
    }
  }

  fun buyPrestigeUpgrade(state: GameState, upgradeId: String): Pair<GameState, String?> {
    val spec = WorldCatalog.prestigeShopUpgrades.find { it.id == upgradeId } ?: return state to "Upgrade not found."
    val curLvl = state.prestigeShopLevels[upgradeId] ?: 0
    if (curLvl >= spec.maxLevel) return state to "Already at max level."
    val cost = spec.baseCost + curLvl * spec.costStep
    if (state.prestigePoints < cost) return state to "Requires $cost Prestige Points."
    return state.copy(
      prestigePoints = state.prestigePoints - cost,
      prestigeShopLevels = state.prestigeShopLevels + (upgradeId to (curLvl + 1)),
    ) to "Upgraded ${spec.name} to Lv ${curLvl + 1}!"
  }

  fun performAccountPrestige(state: GameState): Pair<GameState, String?> {
    val all130 = state.skills.values.all { it.level >= BalanceConfig.MAX_SKILL_LEVEL }
    val allPrestiged = state.skills.values.all { it.prestigeRank >= 1 }
    val allRegions = state.unlockedRegions.size >= WorldCatalog.regions.size
    val allBosses = WorldCatalog.regions.all { it.bossId in state.defeatedBosses }
    if (!all130 || !allPrestiged || !allRegions || !allBosses) {
      return state to "Requires all 15 skills at Lv 130, 1+ Prestige each, all 10 regions unlocked, and all 10 bosses defeated."
    }
    val resetSkills = state.skills.mapValues { (_, sp) ->
      sp.copy(xp = 0.0, level = 1)
    }
    return state.copy(
      accountPrestigeRank = state.accountPrestigeRank + 1,
      prestigePoints = state.prestigePoints + 50L,
      skills = resetSkills,
      primaryActivity = ActivePrimaryActivity(),
      combatLog = (listOf("ACCOUNT PRESTIGE ${state.accountPrestigeRank + 1} achieved! (+50 Prestige Points & +5% All Stats)") + state.combatLog).take(40),
    ) to "Account Prestige ${state.accountPrestigeRank + 1} completed!"
  }

  fun claimCollectionMilestone(state: GameState, countThreshold: Int): Pair<GameState, String?> {
    if (countThreshold in state.claimedCollectionMilestones) return state to "Milestone already claimed."
    if (state.discoveredItemIds.size < countThreshold) return state to "Discover $countThreshold items first."
    val goldReward = countThreshold * 50L
    return state.copy(
      gold = state.gold + goldReward,
      claimedCollectionMilestones = state.claimedCollectionMilestones + countThreshold,
    ) to "Collection Milestone ($countThreshold items) claimed! +${BalanceConfig.formatNumber(goldReward)}g"
  }

  fun contributeTownProject(state: GameState, projectId: String, nowMs: Long): Pair<GameState, String?> {
    val proj = WorldCatalog.townProjects.find { it.id == projectId } ?: return state to "Project not found."
    if (state.gold < proj.requiredGold) return state to "Need ${proj.requiredGold} Gold."
    val resAvail = GameEngine.availableStack(state, proj.requiredResourceId)
    if (resAvail < proj.requiredResourceQty) {
      val name = ItemCatalog.get(proj.requiredResourceId)?.name ?: proj.requiredResourceId
      return state to "Need ${proj.requiredResourceQty} $name."
    }
    val afterRes = GameEngine.consumeStackItem(state, proj.requiredResourceId, proj.requiredResourceQty)
      ?: return state to "Insufficient resources."
    val curExp = maxOf(nowMs, afterRes.townBuffExpiresAtMs[projectId] ?: 0L)
    return afterRes.copy(
      gold = afterRes.gold - proj.requiredGold,
      townBuffExpiresAtMs = afterRes.townBuffExpiresAtMs + (projectId to (curExp + proj.buffDurationSec * 1000L)),
    ) to "${proj.name} funded! Buff active for ${proj.buffDurationSec / 60}m."
  }

  fun buyHuntingShopItem(state: GameState, itemId: String, costPoints: Long): Pair<GameState, String?> {
    if (state.huntingPoints < costPoints) return state to "Requires $costPoints Hunting Points."
    val def = ItemCatalog.get(itemId) ?: return state to "Item not found."
    val next = state.copy(huntingPoints = state.huntingPoints - costPoints)
    val finalState = if (def.stackable) {
      GameEngine.addStackItem(next, itemId, 20L)
    } else {
      GameEngine.addEquipmentInstance(next, itemId, Rarity.RARE).first
    }
    return finalState to "Purchased ${def.name}!"
  }

  fun unlockPatronPassWithGold(state: GameState, goldCost: Long = 25_000L): Pair<GameState, String?> {
    if (state.adState.patronPassUnlocked) return state to "Patron Pass already active."
    if (state.gold < goldCost) return state to "Requires ${BalanceConfig.formatNumber(goldCost)} Gold."
    return state.copy(
      gold = state.gold - goldCost,
      adState = state.adState.copy(patronPassUnlocked = true),
    ) to "Obsidian Crown Patron Pass unlocked! All Rewarded Boons activate instantaneously."
  }

  fun buySupplyItem(state: GameState, itemId: String, qty: Long, unitPrice: Long): Pair<GameState, String?> {
    if (qty <= 0L) return state to "Quantity must be positive."
    val def = ItemCatalog.get(itemId) ?: return state to "Item not found."
    val totalCost = qty * unitPrice
    if (state.gold < totalCost) return state to "Requires ${BalanceConfig.formatNumber(totalCost)} Gold."
    val next = GameEngine.addStackItem(state.copy(gold = state.gold - totalCost), itemId, qty)
    return next to "Bought ${qty}x ${def.name} for ${BalanceConfig.formatNumber(totalCost)}g."
  }

  fun openTreasureChest(state: GameState, chestId: String): Triple<GameState, Map<String, Long>, String?> {
    val def = ItemCatalog.get(chestId) ?: return Triple(state, emptyMap(), "Chest not found.")
    val afterConsume = GameEngine.consumeStackItem(state, chestId, 1L)
      ?: return Triple(state, emptyMap(), "No ${def.name} in inventory.")
    val pool = if (chestId == "old_chest") {
      listOf("quartz", "pearl", "sapphire", "bait", "crystal_shard")
    } else {
      listOf("quartz", "ruby", "sapphire", "emerald", "diamond", "crystal_shard")
    }
    var cur = afterConsume
    val rewards = linkedMapOf<String, Long>()
    val picks = if (chestId == "old_chest") 3 else 4
    repeat(picks) {
      val item = pool.random()
      val amt = if (item == "bait") 10L else 1L
      cur = GameEngine.addStackItem(cur, item, amt)
      rewards[item] = (rewards[item] ?: 0L) + amt
    }
    return Triple(cur, rewards, null)
  }
}
