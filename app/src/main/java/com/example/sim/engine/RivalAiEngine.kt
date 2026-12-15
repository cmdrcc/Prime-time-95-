package com.example.sim.engine

import com.example.sim.data.AdContractCatalog
import com.example.sim.data.ProgrammeCatalog
import com.example.sim.model.AdContract
import com.example.sim.model.ContractDifficulty
import com.example.sim.model.ContractStatus
import com.example.sim.model.DayOfWeek
import com.example.sim.model.Programme
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RivalPersonality
import com.example.sim.model.RivalStation
import com.example.sim.model.ScheduleSlot

object RivalAiEngine {

  fun createInitialRivals(): List<RivalStation> {
    val allProgs = ProgrammeCatalog.allProgrammes
    val allAds = AdContractCatalog.allContracts

    // Rival 1: Channel 4 MaxxTV (Aggressive Tabloid / Action / Sports / Youth)
    val r1Genres = setOf(ProgrammeGenre.MOVIE, ProgrammeGenre.SPORTS, ProgrammeGenre.CARTOON, ProgrammeGenre.SITCOM, ProgrammeGenre.FILLER)
    val r1Pool = allProgs.filter { it.genre in r1Genres && it.purchasePrice <= 7500 }.take(14).map {
      it.copy(id = "r1_${it.id}")
    }
    val r1Ads = allAds.filter { it.difficulty == ContractDifficulty.LOCAL || it.difficulty == ContractDifficulty.REGIONAL }
      .take(2)
      .map { it.copy(id = "r1_${it.id}", status = ContractStatus.ACTIVE, acceptedAtTotalHours = 0, deadlineTotalHours = it.durationHoursLimit) }
    val r1Schedule = buildAlgorithmicSchedule(r1Pool, r1Ads, RivalPersonality.TABLOID_AGGRESSIVE)

    // Rival 2: Channel 9 Crown Heritage (Prestige / Documentary / News / Classic Drama)
    val r2Genres = setOf(ProgrammeGenre.DOCUMENTARY, ProgrammeGenre.SERIES, ProgrammeGenre.GAME_SHOW, ProgrammeGenre.SITCOM, ProgrammeGenre.FILLER)
    val r2Pool = allProgs.filter { it.genre in r2Genres && it.purchasePrice <= 7500 }.drop(2).take(14).map {
      it.copy(id = "r2_${it.id}")
    }
    val r2Ads = allAds.filter { it.difficulty == ContractDifficulty.LOCAL || it.difficulty == ContractDifficulty.REGIONAL }
      .drop(3).take(2)
      .map { it.copy(id = "r2_${it.id}", status = ContractStatus.ACTIVE, acceptedAtTotalHours = 0, deadlineTotalHours = it.durationHoursLimit) }
    val r2Schedule = buildAlgorithmicSchedule(r2Pool, r2Ads, RivalPersonality.PRESTIGE_CONSERVATIVE)

    return listOf(
      RivalStation(
        id = "rival_1",
        name = "MaxxTV Ch. 4",
        channelNumber = 4,
        personality = RivalPersonality.TABLOID_AGGRESSIVE,
        cash = 58000,
        reputation = 48,
        coveragePercent = 68,
        ownedProgrammes = r1Pool,
        activeContracts = r1Ads,
        schedule = r1Schedule,
        lastShowTitle = r1Pool.firstOrNull()?.title ?: "Morning Blitz",
        transmitterLevel = 1,
        outstandingLoan = 0,
        recentPrimeViewers = 55000,
        initialCashBaseline = 58000,
      ),
      RivalStation(
        id = "rival_2",
        name = "Crown Heritage Ch. 9",
        channelNumber = 9,
        personality = RivalPersonality.PRESTIGE_CONSERVATIVE,
        cash = 64000,
        reputation = 54,
        coveragePercent = 72,
        ownedProgrammes = r2Pool,
        activeContracts = r2Ads,
        schedule = r2Schedule,
        lastShowTitle = r2Pool.firstOrNull()?.title ?: "Morning Journal",
        transmitterLevel = 2,
        outstandingLoan = 0,
        recentPrimeViewers = 62000,
        initialCashBaseline = 64000,
      ),
    )
  }

  private fun buildAlgorithmicSchedule(
    pool: List<Programme>,
    ads: List<AdContract>,
    personality: RivalPersonality,
  ): List<ScheduleSlot> {
    val activePool = pool.filter { it.remainingRights > 0 }
    val slots = mutableListOf<ScheduleSlot>()
    if (activePool.isEmpty()) {
      for (day in DayOfWeek.entries) {
        for (hour in 0..23) slots += ScheduleSlot(day, hour)
      }
      return slots
    }

    val cartoons = activePool.filter { it.genre == ProgrammeGenre.CARTOON }.sortedBy { it.repetitionFatigue }
    val primeShows = activePool.filter {
      when (personality) {
        RivalPersonality.TABLOID_AGGRESSIVE -> it.genre in setOf(ProgrammeGenre.MOVIE, ProgrammeGenre.SPORTS, ProgrammeGenre.SITCOM)
        RivalPersonality.PRESTIGE_CONSERVATIVE -> it.genre in setOf(ProgrammeGenre.SERIES, ProgrammeGenre.DOCUMENTARY, ProgrammeGenre.GAME_SHOW, ProgrammeGenre.SITCOM)
      }
    }.ifEmpty { activePool }.sortedByDescending { (it.quality + it.popularity) - it.repetitionFatigue / 2 }
    val filler = activePool.filter { it.genre == ProgrammeGenre.FILLER || it.purchasePrice <= 2000 }.ifEmpty { activePool }

    val daytimePool = activePool.filter { it.purchasePrice <= 4500 || it.remainingRights >= 5 }.ifEmpty { activePool }

    for (day in DayOfWeek.entries) {
      var h = 0
      while (h < 24) {
        val pick = when {
          h in 0..5 -> filler[(day.index + h) % filler.size]
          h in 6..10 && cartoons.isNotEmpty() -> cartoons[(day.index + h) % cartoons.size]
          h in 18..22 -> primeShows[(day.index + h) % minOf(primeShows.size, 5)]
          else -> daytimePool[(day.index * 5 + h) % daytimePool.size]
        }
        val span = pick.durationHours.coerceAtMost(24 - h).coerceAtLeast(1)
        for (offset in 0 until span) {
          val slotHour = h + offset
          val adId = if (ads.isNotEmpty() && slotHour in 19..21) {
            val matching = ads
              .filter { c -> c.requiredDemographic == null || (pick.demographicAppeal[c.requiredDemographic] ?: 0) >= 58 }
              .sortedBy { it.deadlineTotalHours }
              .ifEmpty { ads.sortedBy { it.deadlineTotalHours } }
            matching[(slotHour - 19) % matching.size].id
          } else if (ads.isNotEmpty() && slotHour in 16..18) {
            ads.firstOrNull {
              it.minViewers <= 24000 &&
                (it.requiredDemographic == null || (pick.demographicAppeal[it.requiredDemographic] ?: 0) >= 55)
            }?.id
          } else null
          slots += ScheduleSlot(
            day = day,
            hour = slotHour,
            programmeId = pick.id,
            programmeBlockStartHour = h,
            adContractId = adId,
          )
        }
        h += span
      }
    }
    return slots
  }

  fun programmeAt(rival: RivalStation, day: DayOfWeek, hour: Int): Programme? {
    if (rival.isBankrupt) return null
    val slot = rival.schedule.find { it.day == day && it.hour == hour } ?: return null
    val pid = slot.programmeId ?: return null
    return rival.ownedProgrammes.find { it.id == pid }
  }

  /**
   * Advances rival station finances, rights, ad contracts, and daily buying decisions using
   * the same economic rules as the player. Rivals NEVER generate money from nothing.
   */
  fun tickHour(
    rival: RivalStation,
    day: DayOfWeek,
    hour: Int,
    totalHoursElapsed: Int,
    measuredViewers: Int,
    measuredDemoBreakdown: Map<com.example.sim.model.DemographicGroup, Int> = emptyMap(),
  ): RivalStation {
    if (rival.isBankrupt) {
      return rival.copy(lastHourViewers = 0, lastShowTitle = "Off-Air (Bankrupt)")
    }

    val nextTotalHour = totalHoursElapsed + 1
    val nextHour = (hour + 1) % 24
    val rolledDay = nextHour == 0
    val nextDay = if (rolledDay) day.next() else day

    val slot = rival.schedule.find { it.day == day && it.hour == hour }
    val airedProg = slot?.programmeId?.let { pid -> rival.ownedProgrammes.find { it.id == pid } }
    val isBlockStart = slot?.programmeBlockStartHour == null || slot.programmeBlockStartHour == hour
    val nextSlot = rival.schedule.find { it.day == nextDay && it.hour == nextHour }
    val blockStart = slot?.programmeBlockStartHour ?: hour
    val nextHourContinuesSameBlock = airedProg != null &&
      nextSlot?.programmeId == airedProg.id &&
      nextSlot.programmeBlockStartHour == blockStart &&
      nextSlot.programmeBlockStartHour != nextHour

    var cash = rival.cash
    var revenueEarned = rival.totalRevenueEarned
    var loanDraws = rival.totalLoanDraws
    var expensesPaid = rival.totalExpensesPaid
    var outstandingLoan = rival.outstandingLoan
    var txLevel = rival.transmitterLevel
    var coverage = rival.coveragePercent
    var reputation = rival.reputation

    // Hourly broadcast power cost (matches player infrastructure formula)
    val powerCost = com.example.sim.model.StationInfrastructure.hourlyPowerCostForLevel(txLevel)
    cash -= powerCost
    expensesPaid += powerCost

    if (rolledDay) {
      val salary = 1150 + (txLevel - 1) * 180
      cash -= salary
      expensesPaid += salary

      if (outstandingLoan > 0) {
        val interest = kotlin.math.round(outstandingLoan * 0.005).toInt().coerceAtLeast(50)
        cash -= interest
        expensesPaid += interest
      }
    }

    // Update prime-time rolling audience tracker
    val updatedPrimeViewers = if (hour in 19..22 && measuredViewers > 0) {
      ((rival.recentPrimeViewers * 2 + measuredViewers) / 3).coerceAtLeast(15000)
    } else {
      rival.recentPrimeViewers
    }

    // Update programme rights & fatigue (defer eviction if multi-hour block still continuing next hour)
    val expiredIds = mutableSetOf<String>()
    val updatedProgs = rival.ownedProgrammes.mapNotNull { prog ->
      if (airedProg != null && prog.id == airedProg.id && isBlockStart) {
        val nextRights = (prog.remainingRights - 1).coerceAtLeast(0)
        if (nextRights == 0 && !nextHourContinuesSameBlock) {
          expiredIds += prog.id
          null
        } else {
          prog.copy(
            remainingRights = nextRights,
            repetitionFatigue = (prog.repetitionFatigue + 15).coerceAtMost(95),
            lastAiredHour = totalHoursElapsed,
          )
        }
      } else if (airedProg != null && prog.id == airedProg.id && !nextHourContinuesSameBlock && prog.remainingRights <= 0) {
        expiredIds += prog.id
        null
      } else if (rolledDay && (nextTotalHour - prog.lastAiredHour >= 12)) {
        prog.copy(repetitionFatigue = (prog.repetitionFatigue - 6).coerceAtLeast(0))
      } else {
        prog
      }
    }.toMutableList()

    // Evaluate ad spot using identical minViewers + demographic rules as player
    var completedCount = rival.completedContractsCount
    var failedCount = rival.failedContractsCount
    val updatedAds = mutableListOf<AdContract>()
    val finishedAdIds = mutableSetOf<String>()
    var adsChanged = false

    for (contract in rival.activeContracts) {
      var c = contract
      if (slot?.adContractId == c.id) {
        val demoOk = if (c.requiredDemographic != null && measuredDemoBreakdown.isNotEmpty()) {
          val demoViewers = measuredDemoBreakdown[c.requiredDemographic] ?: 0
          demoViewers >= kotlin.math.round(c.minViewers * 0.22).toInt()
        } else true
        if (measuredViewers >= c.minViewers && demoOk) {
          c = c.copy(completedBroadcasts = c.completedBroadcasts + 1)
        }
      }

      if (c.completedBroadcasts >= c.requiredBroadcasts) {
        cash += c.totalPayment
        revenueEarned += c.totalPayment
        reputation = (reputation + 2).coerceAtMost(100)
        completedCount += 1
        finishedAdIds += c.id
        adsChanged = true
      } else if (nextTotalHour >= c.deadlineTotalHours) {
        cash -= c.failurePenalty
        expensesPaid += c.failurePenalty
        reputation = (reputation - 3).coerceAtLeast(10)
        failedCount += 1
        finishedAdIds += c.id
        adsChanged = true
      } else {
        updatedAds += c
      }
    }

    // Clean expired programmes or finished contracts from current schedule immediately
    var updatedSchedule = rival.schedule.map { s ->
      var u = s
      if (u.programmeId in expiredIds && !(u.day == nextDay && u.hour == nextHour && nextHourContinuesSameBlock)) {
        u = u.copy(programmeId = null, programmeBlockStartHour = null)
      }
      if (u.adContractId in finishedAdIds) {
        u = u.copy(adContractId = null)
      }
      u
    }

    // Algorithmic banking, expansion, purchasing & re-contracting once a day at 09:00 AM
    if (hour == 9 && cash >= -25000) {
      // Repay loan when cash-rich
      if (outstandingLoan > 0 && cash > 30000) {
        val repay = kotlin.math.min(outstandingLoan, 10000)
        cash -= repay
        expensesPaid += repay
        outstandingLoan -= repay
      }
      // Emergency real bank loan (incurs debt + interest, never free cash! Matches player $60k ceiling)
      if (cash < 12000 && outstandingLoan <= 60000) {
        val borrow = 10000
        cash += borrow
        loanDraws += borrow
        outstandingLoan += borrow
      }
      // Upgrade transmitter when financially proven & flush (pays exact player price)
      if (txLevel < 5 && outstandingLoan == 0 && completedCount >= txLevel * 6 && cash > txLevel * 9000 + 44000) {
        val upgradeCost = txLevel * 9000
        cash -= upgradeCost
        expensesPaid += upgradeCost
        txLevel += 1
        coverage = com.example.sim.model.StationInfrastructure.coverageForLevel(txLevel).coerceAtLeast(coverage)
        reputation = (reputation + 3).coerceAtMost(100)
      }

      var lineupChanged = expiredIds.isNotEmpty()
      var rBuys = 0
      while (updatedProgs.count { it.remainingRights > 0 } < 14 && cash >= 700 && rBuys < 5) {
        val activeSchedulable = updatedProgs.count { it.remainingRights > 0 }
        val urgentEmptyVault = activeSchedulable < 9
        val primeReadyCount = updatedProgs.count { it.remainingRights > 0 && it.quality >= 72 }
        val needCheapBulk = urgentEmptyVault || rBuys >= 1 || cash < 36000 || primeReadyCount >= 6
        val maxSpend = when {
          urgentEmptyVault -> minOf(4800, cash - 400)
          needCheapBulk -> minOf(3500, maxOf(2200, (cash * 0.22).toInt()))
          else -> minOf(7400, (cash * 0.22).toInt())
        }.coerceAtLeast(0)

        var candidate = ProgrammeCatalog.allProgrammes
          .filter { p ->
            p.purchasePrice <= maxSpend &&
              updatedProgs.none { it.title == p.title } &&
              (needCheapBulk || when (rival.personality) {
                RivalPersonality.TABLOID_AGGRESSIVE -> p.genre in setOf(ProgrammeGenre.MOVIE, ProgrammeGenre.SPORTS, ProgrammeGenre.CARTOON, ProgrammeGenre.SITCOM)
                RivalPersonality.PRESTIGE_CONSERVATIVE -> p.genre in setOf(ProgrammeGenre.DOCUMENTARY, ProgrammeGenre.SERIES, ProgrammeGenre.GAME_SHOW, ProgrammeGenre.SITCOM)
              })
          }
          .maxByOrNull {
            if (needCheapBulk) (it.remainingRights * 16 + it.quality - it.purchasePrice / 140)
            else ((it.popularity + it.quality) - it.purchasePrice / 260)
          }

        // Fallback if affordable genre/cheap filter exhausted while vault critically low
        if (candidate == null && activeSchedulable < 10) {
          candidate = ProgrammeCatalog.allProgrammes
            .filter { p -> p.purchasePrice <= (cash - 300) && updatedProgs.none { it.title == p.title } }
            .minByOrNull { it.purchasePrice }
        }

        if (candidate != null) {
          cash -= candidate.purchasePrice
          expensesPaid += candidate.purchasePrice
          val prefix = if (rival.id == "rival_1") "r1_" else "r2_"
          updatedProgs += candidate.copy(id = "$prefix${candidate.id}_${nextTotalHour}_$rBuys")
          lineupChanged = true
          rBuys++
        } else {
          break
        }
      }

      val desiredAds = if (updatedPrimeViewers >= 65000 && cash >= 20000) 3 else 2
      if (updatedAds.size < desiredAds) {
        val maxTarget = when {
          cash < 15000 -> 24000
          reputation < 38 -> 26000
          rival.personality == RivalPersonality.TABLOID_AGGRESSIVE -> (updatedPrimeViewers * 0.65).toInt()
          else -> (updatedPrimeViewers * 0.62).toInt()
        }.coerceAtLeast(15000)
        val primeCapablePool = updatedProgs.filter { it.remainingRights > 0 }
        val nextContract = AdContractCatalog.allContracts
          .filter { c ->
            c.minViewers <= maxTarget &&
              updatedAds.none { it.clientName == c.clientName } &&
              (c.requiredDemographic == null || primeCapablePool.any { (it.demographicAppeal[c.requiredDemographic] ?: 0) >= 60 })
          }
          .maxByOrNull { it.totalPayment }
        if (nextContract != null) {
          val prefix = if (rival.id == "rival_1") "r1_" else "r2_"
          updatedAds += nextContract.copy(
            id = "${prefix}${nextContract.id}_$nextTotalHour",
            status = ContractStatus.ACTIVE,
            acceptedAtTotalHours = nextTotalHour,
            deadlineTotalHours = nextTotalHour + nextContract.durationHoursLimit,
          )
          adsChanged = true
        }
      }

      if (lineupChanged || adsChanged || updatedSchedule.any { it.programmeId != null && updatedProgs.none { p -> p.id == it.programmeId } }) {
        updatedSchedule = buildAlgorithmicSchedule(updatedProgs, updatedAds, rival.personality)
      }
    } else if (adsChanged || updatedSchedule.any { it.programmeId != null && updatedProgs.none { p -> p.id == it.programmeId && p.remainingRights > 0 } }) {
      updatedSchedule = buildAlgorithmicSchedule(updatedProgs, updatedAds, rival.personality)
    }

    val bankruptNow = cash < -25000

    return rival.copy(
      cash = cash,
      reputation = reputation,
      coveragePercent = coverage,
      ownedProgrammes = updatedProgs,
      activeContracts = updatedAds,
      schedule = updatedSchedule,
      lastHourViewers = measuredViewers,
      lastShowTitle = if (bankruptNow) "Off-Air (Bankrupt)" else (airedProg?.title ?: "Test Pattern"),
      completedContractsCount = completedCount,
      failedContractsCount = failedCount,
      transmitterLevel = txLevel,
      outstandingLoan = outstandingLoan,
      recentPrimeViewers = updatedPrimeViewers,
      totalRevenueEarned = revenueEarned,
      totalLoanDraws = loanDraws,
      totalExpensesPaid = expensesPaid,
      isBankrupt = bankruptNow,
    )
  }
}
