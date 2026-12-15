package com.example.sim.model

enum class RoomId(
  val floor: Int, // 1..8
  val title: String,
  val shortName: String,
  val xFraction: Float, // horizontal position inside floor 0.18..0.82
  val openHour: Int,
  val closeHour: Int, // 24 = always open
  val accentHex: Long,
  val description: String,
) {
  RECEPTION(
    floor = 1,
    title = "Reception & Lobby",
    shortName = "Reception",
    xFraction = 0.34f,
    openHour = 0,
    closeHour = 24,
    accentHex = 0xFF1B9AAA,
    description = "Station welcome desk, daily memos, visitor log, and director onboarding.",
  ),
  DISTRIBUTOR(
    floor = 2,
    title = "Film & TV Distributor",
    shortName = "Distributor",
    xFraction = 0.68f,
    openHour = 8,
    closeHour = 20,
    accentHex = 0xFF8B5CF6,
    description = "Acquire licensed films, series, cartoons, sports, and filler VHS masters.",
  ),
  ADVERTISING_AGENCY(
    floor = 3,
    title = "Advertising Agency",
    shortName = "Ad Agency",
    xFraction = 0.28f,
    openHour = 8,
    closeHour = 20,
    accentHex = 0xFFF59E0B,
    description = "Sign 1995 commercial contracts and track spot quotas and deadlines.",
  ),
  FINANCIAL_OFFICE(
    floor = 3,
    title = "Financial & Banking Office",
    shortName = "Banking",
    xFraction = 0.72f,
    openHour = 8,
    closeHour = 18,
    accentHex = 0xFF10B981,
    description = "Inspect the station cash ledger, operating costs, and emergency credit lines.",
  ),
  NEWSROOM(
    floor = 4,
    title = "Newsroom & Wire Desk",
    shortName = "Newsroom",
    xFraction = 0.36f,
    openHour = 0,
    closeHour = 24,
    accentHex = 0xFFEF4444,
    description = "Monitor breaking teletype stories, buy coverage rights, and track market shifts.",
  ),
  PRODUCTION_STUDIO(
    floor = 5,
    title = "Production Soundstage",
    shortName = "Studio",
    xFraction = 0.66f,
    openHour = 0,
    closeHour = 24,
    accentHex = 0xFFEC4899,
    description = "Commission original shows tailored to your station's target demographics.",
  ),
  PROGRAMME_ARCHIVE(
    floor = 6,
    title = "Tape Archive & Scheduler",
    shortName = "Schedule",
    xFraction = 0.32f,
    openHour = 0,
    closeHour = 24,
    accentHex = 0xFF3B82F6,
    description = "Manage your 7-day programming log, commercial slots, and tape vault.",
  ),
  EXECUTIVE_OFFICE(
    floor = 7,
    title = "Executive Office",
    shortName = "Exec Office",
    xFraction = 0.65f,
    openHour = 0,
    closeHour = 24,
    accentHex = 0xFFD97706,
    description = "Your programming director suite: station status, saves, and executive reports.",
  ),
  COMPETITOR_OFFICES(
    floor = 8,
    title = "Rival & Ratings War Room",
    shortName = "Ratings/Rivals",
    xFraction = 0.28f,
    openHour = 0,
    closeHour = 24,
    accentHex = 0xFF6366F1,
    description = "Compare predicted vs actual viewership graphs and spy on Channels 4 & 9.",
  ),
  BROADCAST_ENGINEERING(
    floor = 8,
    title = "Broadcast Engineering",
    shortName = "Engineering",
    xFraction = 0.73f,
    openHour = 0,
    closeHour = 24,
    accentHex = 0xFF14B8A6,
    description = "Upgrade rooftop transmitter reach and studio broadcast hardware.",
  );

  fun isOpenAt(hour: Int): Boolean {
    return if (closeHour >= 24) true else hour in openHour until closeHour
  }

  fun hoursText(): String {
    return if (closeHour >= 24) "Open 24 Hours"
    else "%02d:00–%02d:00".format(openHour, closeHour)
  }
}

enum class CharacterRole {
  PLAYER,
  RIVAL_1_MANAGER,
  RIVAL_2_MANAGER,
  ENGINEER,
  NEWS_RUNNER,
}

data class TowerCharacter(
  val id: String,
  val name: String,
  val role: CharacterRole,
  val currentFloor: Int, // 1..8
  val xFraction: Float, // 0.15..0.85
  val targetFloor: Int? = null,
  val targetXFraction: Float? = null,
  val targetRoom: RoomId? = null,
  val inElevator: Boolean = false,
  val elevatorYFloor: Float = 1f,
  val facingRight: Boolean = true,
  val walkPhase: Float = 0f,
  val statusText: String = "",
)

data class AccessibilitySettings(
  val textScale: Float = 1.0f, // 0.85..1.35
  val reducedMotion: Boolean = false,
  val instantTravel: Boolean = false,
  val highContrastMode: Boolean = false,
  val pauseDuringManagement: Boolean = false,
  val sfxVolume: Float = 0.7f, // 0f..1f
  val musicVolume: Float = 0.45f, // 0f..1f
  val selectedMusicTrackId: String = "sign_off",
  val autoCycleMusic: Boolean = true,
)

data class StationMemo(
  val id: String,
  val totalHour: Int,
  val title: String,
  val body: String,
  val isUrgent: Boolean = false,
)

data class GameState(
  val saveVersion: Int = 2,
  val stationName: String = "KTVX-95 Independent",
  val directorName: String = "Alex Vance",
  val time: TimeState = TimeState(),
  val cash: Int = 52000,
  val openingCash: Int = 52000,
  val totalRevenueEarned: Long = 0L,
  val totalExpensesPaid: Long = 0L,
  val totalLoansDrawn: Long = 0L,
  val totalLoansRepaid: Long = 0L,
  val nextLedgerSeq: Long = 1L,
  val reputation: Int = 42, // 1..100
  val infrastructure: StationInfrastructure = StationInfrastructure(),
  val archive: List<Programme> = emptyList(),
  val distributorInventory: List<Programme> = emptyList(),
  val availableContracts: List<AdContract> = emptyList(),
  val activeContracts: List<AdContract> = emptyList(),
  val completedContracts: List<AdContract> = emptyList(),
  val failedContracts: List<AdContract> = emptyList(),
  val schedule: List<ScheduleSlot> = emptyList(), // 168 slots (7 days * 24 hours)
  val ledger: List<LedgerEntry> = emptyList(),
  val newsStories: List<NewsStory> = emptyList(),
  val productions: List<ProductionProject> = emptyList(),
  val rivals: List<RivalStation> = emptyList(),
  val ratingsHistory: List<AudienceSnapshot> = emptyList(),
  val memos: List<StationMemo> = emptyList(),
  val characters: List<TowerCharacter> = emptyList(),
  val elevatorFloor: Float = 1f,
  val lastBroadcastSummary: String = "Welcome to KTVX-95! Visit the Distributor & Ad Agency to launch your schedule.",
  val gameOverBankrupt: Boolean = false,
  val lastHourDiagnostics: HourCalculationBreakdown? = null,
  val diagnosticLogs: List<DiagnosticLogEntry> = emptyList(),
)
