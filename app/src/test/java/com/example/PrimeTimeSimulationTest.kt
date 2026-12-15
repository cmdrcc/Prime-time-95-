package com.example

import com.example.sim.data.AdContractCatalog
import com.example.sim.data.ProgrammeCatalog
import com.example.sim.engine.AudienceEngine
import com.example.sim.engine.SimulationEngine
import com.example.sim.engine.TowerNavigationEngine
import com.example.sim.model.ContractDifficulty
import com.example.sim.model.DayOfWeek
import com.example.sim.model.DemographicGroup
import com.example.sim.model.LedgerCategory
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RoomId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrimeTimeSimulationTest {

  @Test
  fun `catalogs meet scale and 8-floor tower requirements`() {
    assertTrue("Expected >= 100 programmes", ProgrammeCatalog.allProgrammes.size >= 100)
    assertTrue("Expected >= 40 ad contracts", AdContractCatalog.allContracts.size >= 40)
    assertEquals(10, RoomId.entries.size)
    assertEquals((1..8).toSet(), RoomId.entries.map { it.floor }.toSet())
    assertEquals(10, com.example.assets.AssetManifest.buildingComponents.size)
    assertEquals(10, com.example.assets.AssetManifest.roomBackgrounds.size)
    assertEquals(12, com.example.assets.AssetManifest.characterSpriteSheets.size)
    assertEquals(9, com.example.assets.AssetManifest.vhsCovers.size)
    assertTrue(com.example.assets.AssetManifest.interfaceAssets.size >= 18)
    assertTrue(com.example.assets.AssetManifest.musicTracks.any { it.id == "sign_off" && it.rawRes == R.raw.music_sign_off })
    assertTrue(com.example.assets.AssetManifest.musicTracks.any { it.id == "prime_time_tycoon" && it.rawRes == R.raw.music_prime_time_tycoon })
    assertTrue(com.example.assets.AssetManifest.musicTracks.any { it.id == "cubicle_breeze_95" && it.rawRes == R.raw.music_cubicle_breeze_95 })
    assertTrue(com.example.assets.AssetManifest.musicTracks.any { it.id == "lobby_level_4" && it.rawRes == R.raw.music_lobby_level_4 })
    assertTrue(com.example.assets.AssetManifest.musicTracks.any { it.id == "breaking_news_95" && it.rawRes == R.raw.music_breaking_news_95 })
    assertTrue(com.example.assets.AssetManifest.musicTracks.any { it.id == "shady_agency" && it.rawRes == R.raw.music_shady_agency })
    assertEquals("sign_off", com.example.assets.AssetManifest.defaultMusicTrack.id)
  }

  @Test
  fun `full 12-step core gameplay loop works end-to-end`() {
    // 1. Start a new game (Monday 08:00 AM, 1995)
    var state = SimulationEngine.createNewGame()
    assertEquals(DayOfWeek.MON, state.time.day)
    assertEquals(8, state.time.hour)
    assertEquals(1995, state.time.year)
    assertEquals(52000, state.cash)

    // 2. Visit the programme distributor (walk character to 2F Distributor)
    state = TowerNavigationEngine.sendPlayerToRoom(state, RoomId.DISTRIBUTOR, instantTravel = true)
    assertEquals(RoomId.DISTRIBUTOR.floor, state.characters.first().currentFloor)
    assertTrue(RoomId.DISTRIBUTOR.isOpenAt(state.time.hour))

    // 3. Purchase a programme
    val progToBuy = state.distributorInventory.first { it.durationHours == 1 && it.purchasePrice <= 4500 }
    val buyOutcome = SimulationEngine.purchaseProgramme(state, progToBuy.id)
    assertTrue(buyOutcome.isSuccess)
    state = buyOutcome.state
    assertTrue(state.archive.any { it.id == progToBuy.id })
    assertTrue(state.ledger.any { it.category == LedgerCategory.PROGRAMME_PURCHASE })

    // 4. Visit the advertising agency (3F)
    state = TowerNavigationEngine.sendPlayerToRoom(state, RoomId.ADVERTISING_AGENCY, instantTravel = true)
    assertEquals(RoomId.ADVERTISING_AGENCY.floor, state.characters.first().currentFloor)

    // 5. Accept an achievable local ad contract (no specific demo restriction so any strong show qualifies)
    val localContract = state.availableContracts.first {
      it.difficulty == ContractDifficulty.LOCAL && it.requiredDemographic == null && it.requiredBroadcasts == 2
    }
    val acceptOutcome = SimulationEngine.acceptContract(state, localContract.id)
    assertTrue(acceptOutcome.isSuccess)
    state = acceptOutcome.state
    val activeContract = state.activeContracts.first { it.id == localContract.id }

    // 6. Schedule the programme and advertisement into prime time slots (MON 19:00 & MON 20:00)
    val primeShow = state.archive.maxBy { it.popularity + it.quality }
    state = SimulationEngine.scheduleProgramme(state, DayOfWeek.MON, 19, primeShow.id).state
    state = SimulationEngine.scheduleAd(state, DayOfWeek.MON, 19, activeContract.id).state
    // Schedule a second 1-hour show at 20:00 (or reuse after 19:00)
    val secondShow = state.archive.first { it.id != primeShow.id && it.durationHours == 1 }
    state = SimulationEngine.scheduleProgramme(state, DayOfWeek.MON, 20, secondShow.id).state
    state = SimulationEngine.scheduleAd(state, DayOfWeek.MON, 20, activeContract.id).state

    // 7. Advance time until broadcasting occurs through 21:00 (13 hours from 08:00 AM -> 21:00)
    val cashBeforeBroadcasts = state.cash
    state = SimulationEngine.advanceHours(state, 13)
    assertEquals(21, state.time.hour)

    // 8. Calculate audience ratings & verify market ceiling <= 1,000,000
    assertEquals(13, state.ratingsHistory.size)
    val hour19Snap = state.ratingsHistory.first { it.hour == 19 }
    assertTrue("Expected prime time viewers > 0", hour19Snap.playerViewers > 0)
    assertTrue("Expected predicted viewers > 0", hour19Snap.predictedViewers > 0)
    assertTrue(
      "Combined 3-station viewership must stay within 1M market",
      hour19Snap.playerViewers + hour19Snap.rival1Viewers + hour19Snap.rival2Viewers <= AudienceEngine.TOTAL_MARKET_POPULATION,
    )

    // 9 & 10. Evaluate ad contract & receive payment directly into spendable cash
    assertTrue(
      "Contract should be completed after 2 qualifying spots",
      state.completedContracts.any { it.id == activeContract.id },
    )
    assertTrue(
      "Cash should reflect ad revenue payout",
      state.cash > cashBeforeBroadcasts,
    )
    assertTrue(
      "Ledger should record AD_REVENUE",
      state.ledger.any { it.category == LedgerCategory.AD_REVENUE && it.amount == activeContract.totalPayment },
    )

    // 11. Spend the earned money (e.g., upgrade transmitter in Engineering or buy news/production)
    val txOutcome = SimulationEngine.upgradeTransmitter(state)
    assertTrue(txOutcome.isSuccess)
    state = txOutcome.state
    assertEquals(2, state.infrastructure.transmitterLevel)
    assertTrue(state.ledger.any { it.category == LedgerCategory.UPGRADE })

    // Verify rivals also ran and remained active
    assertEquals(2, state.rivals.size)
    assertTrue(state.rivals.all { it.lastHourViewers > 0 })
  }

  @Test
  fun `newsroom and original production studio feed into archive`() {
    var state = SimulationEngine.createNewGame()
    val story = state.newsStories.first()
    val newsRes = SimulationEngine.purchaseNewsStory(state, story.id)
    assertTrue(newsRes.isSuccess)
    state = newsRes.state
    assertTrue(state.archive.any { it.isNewsBroadcast })

    val prodRes = SimulationEngine.commissionProduction(
      state = state,
      title = "Late Night Synth '95",
      genre = ProgrammeGenre.SITCOM,
      budgetTier = 1,
      targetDemographic = DemographicGroup.YOUNG_ADULTS,
      durationHours = 1,
    )
    assertTrue(prodRes.isSuccess)
    state = prodRes.state
    assertFalse(state.productions.first().completed)

    // Advance 6 hours to complete indie 6-hour production
    state = SimulationEngine.advanceHours(state, 6)
    assertTrue(state.productions.first().completed)
    assertTrue(state.archive.any { it.title == "Late Night Synth '95" && it.isOriginalProduction })
  }
}
