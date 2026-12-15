package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.persistence.SaveRepository
import com.example.sim.engine.SimulationEngine
import com.example.sim.model.DayOfWeek
import com.example.ui.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `app name matches Prime Time 95`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Prime Time '95", appName)
  }

  @Test
  fun `step 12 save reload and json import export preserve full game state`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = SaveRepository(context)

    var state = SimulationEngine.createNewGame()
    val prog = state.distributorInventory.first { it.durationHours == 1 }
    state = SimulationEngine.purchaseProgramme(state, prog.id).state
    val ad = state.availableContracts.first()
    state = SimulationEngine.acceptContract(state, ad.id).state
    state = SimulationEngine.takeLoan(state, 10000).state
    state = SimulationEngine.commissionProduction(
      state = state,
      title = "Nightline Special '95",
      genre = com.example.sim.model.ProgrammeGenre.SERIES,
      budgetTier = 1,
      targetDemographic = com.example.sim.model.DemographicGroup.YOUNG_ADULTS,
      durationHours = 1,
    ).state
    state = SimulationEngine.scheduleProgramme(state, DayOfWeek.MON, 19, prog.id).state
    state = SimulationEngine.scheduleAd(state, DayOfWeek.MON, 19, ad.id).state
    state = SimulationEngine.advanceHours(state, 14)

    repo.saveToSlot("slot_test", "Test Save", state)
    val loaded = repo.loadSlot("slot_test")
    assertNotNull(loaded)
    val ls = loaded!!.state
    assertEquals(state.cash, ls.cash)
    assertEquals(state.openingCash, ls.openingCash)
    assertEquals(state.totalRevenueEarned, ls.totalRevenueEarned)
    assertEquals(state.totalExpensesPaid, ls.totalExpensesPaid)
    assertEquals(state.totalLoansDrawn, ls.totalLoansDrawn)
    assertEquals(state.totalLoansRepaid, ls.totalLoansRepaid)
    assertEquals(state.nextLedgerSeq, ls.nextLedgerSeq)
    assertEquals(state.infrastructure.outstandingLoan, ls.infrastructure.outstandingLoan)
    assertEquals(state.productions.size, ls.productions.size)
    assertEquals(state.time.totalHoursElapsed, ls.time.totalHoursElapsed)
    assertEquals(state.archive.size, ls.archive.size)
    assertEquals(state.activeContracts.size, ls.activeContracts.size)
    assertEquals(state.ratingsHistory.size, ls.ratingsHistory.size)
    assertEquals(state.lastHourDiagnostics?.playerViewers, ls.lastHourDiagnostics?.playerViewers)
    assertEquals(state.rivals.map { it.cash }, ls.rivals.map { it.cash })

    val exportedJson = repo.exportStateJson(state)
    val reimported = repo.importStateJson(exportedJson)
    assertNotNull(reimported)
    assertEquals(state.cash, reimported!!.cash)
    assertEquals(state.totalLoansDrawn, reimported.totalLoansDrawn)
    assertEquals(state.ledger.size, reimported.ledger.size)
    assertEquals(state.lastHourDiagnostics?.airedTitle, reimported.lastHourDiagnostics?.airedTitle)
  }

  @Test
  fun `ui launches title screen starts new game and opens developer diagnostics panel`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = GameViewModel(app)

    composeTestRule.setContent {
      val uiState by vm.uiState.collectAsState()
      PrimeTimeApp(uiState = uiState, viewModel = vm)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("new_game_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("new_game_button").performClick()
    composeTestRule.waitForIdle()

    assertTrue(!vm.uiState.value.showTitleScreen)
    vm.skipHours(2)
    vm.dismissBanner()
    vm.openRoomDirectly(com.example.sim.model.RoomId.EXECUTIVE_OFFICE)
    composeTestRule.waitForIdle()
    assertEquals(com.example.sim.model.RoomId.EXECUTIVE_OFFICE, vm.uiState.value.activeRoom)

    composeTestRule.onNodeWithTag("exec_open_diagnostics_button").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertTrue("Expected showDiagnosticsPanel to be true after click", vm.uiState.value.showDiagnosticsPanel)
    try {
      composeTestRule.onNodeWithTag("diagnostics_dialog").assertIsDisplayed()
    } catch (t: AssertionError) {
      throw AssertionError("diagnostics_dialog not displayed. Semantics tree:\n${composeTestRule.onRoot().printToString()}", t)
    }
    composeTestRule.onNodeWithTag("diag_tab_tx").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("diag_tab_errors").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("diag_run_audit_button").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertTrue(vm.uiState.value.gameState.diagnosticLogs.any { it.category == "MANUAL_AUDIT" })
    composeTestRule.onNodeWithTag("close_diagnostics_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(!vm.uiState.value.showDiagnosticsPanel)
  }

  @Test
  fun `ui opens scheduler and schedules moves copies and clears programmes without crashing`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = GameViewModel(app)

    composeTestRule.setContent {
      val uiState by vm.uiState.collectAsState()
      PrimeTimeApp(uiState = uiState, viewModel = vm)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("new_game_button").performClick()
    composeTestRule.waitForIdle()

    // Accept one ad contract so ad tray & ad slot assignment in Scheduler are exercised too
    val contractId = vm.uiState.value.gameState.availableContracts.first().id
    vm.acceptContract(contractId)
    vm.dismissBanner()

    // Open Scheduler via HUD Schedule button
    composeTestRule.onNodeWithTag("hud_schedule_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.sim.model.RoomId.PROGRAMME_ARCHIVE, vm.uiState.value.activeRoom)

    // 1. Schedule a 2-hour movie tape at 19:00 (scroll LazyColumn first)
    composeTestRule.onNodeWithTag("tape_chip_prog_003").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_lazy_list").performScrollToNode(hasTestTag("sched_slot_19"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_slot_19").performClick()
    composeTestRule.waitForIdle()

    val mon = vm.uiState.value.gameState.time.day
    val slot19 = vm.uiState.value.gameState.schedule.first { it.day == mon && it.hour == 19 }
    val slot20 = vm.uiState.value.gameState.schedule.first { it.day == mon && it.hour == 20 }
    assertEquals("prog_003", slot19.programmeId)
    assertEquals("prog_003", slot20.programmeId)

    // 2. Schedule a 1-hour show at 18:00 and verify both 18:00 & 19:00 render
    composeTestRule.onNodeWithTag("tape_chip_prog_043").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_lazy_list").performScrollToNode(hasTestTag("sched_slot_18"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_slot_18").performClick()
    composeTestRule.waitForIdle()
    assertEquals("prog_043", vm.uiState.value.gameState.schedule.first { it.day == mon && it.hour == 18 }.programmeId)

    // 3. Verify 2-hour movie at 23:00 (midnight boundary) fails gracefully without crashing
    composeTestRule.onNodeWithTag("tape_chip_prog_003").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_lazy_list").performScrollToNode(hasTestTag("sched_slot_23"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_slot_23").performClick()
    composeTestRule.waitForIdle()
    assertEquals(null, vm.uiState.value.gameState.schedule.first { it.day == mon && it.hour == 23 }.programmeId)

    // 4. Move 18:00 show to 21:00 and clear 19:00 block
    composeTestRule.onNodeWithTag("sched_lazy_list").performScrollToNode(hasTestTag("move_slot_18"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("move_slot_18").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_lazy_list").performScrollToNode(hasTestTag("sched_slot_21"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_slot_21").performClick()
    composeTestRule.waitForIdle()
    assertEquals("prog_043", vm.uiState.value.gameState.schedule.first { it.day == mon && it.hour == 21 }.programmeId)

    composeTestRule.onNodeWithTag("sched_lazy_list").performScrollToNode(hasTestTag("clear_slot_19"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("clear_slot_19").performClick()
    composeTestRule.waitForIdle()
    assertEquals(null, vm.uiState.value.gameState.schedule.first { it.day == mon && it.hour == 19 }.programmeId)

    // 5. Assign an ad spot at 21:00
    composeTestRule.onNodeWithTag("tray_ads_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("ad_chip_$contractId").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_lazy_list").performScrollToNode(hasTestTag("ad_slot_21"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("ad_slot_21").performClick()
    composeTestRule.waitForIdle()
    assertEquals(contractId, vm.uiState.value.gameState.schedule.first { it.day == mon && it.hour == 21 }.adContractId)

    // 6. Copy MON lineup to WED via dialog
    composeTestRule.onNodeWithTag("copy_day_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("copy_target_wed").performClick()
    composeTestRule.waitForIdle()
    assertEquals("prog_043", vm.uiState.value.gameState.schedule.first { it.day == DayOfWeek.WED && it.hour == 21 }.programmeId)

    // 7. Switch day tab to Tuesday and schedule another show
    composeTestRule.onNodeWithTag("tray_tapes_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_day_tue").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tape_chip_prog_027").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_lazy_list").performScrollToNode(hasTestTag("sched_slot_20"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sched_slot_20").performClick()
    composeTestRule.waitForIdle()
    assertEquals("prog_027", vm.uiState.value.gameState.schedule.first { it.day == DayOfWeek.TUE && it.hour == 20 }.programmeId)

    // 8. Advance 2 hours and open Ratings & Rivals screen (verifies ratings format fix too)
    vm.skipHours(2)
    composeTestRule.waitForIdle()
    vm.openRoomDirectly(com.example.sim.model.RoomId.COMPETITOR_OFFICES)
    composeTestRule.waitForIdle()
    assertEquals(com.example.sim.model.RoomId.COMPETITOR_OFFICES, vm.uiState.value.activeRoom)
  }

  @Test
  fun `bundled station music resources resolve and cycle safely`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    app.resources.openRawResource(R.raw.music_sign_off).use { stream ->
      assertTrue("Expected non-empty bundled OGG audio for Sign Off", stream.available() > 1000)
    }
    app.resources.openRawResource(R.raw.music_prime_time_tycoon).use { stream ->
      assertTrue("Expected non-empty bundled OGG audio for Prime Time Tycoon", stream.available() > 1000)
    }
    app.resources.openRawResource(R.raw.music_cubicle_breeze_95).use { stream ->
      assertTrue("Expected non-empty bundled OGG audio for Cubicle Breeze '95", stream.available() > 1000)
    }
    app.resources.openRawResource(R.raw.music_lobby_level_4).use { stream ->
      assertTrue("Expected non-empty bundled OGG audio for Lobby Level 4", stream.available() > 1000)
    }
    app.resources.openRawResource(R.raw.music_breaking_news_95).use { stream ->
      assertTrue("Expected non-empty bundled OGG audio for Breaking News '95", stream.available() > 1000)
    }
    app.resources.openRawResource(R.raw.music_shady_agency).use { stream ->
      assertTrue("Expected non-empty bundled OGG audio for Shady Agency", stream.available() > 1000)
    }

    val vm = GameViewModel(app)
    assertEquals("sign_off", vm.uiState.value.settings.selectedMusicTrackId)

    vm.nextMusicTrack()
    assertEquals("prime_time_tycoon", vm.uiState.value.settings.selectedMusicTrackId)

    vm.nextMusicTrack()
    assertEquals("cubicle_breeze_95", vm.uiState.value.settings.selectedMusicTrackId)

    vm.nextMusicTrack()
    assertEquals("lobby_level_4", vm.uiState.value.settings.selectedMusicTrackId)

    vm.nextMusicTrack()
    assertEquals("breaking_news_95", vm.uiState.value.settings.selectedMusicTrackId)

    vm.nextMusicTrack()
    assertEquals("shady_agency", vm.uiState.value.settings.selectedMusicTrackId)

    vm.nextMusicTrack()
    assertEquals("midi_synth_95", vm.uiState.value.settings.selectedMusicTrackId)

    vm.selectMusicTrack("sign_off")
    assertEquals("sign_off", vm.uiState.value.settings.selectedMusicTrackId)

    vm.autosaveOnPause()
    vm.onResumeApp()
  }
}
