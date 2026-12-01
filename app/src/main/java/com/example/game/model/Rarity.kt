package com.example.game.model

import kotlinx.serialization.Serializable

@Serializable
enum class Rarity(
  val tier: Int,
  val displayName: String,
  val statMultiplier: Double,
  val percentBonusScale: Double,
  val valueMultiplier: Double,
  val dropWeight: Double,
  val forgeDuplicatesRequired: Int,
  val forgeGoldCostMultiplier: Double,
  val forgeDurationSec: Long,
  val colorHex: Long,
) {
  COMMON(1, "Common", 1.00, 1.00, 1.0, 5200.0, 3, 1.0, 10L, 0xFF969CAA),
  UNCOMMON(2, "Uncommon", 1.15, 1.08, 1.5, 2400.0, 3, 1.6, 15L, 0xFF59B87D),
  FINE(3, "Fine", 1.32, 1.15, 2.2, 1150.0, 3, 2.4, 20L, 0xFF63B8A8),
  SUPERIOR(4, "Superior", 1.52, 1.22, 3.2, 560.0, 3, 3.5, 30L, 0xFF559DD7),
  RARE(5, "Rare", 1.75, 1.30, 4.8, 300.0, 3, 5.0, 45L, 0xFF5E82D9),
  EXCEPTIONAL(6, "Exceptional", 2.02, 1.38, 7.0, 160.0, 3, 7.2, 60L, 0xFF7B74DB),
  ELITE(7, "Elite", 2.32, 1.46, 10.5, 90.0, 3, 10.0, 80L, 0xFF9A6FD9),
  EPIC(8, "Epic", 2.66, 1.55, 15.0, 52.0, 3, 14.0, 100L, 0xFFB56BD1),
  MASTERWORK(9, "Masterwork", 3.04, 1.64, 22.0, 30.0, 3, 20.0, 130L, 0xFFC96BBE),
  EXQUISITE(10, "Exquisite", 3.45, 1.73, 32.0, 18.0, 3, 28.0, 160L, 0xFFD46A9A),
  LEGENDARY(11, "Legendary", 3.88, 1.82, 46.0, 11.0, 3, 40.0, 200L, 0xFFC9AA65),
  MYTHIC(12, "Mythic", 4.32, 1.90, 68.0, 6.8, 3, 55.0, 250L, 0xFFD9954E),
  ANCIENT(13, "Ancient", 4.78, 1.98, 98.0, 4.2, 3, 75.0, 300L, 0xFFD97C4E),
  ROYAL(14, "Royal", 5.25, 2.06, 140.0, 2.6, 3, 105.0, 360L, 0xFFC96161),
  PERFECT(15, "Perfect", 5.72, 2.14, 200.0, 1.6, 3, 145.0, 430L, 0xFFDB6978),
  EXALTED(16, "Exalted", 6.20, 2.21, 285.0, 1.0, 3, 200.0, 500L, 0xFFE08C68),
  DIVINE(17, "Divine", 6.65, 2.28, 400.0, 0.62, 3, 280.0, 600L, 0xFFE5C46C),
  IMMORTAL(18, "Immortal", 7.05, 2.34, 560.0, 0.38, 3, 390.0, 720L, 0xFFAED99E),
  ETERNAL(19, "Eternal", 7.42, 2.40, 780.0, 0.22, 3, 540.0, 860L, 0xFF7FD9D1),
  SUPREME(20, "Supreme", 7.75, 2.45, 1080.0, 0.12, 3, 750.0, 1020L, 0xFFE0B4D8),
  UNIQUE(21, "Unique", 8.00, 2.50, 1500.0, 0.06, 0, 0.0, 0L, 0xFFF2DF9D);

  fun nextTier(): Rarity? = entries.getOrNull(ordinal + 1)
}
