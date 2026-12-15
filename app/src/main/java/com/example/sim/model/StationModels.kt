package com.example.sim.model

enum class LedgerCategory(val label: String) {
  AD_REVENUE("Ad Revenue"),
  PROGRAMME_PURCHASE("Programme Rights"),
  CONTRACT_PENALTY("Contract Penalties"),
  SALARIES("Staff Salaries"),
  PRODUCTION("Original Production"),
  BROADCAST_EXPENSE("Broadcast Power"),
  LOAN("Loans & Banking"),
  UPGRADE("Station Upgrades"),
  NEWS("News Wire"),
}

data class LedgerEntry(
  val id: String,
  val totalHour: Int,
  val dayLabel: String,
  val category: LedgerCategory,
  val description: String,
  val amount: Int, // positive = income, negative = expense
  val balanceAfter: Int,
)

data class NewsStory(
  val id: String,
  val headline: String,
  val summary: String,
  val category: String,
  val importance: Int, // 1..100
  val freshness: Int, // 1..100
  val audienceInterest: Int, // 1..100
  val acquisitionCost: Int,
  val boostedGenre: ProgrammeGenre? = null,
  val boostedDemographic: DemographicGroup? = null,
  val marketBoostPercent: Int = 0,
  val expiresAtTotalHour: Int = 0,
  val purchased: Boolean = false,
  val aired: Boolean = false,
)

data class ProductionProject(
  val id: String,
  val title: String,
  val genre: ProgrammeGenre,
  val budgetTier: Int, // 1=Shoestring, 2=Standard, 3=Prestige
  val targetQuality: Int,
  val targetDemographic: DemographicGroup,
  val durationHours: Int,
  val totalProductionHours: Int,
  val elapsedProductionHours: Int = 0,
  val totalCost: Int,
  val completed: Boolean = false,
)

enum class RivalPersonality(val label: String, val motto: String) {
  TABLOID_AGGRESSIVE("Tabloid & Youth", "Loud stunts, big action, chase the 18-34 crowd!"),
  PRESTIGE_CONSERVATIVE("Prestige & Family", "Steady ratings, quality drama, safe ad deals."),
}

data class RivalStation(
  val id: String,
  val name: String,
  val channelNumber: Int,
  val personality: RivalPersonality,
  val cash: Int,
  val reputation: Int, // 1..100
  val coveragePercent: Int, // 50..100
  val ownedProgrammes: List<Programme>,
  val activeContracts: List<AdContract>,
  val schedule: List<ScheduleSlot>, // 7 * 24 = 168 slots
  val lastHourViewers: Int = 0,
  val lastShowTitle: String = "Test Pattern",
  val completedContractsCount: Int = 0,
  val failedContractsCount: Int = 0,
  val transmitterLevel: Int = 1,
  val outstandingLoan: Int = 0,
  val recentPrimeViewers: Int = 45000,
  val initialCashBaseline: Int = cash,
  val totalRevenueEarned: Int = 0,
  val totalLoanDraws: Int = 0,
  val totalExpensesPaid: Int = 0,
  val isBankrupt: Boolean = false,
)

data class AudienceSnapshot(
  val totalHour: Int,
  val day: DayOfWeek,
  val hour: Int,
  val playerShowTitle: String,
  val playerViewers: Int,
  val predictedViewers: Int,
  val requiredAdViewers: Int,
  val adContractClient: String?,
  val adMet: Boolean,
  val rival1Viewers: Int,
  val rival2Viewers: Int,
  val totalMarketActiveViewers: Int,
  val demographicBreakdown: Map<DemographicGroup, Int>,
)

data class StationInfrastructure(
  val transmitterLevel: Int = 1, // 1..5 -> coverage 62%, 74%, 84%, 93%, 100%
  val studioLevel: Int = 1, // 1..4 -> production quality & speed bonus
  val archiveCapacity: Int = 40,
  val dailyStaffSalaries: Int = 1150,
  val hourlyBroadcastCost: Int = 72,
  val outstandingLoan: Int = 0,
) {
  val coveragePercent: Int
    get() = coverageForLevel(transmitterLevel)

  val effectiveHourlyPowerCost: Int
    get() = hourlyPowerCostForLevel(transmitterLevel, hourlyBroadcastCost)

  companion object {
    const val POWER_COST_PER_EXTRA_LEVEL = 30

    fun coverageForLevel(level: Int): Int = when (level) {
      1 -> 62
      2 -> 74
      3 -> 84
      4 -> 93
      else -> 100
    }

    fun hourlyPowerCostForLevel(level: Int, baseCost: Int = 72): Int =
      baseCost + (level.coerceAtLeast(1) - 1) * POWER_COST_PER_EXTRA_LEVEL
  }
}

enum class DiagnosticSeverity {
  INFO,
  WARN,
  ERROR,
}

data class DiagnosticLogEntry(
  val id: String,
  val totalHour: Int,
  val dayLabel: String,
  val severity: DiagnosticSeverity,
  val category: String,
  val message: String,
)

data class DemographicCalcDetail(
  val demographic: DemographicGroup,
  val activePool: Int,
  val playerScore: Double,
  val rival1Score: Double,
  val rival2Score: Double,
  val outsideFriction: Double,
  val playerViewers: Int,
)

data class HourCalculationBreakdown(
  val totalHour: Int,
  val clockLabel: String,
  val airedTitle: String,
  val isDeadAir: Boolean,
  val playerViewers: Int,
  val predictedViewers: Int,
  val rival1Viewers: Int,
  val rival2Viewers: Int,
  val totalActiveViewers: Int,
  val marketSharePercent: Double,
  val powerCost: Int,
  val salaryCost: Int,
  val interestCost: Int,
  val upkeepCost: Int,
  val adRevenueEarned: Int,
  val adPenaltyIncurred: Int,
  val netCashDelta: Int,
  val reputationDelta: Int,
  val diversityPenaltyApplied: Boolean,
  val consecutiveSameGenreHours: Int,
  val freshnessBefore: Int,
  val freshnessAfter: Int,
  val demographicDetails: List<DemographicCalcDetail> = emptyList(),
)
