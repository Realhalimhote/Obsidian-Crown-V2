package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.WorldCatalog
import com.example.game.engine.CombatCalculator
import com.example.game.engine.GameEngine
import com.example.game.model.*
import com.example.game.ui.GameViewModel
import com.example.game.ui.components.AnimatedSkillSceneBanner
import com.example.game.ui.components.SkillPixelIcon
import com.example.game.ui.components.WeatherCitadelStrip
import com.example.game.ui.components.formatDuration
import com.example.ui.theme.*
import kotlinx.coroutines.flow.StateFlow

@Composable
fun SkillsScreen(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  selectedSkill: SkillId?,
  onSelectSkill: (SkillId?) -> Unit,
  onNavigateToCombat: () -> Unit,
) {
  if (selectedSkill != null) {
    BackHandler { onSelectSkill(null) }
    SkillDetailScreen(
      skill = selectedSkill,
      state = state,
      nowMs = nowMs,
      viewModel = viewModel,
      onBack = { onSelectSkill(null) },
      onNavigateToCombat = onNavigateToCombat,
    )
    return
  }

  val combatSkills = remember { listOf(SkillId.ATTACK, SkillId.STRENGTH, SkillId.DEFENSE, SkillId.RANGED) }
  val skillingSkills = remember { SkillId.entries.filter { it !in listOf(SkillId.ATTACK, SkillId.STRENGTH, SkillId.DEFENSE, SkillId.RANGED) } }
  val combatLvl = remember(state.skills) { BalanceConfig.combatLevel(state.skills.mapValues { it.value.level }) }
  val totalLvl = remember(state.skills) { state.skills.values.sumOf { it.level } }
  val totalPrestige = remember(state.skills) { state.skills.values.sumOf { it.prestigeRank } }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp),
  ) {
    item {
      WeatherCitadelStrip(state = state, nowMs = nowMs)
    }

    // Hero Combat Level & Total Level Banner Card (Screenshot 5)
    item {
      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
          Text(
            text = "Combat Level $combatLvl",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = AccentPurple,
          )
          Spacer(Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Total Level: $totalLvl / ${SkillId.entries.size * BalanceConfig.MAX_SKILL_LEVEL}",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
            if (totalPrestige > 0) {
              Text("Prestige $totalPrestige", style = MaterialTheme.typography.labelLarge, color = AccentGold)
            }
          }
        }
      }
    }

    item {
      Text(
        text = "COMBAT SKILLS - (TAP FOR STYLE INFO)",
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextSecondary,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
      )
    }

    items(combatSkills.chunked(3), key = { "combat_${it.first().name}" }) { rowSkills ->
      SkillGridRow(
        rowSkills = rowSkills,
        state = state,
        onSelectSkill = onSelectSkill,
      )
    }

    item {
      Text(
        text = "SKILLING - (TAP TO TRAIN)",
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextSecondary,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
      )
    }

    items(skillingSkills.chunked(3), key = { "skilling_${it.first().name}" }) { rowSkills ->
      SkillGridRow(
        rowSkills = rowSkills,
        state = state,
        onSelectSkill = onSelectSkill,
      )
    }
  }
}

@Composable
private fun SkillGridRow(
  rowSkills: List<SkillId>,
  state: GameState,
  onSelectSkill: (SkillId) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    rowSkills.forEach { skill ->
      SkillTileCard(
        skill = skill,
        state = state,
        onClick = { onSelectSkill(skill) },
        modifier = Modifier.weight(1f),
      )
    }
    repeat(3 - rowSkills.size) {
      Spacer(modifier = Modifier.weight(1f))
    }
  }
}

@Composable
private fun SkillTileCard(
  skill: SkillId,
  state: GameState,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sp = state.skills[skill] ?: SkillProgress()
  val locked = (skill == SkillId.COOKING && !state.cookingUnlocked) ||
    (skill == SkillId.HUNTING && !state.huntingUnlocked)
  val isActive = isSkillCurrentlyActive(state, skill)
  val frac = BalanceConfig.xpProgressFraction(sp.xp, sp.level, sp.prestigeRank)
  val catColor = when (skill.category) {
    SkillCategory.COMBAT -> AccentDanger
    SkillCategory.GATHERING -> AccentSuccess
    SkillCategory.PRODUCTION -> AccentAmber
    SkillCategory.UTILITY -> AccentPurple
  }
  val remXp = if (sp.level >= BalanceConfig.MAX_SKILL_LEVEL) 0L
  else (BalanceConfig.xpForLevel(sp.level + 1, sp.prestigeRank) - sp.xp).toLong().coerceAtLeast(0L)

  Surface(
    color = if (isActive) BgElevated else BgSurface,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(
      width = if (isActive) 1.5.dp else 1.dp,
      color = if (isActive) AccentPurple else BorderSubtle,
    ),
    modifier = modifier
      .clickable(onClick = onClick)
      .testTag("skill_card_${skill.name.lowercase()}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Box(contentAlignment = Alignment.TopEnd, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.align(Alignment.Center)) {
          SkillPixelIcon(skillId = skill, size = 30.dp)
        }
        if (locked) {
          Icon(
            Icons.Outlined.Lock,
            contentDescription = "Locked",
            tint = TextSecondary,
            modifier = Modifier.size(13.dp),
          )
        } else if (sp.prestigeRank > 0) {
          Text("P${sp.prestigeRank}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AccentGold)
        }
      }

      Spacer(Modifier.height(2.dp))
      Text(
        text = skill.displayName,
        style = MaterialTheme.typography.labelLarge,
        color = if (locked) TextSecondary else TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
      Text(
        text = skill.category.displayName,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = if (locked) TextSecondary else catColor,
        maxLines = 1,
      )
      Text(
        text = if (locked) "--" else sp.level.toString(),
        style = TabularTextStyle.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
        color = if (sp.level >= BalanceConfig.MAX_SKILL_LEVEL) AccentGold else TextPrimary,
      )

      LinearProgressIndicator(
        progress = { if (locked) 0f else frac },
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp)
          .clip(RoundedCornerShape(2.dp)),
        color = if (skill == SkillId.COOKING) AccentCooking else AccentXp,
        trackColor = BgPrimary,
      )

      Text(
        text = when {
          locked && skill == SkillId.COOKING -> "WC 5 & Fish 5"
          locked -> "Dragon King"
          sp.level >= BalanceConfig.MAX_SKILL_LEVEL -> "Prestige Ready"
          else -> "${BalanceConfig.formatNumber(remXp)} to Lv ${sp.level + 1}"
        },
        fontSize = 10.sp,
        color = if (sp.level >= BalanceConfig.MAX_SKILL_LEVEL) AccentGold else TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

private fun isSkillCurrentlyActive(state: GameState, skill: SkillId): Boolean {
  if (skill == SkillId.COOKING && state.cookingBatch != null) return true
  return when (state.primaryActivity.type) {
    PrimaryActivityType.MINING -> skill == SkillId.MINING
    PrimaryActivityType.FISHING -> skill == SkillId.FISHING
    PrimaryActivityType.WOODCUTTING -> skill == SkillId.WOODCUTTING
    PrimaryActivityType.SMITHING, PrimaryActivityType.FORGING -> skill == SkillId.SMITHING
    PrimaryActivityType.CRAFTING -> skill == SkillId.CRAFTING
    PrimaryActivityType.ALCHEMY -> skill == SkillId.ALCHEMY
    PrimaryActivityType.ENCHANTING -> skill == SkillId.ENCHANTING
    PrimaryActivityType.PRAYER -> skill == SkillId.PRAYER
    PrimaryActivityType.THIEVING -> skill == SkillId.THIEVING
    PrimaryActivityType.HUNTING -> skill == SkillId.HUNTING
    PrimaryActivityType.COMBAT -> skill in listOf(SkillId.ATTACK, SkillId.STRENGTH, SkillId.DEFENSE, SkillId.RANGED)
    PrimaryActivityType.PRESTIGE -> state.primaryActivity.targetId == skill.name
    PrimaryActivityType.IDLE -> false
  }
}

@Composable
private fun SkillDetailScreen(
  skill: SkillId,
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  onBack: () -> Unit,
  onNavigateToCombat: () -> Unit,
) {
  var showPrestigeConfirm by remember { mutableStateOf(false) }
  val sp = state.skills[skill] ?: SkillProgress()
  val isActive = isSkillCurrentlyActive(state, skill)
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
  val goals by viewModel.skillGoals.collectAsState()
  val goalLevel = goals[skill]
  var showGoalDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    // Screenshot 10 Top Bar: [<] Mining Lvl 71 + XP bar + 3.4M / 3.6M
    Surface(color = BgPrimary, modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = BgSurface,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
              .size(40.dp)
              .clickable(onClick = onBack)
              .testTag("skill_back_btn"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Back to Skills", tint = TextPrimary)
            }
          }

          Text(
            text = skill.displayName,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Text(
            text = "Lvl ${sp.level}",
            style = TabularTextStyle.copy(fontSize = 14.sp),
            color = TextSecondary,
          )
          Spacer(Modifier.weight(1f))
          if (sp.level >= BalanceConfig.MAX_SKILL_LEVEL) {
            OutlinedButton(
              onClick = { showPrestigeConfirm = true },
              border = BorderStroke(1.dp, AccentGold),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier
                .height(30.dp)
                .testTag("skill_prestige_btn"),
            ) {
              Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("Prestige", fontSize = 12.sp)
            }
          } else if (isActive) {
            Text(
              text = state.primaryActivity.targetName,
              style = MaterialTheme.typography.labelLarge,
              color = AccentSuccess,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        val curFloor = BalanceConfig.xpForLevel(sp.level, sp.prestigeRank)
        val nextFloor = if (sp.level >= BalanceConfig.MAX_SKILL_LEVEL) curFloor else BalanceConfig.xpForLevel(sp.level + 1, sp.prestigeRank)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          LinearProgressIndicator(
            progress = { BalanceConfig.xpProgressFraction(sp.xp, sp.level, sp.prestigeRank) },
            modifier = Modifier
              .weight(1f)
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp)),
            color = AccentXp,
            trackColor = BgSurface,
          )
          Text(
            text = if (sp.level >= BalanceConfig.MAX_SKILL_LEVEL) "MAX"
            else "${BalanceConfig.formatNumber(sp.xp.toLong())} / ${BalanceConfig.formatNumber(nextFloor.toLong())}",
            style = TabularTextStyle.copy(fontSize = 11.sp),
            color = TextSecondary,
          )
        }
      }
    }

    val bannerHeader: @Composable () -> Unit = {
      SkillSceneAndTelemetrySection(
        skill = skill,
        state = state,
        nowMs = nowMs,
        season = season,
        isActive = isActive,
        xpBonusPct = stats.xpBonusPct,
        goalLevel = goalLevel,
        onOpenGoalDialog = { showGoalDialog = true },
        onResetStats = { viewModel.resetSessionStats() },
      )
    }

    when (skill) {
      SkillId.MINING -> MiningSkillView(state = state, nowMs = nowMs, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.FISHING -> FishingSkillView(state = state, nowMs = nowMs, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.WOODCUTTING -> WoodcuttingSkillView(state = state, nowMs = nowMs, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.COOKING -> CookingSkillView(state = state, nowMs = nowMs, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.SMITHING -> ProductionSkillView(skill = SkillId.SMITHING, state = state, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.CRAFTING -> ProductionSkillView(skill = SkillId.CRAFTING, state = state, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.ALCHEMY -> ProductionSkillView(skill = SkillId.ALCHEMY, state = state, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.ENCHANTING -> EnchantingSkillView(state = state, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.PRAYER -> PrayerSkillView(state = state, nowMs = nowMs, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.THIEVING -> ThievingSkillView(state = state, nowMs = nowMs, viewModel = viewModel, headerContent = bannerHeader)
      SkillId.ATTACK, SkillId.STRENGTH, SkillId.DEFENSE, SkillId.RANGED, SkillId.HUNTING -> {
        CombatTrainedSkillView(skill = skill, state = state, onNavigateToCombat = onNavigateToCombat, headerContent = bannerHeader)
      }
    }
  }

  if (showGoalDialog) {
    var inputLvl by remember { mutableStateOf((goalLevel ?: (sp.level + 5).coerceAtMost(130)).toString()) }
    AlertDialog(
      onDismissRequest = { showGoalDialog = false },
      containerColor = BgSurface,
      title = { Text("Set ${skill.displayName} Goal Level", color = AccentSuccess) },
      text = {
        OutlinedTextField(
          value = inputLvl,
          onValueChange = { inputLvl = it.filter { ch -> ch.isDigit() }.take(3) },
          label = { Text("Target Level (1–130)") },
          singleLine = true,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.setSkillGoal(skill, inputLvl.toIntOrNull())
            showGoalDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = AccentSuccess, contentColor = BgPrimary),
        ) { Text("Set Goal") }
      },
      dismissButton = {
        TextButton(onClick = {
          viewModel.setSkillGoal(skill, null)
          showGoalDialog = false
        }) { Text("Clear") }
      },
    )
  }

  if (showPrestigeConfirm) {
    val nextRank = sp.prestigeRank + 1
    val points = BalanceConfig.prestigePointsEarned(skill, nextRank)
    AlertDialog(
      onDismissRequest = { showPrestigeConfirm = false },
      containerColor = BgSurface,
      title = { Text("Prestige ${skill.displayName}?", color = AccentGold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Rank $nextRank will take ${formatDuration(BalanceConfig.PRESTIGE_PROCESS_DURATION_MS)} (continues offline).")
          Text("Resets: ${skill.displayName} current level to 1 and cycle XP to 0.", color = AccentDanger)
          Text("Retained: Gold, inventory, equipment, pets, collections, mastery, historical highest level, and all other skills.", color = AccentSuccess)
          Text("Rewards: +$points Prestige Points, +5% ${skill.displayName} XP, +2% efficiency.", color = AccentGold)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showPrestigeConfirm = false
            viewModel.startSkillPrestige(skill)
          },
          colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgPrimary),
          modifier = Modifier.testTag("confirm_skill_prestige_btn"),
        ) {
          Text("Start Prestige (5m)")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPrestigeConfirm = false }) { Text("Cancel") }
      },
    )
  }
}

/**
 * Screenshot 10 diorama banner + 3-tile Loadout Strip + Live Telemetry Card + Weather/Citadel Bar.
 */
@Composable
fun SkillSceneAndTelemetrySection(
  skill: SkillId,
  state: GameState,
  nowMs: Long,
  season: SeasonType,
  isActive: Boolean,
  xpBonusPct: Double,
  goalLevel: Int?,
  onOpenGoalDialog: () -> Unit,
  onResetStats: () -> Unit,
) {
  val sp = state.skills[skill] ?: SkillProgress()
  val activeBlessing = state.activeBlessings.firstOrNull { it.expiresAtMs > nowMs }
    ?.let { b -> com.example.game.data.RecipeCatalog.prayerBlessings.find { it.id == b.blessingId } }
  val activePet = state.activePetId?.let { WorldCatalog.getPet(it) }
  val toolKind = when (skill) {
    SkillId.MINING -> ToolKind.PICKAXE
    SkillId.FISHING -> ToolKind.FISHING_ROD
    SkillId.WOODCUTTING -> ToolKind.AXE
    else -> null
  }
  val toolInst = toolKind?.let { GameEngine.equippedTool(state, it) }
  val toolDef = toolInst?.let { ItemCatalog.get(it.itemId) }
  val toolSpeedBoost = toolInst?.let { (toolDef?.baseStats?.gatheringSpeedPct ?: 0.0) * it.rarity.percentBonusScale } ?: 0.0

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    AnimatedSkillSceneBanner(skill = skill, season = season, isActive = isActive)

    // +All XP seasonal / buff strip
    Surface(
      color = BgSurface,
      shape = RoundedCornerShape(8.dp),
      border = BorderStroke(1.dp, BorderSubtle),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "+${xpBonusPct.toInt()}% Global XP & Modifiers",
          style = MaterialTheme.typography.labelLarge,
          color = AccentXp,
        )
        Text(
          text = "Highest Lv ${sp.highestLevel} • Rank ${sp.prestigeRank}",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }
    }

    // 3-tile Loadout Strip (Blessing | Pet | Tool)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(8.dp)) {
          Text(activeBlessing?.name ?: "No Blessing", style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(activeBlessing?.description ?: "Prayer Altar", fontSize = 10.sp, color = AccentPurple, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(8.dp)) {
          Text(activePet?.name ?: "No Pet", style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(if (activePet != null) "Rank ${state.ownedPets[activePet.id] ?: 1}" else "Equip in Items", fontSize = 10.sp, color = TextSecondary, maxLines = 1)
        }
      }
      Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(8.dp)) {
          Text(toolDef?.name ?: "No Tool", style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(
            text = if (toolDef != null) "+${toolSpeedBoost.toInt()}% speed" else "Skilling Slot",
            fontSize = 10.sp,
            color = AccentAmber,
            maxLines = 1,
          )
        }
      }
    }

    // Live Telemetry Card (Screenshot 10)
    val s = state.sessionStats
    val elapsedHours = ((nowMs - s.startedAtMs).coerceAtLeast(1000L)) / 3_600_000.0
    val xpHr = if (isActive) (s.xpEarned / elapsedHours).toLong() else 0L
    val actionsTotal = s.actionsCompleted + s.actionsFailed
    val actHr = if (isActive) (actionsTotal / elapsedHours).toLong() else 0L
    val remXp = if (sp.level >= BalanceConfig.MAX_SKILL_LEVEL) 0.0
    else (BalanceConfig.xpForLevel(sp.level + 1, sp.prestigeRank) - sp.xp).coerceAtLeast(0.0)
    val timeToLvlMs = if (xpHr > 0L && remXp > 0.0) ((remXp / xpHr) * 3_600_000.0).toLong() else 0L

    Surface(
      color = BgSurface,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, BorderSubtle),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("XP", style = MaterialTheme.typography.bodyMedium)
            Text(BalanceConfig.formatNumber(s.xpEarned.toLong()), style = TabularTextStyle.copy(fontWeight = FontWeight.Bold), color = AccentXp, modifier = Modifier.padding(end = 10.dp))
          }
          Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("XP/hr", style = MaterialTheme.typography.bodyMedium)
            Text(BalanceConfig.formatNumber(xpHr), style = TabularTextStyle.copy(fontWeight = FontWeight.Bold), color = AccentXp)
          }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Actions", style = MaterialTheme.typography.bodyMedium)
            Text(BalanceConfig.formatNumber(actionsTotal), style = TabularTextStyle.copy(fontWeight = FontWeight.Bold), color = TextPrimary, modifier = Modifier.padding(end = 10.dp))
          }
          Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Actions/hr", style = MaterialTheme.typography.bodyMedium)
            Text(BalanceConfig.formatNumber(actHr), style = TabularTextStyle.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
          }
        }
        if (sp.level < BalanceConfig.MAX_SKILL_LEVEL) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Time to Lvl ${sp.level + 1}", style = MaterialTheme.typography.bodyMedium)
            Text(if (timeToLvlMs > 0L) formatDuration(timeToLvlMs) else "--", style = TabularTextStyle.copy(fontWeight = FontWeight.Bold), color = AccentPurple)
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (goalLevel != null) "Goal: Lvl $goalLevel (${sp.level}/$goalLevel)" else "Goal",
            style = MaterialTheme.typography.bodyMedium,
            color = if (goalLevel != null && sp.level >= goalLevel) AccentSuccess else TextSecondary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onOpenGoalDialog,
              shape = RoundedCornerShape(6.dp),
              border = BorderStroke(1.dp, AccentSuccess),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
              modifier = Modifier.height(28.dp),
            ) {
              Text(if (goalLevel != null) "Edit Goal" else "+ Set Goal", fontSize = 11.sp)
            }
            OutlinedButton(
              onClick = onResetStats,
              shape = RoundedCornerShape(6.dp),
              border = BorderStroke(1.dp, BorderSubtle),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
              modifier = Modifier.height(28.dp),
            ) {
              Text("Reset", fontSize = 11.sp)
            }
          }
        }

        if (s.resourcesObtained.isNotEmpty()) {
          val obtainedList = remember(s.resourcesObtained) { s.resourcesObtained.entries.toList() }
          HorizontalDivider(color = BorderSubtle)
          Text("Items Gathered", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(obtainedList, key = { it.key }) { (itemId, qty) ->
              val name = ItemCatalog.get(itemId)?.name ?: itemId
              Surface(color = BgInset, shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, BorderSubtle)) {
                Text(
                  text = "${BalanceConfig.formatNumber(qty)}x $name",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
        }
      }
    }

    WeatherCitadelStrip(state = state, nowMs = nowMs)
  }
}

@Composable
private fun CombatTrainedSkillView(
  skill: SkillId,
  state: GameState,
  onNavigateToCombat: () -> Unit,
  headerContent: @Composable () -> Unit,
) {
  val sp = state.skills[skill] ?: SkillProgress()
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
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("${skill.displayName} Overview", style = MaterialTheme.typography.titleMedium)
          Text(skill.description, style = MaterialTheme.typography.bodyMedium)
          if (skill == SkillId.HUNTING) {
            Text(
              text = if (state.huntingUnlocked) {
                "Hunting Contracts are unlocked! Start timed 1–12★ hunts from the Combat tab."
              } else {
                "Locked: Defeat the Dragon King in the Volcano region to unlock Hunting Contracts."
              },
              style = MaterialTheme.typography.bodyLarge,
              color = if (state.huntingUnlocked) AccentSuccess else AccentDanger,
            )
          } else {
            Text(
              text = "${skill.displayName} is trained directly through Melee and Ranged Combat (never via standalone idle buttons).",
              style = MaterialTheme.typography.bodyMedium,
              color = AccentXp,
            )
          }
          Text(
            text = "Prestige Bonus: +${BalanceConfig.prestigeSkillXpBonusPct(sp.prestigeRank).toInt()}% XP, +${BalanceConfig.prestigeEfficiencyBonusPct(sp.prestigeRank).toInt()}% effectiveness.",
            style = MaterialTheme.typography.labelMedium,
            color = AccentGold,
          )
          OutlinedButton(
            onClick = onNavigateToCombat,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, AccentSuccess),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
          ) {
            Text("Go to Combat", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}
