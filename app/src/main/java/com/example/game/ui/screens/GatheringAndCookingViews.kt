package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.RecipeCatalog
import com.example.game.engine.CombatCalculator
import com.example.game.engine.GameEngine
import com.example.game.model.*
import com.example.game.ui.GameViewModel
import com.example.game.ui.components.PixelSprite
import com.example.game.ui.components.formatDuration
import com.example.ui.theme.*
import kotlin.math.ceil

@Composable
fun MiningSkillView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  headerContent: @Composable () -> Unit = {},
) {
  val isMining = state.primaryActivity.type == PrimaryActivityType.MINING
  val miningLvl = state.skills[SkillId.MINING]?.level ?: 1
  val masteryLvl = BalanceConfig.masteryLevelFromXp(state.activityMasteryXp["mining"] ?: 0.0)
  val weather = CombatCalculator.getWeather(nowMs)
  val season = CombatCalculator.getSeason(nowMs)
  val hasGatherAdBoost = state.adState.gatheringBoostExpiresAtMs > nowMs
  val hasLuckAdBoost = state.adState.luckTonicExpiresAtMs > nowMs
  val stats = remember(
    state.skills,
    state.loadouts,
    state.inventory.equipment,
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
    CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
  }
  val intervalMs = if (isMining) state.primaryActivity.effectiveDurationMs
  else BalanceConfig.effectiveDurationMs(BalanceConfig.miningBaseIntervalMs(), stats.gatheringSpeedBonusPct)
  val progress = if (isMining && state.primaryActivity.effectiveDurationMs > 0L) {
    (state.primaryActivity.elapsedMs.toFloat() / state.primaryActivity.effectiveDurationMs).coerceIn(0f, 1f)
  } else 0f

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
  ) {
    item { headerContent() }

    // Single Shared Mining Vein Action Card (Screenshot 10 style)
    item {
      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isMining) AccentPurple else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PixelSprite("tool_pickaxe", size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text("Shared Mining Vein", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Rolls all unlocked ores independently • Mastery Lv $masteryLvl • ${String.format("%.2fs", intervalMs / 1000.0)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
            OutlinedButton(
              onClick = { if (isMining) viewModel.stopPrimaryActivity() else viewModel.startMining() },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (isMining) AccentDanger else AccentSuccess),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isMining) AccentDanger else AccentSuccess),
              modifier = Modifier.testTag("start_stop_mining_btn"),
            ) {
              Text(if (isMining) "Stop" else "Start Mining", fontWeight = FontWeight.SemiBold)
            }
          }
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
              .fillMaxWidth()
              .height(5.dp)
              .clip(RoundedCornerShape(3.dp)),
            color = AccentPurple,
            trackColor = BgPrimary,
          )
        }
      }
    }

    items(RecipeCatalog.miningMinerals, key = { it.itemId }) { mineral ->
      val unlocked = miningLvl >= mineral.requiredLevel
      val chance = if (unlocked) GameEngine.miningExtractionChance(state, mineral, nowMs) else 0.0
      val owned = state.inventory.stacks[mineral.itemId] ?: 0L

      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PixelSprite(ItemCatalog.get(mineral.itemId)?.spriteKey ?: "ore_coal", size = 28.dp)
          Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = mineral.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (unlocked) TextPrimary else TextSecondary,
              )
              if (mineral.isRare) {
                Text("Rare", style = MaterialTheme.typography.labelSmall, color = AccentGold)
              }
            }
            Text(
              text = if (unlocked) "+${mineral.xpPerExtract.toInt()} XP • ${String.format("%.1f%%", chance)} • Owned: ${BalanceConfig.formatNumber(owned)}"
              else "Requires Mining Lv ${mineral.requiredLevel}",
              style = MaterialTheme.typography.labelSmall,
              color = if (unlocked) AccentXp else TextSecondary,
            )
          }
          if (unlocked) {
            Text(
              text = "Lvl ${mineral.requiredLevel}",
              style = TabularTextStyle.copy(fontSize = 12.sp),
              color = TextSecondary,
            )
          } else {
            Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = TextSecondary, modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}

@Composable
fun FishingSkillView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  headerContent: @Composable () -> Unit = {},
) {
  val isFishing = state.primaryActivity.type == PrimaryActivityType.FISHING
  val fishLvl = state.skills[SkillId.FISHING]?.level ?: 1
  val masteryLvl = BalanceConfig.masteryLevelFromXp(state.activityMasteryXp["fishing"] ?: 0.0)
  val weather = CombatCalculator.getWeather(nowMs)
  val season = CombatCalculator.getSeason(nowMs)
  val hasGatherAdBoost = state.adState.gatheringBoostExpiresAtMs > nowMs
  val hasLuckAdBoost = state.adState.luckTonicExpiresAtMs > nowMs
  val stats = remember(
    state.skills,
    state.loadouts,
    state.inventory.equipment,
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
    CombatCalculator.computeDerivedStats(state, LoadoutType.SKILLING, nowMs)
  }
  val intervalMs = if (isFishing) state.primaryActivity.effectiveDurationMs
  else BalanceConfig.effectiveDurationMs(BalanceConfig.fishingBaseIntervalMs(), stats.gatheringSpeedBonusPct)
  val progress = if (isFishing && state.primaryActivity.effectiveDurationMs > 0L) {
    (state.primaryActivity.elapsedMs.toFloat() / state.primaryActivity.effectiveDurationMs).coerceIn(0f, 1f)
  } else 0f
  val baitOwned = GameEngine.availableStack(state, "bait")

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
  ) {
    item { headerContent() }

    item {
      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isFishing) AccentPurple else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelSprite("tool_rod", size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text("Shared Fishing Spot", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Mastery Lv $masteryLvl • ${String.format("%.2fs", intervalMs / 1000.0)} • Bait: $baitOwned",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
            OutlinedButton(
              onClick = { if (isFishing) viewModel.stopPrimaryActivity() else viewModel.startFishing() },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (isFishing) AccentDanger else AccentSuccess),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isFishing) AccentDanger else AccentSuccess),
              modifier = Modifier.testTag("start_stop_fishing_btn"),
            ) {
              Text(if (isFishing) "Stop" else "Start Fishing", fontWeight = FontWeight.SemiBold)
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Use Bait (+10% catch chance)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Switch(
              checked = state.settings.useBaitInFishing,
              onCheckedChange = { checked -> viewModel.updateSettings { it.copy(useBaitInFishing = checked) } },
            )
          }
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
              .fillMaxWidth()
              .height(5.dp)
              .clip(RoundedCornerShape(3.dp)),
            color = AccentPurple,
            trackColor = BgPrimary,
          )
        }
      }
    }

    items(RecipeCatalog.fishingSpecies, key = { it.itemId }) { sp ->
      val unlocked = fishLvl >= sp.requiredLevel
      val chance = if (unlocked) GameEngine.fishingCatchChance(state, sp, nowMs) else 0.0
      val owned = state.inventory.stacks[sp.itemId] ?: 0L

      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PixelSprite(ItemCatalog.get(sp.itemId)?.spriteKey ?: "food_raw_shrimp", size = 28.dp)
          Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Text("Raw ${sp.name}", style = MaterialTheme.typography.titleMedium, color = if (unlocked) TextPrimary else TextSecondary)
              if (sp.isRare) Text("Rare", style = MaterialTheme.typography.labelSmall, color = AccentGold)
            }
            Text(
              text = if (unlocked) "+${sp.xpPerCatch.toInt()} XP • ${String.format("%.1f%%", chance)} • Owned: ${BalanceConfig.formatNumber(owned)}"
              else "Requires Fishing Lv ${sp.requiredLevel}",
              style = MaterialTheme.typography.labelSmall,
              color = if (unlocked) AccentXp else TextSecondary,
            )
          }
          if (unlocked) {
            Text("Lvl ${sp.requiredLevel}", style = TabularTextStyle.copy(fontSize = 12.sp), color = TextSecondary)
          } else {
            Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = TextSecondary, modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}

@Composable
fun WoodcuttingSkillView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  headerContent: @Composable () -> Unit = {},
) {
  val wcLvl = state.skills[SkillId.WOODCUTTING]?.level ?: 1
  val activeTreeId = if (state.primaryActivity.type == PrimaryActivityType.WOODCUTTING) state.primaryActivity.targetId else null

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
  ) {
    item { headerContent() }

    items(RecipeCatalog.trees, key = { it.id }) { tree ->
      val unlocked = wcLvl >= tree.requiredLevel
      val active = activeTreeId == tree.id
      val owned = state.inventory.stacks[tree.logItemId] ?: 0L
      val fuelVal = ItemCatalog.get(tree.logItemId)?.fuelUnits ?: 1
      val mastery = BalanceConfig.masteryLevelFromXp(state.activityMasteryXp["tree_${tree.id}"] ?: 0.0)
      val progress = if (active && state.primaryActivity.effectiveDurationMs > 0L) {
        (state.primaryActivity.elapsedMs.toFloat() / state.primaryActivity.effectiveDurationMs).coerceIn(0f, 1f)
      } else 0f

      Surface(
        color = if (active) BgElevated else BgSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (active) AccentPurple else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelSprite("log_${tree.logItemId}", size = 30.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text("${tree.name} Tree", style = MaterialTheme.typography.titleMedium, color = if (unlocked) TextPrimary else TextSecondary)
              Text(
                text = "+${tree.xpReward.toInt()} XP • ${String.format("%.1fs", tree.baseDurationMs / 1000.0)} • Fuel ${fuelVal}u • Owned ${BalanceConfig.formatNumber(owned)} • M$mastery",
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) AccentXp else TextSecondary,
              )
            }
            if (unlocked) {
              OutlinedButton(
                onClick = { if (active) viewModel.stopPrimaryActivity() else viewModel.startWoodcutting(tree.id) },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (active) AccentDanger else AccentSuccess),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (active) AccentDanger else AccentSuccess),
                modifier = Modifier.testTag("chop_${tree.id}_btn"),
              ) {
                Text(if (active) "Stop" else "Chop", fontWeight = FontWeight.SemiBold)
              }
            } else {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Lvl ${tree.requiredLevel}", style = MaterialTheme.typography.labelSmall)
                Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = TextSecondary, modifier = Modifier.size(15.dp))
              }
            }
          }
          if (active) {
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
              color = AccentPurple,
              trackColor = BgPrimary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CookingSkillView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  headerContent: @Composable () -> Unit = {},
) {
  if (!state.cookingUnlocked) {
    val wc = state.skills[SkillId.WOODCUTTING]?.level ?: 1
    val fish = state.skills[SkillId.FISHING]?.level ?: 1
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 8.dp),
    ) {
      item { headerContent() }
      item {
        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AccentDanger),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = AccentDanger)
              Text("Cooking Station Locked", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text("Cooking runs concurrently in an independent passive hearth alongside any primary skill or combat.", style = MaterialTheme.typography.bodyMedium)
            Text("• Woodcutting Lv 5 (Current: $wc)", color = if (wc >= 5) AccentSuccess else TextSecondary)
            Text("• Fishing Lv 5 (Current: $fish)", color = if (fish >= 5) AccentSuccess else TextSecondary)
          }
        }
      }
    }
    return
  }

  val cookLvl = state.skills[SkillId.COOKING]?.level ?: 1
  val availableFuelLogs = remember { RecipeCatalog.trees.mapNotNull { ItemCatalog.get(it.logItemId) } }
  var selectedRecipe by remember { mutableStateOf(RecipeCatalog.cookingRecipes.first()) }
  var selectedFuelLog by remember { mutableStateOf(availableFuelLogs.first()) }
  var quantity by remember { mutableIntStateOf(10) }

  val maxQty = GameEngine.maxCookableQuantity(state, selectedRecipe.id, selectedFuelLog.id)
  val effectiveQty = quantity.coerceAtLeast(1)
  val rawOwned = GameEngine.availableStack(state, selectedRecipe.rawFoodId)
  val logsOwned = GameEngine.availableStack(state, selectedFuelLog.id)
  val logsNeeded = ceil((effectiveQty * selectedRecipe.fuelUnits).toDouble() / selectedFuelLog.fuelUnits.coerceAtLeast(1)).toLong()
  val batch = state.cookingBatch

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
  ) {
    item { headerContent() }

    item {
      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AccentCooking),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Passive Hearth (Independent Concurrent Slot)", style = MaterialTheme.typography.titleMedium, color = AccentCooking)
          Text(
            text = if (state.primaryActivity.type == PrimaryActivityType.IDLE) "Primary Slot: Idle"
            else "Primary Running: ${state.primaryActivity.type.displayName} (${state.primaryActivity.targetName})",
            style = MaterialTheme.typography.labelSmall,
            color = AccentXp,
          )

          if (batch != null) {
            val portionProg = if (batch.effectiveDurationMs > 0L) (batch.elapsedMs.toFloat() / batch.effectiveDurationMs).coerceIn(0f, 1f) else 0f
            val overallProg = batch.completedPortions.toFloat() / batch.totalPortions.coerceAtLeast(1)
            val remMs = ((batch.totalPortions - batch.completedPortions) * batch.effectiveDurationMs - batch.elapsedMs).coerceAtLeast(0L)

            Text("${batch.foodName} • ${batch.completedPortions}/${batch.totalPortions} • ${formatDuration(remMs)} left", style = MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(progress = { portionProg }, modifier = Modifier.fillMaxWidth().height(5.dp), color = AccentCooking, trackColor = BgPrimary)
            LinearProgressIndicator(progress = { overallProg }, modifier = Modifier.fillMaxWidth().height(4.dp), color = AccentSuccess, trackColor = BgPrimary)
            Text("Fuel left: ${batch.availableFuelUnits} units (${batch.reservedLogs} logs reserved)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            OutlinedButton(
              onClick = { viewModel.cancelCookingBatch() },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentDanger),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentDanger),
              modifier = Modifier.testTag("cancel_cooking_btn"),
            ) {
              Text("Cancel Batch (Refund Unused)")
            }
          } else {
            Text("Select wood fuel, recipe, and batch size below.", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }

    item {
      Text("1. WOOD FUEL", fontSize = 11.sp, letterSpacing = 1.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(4.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(availableFuelLogs, key = { it.id }) { log ->
          val owned = GameEngine.availableStack(state, log.id)
          val selected = log.id == selectedFuelLog.id
          FilterChip(
            selected = selected,
            onClick = { selectedFuelLog = log },
            label = { Text("${log.name.removeSuffix(" Logs")} (${log.fuelUnits}u) [$owned]") },
          )
        }
      }
    }

    if (batch == null) {
      item {
        val cookedDef = ItemCatalog.get(selectedRecipe.cookedFoodId)
        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, BorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Batch Preview: ${selectedRecipe.name} (+${cookedDef?.healAmount ?: 0} HP)", style = MaterialTheme.typography.titleMedium)
            Text("Raw Food: $effectiveQty needed (Avail: $rawOwned)", color = if (rawOwned >= effectiveQty) AccentSuccess else AccentDanger, style = MaterialTheme.typography.bodyMedium)
            Text("Wood Fuel: $logsNeeded ${selectedFuelLog.name} (Avail: $logsOwned)", color = if (logsOwned >= logsNeeded) AccentSuccess else AccentDanger, style = MaterialTheme.typography.bodyMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(1, 10, 100).forEach { q ->
                OutlinedButton(onClick = { quantity = q }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                  Text("${q}x")
                }
              }
              OutlinedButton(
                onClick = { quantity = maxQty.coerceAtLeast(1) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text("Max ($maxQty)")
              }
            }

            val canStart = cookLvl >= selectedRecipe.requiredLevel && maxQty > 0 && rawOwned >= effectiveQty && logsOwned >= logsNeeded
            OutlinedButton(
              onClick = { viewModel.startCookingBatch(selectedRecipe.id, selectedFuelLog.id, effectiveQty) },
              enabled = canStart,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (canStart) AccentCooking else BorderSubtle),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = if (canStart) AccentCooking else TextSecondary),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("start_cooking_btn"),
            ) {
              Text(if (canStart) "Start Cooking Batch ($effectiveQty)" else "Insufficient Ingredients or Level", fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }

    item { Text("2. FOOD RECIPES", fontSize = 11.sp, letterSpacing = 1.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold) }
    items(RecipeCatalog.cookingRecipes, key = { it.id }) { recipe ->
      val unlocked = cookLvl >= recipe.requiredLevel
      val rawAvail = GameEngine.availableStack(state, recipe.rawFoodId)
      val heal = ItemCatalog.get(recipe.cookedFoodId)?.healAmount ?: 0
      val selected = selectedRecipe.id == recipe.id

      Surface(
        color = if (selected) BgElevated else BgSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) AccentCooking else BorderSubtle),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { selectedRecipe = recipe },
      ) {
        Row(
          modifier = Modifier.padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PixelSprite("food_${recipe.cookedFoodId}", size = 28.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text("${recipe.name} (+${heal} HP)", style = MaterialTheme.typography.titleMedium, color = if (unlocked) TextPrimary else TextSecondary)
            Text(
              text = if (unlocked) "+${recipe.xpReward.toInt()} XP • ${recipe.baseDurationMs / 1000}s • ${recipe.fuelUnits}u fuel • Raw: $rawAvail"
              else "Requires Cooking Lv ${recipe.requiredLevel}",
              style = MaterialTheme.typography.labelSmall,
              color = if (unlocked) AccentXp else TextSecondary,
            )
          }
          if (unlocked) {
            Text("Lvl ${recipe.requiredLevel}", style = TabularTextStyle.copy(fontSize = 12.sp), color = TextSecondary)
          } else {
            Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = TextSecondary, modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}
