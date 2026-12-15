package com.example.sim.engine

import com.example.sim.model.DiagnosticSeverity
import com.example.sim.model.GameState

data class InvariantCheckResult(
  val name: String,
  val passed: Boolean,
  val detail: String,
  val severity: DiagnosticSeverity = if (passed) DiagnosticSeverity.INFO else DiagnosticSeverity.ERROR,
)

data class AuditReport(
  val checks: List<InvariantCheckResult>,
) {
  val allPassed: Boolean
    get() = checks.all { it.passed }

  val failures: List<InvariantCheckResult>
    get() = checks.filter { !it.passed }
}

object SimulationInvariantChecker {

  fun audit(state: GameState): AuditReport {
    val checks = mutableListOf<InvariantCheckResult>()

    // 1. Player Cash & Revenue Reconciliation
    val expectedCash = state.openingCash +
      state.totalRevenueEarned +
      state.totalLoansDrawn -
      state.totalExpensesPaid -
      state.totalLoansRepaid
    checks += InvariantCheckResult(
      name = "Cash & Revenue Accounting",
      passed = state.cash.toLong() == expectedCash,
      detail = "Cash=${state.cash}, Expected=$expectedCash (Open=${state.openingCash} + Rev=${state.totalRevenueEarned} + Loans=${state.totalLoansDrawn} - Exp=${state.totalExpensesPaid} - Repaid=${state.totalLoansRepaid})",
    )

    // 2. Schedule Grid Integrity (168 unique day*hour slots, valid archive & contract references)
    val uniqueKeys = state.schedule.map { it.day to it.hour }.toSet()
    val archiveIds = state.archive.map { it.id }.toSet()
    val activeContractIds = state.activeContracts.map { it.id }.toSet()
    val orphanProgs = state.schedule.count { it.programmeId != null && it.programmeId !in archiveIds }
    val orphanAds = state.schedule.count { it.adContractId != null && it.adContractId !in activeContractIds }
    checks += InvariantCheckResult(
      name = "Schedule Integrity",
      passed = state.schedule.size == 168 && uniqueKeys.size == 168 && orphanProgs == 0 && orphanAds == 0,
      detail = "Slots=${state.schedule.size}/168, UniqueKeys=${uniqueKeys.size}, OrphanShows=$orphanProgs, OrphanAds=$orphanAds",
    )

    // 3. Unique IDs across collections
    val dupLedger = state.ledger.size != state.ledger.map { it.id }.toSet().size
    val dupArchive = state.archive.size != archiveIds.size
    val dupAvailAds = state.availableContracts.size != state.availableContracts.map { it.id }.toSet().size
    val dupActiveAds = state.activeContracts.size != activeContractIds.size
    checks += InvariantCheckResult(
      name = "Collection ID Uniqueness",
      passed = !dupLedger && !dupArchive && !dupAvailAds && !dupActiveAds,
      detail = "DupLedger=$dupLedger, DupArchive=$dupArchive, DupAvailAds=$dupAvailAds, DupActiveAds=$dupActiveAds",
    )

    // 4. Rights & Archive Bounds
    val negativeRights = state.archive.count { it.remainingRights < 0 || it.repetitionFatigue !in 0..100 }
    checks += InvariantCheckResult(
      name = "Rights & Fatigue Bounds",
      passed = negativeRights == 0 && state.archive.size <= state.infrastructure.archiveCapacity,
      detail = "Archive=${state.archive.size}/${state.infrastructure.archiveCapacity}, InvalidRightsOrFatigue=$negativeRights",
    )

    // 5. Audience Consistency across ratingsHistory
    val badSnaps = state.ratingsHistory.count { snap ->
      val sumStations = snap.playerViewers + snap.rival1Viewers + snap.rival2Viewers
      val demoSum = snap.demographicBreakdown.values.sum()
      snap.playerViewers < 0 ||
        snap.rival1Viewers < 0 ||
        snap.rival2Viewers < 0 ||
        snap.totalMarketActiveViewers > AudienceEngine.TOTAL_MARKET_POPULATION ||
        sumStations > snap.totalMarketActiveViewers ||
        (snap.demographicBreakdown.isNotEmpty() && demoSum != snap.playerViewers)
    }
    checks += InvariantCheckResult(
      name = "Audience Market Consistency",
      passed = badSnaps == 0,
      detail = "Checked ${state.ratingsHistory.size} snapshots, Anomalies=$badSnaps",
    )

    // 6. Rivals Economic Integrity (no money created from nothing)
    val badRivals = state.rivals.filter { r ->
      val expectedRivalCash = r.initialCashBaseline + r.totalRevenueEarned + r.totalLoanDraws - r.totalExpensesPaid
      r.cash != expectedRivalCash || r.ownedProgrammes.any { it.remainingRights < 0 }
    }
    checks += InvariantCheckResult(
      name = "Competitor Zero-Free-Money Audit",
      passed = badRivals.isEmpty(),
      detail = if (badRivals.isEmpty()) {
        state.rivals.joinToString(" | ") { "${it.name}: Cash=${it.cash} (Rev=${it.totalRevenueEarned}, Loans=${it.totalLoanDraws}, Exp=${it.totalExpensesPaid})" }
      } else {
        "Mismatch in: ${badRivals.joinToString { it.name }}"
      },
    )

    // 7. Time & Calendar Bounds
    val validTime = state.time.year >= 1995 &&
      state.time.week in 1..52 &&
      state.time.hour in 0..23 &&
      state.time.minute in 0..59
    checks += InvariantCheckResult(
      name = "Calendar & Clock Bounds",
      passed = validTime,
      detail = state.time.formattedClock(),
    )

    return AuditReport(checks)
  }
}
