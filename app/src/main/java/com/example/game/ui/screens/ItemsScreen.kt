package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.game.ui.components.PixelSprite
import com.example.game.ui.components.RarityBadge
import com.example.game.ui.components.RaritySpriteBox
import com.example.game.ui.components.RarityVisuals
import com.example.game.ui.components.formatDuration
import com.example.game.ui.components.rarityCardSurface
import com.example.ui.theme.*
import kotlin.math.floor

enum class ItemsTab(val title: String) {
  INVENTORY("Inventory"),
  EQUIPMENT("Loadout"),
  FORGE("Forge"),
  COLLECTION("Collection"),
  PETS("Pets"),
}

@Composable
fun ItemsScreen(
  state: GameState,
  nowMs: Long,
  viewModel: GameViewModel,
  selectedTab: ItemsTab = ItemsTab.INVENTORY,
  onSelectTab: (ItemsTab) -> Unit = {},
) {
  var localTab by remember { mutableStateOf(selectedTab) }
  LaunchedEffect(selectedTab) { localTab = selectedTab }

  Column(modifier = Modifier.fillMaxSize()) {
    ScrollableTabRow(
      selectedTabIndex = localTab.ordinal,
      containerColor = BgSurface,
      contentColor = AccentPurple,
      edgePadding = 8.dp,
    ) {
      ItemsTab.entries.forEach { t ->
        Tab(
          selected = localTab == t,
          onClick = {
            localTab = t
            onSelectTab(t)
          },
          text = {
            Text(
              text = t.title,
              style = MaterialTheme.typography.labelLarge,
              color = if (localTab == t) TextPrimary else TextSecondary,
            )
          },
          modifier = Modifier.testTag("items_tab_${t.name.lowercase()}"),
        )
      }
    }
    HorizontalDivider(color = BorderSubtle)

    when (localTab) {
      ItemsTab.INVENTORY -> InventoryTabView(state, viewModel)
      ItemsTab.EQUIPMENT -> EquipmentLoadoutView(state, nowMs, viewModel)
      ItemsTab.FORGE -> ForgeTabView(state, viewModel)
      ItemsTab.COLLECTION -> CollectionTabView(state, viewModel)
      ItemsTab.PETS -> PetsTabView(state, viewModel)
    }
  }
}

private enum class AccordionSection(val title: String) {
  EQUIPPED("Equipped"),
  MELEE_GEAR("Melee Equipment"),
  RANGED_GEAR("Ranged Equipment"),
  SKILLING_GEAR("Skilling Equipment"),
  MATERIALS("Materials"),
  FOOD("Food"),
  POTIONS("Potions"),
  TREASURES("Treasures & Ammo"),
}

@Composable
private fun InventoryTabView(state: GameState, viewModel: GameViewModel) {
  var searchQuery by remember { mutableStateOf("") }
  var hideWeakerGear by remember { mutableStateOf(false) }
  var batchQty by remember { mutableIntStateOf(1) }
  var expandedSections by remember {
    mutableStateOf(setOf(AccordionSection.MATERIALS, AccordionSection.FOOD, AccordionSection.POTIONS, AccordionSection.TREASURES, AccordionSection.MELEE_GEAR))
  }
  var inspectedStack by remember { mutableStateOf<Pair<ItemDefinition, Long>?>(null) }
  var inspectedEquip by remember { mutableStateOf<EquipmentInstance?>(null) }

  fun isMatchesQuery(name: String): Boolean =
    searchQuery.isBlank() || name.contains(searchQuery, ignoreCase = true)

  val equippedBestTier = remember(state.loadouts, state.inventory.equipment) {
    state.loadouts.values.flatMap { it.values }.mapNotNull { state.inventory.equipment[it]?.rarity?.tier }.maxOrNull() ?: 1
  }

  val allEquip = remember(state.inventory.equipment, searchQuery, hideWeakerGear, equippedBestTier) {
    state.inventory.equipment.values.filter { inst ->
      val def = ItemCatalog.get(inst.itemId) ?: return@filter false
      if (!isMatchesQuery(def.name)) return@filter false
      if (hideWeakerGear && !GameEngine.isEquipmentEquipped(state, inst.instanceId) && inst.rarity.tier < equippedBestTier) {
        return@filter false
      }
      true
    }.sortedByDescending { it.rarity.tier }
  }

  val allStacks = remember(state.inventory.stacks, searchQuery) {
    state.inventory.stacks.entries.mapNotNull { (id, qty) ->
      if (qty <= 0L) return@mapNotNull null
      val def = ItemCatalog.get(id) ?: return@mapNotNull null
      if (!isMatchesQuery(def.name)) return@mapNotNull null
      def to qty
    }.sortedBy { it.first.name }
  }

  val sectionData: Map<AccordionSection, Pair<List<EquipmentInstance>, List<Pair<ItemDefinition, Long>>>> =
    remember(allEquip, allStacks, state.loadouts) {
      val equippedList = allEquip.filter { GameEngine.isEquipmentEquipped(state, it.instanceId) }
      val unequipped = allEquip.filterNot { GameEngine.isEquipmentEquipped(state, it.instanceId) }
      val meleeGear = unequipped.filter {
        val tags = ItemCatalog.get(it.itemId)?.loadoutTags.orEmpty()
        LoadoutType.MELEE in tags || (LoadoutType.RANGED !in tags && LoadoutType.SKILLING !in tags)
      }
      val rangedGear = unequipped.filter {
        val tags = ItemCatalog.get(it.itemId)?.loadoutTags.orEmpty()
        LoadoutType.RANGED in tags && LoadoutType.MELEE !in tags
      }
      val skillingGear = unequipped.filter {
        val tags = ItemCatalog.get(it.itemId)?.loadoutTags.orEmpty()
        LoadoutType.SKILLING in tags && LoadoutType.MELEE !in tags && LoadoutType.RANGED !in tags
      }
      val materials = allStacks.filter { (def, _) -> def.category == ItemCategory.RESOURCES || def.category == ItemCategory.COMPONENTS }
      val foods = allStacks.filter { (def, _) -> def.category == ItemCategory.COOKED_FOOD || def.category == ItemCategory.RAW_FOOD }
      val potions = allStacks.filter { (def, _) -> def.category == ItemCategory.POTIONS }
      val treasures = allStacks.filter { (def, _) -> def.category == ItemCategory.SPECIAL || def.category == ItemCategory.AMMUNITION }

      mapOf(
        AccordionSection.EQUIPPED to (equippedList to emptyList()),
        AccordionSection.MELEE_GEAR to (meleeGear to emptyList()),
        AccordionSection.RANGED_GEAR to (rangedGear to emptyList()),
        AccordionSection.SKILLING_GEAR to (skillingGear to emptyList()),
        AccordionSection.MATERIALS to (emptyList<EquipmentInstance>() to materials),
        AccordionSection.FOOD to (emptyList<EquipmentInstance>() to foods),
        AccordionSection.POTIONS to (emptyList<EquipmentInstance>() to potions),
        AccordionSection.TREASURES to (emptyList<EquipmentInstance>() to treasures),
      )
    }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
    Spacer(Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("INVENTORY", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Hide weaker gear", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Switch(checked = hideWeakerGear, onCheckedChange = { hideWeakerGear = it })
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
      placeholder = { Text("Search items...") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("inventory_search_input"),
    )
    Spacer(Modifier.height(6.dp))

    // Gear Actions: Auto-Equip Best + Bulk Sell
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = { viewModel.autoEquipBestGear() },
        enabled = state.inventory.equipment.isNotEmpty(),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (state.inventory.equipment.isNotEmpty()) AccentSuccess else BorderSubtle),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .weight(1f)
          .minimumInteractiveComponentSize()
          .testTag("auto_equip_btn"),
      ) {
        Icon(
          Icons.Outlined.AutoAwesome,
          contentDescription = "Auto-Equip Best Gear",
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Auto-Equip", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
      }

      OutlinedButton(
        onClick = { viewModel.bulkSellEquipment(Rarity.UNCOMMON.tier) },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("bulk_sell_btn"),
      ) {
        Text("Sell <= Uncommon", fontSize = 12.sp, fontWeight = FontWeight.Medium)
      }
    }

    // Use / Quick Action multiplier bar
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Use:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      listOf(1, 10, 100).forEach { q ->
        val sel = batchQty == q
        Surface(
          color = if (sel) AccentSuccess.copy(alpha = 0.14f) else BgSurface,
          shape = RoundedCornerShape(6.dp),
          border = BorderStroke(1.dp, if (sel) AccentSuccess else BorderSubtle),
          modifier = Modifier.clickable { batchQty = q },
        ) {
          Text(
            text = "${q}x",
            style = MaterialTheme.typography.labelMedium,
            color = if (sel) AccentSuccess else TextSecondary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      contentPadding = PaddingValues(bottom = 20.dp),
    ) {
      AccordionSection.entries.forEach { section ->
        val (eqList, stList) = sectionData[section] ?: (emptyList<EquipmentInstance>() to emptyList())
        val count = eqList.size + stList.size
        val isOpen = section in expandedSections

        item(key = "hdr_${section.name}") {
          Surface(
            color = BgSurface,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                expandedSections = if (isOpen) expandedSections - section else expandedSections + section
              },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("${section.title} ($count)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Icon(
                imageVector = if (isOpen) Icons.Outlined.ArrowDropDown else Icons.Outlined.PlayArrow,
                contentDescription = if (isOpen) "Collapse" else "Expand",
                tint = AccentXp,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        if (isOpen) {
          items(eqList, key = { it.instanceId }) { inst ->
            val def = ItemCatalog.get(inst.itemId) ?: return@items
            val equipped = GameEngine.isEquipmentEquipped(state, inst.instanceId)
            val reserved = inst.instanceId in state.inventory.reservedEquipmentIds
            val raritySpec = RarityVisuals.forRarity(inst.rarity)
            val cardShape = RoundedCornerShape(8.dp)

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .rarityCardSurface(inst.rarity, cardShape)
                .clickable { inspectedEquip = inst },
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                RaritySpriteBox(def.spriteKey, inst.rarity, size = 28.dp)
                Column(modifier = Modifier.weight(1f)) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = "${def.name}${if (inst.enhancementLevel > 0) " +${inst.enhancementLevel}" else ""}",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (inst.rarity.tier >= 11) raritySpec.primaryColor else TextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                    RarityBadge(inst.rarity)
                  }
                  Text(
                    text = buildString {
                      append("T${inst.rarity.tier} • ")
                      append(def.slot?.displayName ?: "")
                      if (equipped) append(" • EQUIPPED")
                      if (reserved) append(" • FORGE")
                      if (inst.locked) append(" • LOCKED")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (equipped) AccentSuccess else TextSecondary,
                  )
                }
                IconButton(onClick = { viewModel.toggleLockEquipment(inst.instanceId) }, modifier = Modifier.size(36.dp)) {
                  Icon(
                    if (inst.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                    contentDescription = "Toggle lock",
                    tint = if (inst.locked) AccentGold else TextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          items(stList, key = { "${section.name}_${it.first.id}" }) { (def, qty) ->
            val reserved = state.inventory.reservedStacks[def.id] ?: 0L
            val isChest = def.id == "treasure_chest" || def.id == "old_chest"
            Surface(
              color = BgSurface,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (isChest) AccentGold.copy(alpha = 0.55f) else BorderSubtle),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { inspectedStack = def to qty },
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                PixelSprite(def.spriteKey, size = 26.dp)
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(def.name, style = MaterialTheme.typography.labelLarge)
                    Text("x${BalanceConfig.formatNumber(qty)}", style = TabularTextStyle.copy(fontSize = 12.sp), color = TextSecondary)
                  }
                  if (reserved > 0L) {
                    Text("Reserved: $reserved", style = MaterialTheme.typography.labelSmall, color = AccentAmber)
                  }
                }
                when {
                  isChest -> OutlinedButton(
                    onClick = { viewModel.openTreasureChest(def.id) },
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, AccentGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp),
                  ) { Text("Open", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                  def.potionEffect != null -> OutlinedButton(
                    onClick = { viewModel.drinkPotion(def.id) },
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, AccentSuccess),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp),
                  ) { Text("Use", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                  else -> {
                    val avail = GameEngine.availableStack(state, def.id)
                    val sellQty = batchQty.toLong().coerceAtMost(avail)
                    if (sellQty > 0L && def.sellValue > 0L) {
                      OutlinedButton(
                        onClick = { viewModel.sellStackItem(def.id, sellQty) },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp),
                      ) { Text("Sell ${sellQty}x", fontSize = 11.sp) }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  inspectedStack?.let { (def, qty) ->
    val avail = GameEngine.availableStack(state, def.id)
    AlertDialog(
      onDismissRequest = { inspectedStack = null },
      containerColor = BgSurface,
      title = { Text("${def.name} (x$qty)", color = AccentGold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(def.description)
          Text("Sources: ${def.sources}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          Text("Uses: ${def.uses}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          Text("Available (Unreserved): $avail", style = MaterialTheme.typography.labelMedium, color = AccentXp)
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (def.id == "treasure_chest" || def.id == "old_chest") {
            OutlinedButton(
              onClick = {
                inspectedStack = null
                viewModel.openTreasureChest(def.id)
              },
              border = BorderStroke(1.dp, AccentGold),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
            ) { Text("Open") }
          }
          if (def.slot != null) {
            Button(onClick = {
              viewModel.equipStackToRanged(def.id)
              inspectedStack = null
            }) { Text("Equip") }
          }
          if (def.potionEffect != null) {
            Button(onClick = {
              viewModel.drinkPotion(def.id)
              inspectedStack = null
            }) { Text("Drink") }
          }
          if (avail > 0L) {
            OutlinedButton(
              onClick = {
                viewModel.sellStackItem(def.id, avail)
                inspectedStack = null
              },
              border = BorderStroke(1.dp, AccentGold),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
            ) { Text("Sell Avail") }
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { inspectedStack = null }) { Text("Close") }
      },
    )
  }

  inspectedEquip?.let { inst ->
    val def = ItemCatalog.get(inst.itemId)
    if (def != null) {
      val mult = inst.rarity.statMultiplier * BalanceConfig.enhancementMultiplier(inst.enhancementLevel)
      val targetLoadout = when {
        LoadoutType.SKILLING in def.loadoutTags && LoadoutType.MELEE !in def.loadoutTags -> LoadoutType.SKILLING
        LoadoutType.RANGED in def.loadoutTags && LoadoutType.MELEE !in def.loadoutTags -> LoadoutType.RANGED
        else -> LoadoutType.MELEE
      }
      val currentlyEquippedId = def.slot?.let { state.loadouts[targetLoadout]?.get(it) }
      val currentInst = currentlyEquippedId?.let { state.inventory.equipment[it] }
      val currentDef = currentInst?.itemId?.let { ItemCatalog.get(it) }

      AlertDialog(
        onDismissRequest = { inspectedEquip = null },
        containerColor = BgSurface,
        title = {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RaritySpriteBox(def.spriteKey, inst.rarity, size = 30.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text("${inst.rarity.displayName} ${def.name}", color = RarityVisuals.forRarity(inst.rarity).primaryColor)
              Text("Tier ${inst.rarity.tier}/21 • Enhancement +${inst.enhancementLevel} • Req ${def.requiredSkill?.displayName ?: "Level"} ${def.requiredLevel}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
          }
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(def.description, style = MaterialTheme.typography.bodyMedium)
            val dmgMax = floor(def.baseStats.maxDamage * mult).toInt()
            val dmgMin = floor(def.baseStats.minDamage * mult).toInt()
            val acc = floor(def.baseStats.accuracy * mult).toInt()
            val arm = floor(def.baseStats.defense * mult).toInt()
            if (dmgMax > 0) Text("Damage: $dmgMin - $dmgMax", color = TextPrimary)
            if (acc > 0) Text("Accuracy: +$acc", color = TextPrimary)
            if (arm > 0) Text("Defense: +$arm", color = TextPrimary)
            if (def.baseStats.gatheringSpeedPct > 0) Text("Gathering Speed: +${String.format("%.1f%%", def.baseStats.gatheringSpeedPct * inst.rarity.percentBonusScale)}", color = AccentSuccess)

            if (currentInst != null && currentDef != null && currentInst.instanceId != inst.instanceId) {
              HorizontalDivider(color = BorderSubtle)
              Text("Equipped in ${targetLoadout.displayName}: ${currentInst.rarity.displayName} ${currentDef.name}", style = MaterialTheme.typography.labelSmall, color = AccentXp)
            }
          }
        },
        confirmButton = {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            def.loadoutTags.forEach { ld ->
              OutlinedButton(
                onClick = {
                  viewModel.equipInstance(inst.instanceId, ld)
                  inspectedEquip = null
                },
                border = BorderStroke(1.dp, AccentSuccess),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
              ) { Text("Equip (${ld.displayName})") }
            }
            if (!inst.locked && !GameEngine.isEquipmentEquipped(state, inst.instanceId)) {
              OutlinedButton(onClick = {
                viewModel.sellEquipment(inst.instanceId)
                inspectedEquip = null
              }) { Text("Sell") }
            }
          }
        },
        dismissButton = {
          TextButton(onClick = { inspectedEquip = null }) { Text("Close") }
        },
      )
    }
  }
}

@Composable
private fun EquipmentLoadoutView(state: GameState, nowMs: Long, viewModel: GameViewModel) {
  var loadout by remember { mutableStateOf(LoadoutType.MELEE) }
  var showDetailedStats by remember { mutableStateOf(false) }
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
  val equipped = state.loadouts[loadout].orEmpty()

  val activePet = state.activePetId?.let { WorldCatalog.getPet(it) }
  val activePetRank = state.activePetId?.let { state.ownedPets[it] ?: 1 } ?: 0
  val activeBuffCount = state.activePotions.count { it.expiresAtMs > nowMs } + state.activeBlessings.count { it.expiresAtMs > nowMs }
  val bestToolsByKind = remember(state.inventory.equipment) {
    val best = mutableMapOf<ToolKind, Pair<Int, EquipmentInstance>>()
    for (inst in state.inventory.equipment.values) {
      val def = ItemCatalog.get(inst.itemId) ?: continue
      val kind = def.toolKind ?: continue
      val score = def.requiredLevel * 10 + inst.rarity.tier
      val prev = best[kind]
      if (prev == null || score > prev.first) {
        best[kind] = score to inst
      }
    }
    best.mapValues { it.value.second }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    // 1. 3-tile Top Summary Strip (Screenshot 14)
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
          Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Pet", fontSize = 10.sp, color = TextSecondary)
            Text(activePet?.let { "${it.name} R$activePetRank" } ?: "None", style = MaterialTheme.typography.labelLarge, color = AccentGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
          Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Active Boosts", fontSize = 10.sp, color = TextSecondary)
            Text("$activeBuffCount Active", style = MaterialTheme.typography.labelLarge, color = AccentXp, maxLines = 1)
          }
        }
        Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
          Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Collection", fontSize = 10.sp, color = TextSecondary)
            val bonusPct = (state.discoveredItemIds.size / 10) * 2
            Text("+$bonusPct% Eff", style = MaterialTheme.typography.labelLarge, color = AccentSuccess, maxLines = 1)
          }
        }
      }
    }

    // 2. My Stats Card (Screenshot 14 — Melee & Ranged ONLY, NO Magic!)
    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("My Stats", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
              text = if (showDetailedStats) "Hide Details" else "Details",
              style = MaterialTheme.typography.labelMedium,
              color = AccentXp,
              modifier = Modifier.clickable { showDetailedStats = !showDetailedStats },
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            CombatStatChip("ATK", stats.attackLevel.toString(), AccentDanger)
            CombatStatChip("STR", stats.strengthLevel.toString(), AccentAmber)
            CombatStatChip("DEF", stats.defenseLevel.toString(), AccentXp)
            CombatStatChip("RNG", stats.rangedLevel.toString(), AccentSuccess)
            CombatStatChip("LS", "${stats.lifestealPct.toInt()}%", AccentPurple)
            CombatStatChip("DR", "${stats.damageReductionPct.toInt()}%", TextPrimary)
          }
          if (showDetailedStats) {
            HorizontalDivider(color = BorderSubtle)
            Text("HP: ${stats.maxHp} • Dmg: ${stats.minDamage}-${stats.maxDamage} • Acc: ${stats.accuracy} • Def: ${stats.defense}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            Text("Gather Spd: +${stats.gatheringSpeedBonusPct.toInt()}% • Prod Spd: +${stats.productionSpeedBonusPct.toInt()}% • Rare Find: +${stats.rareFindBonusPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          }
        }
      }
    }

    // 3. 3 Loadout Selector Pills + Auto-Equip for active loadout
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          LoadoutType.entries.forEach { lt ->
            val selected = loadout == lt
            Surface(
              color = if (selected) AccentPurple.copy(alpha = 0.16f) else BgSurface,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (selected) AccentPurple else BorderSubtle),
              modifier = Modifier
                .weight(1f)
                .clickable { loadout = lt }
                .testTag("loadout_${lt.name.lowercase()}"),
            ) {
              Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(lt.displayName, style = MaterialTheme.typography.labelLarge, color = if (selected) AccentPurple else TextSecondary)
              }
            }
          }
        }
        OutlinedButton(
          onClick = { viewModel.autoEquipBestGear(loadout) },
          enabled = state.inventory.equipment.isNotEmpty(),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, if (state.inventory.equipment.isNotEmpty()) AccentSuccess else BorderSubtle),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("auto_equip_loadout_btn"),
        ) {
          Icon(Icons.Outlined.AutoAwesome, contentDescription = "Auto-Equip ${loadout.displayName} Best Gear", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Auto-Equip Best ${loadout.displayName}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }

    // 4. 4-Column Equipment Paperdoll Grid (Screenshot 14)
    item {
      val orderedSlots = listOf(
        EquipmentSlot.HELMET, EquipmentSlot.AMULET, EquipmentSlot.CAPE, EquipmentSlot.ACCESSORY,
        EquipmentSlot.MAIN_HAND, EquipmentSlot.CHEST, EquipmentSlot.OFF_HAND, EquipmentSlot.GLOVES,
        EquipmentSlot.LEGS, EquipmentSlot.BOOTS, EquipmentSlot.RING, EquipmentSlot.AMMUNITION,
      )
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        orderedSlots.chunked(4).forEach { rowSlots ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rowSlots.forEach { slot ->
              val idOrInst = equipped[slot]
              val inst = idOrInst?.let { state.inventory.equipment[it] }
              val def = inst?.itemId?.let { ItemCatalog.get(it) } ?: idOrInst?.let { ItemCatalog.get(it) }
              val slotShape = RoundedCornerShape(8.dp)
              val slotModifier = if (inst != null) {
                Modifier
                  .weight(1f)
                  .height(86.dp)
                  .rarityCardSurface(inst.rarity, slotShape)
                  .clickable { viewModel.unequipSlot(loadout, slot) }
              } else {
                Modifier
                  .weight(1f)
                  .height(86.dp)
                  .clip(slotShape)
                  .background(BgSurface, slotShape)
                  .border(1.dp, BorderSubtle, slotShape)
                  .clickable(enabled = idOrInst != null) { viewModel.unequipSlot(loadout, slot) }
              }

              Box(modifier = slotModifier) {
                Column(
                  modifier = Modifier.fillMaxSize().padding(6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(slot.displayName, fontSize = 9.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  if (def != null) {
                    RaritySpriteBox(def.spriteKey, inst?.rarity, size = 26.dp)
                    Text(
                      text = def.name,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Medium,
                      color = inst?.let { RarityVisuals.forRarity(it.rarity).primaryColor } ?: TextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  } else {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = BorderSubtle, modifier = Modifier.size(22.dp))
                    Text("Empty", fontSize = 9.sp, color = TextSecondary)
                  }
                }
              }
            }
          }
        }
      }
    }

    // 5. TOOLS 3-card row (Screenshot 14)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("TOOLS", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        val toolKinds = listOf(
          ToolKind.AXE to "Axe",
          ToolKind.PICKAXE to "Pickaxe",
          ToolKind.FISHING_ROD to "Rod",
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          toolKinds.forEach { (kind, label) ->
            val bestInst = bestToolsByKind[kind]
            val bestDef = bestInst?.itemId?.let { ItemCatalog.get(it) }
            val toolShape = RoundedCornerShape(8.dp)
            val toolModifier = if (bestInst != null) {
              Modifier.weight(1f).rarityCardSurface(bestInst.rarity, toolShape)
            } else {
              Modifier
                .weight(1f)
                .clip(toolShape)
                .background(BgSurface, toolShape)
                .border(1.dp, BorderSubtle, toolShape)
            }

            Box(modifier = toolModifier) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(label, fontSize = 10.sp, color = TextSecondary)
                RaritySpriteBox(
                  spriteKey = bestDef?.spriteKey ?: when (kind) {
                    ToolKind.AXE -> "tool_axe"
                    ToolKind.PICKAXE -> "tool_pickaxe"
                    ToolKind.FISHING_ROD -> "tool_rod"
                  },
                  rarity = bestInst?.rarity,
                  size = 24.dp,
                )
                Text(
                  text = bestDef?.name ?: "Starter",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = bestInst?.let { RarityVisuals.forRarity(it.rarity).primaryColor } ?: TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ForgeTabView(state: GameState, viewModel: GameViewModel) {
  val groups = remember(state.inventory.equipment, state.loadouts, state.inventory.reservedEquipmentIds) {
    state.inventory.equipment.values
      .filter { !it.locked && !GameEngine.isEquipmentEquipped(state, it.instanceId) && it.instanceId !in state.inventory.reservedEquipmentIds && it.rarity.nextTier() != null }
      .groupBy { it.itemId to it.rarity }
      .filter { (key, list) -> list.size >= key.second.forgeDuplicatesRequired }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, AccentPurple)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("The Forge", style = MaterialTheme.typography.titleMedium, color = AccentPurple)
          Text("Fuse duplicate unlocked, unequipped gear of matching rarity over time to ascend to the next rarity tier.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
      }
    }

    if (groups.isEmpty()) {
      item {
        Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle)) {
          Text(
            text = "No forgeable duplicate sets ready yet (requires 3 matching unlocked, unequipped items).",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    items(groups.entries.toList(), key = { "${it.key.first}_${it.key.second.name}" }) { (key, instances) ->
      val (itemId, rarity) = key
      val def = ItemCatalog.get(itemId) ?: return@items
      val nextRarity = rarity.nextTier() ?: return@items
      val req = rarity.forgeDuplicatesRequired
      val goldCost = (def.sellValue * rarity.forgeGoldCostMultiplier * 2.0).toLong().coerceAtLeast(100L)

      val forgeShape = RoundedCornerShape(10.dp)
      Box(modifier = Modifier.fillMaxWidth().rarityCardSurface(nextRarity, forgeShape)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          RaritySpriteBox(def.spriteKey, nextRarity, size = 30.dp)
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("${req}x ${def.name}", style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              RarityBadge(rarity)
              Text("→", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              RarityBadge(nextRarity)
            }
            Text("Owned: ${instances.size} • Cost: ${BalanceConfig.formatNumber(goldCost)}g • Time: ${rarity.forgeDurationSec}s", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          }
          OutlinedButton(
            onClick = { viewModel.startForgeUpgrade(instances.take(req).map { it.instanceId }) },
            enabled = state.gold >= goldCost,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (state.gold >= goldCost) AccentPurple else BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentPurple),
          ) { Text("Forge") }
        }
      }
    }
  }
}

@Composable
private fun CollectionTabView(state: GameState, viewModel: GameViewModel) {
  val catalogItems = remember { ItemCatalog.items.values.toList() }
  val equipmentCountById = remember(state.inventory.equipment) {
    val counts = HashMap<String, Int>()
    for (inst in state.inventory.equipment.values) {
      counts[inst.itemId] = (counts[inst.itemId] ?: 0) + 1
    }
    counts
  }
  val totalCatalog = catalogItems.size
  val discovered = state.discoveredItemIds.size
  val milestones = remember { listOf(10, 25, 50, 100, 150) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Surface(color = BgSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, AccentGold)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Realm Collection: $discovered / $totalCatalog Discovered", style = MaterialTheme.typography.titleMedium, color = AccentGold)
          Text("Every 10 discovered items grants +2% permanent Combat & Skilling efficiency. Selling items never erases discoveries.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          Text("Rarities Discovered: ${state.discoveredRarities.size} / ${Rarity.entries.size}", style = MaterialTheme.typography.labelSmall, color = AccentXp)
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(milestones, key = { it }) { m ->
          val claimed = m in state.claimedCollectionMilestones
          val ready = discovered >= m && !claimed
          OutlinedButton(
            onClick = { viewModel.claimCollectionMilestone(m) },
            enabled = ready,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (ready) AccentSuccess else BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = if (claimed) TextSecondary else AccentSuccess,
            ),
          ) {
            Text(if (claimed) "$m Claimed" else "Claim $m (${m * 50}g)")
          }
        }
      }
    }

    items(catalogItems, key = { it.id }) { item ->
      val isDisc = item.id in state.discoveredItemIds
      val owned = state.inventory.stacks[item.id] ?: (equipmentCountById[item.id] ?: 0).toLong()
      Surface(color = BgSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSubtle)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PixelSprite(item.spriteKey, size = 24.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.labelLarge, color = if (isDisc) TextPrimary else TextSecondary)
            Text(if (isDisc) "Discovered • Owned: $owned" else "Undiscovered (${item.sources})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          }
        }
      }
    }
  }
}

@Composable
private fun PetsTabView(state: GameState, viewModel: GameViewModel) {
  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 10.dp),
  ) {
    item {
      Text("Collectible Pets (1 Active Slot). Duplicate drops permanently rank up your pet!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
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
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PixelSprite(pet.spriteKey, size = 32.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (owned) "${pet.name} (Rank $rank)" else "${pet.name} (Locked)",
              style = MaterialTheme.typography.labelLarge,
              color = if (owned) TextPrimary else TextSecondary,
            )
            Text("${pet.description} • Source: ${pet.sourceHint}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          }
          if (owned) {
            OutlinedButton(
              onClick = { viewModel.setActivePet(pet.id) },
              enabled = !active,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (active) AccentSuccess else AccentGold),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = if (active) AccentSuccess else AccentGold),
            ) { Text(if (active) "Active" else "Equip") }
          }
        }
      }
    }
  }
}
