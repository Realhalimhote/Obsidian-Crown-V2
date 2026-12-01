package com.example.game.engine

import com.example.game.ads.AdUnitConfig
import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.RecipeCatalog
import com.example.game.data.WorldCatalog
import com.example.game.model.*
import kotlin.math.floor

object CombatCalculator {

  private val blessingsById: Map<String, PrayerBlessing> by lazy {
    RecipeCatalog.prayerBlessings.associateBy { it.id }
  }
  private val shopUpgradesById: Map<String, PrestigeShopUpgrade> by lazy {
    WorldCatalog.prestigeShopUpgrades.associateBy { it.id }
  }
  private val townProjectsById: Map<String, TownProjectDefinition> by lazy {
    WorldCatalog.townProjects.associateBy { it.id }
  }

  fun getWeather(nowMs: Long): WeatherType {
    // Deterministic 2-hour weather cycle
    val idx = ((nowMs / (2L * 60L * 60L * 1000L)) % WeatherType.entries.size).toInt().coerceAtLeast(0)
    return WeatherType.entries[idx]
  }

  fun getSeason(nowMs: Long): SeasonType {
    // Deterministic 7-day seasonal cycle
    val idx = ((nowMs / (7L * 24L * 60L * 60L * 1000L)) % SeasonType.entries.size).toInt().coerceAtLeast(0)
    return SeasonType.entries[idx]
  }

  fun computeDerivedStats(
    state: GameState,
    loadoutType: LoadoutType,
    nowMs: Long,
    adConfig: AdUnitConfig = AdUnitConfig(),
  ): DerivedPlayerStats {
    val atkLvl = state.skills[SkillId.ATTACK]?.level ?: 1
    val strLvl = state.skills[SkillId.STRENGTH]?.level ?: 1
    val defLvl = state.skills[SkillId.DEFENSE]?.level ?: 1
    val rngLvl = state.skills[SkillId.RANGED]?.level ?: 1

    val equippedMap = state.loadouts[loadoutType].orEmpty()
    val mainHandInst = equippedMap[EquipmentSlot.MAIN_HAND]?.let { state.inventory.equipment[it] }
    val mainHandDef = mainHandInst?.itemId?.let { ItemCatalog.get(it) }
    val isTwoHanded = mainHandDef?.weaponClass?.isTwoHanded == true

    var eqMinDmg = 0
    var eqMaxDmg = 0
    var eqAcc = 0
    var eqDef = 0
    var eqHp = 0
    var eqCrit = 0.0
    var eqCritDmg = 0.0
    var eqEvasion = 0.0
    var eqDr = 0.0
    var eqArmorPen = 0.0
    var eqLifesteal = 0.0
    var eqGatherSpeed = 0.0
    var eqGatherYield = 0.0
    var eqProdSpeed = 0.0
    var eqRareFind = 0.0
    var weaponInterval = 2400L

    equippedMap.forEach { (slot, idOrInstance) ->
      if (slot == EquipmentSlot.OFF_HAND && isTwoHanded) return@forEach

      if (slot == EquipmentSlot.AMMUNITION) {
        // Only apply ammo stats if ranged weapon matches ammo type
        val ammoDef = ItemCatalog.get(idOrInstance)
        val requiredAmmo = mainHandDef?.weaponClass?.consumesAmmoType
        if (ammoDef != null && requiredAmmo != null && ammoDef.ammoType == requiredAmmo &&
          (state.inventory.stacks[idOrInstance] ?: 0L) > 0L
        ) {
          eqMinDmg += ammoDef.baseStats.minDamage
          eqMaxDmg += ammoDef.baseStats.maxDamage
          eqAcc += ammoDef.baseStats.accuracy
          eqArmorPen += ammoDef.baseStats.armorPenetrationPct
        }
        return@forEach
      }

      // Stackable thrown weapon or EquipmentInstance
      val inst = state.inventory.equipment[idOrInstance]
      val def = if (inst != null) ItemCatalog.get(inst.itemId) else ItemCatalog.get(idOrInstance)
      if (def != null) {
        val rarityMult = inst?.rarity?.statMultiplier ?: 1.0
        val pctScale = inst?.rarity?.percentBonusScale ?: 1.0
        val enhMult = BalanceConfig.enhancementMultiplier(inst?.enhancementLevel ?: 0)
        val totalMult = rarityMult * enhMult

        eqMinDmg += floor(def.baseStats.minDamage * totalMult).toInt()
        eqMaxDmg += floor(def.baseStats.maxDamage * totalMult).toInt()
        eqAcc += floor(def.baseStats.accuracy * totalMult).toInt()
        eqDef += floor(def.baseStats.defense * totalMult).toInt()
        eqHp += floor(def.baseStats.maxHpBonus * totalMult).toInt()
        eqCrit += def.baseStats.critChancePct * pctScale
        eqCritDmg += def.baseStats.critDamagePct * pctScale
        eqEvasion += def.baseStats.evasionPct * pctScale
        eqDr += def.baseStats.damageReductionPct * pctScale
        eqArmorPen += def.baseStats.armorPenetrationPct * pctScale
        eqLifesteal += def.baseStats.lifestealPct * pctScale
        eqGatherSpeed += def.baseStats.gatheringSpeedPct * pctScale
        eqGatherYield += def.baseStats.gatheringYieldPct * pctScale
        eqProdSpeed += def.baseStats.productionSpeedPct * pctScale
        eqRareFind += def.baseStats.rareFindPct * pctScale

        if (slot == EquipmentSlot.MAIN_HAND && def.baseStats.attackIntervalMs > 0L) {
          weaponInterval = def.baseStats.attackIntervalMs
        }
      }
    }

    // Active Potions (zero-allocation scan)
    fun potionPct(type: PotionEffectType): Double {
      var best = 0.0
      for (p in state.activePotions) {
        if (p.effectType == type && p.expiresAtMs > nowMs && p.strengthPct > best) {
          best = p.strengthPct
        }
      }
      return best
    }

    // Active Blessings (zero-allocation scan)
    fun blessingPct(statKey: String): Double {
      var sum = 0.0
      for (ab in state.activeBlessings) {
        if (ab.expiresAtMs > nowMs) {
          val def = blessingsById[ab.blessingId]
          if (def != null && def.statKey == statKey) sum += def.bonusPct
        }
      }
      return sum
    }

    // Prestige Shop Upgrades
    fun shopBonus(id: String): Double {
      val lvl = state.prestigeShopLevels[id] ?: return 0.0
      if (lvl <= 0) return 0.0
      val spec = shopUpgradesById[id] ?: return 0.0
      return lvl * spec.bonusPerLevelPct
    }

    // Collection milestones bonus (every 10 discovered items grants +2% combat & skilling)
    val collectionTier = state.discoveredItemIds.size / 10
    val collectionBonusPct = collectionTier * 2.0

    // Achievements permanent bonuses (zero-allocation scan)
    fun achBonus(key: String): Double {
      if (state.claimedAchievements.isEmpty()) return 0.0
      var sum = 0.0
      for (ach in WorldCatalog.achievements) {
        if (ach.bonusKey == key && ach.id in state.claimedAchievements) {
          sum += ach.bonusPct
        }
      }
      return sum
    }

    // Active Pet bonus
    val pet = state.activePetId?.let { WorldCatalog.getPet(it) }
    val petRank = state.activePetId?.let { state.ownedPets[it] ?: 1 } ?: 0
    val petFactor = 1.0 + (petRank - 1).coerceAtLeast(0) * 0.25
    val petBonus = if (pet != null) pet.baseBonusPct * petFactor else 0.0

    // Account Prestige bonus (+5% all-around per account prestige rank)
    val acctPrestigePct = state.accountPrestigeRank * 5.0

    // Town Hall active buffs
    fun townBuff(id: String): Double {
      val exp = state.townBuffExpiresAtMs[id] ?: 0L
      if (exp <= nowMs) return 0.0
      return townProjectsById[id]?.bonusPct ?: 0.0
    }

    // Weather & Season
    val weather = getWeather(nowMs)
    val season = getSeason(nowMs)

    // Ad Boosts
    val adGatherSpeed = if (state.adState.gatheringBoostExpiresAtMs > nowMs) adConfig.gatheringSpeedBonusPct else 0.0
    val adLuck = if (state.adState.luckTonicExpiresAtMs > nowMs) adConfig.luckBonusPct else 0.0
    val adGold = if (state.adState.luckTonicExpiresAtMs > nowMs) adConfig.goldBonusPct else 0.0

    // Aggregate bonuses
    val hpMult = 1.0 + (shopBonus("p_max_hp") + achBonus("hp") + collectionBonusPct + acctPrestigePct +
      if (pet?.bonusType == "combat_defense") petBonus else 0.0) / 100.0
    val maxHp = floor((BalanceConfig.BASE_PLAYER_HP + defLvl * BalanceConfig.HP_PER_DEFENSE_LEVEL + eqHp) * hpMult).toInt().coerceAtLeast(100)

    val atkPrestigeEff = BalanceConfig.prestigeEfficiencyBonusPct(state.skills[SkillId.ATTACK]?.prestigeRank ?: 0)
    val strPrestigeEff = BalanceConfig.prestigeEfficiencyBonusPct(state.skills[SkillId.STRENGTH]?.prestigeRank ?: 0)
    val defPrestigeEff = BalanceConfig.prestigeEfficiencyBonusPct(state.skills[SkillId.DEFENSE]?.prestigeRank ?: 0)
    val rngPrestigeEff = BalanceConfig.prestigeEfficiencyBonusPct(state.skills[SkillId.RANGED]?.prestigeRank ?: 0)

    val weatherAccMod = if (weather == WeatherType.FOG) -8.0 else 0.0

    val baseAcc = if (loadoutType == LoadoutType.RANGED) {
      10 + rngLvl * 3 + eqAcc
    } else {
      10 + atkLvl * 3 + eqAcc
    }
    val accMult = 1.0 + (potionPct(if (loadoutType == LoadoutType.RANGED) PotionEffectType.RANGED else PotionEffectType.ATTACK) +
      blessingPct("accuracy") + weatherAccMod +
      (if (loadoutType == LoadoutType.RANGED) rngPrestigeEff else atkPrestigeEff) +
      (if (pet?.bonusType == "combat_accuracy_crit") petBonus else 0.0) + acctPrestigePct) / 100.0
    val accuracy = floor(baseAcc * accMult).toInt().coerceAtLeast(5)

    val skillBaseDmg = if (loadoutType == LoadoutType.RANGED) {
      2 + (rngLvl * 1.15).toInt()
    } else {
      2 + (strLvl * 1.15).toInt()
    }
    val dmgBonusPct = potionPct(if (loadoutType == LoadoutType.RANGED) PotionEffectType.RANGED else PotionEffectType.STRENGTH) +
      blessingPct("damage") + shopBonus("p_damage") + achBonus("damage") + collectionBonusPct + acctPrestigePct +
      (if (loadoutType == LoadoutType.RANGED) rngPrestigeEff else strPrestigeEff) +
      (if (pet?.bonusType == "combat_damage_luck") petBonus else 0.0)
    val dmgMult = 1.0 + dmgBonusPct / 100.0

    val minDamage = floor((skillBaseDmg * 0.45 + eqMinDmg) * dmgMult).toInt().coerceAtLeast(1)
    val maxDamage = floor((skillBaseDmg + eqMaxDmg + 2) * dmgMult).toInt().coerceAtLeast(minDamage + 1)

    val defMult = 1.0 + (potionPct(PotionEffectType.DEFENSE) + blessingPct("defense") + shopBonus("p_defense") +
      defPrestigeEff + collectionBonusPct + acctPrestigePct) / 100.0
    val defense = floor((defLvl * 2 + eqDef) * defMult).toInt().coerceAtLeast(2)

    val critChance = (5.0 + eqCrit + if (pet?.bonusType == "combat_accuracy_crit") petBonus * 0.7 else 0.0).coerceIn(2.0, 65.0)
    val critDamage = (150.0 + eqCritDmg).coerceIn(150.0, 320.0)
    val evasion = (2.0 + defLvl * 0.15 + eqEvasion).coerceIn(1.0, 50.0)
    val dr = (eqDr + if (pet?.bonusType == "combat_defense") petBonus * 0.6 else 0.0).coerceIn(0.0, 55.0)
    val armorPen = eqArmorPen.coerceIn(0.0, 75.0)
    val lifesteal = eqLifesteal.coerceIn(0.0, 20.0)

    val gatheringSpeedBonus = eqGatherSpeed + shopBonus("p_gathering") + blessingPct("gathering") +
      achBonus("gathering") + collectionBonusPct + acctPrestigePct + townBuff("town_gather") + adGatherSpeed +
      (if (weather == WeatherType.CLEAR) 10.0 else 0.0)
    val gatheringYieldBonus = eqGatherYield + achBonus("yield") + townBuff("town_gather") +
      (if (season == SeasonType.AUTUMN) 10.0 else 0.0) +
      (if (season == SeasonType.SPRING) 10.0 else 0.0)
    val productionSpeedBonus = eqProdSpeed + shopBonus("p_production") + achBonus("production") +
      collectionBonusPct + acctPrestigePct + townBuff("town_prod") + adGatherSpeed +
      (if (season == SeasonType.SUMMER) 10.0 else 0.0)
    val xpBonus = potionPct(PotionEffectType.EXPERIENCE) + blessingPct("xp") + shopBonus("p_global_xp") +
      achBonus("xp") + acctPrestigePct + townBuff("town_xp")
    val goldBonus = blessingPct("gold") + achBonus("gold") + townBuff("town_luck") + adGold +
      (if (pet?.bonusType == "thieving_gold") petBonus else 0.0)
    val rareFindBonus = eqRareFind + potionPct(PotionEffectType.LUCK) + blessingPct("luck") +
      shopBonus("p_discovery") + achBonus("luck") + townBuff("town_luck") + adLuck +
      (if (season == SeasonType.WINTER) 15.0 else 0.0) +
      (if (pet?.bonusType == "combat_damage_luck") petBonus else 0.0)

    return DerivedPlayerStats(
      maxHp = maxHp,
      attackLevel = atkLvl,
      strengthLevel = strLvl,
      defenseLevel = defLvl,
      rangedLevel = rngLvl,
      accuracy = accuracy,
      minDamage = minDamage,
      maxDamage = maxDamage,
      attackIntervalMs = weaponInterval.coerceIn(1200L, 4000L),
      defense = defense,
      critChancePct = critChance,
      critDamagePct = critDamage,
      evasionPct = evasion,
      lifestealPct = lifesteal,
      damageReductionPct = dr,
      armorPenetrationPct = armorPen,
      gatheringSpeedBonusPct = gatheringSpeedBonus,
      gatheringYieldBonusPct = gatheringYieldBonus,
      productionSpeedBonusPct = productionSpeedBonus,
      xpBonusPct = xpBonus,
      goldBonusPct = goldBonus,
      rareFindBonusPct = rareFindBonus,
    )
  }
}
