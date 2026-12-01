package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ads.AdRewardType
import com.example.game.data.BalanceConfig
import com.example.game.data.WorldCatalog
import com.example.game.engine.GameActions
import com.example.game.engine.OfflineSimulator
import com.example.game.model.GameState
import com.example.game.ui.GameViewModel
import com.example.game.ui.components.findActivity
import com.example.game.ui.components.formatDuration
import com.example.ui.theme.*

private enum class AccountTab(val title: String) {
  PROFILE("Profile"),
  QUESTS("Quests"),
  ACHIEVEMENTS("Achievements"),
  PRESTIGE("Prestige"),
  BOONS("Boons"),
  SETTINGS("Settings & Help"),
}

@Composable
fun AccountScreen(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
) {
  var tab by remember { mutableStateOf(AccountTab.PROFILE) }

  Column(modifier = Modifier.fillMaxSize()) {
    ScrollableTabRow(
      selectedTabIndex = tab.ordinal,
      containerColor = BgSurface,
      contentColor = AccentPurple,
      edgePadding = 8.dp,
    ) {
      AccountTab.entries.forEach { t ->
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
          modifier = Modifier.testTag("account_tab_${t.name.lowercase()}"),
        )
      }
    }
    HorizontalDivider(color = BorderSubtle)

    when (tab) {
      AccountTab.PROFILE -> ProfileTabView(state, viewModel)
      AccountTab.QUESTS -> QuestsTabView(state, viewModel)
      AccountTab.ACHIEVEMENTS -> AchievementsTabView(state, viewModel)
      AccountTab.PRESTIGE -> PrestigeTabView(state, viewModel)
      AccountTab.BOONS -> BoonsAndShopTabView(state, nowMs, viewModel)
      AccountTab.SETTINGS -> SettingsAndBackupTabView(state, viewModel)
    }
  }
}

@Composable
private fun ProfileTabView(state: GameState, viewModel: GameViewModel) {
  val clipboard = LocalClipboardManager.current
  var editingName by remember(state.playerName) { mutableStateOf(state.playerName) }
  var showImportDialog by remember { mutableStateOf(false) }
  var importText by remember { mutableStateOf("") }

  val combatLvl = remember(state.skills) {
    BalanceConfig.combatLevel(state.skills.mapValues { it.value.level })
  }
  val totalLvl = remember(state.skills) { state.skills.values.sumOf { it.level } }
  val totalXp = remember(state.skills) { state.skills.values.sumOf { it.lifetimeXp }.toLong() }
  val totalKills = remember(state.monsterKills) { state.monsterKills.values.sum() }
  val offlineCap = OfflineSimulator.offlineCapMs(state)

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Text("ACCOUNT", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
    }

    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Hero Profile • ${state.activeTitle}", style = MaterialTheme.typography.titleMedium, color = AccentPurple)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = editingName,
              onValueChange = { editingName = it },
              label = { Text("Character Name") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = { viewModel.updatePlayerName(editingName) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, BorderSubtle),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
            ) { Text("Save") }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { clipboard.setText(AnnotatedString(viewModel.exportSaveString())) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentSuccess),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
              modifier = Modifier.weight(1f).height(38.dp),
            ) { Text("Copy Save JSON", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }

            OutlinedButton(
              onClick = { showImportDialog = true },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, BorderSubtle),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
              modifier = Modifier.weight(1f).height(38.dp),
            ) { Text("Restore Save JSON", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
          }

          Surface(color = BgInset, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle)) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Combat Level: $combatLvl • Total Level: $totalLvl", style = MaterialTheme.typography.bodyLarge)
              Text("Account Prestige: ${state.accountPrestigeRank} • Prestige Points: ${state.prestigePoints}", style = MaterialTheme.typography.bodyMedium, color = AccentGold)
              Text("Lifetime XP: ${BalanceConfig.formatNumber(totalXp)} • Total Kills: ${BalanceConfig.formatNumber(totalKills)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
              Text("Playtime: ${formatDuration(state.totalPlaytimeMs)} • Offline Cap: ${offlineCap / 3_600_000L}h", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
          }
        }
      }
    }

    item { Text("RECENT JOURNAL", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary) }
    items(state.combatLog.take(15)) { entry ->
      Text("• $entry", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
  }

  if (showImportDialog) {
    AlertDialog(
      onDismissRequest = { showImportDialog = false },
      containerColor = BgSurface,
      title = { Text("Restore Save JSON") },
      text = {
        OutlinedTextField(
          value = importText,
          onValueChange = { importText = it },
          label = { Text("Paste Save JSON") },
          maxLines = 5,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        OutlinedButton(
          onClick = {
            viewModel.importSaveString(importText)
            showImportDialog = false
            importText = ""
          },
          border = BorderStroke(1.dp, AccentSuccess),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
        ) { Text("Import") }
      },
      dismissButton = {
        TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun QuestsTabView(state: GameState, viewModel: GameViewModel) {
  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    items(WorldCatalog.quests, key = { it.id }) { q ->
      val claimed = q.id in state.claimedQuests
      val prog = GameActions.metricValue(state, q.metricKey).coerceAtMost(q.targetAmount)
      val done = prog >= q.targetAmount

      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (done && !claimed) AccentSuccess else BorderSubtle),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("[${q.category}] ${q.title}", style = MaterialTheme.typography.labelLarge, color = if (claimed) TextSecondary else TextPrimary)
            Text(q.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text("Progress: $prog / ${q.targetAmount} • Reward: ${q.rewardGold}g", style = MaterialTheme.typography.labelSmall, color = AccentGold)
          }
          OutlinedButton(
            onClick = { viewModel.claimQuest(q.id) },
            enabled = done && !claimed,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (done && !claimed) AccentSuccess else BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
          ) { Text(if (claimed) "Claimed" else "Claim", fontSize = 12.sp) }
        }
      }
    }
  }
}

@Composable
private fun AchievementsTabView(state: GameState, viewModel: GameViewModel) {
  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    items(WorldCatalog.achievements, key = { it.id }) { ach ->
      val claimed = ach.id in state.claimedAchievements
      val prog = GameActions.metricValue(state, ach.metricKey).coerceAtMost(ach.targetAmount)
      val ready = prog >= ach.targetAmount

      Surface(
        color = BgSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (ready && !claimed) AccentGold else BorderSubtle),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${ach.title} (Title: ${ach.rewardTitle})", style = MaterialTheme.typography.labelLarge)
            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text("${ach.permanentBonusDesc} • +${ach.rewardGold}g • $prog/${ach.targetAmount}", style = MaterialTheme.typography.labelSmall, color = AccentXp)
          }
          OutlinedButton(
            onClick = { viewModel.claimAchievement(ach.id) },
            enabled = ready && !claimed,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (ready && !claimed) AccentGold else BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
          ) { Text(if (claimed) "Claimed" else "Claim", fontSize = 12.sp) }
        }
      }
    }
  }
}

@Composable
private fun PrestigeTabView(state: GameState, viewModel: GameViewModel) {
  var confirmAccountPrestige by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, AccentPurple)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Prestige Points: ${state.prestigePoints}", style = MaterialTheme.typography.titleMedium, color = AccentPurple)
          Text("Prestige Points are earned strictly by reaching Level 130 in skills and completing Skill Prestige.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Account Prestige Rank: ${state.accountPrestigeRank}", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(
              onClick = { confirmAccountPrestige = true },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentGold),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
            ) { Text("Account Prestige") }
          }
        }
      }
    }

    item { Text("PRESTIGE UPGRADES", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary) }
    items(WorldCatalog.prestigeShopUpgrades, key = { it.id }) { upg ->
      val lvl = state.prestigeShopLevels[upg.id] ?: 0
      val maxed = lvl >= upg.maxLevel
      val cost = upg.baseCost + lvl * upg.costStep
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${upg.name} (Lv $lvl/${upg.maxLevel})", style = MaterialTheme.typography.labelLarge)
            Text(upg.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            if (!maxed) Text("Cost: $cost PP", style = MaterialTheme.typography.labelSmall, color = AccentGold)
          }
          OutlinedButton(
            onClick = { viewModel.buyPrestigeUpgrade(upg.id) },
            enabled = !maxed && state.prestigePoints >= cost,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (!maxed && state.prestigePoints >= cost) AccentGold else BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
          ) { Text(if (maxed) "Maxed" else "Upgrade", fontSize = 12.sp) }
        }
      }
    }
  }

  if (confirmAccountPrestige) {
    AlertDialog(
      onDismissRequest = { confirmAccountPrestige = false },
      containerColor = BgSurface,
      title = { Text("Account Prestige", color = AccentGold) },
      text = {
        Text("Requires all 15 skills at Lv 130, 1+ individual Prestige in every skill, all 10 regions unlocked, and all 10 bosses defeated. Resets current skill levels while retaining all historical records, individual Prestige ranks, items, pets, and permanent upgrades (+50 PP & +5% All Stats).")
      },
      confirmButton = {
        OutlinedButton(
          onClick = {
            confirmAccountPrestige = false
            viewModel.performAccountPrestige()
          },
          border = BorderStroke(1.dp, AccentGold),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
        ) { Text("Confirm Ascend") }
      },
      dismissButton = {
        TextButton(onClick = { confirmAccountPrestige = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun BoonsAndShopTabView(state: GameState, nowMs: Long, viewModel: GameViewModel) {
  val activity = LocalContext.current.findActivity()
  val remAds = viewModel.adManager.remainingDailyAds(state.adState, nowMs)
  val avail = viewModel.adManager.checkAvailability(state.adState, nowMs)
  val boons = remember {
    listOf(AdRewardType.GATHERING_RESOURCE_BOOST, AdRewardType.COMBAT_LUCK_TONIC, AdRewardType.EXTRA_LIFE_REVIVE)
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Text("REWARDED BOONS", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
    }

    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, AccentGold)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Obsidian Crown Patron Boons", style = MaterialTheme.typography.titleMedium, color = AccentGold)
          Text("Optional, offline-first rewarded boosts. Never mandatory, no energy gates, and Prestige Points are strictly earned via gameplay.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("Status: ${avail.label} • Remaining Today: $remAds/${viewModel.adManager.config.dailyCap}", style = MaterialTheme.typography.labelSmall, color = AccentXp)
        }
      }
    }

    items(boons, key = { it.name }) { reward ->
      val activeText = when (reward) {
        AdRewardType.GATHERING_RESOURCE_BOOST -> if (state.adState.gatheringBoostExpiresAtMs > nowMs) {
          "Active (${formatDuration(state.adState.gatheringBoostExpiresAtMs - nowMs)})"
        } else null
        AdRewardType.COMBAT_LUCK_TONIC -> if (state.adState.luckTonicExpiresAtMs > nowMs) {
          "Active (${formatDuration(state.adState.luckTonicExpiresAtMs - nowMs)})"
        } else null
        else -> null
      }
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${reward.title} (${reward.durationLabel})", style = MaterialTheme.typography.labelLarge)
            Text(reward.benefitSummary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            if (activeText != null) {
              Text(activeText, style = MaterialTheme.typography.labelSmall, color = AccentSuccess)
            }
          }
          OutlinedButton(
            onClick = { viewModel.requestOptInRewardedAd(reward, activity) },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, AccentGold),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
            modifier = Modifier.testTag("optin_ad_${reward.name.lowercase()}_btn"),
          ) {
            Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (state.adState.patronPassUnlocked) "Activate" else "Watch", fontSize = 12.sp)
          }
        }
      }
    }

    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, AccentPurple)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Patron Supporter Pass", style = MaterialTheme.typography.titleMedium, color = AccentPurple)
            Text("Instant boon activation without waiting, unlocked with 25,000 Gold earned in-game.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
          OutlinedButton(
            onClick = { viewModel.unlockPatronPass() },
            enabled = !state.adState.patronPassUnlocked && state.gold >= 25_000L,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (state.adState.patronPassUnlocked) AccentSuccess else AccentGold),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (state.adState.patronPassUnlocked) AccentSuccess else AccentGold),
          ) {
            Text(if (state.adState.patronPassUnlocked) "Active" else "25K Gold", fontSize = 12.sp)
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsAndBackupTabView(state: GameState, viewModel: GameViewModel) {
  val clipboard = LocalClipboardManager.current
  var importText by remember { mutableStateOf("") }
  var showImportDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Preferences", style = MaterialTheme.typography.titleMedium)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Reduced Animations", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = state.settings.reducedAnimations, onCheckedChange = { v -> viewModel.updateSettings { it.copy(reducedAnimations = v) } })
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Offline Report Summary", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = state.settings.offlineNotifications, onCheckedChange = { v -> viewModel.updateSettings { it.copy(offlineNotifications = v) } })
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Use Bait in Fishing", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = state.settings.useBaitInFishing, onCheckedChange = { v -> viewModel.updateSettings { it.copy(useBaitInFishing = v) } })
          }
        }
      }
    }

    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Offline Save Backup & Portability", style = MaterialTheme.typography.titleMedium)
          Text("Progress saves automatically to local checksum-verified Room storage every 10 seconds and on every key action.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { clipboard.setText(AnnotatedString(viewModel.exportSaveString())) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, AccentSuccess),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
              modifier = Modifier.weight(1f),
            ) { Text("Copy Save JSON") }
            OutlinedButton(
              onClick = { showImportDialog = true },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, BorderSubtle),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
              modifier = Modifier.weight(1f),
            ) { Text("Restore Save JSON") }
          }
        }
      }
    }

    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Game Guide", style = MaterialTheme.typography.titleMedium, color = AccentGold)
          Text("• Mining & Fishing use shared pools: every unlocked ore or fish rolls independently each round.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("• Cooking unlocks at Woodcutting 5 & Fishing 5, requires raw food + wood fuel, and runs concurrently alongside any primary activity.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("• Combat supports Melee & Ranged styles. Ranged bows/crossbows consume Arrows or Bolts.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("• Reach Level 130 in any skill to initiate a 5-minute Prestige cycle for permanent bonuses and Prestige Points.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
      }
    }
  }

  if (showImportDialog) {
    AlertDialog(
      onDismissRequest = { showImportDialog = false },
      containerColor = BgSurface,
      title = { Text("Restore Save JSON") },
      text = {
        OutlinedTextField(
          value = importText,
          onValueChange = { importText = it },
          label = { Text("Paste Save JSON") },
          maxLines = 5,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        OutlinedButton(
          onClick = {
            viewModel.importSaveString(importText)
            showImportDialog = false
            importText = ""
          },
          border = BorderStroke(1.dp, AccentSuccess),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
        ) { Text("Import") }
      },
      dismissButton = {
        TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
      },
    )
  }
}
