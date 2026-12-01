package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ads.AdRewardType
import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.WorldCatalog
import com.example.game.engine.CombatCalculator
import com.example.game.model.*
import com.example.game.ui.GameViewModel
import com.example.game.ui.components.PixelSprite
import com.example.game.ui.components.WeatherCitadelStrip
import com.example.game.ui.components.findActivity
import com.example.ui.theme.*

private enum class CombatTab(val title: String) {
  BATTLE("Battle"),
  ENEMIES("Zones"),
  HUNTING("Hunting"),
  MASTERY("Mastery"),
  TRIALS("Trials"),
}

@Composable
fun CombatScreen(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
) {
  var tab by remember { mutableStateOf(CombatTab.BATTLE) }
  var selectedRegionId by remember { mutableStateOf(state.unlockedRegions.lastOrNull() ?: "farm") }

  Column(modifier = Modifier.fillMaxSize()) {
    ScrollableTabRow(
      selectedTabIndex = tab.ordinal,
      containerColor = BgSurface,
      contentColor = AccentPurple,
      edgePadding = 8.dp,
    ) {
      CombatTab.entries.forEach { t ->
        Tab(
          selected = tab == t,
          onClick = { tab = t },
          text = {
            Text(
              text = t.title,
              style = MaterialTheme.typography.labelLarge,
              color = if (tab == t) TextPrimary else TextSecondary,
            )
          },
          modifier = Modifier.testTag("combat_tab_${t.name.lowercase()}"),
        )
      }
    }
    HorizontalDivider(color = BorderSubtle)

    when (tab) {
      CombatTab.BATTLE -> BattleTabView(
        state = state,
        nowMs = nowMs,
        viewModel = viewModel,
        selectedRegionId = selectedRegionId,
        onSelectRegion = { selectedRegionId = it },
      )
      CombatTab.ENEMIES -> EnemyPickerView(state, selectedRegionId, { selectedRegionId = it }, { monsterId ->
        viewModel.startCombat(monsterId)
        tab = CombatTab.BATTLE
      }, viewModel)
      CombatTab.HUNTING -> HuntingTabView(state, viewModel) { monsterId, stars ->
        viewModel.startCombat(monsterId, isHunting = true, huntStars = stars)
        tab = CombatTab.BATTLE
      }
      CombatTab.MASTERY -> MonsterMasteryView(state)
      CombatTab.TRIALS -> RealmTrialsView(state) { monsterId ->
        viewModel.startCombat(monsterId, isRealmBoss = true)
        tab = CombatTab.BATTLE
      }
    }
  }
}

@Composable
private fun BattleTabView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  selectedRegionId: String,
  onSelectRegion: (String) -> Unit,
) {
  val activity = LocalContext.current.findActivity()
  val style = state.automation.preferredStyle
  val loadout = if (style == CombatStyle.RANGED) LoadoutType.RANGED else LoadoutType.MELEE
  val weather = CombatCalculator.getWeather(nowMs)
  val season = CombatCalculator.getSeason(nowMs)
  val hasGatherAdBoost = state.adState.gatheringBoostExpiresAtMs > nowMs
  val hasLuckAdBoost = state.adState.luckTonicExpiresAtMs > nowMs
  val stats = remember(
    loadout,
    state.skills,
    state.loadouts,
    state.inventory.equipment,
    state.inventory.stacks,
    state.activePotions,
    state.activeBlessings,
    state.prestigeShopLevels,
    state.discoveredItemIds.size,
    state.claimedAchievements,
    state.activePetId,
    state.ownedPets,
    state.accountPrestigeRank,
    state.townBuffExpiresAtMs,
    hasGatherAdBoost,
    hasLuckAdBoost,
    weather,
    season,
  ) {
    CombatCalculator.computeDerivedStats(state, loadout, nowMs)
  }
  val isFighting = state.primaryActivity.type == PrimaryActivityType.COMBAT || state.primaryActivity.type == PrimaryActivityType.HUNTING
  val enc = state.combatEncounter
  val activeMonster = WorldCatalog.getMonster(enc.monsterId)
  val inRecovery = state.recoveryUntilMs > nowMs
  var expandedMonsterId by remember { mutableStateOf<String?>(enc.monsterId.ifBlank { "hen" }) }
  var showMoreStats by remember { mutableStateOf(false) }

  val cookedFoods = remember(state.inventory.stacks) {
    state.inventory.stacks.entries
      .filter { (id, qty) -> qty > 0L && (ItemCatalog.get(id)?.healAmount ?: 0) > 0 }
      .mapNotNull { ItemCatalog.get(it.key) }
  }
  val potionsOwned = remember(state.inventory.stacks) {
    state.inventory.stacks.entries
      .filter { (id, qty) -> qty > 0L && ItemCatalog.get(id)?.category == ItemCategory.POTIONS }
      .mapNotNull { ItemCatalog.get(it.key) }
  }
  val currentRegion = WorldCatalog.getRegion(selectedRegionId) ?: WorldCatalog.regions.first()
  val regionMonsters = remember(currentRegion.id) { currentRegion.monsterIds.mapNotNull { WorldCatalog.getMonster(it) } }
  val unlockedRegions = remember(state.unlockedRegions) { WorldCatalog.regions.filter { it.id in state.unlockedRegions } }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
  ) {
    // 1. Compact 6-Stat Bar (Screenshot 6 — Strictly Melee & Ranged stats, NO Magic)
    item {
      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { showMoreStats = !showMoreStats },
      ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            CombatStatChip("ATK", stats.attackLevel.toString(), AccentDanger)
            CombatStatChip("STR", stats.strengthLevel.toString(), AccentAmber)
            CombatStatChip("DEF", stats.defenseLevel.toString(), AccentXp)
            CombatStatChip("RNG", stats.rangedLevel.toString(), AccentSuccess)
            CombatStatChip("LS", "${stats.lifestealPct.toInt()}%", AccentPurple)
            CombatStatChip("DR", "${stats.damageReductionPct.toInt()}%", TextPrimary)
          }
          if (showMoreStats) {
            HorizontalDivider(color = BorderSubtle)
            Text(
              text = "Dmg: ${stats.minDamage}-${stats.maxDamage} • Acc: ${stats.accuracy} • Crit: ${String.format("%.1f%%", stats.critChancePct)} • Evasion: ${String.format("%.1f%%", stats.evasionPct)} • Pen: ${String.format("%.1f%%", stats.armorPenetrationPct)}",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
        }
      }
    }

    // 2. Combat Style & XP Focus (kept near top for instant access & testTag accessibility)
    item {
      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("COMBAT STYLE", fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CombatStyle.entries.forEach { s ->
                val selected = style == s
                FilterChip(
                  selected = selected,
                  onClick = { viewModel.updateAutomation { it.copy(preferredStyle = s) } },
                  label = { Text(s.displayName, fontSize = 12.sp) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentPurple.copy(alpha = 0.22f),
                    selectedLabelColor = AccentPurple,
                    containerColor = BgInset,
                    labelColor = TextSecondary,
                  ),
                  modifier = Modifier.testTag("combat_style_${s.name.lowercase()}"),
                )
              }
            }
          }

          if (style == CombatStyle.MELEE) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(MeleeTrainingFocus.entries, key = { it.name }) { focus ->
                FilterChip(
                  selected = state.automation.meleeFocus == focus,
                  onClick = { viewModel.updateAutomation { it.copy(meleeFocus = focus) } },
                  label = { Text(focus.displayName, fontSize = 11.sp) },
                )
              }
            }
          } else {
            val ammoId = state.loadouts[LoadoutType.RANGED]?.get(EquipmentSlot.AMMUNITION)
            val ammoQty = ammoId?.let { state.inventory.stacks[it] ?: 0L } ?: 0L
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Ammo: ${ammoId?.let { ItemCatalog.get(it)?.name } ?: "None"} ($ammoQty)",
                style = MaterialTheme.typography.labelSmall,
                color = if (ammoQty > 0L) AccentXp else AccentDanger,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RangedTrainingFocus.entries.forEach { focus ->
                  FilterChip(
                    selected = state.automation.rangedFocus == focus,
                    onClick = { viewModel.updateAutomation { it.copy(rangedFocus = focus) } },
                    label = { Text(focus.displayName, fontSize = 11.sp) },
                  )
                }
              }
            }
          }

          // Side-by-side Autofight & Autoeat buttons (Screenshot 6)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            val autoFightOn = state.automation.autoRepeat
            OutlinedButton(
              onClick = { viewModel.updateAutomation { it.copy(autoRepeat = !it.autoRepeat) } },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (autoFightOn) AccentSuccess else BorderSubtle),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (autoFightOn) AccentSuccess.copy(alpha = 0.12f) else BgInset,
                contentColor = if (autoFightOn) AccentSuccess else TextSecondary,
              ),
              modifier = Modifier.weight(1f).height(36.dp),
              contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
              Text(if (autoFightOn) "Autofight: ON" else "Autofight: OFF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            val autoEatOn = state.automation.autoHeal
            OutlinedButton(
              onClick = { viewModel.updateAutomation { it.copy(autoHeal = !it.autoHeal) } },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (autoEatOn) AccentSuccess else BorderSubtle),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (autoEatOn) AccentSuccess.copy(alpha = 0.12f) else BgInset,
                contentColor = if (autoEatOn) AccentSuccess else TextSecondary,
              ),
              modifier = Modifier.weight(1f).height(36.dp),
              contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
              Text(if (autoEatOn) "Autoeat: ON" else "Autoeat: OFF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
          }

          // Eat at slider + Food quick strip
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Eat at ${state.automation.healThresholdPct}%",
              style = TabularTextStyle.copy(fontSize = 11.sp),
              color = TextSecondary,
            )
            Slider(
              value = state.automation.healThresholdPct.toFloat(),
              onValueChange = { pct -> viewModel.updateAutomation { it.copy(healThresholdPct = pct.toInt()) } },
              valueRange = 20f..85f,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = { viewModel.eatFoodNow() },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentSuccess),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
              modifier = Modifier.height(30.dp).testTag("eat_food_btn"),
            ) {
              Text("Eat", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }

          if (cookedFoods.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(cookedFoods, key = { it.id }) { food ->
                val qty = state.inventory.stacks[food.id] ?: 0L
                val selected = state.automation.equippedFoodId == food.id
                Surface(
                  color = if (selected) AccentSuccess.copy(alpha = 0.15f) else BgInset,
                  shape = RoundedCornerShape(6.dp),
                  border = BorderStroke(1.dp, if (selected) AccentSuccess else BorderSubtle),
                  modifier = Modifier.clickable { viewModel.updateAutomation { it.copy(equippedFoodId = food.id) } },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    PixelSprite(food.spriteKey, size = 16.dp)
                    Text(
                      text = "${food.name.removePrefix("Cooked ")} (+${food.healAmount}) x$qty",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (selected) AccentSuccess else TextPrimary,
                    )
                  }
                }
              }
            }
          } else {
            Text(
              text = "No cooked food equipped. Cook fish or meat to enable Autoeat.",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }

          if (potionsOwned.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(potionsOwned, key = { it.id }) { pot ->
                val qty = state.inventory.stacks[pot.id] ?: 0L
                OutlinedButton(
                  onClick = { viewModel.drinkPotion(pot.id) },
                  shape = RoundedCornerShape(6.dp),
                  border = BorderStroke(1.dp, AccentXp.copy(alpha = 0.6f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentXp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                  modifier = Modifier.height(28.dp),
                ) {
                  Text("Drink ${pot.name.removeSuffix(" Potion")} ($qty)", fontSize = 11.sp)
                }
              }
            }
          }
        }
      }
    }

    // 3. Recovery Banner (Extra Life Rewarded Boon)
    if (inRecovery) {
      val remSec = ((state.recoveryUntilMs - nowMs + 999L) / 1000L).coerceAtLeast(1L)
      item {
        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AccentDanger),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Defeated — Recovering (${remSec}s)", style = MaterialTheme.typography.titleMedium, color = AccentDanger)
            Text("All prior loot and experience were retained.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            OutlinedButton(
              onClick = { viewModel.requestOptInRewardedAd(AdRewardType.EXTRA_LIFE_REVIVE, activity) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentGold),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
              modifier = Modifier.fillMaxWidth().testTag("extra_life_ad_btn"),
            ) {
              Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Extra Life Revive (50% HP)")
            }
          }
        }
      }
    }

    // 4. Live Combat Arena Card (shown prominently when fighting or when an enemy is targeted)
    if (isFighting && activeMonster != null) {
      item {
        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AccentDanger),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${state.playerName} (${style.displayName})", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                val hpFrac = (state.currentHp.toFloat() / stats.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                Text("HP: ${state.currentHp} / ${stats.maxHp}", style = TabularTextStyle.copy(fontSize = 11.sp), color = AccentSuccess)
                LinearProgressIndicator(
                  progress = { hpFrac },
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(3.dp)),
                  color = AccentSuccess,
                  trackColor = BgPrimary,
                )
                val pAtkProg = if (stats.attackIntervalMs > 0L) (enc.playerAttackElapsedMs.toFloat() / stats.attackIntervalMs).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                  progress = { pAtkProg },
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                  color = AccentXp,
                  trackColor = BgPrimary,
                )
              }

              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("${activeMonster.name} Lv ${activeMonster.level}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                  PixelSprite(activeMonster.spriteKey, size = 26.dp)
                }
                val eHpFrac = (enc.enemyCurrentHp.toFloat() / enc.enemyMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                Text("HP: ${enc.enemyCurrentHp} / ${enc.enemyMaxHp}", style = TabularTextStyle.copy(fontSize = 11.sp), color = AccentDanger)
                LinearProgressIndicator(
                  progress = { eHpFrac },
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(3.dp)),
                  color = AccentDanger,
                  trackColor = BgPrimary,
                )
                val eAtkProg = if (activeMonster.attackIntervalMs > 0L) (enc.enemyAttackElapsedMs.toFloat() / activeMonster.attackIntervalMs).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                  progress = { eAtkProg },
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                  color = AccentAmber,
                  trackColor = BgPrimary,
                )
              }
            }

            OutlinedButton(
              onClick = { viewModel.stopPrimaryActivity() },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentDanger),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentDanger),
              modifier = Modifier.fillMaxWidth().height(38.dp).testTag("stop_combat_btn"),
            ) {
              Text("Flee / Stop (${enc.killsThisSession} kills)", fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }

    // 5. Weather & Citadel Efficiency Strip
    item {
      WeatherCitadelStrip(state = state, nowMs = nowMs)
    }

    // 6. Zone Switcher & MONSTERS Header (Screenshot 6)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "MONSTERS — ${currentRegion.name.uppercase()}",
            fontSize = 11.sp,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextSecondary,
          )
          Text(
            text = "Tap to expand drops",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(unlockedRegions, key = { it.id }) { reg ->
            FilterChip(
              selected = reg.id == currentRegion.id,
              onClick = { onSelectRegion(reg.id) },
              label = { Text(reg.name, fontSize = 12.sp) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = AccentDanger.copy(alpha = 0.18f),
                selectedLabelColor = AccentDanger,
                containerColor = BgSurface,
                labelColor = TextSecondary,
              ),
            )
          }
        }
      }
    }

    // 7. Crimson-bordered Monster Cards (Screenshot 6)
    items(regionMonsters, key = { it.id }) { monster ->
      val isThisTarget = isFighting && enc.monsterId == monster.id
      val expanded = expandedMonsterId == monster.id || isThisTarget
      val kills = state.monsterKills[monster.id] ?: 0L
      val masteryTier = masteryRomanTier(kills)
      val masteryBonus = BalanceConfig.computeMonsterMasteryBonusPct(kills)

      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
          width = if (isThisTarget) 1.5.dp else 1.dp,
          color = if (isThisTarget || monster.isBoss) AccentDanger.copy(alpha = 0.78f) else AccentDanger.copy(alpha = 0.38f),
        ),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { expandedMonsterId = if (expandedMonsterId == monster.id) null else monster.id },
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(BgInset),
              contentAlignment = Alignment.Center,
            ) {
              PixelSprite(monster.spriteKey, size = 30.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(monster.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                if (masteryTier != null) {
                  Surface(
                    color = AccentPurple.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, AccentPurple.copy(alpha = 0.45f)),
                  ) {
                    Text(
                      text = masteryTier,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      color = AccentPurple,
                      modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                  }
                }
                if (monster.isBoss) {
                  Text("BOSS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AccentGold)
                }
              }
              Text(
                text = "Lv ${monster.level} • HP ${monster.maxHp} • Dmg ${monster.minDamage}-${monster.maxDamage} • Kills: ${BalanceConfig.formatNumber(kills)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
            Icon(
              imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
              contentDescription = "Expand",
              tint = TextSecondary,
            )
          }

          if (expanded) {
            HorizontalDivider(color = BorderSubtle)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "XP: ${monster.xpReward.toInt()} • Gold: ${monster.minGold}-${monster.maxGold}g",
                style = MaterialTheme.typography.labelSmall,
                color = AccentXp,
              )
              if (masteryBonus > 0) {
                Text(
                  text = "Mastery +${masteryBonus.toInt()}%",
                  style = MaterialTheme.typography.labelSmall,
                  color = AccentPurple,
                )
              }
            }
            Surface(
              color = BgInset,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, BorderSubtle),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("DROPS", fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                monster.lootTable.forEach { entry ->
                  val itemDef = ItemCatalog.get(entry.itemId)
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      PixelSprite(itemDef?.spriteKey ?: "gem_crystal_shard", size = 16.dp)
                      Text(
                        text = itemDef?.name ?: entry.itemId,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (entry.isRare) AccentGold else TextPrimary,
                      )
                    }
                    Text(
                      text = "${entry.chancePct.toInt()}%",
                      style = TabularTextStyle.copy(fontSize = 11.sp),
                      color = TextSecondary,
                    )
                  }
                }
              }
            }

            if (isThisTarget) {
              OutlinedButton(
                onClick = { viewModel.stopPrimaryActivity() },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AccentDanger),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentDanger),
                modifier = Modifier.fillMaxWidth().height(38.dp),
              ) {
                Text("Stop Fighting ${monster.name}", fontWeight = FontWeight.SemiBold)
              }
            } else {
              OutlinedButton(
                onClick = { viewModel.startCombat(monster.id) },
                enabled = !inRecovery,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AccentSuccess),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(38.dp)
                  .testTag("fight_${monster.id}_btn"),
              ) {
                Text("Fight ${monster.name}", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }

    if (state.combatLog.isNotEmpty()) {
      item {
        Text(
          text = "COMBAT LOG",
          fontSize = 11.sp,
          letterSpacing = 1.2.sp,
          fontWeight = FontWeight.SemiBold,
          color = TextSecondary,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      items(state.combatLog.take(6)) { line ->
        Text("• $line", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      }
    }
  }
}

@Composable
fun CombatStatChip(label: String, value: String, color: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
    Text(value, style = TabularTextStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold), color = color)
  }
}

fun masteryRomanTier(kills: Long): String? {
  val milestones = listOf(100L, 500L, 1_000L, 2_500L, 5_000L, 10_000L, 25_000L, 50_000L)
  val romans = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII")
  val idx = milestones.count { kills >= it } - 1
  return if (idx >= 0) romans[idx] else null
}

@Composable
private fun EnemyPickerView(
  state: GameState,
  selectedRegionId: String,
  onSelectRegion: (String) -> Unit,
  onFightMonster: (String) -> Unit,
  viewModel: GameViewModel,
) {
  val region = WorldCatalog.getRegion(selectedRegionId) ?: WorldCatalog.regions.first()
  val unlocked = region.id in state.unlockedRegions

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(WorldCatalog.regions, key = { it.id }) { reg ->
          val regUnlocked = reg.id in state.unlockedRegions
          FilterChip(
            selected = reg.id == selectedRegionId,
            onClick = { onSelectRegion(reg.id) },
            label = { Text(if (regUnlocked) reg.name else "${reg.name} (Locked)") },
          )
        }
      }
    }

    if (!unlocked) {
      item {
        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AccentDanger),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${region.name} Locked", style = MaterialTheme.typography.titleMedium, color = AccentDanger)
            Text("Requires Combat Level ${region.requiredCombatLevel} & ${BalanceConfig.formatNumber(region.unlockGoldCost)} Gold", style = MaterialTheme.typography.bodyMedium)
            if (region.requiredPreviousBossId != null) {
              val bossName = WorldCatalog.getMonster(region.requiredPreviousBossId)?.name ?: "Boss"
              Text("Must defeat $bossName first", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            OutlinedButton(
              onClick = { viewModel.unlockRegion(region.id) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentGold),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
            ) { Text("Unlock Region") }
          }
        }
      }
    }

    items(region.monsterIds, key = { it }) { mId ->
      val monster = WorldCatalog.getMonster(mId) ?: return@items
      val kills = state.monsterKills[mId] ?: 0L
      val dropsText = monster.lootTable.joinToString { ItemCatalog.get(it.itemId)?.name ?: it.itemId }

      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (monster.isBoss) AccentGold else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PixelSprite(monster.spriteKey, size = 34.dp)
          Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("${monster.name} (Lv ${monster.level})", style = MaterialTheme.typography.labelLarge)
              if (monster.isBoss) Text("BOSS", style = MaterialTheme.typography.labelSmall, color = AccentGold)
            }
            Text("HP: ${monster.maxHp} • Dmg: ${monster.minDamage}-${monster.maxDamage} • Kills: $kills", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("Drops: $dropsText", style = MaterialTheme.typography.labelSmall, color = AccentXp, maxLines = 2, overflow = TextOverflow.Ellipsis)
          }
          if (unlocked) {
            OutlinedButton(
              onClick = { onFightMonster(monster.id) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentSuccess),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
            ) { Text("Fight") }
          } else {
            Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = TextSecondary)
          }
        }
      }
    }
  }
}

@Composable
private fun HuntingTabView(
  state: GameState,
  viewModel: GameViewModel,
  onStartHunt: (String, Int) -> Unit,
) {
  var stars by remember { mutableIntStateOf(1) }
  val huntLvl = state.skills[SkillId.HUNTING]?.level ?: 1
  val targets = listOf("wolf", "dire_wolf", "bear", "crocodile", "scorpion", "dragon")

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AccentGold),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Hunting Guild • Lv $huntLvl • Points: ${state.huntingPoints}", style = MaterialTheme.typography.titleMedium, color = AccentGold)
          if (!state.huntingUnlocked) {
            Text("Locked: Defeat the Dragon King in Volcano to unlock Hunting Contracts (1–10★ & 11–12★ Alpha hunts).", style = MaterialTheme.typography.bodyMedium, color = AccentDanger)
          } else {
            Text("Contract Difficulty: $stars★ ${if (stars >= 11) "(Alpha)" else ""}", style = MaterialTheme.typography.labelLarge)
            Slider(value = stars.toFloat(), onValueChange = { stars = it.toInt() }, valueRange = 1f..12f, steps = 10)
          }
        }
      }
    }

    if (state.huntingUnlocked) {
      items(targets, key = { it }) { mId ->
        val m = WorldCatalog.getMonster(mId) ?: return@items
        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, BorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PixelSprite(m.spriteKey, size = 30.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text("${m.name} Contract ($stars★)", style = MaterialTheme.typography.labelLarge)
              Text("Reward: +${stars * 3} Hunting Pts • Scaled Drops", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            OutlinedButton(
              onClick = { onStartHunt(mId, stars) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentSuccess),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
            ) { Text("Hunt") }
          }
        }
      }

      item { Text("HUNTING GUILD SHOP", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary) }
      item {
        val shopItems = listOf(
          Triple("obsidian_crown_signet", "Obsidian Signet (Rare)", 150L),
          Triple("platinum_alloy_arrow", "Platinum Arrows (x20)", 35L),
          Triple("experience_potion", "Experience Potion (x20)", 80L),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          shopItems.forEach { (id, label, cost) ->
            Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("$label • $cost HPts", style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(
                  onClick = { viewModel.buyHuntingShopItem(id, cost) },
                  enabled = state.huntingPoints >= cost,
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, if (state.huntingPoints >= cost) AccentGold else BorderSubtle),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                ) { Text("Buy") }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MonsterMasteryView(state: GameState) {
  val allMonsters = remember { WorldCatalog.monsters.values.toList() }
  val milestones = listOf(100L, 500L, 1_000L, 2_500L, 5_000L, 10_000L, 25_000L, 50_000L)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Monster Mastery Tiers", style = MaterialTheme.typography.titleMedium, color = AccentPurple)
          Text("Slay monsters to reach tiers I–VIII (+3% bonus damage & drop luck per tier, up to +24%). Persists across Prestige.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
      }
    }
    items(allMonsters, key = { it.id }) { m ->
      val kills = state.monsterKills[m.id] ?: 0L
      val bonus = BalanceConfig.computeMonsterMasteryBonusPct(kills)
      val tier = masteryRomanTier(kills) ?: "-"
      val nextTarget = milestones.firstOrNull { kills < it } ?: milestones.last()
      val frac = (kills.toFloat() / nextTarget.toFloat()).coerceIn(0f, 1f)

      Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PixelSprite(m.spriteKey, size = 28.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text("${m.name} (Tier $tier)", style = MaterialTheme.typography.labelLarge)
              Text("${BalanceConfig.formatNumber(kills)} / ${BalanceConfig.formatNumber(nextTarget)} kills", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Text("+${bonus.toInt()}% Bonus", style = MaterialTheme.typography.labelMedium, color = AccentSuccess)
          }
          LinearProgressIndicator(
            progress = { frac },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = AccentPurple,
            trackColor = BgInset,
          )
        }
      }
    }
  }
}

@Composable
private fun RealmTrialsView(state: GameState, onChallengeBoss: (String) -> Unit) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Realm Trial Bosses (Offline Solo Raids)", style = MaterialTheme.typography.titleMedium, color = AccentPurple)
          Text("Challenge high-tier bosses in single-encounter trials for exclusive trophies and pets.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
      }
    }
    items(WorldCatalog.realmTrialBosses, key = { it.id }) { trial ->
      val m = WorldCatalog.getMonster(trial.monsterId) ?: return@items
      val kills = state.monsterKills[m.id] ?: 0L
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, AccentGold)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PixelSprite(m.spriteKey, size = 36.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text(trial.name, style = MaterialTheme.typography.titleMedium, color = AccentGold)
            Text("Target: ${m.name} (HP ${m.maxHp}) • Defeated: $kills", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          }
          OutlinedButton(
            onClick = { onChallengeBoss(m.id) },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, AccentSuccess),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
          ) { Text("Enter") }
        }
      }
    }
  }
}
