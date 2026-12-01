package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.game.engine.GameEngine
import com.example.game.persistence.AppDatabase
import com.example.game.persistence.GameRepository
import com.example.game.persistence.SaveEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun appName_matchesObsidianCrown() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Obsidian Crown", appName)
  }

  @Test
  fun roomPersistence_savesAndRecoversFromCorruptedPrimarySlot() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.saveDao()
      val repo = GameRepository(dao)
      val now = 1_750_000_000_000L

      val saved = GameEngine.createNewGame(now).copy(gold = 9876L, playerName = "SirTest")
      repo.save(saved)

      // Corrupt primary slot while keeping backup intact
      val primary = dao.getSave("primary")!!
      dao.upsertSave(primary.copy(stateJson = "{corrupted_json", checksum = 12345L))

      val recovered = repo.loadOrCreate(now)
      assertEquals(9876L, recovered.gold)
      assertEquals("SirTest", recovered.playerName)
    } finally {
      db.close()
    }
  }

  @Test
  fun uiSmoke_fivePrimaryDestinations_and_noMagicOrDebugControls() {
    composeRule.onNodeWithTag("nav_skills").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_combat").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_items").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_map").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_account").assertIsDisplayed()

    // Navigate to Combat and confirm Melee & Ranged exist without Magic
    composeRule.onNodeWithTag("nav_combat").performClick()
    composeRule.onNodeWithTag("combat_style_melee").assertExists()
    composeRule.onNodeWithTag("combat_style_ranged").assertExists()
    assertEquals(0, composeRule.onAllNodesWithText("Magic", substring = true, ignoreCase = true).fetchSemanticsNodes().size)

    // Navigate to Account -> Settings and ensure zero debug/cheat toggles exist
    composeRule.onNodeWithTag("nav_account").performClick()
    composeRule.onNodeWithTag("account_tab_settings").performClick()
    assertEquals(0, composeRule.onAllNodesWithText("Debug", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
  }
}
