package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.WorldCatalog
import com.example.game.engine.CombatCalculator
import com.example.game.engine.GameActions
import com.example.game.engine.GameEngine
import com.example.game.model.*
import com.example.game.ui.GameViewModel
import com.example.game.ui.components.PixelSprite
import com.example.game.ui.components.WeatherCitadelStrip
import com.example.game.ui.components.formatDuration
import com.example.ui.theme.*

private enum class MapSubView {
  ROOT,
  CITY,
  GUILD,
  SUPPLY_SHOP,
  PET_SHOP,
  TOWN_HALL,
  HUNTERS_LODGE,
  WEATHER,
}

@Composable
fun MapScreen(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  onNavigateToCombat: () -> Unit,
  onNavigateToForge: () -> Unit = {},
  onNavigateToSkill: (SkillId) -> Unit = {},
) {
  var subView by remember { mutableStateOf(MapSubView.ROOT) }

  BackHandler(enabled = subView != MapSubView.ROOT) {
    subView = when (subView) {
      MapSubView.CITY -> MapSubView.ROOT
      else -> MapSubView.CITY
    }
  }

  when (subView) {
    MapSubView.ROOT -> MapRootView(
      state = state,
      nowMs = nowMs,
      viewModel = viewModel,
      onOpenCity = { subView = MapSubView.CITY },
      onNavigateToForge = onNavigateToForge,
      onNavigateToCombat = onNavigateToCombat,
    )
    MapSubView.CITY -> ObsidianCitadelGridView(
      state = state,
      nowMs = nowMs,
      onBack = { subView = MapSubView.ROOT },
      onSelectSection = { subView = it },
    )
    MapSubView.GUILD -> AdventurersGuildView(
      state = state,
      viewModel = viewModel,
      onBack = { subView = MapSubView.CITY },
      onNavigateToSkill = onNavigateToSkill,
      onNavigateToCombat = onNavigateToCombat,
    )
    MapSubView.SUPPLY_SHOP -> SupplyShopView(
      state = state,
      viewModel = viewModel,
      onBack = { subView = MapSubView.CITY },
    )
    MapSubView.PET_SHOP -> CityPetsView(
      state = state,
      viewModel = viewModel,
      onBack = { subView = MapSubView.CITY },
    )
    MapSubView.TOWN_HALL -> TownHallCityView(
      state = state,
      nowMs = nowMs,
      viewModel = viewModel,
      onBack = { subView = MapSubView.CITY },
    )
    MapSubView.HUNTERS_LODGE -> HuntersLodgeView(
      state = state,
      onBack = { subView = MapSubView.CITY },
    )
    MapSubView.WEATHER -> WeatherCityView(
      nowMs = nowMs,
      onBack = { subView = MapSubView.CITY },
    )
  }
}

@Composable
private fun MapRootView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  onOpenCity: () -> Unit,
  onNavigateToForge: () -> Unit,
  onNavigateToCombat: () -> Unit,
) {
  val combatLvl = remember(state.skills) {
    BalanceConfig.combatLevel(state.skills.mapValues { it.value.level })
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
  ) {
    item {
      WeatherCitadelStrip(state = state, nowMs = nowMs)
    }

    // LOCATIONS Header (Screenshot 8)
    item {
      Text(
        text = "LOCATIONS",
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextSecondary,
      )
    }

    // Obsidian Citadel Card + The Forge Card side-by-side (Screenshot 8)
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.65f)),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Outlined.Castle, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(18.dp))
              Text("Obsidian Citadel", style = MaterialTheme.typography.titleMedium, color = AccentAmber, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("City of Seekers", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            OutlinedButton(
              onClick = onOpenCity,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentAmber),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentAmber),
              modifier = Modifier.fillMaxWidth().height(34.dp).testTag("enter_city_btn"),
              contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
              Text("Enter City", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }

        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AccentPurple.copy(alpha = 0.65f)),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = AccentPurple, modifier = Modifier.size(18.dp))
              Text("The Forge", style = MaterialTheme.typography.titleMedium, color = AccentPurple, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("Fuse & Upgrade", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            OutlinedButton(
              onClick = onNavigateToForge,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentPurple),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentPurple),
              modifier = Modifier.fillMaxWidth().height(34.dp).testTag("travel_forge_btn"),
              contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
              Text("Travel Here", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }

    // Realm Trial Bosses (Screenshot 8)
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorldCatalog.realmTrialBosses.forEach { trial ->
          val m = WorldCatalog.getMonster(trial.monsterId)
          val ready = combatLvl >= ((m?.level ?: 50) - 20)
          Surface(
            color = BgSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (ready) AccentSuccess.copy(alpha = 0.55f) else BorderSubtle),
            modifier = Modifier.weight(1f),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(trial.name, style = MaterialTheme.typography.labelLarge, color = if (ready) TextPrimary else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("Solo Trial • ${m?.name ?: ""}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              OutlinedButton(
                onClick = {
                  if (m != null) {
                    viewModel.startCombat(m.id, isRealmBoss = true)
                    onNavigateToCombat()
                  }
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (ready) AccentSuccess else BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (ready) AccentSuccess else TextSecondary),
                modifier = Modifier.fillMaxWidth().height(32.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
              ) {
                Text("Enter", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }

    // ZONES Header (Screenshot 8)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "ZONES",
          fontSize = 11.sp,
          letterSpacing = 1.2.sp,
          fontWeight = FontWeight.SemiBold,
          color = TextSecondary,
        )
        Text(
          text = "Unlocked ${state.unlockedRegions.size}/${WorldCatalog.regions.size} • Combat Lv $combatLvl",
          style = MaterialTheme.typography.labelSmall,
          color = AccentGold,
        )
      }
    }

    items(WorldCatalog.regions, key = { it.id }) { region ->
      val unlocked = region.id in state.unlockedRegions
      val boss = WorldCatalog.getMonster(region.bossId)
      val bossDefeated = region.bossId in state.defeatedBosses

      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (unlocked) AccentSuccess.copy(alpha = 0.52f) else BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (boss != null) PixelSprite(boss.spriteKey, size = 30.dp)
              Column {
                Text(
                  text = region.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = if (unlocked) TextPrimary else TextSecondary,
                )
                Text(
                  text = "Combat Lv ${region.requiredCombatLevel}+ • Boss: ${boss?.name ?: ""}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (unlocked) AccentSuccess else TextSecondary,
                )
              }
            }
            if (unlocked) {
              Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = "Unlocked",
                tint = if (bossDefeated) AccentGold else AccentSuccess,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
          }

          Text(region.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("Resources: ${region.uniqueResourceHint}", style = MaterialTheme.typography.labelSmall, color = AccentXp)

          if (unlocked) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = {
                  val target = region.monsterIds.firstOrNull() ?: return@OutlinedButton
                  viewModel.startCombat(target)
                  onNavigateToCombat()
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AccentSuccess),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
                modifier = Modifier.weight(1f).height(34.dp),
              ) { Text("Patrol Zone", fontSize = 12.sp) }

              if (boss != null) {
                OutlinedButton(
                  onClick = {
                    viewModel.startCombat(boss.id)
                    onNavigateToCombat()
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, AccentGold),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                  modifier = Modifier.weight(1f).height(34.dp),
                ) {
                  Text(if (bossDefeated) "Rematch Boss" else "Challenge Boss", fontSize = 12.sp)
                }
              }
            }
          } else {
            val prevBossName = region.requiredPreviousBossId?.let { WorldCatalog.getMonster(it)?.name }
            val reqText = buildString {
              append("Unlock (${BalanceConfig.formatNumber(region.unlockGoldCost)}g)")
              if (prevBossName != null && region.requiredPreviousBossId !in state.defeatedBosses) {
                append(" • Defeat $prevBossName")
              }
            }
            OutlinedButton(
              onClick = { viewModel.unlockRegion(region.id) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentGold),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
              modifier = Modifier.fillMaxWidth().height(36.dp).testTag("unlock_region_${region.id}_btn"),
            ) { Text(reqText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
          }
        }
      }
    }
  }
}

@Composable
private fun CityHeader(
  title: String,
  subtitle: String,
  accent: Color,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleLarge, color = accent)
      Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
    OutlinedButton(
      onClick = onBack,
      shape = RoundedCornerShape(8.dp),
      border = BorderStroke(1.dp, BorderSubtle),
      colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
      modifier = Modifier.height(34.dp),
    ) {
      Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(2.dp))
      Text("Back", fontSize = 12.sp)
    }
  }
}

@Composable
private fun ObsidianCitadelGridView(
  state: GameState,
  nowMs: Long,
  onBack: () -> Unit,
  onSelectSection: (MapSubView) -> Unit,
) {
  val playtimeMinutes = state.totalPlaytimeMs / 60_000L
  val readyQuests = remember(
    state.claimedQuests,
    state.metrics,
    state.skills,
    state.discoveredItemIds.size,
    state.ownedPets.size,
    state.unlockedRegions.size,
    playtimeMinutes,
  ) {
    WorldCatalog.quests.count { q ->
      q.id !in state.claimedQuests && GameActions.metricValue(state, q.metricKey) >= q.targetAmount
    }
  }
  val activeTownBuffs = state.townBuffExpiresAtMs.count { it.value > nowMs }

  val cards = listOf(
    CityGridItem("Adventurer's Guild", if (readyQuests > 0) "$readyQuests ready to claim" else "Quests & bounties", Icons.Outlined.EmojiEvents, AccentGold, MapSubView.GUILD),
    CityGridItem("Supply Shop", "Buy & sell materials", Icons.Outlined.Storefront, AccentSuccess, MapSubView.SUPPLY_SHOP),
    CityGridItem("Pet Sanctuary", "${state.ownedPets.size}/${WorldCatalog.pets.size} companions", Icons.Outlined.Pets, AccentPurple, MapSubView.PET_SHOP),
    CityGridItem("Town Hall", if (activeTownBuffs > 0) "$activeTownBuffs active buffs" else "Fund realm buffs", Icons.Outlined.AccountBalance, AccentAmber, MapSubView.TOWN_HALL),
    CityGridItem("Hunter's Lodge", "Monster Mastery I–VIII", Icons.Outlined.MenuBook, AccentDanger, MapSubView.HUNTERS_LODGE),
    CityGridItem("Weather Almanac", "Seasons & 2h cycles", Icons.Outlined.WbSunny, AccentXp, MapSubView.WEATHER),
  )

  Column(modifier = Modifier.fillMaxSize()) {
    CityHeader("Obsidian Citadel", "City of Seekers", AccentAmber, onBack)
    HorizontalDivider(color = BorderSubtle)
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 12.dp),
    ) {
      items(cards.chunked(2), key = { it.first().title }) { pair ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          pair.forEach { card ->
            Surface(
              color = BgSurface,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, BorderSubtle),
              modifier = Modifier
                .weight(1f)
                .clickable { onSelectSection(card.dest) },
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(card.accent.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(card.icon, contentDescription = null, tint = card.accent, modifier = Modifier.size(20.dp))
                }
                Text(card.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(card.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }
    }
  }
}

private data class CityGridItem(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val accent: Color,
  val dest: MapSubView,
)

@Composable
private fun AdventurersGuildView(
  state: GameState,
  viewModel: GameViewModel,
  onBack: () -> Unit,
  onNavigateToSkill: (SkillId) -> Unit,
  onNavigateToCombat: () -> Unit,
) {
  var categoryFilter by remember { mutableStateOf("All") }
  val categories = listOf("All", "Intro", "Progression", "Daily", "Weekly", "Combat", "Skill", "Collection")
  val quests = remember(categoryFilter) {
    if (categoryFilter == "All") WorldCatalog.quests
    else WorldCatalog.quests.filter { it.category.equals(categoryFilter, ignoreCase = true) }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    CityHeader("Adventurer's Guild", "Complete contracts for Gold, XP & gear", AccentGold, onBack)
    HorizontalDivider(color = BorderSubtle)

    LazyRow(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(categories, key = { it }) { cat ->
        FilterChip(
          selected = categoryFilter == cat,
          onClick = { categoryFilter = cat },
          label = { Text(cat, fontSize = 11.sp) },
        )
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 20.dp),
    ) {
      items(quests, key = { it.id }) { q ->
        val claimed = q.id in state.claimedQuests
        val prog = GameActions.metricValue(state, q.metricKey).coerceAtMost(q.targetAmount)
        val done = prog >= q.targetAmount
        val frac = (prog.toFloat() / q.targetAmount.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, if (done && !claimed) AccentSuccess else BorderSubtle),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(q.title, style = MaterialTheme.typography.titleMedium, color = if (claimed) TextSecondary else TextPrimary)
              Text(q.category.uppercase(), fontSize = 10.sp, letterSpacing = 0.8.sp, color = AccentGold)
            }
            Text(q.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            LinearProgressIndicator(
              progress = { frac },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
              color = if (done) AccentSuccess else AccentXp,
              trackColor = BgInset,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("$prog / ${q.targetAmount} • +${BalanceConfig.formatNumber(q.rewardGold)}g", style = MaterialTheme.typography.labelSmall, color = AccentGold)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!done) {
                  OutlinedButton(
                    onClick = {
                      val skillTarget = q.rewardSkillXpSkill
                      if (skillTarget != null && skillTarget !in setOf(SkillId.ATTACK, SkillId.STRENGTH, SkillId.DEFENSE, SkillId.RANGED)) {
                        onNavigateToSkill(skillTarget)
                      } else {
                        onNavigateToCombat()
                      }
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AccentXp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentXp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp),
                  ) { Text("Go", fontSize = 11.sp) }
                }
                OutlinedButton(
                  onClick = { viewModel.claimQuest(q.id) },
                  enabled = done && !claimed,
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, if (done && !claimed) AccentSuccess else BorderSubtle),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                  modifier = Modifier.height(30.dp),
                ) { Text(if (claimed) "Claimed" else "Claim", fontSize = 11.sp) }
              }
            }
          }
        }
      }
    }
  }
}

private data class SupplyOffering(val itemId: String, val unitPrice: Long)

@Composable
private fun SupplyShopView(
  state: GameState,
  viewModel: GameViewModel,
  onBack: () -> Unit,
) {
  var isBuyMode by remember { mutableStateOf(true) }
  var qtyMultiplier by remember { mutableIntStateOf(1) }

  val offerings = remember {
    listOf(
      SupplyOffering("bait", 6L),
      SupplyOffering("feathers", 8L),
      SupplyOffering("flax", 12L),
      SupplyOffering("bowstring", 24L),
      SupplyOffering("pine_logs", 8L),
      SupplyOffering("coal", 10L),
      SupplyOffering("copper_ore", 14L),
      SupplyOffering("iron_ore", 30L),
      SupplyOffering("hide", 18L),
      SupplyOffering("bones", 20L),
    )
  }

  val sellableStacks = remember(state.inventory.stacks) {
    state.inventory.stacks.entries.mapNotNull { (id, qty) ->
      if (qty <= 0L) return@mapNotNull null
      val def = ItemCatalog.get(id) ?: return@mapNotNull null
      if (def.sellValue <= 0L) return@mapNotNull null
      def to qty
    }.sortedByDescending { it.first.sellValue }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    CityHeader("Supply Shop", "Stock up on materials and essentials", AccentAmber, onBack)
    HorizontalDivider(color = BorderSubtle)

    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      // Buy / Sell toggle tabs (Screenshot 13)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { isBuyMode = true },
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, if (isBuyMode) AccentAmber else BorderSubtle),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isBuyMode) AccentAmber.copy(alpha = 0.14f) else BgSurface,
            contentColor = if (isBuyMode) AccentAmber else TextSecondary,
          ),
          modifier = Modifier.weight(1f).height(36.dp),
        ) { Text("Buy", fontWeight = FontWeight.SemiBold) }

        OutlinedButton(
          onClick = { isBuyMode = false },
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, if (!isBuyMode) AccentAmber else BorderSubtle),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (!isBuyMode) AccentAmber.copy(alpha = 0.14f) else BgSurface,
            contentColor = if (!isBuyMode) AccentAmber else TextSecondary,
          ),
          modifier = Modifier.weight(1f).height(36.dp),
        ) { Text("Sell", fontWeight = FontWeight.SemiBold) }
      }

      // Quantity chips (Screenshot 13)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (isBuyMode) "Buy:" else "Sell:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        listOf(1, 10, 100).forEach { mult ->
          val sel = qtyMultiplier == mult
          Surface(
            color = if (sel) AccentSuccess.copy(alpha = 0.14f) else BgSurface,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, if (sel) AccentSuccess else BorderSubtle),
            modifier = Modifier.clickable { qtyMultiplier = mult },
          ) {
            Text(
              text = "${mult}x",
              style = MaterialTheme.typography.labelMedium,
              color = if (sel) AccentSuccess else TextSecondary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 20.dp),
    ) {
      if (isBuyMode) {
        item {
          Text("SUPPLIES", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        }
        items(offerings, key = { it.itemId }) { offer ->
          val def = ItemCatalog.get(offer.itemId) ?: return@items
          val owned = state.inventory.stacks[offer.itemId] ?: 0L
          val totalCost = offer.unitPrice * qtyMultiplier
          val canAfford = state.gold >= totalCost

          Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PixelSprite(def.spriteKey, size = 28.dp)
              Column(modifier = Modifier.weight(1f)) {
                Text(def.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("${offer.unitPrice}g each • Owned: ${BalanceConfig.formatNumber(owned)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              }
              OutlinedButton(
                onClick = { viewModel.buySupplyItem(offer.itemId, qtyMultiplier.toLong(), offer.unitPrice) },
                enabled = canAfford,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (canAfford) AccentSuccess else BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (canAfford) AccentSuccess else TextSecondary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("x$qtyMultiplier", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                  Text("${BalanceConfig.formatNumber(totalCost)}g", fontSize = 10.sp)
                }
              }
            }
          }
        }
      } else {
        item {
          Text("YOUR ITEMS", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        }
        if (sellableStacks.isEmpty()) {
          item {
            Text("No unreserved stackable items to sell.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
        }
        items(sellableStacks, key = { it.first.id }) { (def, qty) ->
          val avail = GameEngine.availableStack(state, def.id)
          val sellAmt = qtyMultiplier.toLong().coerceAtMost(avail)
          val gain = sellAmt * def.sellValue

          Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PixelSprite(def.spriteKey, size = 26.dp)
              Column(modifier = Modifier.weight(1f)) {
                Text("${def.name} (x$qty)", style = MaterialTheme.typography.labelLarge)
                Text("${def.sellValue}g each • Avail: $avail", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              }
              OutlinedButton(
                onClick = { viewModel.sellStackItem(def.id, sellAmt) },
                enabled = sellAmt > 0L,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (sellAmt > 0L) AccentGold else BorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
              ) {
                Text("Sell x$sellAmt (+${BalanceConfig.formatNumber(gain)}g)", fontSize = 11.sp)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CityPetsView(
  state: GameState,
  viewModel: GameViewModel,
  onBack: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize()) {
    CityHeader("Pet Sanctuary", "Equip discovered companions", AccentPurple, onBack)
    HorizontalDivider(color = BorderSubtle)
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 10.dp),
    ) {
      items(WorldCatalog.pets, key = { it.id }) { pet ->
        val rank = state.ownedPets[pet.id] ?: 0
        val owned = rank > 0
        val active = state.activePetId == pet.id
        Surface(
          color = if (active) BgElevated else BgSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, if (active) AccentSuccess else BorderSubtle),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PixelSprite(pet.spriteKey, size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text(if (owned) "${pet.name} (Rank $rank)" else "${pet.name} (Undiscovered)", style = MaterialTheme.typography.labelLarge, color = if (owned) TextPrimary else TextSecondary)
              Text("${pet.description} • Source: ${pet.sourceHint}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            if (owned) {
              OutlinedButton(
                onClick = { viewModel.setActivePet(pet.id) },
                enabled = !active,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (active) AccentSuccess else AccentPurple),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (active) AccentSuccess else AccentPurple),
              ) { Text(if (active) "Active" else "Equip", fontSize = 12.sp) }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TownHallCityView(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  onBack: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize()) {
    CityHeader("Town Hall", "Fund realm-wide temporary bonuses", AccentAmber, onBack)
    HorizontalDivider(color = BorderSubtle)
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 10.dp),
    ) {
      items(WorldCatalog.townProjects, key = { it.id }) { proj ->
        val resName = ItemCatalog.get(proj.requiredResourceId)?.name ?: proj.requiredResourceId
        val ownedRes = GameEngine.availableStack(state, proj.requiredResourceId)
        val expiresAt = state.townBuffExpiresAtMs[proj.id] ?: 0L
        val active = expiresAt > nowMs
        val canFund = state.gold >= proj.requiredGold && ownedRes >= proj.requiredResourceQty

        Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, if (active) AccentSuccess else BorderSubtle)) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(proj.name, style = MaterialTheme.typography.titleMedium)
            Text(proj.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(
              text = "Cost: ${BalanceConfig.formatNumber(proj.requiredGold)}g & ${proj.requiredResourceQty} $resName (Owned: $ownedRes)",
              style = MaterialTheme.typography.labelSmall,
              color = if (canFund) AccentXp else TextSecondary,
            )
            if (active) {
              Text("Active for ${formatDuration(expiresAt - nowMs)}", style = MaterialTheme.typography.labelMedium, color = AccentSuccess)
            }
            OutlinedButton(
              onClick = { viewModel.contributeTownProject(proj.id) },
              enabled = canFund,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (canFund) AccentGold else BorderSubtle),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
            ) { Text(if (active) "Extend (+30m)" else "Fund Project") }
          }
        }
      }
    }
  }
}

@Composable
private fun HuntersLodgeView(
  state: GameState,
  onBack: () -> Unit,
) {
  var regionFilter by remember { mutableStateOf("All") }
  val milestones = listOf(100L, 500L, 1_000L, 2_500L, 5_000L, 10_000L, 25_000L, 50_000L)
  val romans = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII")

  val monsters = remember(regionFilter) {
    if (regionFilter == "All") WorldCatalog.monsters.values.toList()
    else WorldCatalog.monsters.values.filter { it.regionId == regionFilter }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    CityHeader("Hunter's Lodge", "Monster Mastery Milestones & Lore", AccentDanger, onBack)
    HorizontalDivider(color = BorderSubtle)

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 10.dp),
    ) {
      // Milestone Tier Table (Screenshot 3 & 4)
      item {
        Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("MASTERY TIER BONUSES", fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold, color = AccentPurple)
            milestones.chunked(4).forEachIndexed { rowIdx, chunk ->
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                chunk.forEachIndexed { colIdx, killsReq ->
                  val tierIdx = rowIdx * 4 + colIdx
                  Surface(color = BgInset, shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                      Text(romans[tierIdx], style = MaterialTheme.typography.labelLarge, color = AccentPurple)
                      Text(BalanceConfig.formatNumber(killsReq), fontSize = 10.sp, color = TextSecondary)
                      Text("+${(tierIdx + 1) * 3}%", fontSize = 10.sp, color = AccentSuccess)
                    }
                  }
                }
              }
            }
          }
        }
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(selected = regionFilter == "All", onClick = { regionFilter = "All" }, label = { Text("All Zones") })
          }
          items(WorldCatalog.regions, key = { it.id }) { reg ->
            FilterChip(selected = regionFilter == reg.id, onClick = { regionFilter = reg.id }, label = { Text(reg.name) })
          }
        }
      }

      items(monsters, key = { it.id }) { m ->
        val kills = state.monsterKills[m.id] ?: 0L
        val tier = masteryRomanTier(kills) ?: "-"
        val bonus = BalanceConfig.computeMonsterMasteryBonusPct(kills)
        val nextGoal = milestones.firstOrNull { kills < it } ?: milestones.last()
        val frac = (kills.toFloat() / nextGoal.toFloat()).coerceIn(0f, 1f)

        Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              PixelSprite(m.spriteKey, size = 28.dp)
              Column(modifier = Modifier.weight(1f)) {
                Text("${m.name} (Tier $tier)", style = MaterialTheme.typography.labelLarge)
                Text("${BalanceConfig.formatNumber(kills)} / ${BalanceConfig.formatNumber(nextGoal)} kills", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
}

@Composable
private fun WeatherCityView(nowMs: Long, onBack: () -> Unit) {
  val weather = CombatCalculator.getWeather(nowMs)
  val season = CombatCalculator.getSeason(nowMs)

  Column(modifier = Modifier.fillMaxSize()) {
    CityHeader("Weather Almanac", "Live cycles apply online and offline", AccentXp, onBack)
    HorizontalDivider(color = BorderSubtle)
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 10.dp),
    ) {
      item {
        Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, AccentXp)) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Current Weather: ${weather.displayName}", style = MaterialTheme.typography.titleMedium, color = AccentXp)
            Text(weather.description, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(6.dp))
            Text("Current Season: ${season.displayName}", style = MaterialTheme.typography.titleMedium, color = AccentGold)
            Text(season.description, style = MaterialTheme.typography.bodyLarge)
          }
        }
      }
      item { Text("WEATHER CYCLE (2-HOUR INTERVALS)", fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary) }
      items(WeatherType.entries, key = { it.name }) { w ->
        Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle)) {
          Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(w.displayName, style = MaterialTheme.typography.labelLarge)
            Text(w.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
        }
      }
      item { Text("SEASONAL CYCLE (7-DAY INTERVALS)", fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary) }
      items(SeasonType.entries, key = { it.name }) { s ->
        Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle)) {
          Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(s.displayName, style = MaterialTheme.typography.labelLarge)
            Text(s.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
        }
      }
    }
  }
}
