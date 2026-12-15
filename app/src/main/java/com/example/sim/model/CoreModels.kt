package com.example.sim.model

enum class DayOfWeek(val shortLabel: String, val fullLabel: String, val index: Int) {
  MON("MON", "Monday", 0),
  TUE("TUE", "Tuesday", 1),
  WED("WED", "Wednesday", 2),
  THU("THU", "Thursday", 3),
  FRI("FRI", "Friday", 4),
  SAT("SAT", "Saturday", 5),
  SUN("SUN", "Sunday", 6);

  fun next(): DayOfWeek = entries[(index + 1) % entries.size]

  companion object {
    fun fromIndex(index: Int): DayOfWeek = entries[((index % 7) + 7) % 7]
  }
}

enum class SimSpeed(val label: String, val minutesPerTick: Int) {
  PAUSED("PAUSE", 0),
  NORMAL("1x", 2),
  DOUBLE("2x", 5),
  HIGH("4x", 12),
}

data class TimeState(
  val year: Int = 1995,
  val week: Int = 1,
  val day: DayOfWeek = DayOfWeek.MON,
  val hour: Int = 8, // 0..23
  val minute: Int = 0, // 0..59
  val totalHoursElapsed: Int = 0,
  val speed: SimSpeed = SimSpeed.NORMAL,
) {
  fun formattedClock(): String {
    val hour12 = when {
      hour == 0 -> 12
      hour > 12 -> hour - 12
      else -> hour
    }
    val amPm = if (hour < 12) "AM" else "PM"
    return "%s %02d:%02d %s · WK %d · %d".format(day.shortLabel, hour12, minute, amPm, week, year)
  }

  fun formattedHour(h: Int = hour): String {
    val hour12 = when {
      h == 0 -> 12
      h > 12 -> h - 12
      else -> h
    }
    val amPm = if (h < 12) "AM" else "PM"
    return "%02d:00 %s".format(hour12, amPm)
  }
}

enum class ProgrammeGenre(val label: String, val colorHex: Long) {
  MOVIE("Film", 0xFF8B5CF6),
  SERIES("Series", 0xFF2563EB),
  SITCOM("Sitcom", 0xFFF59E0B),
  DOCUMENTARY("Documentary", 0xFF059669),
  CARTOON("Cartoon", 0xFFEC4899),
  GAME_SHOW("Game Show", 0xFF06B6D4),
  SPORTS("Sports", 0xFFDC2626),
  NEWS("News", 0xFFEF4444),
  FILLER("Filler", 0xFF6B7280),
}

enum class DemographicGroup(val label: String, val populationShare: Double) {
  CHILDREN("Children (4–12)", 0.14),
  TEENS("Teens (13–19)", 0.12),
  YOUNG_ADULTS("Young Adults (20–34)", 0.24),
  WORKING_ADULTS("Working Adults (35–54)", 0.26),
  OLDER_ADULTS("Older Adults (55+)", 0.16),
  NIGHT_OWLS("Late Shift & Owls", 0.08),
}

enum class AgeRating(val code: String, val minSafeHour: Int) {
  ALL_AGES("TV-G", 0),
  PARENTAL_GUIDANCE("TV-PG", 0),
  TEEN_14("TV-14", 16),
  MATURE_18("TV-MA", 21),
}

data class Programme(
  val id: String,
  val title: String,
  val description: String,
  val genre: ProgrammeGenre,
  val productionYear: Int,
  val quality: Int, // 1..100
  val popularity: Int, // 1..100
  val durationHours: Int, // 1..3
  val purchasePrice: Int,
  val demographicAppeal: Map<DemographicGroup, Int>, // 0..100
  val remainingRights: Int,
  val maxRights: Int,
  val ageRating: AgeRating,
  val repetitionFatigue: Int = 0, // 0..100 (0 = fresh, 100 = stale)
  val isOriginalProduction: Boolean = false,
  val isNewsBroadcast: Boolean = false,
  val lastAiredHour: Int = -999,
) {
  val freshness: Int
    get() = (100 - repetitionFatigue).coerceIn(0, 100)
}

enum class ContractDifficulty(val label: String) {
  LOCAL("Local"),
  REGIONAL("Regional"),
  NATIONAL("National"),
  BLOCKBUSTER("Blockbuster"),
}

enum class ContractStatus {
  AVAILABLE,
  ACTIVE,
  COMPLETED,
  FAILED,
}

data class AdContract(
  val id: String,
  val clientName: String,
  val productTitle: String,
  val tagline: String,
  val difficulty: ContractDifficulty,
  val minViewers: Int,
  val requiredBroadcasts: Int,
  val completedBroadcasts: Int = 0,
  val deadlineTotalHours: Int, // absolute simulation hour deadline once accepted (or duration hours when available)
  val durationHoursLimit: Int, // how many hours given from acceptance
  val totalPayment: Int,
  val failurePenalty: Int,
  val requiredDemographic: DemographicGroup? = null,
  val status: ContractStatus = ContractStatus.AVAILABLE,
  val acceptedAtTotalHours: Int = -1,
)

data class ScheduleSlot(
  val day: DayOfWeek,
  val hour: Int, // 0..23
  val programmeId: String? = null,
  val programmeBlockStartHour: Int? = null, // for multi-hour programmes
  val adContractId: String? = null,
)
