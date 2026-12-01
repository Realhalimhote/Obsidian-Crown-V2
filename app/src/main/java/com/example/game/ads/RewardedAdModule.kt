package com.example.game.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import com.example.game.data.BalanceConfig
import com.example.game.model.AdBoostState
import com.example.game.model.GameState
import com.example.game.model.OfflineReport
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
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
  ONLINE_PRELOADED("Rewarded Ad Ready"),
  ONLINE_LOADING("Loading Rewarded Ad"),
  OFFLINE_CACHED_HERALD("Offline Herald Ready"),
  PATRON_PASS_INSTANT("Patron Pass (Instant)"),
  DAILY_LIMIT_REACHED("Daily Limit Reached"),
}

private enum class AdFormatMode {
  REWARDED_INTERSTITIAL,
  REWARDED,
}

data class AdUnitConfig(
  val appId: String = "ca-app-pub-7863837204146938~1565024104",
  val unitId: String = "ca-app-pub-7863837204146938/7161244958",
  val dailyCap: Int = 12,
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
  private var rewardedAd: RewardedAd? = null
  private var preferredFormat: AdFormatMode = AdFormatMode.REWARDED_INTERSTITIAL
  private var isSdkInitialized = false
  private var isInitializingSdk = false
  private var isLoadingAd = false
  @Volatile
  var lastLoadError: String? = null
    private set

  private val pendingCallbacks = mutableListOf<Pair<() -> Unit, (String) -> Unit>>()

  fun resolveAdUnitId(adState: AdBoostState): String {
    val raw = adState.adUnitId
    return if (raw.isBlank() || raw.startsWith("obsidian-crown/")) config.unitId else raw
  }

  private fun runOnMain(block: () -> Unit) {
    try {
      val mainLooper = Looper.getMainLooper()
      if (mainLooper == null || Looper.myLooper() == mainLooper) {
        block()
      } else {
        Handler(mainLooper).post(block)
      }
    } catch (_: Throwable) {
      block()
    }
  }

  fun initializeSdk(activityOrAppContext: Context? = context, adUnitId: String = config.unitId) {
    val ctx = activityOrAppContext?.applicationContext ?: return
    if (isSdkInitialized) {
      preloadRewardedInterstitial(ctx, adUnitId)
      return
    }
    if (isInitializingSdk) return
    isInitializingSdk = true
    runOnMain {
      try {
        MobileAds.initialize(ctx) {
          isSdkInitialized = true
          isInitializingSdk = false
          preloadRewardedInterstitial(ctx, adUnitId)
        }
      } catch (_: Throwable) {
        isInitializingSdk = false
        // Safe fallback in headless unit / Robolectric environments
      }
    }
  }

  fun hasLoadedAd(): Boolean = rewardedInterstitialAd != null || rewardedAd != null

  fun hasLoadedRewardedInterstitial(): Boolean = hasLoadedAd()

  fun preloadRewardedInterstitial(activityOrAppContext: Context? = context, adUnitId: String = config.unitId) {
    val ctx = activityOrAppContext?.applicationContext ?: return
    if (hasLoadedAd() || isLoadingAd || !isNetworkAvailable()) return
    loadAdInternal(ctx, adUnitId, allowFormatFallback = true)
  }

  fun loadAdOnDemand(
    activityOrAppContext: Context? = context,
    adUnitId: String = config.unitId,
    onLoaded: () -> Unit,
    onFailed: (String) -> Unit,
  ) {
    val ctx = activityOrAppContext?.applicationContext
    if (ctx == null || !isNetworkAvailable()) {
      onFailed("No internet connection")
      return
    }
    if (hasLoadedAd()) {
      onLoaded()
      return
    }
    pendingCallbacks.add(onLoaded to onFailed)
    if (!isLoadingAd) {
      loadAdInternal(ctx, adUnitId, allowFormatFallback = true)
    }
  }

  private fun loadAdInternal(ctx: Context, adUnitId: String, allowFormatFallback: Boolean) {
    isLoadingAd = true
    lastLoadError = null
    runOnMain {
      try {
        val request = AdRequest.Builder().build()
        when (preferredFormat) {
          AdFormatMode.REWARDED_INTERSTITIAL -> loadAsRewardedInterstitial(ctx, adUnitId, request, allowFormatFallback)
          AdFormatMode.REWARDED -> loadAsStandardRewarded(ctx, adUnitId, request, allowFormatFallback)
        }
      } catch (t: Throwable) {
        isLoadingAd = false
        val msg = t.message ?: "SDK unavailable"
        lastLoadError = msg
        dispatchLoadFailure(msg)
      }
    }
  }

  private fun loadAsRewardedInterstitial(
    ctx: Context,
    adUnitId: String,
    request: AdRequest,
    allowFormatFallback: Boolean,
  ) {
    RewardedInterstitialAd.load(
      ctx,
      adUnitId,
      request,
      object : RewardedInterstitialAdLoadCallback() {
        override fun onAdLoaded(ad: RewardedInterstitialAd) {
          rewardedInterstitialAd = ad
          rewardedAd = null
          isLoadingAd = false
          lastLoadError = null
          dispatchLoadSuccess()
        }

        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
          rewardedInterstitialAd = null
          if (allowFormatFallback && isFormatMismatchError(loadAdError)) {
            preferredFormat = AdFormatMode.REWARDED
            loadAsStandardRewarded(ctx, adUnitId, request, allowFormatFallback = false)
            return
          }
          isLoadingAd = false
          val msg = "${loadAdError.message} (code ${loadAdError.code})"
          lastLoadError = msg
          dispatchLoadFailure(msg)
        }
      },
    )
  }

  private fun loadAsStandardRewarded(
    ctx: Context,
    adUnitId: String,
    request: AdRequest,
    allowFormatFallback: Boolean,
  ) {
    RewardedAd.load(
      ctx,
      adUnitId,
      request,
      object : RewardedAdLoadCallback() {
        override fun onAdLoaded(ad: RewardedAd) {
          rewardedAd = ad
          rewardedInterstitialAd = null
          isLoadingAd = false
          lastLoadError = null
          dispatchLoadSuccess()
        }

        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
          rewardedAd = null
          if (allowFormatFallback && isFormatMismatchError(loadAdError)) {
            preferredFormat = AdFormatMode.REWARDED_INTERSTITIAL
            loadAsRewardedInterstitial(ctx, adUnitId, request, allowFormatFallback = false)
            return
          }
          isLoadingAd = false
          val msg = "${loadAdError.message} (code ${loadAdError.code})"
          lastLoadError = msg
          dispatchLoadFailure(msg)
        }
      },
    )
  }

  private fun isFormatMismatchError(err: LoadAdError): Boolean {
    val m = err.message.lowercase()
    return err.code == AdRequest.ERROR_CODE_INVALID_REQUEST ||
      m.contains("format") ||
      m.contains("mismatch") ||
      m.contains("doesn't match")
  }

  private fun dispatchLoadSuccess() {
    val callbacks = pendingCallbacks.toList()
    pendingCallbacks.clear()
    callbacks.forEach { it.first() }
  }

  private fun dispatchLoadFailure(reason: String) {
    val callbacks = pendingCallbacks.toList()
    pendingCallbacks.clear()
    callbacks.forEach { it.second(reason) }
  }

  /**
   * Displays the loaded AdMob ad on [activity].
   * Rewards are granted strictly when [OnUserEarnedRewardListener] fires — never on failure or early dismissal.
   */
  fun showLoadedAd(
    activity: Activity,
    adUnitId: String = config.unitId,
    onUserEarnedReward: () -> Unit,
    onDismissedWithoutReward: () -> Unit,
    onFailedToShow: (String) -> Unit,
  ) {
    val interstitial = rewardedInterstitialAd
    val standard = rewardedAd
    if (interstitial == null && standard == null) {
      preloadRewardedInterstitial(activity, adUnitId)
      onFailedToShow(lastLoadError ?: "Ad not loaded yet")
      return
    }

    var rewardGranted = false
    val callback = object : FullScreenContentCallback() {
      override fun onAdShowedFullScreenContent() {
        rewardedInterstitialAd = null
        rewardedAd = null
      }

      override fun onAdFailedToShowFullScreenContent(adError: AdError) {
        rewardedInterstitialAd = null
        rewardedAd = null
        preloadRewardedInterstitial(activity, adUnitId)
        if (!rewardGranted) {
          onFailedToShow(adError.message)
        }
      }

      override fun onAdDismissedFullScreenContent() {
        rewardedInterstitialAd = null
        rewardedAd = null
        preloadRewardedInterstitial(activity, adUnitId)
        if (!rewardGranted) {
          onDismissedWithoutReward()
        }
      }
    }

    runOnMain {
      try {
        if (interstitial != null) {
          interstitial.fullScreenContentCallback = callback
          interstitial.show(activity) {
            if (!rewardGranted) {
              rewardGranted = true
              onUserEarnedReward()
            }
          }
        } else if (standard != null) {
          standard.fullScreenContentCallback = callback
          standard.show(activity) {
            if (!rewardGranted) {
              rewardGranted = true
              onUserEarnedReward()
            }
          }
        }
      } catch (t: Throwable) {
        rewardedInterstitialAd = null
        rewardedAd = null
        preloadRewardedInterstitial(activity, adUnitId)
        if (!rewardGranted) {
          onFailedToShow(t.message ?: "Unable to present ad")
        }
      }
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
    return when {
      hasLoadedAd() -> RewardedAdAvailability.ONLINE_PRELOADED
      isNetworkAvailable() -> RewardedAdAvailability.ONLINE_LOADING
      else -> RewardedAdAvailability.OFFLINE_CACHED_HERALD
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
