package com.example.game.model

import kotlinx.serialization.Serializable

@Serializable
data class OfflineReport(
  val awayDurationMs: Long,
  val simulatedDurationMs: Long,
  val cappedByLimit: Boolean,
  val xpGained: Map<SkillId, Double> = emptyMap(),
  val levelsGained: Map<SkillId, Int> = emptyMap(),
  val prestigesCompleted: List<SkillId> = emptyList(),
  val resourcesGained: Map<String, Long> = emptyMap(),
  val materialsConsumed: Map<String, Long> = emptyMap(),
  val foodCooked: Map<String, Long> = emptyMap(),
  val monstersDefeated: Map<String, Int> = emptyMap(),
  val goldEarned: Long = 0L,
  val equipmentAcquired: List<String> = emptyList(),
  val rareDrops: List<String> = emptyList(),
  val petsObtained: List<String> = emptyList(),
  val stopReason: String = "Continued smoothly",
  val claimTokenId: String = "",
  val adDoubledClaimed: Boolean = false,
)

@Serializable
data class SessionStats(
  val startedAtMs: Long = 0L,
  val actionsCompleted: Long = 0L,
  val actionsFailed: Long = 0L,
  val xpEarned: Double = 0.0,
  val resourcesObtained: Map<String, Long> = emptyMap(),
  val goldEarned: Long = 0L,
  val recentDrops: List<String> = emptyList(),
)

@Serializable
data class AdBoostState(
  val gatheringBoostExpiresAtMs: Long = 0L,
  val luckTonicExpiresAtMs: Long = 0L,
  val dailyAdsWatched: Int = 0,
  val lastAdDayIndex: Long = 0L,
  val totalAdsWatched: Long = 0L,
  val patronPassUnlocked: Boolean = false,
  val adUnitId: String = "ca-app-pub-7863837204146938/7161244958",
  val deferredOfflineTokens: Int = 0,
)

@Serializable
data class GameSettings(
  val reducedAnimations: Boolean = false,
  val offlineNotifications: Boolean = true,
  val confirmSkillSwitch: Boolean = false,
  val useBaitInFishing: Boolean = true,
  val showDetailedCombatLog: Boolean = true,
)

@Serializable
data class GameState(
  val saveVersion: Int = 1,
  val playerName: String = "Wanderer",
  val activeTitle: String = "Initiate",
  val createdAtMs: Long = 0L,
  val lastActiveTimestampMs: Long = 0L,
  val lastProcessedOfflineMs: Long = 0L,
  val totalPlaytimeMs: Long = 0L,
  val gold: Long = 100L,
  val huntingPoints: Long = 0L,
  val prestigePoints: Long = 0L,
  val eventTokens: Long = 0L,
  val devotionPoints: Int = 0,
  val accountPrestigeRank: Int = 0,
  val skills: Map<SkillId, SkillProgress> = SkillId.entries.associateWith { SkillProgress() },
  val cookingUnlocked: Boolean = false,
  val huntingUnlocked: Boolean = false,
  val inventory: InventoryState = InventoryState(),
  val loadouts: Map<LoadoutType, Map<EquipmentSlot, String>> = LoadoutType.entries.associateWith { emptyMap() },
  val currentHp: Int = 100,
  val recoveryUntilMs: Long = 0L,
  val primaryActivity: ActivePrimaryActivity = ActivePrimaryActivity(),
  val cookingBatch: ActiveCookingBatch? = null,
  val combatEncounter: CombatEncounterState = CombatEncounterState(),
  val automation: CombatAutomationSettings = CombatAutomationSettings(),
  val activePotions: List<ActivePotionState> = emptyList(),
  val activeBlessings: List<ActiveBlessingState> = emptyList(),
  val unlockedRegions: Set<String> = setOf("farm"),
  val defeatedBosses: Set<String> = emptySet(),
  val monsterKills: Map<String, Long> = emptyMap(),
  val activityMasteryXp: Map<String, Double> = emptyMap(), // e.g. "mining", "fishing", "tree_pine", "cook_shrimp"
  val discoveredItemIds: Set<String> = emptySet(),
  val discoveredRarities: Set<Rarity> = emptySet(),
  val claimedCollectionMilestones: Set<Int> = emptySet(),
  val ownedPets: Map<String, Int> = emptyMap(), // petId -> upgrade rank (1+)
  val activePetId: String? = null,
  val questProgress: Map<String, Long> = emptyMap(),
  val claimedQuests: Set<String> = emptySet(),
  val claimedAchievements: Set<String> = emptySet(),
  val prestigeShopLevels: Map<String, Int> = emptyMap(),
  val townBuffExpiresAtMs: Map<String, Long> = emptyMap(),
  val townProjectProgressGold: Map<String, Long> = emptyMap(),
  val townProjectProgressRes: Map<String, Long> = emptyMap(),
  val realmBossAttemptsToday: Map<String, Int> = emptyMap(),
  val realmBossBestDamage: Map<String, Long> = emptyMap(),
  val realmBossDayIndex: Long = 0L,
  val realmBossClaimedMilestones: Set<String> = emptySet(),
  val metrics: Map<String, Long> = emptyMap(),
  val combatLog: List<String> = emptyList(),
  val sessionStats: SessionStats = SessionStats(),
  val adState: AdBoostState = AdBoostState(),
  val settings: GameSettings = GameSettings(),
  val pendingOfflineReport: OfflineReport? = null,
)
