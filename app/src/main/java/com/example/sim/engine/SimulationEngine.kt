package com.example.sim.engine

import com.example.sim.data.AdContractCatalog
import com.example.sim.data.NewsCatalog
import com.example.sim.data.ProgrammeCatalog
import com.example.sim.model.AdContract
import com.example.sim.model.AgeRating
import com.example.sim.model.ContractDifficulty
import com.example.sim.model.ContractStatus
import com.example.sim.model.DayOfWeek
import com.example.sim.model.DemographicGroup
import com.example.sim.model.DiagnosticLogEntry
import com.example.sim.model.DiagnosticSeverity
import com.example.sim.model.GameState
import com.example.sim.model.HourCalculationBreakdown
import com.example.sim.model.LedgerCategory
import com.example.sim.model.LedgerEntry
import com.example.sim.model.ProductionProject
import com.example.sim.model.Programme
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RoomId
import com.example.sim.model.ScheduleSlot
import com.example.sim.model.SimSpeed
import com.example.sim.model.StationMemo
import com.example.sim.model.TimeState
import kotlin.math.roundToInt

data class ActionOutcome(
  val state: GameState,
  val message: String,
  val isSuccess: Boolean = true,
  val earnedCashDelta: Int = 0,
)

object SimulationEngine {

  fun createNewGame(
    stationName: String = "KTVX-95 Independent",
    directorName: String = "Alex Vance",
  ): GameState {
    val starterArchive = ProgrammeCatalog.starterArchive()
    val starterTitles = starterArchive.map { it.title }.toSet()
    val initialDistributor = pickBalancedDistributorInventory(
      ownedTitles = starterTitles,
      dayOffset = 0,
    )

    val initialContracts = buildAvailableContractPool(
      existingAvailable = emptyList(),
      active = emptyList(),
      completed = emptyList(),
      totalHour = 0,
      reputation = 42,
      transmitterLevel = 1,
    )

    val emptySchedule = buildList {
      for (day in DayOfWeek.entries) {
        for (hour in 0..23) {
          add(ScheduleSlot(day = day, hour = hour))
        }
      }
    }

    val initialNews = NewsCatalog.seedStories.take(6).mapIndexed { idx, s ->
      s.copy(expiresAtTotalHour = 24 + idx * 6)
    }

    val openingLedger = listOf(
      LedgerEntry(
        id = "led_0_1",
        totalHour = 0,
        dayLabel = "MON 08:00 AM",
        category = LedgerCategory.LOAN,
        description = "Station Operating Grant (1995 Launch)",
        amount = 52000,
        balanceAfter = 52000,
      )
    )

    val openingMemos = listOf(
      StationMemo(
        id = "memo_1",
        totalHour = 0,
        title = "Welcome to KTVX-95, Director!",
        body = "We start Monday morning with $52,000 and 10 starter VHS tapes. Visit the Distributor (2F) to license more shows, sign Ad Contracts at the Ad Agency (3F), and fill your 7-day Broadcast Schedule (6F)!",
        isUrgent = true,
      ),
      StationMemo(
        id = "memo_2",
        totalHour = 0,
        title = "Watch Business Hours",
        body = "The Distributor & Ad Agency close at 8:00 PM, and the Bank closes at 6:00 PM. Plan your deals during business hours!",
        isUrgent = false,
      ),
    )

    return GameState(
      saveVersion = 2,
      stationName = stationName,
      directorName = directorName,
      time = TimeState(year = 1995, week = 1, day = DayOfWeek.MON, hour = 8, minute = 0, totalHoursElapsed = 0, speed = SimSpeed.NORMAL),
      cash = 52000,
      openingCash = 52000,
      nextLedgerSeq = 2L,
      reputation = 42,
      archive = starterArchive,
      distributorInventory = initialDistributor,
      availableContracts = initialContracts,
      schedule = emptySchedule,
      ledger = openingLedger,
      newsStories = initialNews,
      rivals = RivalAiEngine.createInitialRivals(),
      memos = openingMemos,
      characters = TowerNavigationEngine.initialCharacters(),
      elevatorFloor = 7f,
    )
  }

  private fun pickBalancedDistributorInventory(
    ownedTitles: Set<String>,
    dayOffset: Int,
  ): List<Programme> {
    val unowned = ProgrammeCatalog.allProgrammes.filter { it.title !in ownedTitles }
    if (unowned.size <= 24) return unowned

    val selected = mutableListOf<Programme>()
    val quotas = listOf(
      ProgrammeGenre.MOVIE to 4,
      ProgrammeGenre.SERIES to 3,
      ProgrammeGenre.SITCOM to 3,
      ProgrammeGenre.CARTOON to 3,
      ProgrammeGenre.DOCUMENTARY to 3,
      ProgrammeGenre.GAME_SHOW to 3,
      ProgrammeGenre.SPORTS to 2,
      ProgrammeGenre.FILLER to 3,
    )

    for ((genre, count) in quotas) {
      val bucket = unowned.filter { it.genre == genre }
      if (bucket.isNotEmpty()) {
        val start = (dayOffset * 2) % bucket.size
        for (i in 0 until count.coerceAtMost(bucket.size)) {
          val candidate = bucket[(start + i) % bucket.size]
          if (selected.none { it.id == candidate.id }) {
            selected += candidate
          }
        }
      }
    }

    // Fill up to 24 if some genre buckets ran low
    if (selected.size < 24) {
      val selectedIds = selected.map { it.id }.toSet()
      for (prog in unowned) {
        if (selected.size >= 24) break
        if (prog.id !in selectedIds) {
          selected += prog
        }
      }
    }
    return selected
  }

  private fun buildAvailableContractPool(
    existingAvailable: List<AdContract>,
    active: List<AdContract>,
    completed: List<AdContract>,
    totalHour: Int,
    reputation: Int,
    transmitterLevel: Int,
  ): List<AdContract> {
    val existingClients = (existingAvailable + active).map { it.clientName }.toMutableSet()
    val existingIds = (existingAvailable + active + completed).map { it.id }.toMutableSet()
    val kept = existingAvailable.filter { c ->
      when (c.difficulty) {
        ContractDifficulty.LOCAL -> true
        ContractDifficulty.REGIONAL -> true
        ContractDifficulty.NATIONAL -> reputation >= 52 && transmitterLevel >= 2
        ContractDifficulty.BLOCKBUSTER -> reputation >= 65 && transmitterLevel >= 3
      }
    }.toMutableList()

    var seq = 0
    fun pickFromTier(
      targetCount: Int,
      filterFn: (AdContract) -> Boolean,
    ) {
      val currentTierCount = kept.count(filterFn)
      val needed = (targetCount - currentTierCount).coerceAtLeast(0)
      if (needed == 0) return

      val candidates = AdContractCatalog.allContracts.filter(filterFn)
      if (candidates.isEmpty()) return

      val offset = (totalHour / 24) * 3
      var added = 0
      // First pass: prefer clients not currently available or active
      for (i in candidates.indices) {
        if (added >= needed) break
        val raw = candidates[(offset + i) % candidates.size]
        if (raw.clientName !in existingClients) {
          seq += 1
          val uniqueId = if (raw.id !in existingIds) raw.id else "${raw.id}_t${totalHour}_$seq"
          existingIds += uniqueId
          existingClients += raw.clientName
          kept += raw.copy(
            id = uniqueId,
            status = ContractStatus.AVAILABLE,
            completedBroadcasts = 0,
          )
          added++
        }
      }
      // Fallback pass if every client in tier was already touched
      for (i in candidates.indices) {
        if (added >= needed) break
        val raw = candidates[(offset + i) % candidates.size]
        if (kept.none { it.clientName == raw.clientName }) {
          seq += 1
          val uniqueId = "${raw.id}_t${totalHour}_f$seq"
          existingIds += uniqueId
          kept += raw.copy(
            id = uniqueId,
            status = ContractStatus.AVAILABLE,
            completedBroadcasts = 0,
          )
          added++
        }
      }
    }

    pickFromTier(5) { it.difficulty == ContractDifficulty.LOCAL }
    pickFromTier(5) { it.difficulty == ContractDifficulty.REGIONAL }
    if (reputation >= 52 && transmitterLevel >= 2) {
      pickFromTier(3) { it.difficulty == ContractDifficulty.NATIONAL }
    }
    if (reputation >= 65 && transmitterLevel >= 3) {
      pickFromTier(2) { it.difficulty == ContractDifficulty.BLOCKBUSTER }
    }

    return kept.sortedBy { it.minViewers }
  }

  private fun appendLedger(
    ledger: List<LedgerEntry>,
    seq: Long,
    totalHour: Int,
    dayLabel: String,
    category: LedgerCategory,
    description: String,
    amount: Int,
    newBalance: Int,
  ): Pair<List<LedgerEntry>, Long> {
    val entry = LedgerEntry(
      id = "led_${totalHour}_$seq",
      totalHour = totalHour,
      dayLabel = dayLabel,
      category = category,
      description = description,
      amount = amount,
      balanceAfter = newBalance,
    )
    return (listOf(entry) + ledger).take(250) to (seq + 1L)
  }

  private fun appendDiagLog(
    logs: List<DiagnosticLogEntry>,
    totalHour: Int,
    dayLabel: String,
    severity: DiagnosticSeverity,
    category: String,
    message: String,
  ): List<DiagnosticLogEntry> {
    val baseId = "diag_${totalHour}_${category}_${message.hashCode()}"
    val uniqueId = if (logs.any { it.id == baseId }) {
      "${baseId}_${logs.count { it.id.startsWith(baseId) }}"
    } else {
      baseId
    }
    val entry = DiagnosticLogEntry(
      id = uniqueId,
      totalHour = totalHour,
      dayLabel = dayLabel,
      severity = severity,
      category = category,
      message = message,
    )
    return (listOf(entry) + logs).take(150)
  }

  fun setSpeed(state: GameState, speed: SimSpeed): GameState {
    return state.copy(time = state.time.copy(speed = speed))
  }

  fun advanceMinutes(state: GameState, deltaMinutes: Int): GameState {
    if (deltaMinutes <= 0 || state.gameOverBankrupt) return state
    var current = state
    var remaining = deltaMinutes
    while (remaining > 0 && !current.gameOverBankrupt) {
      val minutesToHour = 60 - current.time.minute
      if (remaining >= minutesToHour) {
        remaining -= minutesToHour
        current = advanceOneHourBoundary(current)
      } else {
        current = current.copy(
          time = current.time.copy(minute = current.time.minute + remaining)
        )
        remaining = 0
      }
    }
    return current
  }

  fun advanceHours(state: GameState, hours: Int): GameState {
    var current = state
    repeat(hours.coerceAtLeast(0)) {
      if (current.gameOverBankrupt) return@repeat
      current = advanceMinutes(current, 60)
    }
    return current
  }

  fun computeConsecutiveSameGenreHours(state: GameState, day: DayOfWeek, hour: Int): Int {
    val currentSlot = state.schedule.find { it.day == day && it.hour == hour } ?: return 0
    val currentProg = currentSlot.programmeId?.let { pid -> state.archive.find { it.id == pid } } ?: return 0
    val currentBlockStart = currentSlot.programmeBlockStartHour ?: hour

    // Count distinct show blocks of the same genre consecutively ending at (day, hour)
    var blocks = 1
    var prevSeenBlock = currentSlot.programmeId to currentBlockStart
    var h = hour - 1
    while (h >= 0) {
      val prevSlot = state.schedule.find { it.day == day && it.hour == h } ?: break
      val pid = prevSlot.programmeId ?: break
      val prevProg = state.archive.find { it.id == pid } ?: break
      if (prevProg.genre != currentProg.genre) break
      val blockKey = pid to (prevSlot.programmeBlockStartHour ?: h)
      if (blockKey != prevSeenBlock) {
        blocks++
        prevSeenBlock = blockKey
      }
      h--
    }
    return blocks
  }

  fun predictSlotViewers(state: GameState, day: DayOfWeek, hour: Int): Int {
    val slot = state.schedule.find { it.day == day && it.hour == hour }
    val prog = slot?.programmeId?.let { pid -> state.archive.find { it.id == pid } }
    val r1 = state.rivals.getOrNull(0)
    val r2 = state.rivals.getOrNull(1)
    val streak = computeConsecutiveSameGenreHours(state, day, hour)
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

  private fun advanceOneHourBoundary(state: GameState): GameState {
    val finishingDay = state.time.day
    val finishingHour = state.time.hour
    val finishingTotalHour = state.time.totalHoursElapsed
    val clockLabel = state.time.formattedClock().substringBefore(" · WK")

    val nextTotalHour = finishingTotalHour + 1
    val nextHour = (finishingHour + 1) % 24
    val rolledDay = nextHour == 0
    val nextDay = if (rolledDay) finishingDay.next() else finishingDay
    val rolledWeek = rolledDay && nextDay == DayOfWeek.MON
    val rawNextWeek = if (rolledWeek) state.time.week + 1 else state.time.week
    val nextWeek = if (rawNextWeek > 52) 1 else rawNextWeek
    val nextYear = if (rawNextWeek > 52) state.time.year + 1 else state.time.year

    // 1. Evaluate the broadcast that just aired in (finishingDay, finishingHour)
    val slot = state.schedule.find { it.day == finishingDay && it.hour == finishingHour }
    val airedProg = slot?.programmeId?.let { pid -> state.archive.find { it.id == pid } }
    val blockStart = slot?.programmeBlockStartHour ?: finishingHour
    val isBlockStart = slot?.programmeBlockStartHour == null || slot.programmeBlockStartHour == finishingHour

    val nextSlot = state.schedule.find { it.day == nextDay && it.hour == nextHour }
    val nextHourContinuesSameBlock = airedProg != null &&
      nextSlot?.programmeId == airedProg.id &&
      nextSlot.programmeBlockStartHour == blockStart &&
      nextSlot.programmeBlockStartHour != nextHour

    val consecutiveGenreBlocks = computeConsecutiveSameGenreHours(state, finishingDay, finishingHour)

    val r1 = state.rivals.getOrNull(0)
    val r2 = state.rivals.getOrNull(1)
    val r1Prog = r1?.let { RivalAiEngine.programmeAt(it, finishingDay, finishingHour) }
    val r2Prog = r2?.let { RivalAiEngine.programmeAt(it, finishingDay, finishingHour) }

    val predicted = AudienceEngine.predictPlayerViewers(
      programme = airedProg,
      day = finishingDay,
      hour = finishingHour,
      playerReputation = state.reputation,
      playerCoveragePercent = state.infrastructure.coveragePercent,
      activeNews = state.newsStories,
      currentTotalHour = finishingTotalHour,
      rival1 = r1,
      rival1Prog = r1Prog,
      rival2 = r2,
      rival2Prog = r2Prog,
      playerConsecutiveSameGenreHours = consecutiveGenreBlocks,
    )

    val ratings = if (r1 != null && r2 != null) {
      AudienceEngine.evaluateHourRatings(
        playerProgramme = airedProg,
        playerReputation = state.reputation,
        playerCoveragePercent = state.infrastructure.coveragePercent,
        rival1 = r1,
        rival1Programme = r1Prog,
        rival2 = r2,
        rival2Programme = r2Prog,
        day = finishingDay,
        hour = finishingHour,
        activeNews = state.newsStories,
        currentTotalHour = finishingTotalHour,
        playerConsecutiveSameGenreHours = consecutiveGenreBlocks,
      )
    } else {
      AudienceEngine.ThreeWayRatingsResult(predicted, 0, 0, 200000, emptyMap())
    }

    var nextCash = state.cash
    var nextRep = state.reputation
    var nextLedger = state.ledger
    var nextSeq = state.nextLedgerSeq
    var nextRevenueEarned = state.totalRevenueEarned
    var nextExpensesPaid = state.totalExpensesPaid
    var nextDiagLogs = state.diagnosticLogs
    val summaryParts = mutableListOf<String>()

    // Broadcast power expense (scales with transmitter level)
    val powerCost = state.infrastructure.effectiveHourlyPowerCost
    nextCash -= powerCost
    nextExpensesPaid += powerCost
    appendLedger(
      nextLedger,
      nextSeq,
      finishingTotalHour,
      clockLabel,
      LedgerCategory.BROADCAST_EXPENSE,
      "Transmitter power (${finishingDay.shortLabel} ${state.time.formattedHour(finishingHour)})",
      -powerCost,
      nextCash,
    ).let { (l, s) -> nextLedger = l; nextSeq = s }

    // Update archive rights & repetition fatigue (defer eviction if multi-hour block continues in next hour)
    val expiredIds = mutableSetOf<String>()
    val freshnessBefore = airedProg?.freshness ?: 100
    var freshnessAfter = freshnessBefore
    val updatedArchive = state.archive.mapNotNull { prog ->
      if (airedProg != null && prog.id == airedProg.id && isBlockStart) {
        val nextRights = (prog.remainingRights - 1).coerceAtLeast(0)
        val nextFatigue = (prog.repetitionFatigue + 18).coerceAtMost(96)
        freshnessAfter = (100 - nextFatigue).coerceIn(0, 100)
        if (nextRights == 0 && !nextHourContinuesSameBlock) {
          expiredIds += prog.id
          null
        } else {
          prog.copy(
            remainingRights = nextRights,
            repetitionFatigue = nextFatigue,
            lastAiredHour = finishingTotalHour,
          )
        }
      } else if (airedProg != null && prog.id == airedProg.id && !nextHourContinuesSameBlock && prog.remainingRights <= 0) {
        expiredIds += prog.id
        null
      } else {
        prog
      }
    }

    // Evaluate scheduled ad contract for this hour
    val scheduledContract = slot?.adContractId?.let { cid -> state.activeContracts.find { it.id == cid } }
    var adMet = false
    var adRevenueThisHour = 0
    var adPenaltyThisHour = 0
    val nextActiveContracts = mutableListOf<AdContract>()
    val newlyCompleted = mutableListOf<AdContract>()
    val newlyFailed = mutableListOf<AdContract>()

    for (contract in state.activeContracts) {
      var updated = contract
      if (scheduledContract != null && contract.id == scheduledContract.id) {
        val demoOk = contract.requiredDemographic?.let { reqDemo ->
          val demoViewers = ratings.demographicBreakdown[reqDemo] ?: 0
          demoViewers >= (contract.minViewers * 0.22).roundToInt()
        } ?: true

        if (ratings.playerViewers >= contract.minViewers && demoOk) {
          adMet = true
          updated = contract.copy(completedBroadcasts = contract.completedBroadcasts + 1)
          summaryParts += "${contract.clientName} spot counted (${updated.completedBroadcasts}/${updated.requiredBroadcasts})"
        } else {
          summaryParts += "${contract.clientName} spot missed target (${ratings.playerViewers}/${contract.minViewers})"
          nextDiagLogs = appendDiagLog(
            nextDiagLogs, finishingTotalHour, clockLabel, DiagnosticSeverity.WARN, "AD_CONTRACT",
            "${contract.clientName} spot missed target (${ratings.playerViewers} vs ${contract.minViewers} min${if (!demoOk) ", demo unmet" else ""})"
          )
        }
      }

      if (updated.completedBroadcasts >= updated.requiredBroadcasts) {
        val completed = updated.copy(status = ContractStatus.COMPLETED)
        newlyCompleted += completed
        nextCash += completed.totalPayment
        nextRevenueEarned += completed.totalPayment
        adRevenueThisHour += completed.totalPayment
        nextRep = (nextRep + 3).coerceAtMost(100)
        appendLedger(
          nextLedger,
          nextSeq,
          finishingTotalHour,
          clockLabel,
          LedgerCategory.AD_REVENUE,
          "Ad Contract Completed: ${completed.clientName}",
          completed.totalPayment,
          nextCash,
        ).let { (l, s) -> nextLedger = l; nextSeq = s }
        summaryParts += "PAID +$${completed.totalPayment} (${completed.clientName})!"
      } else if (nextTotalHour >= updated.deadlineTotalHours) {
        val failed = updated.copy(status = ContractStatus.FAILED)
        newlyFailed += failed
        nextCash -= failed.failurePenalty
        nextExpensesPaid += failed.failurePenalty
        adPenaltyThisHour += failed.failurePenalty
        nextRep = (nextRep - 4).coerceAtLeast(5)
        appendLedger(
          nextLedger,
          nextSeq,
          finishingTotalHour,
          clockLabel,
          LedgerCategory.CONTRACT_PENALTY,
          "Missed Ad Deadline: ${failed.clientName}",
          -failed.failurePenalty,
          nextCash,
        ).let { (l, s) -> nextLedger = l; nextSeq = s }
        nextDiagLogs = appendDiagLog(
          nextDiagLogs, finishingTotalHour, clockLabel, DiagnosticSeverity.WARN, "CONTRACT_PENALTY",
          "Failed ${failed.clientName} deadline: -$${failed.failurePenalty}"
        )
        summaryParts += "PENALTY -$${failed.failurePenalty} (${failed.clientName})"
      } else {
        nextActiveContracts += updated
      }
    }

    // Reputation nudges from programming quality, filler, and dead air
    if (airedProg == null && finishingHour in 18..22) {
      nextRep = (nextRep - 1).coerceAtLeast(5)
      nextDiagLogs = appendDiagLog(
        nextDiagLogs, finishingTotalHour, clockLabel, DiagnosticSeverity.WARN, "DEAD_AIR",
        "Dead air in Prime Time (${finishingDay.shortLabel} ${state.time.formattedHour(finishingHour)}) hurt station reputation (-1)"
      )
    } else if (airedProg != null && airedProg.genre == ProgrammeGenre.FILLER && finishingHour in 19..21 && isBlockStart) {
      nextRep = (nextRep - 1).coerceAtLeast(5)
    } else if (airedProg != null && ratings.playerViewers > 75000 && airedProg.quality >= 75) {
      nextRep = (nextRep + 1).coerceAtMost(100)
    }

    // Snapshot for ratings graph & historical ratings
    val snapshot = AudienceEngine.buildSnapshot(
      totalHour = finishingTotalHour,
      day = finishingDay,
      hour = finishingHour,
      playerProgramme = airedProg,
      predictedViewers = predicted,
      requiredAdViewers = scheduledContract?.minViewers ?: 0,
      adContractClient = scheduledContract?.clientName,
      adMet = adMet,
      ratings = ratings,
    )

    // Clean expired programme IDs (keeping any active continuation block) or finished contract IDs
    val finishedContractIds = (newlyCompleted + newlyFailed).map { it.id }.toSet()
    val zeroRightIds = updatedArchive.filter { it.remainingRights <= 0 }.map { it.id }.toSet()
    val cleanedSchedule = state.schedule.map { s ->
      var updatedSlot = s
      val isProtectedNextContinuation = nextHourContinuesSameBlock &&
        s.day == nextDay && s.hour == nextHour && s.programmeId == airedProg.id
      if (!isProtectedNextContinuation && (updatedSlot.programmeId in expiredIds || updatedSlot.programmeId in zeroRightIds)) {
        updatedSlot = updatedSlot.copy(programmeId = null, programmeBlockStartHour = null)
      }
      if (updatedSlot.adContractId in finishedContractIds) {
        updatedSlot = updatedSlot.copy(adContractId = null)
      }
      updatedSlot
    }

    // Advance Productions
    val finalArchive = updatedArchive.toMutableList()
    val nextProductions = state.productions.map { proj ->
      if (proj.completed) proj
      else {
        val nextElapsed = proj.elapsedProductionHours + 1 + (state.infrastructure.studioLevel - 1) / 2
        if (nextElapsed >= proj.totalProductionHours) {
          val newShow = Programme(
            id = "orig_${proj.id}",
            title = proj.title,
            description = "Original ${state.stationName} production targeting ${proj.targetDemographic.label}.",
            genre = proj.genre,
            productionYear = 1995,
            quality = proj.targetQuality,
            popularity = (proj.targetQuality - 4 + state.reputation / 6).coerceIn(45, 96),
            durationHours = proj.durationHours,
            purchasePrice = proj.totalCost,
            demographicAppeal = DemographicGroup.entries.associateWith { d ->
              if (d == proj.targetDemographic) 94 else 52
            },
            remainingRights = 12,
            maxRights = 12,
            ageRating = AgeRating.PARENTAL_GUIDANCE,
            repetitionFatigue = 0,
            isOriginalProduction = true,
          )
          finalArchive += newShow
          summaryParts += "Studio wrapped '${proj.title}'!"
          proj.copy(elapsedProductionHours = proj.totalProductionHours, completed = true)
        } else {
          proj.copy(elapsedProductionHours = nextElapsed)
        }
      }
    }

    // Tick Rivals
    val nextRivals = listOfNotNull(
      r1?.let {
        RivalAiEngine.tickHour(
          it, finishingDay, finishingHour, finishingTotalHour,
          ratings.rival1Viewers, ratings.rival1DemoBreakdown,
        )
      },
      r2?.let {
        RivalAiEngine.tickHour(
          it, finishingDay, finishingHour, finishingTotalHour,
          ratings.rival2Viewers, ratings.rival2DemoBreakdown,
        )
      },
    )

    // Daily rollover at midnight: salaries, upkeep, interest, fatigue recovery, balanced distributor, contracts, news
    var nextDistributor = state.distributorInventory
    var nextNews = state.newsStories
    var nextAvailableContracts = state.availableContracts
    val nextMemos = state.memos.toMutableList()
    var salaryThisHour = 0
    var interestThisHour = 0
    var upkeepThisHour = 0

    if (rolledDay) {
      val repOverhead = (nextRep - 45).coerceAtLeast(0) * 18
      val salary = state.infrastructure.dailyStaffSalaries + (state.infrastructure.studioLevel - 1) * 400 + repOverhead
      salaryThisHour = salary
      nextCash -= salary
      nextExpensesPaid += salary
      appendLedger(
        nextLedger,
        nextSeq,
        finishingTotalHour,
        clockLabel,
        LedgerCategory.SALARIES,
        "Daily Station Payroll (${finishingDay.fullLabel})",
        -salary,
        nextCash,
      ).let { (l, s) -> nextLedger = l; nextSeq = s }

      val vaultUpkeep = (finalArchive.size - 16).coerceAtLeast(0) * 20
      if (vaultUpkeep > 0) {
        upkeepThisHour = vaultUpkeep
        nextCash -= vaultUpkeep
        nextExpensesPaid += vaultUpkeep
        appendLedger(
          nextLedger,
          nextSeq,
          finishingTotalHour,
          clockLabel,
          LedgerCategory.BROADCAST_EXPENSE,
          "Tape Vault Climate & Licensing Upkeep (${finalArchive.size} tapes)",
          -vaultUpkeep,
          nextCash,
        ).let { (l, s) -> nextLedger = l; nextSeq = s }
      }

      if (state.infrastructure.outstandingLoan > 0) {
        val interest = (state.infrastructure.outstandingLoan * 0.005).roundToInt().coerceAtLeast(50)
        interestThisHour = interest
        nextCash -= interest
        nextExpensesPaid += interest
        appendLedger(
          nextLedger,
          nextSeq,
          finishingTotalHour,
          clockLabel,
          LedgerCategory.LOAN,
          "Daily Bank Loan Interest (0.5%)",
          -interest,
          nextCash,
        ).let { (l, s) -> nextLedger = l; nextSeq = s }
      }

      // Decay fatigue on resting programmes
      for (i in finalArchive.indices) {
        val p = finalArchive[i]
        if (nextTotalHour - p.lastAiredHour >= 12) {
          finalArchive[i] = p.copy(repetitionFatigue = (p.repetitionFatigue - 8).coerceAtLeast(0))
        }
      }

      // Balanced multi-genre distributor catalog rotation
      val ownedTitles = finalArchive.map { it.title }.toSet()
      nextDistributor = pickBalancedDistributorInventory(
        ownedTitles = ownedTitles,
        dayOffset = nextTotalHour / 24,
      )

      // Replenish available contracts while preserving unaccepted offers & preventing duplicates
      nextAvailableContracts = buildAvailableContractPool(
        existingAvailable = nextAvailableContracts,
        active = nextActiveContracts,
        completed = state.completedContracts + newlyCompleted,
        totalHour = nextTotalHour,
        reputation = nextRep,
        transmitterLevel = state.infrastructure.transmitterLevel,
      )

      // Rotate news stories
      val newsOffset = (nextTotalHour / 24) * 3
      val freshNews = List(6) { idx ->
        val raw = NewsCatalog.seedStories[(newsOffset + idx) % NewsCatalog.seedStories.size]
        raw.copy(
          id = "${raw.id}_d${nextTotalHour / 24}",
          expiresAtTotalHour = nextTotalHour + 36,
        )
      }
      nextNews = (nextNews.filter { it.expiresAtTotalHour > nextTotalHour && it.purchased } + freshNews)
        .distinctBy { it.headline }
        .take(10)

      nextMemos.add(
        0,
        StationMemo(
          id = "memo_d_$nextTotalHour",
          totalHour = nextTotalHour,
          title = "${nextDay.fullLabel} Programming Brief",
          body = "Payroll settled (-$${salary}). New tapes arrived at the Distributor and fresh teletype stories hit the Newsroom.",
        )
      )
    }

    // Mark aired news stories
    if (airedProg != null && airedProg.isNewsBroadcast) {
      nextNews = nextNews.map { n ->
        if (airedProg.title.contains(n.headline.take(18))) n.copy(aired = true) else n
      }
    }

    val summary = buildString {
      append("${finishingDay.shortLabel} ${state.time.formattedHour(finishingHour)}: ")
      if (airedProg != null) {
        append("${airedProg.title} drew ${"%,d".format(ratings.playerViewers)} viewers. ")
      } else {
        append("Dead air drew ${"%,d".format(ratings.playerViewers)} viewers. ")
      }
      if (summaryParts.isNotEmpty()) append(summaryParts.joinToString(" · "))
    }

    val sharePct = if (ratings.totalActiveViewers > 0) {
      (ratings.playerViewers.toDouble() / ratings.totalActiveViewers.toDouble()) * 100.0
    } else 0.0

    val hourBreakdown = HourCalculationBreakdown(
      totalHour = finishingTotalHour,
      clockLabel = "${finishingDay.shortLabel} ${state.time.formattedHour(finishingHour)}",
      airedTitle = airedProg?.title ?: "Dead Air / Test Pattern",
      isDeadAir = airedProg == null,
      playerViewers = ratings.playerViewers,
      predictedViewers = predicted,
      rival1Viewers = ratings.rival1Viewers,
      rival2Viewers = ratings.rival2Viewers,
      totalActiveViewers = ratings.totalActiveViewers,
      marketSharePercent = sharePct,
      powerCost = powerCost,
      salaryCost = salaryThisHour,
      interestCost = interestThisHour,
      upkeepCost = upkeepThisHour,
      adRevenueEarned = adRevenueThisHour,
      adPenaltyIncurred = adPenaltyThisHour,
      netCashDelta = nextCash - state.cash,
      reputationDelta = nextRep - state.reputation,
      diversityPenaltyApplied = consecutiveGenreBlocks >= 3,
      consecutiveSameGenreHours = consecutiveGenreBlocks,
      freshnessBefore = freshnessBefore,
      freshnessAfter = freshnessAfter,
      demographicDetails = ratings.demographicDetails,
    )

    val candidateState = state.copy(
      time = state.time.copy(
        year = nextYear,
        week = nextWeek,
        day = nextDay,
        hour = nextHour,
        minute = 0,
        totalHoursElapsed = nextTotalHour,
      ),
      cash = nextCash,
      totalRevenueEarned = nextRevenueEarned,
      totalExpensesPaid = nextExpensesPaid,
      nextLedgerSeq = nextSeq,
      reputation = nextRep,
      archive = finalArchive,
      distributorInventory = nextDistributor,
      availableContracts = nextAvailableContracts,
      activeContracts = nextActiveContracts,
      completedContracts = state.completedContracts + newlyCompleted,
      failedContracts = state.failedContracts + newlyFailed,
      schedule = cleanedSchedule,
      ledger = nextLedger,
      newsStories = nextNews,
      productions = nextProductions,
      rivals = nextRivals,
      ratingsHistory = (state.ratingsHistory + snapshot).takeLast(168),
      memos = nextMemos.take(30),
      lastBroadcastSummary = summary,
      gameOverBankrupt = nextCash < -25000,
      lastHourDiagnostics = hourBreakdown,
      diagnosticLogs = nextDiagLogs,
    )

    val audit = SimulationInvariantChecker.audit(candidateState)
    if (!audit.allPassed) {
      var updatedLogs = candidateState.diagnosticLogs
      for (fail in audit.failures) {
        updatedLogs = appendDiagLog(
          updatedLogs,
          finishingTotalHour,
          clockLabel,
          DiagnosticSeverity.ERROR,
          "INVARIANT_${fail.name.uppercase().replace(' ', '_')}",
          fail.detail,
        )
      }
      return candidateState.copy(diagnosticLogs = updatedLogs)
    }

    return candidateState
  }

  fun purchaseProgramme(state: GameState, programmeId: String): ActionOutcome {
    if (!RoomId.DISTRIBUTOR.isOpenAt(state.time.hour)) {
      return ActionOutcome(state, "Distributor is closed (${RoomId.DISTRIBUTOR.hoursText()}).", isSuccess = false)
    }
    val prog = state.distributorInventory.find { it.id == programmeId }
      ?: return ActionOutcome(state, "Programme no longer in distributor catalog.", isSuccess = false)
    if (state.archive.any { it.id == prog.id || it.title == prog.title }) {
      return ActionOutcome(state, "You already own ${prog.title}.", isSuccess = false)
    }
    if (state.archive.size >= state.infrastructure.archiveCapacity) {
      return ActionOutcome(state, "Tape archive is full (${state.infrastructure.archiveCapacity} tapes).", isSuccess = false)
    }
    if (state.cash < prog.purchasePrice) {
      return ActionOutcome(state, "Insufficient cash! Need $${prog.purchasePrice}.", isSuccess = false)
    }

    val newCash = state.cash - prog.purchasePrice
    val clockLabel = state.time.formattedClock().substringBefore(" · WK")
    val (newLedger, nextSeq) = appendLedger(
      state.ledger,
      state.nextLedgerSeq,
      state.time.totalHoursElapsed,
      clockLabel,
      LedgerCategory.PROGRAMME_PURCHASE,
      "Licensed '${prog.title}' (${prog.remainingRights} runs)",
      -prog.purchasePrice,
      newCash,
    )
    return ActionOutcome(
      state = state.copy(
        cash = newCash,
        totalExpensesPaid = state.totalExpensesPaid + prog.purchasePrice,
        nextLedgerSeq = nextSeq,
        archive = state.archive + prog,
        distributorInventory = state.distributorInventory.filterNot { it.id == prog.id },
        ledger = newLedger,
      ),
      message = "Purchased '${prog.title}' for $${prog.purchasePrice}. Added to Tape Archive!",
      isSuccess = true,
      earnedCashDelta = -prog.purchasePrice,
    )
  }

  fun acceptContract(state: GameState, contractId: String): ActionOutcome {
    if (!RoomId.ADVERTISING_AGENCY.isOpenAt(state.time.hour)) {
      return ActionOutcome(state, "Advertising Agency is closed (${RoomId.ADVERTISING_AGENCY.hoursText()}).", isSuccess = false)
    }
    val contract = state.availableContracts.find { it.id == contractId }
      ?: return ActionOutcome(state, "Contract no longer available.", isSuccess = false)
    if (state.activeContracts.size >= 6) {
      return ActionOutcome(state, "Maximum 6 active ad contracts at once.", isSuccess = false)
    }
    if (contract.difficulty == ContractDifficulty.NATIONAL &&
      state.activeContracts.count { it.difficulty == ContractDifficulty.NATIONAL } >= 2
    ) {
      return ActionOutcome(state, "Advertiser exclusivity limits you to 2 active National campaigns.", isSuccess = false)
    }
    if (contract.difficulty == ContractDifficulty.BLOCKBUSTER &&
      state.activeContracts.any { it.difficulty == ContractDifficulty.BLOCKBUSTER }
    ) {
      return ActionOutcome(state, "Only 1 active Blockbuster sponsor campaign allowed at a time.", isSuccess = false)
    }

    val accepted = contract.copy(
      status = ContractStatus.ACTIVE,
      acceptedAtTotalHours = state.time.totalHoursElapsed,
      deadlineTotalHours = state.time.totalHoursElapsed + contract.durationHoursLimit,
    )
    val remaining = state.availableContracts.filterNot { it.id == contractId }
    val replenished = buildAvailableContractPool(
      existingAvailable = remaining,
      active = state.activeContracts + accepted,
      completed = state.completedContracts,
      totalHour = state.time.totalHoursElapsed,
      reputation = state.reputation,
      transmitterLevel = state.infrastructure.transmitterLevel,
    )

    return ActionOutcome(
      state = state.copy(
        availableContracts = replenished,
        activeContracts = state.activeContracts + accepted,
      ),
      message = "Signed ${accepted.clientName} (${accepted.requiredBroadcasts} spots, min ${"%,d".format(accepted.minViewers)} viewers, +$${accepted.totalPayment}).",
      isSuccess = true,
    )
  }

  fun scheduleProgramme(state: GameState, day: DayOfWeek, startHour: Int, programmeId: String): ActionOutcome {
    val prog = state.archive.find { it.id == programmeId }
      ?: return ActionOutcome(state, "Programme not found in archive.", isSuccess = false)
    if (prog.remainingRights <= 0) {
      return ActionOutcome(state, "${prog.title} has 0 broadcast rights remaining.", isSuccess = false)
    }
    val duration = prog.durationHours.coerceIn(1, 3)
    if (startHour !in 0..23 || startHour + duration > 24) {
      return ActionOutcome(state, "${prog.title} (${duration}h) would run past midnight! Pick an earlier hour.", isSuccess = false)
    }
    val targetHours = (startHour until startHour + duration).toSet()

    val overlappedBlockStarts = state.schedule
      .filter { it.day == day && it.hour in targetHours && it.programmeId != null }
      .mapNotNull { it.programmeBlockStartHour ?: it.hour }
      .toSet()

    val updated = state.schedule.map { slot ->
      if (slot.day != day) {
        slot
      } else if (slot.hour in targetHours) {
        slot.copy(programmeId = prog.id, programmeBlockStartHour = startHour)
      } else if (slot.programmeId != null && (slot.programmeBlockStartHour ?: slot.hour) in overlappedBlockStarts) {
        slot.copy(programmeId = null, programmeBlockStartHour = null)
      } else {
        slot
      }
    }
    return ActionOutcome(
      state = state.copy(schedule = updated),
      message = "Scheduled '${prog.title}' on ${day.shortLabel} at ${state.time.formattedHour(startHour)}.",
      isSuccess = true,
    )
  }

  fun clearSlotProgramme(state: GameState, day: DayOfWeek, hour: Int): GameState {
    val targetSlot = state.schedule.find { it.day == day && it.hour == hour } ?: return state
    if (targetSlot.programmeId == null) return state
    val blockStart = targetSlot.programmeBlockStartHour ?: hour
    val updated = state.schedule.map { slot ->
      if (slot.day == day && (slot.programmeBlockStartHour == blockStart || slot.hour == hour)) {
        slot.copy(programmeId = null, programmeBlockStartHour = null)
      } else slot
    }
    return state.copy(schedule = updated)
  }

  fun scheduleAd(state: GameState, day: DayOfWeek, hour: Int, contractId: String?): ActionOutcome {
    if (contractId != null && state.activeContracts.none { it.id == contractId }) {
      return ActionOutcome(state, "Contract is not active.", isSuccess = false)
    }
    val updated = state.schedule.map { slot ->
      if (slot.day == day && slot.hour == hour) slot.copy(adContractId = contractId) else slot
    }
    val msg = if (contractId == null) "Cleared ad slot." else "Scheduled ad spot on ${day.shortLabel} ${state.time.formattedHour(hour)}."
    return ActionOutcome(state.copy(schedule = updated), msg, isSuccess = true)
  }

  fun moveProgrammeSlot(state: GameState, fromDay: DayOfWeek, fromHour: Int, toDay: DayOfWeek, toHour: Int): ActionOutcome {
    val sourceSlot = state.schedule.find { it.day == fromDay && it.hour == fromHour }
      ?: return ActionOutcome(state, "Nothing to move.", isSuccess = false)
    val pid = sourceSlot.programmeId ?: return ActionOutcome(state, "Source slot is empty.", isSuccess = false)
    val cleared = clearSlotProgramme(state, fromDay, fromHour)
    val moved = scheduleProgramme(cleared, toDay, toHour, pid)
    return if (moved.isSuccess) moved else ActionOutcome(state, moved.message, isSuccess = false)
  }

  fun copyDaySchedule(state: GameState, fromDay: DayOfWeek, toDay: DayOfWeek): ActionOutcome {
    if (fromDay == toDay) return ActionOutcome(state, "Source and target day are identical.", isSuccess = false)
    val sourceSlots = state.schedule.filter { it.day == fromDay }.associateBy { it.hour }
    val validArchiveIds = state.archive.filter { it.remainingRights > 0 }.map { it.id }.toSet()
    val validAdIds = state.activeContracts.map { it.id }.toSet()
    val updated = state.schedule.map { slot ->
      if (slot.day == toDay) {
        val src = sourceSlots[slot.hour]
        if (src != null) {
          val pid = src.programmeId?.takeIf { it in validArchiveIds }
          slot.copy(
            programmeId = pid,
            programmeBlockStartHour = if (pid != null) src.programmeBlockStartHour else null,
            adContractId = src.adContractId?.takeIf { it in validAdIds },
          )
        } else slot
      } else slot
    }
    return ActionOutcome(
      state = state.copy(schedule = updated),
      message = "Copied ${fromDay.fullLabel} lineup to ${toDay.fullLabel}.",
      isSuccess = true,
    )
  }

  fun purchaseNewsStory(state: GameState, storyId: String): ActionOutcome {
    val story = state.newsStories.find { it.id == storyId }
      ?: return ActionOutcome(state, "Story expired from the wire.", isSuccess = false)
    if (story.purchased) return ActionOutcome(state, "Already licensed this story.", isSuccess = false)
    if (state.archive.size >= state.infrastructure.archiveCapacity) {
      return ActionOutcome(state, "Tape archive is full (${state.infrastructure.archiveCapacity} tapes).", isSuccess = false)
    }
    if (state.cash < story.acquisitionCost) {
      return ActionOutcome(state, "Insufficient cash ($${story.acquisitionCost} needed).", isSuccess = false)
    }

    val newCash = state.cash - story.acquisitionCost
    val newsProg = Programme(
      id = "newsprog_${story.id}",
      title = "Special Report: ${story.headline.take(28)}",
      description = story.summary,
      genre = ProgrammeGenre.NEWS,
      productionYear = 1995,
      quality = story.importance.coerceIn(60, 96),
      popularity = story.audienceInterest.coerceIn(65, 98),
      durationHours = 1,
      purchasePrice = story.acquisitionCost,
      demographicAppeal = DemographicGroup.entries.associateWith { d ->
        when {
          d == story.boostedDemographic -> 95
          d == DemographicGroup.WORKING_ADULTS || d == DemographicGroup.OLDER_ADULTS -> 84
          else -> 58
        }
      },
      remainingRights = 2,
      maxRights = 2,
      ageRating = AgeRating.ALL_AGES,
      isNewsBroadcast = true,
    )

    val updatedStories = state.newsStories.map {
      if (it.id == storyId) it.copy(purchased = true) else it
    }
    val clockLabel = state.time.formattedClock().substringBefore(" · WK")
    val (newLedger, nextSeq) = appendLedger(
      state.ledger,
      state.nextLedgerSeq,
      state.time.totalHoursElapsed,
      clockLabel,
      LedgerCategory.NEWS,
      "News Wire License: ${story.headline.take(32)}",
      -story.acquisitionCost,
      newCash,
    )

    return ActionOutcome(
      state = state.copy(
        cash = newCash,
        totalExpensesPaid = state.totalExpensesPaid + story.acquisitionCost,
        nextLedgerSeq = nextSeq,
        archive = state.archive + newsProg,
        newsStories = updatedStories,
        ledger = newLedger,
      ),
      message = "Purchased news story! '${newsProg.title}' is ready in your Schedule Archive.",
      isSuccess = true,
      earnedCashDelta = -story.acquisitionCost,
    )
  }

  fun commissionProduction(
    state: GameState,
    title: String,
    genre: ProgrammeGenre,
    budgetTier: Int, // 1..3
    targetDemographic: DemographicGroup,
    durationHours: Int,
  ): ActionOutcome {
    val cleanTitle = title.trim().ifEmpty { "KTVX Special ${state.productions.size + 1}" }
    val safeDuration = durationHours.coerceIn(1, 3)
    val cost = when (budgetTier) {
      1 -> 3500 * safeDuration
      2 -> 6800 * safeDuration
      else -> 11500 * safeDuration
    }
    if (state.archive.size >= state.infrastructure.archiveCapacity) {
      return ActionOutcome(state, "Tape archive is full (${state.infrastructure.archiveCapacity} tapes). Upgrade Studio Vault first.", isSuccess = false)
    }
    if (state.cash < cost) {
      return ActionOutcome(state, "Need $$cost to commission '$cleanTitle'.", isSuccess = false)
    }
    val prodHours = when (budgetTier) {
      1 -> 6
      2 -> 10
      else -> 16
    }
    val baseQuality = when (budgetTier) {
      1 -> 64
      2 -> 78
      else -> 90
    } + (state.infrastructure.studioLevel - 1) * 3

    val project = ProductionProject(
      id = "prod_${state.productions.size + 1}_${state.time.totalHoursElapsed}",
      title = cleanTitle,
      genre = genre,
      budgetTier = budgetTier,
      targetQuality = baseQuality.coerceIn(55, 98),
      targetDemographic = targetDemographic,
      durationHours = safeDuration,
      totalProductionHours = prodHours,
      totalCost = cost,
    )
    val newCash = state.cash - cost
    val clockLabel = state.time.formattedClock().substringBefore(" · WK")
    val (newLedger, nextSeq) = appendLedger(
      state.ledger,
      state.nextLedgerSeq,
      state.time.totalHoursElapsed,
      clockLabel,
      LedgerCategory.PRODUCTION,
      "Commissioned '$cleanTitle' (${genre.label})",
      -cost,
      newCash,
    )
    return ActionOutcome(
      state = state.copy(
        cash = newCash,
        totalExpensesPaid = state.totalExpensesPaid + cost,
        nextLedgerSeq = nextSeq,
        productions = listOf(project) + state.productions,
        ledger = newLedger,
      ),
      message = "Studio began filming '$cleanTitle' ($prodHours hrs to wrap).",
      isSuccess = true,
      earnedCashDelta = -cost,
    )
  }

  fun takeLoan(state: GameState, amount: Int): ActionOutcome {
    if (!RoomId.FINANCIAL_OFFICE.isOpenAt(state.time.hour)) {
      return ActionOutcome(state, "Metro Trust Bank is closed (${RoomId.FINANCIAL_OFFICE.hoursText()}).", isSuccess = false)
    }
    if (amount <= 0) return ActionOutcome(state, "Invalid loan amount.", isSuccess = false)
    if (state.infrastructure.outstandingLoan + amount > 60000) {
      return ActionOutcome(state, "Credit limit reached ($60,000 maximum).", isSuccess = false)
    }
    val newCash = state.cash + amount
    val newLoan = state.infrastructure.outstandingLoan + amount
    val clockLabel = state.time.formattedClock().substringBefore(" · WK")
    val (newLedger, nextSeq) = appendLedger(
      state.ledger,
      state.nextLedgerSeq,
      state.time.totalHoursElapsed,
      clockLabel,
      LedgerCategory.LOAN,
      "Bank Credit Draw",
      amount,
      newCash,
    )
    return ActionOutcome(
      state = state.copy(
        cash = newCash,
        totalLoansDrawn = state.totalLoansDrawn + amount,
        nextLedgerSeq = nextSeq,
        infrastructure = state.infrastructure.copy(outstandingLoan = newLoan),
        ledger = newLedger,
      ),
      message = "Borrowed $$amount from Metro Trust Bank (0.5% daily interest).",
      isSuccess = true,
      earnedCashDelta = amount,
    )
  }

  fun repayLoan(state: GameState, amount: Int): ActionOutcome {
    if (!RoomId.FINANCIAL_OFFICE.isOpenAt(state.time.hour)) {
      return ActionOutcome(state, "Metro Trust Bank is closed (${RoomId.FINANCIAL_OFFICE.hoursText()}).", isSuccess = false)
    }
    val pay = amount.coerceAtMost(state.infrastructure.outstandingLoan)
    if (pay <= 0) return ActionOutcome(state, "No outstanding bank debt.", isSuccess = false)
    if (state.cash < pay) return ActionOutcome(state, "Not enough cash to repay $$pay.", isSuccess = false)
    val newCash = state.cash - pay
    val newLoan = state.infrastructure.outstandingLoan - pay
    val clockLabel = state.time.formattedClock().substringBefore(" · WK")
    val (newLedger, nextSeq) = appendLedger(
      state.ledger,
      state.nextLedgerSeq,
      state.time.totalHoursElapsed,
      clockLabel,
      LedgerCategory.LOAN,
      "Bank Loan Repayment",
      -pay,
      newCash,
    )
    return ActionOutcome(
      state = state.copy(
        cash = newCash,
        totalLoansRepaid = state.totalLoansRepaid + pay,
        nextLedgerSeq = nextSeq,
        infrastructure = state.infrastructure.copy(outstandingLoan = newLoan),
        ledger = newLedger,
      ),
      message = "Repaid $$pay toward bank loan!",
      isSuccess = true,
      earnedCashDelta = -pay,
    )
  }

  fun upgradeTransmitter(state: GameState): ActionOutcome {
    val cur = state.infrastructure.transmitterLevel
    if (cur >= 5) return ActionOutcome(state, "Transmitter already at maximum 100% reach!", isSuccess = false)
    val cost = cur * 9000
    if (state.cash < cost) return ActionOutcome(state, "Need $$cost to upgrade transmitter.", isSuccess = false)
    val newCash = state.cash - cost
    val newInfra = state.infrastructure.copy(transmitterLevel = cur + 1)
    val newRep = (state.reputation + 4).coerceAtMost(100)
    val clockLabel = state.time.formattedClock().substringBefore(" · WK")
    val (newLedger, nextSeq) = appendLedger(
      state.ledger,
      state.nextLedgerSeq,
      state.time.totalHoursElapsed,
      clockLabel,
      LedgerCategory.UPGRADE,
      "Transmitter Upgrade Lv.${cur + 1} (${newInfra.coveragePercent}% coverage)",
      -cost,
      newCash,
    )
    val refreshedContracts = buildAvailableContractPool(
      existingAvailable = state.availableContracts,
      active = state.activeContracts,
      completed = state.completedContracts,
      totalHour = state.time.totalHoursElapsed,
      reputation = newRep,
      transmitterLevel = newInfra.transmitterLevel,
    )
    return ActionOutcome(
      state = state.copy(
        cash = newCash,
        totalExpensesPaid = state.totalExpensesPaid + cost,
        nextLedgerSeq = nextSeq,
        infrastructure = newInfra,
        ledger = newLedger,
        reputation = newRep,
        availableContracts = refreshedContracts,
      ),
      message = "Transmitter upgraded to Lv.${cur + 1}! Broadcast reach is now ${newInfra.coveragePercent}%.",
      isSuccess = true,
      earnedCashDelta = -cost,
    )
  }

  fun upgradeStudio(state: GameState): ActionOutcome {
    val cur = state.infrastructure.studioLevel
    if (cur >= 4) return ActionOutcome(state, "Production studio already at maximum level!", isSuccess = false)
    val cost = cur * 8500
    if (state.cash < cost) return ActionOutcome(state, "Need $$cost to upgrade soundstage.", isSuccess = false)
    val newCash = state.cash - cost
    val newInfra = state.infrastructure.copy(studioLevel = cur + 1, archiveCapacity = state.infrastructure.archiveCapacity + 15)
    val clockLabel = state.time.formattedClock().substringBefore(" · WK")
    val (newLedger, nextSeq) = appendLedger(
      state.ledger,
      state.nextLedgerSeq,
      state.time.totalHoursElapsed,
      clockLabel,
      LedgerCategory.UPGRADE,
      "Studio & Tape Vault Upgrade Lv.${cur + 1}",
      -cost,
      newCash,
    )
    return ActionOutcome(
      state = state.copy(
        cash = newCash,
        totalExpensesPaid = state.totalExpensesPaid + cost,
        nextLedgerSeq = nextSeq,
        infrastructure = newInfra,
        ledger = newLedger,
      ),
      message = "Studio upgraded to Lv.${cur + 1}! Original shows film faster & archive holds ${newInfra.archiveCapacity} tapes.",
      isSuccess = true,
      earnedCashDelta = -cost,
    )
  }
}
