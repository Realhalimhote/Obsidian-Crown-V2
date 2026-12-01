package com.example.game.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ads.AdRewardType
import com.example.game.ads.RewardedAdAvailability
import com.example.game.ads.RewardedAdSession
import com.example.game.data.BalanceConfig
import com.example.game.data.ItemCatalog
import com.example.game.data.WorldCatalog
import com.example.game.engine.CombatCalculator
import com.example.game.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Top status bar matching the dark obsidian idle RPG layout:
 * Left brand mark ("OBSIDIAN CROWN"), center green HP bar, right Gold & Kills counters.
 */
@Composable
fun TopHudBar(
  state: GameState,
  nowMs: Long,
  modifier: Modifier = Modifier,
) {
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
    CombatCalculator.computeDerivedStats(state, LoadoutType.MELEE, nowMs)
  }
  val totalKills = remember(state.monsterKills) { state.monsterKills.values.sum() }
  val hpFrac = (state.currentHp.toFloat() / stats.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)

  Surface(
    color = BgPrimary,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = buildAnnotatedString {
            withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.ExtraBold)) {
              append("OBSIDIAN ")
            }
            withStyle(SpanStyle(color = AccentPurple, fontWeight = FontWeight.ExtraBold)) {
              append("CROWN")
            }
          },
          fontSize = 11.sp,
          maxLines = 1,
        )

        // Centered HP bar with overlaid numeric label
        Box(
          modifier = Modifier
            .weight(1f)
            .height(18.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF1A2421))
            .border(1.dp, BorderSubtle, RoundedCornerShape(3.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .fillMaxHeight()
              .fillMaxWidth(hpFrac)
              .align(Alignment.CenterStart)
              .background(AccentSuccess),
          )
          Text(
            text = "${state.currentHp} / ${stats.maxHp} HP",
            style = TabularTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 1,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(Icons.Outlined.MonetizationOn, contentDescription = "Gold", tint = AccentGold, modifier = Modifier.size(13.dp))
            Text(
              text = BalanceConfig.formatNumber(state.gold),
              style = TabularTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
              color = TextPrimary,
              maxLines = 1,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(Icons.Outlined.Dangerous, contentDescription = "Kills", tint = TextSecondary, modifier = Modifier.size(13.dp))
            Text(
              text = BalanceConfig.formatNumber(totalKills),
              style = TabularTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
              color = TextPrimary,
              maxLines = 1,
            )
          }
        }
      }
      HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
    }
  }
}

/**
 * Top persistent activity strip right under the HP bar:
 * Primary activity (purple progress bar + red-outlined Stop pill) + concurrent Passive Cooking (amber progress bar).
 */
@Composable
fun PersistentActivityStatusBar(
  state: GameState,
  onStopPrimary: () -> Unit,
  onCancelCooking: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val act = state.primaryActivity
  val cook = state.cookingBatch
  if (act.type == PrimaryActivityType.IDLE && cook == null) return

  Surface(
    color = BgSurface,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column {
      if (act.type != PrimaryActivityType.IDLE) {
        val progress = if (act.effectiveDurationMs > 0L) {
          (act.elapsedMs.toFloat() / act.effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val spriteKey = when (act.type) {
          PrimaryActivityType.MINING -> "tool_pickaxe"
          PrimaryActivityType.FISHING -> "tool_rod"
          PrimaryActivityType.WOODCUTTING -> "tool_axe"
          PrimaryActivityType.SMITHING, PrimaryActivityType.FORGING -> "skill_smithing"
          PrimaryActivityType.CRAFTING -> "skill_crafting"
          PrimaryActivityType.ALCHEMY -> "potion_healing"
          PrimaryActivityType.ENCHANTING -> "gem_crystal_shard"
          PrimaryActivityType.PRAYER -> "bones_bones"
          PrimaryActivityType.THIEVING -> "skill_thieving"
          PrimaryActivityType.COMBAT, PrimaryActivityType.HUNTING -> "weapon_sword"
          PrimaryActivityType.PRESTIGE -> "gem_crystal_shard"
          PrimaryActivityType.IDLE -> "weapon_sword"
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PixelSprite(spriteKey, size = 18.dp)
          Text(
            text = act.targetName,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = act.type.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .height(5.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(BgPrimary),
          ) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(if (act.type == PrimaryActivityType.COMBAT || act.type == PrimaryActivityType.HUNTING) AccentDanger else AccentPurple),
            )
          }
          OutlinedButton(
            onClick = onStopPrimary,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, AccentDanger),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentDanger),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
              .height(26.dp)
              .testTag("stop_primary_activity_btn"),
          ) {
            Text("Stop", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }

      if (cook != null) {
        val cookProg = if (cook.effectiveDurationMs > 0L) {
          (cook.elapsedMs.toFloat() / cook.effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PixelSprite("skill_cooking", size = 16.dp)
          Text(
            text = "${cook.foodName} (${cook.completedPortions}/${cook.totalPortions})",
            style = MaterialTheme.typography.labelSmall,
            color = AccentCooking,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .height(4.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(BgPrimary),
          ) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(cookProg)
                .background(AccentCooking),
            )
          }
          OutlinedButton(
            onClick = onCancelCooking,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, AccentCooking),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentCooking),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
              .height(24.dp)
              .testTag("cancel_cooking_status_btn"),
          ) {
            Text("Stop", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
      HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
    }
  }
}

/**
 * Compact Season / Weather pill + Citadel Efficiency pill strip matching Screenshots 5, 6, 10.
 */
@Composable
fun WeatherCitadelStrip(
  state: GameState,
  nowMs: Long,
  modifier: Modifier = Modifier,
) {
  val weather = CombatCalculator.getWeather(nowMs)
  val season = CombatCalculator.getSeason(nowMs)
  val activeTownBuffs = state.townBuffExpiresAtMs.count { it.value > nowMs }
  val citadelPct = 100 + activeTownBuffs * 12

  val weatherColor = when (weather) {
    WeatherType.CLEAR -> AccentGold
    WeatherType.RAIN -> AccentXp
    WeatherType.FOG -> TextSecondary
    WeatherType.SNOW -> AccentPurple
  }
  val seasonColor = when (season) {
    SeasonType.SPRING -> AccentSuccess
    SeasonType.SUMMER -> AccentGold
    SeasonType.AUTUMN -> AccentAmber
    SeasonType.WINTER -> AccentXp
  }

  val remWeatherMs = 7_200_000L - (nowMs % 7_200_000L)

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      color = BgSurface,
      shape = RoundedCornerShape(8.dp),
      border = BorderStroke(1.dp, BorderSubtle),
      modifier = Modifier.weight(1f),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Outlined.Eco, contentDescription = null, tint = seasonColor, modifier = Modifier.size(14.dp))
            Text(season.displayName, style = MaterialTheme.typography.labelLarge, color = seasonColor)
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = weatherColor, modifier = Modifier.size(14.dp))
            Text(weather.displayName, style = MaterialTheme.typography.labelLarge, color = weatherColor)
          }
        }
        Text(
          text = formatDuration(remWeatherMs),
          style = TabularTextStyle.copy(fontSize = 11.sp),
          color = TextSecondary,
        )
      }
    }

    Surface(
      color = BgSurface,
      shape = RoundedCornerShape(8.dp),
      border = BorderStroke(1.dp, BorderSubtle),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(Icons.Outlined.Castle, contentDescription = "Citadel Bonus", tint = AccentGold, modifier = Modifier.size(14.dp))
        Text(
          text = "$citadelPct%",
          style = TabularTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
          color = AccentGold,
        )
      }
    }
  }
}

/**
 * Custom Canvas retro pixel-art diorama banner for Skill Detail screens (Screenshot 10).
 */
@Composable
fun AnimatedSkillSceneBanner(
  skill: SkillId,
  season: SeasonType,
  isActive: Boolean,
  modifier: Modifier = Modifier,
) {
  var pulse by remember { mutableIntStateOf(0) }
  LaunchedEffect(isActive) {
    if (!isActive) return@LaunchedEffect
    while (true) {
      delay(450L)
      pulse = (pulse + 1) % 4
    }
  }

  val foliageColor = when (season) {
    SeasonType.SPRING -> Color(0xFF4CAF50)
    SeasonType.SUMMER -> Color(0xFF66BB6A)
    SeasonType.AUTUMN -> Color(0xFFD97228)
    SeasonType.WINTER -> Color(0xFF9AC8E8)
  }
  val skyTop = when (skill) {
    SkillId.MINING -> Color(0xFF131522)
    SkillId.FISHING -> Color(0xFF101C2C)
    SkillId.COOKING -> Color(0xFF211412)
    else -> Color(0xFF121824)
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(104.dp)
      .clip(RoundedCornerShape(8.dp))
      .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp)),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      drawRect(Brush.verticalGradient(listOf(skyTop, Color(0xFF1C2030))))

      val px = (h / 24f).coerceAtLeast(3f)
      // Ground layer
      val groundY = h * 0.74f
      val groundColor = if (skill == SkillId.FISHING) Color(0xFF1D4D73) else Color(0xFF2A2633)
      drawRect(groundColor, topLeft = Offset(0f, groundY), size = Size(w, h - groundY))
      drawRect(Color(0xFF3A3446), topLeft = Offset(0f, groundY), size = Size(w, px))

      // Foliage & ambient particles
      for (i in 0..5) {
        val bx = w * (0.06f + i * 0.17f)
        drawRect(foliageColor.copy(alpha = 0.85f), Offset(bx, px * 2f), Size(px * 4f, px * 2f))
        drawRect(AccentGold.copy(alpha = 0.7f), Offset(bx + px, px * 3f), Size(px * 2f, px))
      }

      // Hero sprite silhouette (centered-left)
      val heroX = w * 0.36f
      val swingOffset = if (isActive && pulse % 2 == 1) px else 0f
      // Boots + Legs
      drawRect(Color(0xFF3E4A59), Offset(heroX, groundY - px * 4f), Size(px * 3f, px * 4f))
      // Tunic
      drawRect(Color(0xFF4C8077), Offset(heroX - px * 0.5f, groundY - px * 8f), Size(px * 4f, px * 4f))
      // Head + Crown
      drawRect(Color(0xFFE5B89B), Offset(heroX, groundY - px * 11f), Size(px * 3f, px * 3f))
      drawRect(AccentGold, Offset(heroX, groundY - px * 12f), Size(px * 3f, px))
      // Tool / Weapon arm
      drawRect(Color(0xFF9EB0C4), Offset(heroX + px * 3.5f, groundY - px * 9f + swingOffset), Size(px * 4f, px * 1.4f))

      // Skill-specific centerpiece on right
      val targetX = w * 0.56f
      when (skill) {
        SkillId.MINING -> {
          // Glowing Amethyst Crystal Boulder matching Screenshot 10
          drawRect(Color(0xFF4F5565), Offset(targetX, groundY - px * 9f), Size(px * 10f, px * 9f))
          drawRect(Color(0xFF3A3F4D), Offset(targetX - px, groundY - px * 7f), Size(px * 12f, px * 6f))
          drawRect(Color(0xFF8E5AE8), Offset(targetX + px * 2f, groundY - px * 7f), Size(px * 6f, px * 5f))
          drawRect(Color(0xFFCFA8FF), Offset(targetX + px * 3.5f, groundY - px * 6f), Size(px * 3f, px * 3f))
          if (isActive && pulse == 1) {
            drawRect(AccentGold, Offset(targetX + px, groundY - px * 8f), Size(px * 1.5f, px * 1.5f))
          }
        }
        SkillId.FISHING -> {
          // Pier & shimmering water ripples
          drawRect(Color(0xFF704B2D), Offset(w * 0.25f, groundY - px * 2f), Size(w * 0.22f, px * 2.5f))
          val rippleShift = if (isActive) pulse * px * 1.2f else 0f
          drawRect(Color(0xFF7CC6F2), Offset(targetX + rippleShift, groundY + px * 2f), Size(px * 6f, px))
          drawRect(Color(0xFF7CC6F2), Offset(targetX + px * 3f - rippleShift, groundY + px * 4f), Size(px * 4f, px))
        }
        SkillId.WOODCUTTING -> {
          // Trunk & Canopy
          drawRect(Color(0xFF6B462B), Offset(targetX + px * 3f, groundY - px * 11f), Size(px * 3f, px * 11f))
          drawRect(foliageColor, Offset(targetX, groundY - px * 16f), Size(px * 9f, px * 6f))
        }
        SkillId.COOKING -> {
          // Hearth & Cauldron
          drawRect(Color(0xFF7B4333), Offset(targetX, groundY - px * 8f), Size(px * 9f, px * 8f))
          drawRect(Color(0xFFFF8822), Offset(targetX + px * 2f, groundY - px * 3f), Size(px * 5f, px * 3f))
          drawRect(AccentGold, Offset(targetX + px * 3f, groundY - px * 2f + swingOffset), Size(px * 3f, px * 2f))
        }
        else -> {
          // Anvil / Altar centerpiece
          drawRect(Color(0xFF6D7685), Offset(targetX + px, groundY - px * 5f), Size(px * 8f, px * 5f))
          drawRect(AccentGold, Offset(targetX + px * 2.5f, groundY - px * 6f), Size(px * 5f, px))
        }
      }
    }
  }
}

/**
 * Floating dark capsule action drop pill right above the bottom navigation bar.
 */
@Composable
fun FloatingXpDropToast(
  message: String?,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = message != null,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    if (message != null) {
      Surface(
        color = BgSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        shadowElevation = 6.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = AccentXp, modifier = Modifier.size(14.dp))
          Text(
            text = message,
            style = TabularTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun RarityBadge(rarity: Rarity) {
  val spec = RarityVisuals.forRarity(rarity)
  val shape = RoundedCornerShape(4.dp)
  Text(
    text = if (rarity.tier >= 11) "T${rarity.tier} ${rarity.displayName}" else rarity.displayName,
    style = MaterialTheme.typography.labelSmall.copy(
      fontWeight = if (rarity.tier >= 8) FontWeight.Bold else FontWeight.Medium,
    ),
    color = spec.primaryColor,
    maxLines = 1,
    modifier = Modifier
      .clip(shape)
      .background(spec.badgeBackgroundBrush, shape)
      .border(1.dp, spec.badgeBorderBrush, shape)
      .padding(horizontal = 6.dp, vertical = 2.dp),
  )
}

@Composable
fun RaritySpriteBox(
  spriteKey: String,
  rarity: Rarity?,
  size: androidx.compose.ui.unit.Dp = 28.dp,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(7.dp)
  if (rarity == null) {
    PixelSprite(spriteKey, size = size, modifier = modifier)
  } else {
    val spec = RarityVisuals.forRarity(rarity)
    Box(
      modifier = modifier
        .size(size + 8.dp)
        .clip(shape)
        .background(spec.spritePedestalBrush, shape)
        .border(
          width = if (rarity.tier >= 11) 1.dp else 0.75.dp,
          brush = spec.borderBrush,
          shape = shape,
        ),
      contentAlignment = Alignment.Center,
    ) {
      PixelSprite(spriteKey, size = size)
    }
  }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
  Column(modifier = Modifier.padding(vertical = 4.dp)) {
    Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    if (subtitle != null) {
      Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
  }
}

/**
 * "Welcome Back!" offline summary modal matching Screenshot 7.
 */
@Composable
fun OfflineReportDialog(
  report: OfflineReport,
  onClaimNormal: () -> Unit,
  onWatchAdDouble: () -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  AlertDialog(
    onDismissRequest = onClaimNormal,
    containerColor = BgSurface,
    shape = RoundedCornerShape(14.dp),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Welcome Back!", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        IconButton(onClick = onClaimNormal, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Outlined.Close, contentDescription = "Close", tint = TextSecondary)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 400.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = buildAnnotatedString {
            append("You were away for ")
            withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
              append(formatDuration(report.awayDurationMs))
            }
            if (report.cappedByLimit) {
              append(" (capped at ${formatDuration(report.simulatedDurationMs)})")
            }
          },
          style = MaterialTheme.typography.bodyLarge,
          color = TextSecondary,
        )

        // Inset summary box matching Screenshot 7
        Surface(
          color = BgInset,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, BorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            report.xpGained.entries.take(3).forEach { (skill, xp) ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("${skill.displayName} XP", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                  text = "+${BalanceConfig.formatNumber(xp.toLong())}",
                  style = TabularTextStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                  color = AccentXp,
                )
              }
            }
            if (report.goldEarned > 0L) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Gold Earned", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Text(
                  text = "+${BalanceConfig.formatNumber(report.goldEarned)}g",
                  style = TabularTextStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                  color = AccentGold,
                )
              }
            }

            if (report.resourcesGained.isNotEmpty() || report.foodCooked.isNotEmpty()) {
              HorizontalDivider(color = BorderSubtle)
              Text("Materials Gathered", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              val combined = (report.resourcesGained.entries + report.foodCooked.entries).take(6)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                combined.chunked(2).forEach { pair ->
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (name, qty) ->
                      Surface(
                        color = BgSurface,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.weight(1f),
                      ) {
                        Text(
                          text = "${BalanceConfig.formatNumber(qty)}x $name",
                          style = MaterialTheme.typography.labelSmall,
                          color = TextPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                      }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }

        if (report.levelsGained.isNotEmpty()) {
          Text(
            text = "Levels Gained: " + report.levelsGained.entries.joinToString { "${it.key.displayName} +${it.value}" },
            color = AccentSuccess,
            style = MaterialTheme.typography.labelLarge,
          )
        }
        if (report.prestigesCompleted.isNotEmpty()) {
          Text(
            text = "Prestige Completed: " + report.prestigesCompleted.joinToString { it.displayName },
            color = AccentGold,
            style = MaterialTheme.typography.labelLarge,
          )
        }
        if (report.rareDrops.isNotEmpty()) {
          Text("Rare Drops: ${report.rareDrops.joinToString()}", color = AccentGold, style = MaterialTheme.typography.bodyMedium)
        }
        if (report.petsObtained.isNotEmpty()) {
          val names = report.petsObtained.map { WorldCatalog.getPet(it)?.name ?: it }
          Text("Pets Obtained: ${names.joinToString()}", color = AccentSuccess, style = MaterialTheme.typography.bodyMedium)
        }

        if (report.monstersDefeated.isNotEmpty() || report.materialsConsumed.isNotEmpty()) {
          TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) {
            Text(if (expanded) "Hide Combat & Consumed" else "Show Detailed Breakdown", color = AccentXp, fontSize = 12.sp)
          }
          if (expanded) {
            report.monstersDefeated.forEach { (id, count) ->
              val name = WorldCatalog.getMonster(id)?.name ?: id
              Text("  Defeated $count x $name", style = MaterialTheme.typography.bodyMedium)
            }
            report.materialsConsumed.forEach { (name, qty) ->
              Text("  Used -$qty $name", style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }
    },
    confirmButton = {
      Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!report.adDoubledClaimed && (report.goldEarned > 0L || report.xpGained.isNotEmpty())) {
          OutlinedButton(
            onClick = onWatchAdDouble,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, AccentGold),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("double_offline_ad_btn"),
          ) {
            Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("2x Tribute (Rewarded Boon)")
          }
        }
        OutlinedButton(
          onClick = onClaimNormal,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, AccentSuccess),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSuccess),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("claim_offline_btn"),
        ) {
          Text("Continue", fontWeight = FontWeight.Bold)
        }
      }
    },
  )
}

/**
 * Gem Bag / Treasure Chest opening modal matching Screenshot 1.
 */
@Composable
fun ChestRewardsDialog(
  title: String,
  rewards: Map<String, Long>,
  onContinue: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onContinue,
    containerColor = BgSurface,
    shape = RoundedCornerShape(14.dp),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PixelSprite("gem_crystal_shard", size = 24.dp)
          Text(title, style = MaterialTheme.typography.titleLarge, color = AccentGold)
        }
        IconButton(onClick = onContinue, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Outlined.Close, contentDescription = "Close", tint = TextSecondary)
        }
      }
    },
    text = {
      Surface(
        color = BgInset,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          rewards.entries.forEachIndexed { idx, (itemId, qty) ->
            val def = ItemCatalog.get(itemId)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PixelSprite(def?.spriteKey ?: "gem_crystal_shard", size = 22.dp)
              Text(def?.name ?: itemId, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
              Text("+$qty", style = TabularTextStyle.copy(fontWeight = FontWeight.Bold), color = AccentSuccess)
            }
            if (idx < rewards.size - 1) HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
          }
        }
      }
    },
    confirmButton = {
      OutlinedButton(
        onClick = onContinue,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, AccentGold),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Continue", fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
fun RewardedInterstitialIntroDialog(
  rewardType: AdRewardType,
  availability: RewardedAdAvailability,
  onWatchAd: () -> Unit,
  onSkip: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onSkip,
    containerColor = BgSurface,
    shape = RoundedCornerShape(14.dp),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Rewarded Interstitial",
          style = MaterialTheme.typography.titleLarge,
          color = AccentGold,
        )
        IconButton(onClick = onSkip, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Outlined.Close, contentDescription = "Skip", tint = TextSecondary)
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "${rewardType.title} (${rewardType.durationLabel})",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text = rewardType.benefitSummary,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        Surface(
          color = BgInset,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, BorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = when (availability) {
                RewardedAdAvailability.ONLINE_PRELOADED -> "Watch a short video ad to claim this reward."
                RewardedAdAvailability.ONLINE_LOADING -> "Tap Watch Ad to load and display a short video ad."
                else -> "Offline mode: view the cached Patron Herald to claim this reward."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
            Text(
              text = "You can skip now without penalty, or close early without earning the reward.",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
        }
      }
    },
    confirmButton = {
      OutlinedButton(
        onClick = onWatchAd,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, AccentGold),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
        modifier = Modifier.testTag("ad_intro_watch_btn"),
      ) {
        Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Watch Ad", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onSkip,
        modifier = Modifier.testTag("ad_intro_skip_btn"),
      ) {
        Text("No Thanks", color = TextSecondary)
      }
    },
  )
}

@Composable
fun RewardedAdHeraldDialog(
  session: RewardedAdSession,
  remainingMs: Long,
  onCancel: () -> Unit,
) {
  val progress = (1f - remainingMs.toFloat() / session.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
  val secs = ((remainingMs + 999L) / 1000L).coerceAtLeast(1L)
  AlertDialog(
    onDismissRequest = onCancel,
    containerColor = BgSurface,
    shape = RoundedCornerShape(14.dp),
    title = {
      Text(
        text = "Obsidian Crown Patron Boon",
        style = MaterialTheme.typography.titleLarge,
        color = AccentGold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = session.rewardType.title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text = session.rewardType.benefitSummary,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        Surface(
          color = BgInset,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, BorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "${session.availability.label} • ${secs}s",
              style = MaterialTheme.typography.labelMedium,
              color = AccentGold,
            )
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
              color = AccentGold,
              trackColor = BgPrimary,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onCancel,
        modifier = Modifier.testTag("rewarded_ad_no_thanks_btn"),
      ) {
        Text("No Thanks", color = TextSecondary)
      }
    },
  )
}

@Composable
fun AdLoadingDialog(onCancel: () -> Unit) {
  AlertDialog(
    onDismissRequest = onCancel,
    containerColor = BgSurface,
    shape = RoundedCornerShape(14.dp),
    title = {
      Text("Loading Rewarded Ad", style = MaterialTheme.typography.titleLarge, color = AccentGold)
    },
    text = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(vertical = 8.dp),
      ) {
        CircularProgressIndicator(
          color = AccentGold,
          strokeWidth = 3.dp,
          modifier = Modifier.size(28.dp),
        )
        Text(
          text = "Fetching an ad from AdMob. Your reward will be granted once you finish watching.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = onCancel,
        modifier = Modifier.testTag("ad_loading_cancel_btn"),
      ) {
        Text("Cancel", color = TextSecondary)
      }
    },
  )
}

tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

fun formatDuration(ms: Long): String {
  val sec = (ms / 1000L).coerceAtLeast(0L)
  val hrs = sec / 3600L
  val mins = (sec % 3600L) / 60L
  val remSec = sec % 60L
  return when {
    hrs > 0 -> "${hrs}h ${mins}m"
    mins > 0 -> "${mins}m ${remSec}s"
    else -> "${remSec}s"
  }
}
