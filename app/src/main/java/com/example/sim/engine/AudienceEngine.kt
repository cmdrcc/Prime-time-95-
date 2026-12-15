package com.example.sim.engine

import com.example.sim.model.AgeRating
import com.example.sim.model.AudienceSnapshot
import com.example.sim.model.DayOfWeek
import com.example.sim.model.DemographicGroup
import com.example.sim.model.NewsStory
import com.example.sim.model.Programme
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RivalStation
import kotlin.math.roundToInt

object AudienceEngine {

  const val TOTAL_MARKET_POPULATION = 1_000_000
  const val OUTSIDE_FRICTION = 42.0

  fun activePoolSize(demo: DemographicGroup, day: DayOfWeek, hour: Int): Int {
    return (TOTAL_MARKET_POPULATION * demo.populationShare * demographicActiveFraction(demo, day, hour))
      .roundToInt()
      .coerceAtLeast(100)
  }

  /**
   * Penalty multiplier when a station airs the exact same genre for 3+ distinct show blocks in a row.
   */
  fun diversityMultiplier(consecutiveSameGenreHours: Int): Double {
    return when {
      consecutiveSameGenreHours <= 2 -> 1.0
      consecutiveSameGenreHours == 3 -> 0.88
      consecutiveSameGenreHours == 4 -> 0.76
      else -> 0.64
    }
  }

  /**
   * Computes a station's raw attractiveness score for a specific demographic in a given hour.
   */
  fun scoreForDemographic(
    programme: Programme?,
    demo: DemographicGroup,
    day: DayOfWeek,
    hour: Int,
    reputation: Int,
    coveragePercent: Int,
    activeNews: List<NewsStory>,
    currentTotalHour: Int,
    consecutiveSameGenreHours: Int = 0,
  ): Double {
    if (programme == null) {
      // Test pattern / dead air attracts virtually nobody
      return 0.8 * (coveragePercent / 100.0)
    }
    val demoAppeal = (programme.demographicAppeal[demo] ?: 35) / 100.0
    val qualityFactor = 0.28 + (programme.quality / 100.0) * 1.02
    val popFactor = 0.35 + (programme.popularity / 100.0) * 0.90
    val freshnessFactor = 0.35 + (programme.freshness / 100.0) * 0.75
    val repFactor = 0.65 + (reputation / 100.0) * 0.55
    val coverageFactor = (coveragePercent.coerceIn(10, 100)) / 100.0
    val timeFit = genreTimeMultiplier(programme.genre, day, hour)
    val watershed = ageWatershedPenalty(programme.ageRating, hour)
    val diversity = diversityMultiplier(consecutiveSameGenreHours)

    var newsMult = 1.0
    for (story in activeNews) {
      if (story.expiresAtTotalHour >= currentTotalHour) {
        if (story.boostedGenre == null || story.boostedGenre == programme.genre) {
          newsMult += (story.marketBoostPercent / 100.0) * 0.5
        }
        if (story.boostedDemographic == demo) {
          newsMult += (story.marketBoostPercent / 100.0) * 0.4
        }
      }
    }
    if (programme.isNewsBroadcast) {
      newsMult += 0.25
    }

    val score = 100.0 * demoAppeal * qualityFactor * popFactor * freshnessFactor *
      repFactor * coverageFactor * timeFit * watershed * diversity * newsMult
    return score.coerceAtLeast(1.0)
  }

  data class ThreeWayRatingsResult(
    val playerViewers: Int,
    val rival1Viewers: Int,
    val rival2Viewers: Int,
    val totalActiveViewers: Int,
    val demographicBreakdown: Map<DemographicGroup, Int>,
    val rival1DemoBreakdown: Map<DemographicGroup, Int> = emptyMap(),
    val rival2DemoBreakdown: Map<DemographicGroup, Int> = emptyMap(),
    val demographicDetails: List<com.example.sim.model.DemographicCalcDetail> = emptyList(),
  )

  fun evaluateHourRatings(
    playerProgramme: Programme?,
    playerReputation: Int,
    playerCoveragePercent: Int,
    rival1: RivalStation,
    rival1Programme: Programme?,
    rival2: RivalStation,
    rival2Programme: Programme?,
    day: DayOfWeek,
    hour: Int,
    activeNews: List<NewsStory>,
    currentTotalHour: Int,
    playerConsecutiveSameGenreHours: Int = 0,
  ): ThreeWayRatingsResult {
    var playerSum = 0
    var r1Sum = 0
    var r2Sum = 0
    var activeTotal = 0
    val playerDemoMap = mutableMapOf<DemographicGroup, Int>()
    val r1DemoMap = mutableMapOf<DemographicGroup, Int>()
    val r2DemoMap = mutableMapOf<DemographicGroup, Int>()
    val details = mutableListOf<com.example.sim.model.DemographicCalcDetail>()

    for (demo in DemographicGroup.entries) {
      val poolSize = activePoolSize(demo, day, hour)
      activeTotal += poolSize

      val pScore = scoreForDemographic(
        playerProgramme, demo, day, hour, playerReputation, playerCoveragePercent,
        activeNews, currentTotalHour, playerConsecutiveSameGenreHours,
      )
      val r1Score = if (rival1.isBankrupt) 0.1 else scoreForDemographic(
        rival1Programme, demo, day, hour, rival1.reputation, rival1.coveragePercent, activeNews, currentTotalHour
      )
      val r2Score = if (rival2.isBankrupt) 0.1 else scoreForDemographic(
        rival2Programme, demo, day, hour, rival2.reputation, rival2.coveragePercent, activeNews, currentTotalHour
      )
      val denom = pScore + r1Score + r2Score + OUTSIDE_FRICTION

      val pViewers = ((poolSize * (pScore / denom))).roundToInt().coerceIn(0, poolSize)
      val r1Viewers = ((poolSize * (r1Score / denom))).roundToInt().coerceIn(0, poolSize - pViewers)
      val r2Viewers = ((poolSize * (r2Score / denom))).roundToInt().coerceIn(0, poolSize - pViewers - r1Viewers)

      playerDemoMap[demo] = pViewers
      r1DemoMap[demo] = r1Viewers
      r2DemoMap[demo] = r2Viewers
      playerSum += pViewers
      r1Sum += r1Viewers
      r2Sum += r2Viewers

      details += com.example.sim.model.DemographicCalcDetail(
        demographic = demo,
        activePool = poolSize,
        playerScore = pScore,
        rival1Score = r1Score,
        rival2Score = r2Score,
        outsideFriction = OUTSIDE_FRICTION,
        playerViewers = pViewers,
      )
    }

    return ThreeWayRatingsResult(
      playerViewers = playerSum,
      rival1Viewers = r1Sum,
      rival2Viewers = r2Sum,
      totalActiveViewers = activeTotal,
      demographicBreakdown = playerDemoMap,
      rival1DemoBreakdown = r1DemoMap,
      rival2DemoBreakdown = r2DemoMap,
      demographicDetails = details,
    )
  }

  /**
   * Predicts expected viewership for the player's scheduled programme at (day, hour)
   * using the exact same pool sizing and demographic scoring as [evaluateHourRatings].
   */
  fun predictPlayerViewers(
    programme: Programme?,
    day: DayOfWeek,
    hour: Int,
    playerReputation: Int,
    playerCoveragePercent: Int,
    activeNews: List<NewsStory>,
    currentTotalHour: Int,
    rival1: RivalStation? = null,
    rival1Prog: Programme? = null,
    rival2: RivalStation? = null,
    rival2Prog: Programme? = null,
    playerConsecutiveSameGenreHours: Int = 0,
  ): Int {
    if (programme == null) return 0
    var total = 0
    for (demo in DemographicGroup.entries) {
      val poolSize = activePoolSize(demo, day, hour)
      val pScore = scoreForDemographic(
        programme, demo, day, hour, playerReputation, playerCoveragePercent,
        activeNews, currentTotalHour, playerConsecutiveSameGenreHours,
      )
      val r1Score = when {
        rival1 == null -> 46.0
        rival1.isBankrupt -> 0.1
        else -> scoreForDemographic(rival1Prog, demo, day, hour, rival1.reputation, rival1.coveragePercent, activeNews, currentTotalHour)
      }
      val r2Score = when {
        rival2 == null -> 44.0
        rival2.isBankrupt -> 0.1
        else -> scoreForDemographic(rival2Prog, demo, day, hour, rival2.reputation, rival2.coveragePercent, activeNews, currentTotalHour)
      }
      val denom = pScore + r1Score + r2Score + OUTSIDE_FRICTION
      total += (poolSize * (pScore / denom)).roundToInt().coerceIn(0, poolSize)
    }
    return total
  }

  fun buildSnapshot(
    totalHour: Int,
    day: DayOfWeek,
    hour: Int,
    playerProgramme: Programme?,
    predictedViewers: Int,
    requiredAdViewers: Int,
    adContractClient: String?,
    adMet: Boolean,
    ratings: ThreeWayRatingsResult,
  ): AudienceSnapshot {
    return AudienceSnapshot(
      totalHour = totalHour,
      day = day,
      hour = hour,
      playerShowTitle = playerProgramme?.title ?: "Off-Air / Test Pattern",
      playerViewers = ratings.playerViewers,
      predictedViewers = predictedViewers,
      requiredAdViewers = requiredAdViewers,
      adContractClient = adContractClient,
      adMet = adMet,
      rival1Viewers = ratings.rival1Viewers,
      rival2Viewers = ratings.rival2Viewers,
      totalMarketActiveViewers = ratings.totalActiveViewers,
      demographicBreakdown = ratings.demographicBreakdown,
    )
  }

  fun demographicActiveFraction(demo: DemographicGroup, day: DayOfWeek, hour: Int): Double {
    val isWeekend = day == DayOfWeek.SAT || day == DayOfWeek.SUN
    val weekendBoost = if (isWeekend) 1.12 else 1.0
    val base = when (demo) {
      DemographicGroup.CHILDREN -> when (hour) {
        in 0..5 -> 0.01
        in 6..9 -> if (isWeekend) 0.52 else 0.30
        in 10..14 -> if (isWeekend) 0.42 else 0.10
        in 15..18 -> 0.46
        in 19..20 -> 0.28
        in 21..22 -> 0.09
        else -> 0.02
      }
      DemographicGroup.TEENS -> when (hour) {
        in 0..5 -> 0.06
        in 6..11 -> if (isWeekend) 0.28 else 0.12
        in 12..15 -> if (isWeekend) 0.36 else 0.18
        in 16..18 -> 0.38
        in 19..21 -> 0.48
        22 -> 0.36
        else -> 0.20
      }
      DemographicGroup.YOUNG_ADULTS -> when (hour) {
        in 0..5 -> 0.12
        in 6..8 -> 0.18
        in 9..16 -> if (isWeekend) 0.34 else 0.16
        in 17..18 -> 0.32
        in 19..21 -> 0.52
        22 -> 0.44
        else -> 0.28
      }
      DemographicGroup.WORKING_ADULTS -> when (hour) {
        in 0..5 -> 0.04
        in 6..8 -> 0.24
        in 9..16 -> if (isWeekend) 0.32 else 0.14
        in 17..18 -> 0.36
        in 19..21 -> 0.56
        22 -> 0.38
        else -> 0.14
      }
      DemographicGroup.OLDER_ADULTS -> when (hour) {
        in 0..5 -> 0.03
        in 6..11 -> 0.28
        in 12..17 -> 0.34
        in 18..20 -> 0.54
        in 21..22 -> 0.32
        else -> 0.09
      }
      DemographicGroup.NIGHT_OWLS -> when (hour) {
        in 0..3 -> 0.46
        in 4..10 -> 0.06
        in 11..17 -> 0.14
        in 18..21 -> 0.34
        else -> 0.52
      }
    }
    return (base * weekendBoost).coerceIn(0.01, 0.92)
  }

  fun genreTimeMultiplier(genre: ProgrammeGenre, day: DayOfWeek, hour: Int): Double {
    val isWeekend = day == DayOfWeek.SAT || day == DayOfWeek.SUN
    return when (genre) {
      ProgrammeGenre.CARTOON -> when {
        hour in 6..10 -> if (isWeekend) 1.28 else 1.15
        hour in 15..17 -> 1.16
        hour in 21..23 || hour in 0..5 -> 0.52
        else -> 0.85
      }
      ProgrammeGenre.NEWS -> when {
        hour in 6..8 || hour == 12 || hour in 17..18 || hour == 22 -> 1.22
        hour in 19..21 -> 1.05
        hour in 0..4 -> 0.65
        else -> 0.92
      }
      ProgrammeGenre.MOVIE -> when {
        hour in 19..22 -> 1.24
        hour in 13..18 && isWeekend -> 1.14
        hour in 23..1 -> 1.06
        hour in 6..11 -> 0.72
        else -> 0.90
      }
      ProgrammeGenre.SERIES -> when {
        hour in 19..22 -> 1.18
        hour in 15..18 -> 1.02
        hour in 0..5 -> 0.78
        else -> 0.94
      }
      ProgrammeGenre.SITCOM -> when {
        hour in 18..21 -> 1.18
        hour in 12..17 -> 1.02
        hour in 22..23 -> 1.04
        else -> 0.82
      }
      ProgrammeGenre.DOCUMENTARY -> when {
        hour in 18..21 -> 1.10
        hour in 12..17 -> 1.08
        hour in 6..11 -> 0.96
        else -> 0.84
      }
      ProgrammeGenre.GAME_SHOW -> when {
        hour in 10..18 -> 1.18
        hour in 19..20 -> 1.12
        hour in 0..5 -> 0.60
        else -> 0.92
      }
      ProgrammeGenre.SPORTS -> when {
        isWeekend && hour in 12..21 -> 1.26
        hour in 19..22 -> 1.18
        hour in 0..5 -> 0.70
        else -> 0.90
      }
      ProgrammeGenre.FILLER -> when {
        hour in 0..5 -> 0.92
        hour in 19..22 -> 0.55
        else -> 0.75
      }
    }
  }

  fun ageWatershedPenalty(ageRating: AgeRating, hour: Int): Double {
    return when (ageRating) {
      AgeRating.ALL_AGES, AgeRating.PARENTAL_GUIDANCE -> 1.0
      AgeRating.TEEN_14 -> if (hour in 6..15) 0.76 else 1.0
      AgeRating.MATURE_18 -> when {
        hour in 6..18 -> 0.42
        hour in 19..20 -> 0.68
        else -> 1.0
      }
    }
  }
}
