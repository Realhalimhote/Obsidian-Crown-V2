package com.example.game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.model.Rarity
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgInset
import com.example.ui.theme.BgSurface

/**
 * Precomputed visual styling for all 21 [Rarity] tiers so equipment cards,
 * loadout slots, and rarity badges render distinct borders and gradients with zero
 * per-recomposition allocations.
 */
data class RarityVisualSpec(
  val rarity: Rarity,
  val primaryColor: Color,
  val secondaryColor: Color,
  val tertiaryColor: Color?,
  val borderWidth: Dp,
  val cardBackgroundBrush: Brush,
  val borderBrush: Brush,
  val spritePedestalBrush: Brush,
  val badgeBackgroundBrush: Brush,
  val badgeBorderBrush: Brush,
  val hasShimmerAccent: Boolean,
)

object RarityVisuals {

  private data class RarityPalette(
    val secondaryHex: Long,
    val tertiaryHex: Long? = null,
  )

  private val palettes: Map<Rarity, RarityPalette> = mapOf(
    Rarity.COMMON to RarityPalette(0xFF687080),
    Rarity.UNCOMMON to RarityPalette(0xFF2E7D5B),
    Rarity.FINE to RarityPalette(0xFF388E96),
    Rarity.SUPERIOR to RarityPalette(0xFF336BB8),
    Rarity.RARE to RarityPalette(0xFF4A55C4),
    Rarity.EXCEPTIONAL to RarityPalette(0xFF5346B8),
    Rarity.ELITE to RarityPalette(0xFF6D3EC4),
    Rarity.EPIC to RarityPalette(0xFF7A34B5),
    Rarity.MASTERWORK to RarityPalette(0xFF8C3B9E),
    Rarity.EXQUISITE to RarityPalette(0xFF9C3870),
    Rarity.LEGENDARY to RarityPalette(0xFF9E6E24),
    Rarity.MYTHIC to RarityPalette(0xFFAD4E1B),
    Rarity.ANCIENT to RarityPalette(0xFF9C3522),
    Rarity.ROYAL to RarityPalette(0xFF8A2438),
    Rarity.PERFECT to RarityPalette(0xFFD9A657, 0xFF8F3452),
    Rarity.EXALTED to RarityPalette(0xFFF0C36D, 0xFFB04632),
    Rarity.DIVINE to RarityPalette(0xFFFFF1B8, 0xFFB8862D),
    Rarity.IMMORTAL to RarityPalette(0xFF5FD9B4, 0xFF4D9E6B),
    Rarity.ETERNAL to RarityPalette(0xFF63A6FF, 0xFF886BFF),
    Rarity.SUPREME to RarityPalette(0xFF9F8BFF, 0xFFFFD199),
    Rarity.UNIQUE to RarityPalette(0xFF9B7BF7, 0xFF6BE8D8),
  )

  private val cache: Array<RarityVisualSpec> = Array(Rarity.entries.size) { ordinal ->
    buildSpec(Rarity.entries[ordinal])
  }

  fun forRarity(rarity: Rarity): RarityVisualSpec = cache[rarity.ordinal]

  private fun buildSpec(rarity: Rarity): RarityVisualSpec {
    val tier = rarity.tier
    val primary = Color(rarity.colorHex)
    val palette = palettes.getValue(rarity)
    val secondary = Color(palette.secondaryHex)
    val tertiary = palette.tertiaryHex?.let { Color(it) }

    val borderWidth = when {
      tier <= 3 -> 1.dp
      tier <= 7 -> 1.25.dp
      tier <= 11 -> 1.5.dp
      tier <= 16 -> 1.75.dp
      else -> 2.dp
    }

    // Dark-blended surface stops ensure crisp text legibility across all 21 tiers
    val leadBlend = when {
      tier == 1 -> 0.04f
      tier <= 3 -> 0.09f
      tier <= 7 -> 0.14f
      tier <= 10 -> 0.18f
      tier <= 14 -> 0.22f
      tier <= 18 -> 0.26f
      else -> 0.30f
    }
    val trailBlend = (leadBlend * 0.65f).coerceAtLeast(0.03f)

    val cardBackgroundBrush: Brush = when {
      tier <= 2 -> Brush.linearGradient(
        listOf(
          lerp(BgSurface, primary, leadBlend),
          BgSurface,
        )
      )
      tertiary == null -> Brush.linearGradient(
        listOf(
          lerp(BgElevated, primary, leadBlend),
          lerp(BgSurface, secondary, trailBlend),
          BgSurface,
        )
      )
      else -> Brush.linearGradient(
        listOf(
          lerp(BgElevated, primary, leadBlend),
          lerp(BgSurface, secondary, trailBlend),
          lerp(BgInset, tertiary, trailBlend),
        )
      )
    }

    val borderBrush: Brush = when {
      tier == 1 -> SolidColor(primary.copy(alpha = 0.35f))
      tier <= 3 -> SolidColor(primary.copy(alpha = 0.52f))
      tertiary == null -> Brush.linearGradient(
        listOf(
          primary.copy(alpha = 0.85f),
          secondary.copy(alpha = 0.65f),
        )
      )
      else -> Brush.linearGradient(
        listOf(
          primary,
          secondary.copy(alpha = 0.92f),
          tertiary,
        )
      )
    }

    val pedestalAlpha = (0.08f + (tier - 1) * 0.014f).coerceIn(0.08f, 0.36f)
    val spritePedestalBrush: Brush = if (tertiary != null) {
      Brush.linearGradient(
        listOf(
          primary.copy(alpha = pedestalAlpha),
          secondary.copy(alpha = pedestalAlpha * 0.75f),
          tertiary.copy(alpha = pedestalAlpha * 0.55f),
        )
      )
    } else if (tier >= 4) {
      Brush.linearGradient(
        listOf(
          primary.copy(alpha = pedestalAlpha),
          secondary.copy(alpha = pedestalAlpha * 0.6f),
        )
      )
    } else {
      SolidColor(primary.copy(alpha = pedestalAlpha))
    }

    val badgeAlpha = (0.12f + (tier - 1) * 0.008f).coerceIn(0.12f, 0.28f)
    val badgeBackgroundBrush: Brush = if (tertiary != null) {
      Brush.horizontalGradient(
        listOf(
          primary.copy(alpha = badgeAlpha),
          secondary.copy(alpha = badgeAlpha * 0.9f),
          tertiary.copy(alpha = badgeAlpha * 0.85f),
        )
      )
    } else if (tier >= 8) {
      Brush.horizontalGradient(
        listOf(
          primary.copy(alpha = badgeAlpha),
          secondary.copy(alpha = badgeAlpha * 0.8f),
        )
      )
    } else {
      SolidColor(primary.copy(alpha = badgeAlpha))
    }

    val badgeBorderBrush: Brush = if (tier >= 11 && tertiary != null) {
      Brush.horizontalGradient(listOf(primary, secondary, tertiary))
    } else if (tier >= 8) {
      Brush.horizontalGradient(listOf(primary.copy(alpha = 0.8f), secondary.copy(alpha = 0.65f)))
    } else {
      SolidColor(primary.copy(alpha = 0.45f + (tier * 0.02f).coerceAtMost(0.3f)))
    }

    return RarityVisualSpec(
      rarity = rarity,
      primaryColor = primary,
      secondaryColor = secondary,
      tertiaryColor = tertiary,
      borderWidth = borderWidth,
      cardBackgroundBrush = cardBackgroundBrush,
      borderBrush = borderBrush,
      spritePedestalBrush = spritePedestalBrush,
      badgeBackgroundBrush = badgeBackgroundBrush,
      badgeBorderBrush = badgeBorderBrush,
      hasShimmerAccent = tier >= 11,
    )
  }
}

fun Modifier.rarityCardSurface(
  rarity: Rarity,
  shape: Shape = RoundedCornerShape(8.dp),
): Modifier {
  val spec = RarityVisuals.forRarity(rarity)
  return this
    .clip(shape)
    .background(spec.cardBackgroundBrush, shape)
    .border(spec.borderWidth, spec.borderBrush, shape)
}
