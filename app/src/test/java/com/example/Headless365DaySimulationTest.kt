package com.example

import com.example.sim.engine.AudienceEngine
import com.example.sim.engine.RivalAiEngine
import com.example.sim.engine.SimulationEngine
import com.example.sim.engine.SimulationInvariantChecker
import com.example.sim.model.AgeRating
import com.example.sim.model.ContractDifficulty
import com.example.sim.model.DayOfWeek
import com.example.sim.model.DemographicGroup
import com.example.sim.model.GameState
import com.example.sim.model.LedgerCategory
import com.example.sim.model.Programme
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RoomId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

class Headless365DaySimulationTest {

  private enum class BotArchetype {
    CONSERVATIVE,
    AGGRESSIVE_EXPANSIONIST,
    BUDGET_SPECIALIST,
    PREMIUM_SPECIALIST,
    MISTAKE_PRONE,
  }

  private data class RivalSummary(
    val name: String,
    val finalCash: Int,
    val minCash: Int,
    val maxCash: Int,
    val totalRevenue: Int,
    val totalExpenses: Int,
    val completedAds: Int,
    val failedAds: Int,
    val finalRep: Int,
    val finalTxLevel: Int,
    val avgViewers: Int,
    val wentBankrupt: Boolean,
  )

  private data class SimulationTelemetry(
    val archetype: BotArchetype,
    val daysSimulated: Int,
    val hoursSimulated: Int,
    val wentBankrupt: Boolean,
    val bankruptDay: Int?,
    val dailyCashBalances: List<Int>,
    val finalCash: Int,
    val minCash: Int,
    val maxCash: Int,
    val totalRevenueEarned: Long,
    val totalExpensesPaid: Long,
    val programmeExpenses: Long,
    val completedContracts: Int,
    val failedContracts: Int,
    val adSuccessRatePct: Double,
    val avgAudienceSharePct: Double,
    val primeAvgViewers: Int,
    val distinctGenresAired: Int,
    val genreDistribution: Map<ProgrammeGenre, Int>,
    val minRep: Int,
    val maxRep: Int,
    val finalRep: Int,
    val finalTxLevel: Int,
    val finalStudioLevel: Int,
    val rivals: List<RivalSummary>,
    val invariantFailures: Int,
  )

  private fun predictSlot(state: GameState, day: DayOfWeek, hour: Int): Int {
    val slot = state.schedule.find { it.day == day && it.hour == hour }
    val prog = slot?.programmeId?.let { pid -> state.archive.find { it.id == pid } }
    val r1 = state.rivals.getOrNull(0)
    val r2 = state.rivals.getOrNull(1)
    val streak = SimulationEngine.computeConsecutiveSameGenreHours(state, day, hour)
    return AudienceEngine.predictPlayerViewers(
      programme = prog,
      day = day,
      hour = hour,
      playerReputation = state.reputation,
      playerCoveragePercent = state.infrastructure.coveragePercent,
      activeNews = state.newsStories,
      currentTotalHour = state.time.totalHoursElapsed,
      rival1 = r1,
      rival1Prog = r1?.let { RivalAiEngine.programmeAt(it, day, hour) },
      rival2 = r2,
      rival2Prog = r2?.let { RivalAiEngine.programmeAt(it, day, hour) },
      playerConsecutiveSameGenreHours = streak,
    )
  }

  private fun pickBestSchedule(
    initialState: GameState,
    day: DayOfWeek,
    archetype: BotArchetype,
    rng: Random,
  ): GameState {
    var state = initialState
    // Assign shows across morning (6-11), daytime (12-17), prime (18-22), late (23, 0-5)
    val sortedOwned = state.archive.filter { it.remainingRights > 0 }
    if (sortedOwned.isEmpty()) return state

    // Build day lineup cleanly with genre diversity and age-rating awareness
    var h = 0
    var lastGenre: ProgrammeGenre? = null
    var sameGenreCount = 0
    while (h < 24) {
      val currentOwned = state.archive.filter { it.remainingRights > 0 && (h + it.durationHours) <= 24 }
      if (currentOwned.isEmpty()) {
        h++
        continue
      }

      val pick: Programme = if (archetype == BotArchetype.MISTAKE_PRONE && rng.nextInt(100) < 28) {
        // Intentionally make suboptimal picks occasionally: filler in prime time or Teen-14 in afternoon
        if (rng.nextBoolean()) {
          currentOwned.minByOrNull { it.quality + it.popularity } ?: currentOwned.first()
        } else {
          currentOwned.firstOrNull { it.ageRating == AgeRating.TEEN_14 } ?: currentOwned.random(rng)
        }
      } else {
        currentOwned.maxByOrNull { prog ->
          val baseScore = AudienceEngine.predictPlayerViewers(
            programme = prog,
            day = day,
            hour = h,
            playerReputation = state.reputation,
            playerCoveragePercent = state.infrastructure.coveragePercent,
            activeNews = state.newsStories,
            currentTotalHour = state.time.totalHoursElapsed,
            rival1 = state.rivals.getOrNull(0),
            rival2 = state.rivals.getOrNull(1),
          ).toDouble()
          val streakPenalty = if (prog.genre == lastGenre && sameGenreCount >= 2) 0.45 else 1.0
          val rightsBonus = if (prog.remainingRights >= 3) 1.05 else 0.92
          val overnightPenalty = if (h in 0..5 && prog.purchasePrice > 2500) 0.15 else 1.0
          val primeReservePenalty = if (h !in 18..22 && prog.remainingRights <= 2 && prog.quality >= 80) 0.35 else 1.0
          baseScore * streakPenalty * rightsBonus * overnightPenalty * primeReservePenalty
        } ?: currentOwned.first()
      }

      if (archetype == BotArchetype.MISTAKE_PRONE && h in 12..14 && rng.nextInt(100) < 18) {
        // Leave occasional dead-air mistake gap
        state = SimulationEngine.clearSlotProgramme(state, day, h)
        h++
        continue
      }

      val res = SimulationEngine.scheduleProgramme(state, day, h, pick.id)
      if (res.isSuccess) {
        state = res.state
        if (pick.genre == lastGenre) sameGenreCount++ else {
          lastGenre = pick.genre
          sameGenreCount = 1
        }
        h += pick.durationHours.coerceIn(1, 3)
      } else {
        h++
      }
    }

    // Place active ad contracts into highest predicted-viewer hours matching required demo
    for (contract in state.activeContracts.sortedBy { it.deadlineTotalHours }.take(4)) {
      val needed = (contract.requiredBroadcasts - contract.completedBroadcasts).coerceAtLeast(0)
      if (needed == 0) continue

      val candidateHours = (18..22).plus(14..17).plus(7..13).distinct().sortedByDescending { hr ->
        val slot = state.schedule.find { it.day == day && it.hour == hr }
        if (slot?.adContractId != null) -1_000_000
        else {
          val expected = predictSlot(state, day, hr)
          if (archetype == BotArchetype.MISTAKE_PRONE && rng.nextInt(100) < 28) {
            10000 - expected
          } else {
            val prog = slot?.programmeId?.let { pid -> state.archive.find { it.id == pid } }
            val demoAppeal = contract.requiredDemographic?.let { prog?.demographicAppeal?.get(it) ?: 20 } ?: 75
            val demoBonus = if (demoAppeal >= 65) 25000 else -80000
            if (expected >= contract.minViewers) expected + demoBonus else expected - 120000
          }
        }
      }

      var placed = 0
      for (hr in candidateHours) {
        if (placed >= needed.coerceAtMost(3)) break
        val slot = state.schedule.find { it.day == day && it.hour == hr }
        if (slot?.adContractId == null) {
          val expected = predictSlot(state, day, hr)
          val prog = slot?.programmeId?.let { pid -> state.archive.find { it.id == pid } }
          val demoAppeal = contract.requiredDemographic?.let { prog?.demographicAppeal?.get(it) ?: 20 } ?: 75
          val desperate = (contract.deadlineTotalHours - state.time.totalHoursElapsed) <= 26
          val goodMatch = expected >= contract.minViewers && demoAppeal >= 60
          if (goodMatch || desperate || archetype == BotArchetype.MISTAKE_PRONE) {
            val adRes = SimulationEngine.scheduleAd(state, day, hr, contract.id)
            if (adRes.isSuccess) {
              state = adRes.state
              placed++
            }
          }
        }
      }
    }

    return state
  }

  private fun runDailyManagerAgent(
    initialState: GameState,
    archetype: BotArchetype,
    rng: Random,
  ): Pair<GameState, Long> {
    var state = initialState
    var programmeSpendThisTick = 0L

    val hour = state.time.hour
    // Bank & engineering actions at 10:00 AM
    if (hour == 10 && RoomId.FINANCIAL_OFFICE.isOpenAt(hour)) {
      // Repay debt cleanly when cash buffer exists
      if (state.infrastructure.outstandingLoan > 0 && state.cash > 24000) {
        val repayAmt = minOf(state.infrastructure.outstandingLoan, state.cash - 16000)
        if (repayAmt >= 2000) {
          val res = SimulationEngine.repayLoan(state, repayAmt)
          if (res.isSuccess) state = res.state
        }
      }
      // Emergency loan if struggling
      if (state.cash < 5500 && state.infrastructure.outstandingLoan <= 45000) {
        val res = SimulationEngine.takeLoan(state, 10000)
        if (res.isSuccess) state = res.state
      }
      // Expansionist takes starter capital or upgrades aggressively
      if (archetype == BotArchetype.AGGRESSIVE_EXPANSIONIST &&
        state.infrastructure.transmitterLevel < 4 &&
        state.cash < 18000 &&
        state.infrastructure.outstandingLoan <= 20000
      ) {
        val res = SimulationEngine.takeLoan(state, 10000)
        if (res.isSuccess) state = res.state
      }
    }

    // Engineering upgrades at 11:00 AM
    if (hour == 11) {
      val txLevel = state.infrastructure.transmitterLevel
      val txCost = txLevel * 9000
      val txReserve = when (archetype) {
        BotArchetype.AGGRESSIVE_EXPANSIONIST -> 30000 + txLevel * 6000
        BotArchetype.CONSERVATIVE -> 52000 + txLevel * 12000
        BotArchetype.PREMIUM_SPECIALIST -> 34000 + txLevel * 7000
        BotArchetype.BUDGET_SPECIALIST -> 38000
        BotArchetype.MISTAKE_PRONE -> 28000
      }
      val maxTx = if (archetype == BotArchetype.CONSERVATIVE) 3 else if (archetype == BotArchetype.MISTAKE_PRONE) 4 else 5
      val repGate = if (archetype == BotArchetype.CONSERVATIVE) (txLevel * 14 + 34) else 0
      val contractGate = if (archetype == BotArchetype.CONSERVATIVE) (txLevel * 10) else 0
      if (txLevel < maxTx &&
        state.reputation >= repGate &&
        state.completedContracts.size >= contractGate &&
        state.cash >= txCost + txReserve
      ) {
        val res = SimulationEngine.upgradeTransmitter(state)
        if (res.isSuccess) state = res.state
      }

      val stLevel = state.infrastructure.studioLevel
      val stCost = stLevel * 8500
      val stReserve = if (archetype == BotArchetype.AGGRESSIVE_EXPANSIONIST) 22000 else 30000
      if (stLevel < 4 && state.archive.size >= state.infrastructure.archiveCapacity - 10 && state.cash >= stCost + stReserve) {
        val res = SimulationEngine.upgradeStudio(state)
        if (res.isSuccess) state = res.state
      }
    }

    // Distributor purchases at 09:00 AM
    if (hour == 9 && RoomId.DISTRIBUTOR.isOpenAt(hour)) {
      val targetLibrarySize = when (archetype) {
        BotArchetype.BUDGET_SPECIALIST -> 16
        BotArchetype.CONSERVATIVE -> 14
        BotArchetype.AGGRESSIVE_EXPANSIONIST -> 18
        BotArchetype.PREMIUM_SPECIALIST -> 16
        BotArchetype.MISTAKE_PRONE -> 12
      }
      val minCashBuffer = when (archetype) {
        BotArchetype.CONSERVATIVE -> 14000
        BotArchetype.AGGRESSIVE_EXPANSIONIST -> 15000
        BotArchetype.BUDGET_SPECIALIST -> 4000
        BotArchetype.PREMIUM_SPECIALIST -> 20000
        BotArchetype.MISTAKE_PRONE -> 6000
      }

      var buysToday = 0
      while (state.archive.count { it.remainingRights > 0 } < targetLibrarySize &&
        state.archive.size < state.infrastructure.archiveCapacity &&
        buysToday < 4
      ) {
        val primeQualityCount = state.archive.count { it.remainingRights > 0 && it.quality >= 75 }
        val buyCheapFillSlot = buysToday >= 1 ||
          state.cash < minCashBuffer + 12000 ||
          (archetype == BotArchetype.PREMIUM_SPECIALIST && primeQualityCount >= 6) ||
          (archetype == BotArchetype.AGGRESSIVE_EXPANSIONIST && primeQualityCount >= 6)
        val maxSpend = if (buyCheapFillSlot) {
          3200
        } else {
          when (archetype) {
            BotArchetype.BUDGET_SPECIALIST -> 2500
            BotArchetype.CONSERVATIVE -> 5200
            BotArchetype.PREMIUM_SPECIALIST -> 9200
            BotArchetype.AGGRESSIVE_EXPANSIONIST -> 7400
            BotArchetype.MISTAKE_PRONE -> 7200
          }
        }
        val effectiveBuffer = if (state.archive.count { it.remainingRights > 0 } < 6) 1000 else minCashBuffer
        val candidates = state.distributorInventory.filter { p ->
          p.purchasePrice <= maxSpend &&
            (state.cash - p.purchasePrice) >= effectiveBuffer &&
            state.archive.none { it.title == p.title }
        }
        val pick = when (archetype) {
          BotArchetype.BUDGET_SPECIALIST ->
            candidates.sortedWith(compareBy<Programme> { it.purchasePrice }.thenByDescending { it.quality }).firstOrNull()
          BotArchetype.PREMIUM_SPECIALIST ->
            candidates.maxByOrNull { it.quality * 2 + it.popularity - (if (it.genre == ProgrammeGenre.FILLER) 80 else 0) }
          BotArchetype.AGGRESSIVE_EXPANSIONIST ->
            candidates.maxByOrNull { (it.popularity + it.quality) - it.purchasePrice / 450 }
          BotArchetype.CONSERVATIVE ->
            candidates.maxByOrNull { ((it.popularity + it.quality) * it.remainingRights) / (it.purchasePrice.coerceAtLeast(500) / 200.0) }
          BotArchetype.MISTAKE_PRONE ->
            candidates.shuffled(rng).firstOrNull()
        } ?: break

        val res = SimulationEngine.purchaseProgramme(state, pick.id)
        if (res.isSuccess) {
          state = res.state
          programmeSpendThisTick += pick.purchasePrice
          buysToday++
        } else break
      }

      // Emergency cheap filler if vault almost dry and cash low
      if (state.archive.count { it.remainingRights > 0 } < 5 && state.cash >= 600) {
        val cheap = state.distributorInventory.minByOrNull { it.purchasePrice }
        if (cheap != null && state.cash >= cheap.purchasePrice) {
          val res = SimulationEngine.purchaseProgramme(state, cheap.id)
          if (res.isSuccess) {
            state = res.state
            programmeSpendThisTick += cheap.purchasePrice
          }
        }
      }
    }

    // Newsroom & Original Production for premium / expansionist players at 12:00 PM
    if (hour == 12) {
      if ((archetype == BotArchetype.PREMIUM_SPECIALIST || archetype == BotArchetype.AGGRESSIVE_EXPANSIONIST) &&
        state.productions.none { !it.completed } &&
        state.archive.size < state.infrastructure.archiveCapacity - 3 &&
        state.cash > 96000
      ) {
        val tier = if (archetype == BotArchetype.PREMIUM_SPECIALIST && state.cash > 125000) 3 else 2
        val res = SimulationEngine.commissionProduction(
          state = state,
          title = "KTVX Prime Special #${state.productions.size + 1}",
          genre = if (archetype == BotArchetype.PREMIUM_SPECIALIST) ProgrammeGenre.SERIES else ProgrammeGenre.SITCOM,
          budgetTier = tier,
          targetDemographic = DemographicGroup.YOUNG_ADULTS,
          durationHours = 1,
        )
        if (res.isSuccess) {
          state = res.state
          programmeSpendThisTick += res.state.productions.first().totalCost
        }
      }

      if (archetype == BotArchetype.PREMIUM_SPECIALIST && state.cash > 22000 && rng.nextInt(100) < 25) {
        val story = state.newsStories.firstOrNull { !it.purchased && it.acquisitionCost <= 3000 }
        if (story != null && state.archive.size < state.infrastructure.archiveCapacity) {
          val res = SimulationEngine.purchaseNewsStory(state, story.id)
          if (res.isSuccess) {
            state = res.state
            programmeSpendThisTick += story.acquisitionCost
          }
        }
      }
    }

    // Schedule build at 13:00 for current day
    if (hour == 13 || state.time.totalHoursElapsed == 0) {
      state = pickBestSchedule(state, state.time.day, archetype, rng)
    }

    // Ad agency deals at 14:00 (within business hours)
    val maxActiveDeals = if (archetype == BotArchetype.AGGRESSIVE_EXPANSIONIST || archetype == BotArchetype.PREMIUM_SPECIALIST) 4 else 3
    if (hour == 14 && RoomId.ADVERTISING_AGENCY.isOpenAt(hour) && state.activeContracts.size < maxActiveDeals) {
      val primeSlots = (18..22).map { hr -> hr to predictSlot(state, state.time.day, hr) }
      val medianPrime = primeSlots.map { it.second }.sorted().getOrElse(primeSlots.size / 2) { 40000 }
      val peakPredicted = primeSlots.maxOfOrNull { it.second } ?: 40000
      val safeThreshold = when (archetype) {
        BotArchetype.CONSERVATIVE -> (medianPrime * 0.85).roundToInt()
        BotArchetype.AGGRESSIVE_EXPANSIONIST -> (medianPrime * 0.90).roundToInt()
        BotArchetype.BUDGET_SPECIALIST -> (medianPrime * 0.82).roundToInt()
        BotArchetype.PREMIUM_SPECIALIST -> (medianPrime * 0.90).roundToInt()
        BotArchetype.MISTAKE_PRONE -> (peakPredicted * 1.15).roundToInt()
      }

      val activeArchive = state.archive.filter { it.remainingRights > 0 }
      val wantContract = state.availableContracts
        .filter { c ->
          c.minViewers <= safeThreshold &&
            (archetype != BotArchetype.CONSERVATIVE || c.difficulty != ContractDifficulty.BLOCKBUSTER) &&
            (archetype != BotArchetype.BUDGET_SPECIALIST || c.difficulty != ContractDifficulty.BLOCKBUSTER) &&
            (archetype == BotArchetype.MISTAKE_PRONE || c.requiredDemographic == null || activeArchive.any { (it.demographicAppeal[c.requiredDemographic] ?: 0) >= 65 })
        }
        .maxByOrNull { c ->
          if (archetype == BotArchetype.MISTAKE_PRONE && rng.nextInt(100) < 35) c.failurePenalty
          else c.totalPayment
        }
      if (wantContract != null) {
        val res = SimulationEngine.acceptContract(state, wantContract.id)
        if (res.isSuccess) {
          state = res.state
          // Immediately place spots onto today's schedule
          state = pickBestSchedule(state, state.time.day, archetype, rng)
        }
      }
    }

    return state to programmeSpendThisTick
  }

  private fun runHeadlessSimulation(archetype: BotArchetype, days: Int = 365, seed: Int = 1995): SimulationTelemetry {
    val rng = Random(seed + archetype.ordinal * 31)
    var state = SimulationEngine.createNewGame(stationName = "KTVX-$archetype")
    var totalProgSpend = 0L
    val dailyCash = mutableListOf<Int>()
    var minCash = state.cash
    var maxCash = state.cash
    var minRep = state.reputation
    var maxRep = state.reputation
    var invariantFailureCount = 0

    var totalMarketShareSum = 0.0
    var shareSampleCount = 0
    var primeViewerSum = 0L
    var primeSampleCount = 0
    val genreCounts = mutableMapOf<ProgrammeGenre, Int>()

    // Track rivals min/max cash & viewers
    val rMinCash = mutableMapOf<String, Int>()
    val rMaxCash = mutableMapOf<String, Int>()
    val rViewerSum = mutableMapOf<String, Long>()
    val rSampleCount = mutableMapOf<String, Int>()
    for (r in state.rivals) {
      rMinCash[r.id] = r.cash
      rMaxCash[r.id] = r.cash
      rViewerSum[r.id] = 0L
      rSampleCount[r.id] = 0
    }

    // Seed initial Day 1 schedule/deals at 08:00 AM before hour loop
    state = pickBestSchedule(state, state.time.day, archetype, rng)
    var bankruptDay: Int? = null

    val totalHours = days * 24
    for (hrIdx in 0 until totalHours) {
      if (state.gameOverBankrupt) {
        if (bankruptDay == null) bankruptDay = hrIdx / 24 + 1
        break
      }

      val (managed, spend) = runDailyManagerAgent(state, archetype, rng)
      state = managed
      totalProgSpend += spend

      val airedSlot = state.schedule.find { it.day == state.time.day && it.hour == state.time.hour }
      val airedProg = airedSlot?.programmeId?.let { pid -> state.archive.find { it.id == pid } }
      if (airedProg != null) {
        genreCounts[airedProg.genre] = (genreCounts[airedProg.genre] ?: 0) + 1
      }

      val wasPrime = state.time.hour in 18..22
      state = SimulationEngine.advanceHours(state, 1)

      val diag = state.lastHourDiagnostics
      if (diag != null) {
        totalMarketShareSum += diag.marketSharePercent
        shareSampleCount++
        if (wasPrime) {
          primeViewerSum += diag.playerViewers
          primeSampleCount++
        }
      }

      minCash = minOf(minCash, state.cash)
      maxCash = maxOf(maxCash, state.cash)
      minRep = minOf(minRep, state.reputation)
      maxRep = maxOf(maxRep, state.reputation)

      for (r in state.rivals) {
        rMinCash[r.id] = minOf(rMinCash[r.id] ?: r.cash, r.cash)
        rMaxCash[r.id] = maxOf(rMaxCash[r.id] ?: r.cash, r.cash)
        rViewerSum[r.id] = (rViewerSum[r.id] ?: 0L) + r.lastHourViewers
        rSampleCount[r.id] = (rSampleCount[r.id] ?: 0) + 1
      }

      // Verify state invariants EVERY HOUR
      val audit = SimulationInvariantChecker.audit(state)
      if (!audit.allPassed) {
        invariantFailureCount += audit.failures.size
      }

      if ((hrIdx + 1) % 24 == 0) {
        dailyCash += state.cash
      }
      if (state.gameOverBankrupt && bankruptDay == null) {
        bankruptDay = hrIdx / 24 + 1
      }
    }

    val completed = state.completedContracts.size
    val failed = state.failedContracts.size
    val adTotal = completed + failed
    val adSuccessRate = if (adTotal > 0) (completed * 100.0 / adTotal) else 100.0

    val rivalSummaries = state.rivals.map { r ->
      val cnt = (rSampleCount[r.id] ?: 1).coerceAtLeast(1)
      RivalSummary(
        name = r.name,
        finalCash = r.cash,
        minCash = rMinCash[r.id] ?: r.cash,
        maxCash = rMaxCash[r.id] ?: r.cash,
        totalRevenue = r.totalRevenueEarned,
        totalExpenses = r.totalExpensesPaid,
        completedAds = r.completedContractsCount,
        failedAds = r.failedContractsCount,
        finalRep = r.reputation,
        finalTxLevel = r.transmitterLevel,
        avgViewers = ((rViewerSum[r.id] ?: 0L) / cnt).toInt(),
        wentBankrupt = r.isBankrupt,
      )
    }

    return SimulationTelemetry(
      archetype = archetype,
      daysSimulated = dailyCash.size,
      hoursSimulated = state.time.totalHoursElapsed,
      wentBankrupt = state.gameOverBankrupt,
      bankruptDay = bankruptDay,
      dailyCashBalances = dailyCash,
      finalCash = state.cash,
      minCash = minCash,
      maxCash = maxCash,
      totalRevenueEarned = state.totalRevenueEarned,
      totalExpensesPaid = state.totalExpensesPaid,
      programmeExpenses = totalProgSpend,
      completedContracts = completed,
      failedContracts = failed,
      adSuccessRatePct = adSuccessRate,
      avgAudienceSharePct = if (shareSampleCount > 0) totalMarketShareSum / shareSampleCount else 0.0,
      primeAvgViewers = if (primeSampleCount > 0) (primeViewerSum / primeSampleCount).toInt() else 0,
      distinctGenresAired = genreCounts.size,
      genreDistribution = genreCounts,
      minRep = minRep,
      maxRep = maxRep,
      finalRep = state.reputation,
      finalTxLevel = state.infrastructure.transmitterLevel,
      finalStudioLevel = state.infrastructure.studioLevel,
      rivals = rivalSummaries,
      invariantFailures = invariantFailureCount,
    )
  }

  @Test
  fun `run 365-day headless audit across all five player strategies and all AI rivals`() {
    val results = BotArchetype.entries.map { archetype ->
      runHeadlessSimulation(archetype = archetype, days = 365)
    }

    println("=== PRIME TIME '95 · 365-DAY HEADLESS AUDIT SUMMARY ===")
    for (t in results) {
      println(
        String.format(
          Locale.US,
          "%-24s | Days=%3d | Cash=%,8d (Min %,7d / Max %,8d) | Rev=%,9d | Exp=%,9d | ProgSpend=%,7d | Ads=%3dW/%2dF (%.1f%%) | Share=%.2f%% | PrimeAvg=%,6d | Genres=%d | Rep=%d(%d..%d) | TxLv=%d StLv=%d | Bankrupt=%s | InvFails=%d",
          t.archetype.name,
          t.daysSimulated,
          t.finalCash,
          t.minCash,
          t.maxCash,
          t.totalRevenueEarned,
          t.totalExpensesPaid,
          t.programmeExpenses,
          t.completedContracts,
          t.failedContracts,
          t.adSuccessRatePct,
          t.avgAudienceSharePct,
          t.primeAvgViewers,
          t.distinctGenresAired,
          t.finalRep,
          t.minRep,
          t.maxRep,
          t.finalTxLevel,
          t.finalStudioLevel,
          t.wentBankrupt.toString(),
          t.invariantFailures,
        )
      )
      for (r in t.rivals) {
        println(
          String.format(
            Locale.US,
            "   -> Rival %-20s | Cash=%,8d (Min %,7d / Max %,8d) | Rev=%,8d | Exp=%,8d | Ads=%3dW/%2dF | Rep=%d | TxLv=%d | AvgViewers=%,6d | Bankrupt=%s",
            r.name,
            r.finalCash,
            r.minCash,
            r.maxCash,
            r.totalRevenue,
            r.totalExpenses,
            r.completedAds,
            r.failedAds,
            r.finalRep,
            r.finalTxLevel,
            r.avgViewers,
            r.wentBankrupt.toString(),
          )
        )
      }
    }

    for (t in results) {
      assertEquals("${t.archetype} must have zero invariant failures across 365 days", 0, t.invariantFailures)
    }

    // Viable strategies must run full 365 days smoothly with achievable ads & positive/sustainable revenue
    val conservative = results.first { it.archetype == BotArchetype.CONSERVATIVE }
    val expansionist = results.first { it.archetype == BotArchetype.AGGRESSIVE_EXPANSIONIST }
    val budget = results.first { it.archetype == BotArchetype.BUDGET_SPECIALIST }
    val premium = results.first { it.archetype == BotArchetype.PREMIUM_SPECIALIST }
    val mistake = results.first { it.archetype == BotArchetype.MISTAKE_PRONE }

    listOf(conservative, expansionist, budget, premium).forEach { viable ->
      assertEquals("${viable.archetype} must complete all 365 days", 365, viable.daysSimulated)
      assertFalse("${viable.archetype} should remain solvent over 365 days", viable.wentBankrupt)
      assertTrue("${viable.archetype} should complete >= 25 ad contracts", viable.completedContracts >= 25)
      assertTrue("${viable.archetype} ad success rate >= 60%", viable.adSuccessRatePct >= 60.0)
      assertTrue("${viable.archetype} should air at least 5 distinct genres", viable.distinctGenresAired >= 5)
      // Verify economy isn't trivially explosive (reasonable annual balance bounds)
      assertTrue("${viable.archetype} cash shouldn't explode unrealistically (<$2.5M)", viable.finalCash < 2_500_000)
    }

    // Expansionist must actually expand infrastructure over the year
    assertTrue("Expansionist should reach Tx Lv >= 3", expansionist.finalTxLevel >= 3)
    assertTrue("Premium should draw higher prime audience than budget", premium.primeAvgViewers > budget.primeAvgViewers)

    // Mistake-prone player should experience lower rep/ad success or higher failures than disciplined bots
    assertTrue(
      "Mistake-prone bot should suffer more ad misses or lower ad success than Conservative",
      mistake.adSuccessRatePct < conservative.adSuccessRatePct || mistake.failedContracts > conservative.failedContracts || mistake.wentBankrupt,
    )

    // Rivals remain competitive without free money (already checked per-hour via invariantFailures == 0)
    assertTrue("At least one rival must stay solvent and complete contracts across 365 days",
      conservative.rivals.any { !it.wentBankrupt && it.completedAds >= 10 })
  }

  @Test
  fun `time acceleration does not skip financial transactions or diverge across step sizes`() {
    fun runWithMinuteStep(stepMinutes: Int): GameState {
      var s = SimulationEngine.createNewGame()
      val prog = s.distributorInventory.first { it.durationHours == 1 }
      s = SimulationEngine.purchaseProgramme(s, prog.id).state
      val ad = s.availableContracts.first { it.difficulty == ContractDifficulty.LOCAL && it.requiredDemographic == null }
      s = SimulationEngine.acceptContract(s, ad.id).state
      s = SimulationEngine.scheduleProgramme(s, DayOfWeek.MON, 19, prog.id).state
      s = SimulationEngine.scheduleProgramme(s, DayOfWeek.MON, 20, s.archive.first { it.id != prog.id }.id).state
      s = SimulationEngine.scheduleAd(s, DayOfWeek.MON, 19, ad.id).state
      s = SimulationEngine.scheduleAd(s, DayOfWeek.MON, 20, ad.id).state
      s = SimulationEngine.takeLoan(s, 5000).state

      val totalMinutes = 30 * 24 * 60 // 30 full days
      var elapsed = 0
      while (elapsed < totalMinutes) {
        val chunk = minOf(stepMinutes, totalMinutes - elapsed)
        s = SimulationEngine.advanceMinutes(s, chunk)
        elapsed += chunk
      }
      return s
    }

    val baseline1m = runWithMinuteStep(1)
    val step7m = runWithMinuteStep(7)
    val step15m = runWithMinuteStep(15)
    val step60m = runWithMinuteStep(60)

    for (variant in listOf(step7m, step15m, step60m)) {
      assertEquals(baseline1m.time.totalHoursElapsed, variant.time.totalHoursElapsed)
      assertEquals(baseline1m.cash, variant.cash)
      assertEquals(baseline1m.totalRevenueEarned, variant.totalRevenueEarned)
      assertEquals(baseline1m.totalExpensesPaid, variant.totalExpensesPaid)
      assertEquals(baseline1m.reputation, variant.reputation)
      assertEquals(baseline1m.completedContracts.size, variant.completedContracts.size)
      assertEquals(baseline1m.failedContracts.size, variant.failedContracts.size)
      assertEquals(baseline1m.ledger.size, variant.ledger.size)
      assertEquals(baseline1m.rivals.map { it.cash }, variant.rivals.map { it.cash })
      assertTrue(SimulationInvariantChecker.audit(variant).allPassed)
    }
  }

  @Test
  fun `broadcast rights consumption and multi-hour final run behave cleanly`() {
    var s = SimulationEngine.createNewGame()
    // Find or synthesize a 2-hour movie with remainingRights = 1
    val movie = s.distributorInventory.firstOrNull { it.durationHours == 2 }
      ?: s.archive.firstOrNull { it.durationHours == 2 }
      ?: error("Need 2-hour programme in catalog")
    if (s.archive.none { it.id == movie.id }) {
      s = SimulationEngine.purchaseProgramme(s, movie.id).state
    }
    val oneRightMovie = s.archive.first { it.id == movie.id }.copy(remainingRights = 1)
    s = s.copy(archive = s.archive.map { if (it.id == oneRightMovie.id) oneRightMovie else it })

    // Schedule 2-hour block on MON 19:00..20:00
    s = SimulationEngine.scheduleProgramme(s, DayOfWeek.MON, 19, oneRightMovie.id).state

    // Advance from 08:00 to 20:00 (just after first hour 19:00..20:00 finishes)
    s = SimulationEngine.advanceHours(s, 12)
    assertEquals(20, s.time.hour)
    // First hour finished: rights decremented to 0, MUST STILL BE PRESENT for hour 20:00..21:00!
    val snapHour19 = s.ratingsHistory.last()
    assertEquals(oneRightMovie.title, snapHour19.playerShowTitle)
    assertTrue("Multi-hour final run must remain scheduled for hour 2", s.archive.any { it.id == oneRightMovie.id })
    assertEquals(oneRightMovie.id, s.schedule.first { it.day == DayOfWeek.MON && it.hour == 20 }.programmeId)

    // Advance 1 more hour (20:00..21:00 finishes) -> hour 2 broadcasts movie, THEN expires from archive & schedule!
    s = SimulationEngine.advanceHours(s, 1)
    val snapHour20 = s.ratingsHistory.last()
    assertEquals(oneRightMovie.title, snapHour20.playerShowTitle)
    assertFalse("Expired final-run show must be evicted after completing final hour", s.archive.any { it.id == oneRightMovie.id })
    assertEquals(null, s.schedule.first { it.day == DayOfWeek.MON && it.hour == 20 }.programmeId)
    assertTrue(SimulationInvariantChecker.audit(s).allPassed)
  }

  @Test
  fun `repeated programmes lose audience appeal and genre streak reduces ratings`() {
    val s = SimulationEngine.createNewGame()
    val show = s.archive.first { it.durationHours == 1 }
    val freshViewers = AudienceEngine.predictPlayerViewers(
      programme = show.copy(repetitionFatigue = 0),
      day = DayOfWeek.TUE,
      hour = 20,
      playerReputation = s.reputation,
      playerCoveragePercent = s.infrastructure.coveragePercent,
      activeNews = s.newsStories,
      currentTotalHour = 24,
      rival1 = s.rivals[0],
      rival2 = s.rivals[1],
      playerConsecutiveSameGenreHours = 1,
    )
    val tiredViewers = AudienceEngine.predictPlayerViewers(
      programme = show.copy(repetitionFatigue = 72),
      day = DayOfWeek.TUE,
      hour = 20,
      playerReputation = s.reputation,
      playerCoveragePercent = s.infrastructure.coveragePercent,
      activeNews = s.newsStories,
      currentTotalHour = 24,
      rival1 = s.rivals[0],
      rival2 = s.rivals[1],
      playerConsecutiveSameGenreHours = 1,
    )
    val streakViewers = AudienceEngine.predictPlayerViewers(
      programme = show.copy(repetitionFatigue = 0),
      day = DayOfWeek.TUE,
      hour = 20,
      playerReputation = s.reputation,
      playerCoveragePercent = s.infrastructure.coveragePercent,
      activeNews = s.newsStories,
      currentTotalHour = 24,
      rival1 = s.rivals[0],
      rival2 = s.rivals[1],
      playerConsecutiveSameGenreHours = 4,
    )

    assertTrue("Fatigued repeat ($tiredViewers) must attract fewer viewers than fresh ($freshViewers)", tiredViewers < freshViewers)
    assertTrue("4-hour same-genre streak ($streakViewers) must draw fewer viewers than varied lineup ($freshViewers)", streakViewers < freshViewers)
  }

  @Test
  fun `struggling station can recover from low cash and low reputation`() {
    var s = SimulationEngine.createNewGame().copy(
      cash = 4000,
      openingCash = 4000,
      reputation = 20,
    )
    // Run 60 days using conservative/budget recovery choices
    val rng = Random(77)
    s = pickBestSchedule(s, s.time.day, BotArchetype.BUDGET_SPECIALIST, rng)
    for (day in 0 until 60) {
      for (h in 0 until 24) {
        val (next, _) = runDailyManagerAgent(s, BotArchetype.BUDGET_SPECIALIST, rng)
        s = SimulationEngine.advanceHours(next, 1)
      }
    }
    assertFalse("Struggling station playing smart Local contracts should not go bankrupt", s.gameOverBankrupt)
    assertTrue("Station should recover cash above starting crisis ($4,000 -> ${s.cash})", s.cash > 8000)
    assertTrue("Station reputation should recover above 20 (${s.reputation})", s.reputation > 24)
    assertTrue(SimulationInvariantChecker.audit(s).allPassed)
  }

  @Test
  fun `programme purchases persist cleanly across days and revenue reaches cash`() {
    var s = SimulationEngine.createNewGame()
    val startCash = s.cash
    val tape = s.distributorInventory.first { it.purchasePrice <= 4000 }
    s = SimulationEngine.purchaseProgramme(s, tape.id).state
    assertEquals(startCash - tape.purchasePrice, s.cash)
    assertTrue(s.archive.any { it.id == tape.id })

    // Advance 5 days without scheduling this tape -> must still be in archive with original rights
    s = SimulationEngine.advanceHours(s, 5 * 24)
    val persisted = s.archive.find { it.id == tape.id }
    assertTrue("Purchased tape must remain in archive across multi-day rotations", persisted != null)
    assertEquals(tape.remainingRights, persisted!!.remainingRights)
    assertTrue(SimulationInvariantChecker.audit(s).allPassed)
  }
}
