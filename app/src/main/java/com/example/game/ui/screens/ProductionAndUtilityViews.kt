package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.RecipeCatalog
import com.example.game.engine.CombatCalculator
import com.example.game.engine.GameEngine
import com.example.game.model.*
import com.example.game.ui.GameViewModel
import com.example.game.ui.components.PixelSprite
import com.example.game.ui.components.RarityBadge
import com.example.game.ui.components.RaritySpriteBox
import com.example.game.ui.components.RarityVisuals
import com.example.game.ui.components.rarityCardSurface
import com.example.ui.theme.*

@Composable
fun ProductionSkillView(
  skill: SkillId,
  state: GameState,
  viewModel: GameViewModel,
  headerContent: @Composable () -> Unit = {},
) {
  val allRecipes = remember(skill) {
    when (skill) {
      SkillId.SMITHING -> RecipeCatalog.smithingRecipes
      SkillId.CRAFTING -> RecipeCatalog.craftingRecipes
      SkillId.ALCHEMY -> RecipeCatalog.alchemyRecipes
      else -> emptyList()
    }
  }
  val categories = remember(allRecipes) { listOf("All") + allRecipes.map { it.categoryLabel }.distinct() }
  var selectedCategory by remember(skill) { mutableStateOf("All") }
  var batchQty by remember { mutableIntStateOf(1) }

  val skillLvl = state.skills[skill]?.level ?: 1
  val filtered = remember(allRecipes, selectedCategory) {
    if (selectedCategory == "All") allRecipes else allRecipes.filter { it.categoryLabel == selectedCategory }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
  ) {
    item { headerContent() }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Batch:", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(1, 5, 10, 50).forEach { q ->
            FilterChip(selected = batchQty == q, onClick = { batchQty = q }, label = { Text("${q}x") })
          }
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(categories, key = { it }) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat) },
          )
        }
      }
    }

    items(filtered, key = { it.id }) { recipe ->
      val unlocked = skillLvl >= recipe.requiredLevel
      val active = state.primaryActivity.targetId == recipe.id &&
        state.primaryActivity.type != PrimaryActivityType.IDLE
      val canAffordOne = recipe.inputs.all { (id, req) -> GameEngine.availableStack(state, id) >= req }
      val maxCraftable = recipe.inputs.minOfOrNull { (id, req) -> (GameEngine.availableStack(state, id) / req).toInt() } ?: 0
      val outDef = ItemCatalog.get(recipe.outputItemId)
      val progress = if (active && state.primaryActivity.effectiveDurationMs > 0L) {
        (state.primaryActivity.elapsedMs.toFloat() / state.primaryActivity.effectiveDurationMs).coerceIn(0f, 1f)
      } else 0f

      Surface(
        color = if (active) BgElevated else BgSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (active) AccentPurple else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelSprite(outDef?.spriteKey ?: "bar_iron_bar", size = 30.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${recipe.name} (Lv ${recipe.requiredLevel})",
                style = MaterialTheme.typography.titleMedium,
                color = if (unlocked) TextPrimary else TextSecondary,
              )
              val reqStr = recipe.inputs.entries.joinToString { (id, q) ->
                val own = GameEngine.availableStack(state, id)
                val name = ItemCatalog.get(id)?.name ?: id
                "$q $name ($own)"
              }
              Text(reqStr, style = MaterialTheme.typography.labelSmall, color = if (canAffordOne) TextSecondary else AccentDanger)
              Text(
                text = "+${recipe.xpReward.toInt()} XP • ${String.format("%.1fs", recipe.baseDurationMs / 1000.0)} • Out ${recipe.outputQty}x",
                style = MaterialTheme.typography.labelSmall,
                color = AccentXp,
              )
            }
            if (!unlocked) {
              Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = TextSecondary)
            } else if (active) {
              OutlinedButton(
                onClick = { viewModel.stopPrimaryActivity() },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AccentDanger),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentDanger),
              ) { Text("Stop", fontWeight = FontWeight.SemiBold) }
            } else {
              OutlinedButton(
                onClick = { viewModel.startProductionBatch(recipe.id, batchQty.coerceAtMost(maxCraftable.coerceAtLeast(1))) },
                enabled = canAffordOne,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (canAffordOne) AccentSuccess else BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (canAffordOne) AccentSuccess else TextSecondary),
                modifier = Modifier.testTag("craft_${recipe.id}_btn"),
              ) { Text("Make", fontWeight = FontWeight.SemiBold) }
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
fun EnchantingSkillView(
  state: GameState,
  viewModel: GameViewModel,
  headerContent: @Composable () -> Unit = {},
) {
  val shardsOwned = GameEngine.availableStack(state, "crystal_shard")
  val enchLvl = state.skills[SkillId.ENCHANTING]?.level ?: 1
  val enhanceable = remember(state.inventory.equipment) {
    state.inventory.equipment.values
      .filter { it.enhancementLevel < BalanceConfig.MAX_ENHANCEMENT_LEVEL }
      .sortedByDescending { it.rarity.tier }
  }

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
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Physical Equipment Enhancement", style = MaterialTheme.typography.titleMedium)
          Text("Reinforce weapons, armor, and tools up to +${BalanceConfig.MAX_ENHANCEMENT_LEVEL} using Crystal Shards and Gold.", style = MaterialTheme.typography.bodyMedium)
          Text("Owned Crystal Shards: $shardsOwned", style = MaterialTheme.typography.labelLarge, color = AccentXp)
        }
      }
    }

    if (enhanceable.isEmpty()) {
      item {
        Text("No equipment eligible for enhancement.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
      }
    }

    items(enhanceable, key = { it.instanceId }) { inst ->
      val def = ItemCatalog.get(inst.itemId) ?: return@items
      val reqLvl = inst.enhancementLevel * 10 + 1
      val shardCost = inst.enhancementLevel + 1
      val goldCost = (inst.enhancementLevel + 1) * 150L
      val canDo = enchLvl >= reqLvl && shardsOwned >= shardCost && state.gold >= goldCost
      val active = state.primaryActivity.type == PrimaryActivityType.ENCHANTING &&
        state.primaryActivity.targetInstanceIds.contains(inst.instanceId)

      val cardShape = RoundedCornerShape(8.dp)
      val cardModifier = if (active) {
        Modifier
          .fillMaxWidth()
          .clip(cardShape)
          .background(RarityVisuals.forRarity(inst.rarity).cardBackgroundBrush, cardShape)
          .border(1.5.dp, AccentPurple, cardShape)
      } else {
        Modifier
          .fillMaxWidth()
          .rarityCardSurface(inst.rarity, cardShape)
      }

      Box(modifier = cardModifier) {
        Row(
          modifier = Modifier.padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          RaritySpriteBox(def.spriteKey, inst.rarity, size = 30.dp)
          Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "${def.name} +${inst.enhancementLevel}",
                style = MaterialTheme.typography.titleMedium,
                color = if (inst.rarity.tier >= 11) RarityVisuals.forRarity(inst.rarity).primaryColor else TextPrimary,
                maxLines = 1,
                modifier = Modifier.weight(1f, fill = false),
              )
              RarityBadge(inst.rarity)
            }
            Text(
              text = "Req Lv $reqLvl • $shardCost Shards • ${goldCost}g -> +${inst.enhancementLevel + 1}",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
          OutlinedButton(
            onClick = { if (active) viewModel.stopPrimaryActivity() else viewModel.startEnchanting(inst.instanceId) },
            enabled = canDo || active,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (active) AccentDanger else if (canDo) AccentSuccess else BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (active) AccentDanger else if (canDo) AccentSuccess else TextSecondary),
          ) {
            Text(if (active) "Stop" else "Enhance")
          }
        }
      }
    }
  }
}

@Composable
fun PrayerSkillView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  headerContent: @Composable () -> Unit = {},
) {
  val prayerLvl = state.skills[SkillId.PRAYER]?.level ?: 1
  val bones = listOf("bones", "large_bones", "dragon_bones", "boss_remains")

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
        border = BorderStroke(1.dp, AccentGold),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Devotion Points: ${state.devotionPoints}", style = MaterialTheme.typography.titleMedium, color = AccentGold)
          Text("Offer bones from combat to earn Prayer XP and Devotion, then activate passive blessings.", style = MaterialTheme.typography.bodyMedium)
        }
      }
    }

    item { Text("Ceremonial Offerings", style = MaterialTheme.typography.labelLarge) }
    items(bones, key = { it }) { boneId ->
      val def = ItemCatalog.get(boneId) ?: return@items
      val owned = GameEngine.availableStack(state, boneId).toInt()
      val active = state.primaryActivity.type == PrimaryActivityType.PRAYER && state.primaryActivity.targetId == boneId

      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (active) AccentPurple else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PixelSprite(def.spriteKey, size = 28.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text("${def.name} ($owned)", style = MaterialTheme.typography.titleMedium)
            Text("+${def.prayerXpValue.toInt()} XP • +${def.devotionPoints} Devotion per offering", style = MaterialTheme.typography.labelSmall, color = AccentXp)
          }
          OutlinedButton(
            onClick = { if (active) viewModel.stopPrimaryActivity() else viewModel.startPrayerOffering(boneId, owned) },
            enabled = owned > 0 || active,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (active) AccentDanger else if (owned > 0) AccentSuccess else BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (active) AccentDanger else if (owned > 0) AccentSuccess else TextSecondary),
          ) {
            Text(if (active) "Stop" else "Offer All")
          }
        }
      }
    }

    item { Text("Passive Blessings", style = MaterialTheme.typography.labelLarge) }
    items(RecipeCatalog.prayerBlessings, key = { it.id }) { b ->
      val unlocked = prayerLvl >= b.requiredLevel
      val activeState = state.activeBlessings.find { it.blessingId == b.id && it.expiresAtMs > nowMs }
      val canAct = unlocked && state.devotionPoints >= b.devotionCost
      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (activeState != null) AccentSuccess else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${b.name} (Lv ${b.requiredLevel})", style = MaterialTheme.typography.titleMedium, color = if (unlocked) TextPrimary else TextSecondary)
            Text("${b.description} • ${b.devotionCost} Devotion • ${b.durationSec / 60}m", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            if (activeState != null) {
              val remSec = ((activeState.expiresAtMs - nowMs) / 1000L).coerceAtLeast(0L)
              Text("Active (${remSec}s left)", style = MaterialTheme.typography.labelSmall, color = AccentSuccess)
            }
          }
          OutlinedButton(
            onClick = { viewModel.activateBlessing(b.id) },
            enabled = canAct,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (canAct) AccentGold else BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (canAct) AccentGold else TextSecondary),
          ) {
            Text("Activate")
          }
        }
      }
    }
  }
}

@Composable
fun ThievingSkillView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  headerContent: @Composable () -> Unit = {},
) {
  val lvl = state.skills[SkillId.THIEVING]?.level ?: 1
  val prestige = state.skills[SkillId.THIEVING]?.prestigeRank ?: 0
  val weatherMod = if (CombatCalculator.getWeather(nowMs) == WeatherType.FOG) 10.0 else 0.0
  val petBonus = if (state.activePetId == "pet_fox") 6.0 else 0.0

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
  ) {
    item { headerContent() }

    items(RecipeCatalog.thievingTargets, key = { it.id }) { target ->
      val unlocked = lvl >= target.requiredLevel
      val active = state.primaryActivity.type == PrimaryActivityType.THIEVING && state.primaryActivity.targetId == target.id
      val mastery = BalanceConfig.masteryLevelFromXp(state.activityMasteryXp["thief_${target.id}"] ?: 0.0)
      val chance = if (unlocked) BalanceConfig.thievingSuccessChancePct(target.baseSuccessPct, lvl, target.requiredLevel, prestige, mastery, weatherMod + petBonus) else 0.0
      val progress = if (active && state.primaryActivity.effectiveDurationMs > 0L) {
        (state.primaryActivity.elapsedMs.toFloat() / state.primaryActivity.effectiveDurationMs).coerceIn(0f, 1f)
      } else 0f

      Surface(
        color = if (active) BgElevated else BgSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (active) AccentPurple else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelSprite("skill_thieving", size = 28.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text("${target.name} (Lv ${target.requiredLevel})", style = MaterialTheme.typography.titleMedium, color = if (unlocked) TextPrimary else TextSecondary)
              Text(
                text = if (unlocked) "${String.format("%.1f%%", chance)} • ${target.minGold}-${target.maxGold}g • +${target.xpReward.toInt()} XP • Fail -${target.failDamage} HP"
                else "Requires Thieving Lv ${target.requiredLevel}",
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) AccentXp else TextSecondary,
              )
            }
            if (unlocked) {
              OutlinedButton(
                onClick = { if (active) viewModel.stopPrimaryActivity() else viewModel.startThieving(target.id) },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (active) AccentDanger else AccentSuccess),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (active) AccentDanger else AccentSuccess),
              ) { Text(if (active) "Stop" else "Pickpocket") }
            } else {
              Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = TextSecondary)
            }
          }
          if (active) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp), color = AccentPurple, trackColor = BgPrimary)
          }
        }
      }
    }
  }
}
