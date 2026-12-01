package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.ads.AdRewardType
import com.example.game.model.SkillId
import com.example.game.ui.GameViewModel
import com.example.game.ui.components.AdLoadingDialog
import com.example.game.ui.components.ChestRewardsDialog
import com.example.game.ui.components.FloatingXpDropToast
import com.example.game.ui.components.OfflineReportDialog
import com.example.game.ui.components.PersistentActivityStatusBar
import com.example.game.ui.components.RewardedAdHeraldDialog
import com.example.game.ui.components.RewardedInterstitialIntroDialog
import com.example.game.ui.components.TopHudBar
import com.example.game.ui.components.findActivity
import com.example.game.ui.screens.*
import com.example.ui.theme.*

enum class PrimaryDestination(
  val label: String,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
) {
  SKILLS("Skills", Icons.Filled.Construction, Icons.Outlined.Construction),
  COMBAT("Combat", Icons.Filled.Security, Icons.Outlined.Security),
  ITEMS("Items", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
  MAP("Map", Icons.Filled.Explore, Icons.Outlined.Explore),
  ACCOUNT("Account", Icons.Filled.Person, Icons.Outlined.Person),
}

class MainActivity : ComponentActivity() {
  private val viewModel: GameViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    viewModel.initializeAds(this)
    setContent {
      ObsidianCrownTheme {
        ObsidianCrownApp(viewModel = viewModel)
      }
    }
  }
}

@Composable
fun ObsidianCrownApp(viewModel: GameViewModel) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val bannerMsg by viewModel.bannerMessage.collectAsStateWithLifecycle()
  val pendingAdIntro by viewModel.pendingAdIntro.collectAsStateWithLifecycle()
  val isWaitingForAdLoad by viewModel.isWaitingForAdLoad.collectAsStateWithLifecycle()
  val adSession by viewModel.activeAdSession.collectAsStateWithLifecycle()
  val adRemainingMs by viewModel.adRemainingMs.collectAsStateWithLifecycle()
  val activity = LocalContext.current.findActivity()
  val floatingDropToast by viewModel.floatingDropToast.collectAsStateWithLifecycle()
  val openedChestRewards by viewModel.openedChestRewards.collectAsStateWithLifecycle()

  var currentDestination by remember { mutableStateOf(PrimaryDestination.SKILLS) }
  var selectedSkill by remember { mutableStateOf<SkillId?>(null) }
  var selectedItemsTab by remember { mutableStateOf(ItemsTab.INVENTORY) }

  BackHandler(enabled = currentDestination != PrimaryDestination.SKILLS && selectedSkill == null) {
    currentDestination = PrimaryDestination.SKILLS
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(bannerMsg) {
    val msg = bannerMsg ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
    viewModel.dismissBanner()
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> viewModel.onAppPaused()
        Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val nowMs = state.lastActiveTimestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
  val navContainerColor = Color(0xFF0F1118)

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 700.dp

    Scaffold(
      containerColor = BgPrimary,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      contentWindowInsets = WindowInsets.safeDrawing,
      topBar = {
        Column {
          TopHudBar(state = state, nowMs = nowMs)
          PersistentActivityStatusBar(
            state = state,
            onStopPrimary = { viewModel.stopPrimaryActivity() },
            onCancelCooking = { viewModel.cancelCookingBatch() },
          )
        }
      },
      bottomBar = {
        if (!useNavRail) {
          Column {
            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
            NavigationBar(
              containerColor = navContainerColor,
              contentColor = TextPrimary,
              windowInsets = WindowInsets.navigationBars,
            ) {
              PrimaryDestination.entries.forEach { dest ->
                val selected = currentDestination == dest
                NavigationBarItem(
                  selected = selected,
                  onClick = { currentDestination = dest },
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                      contentDescription = dest.label,
                    )
                  },
                  label = { Text(dest.label, maxLines = 1) },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = AccentSuccess,
                    selectedTextColor = AccentSuccess,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = AccentSuccess.copy(alpha = 0.14f),
                  ),
                  modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavRail) {
          NavigationRail(containerColor = navContainerColor) {
            PrimaryDestination.entries.forEach { dest ->
              val selected = currentDestination == dest
              NavigationRailItem(
                selected = selected,
                onClick = { currentDestination = dest },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = AccentSuccess,
                  selectedTextColor = AccentSuccess,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                  indicatorColor = AccentSuccess.copy(alpha = 0.14f),
                ),
                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
              )
            }
          }
        }

        Box(modifier = Modifier.fillMaxSize()) {
          when (currentDestination) {
            PrimaryDestination.SKILLS -> SkillsScreen(
              state = state,
              nowMs = nowMs,
              viewModel = viewModel,
              selectedSkill = selectedSkill,
              onSelectSkill = { selectedSkill = it },
              onNavigateToCombat = { currentDestination = PrimaryDestination.COMBAT },
            )
            PrimaryDestination.COMBAT -> CombatScreen(
              state = state,
              nowMs = nowMs,
              viewModel = viewModel,
            )
            PrimaryDestination.ITEMS -> ItemsScreen(
              state = state,
              nowMs = nowMs,
              viewModel = viewModel,
              selectedTab = selectedItemsTab,
              onSelectTab = { selectedItemsTab = it },
            )
            PrimaryDestination.MAP -> MapScreen(
              state = state,
              nowMs = nowMs,
              viewModel = viewModel,
              onNavigateToCombat = { currentDestination = PrimaryDestination.COMBAT },
              onNavigateToForge = {
                selectedItemsTab = ItemsTab.FORGE
                currentDestination = PrimaryDestination.ITEMS
              },
              onNavigateToSkill = { skillId ->
                selectedSkill = skillId
                currentDestination = PrimaryDestination.SKILLS
              },
            )
            PrimaryDestination.ACCOUNT -> AccountScreen(
              state = state,
              nowMs = nowMs,
              viewModel = viewModel,
            )
          }

          FloatingXpDropToast(
            message = floatingDropToast,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 10.dp),
          )
        }
      }
    }

    val pendingReport = state.pendingOfflineReport
    if (pendingReport != null && state.settings.offlineNotifications) {
      OfflineReportDialog(
        report = pendingReport,
        onClaimNormal = { viewModel.dismissOfflineReport() },
        onWatchAdDouble = { viewModel.requestOptInRewardedAd(AdRewardType.DOUBLE_OFFLINE_CLAIM, activity) },
      )
    }

    val introReward = pendingAdIntro
    if (introReward != null) {
      RewardedInterstitialIntroDialog(
        rewardType = introReward,
        availability = viewModel.adManager.checkAvailability(state.adState, nowMs),
        onWatchAd = { viewModel.confirmPendingRewardedAd(activity) },
        onSkip = { viewModel.dismissPendingAdIntro() },
      )
    }

    if (isWaitingForAdLoad) {
      AdLoadingDialog(onCancel = { viewModel.cancelAdLoading() })
    }

    val activeAd = adSession
    if (activeAd != null) {
      RewardedAdHeraldDialog(
        session = activeAd,
        remainingMs = adRemainingMs,
        onCancel = { viewModel.cancelRewardedAdSession() },
      )
    }

    val chestModal = openedChestRewards
    if (chestModal != null) {
      ChestRewardsDialog(
        title = chestModal.first,
        rewards = chestModal.second,
        onContinue = { viewModel.dismissChestRewards() },
      )
    }
  }
}
