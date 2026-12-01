package com.example.game.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.game.data.BalanceConfig
import com.example.game.model.AdBoostState
import com.example.game.model.GameState
import com.example.game.model.OfflineReport
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

enum class AdRewardType(
  val title: String,
  val subtitle: String,
  val benefitSummary: String,
  val durationLabel: String,
) {
  EXTRA_LIFE_REVIVE(
    title = "Extra Life Revive",
    subtitle = "Obsidian Crown Second Wind",
    benefitSummary = "Clears defeat recovery immediately and restores 50% Max HP so you can resume combat.",
    durationLabel = "Instant",
  ),
  GATHERING_RESOURCE_BOOST(
    title = "Artisan's Tempo",
    subtitle = "Resource & Production Boost",
    benefitSummary = "+25% Gathering & Production speed across Mining, Fishing, Woodcutting, Cooking, Smithing, and Crafting.",
    durationLabel = "30m",
  ),
  COMBAT_LUCK_TONIC(
    title = "Crown Fortune",
    subtitle = "Luck & Gold Boon",
    benefitSummary = "+12% Rare Item Discovery & +12% Gold earned from Combat and Thieving.",
    durationLabel = "20m",
  ),
  DOUBLE_OFFLINE_CLAIM(
    title = "Double Offline Tribute",
    subtitle = "2x Offline Gold & Experience",
    benefitSummary = "Doubles the Gold and Skill Experience earned during your latest offline session.",
    durationLabel = "1x Per Report",
  ),
}

enum class RewardedAdAvailability(val label: String) {
  ONLINE_PRELOADED("AdMob Rewarded Interstitial Ready"),
  OFFLINE_CACHED_HERALD("Offline Herald Ready"),
  PATRON_PASS_INSTANT("Patron Pass (Instant)"),
  DAILY_LIMIT_REACHED("Daily Limit Reached"),
}

data class AdUnitConfig(
  val appId: String = "ca-app-pub-7863837204146938~1565024104",
  val unitId: String = "ca-app-pub-7863837204146938/7161244958",
  val dailyCap: Int = 12,
  val introNoticeDurationMs: Long = 2500L,
  val watchDurationMs: Long = 5000L,
  val gatheringBoostDurationMs: Long = 30L * 60L * 1000L,
  val luckTonicDurationMs: Long = 20L * 60L * 1000L,
  val gatheringSpeedBonusPct: Double = 25.0,
  val luckBonusPct: Double = 12.0,
  val goldBonusPct: Double = 12.0,
)

data class RewardedAdSession(
  val rewardType: AdRewardType,
  val availability: RewardedAdAvailability,
  val unitId: String,
  val durationMs: Long,
  val startedAtMs: Long,
  val isAdMobIntro: Boolean = false,
)

interface RewardedAdGateway {
  fun checkAvailability(adState: AdBoostState, nowMs: Long): RewardedAdAvailability
  fun isNetworkAvailable(): Boolean
  fun applyReward(state: GameState, rewardType: AdRewardType, maxHp: Int, nowMs: Long): AdRewardGrantResult
}

data class AdRewardGrantResult(
  val updatedState: GameState,
  val granted: Boolean,
  val message: String,
)

class OfflineFirstRewardedAdManager(
  private val context: Context? = null,
  val config: AdUnitConfig = AdUnitConfig(),
) : RewardedAdGateway {

  private var rewardedInterstitialAd: RewardedInterstitialAd? = null
  private var isSdkInitialized = false
  private var isLoadingAd = false

  fun resolveAdUnitId(adState: AdBoostState): String {
    val raw = adState.adUnitId
    return if (raw.isBlank() || raw.startsWith("obsidian-crown/")) config.unitId else raw
  }

  fun initializeSdk(activityOrAppContext: Context? = context) {
    val ctx = activityOrAppContext?.applicationContext ?: return
    if (isSdkInitialized) return
    try {
      MobileAds.initialize(ctx) {
        preloadRewardedInterstitial(ctx)
      }
      isSdkInitialized = true
    } catch (_: Throwable) {
      // Safe fallback in headless unit / Robolectric environments
    }
  }

  fun preloadRewardedInterstitial(activityOrAppContext: Context? = context, adUnitId: String = config.unitId) {
    val ctx = activityOrAppContext?.applicationContext ?: return
    if (rewardedInterstitialAd != null || isLoadingAd || !isNetworkAvailable()) return
    isLoadingAd = true
    try {
      val request = AdRequest.Builder().build()
      RewardedInterstitialAd.load(
        ctx,
        adUnitId,
        request,
        object : RewardedInterstitialAdLoadCallback() {
          override fun onAdLoaded(ad: RewardedInterstitialAd) {
            rewardedInterstitialAd = ad
            isLoadingAd = false
          }

          override fun onAdFailedToLoad(loadAdError: LoadAdError) {
            rewardedInterstitialAd = null
            isLoadingAd = false
          }
        },
      )
    } catch (_: Throwable) {
      rewardedInterstitialAd = null
      isLoadingAd = false
    }
  }

  fun hasLoadedRewardedInterstitial(): Boolean = rewardedInterstitialAd != null

  /**
   * Displays the loaded AdMob Rewarded Interstitial ad on [activity].
   * Uses an idempotent reward flag to protect against callback ordering variance.
   * Automatically preloads the next ad on dismissal or failure.
   */
  fun showLoadedRewardedInterstitial(
    activity: Activity,
    adUnitId: String = config.unitId,
    onUserEarnedReward: () -> Unit,
    onDismissedWithoutReward: () -> Unit,
    onFallbackOfflineHerald: () -> Unit,
  ) {
    val ad = rewardedInterstitialAd
    if (ad == null) {
      preloadRewardedInterstitial(activity, adUnitId)
      if (!isNetworkAvailable()) onFallbackOfflineHerald() else onDismissedWithoutReward()
      return
    }

    var rewardGranted = false
    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdShowedFullScreenContent() {
        rewardedInterstitialAd = null
      }

      override fun onAdFailedToShowFullScreenContent(adError: AdError) {
        rewardedInterstitialAd = null
        preloadRewardedInterstitial(activity, adUnitId)
        if (!rewardGranted) {
          if (!isNetworkAvailable()) onFallbackOfflineHerald() else onDismissedWithoutReward()
        }
      }

      override fun onAdDismissedFullScreenContent() {
        rewardedInterstitialAd = null
        preloadRewardedInterstitial(activity, adUnitId)
        if (!rewardGranted) {
          onDismissedWithoutReward()
        }
      }
    }

    try {
      ad.show(activity) { _ ->
        if (!rewardGranted) {
          rewardGranted = true
          onUserEarnedReward()
        }
      }
    } catch (_: Throwable) {
      rewardedInterstitialAd = null
      preloadRewardedInterstitial(activity, adUnitId)
      if (!isNetworkAvailable()) onFallbackOfflineHerald() else onDismissedWithoutReward()
    }
  }

  override fun isNetworkAvailable(): Boolean {
    val ctx = context ?: return false
    return try {
      val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
      val network = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(network) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Throwable) {
      false
    }
  }

  override fun checkAvailability(adState: AdBoostState, nowMs: Long): RewardedAdAvailability {
    if (adState.patronPassUnlocked) return RewardedAdAvailability.PATRON_PASS_INSTANT
    val dayIndex = nowMs / (24L * 60L * 60L * 1000L)
    val watchedToday = if (adState.lastAdDayIndex == dayIndex) adState.dailyAdsWatched else 0
    if (watchedToday >= config.dailyCap) return RewardedAdAvailability.DAILY_LIMIT_REACHED
    return if (rewardedInterstitialAd != null || isNetworkAvailable()) {
      RewardedAdAvailability.ONLINE_PRELOADED
    } else {
      RewardedAdAvailability.OFFLINE_CACHED_HERALD
    }
  }

  fun remainingDailyAds(adState: AdBoostState, nowMs: Long): Int {
    if (adState.patronPassUnlocked) return config.dailyCap
    val dayIndex = nowMs / (24L * 60L * 60L * 1000L)
    val watchedToday = if (adState.lastAdDayIndex == dayIndex) adState.dailyAdsWatched else 0
    return (config.dailyCap - watchedToday).coerceAtLeast(0)
  }

  override fun applyReward(
    state: GameState,
    rewardType: AdRewardType,
    maxHp: Int,
    nowMs: Long,
  ): AdRewardGrantResult {
    val availability = checkAvailability(state.adState, nowMs)
    if (availability == RewardedAdAvailability.DAILY_LIMIT_REACHED) {
      return AdRewardGrantResult(state, false, "Daily rewarded boon limit (${config.dailyCap}) reached.")
    }

    val dayIndex = nowMs / (24L * 60L * 60L * 1000L)
    val prevWatched = if (state.adState.lastAdDayIndex == dayIndex) state.adState.dailyAdsWatched else 0
    val newDailyCount = if (state.adState.patronPassUnlocked) prevWatched else prevWatched + 1
    var nextAdState = state.adState.copy(
      adUnitId = resolveAdUnitId(state.adState),
      dailyAdsWatched = newDailyCount,
      lastAdDayIndex = dayIndex,
      totalAdsWatched = state.adState.totalAdsWatched + 1L,
    )

    return when (rewardType) {
      AdRewardType.EXTRA_LIFE_REVIVE -> {
        val revivedHp = (maxHp * 0.5).toInt().coerceAtLeast(1)
        val nextState = state.copy(
          currentHp = maxOf(state.currentHp, revivedHp),
          recoveryUntilMs = 0L,
          adState = nextAdState,
          combatLog = (listOf("Obsidian Crown Extra Life activated (+$revivedHp HP).") + state.combatLog).take(40),
        )
        AdRewardGrantResult(nextState, true, "Extra Life granted! Restored $revivedHp HP and cleared recovery timer.")
      }

      AdRewardType.GATHERING_RESOURCE_BOOST -> {
        val baseStart = maxOf(nowMs, state.adState.gatheringBoostExpiresAtMs)
        nextAdState = nextAdState.copy(
          gatheringBoostExpiresAtMs = baseStart + config.gatheringBoostDurationMs,
        )
        val nextState = state.copy(adState = nextAdState)
        AdRewardGrantResult(nextState, true, "Artisan's Tempo active (+25% Gathering & Production speed for 30m).")
      }

      AdRewardType.COMBAT_LUCK_TONIC -> {
        val baseStart = maxOf(nowMs, state.adState.luckTonicExpiresAtMs)
        nextAdState = nextAdState.copy(
          luckTonicExpiresAtMs = baseStart + config.luckTonicDurationMs,
        )
        val nextState = state.copy(adState = nextAdState)
        AdRewardGrantResult(nextState, true, "Crown Fortune active (+12% Rare Find & Gold for 20m).")
      }

      AdRewardType.DOUBLE_OFFLINE_CLAIM -> {
        val report = state.pendingOfflineReport
        if (report == null || report.adDoubledClaimed) {
          return AdRewardGrantResult(state, false, "No eligible offline report available to double.")
        }
        val bonusGold = report.goldEarned
        val updatedSkills = state.skills.toMutableMap()
        report.xpGained.forEach { (skillId, xpAmt) ->
          if (xpAmt > 0.0) {
            val sp = updatedSkills[skillId] ?: return@forEach
            val newXp = sp.xp + xpAmt
            val newLvl = BalanceConfig.levelForXp(newXp, sp.prestigeRank)
            updatedSkills[skillId] = sp.copy(
              xp = newXp,
              level = newLvl,
              highestLevel = maxOf(sp.highestLevel, newLvl),
              lifetimeXp = sp.lifetimeXp + xpAmt,
            )
          }
        }
        val updatedReport: OfflineReport = report.copy(
          goldEarned = report.goldEarned + bonusGold,
          xpGained = report.xpGained.mapValues { it.value * 2.0 },
          adDoubledClaimed = true,
        )
        val nextState = state.copy(
          gold = state.gold + bonusGold,
          skills = updatedSkills,
          adState = nextAdState,
          pendingOfflineReport = updatedReport,
        )
        AdRewardGrantResult(nextState, true, "Offline tribute doubled (+${BalanceConfig.formatNumber(bonusGold)} Gold & bonus XP)!")
      }
    }
  }
}
