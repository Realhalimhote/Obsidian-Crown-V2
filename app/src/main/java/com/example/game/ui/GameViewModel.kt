package com.example.game.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.ads.AdRewardType
import com.example.game.ads.OfflineFirstRewardedAdManager
import com.example.game.ads.RewardedAdAvailability
import com.example.game.ads.RewardedAdSession
import com.example.game.engine.*
import com.example.game.model.*
import com.example.game.persistence.AppDatabase
import com.example.game.persistence.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = GameRepository(AppDatabase.getInstance(application).saveDao())
  val adManager = OfflineFirstRewardedAdManager(application)

  private val _state = MutableStateFlow(GameEngine.createNewGame(System.currentTimeMillis()))
  val state: StateFlow<GameState> = _state.asStateFlow()

  private val _bannerMessage = MutableStateFlow<String?>(null)
  val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

  private val _pendingAdIntro = MutableStateFlow<AdRewardType?>(null)
  val pendingAdIntro: StateFlow<AdRewardType?> = _pendingAdIntro.asStateFlow()

  private val _isWaitingForAdLoad = MutableStateFlow(false)
  val isWaitingForAdLoad: StateFlow<Boolean> = _isWaitingForAdLoad.asStateFlow()

  private val _activeAdSession = MutableStateFlow<RewardedAdSession?>(null)
  val activeAdSession: StateFlow<RewardedAdSession?> = _activeAdSession.asStateFlow()

  private val _adRemainingMs = MutableStateFlow(0L)
  val adRemainingMs: StateFlow<Long> = _adRemainingMs.asStateFlow()

  private val _floatingDropToast = MutableStateFlow<String?>(null)
  val floatingDropToast: StateFlow<String?> = _floatingDropToast.asStateFlow()

  private val _skillGoals = MutableStateFlow<Map<SkillId, Int>>(emptyMap())
  val skillGoals: StateFlow<Map<SkillId, Int>> = _skillGoals.asStateFlow()

  private val _openedChestRewards = MutableStateFlow<Pair<String, Map<String, Long>>?>(null)
  val openedChestRewards: StateFlow<Pair<String, Map<String, Long>>?> = _openedChestRewards.asStateFlow()

  private var toastClearAtMs = 0L
  private var adLoadWaitJob: Job? = null

  private var loaded = false
  private var lastTickMs = System.currentTimeMillis()
  private var lastSaveMs = System.currentTimeMillis()
  private var lastSavedState: GameState? = null

  init {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val restored = repository.loadOrCreate(now)
      val resolvedUnitId = adManager.resolveAdUnitId(restored.adState)
      val normalized = if (restored.adState.adUnitId != resolvedUnitId) {
        restored.copy(adState = restored.adState.copy(adUnitId = resolvedUnitId))
      } else {
        restored
      }
      val afterOffline = OfflineSimulator.simulateOffline(normalized, now)
      _state.value = afterOffline
      lastTickMs = now
      loaded = true
      if (afterOffline != restored) {
        repository.save(afterOffline)
        lastSavedState = afterOffline
      } else {
        lastSavedState = restored
      }
      startTicker()
    }
  }

  fun initializeAds(context: Context) {
    adManager.initializeSdk(context, adManager.resolveAdUnitId(_state.value.adState))
  }

  private fun startTicker() {
    viewModelScope.launch {
      while (true) {
        delay(250L)
        if (!loaded) continue
        val now = System.currentTimeMillis()
        val delta = (now - lastTickMs).coerceIn(0L, 10_000L)
        lastTickMs = now

        if (delta > 0L) {
          val cur = _state.value
          val res = GameEngine.advanceTick(cur, delta, now)
          _state.value = res.state
          if (res.events.isNotEmpty()) {
            _floatingDropToast.value = res.events.first()
            toastClearAtMs = now + 2600L
          } else if (_floatingDropToast.value != null && now >= toastClearAtMs) {
            _floatingDropToast.value = null
          }
          if (now - lastSaveMs >= 10_000L) {
            lastSaveMs = now
            val snapshot = _state.value
            if (snapshot != lastSavedState) {
              repository.save(snapshot)
              lastSavedState = snapshot
            }
          }
        }
      }
    }
  }

  fun onAppPaused() {
    if (!loaded) return
    val now = System.currentTimeMillis()
    val stamped = _state.value.copy(lastActiveTimestampMs = now)
    _state.value = stamped
    viewModelScope.launch {
      repository.save(stamped)
      lastSavedState = stamped
    }
  }

  fun onAppResumed() {
    if (!loaded) return
    val now = System.currentTimeMillis()
    val updated = OfflineSimulator.simulateOffline(_state.value, now)
    lastTickMs = now
    if (updated != _state.value) {
      _state.value = updated
      viewModelScope.launch {
        repository.save(updated)
        lastSavedState = updated
      }
    }
    if (adManager.isNetworkAvailable() && !adManager.hasLoadedAd()) {
      adManager.preloadRewardedInterstitial(getApplication(), adManager.resolveAdUnitId(_state.value.adState))
    }
  }

  fun dismissBanner() {
    _bannerMessage.value = null
  }

  private fun notifyUser(msg: String?) {
    if (!msg.isNullOrBlank()) _bannerMessage.value = msg
  }

  private fun mutateAndSave(transform: (GameState, Long) -> Pair<GameState, String?>) {
    val now = System.currentTimeMillis()
    val (next, msg) = transform(_state.value, now)
    val stamped = next.copy(lastActiveTimestampMs = now)
    _state.value = stamped
    notifyUser(msg)
    viewModelScope.launch {
      repository.save(stamped)
      lastSavedState = stamped
    }
  }

  // --- OFFLINE REPORT ---

  fun dismissOfflineReport() {
    mutateAndSave { s, _ -> s.copy(pendingOfflineReport = null) to null }
  }

  // --- REWARDED AD MODULE (OPT-IN) ---

  fun requestOptInRewardedAd(rewardType: AdRewardType, activity: Activity? = null) {
    val now = System.currentTimeMillis()
    val cur = _state.value
    val availability = adManager.checkAvailability(cur.adState, now)
    if (availability == RewardedAdAvailability.DAILY_LIMIT_REACHED) {
      notifyUser("Daily rewarded boon limit reached.")
      return
    }
    if (availability == RewardedAdAvailability.PATRON_PASS_INSTANT) {
      grantRewardNow(rewardType, now)
      return
    }
    val unitId = adManager.resolveAdUnitId(cur.adState)
    adManager.preloadRewardedInterstitial(activity ?: getApplication(), unitId)
    _pendingAdIntro.value = rewardType
  }

  fun dismissPendingAdIntro() {
    _pendingAdIntro.value = null
  }

  fun cancelAdLoading() {
    adLoadWaitJob?.cancel()
    adLoadWaitJob = null
    _isWaitingForAdLoad.value = false
  }

  fun confirmPendingRewardedAd(activity: Activity?) {
    val rewardType = _pendingAdIntro.value ?: return
    _pendingAdIntro.value = null
    val cur = _state.value
    val unitId = adManager.resolveAdUnitId(cur.adState)

    // Offline-first fallback applies ONLY when genuinely offline (no internet connectivity).
    if (!adManager.isNetworkAvailable()) {
      startOfflineHeraldSession(rewardType)
      return
    }

    if (activity == null) {
      notifyUser("Unable to display ad right now. Please try again.")
      return
    }

    if (adManager.hasLoadedAd()) {
      showLoadedRewardedAd(activity, rewardType, unitId)
      return
    }

    // Online but ad is still loading or failed earlier: load on-demand with an 8s timeout; NEVER grant reward without ad completion.
    adLoadWaitJob?.cancel()
    _isWaitingForAdLoad.value = true
    adLoadWaitJob = viewModelScope.launch {
      delay(8_000L)
      if (_isWaitingForAdLoad.value) {
        _isWaitingForAdLoad.value = false
        val detail = adManager.lastLoadError?.let { " ($it)" } ?: ""
        notifyUser("Rewarded ad is not ready yet$detail. Please try again shortly.")
      }
    }

    adManager.loadAdOnDemand(
      activityOrAppContext = activity,
      adUnitId = unitId,
      onLoaded = {
        if (_isWaitingForAdLoad.value) {
          adLoadWaitJob?.cancel()
          adLoadWaitJob = null
          _isWaitingForAdLoad.value = false
          showLoadedRewardedAd(activity, rewardType, unitId)
        }
      },
      onFailed = { reason ->
        if (_isWaitingForAdLoad.value) {
          adLoadWaitJob?.cancel()
          adLoadWaitJob = null
          _isWaitingForAdLoad.value = false
          notifyUser("Rewarded ad unavailable: $reason")
        }
      },
    )
  }

  private fun showLoadedRewardedAd(activity: Activity, rewardType: AdRewardType, unitId: String) {
    adManager.showLoadedAd(
      activity = activity,
      adUnitId = unitId,
      onUserEarnedReward = { grantRewardNow(rewardType, System.currentTimeMillis()) },
      onDismissedWithoutReward = { notifyUser("Ad closed early — no reward granted.") },
      onFailedToShow = { err -> notifyUser("Ad failed to display: $err") },
    )
  }

  private fun startOfflineHeraldSession(rewardType: AdRewardType) {
    val now = System.currentTimeMillis()
    val cur = _state.value
    val unitId = adManager.resolveAdUnitId(cur.adState)
    val session = RewardedAdSession(
      rewardType = rewardType,
      availability = RewardedAdAvailability.OFFLINE_CACHED_HERALD,
      unitId = unitId,
      durationMs = adManager.config.watchDurationMs,
      startedAtMs = now,
    )
    _activeAdSession.value = session
    _adRemainingMs.value = session.durationMs

    viewModelScope.launch {
      var rem = session.durationMs
      while (rem > 0L && _activeAdSession.value == session) {
        delay(200L)
        rem = (rem - 200L).coerceAtLeast(0L)
        _adRemainingMs.value = rem
      }
      if (_activeAdSession.value == session) {
        _activeAdSession.value = null
        grantRewardNow(rewardType, System.currentTimeMillis())
      }
    }
  }

  fun cancelRewardedAdSession() {
    _activeAdSession.value = null
    _adRemainingMs.value = 0L
  }

  private fun grantRewardNow(rewardType: AdRewardType, nowMs: Long) {
    mutateAndSave { s, now ->
      val stats = CombatCalculator.computeDerivedStats(s, LoadoutType.MELEE, now)
      val res = adManager.applyReward(s, rewardType, stats.maxHp, now)
      res.updatedState to res.message
    }
  }

  fun unlockPatronPass() {
    mutateAndSave { s, _ -> GameActions.unlockPatronPassWithGold(s) }
  }

  // --- ACTIVITIES ---

  fun startMining() = mutateAndSave { s, now -> GameEngine.startMining(s, now) to "Started Mining at the shared vein." }
  fun startFishing() = mutateAndSave { s, now -> GameEngine.startFishing(s, now) to "Started Fishing at the shared spot." }
  fun startWoodcutting(treeId: String) = mutateAndSave { s, now -> GameEngine.startWoodcutting(s, treeId, now) to "Started Woodcutting." }
  fun stopPrimaryActivity() = mutateAndSave { s, _ -> GameEngine.stopPrimaryActivity(s) to "Stopped active task." }

  fun startProductionBatch(recipeId: String, qty: Int) = mutateAndSave { s, now ->
    GameEngine.startProductionBatch(s, recipeId, qty, now)
  }

  fun startCookingBatch(recipeId: String, fuelLogId: String, qty: Int) = mutateAndSave { s, now ->
    GameEngine.startCookingBatch(s, recipeId, fuelLogId, qty, now)
  }

  fun cancelCookingBatch() = mutateAndSave { s, _ ->
    GameEngine.cancelCookingBatch(s) to "Cooking batch cancelled. Unused ingredients released."
  }

  fun startThieving(targetId: String) = mutateAndSave { s, now -> GameEngine.startThieving(s, targetId, now) }
  fun startPrayerOffering(boneId: String, qty: Int) = mutateAndSave { s, now -> GameEngine.startPrayerOffering(s, boneId, qty, now) }
  fun activateBlessing(blessingId: String) = mutateAndSave { s, now -> GameActions.activateBlessing(s, blessingId, now) }
  fun startEnchanting(instanceId: String) = mutateAndSave { s, now -> GameEngine.startEnchanting(s, instanceId, now) }
  fun startForgeUpgrade(instanceIds: List<String>) = mutateAndSave { s, now -> GameEngine.startForgeUpgrade(s, instanceIds, now) }
  fun startSkillPrestige(skill: SkillId) = mutateAndSave { s, now -> GameEngine.startSkillPrestige(s, skill, now) }

  // --- COMBAT & AUTOMATION ---

  fun startCombat(monsterId: String, isHunting: Boolean = false, huntStars: Int = 1, isRealmBoss: Boolean = false) =
    mutateAndSave { s, now -> GameEngine.startCombat(s, monsterId, isHunting, huntStars, isRealmBoss, now) }

  fun updateAutomation(transform: (CombatAutomationSettings) -> CombatAutomationSettings) =
    mutateAndSave { s, _ -> s.copy(automation = transform(s.automation)) to null }

  fun eatFoodNow() = mutateAndSave { s, now ->
    val foodId = s.automation.equippedFoodId
    val def = com.example.game.data.ItemCatalog.get(foodId)
    if (def == null || def.healAmount <= 0) return@mutateAndSave s to "Select a cooked food first."
    val next = GameEngine.consumeStackItem(s, foodId, 1L) ?: return@mutateAndSave s to "No ${def.name} in inventory."
    val stats = CombatCalculator.computeDerivedStats(next, LoadoutType.MELEE, now)
    val healed = (next.currentHp + def.healAmount).coerceAtMost(stats.maxHp)
    next.copy(currentHp = healed) to "Ate ${def.name} (+${def.healAmount} HP)."
  }

  // --- ITEMS, EQUIPMENT, PETS ---

  fun equipInstance(instanceId: String, loadout: LoadoutType) = mutateAndSave { s, _ -> GameActions.equipInstance(s, instanceId, loadout) }
  fun equipStackToRanged(itemId: String) = mutateAndSave { s, _ -> GameActions.equipStackToRanged(s, itemId) }
  fun autoEquipBestGear(loadout: LoadoutType? = null) = mutateAndSave { s, _ -> GameActions.autoEquipBestGear(s, loadout) }
  fun unequipSlot(loadout: LoadoutType, slot: EquipmentSlot) = mutateAndSave { s, _ -> GameActions.unequipSlot(s, loadout, slot) to null }
  fun toggleLockEquipment(instanceId: String) = mutateAndSave { s, _ -> GameActions.toggleLockEquipment(s, instanceId) to null }
  fun sellEquipment(instanceId: String) = mutateAndSave { s, _ -> GameActions.sellEquipment(s, instanceId) }
  fun bulkSellEquipment(maxTier: Int) = mutateAndSave { s, _ -> GameActions.bulkSellUnprotectedEquipment(s, maxTier) }
  fun sellStackItem(itemId: String, qty: Long) = mutateAndSave { s, _ -> GameActions.sellStackItem(s, itemId, qty) }
  fun drinkPotion(potionId: String) = mutateAndSave { s, now -> GameActions.drinkPotion(s, potionId, now) }
  fun setActivePet(petId: String) = mutateAndSave { s, _ -> s.copy(activePetId = petId) to "Active pet updated." }
  fun claimCollectionMilestone(threshold: Int) = mutateAndSave { s, _ -> GameActions.claimCollectionMilestone(s, threshold) }

  // --- MAP, QUESTS, ACHIEVEMENTS, ACCOUNT ---

  fun unlockRegion(regionId: String) = mutateAndSave { s, _ -> GameActions.unlockRegion(s, regionId) }
  fun contributeTownProject(projectId: String) = mutateAndSave { s, now -> GameActions.contributeTownProject(s, projectId, now) }
  fun claimQuest(questId: String) = mutateAndSave { s, now -> GameActions.claimQuest(s, questId, now) }
  fun claimAchievement(achievementId: String) = mutateAndSave { s, _ -> GameActions.claimAchievement(s, achievementId) }
  fun buyPrestigeUpgrade(upgradeId: String) = mutateAndSave { s, _ -> GameActions.buyPrestigeUpgrade(s, upgradeId) }
  fun performAccountPrestige() = mutateAndSave { s, _ -> GameActions.performAccountPrestige(s) }
  fun buyHuntingShopItem(itemId: String, cost: Long) = mutateAndSave { s, _ -> GameActions.buyHuntingShopItem(s, itemId, cost) }
  fun buySupplyItem(itemId: String, qty: Long, unitPrice: Long) = mutateAndSave { s, _ -> GameActions.buySupplyItem(s, itemId, qty, unitPrice) }

  fun openTreasureChest(chestId: String) {
    val now = System.currentTimeMillis()
    val (next, rewards, err) = GameActions.openTreasureChest(_state.value, chestId)
    if (err != null) {
      notifyUser(err)
      return
    }
    _state.value = next.copy(lastActiveTimestampMs = now)
    val title = com.example.game.data.ItemCatalog.get(chestId)?.name ?: "Treasure Chest"
    _openedChestRewards.value = title to rewards
    viewModelScope.launch { repository.save(_state.value) }
  }

  fun dismissChestRewards() {
    _openedChestRewards.value = null
  }

  fun resetSessionStats() {
    val now = System.currentTimeMillis()
    _state.value = _state.value.copy(sessionStats = SessionStats(startedAtMs = now))
  }

  fun setSkillGoal(skill: SkillId, targetLevel: Int?) {
    val map = _skillGoals.value.toMutableMap()
    if (targetLevel == null || targetLevel <= 0) map.remove(skill) else map[skill] = targetLevel.coerceIn(1, 130)
    _skillGoals.value = map
  }

  fun updateSettings(transform: (GameSettings) -> GameSettings) = mutateAndSave { s, _ ->
    s.copy(settings = transform(s.settings)) to null
  }

  fun updatePlayerName(name: String) = mutateAndSave { s, _ ->
    val clean = name.trim().take(20).ifBlank { "Wanderer" }
    s.copy(playerName = clean) to "Profile updated."
  }

  fun exportSaveString(): String = repository.exportSaveJson(_state.value)

  fun importSaveString(rawJson: String) {
    val result = repository.importSaveJson(rawJson)
    result.onSuccess { imported ->
      val now = System.currentTimeMillis()
      val simulated = OfflineSimulator.simulateOffline(imported, now)
      _state.value = simulated
      viewModelScope.launch { repository.save(simulated) }
      notifyUser("Save restored successfully.")
    }.onFailure {
      notifyUser("Invalid save data format.")
    }
  }
}
