package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RetroAudioEngine
import com.example.audio.SoundEffect
import com.example.persistence.SaveRepository
import com.example.persistence.SaveSlotMeta
import com.example.sim.engine.ActionOutcome
import com.example.sim.engine.AudienceEngine
import com.example.sim.engine.RivalAiEngine
import com.example.sim.engine.SimulationEngine
import com.example.sim.engine.TowerNavigationEngine
import com.example.sim.model.AccessibilitySettings
import com.example.sim.model.DayOfWeek
import com.example.sim.model.DemographicGroup
import com.example.sim.model.GameState
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RoomId
import com.example.sim.model.SimSpeed
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GameUiState(
  val gameState: GameState = SimulationEngine.createNewGame(),
  val settings: AccessibilitySettings = AccessibilitySettings(),
  val activeRoom: RoomId? = null,
  val showTitleScreen: Boolean = true,
  val showSystemMenu: Boolean = false,
  val showDiagnosticsPanel: Boolean = false,
  val statusBanner: String? = null,
  val saveSlots: List<SaveSlotMeta> = emptyList(),
  val hasAutosave: Boolean = false,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

  private val saveRepo = SaveRepository(application.applicationContext)
  val audioEngine = RetroAudioEngine(application.applicationContext)

  private val _uiState = MutableStateFlow(
    GameUiState(
      settings = saveRepo.loadAccessibilitySettings(),
      saveSlots = saveRepo.listSlots(),
      hasAutosave = saveRepo.loadSlot("autosave") != null,
    )
  )
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private var minuteAccumulator = 0f

  init {
    val s = _uiState.value.settings
    audioEngine.onTrackAutoAdvanced = { newTrackId ->
      _uiState.update { state ->
        val updated = state.settings.copy(selectedMusicTrackId = newTrackId)
        saveRepo.saveAccessibilitySettings(updated)
        state.copy(settings = updated)
      }
    }
    audioEngine.configureMusic(
      sfx = s.sfxVolume,
      music = s.musicVolume,
      trackId = s.selectedMusicTrackId,
      autoCycle = s.autoCycleMusic,
    )
    startSimulationLoop()
  }

  private fun startSimulationLoop() {
    viewModelScope.launch {
      var tickCounter = 0
      while (isActive) {
        delay(50L) // ~20 FPS smooth tower animation & clock ticks
        val currentUi = _uiState.value
        if (currentUi.showTitleScreen || currentUi.showSystemMenu) continue

        val gs = currentUi.gameState
        val pausedByMenu = currentUi.settings.pauseDuringManagement && currentUi.activeRoom != null
        val dt = if (currentUi.settings.reducedMotion) 0.12f else 0.05f

        val playerWalking = gs.characters.any {
          it.role == com.example.sim.model.CharacterRole.PLAYER && it.targetRoom != null
        }

        // 1. Step tower characters only when Tower canvas is visible or player is mid-walk
        var nextState = gs
        var arrivedRoom: RoomId? = null
        if (currentUi.activeRoom == null || playerWalking) {
          val stepResult = TowerNavigationEngine.stepCharacters(gs, dt)
          nextState = stepResult.state
          arrivedRoom = stepResult.arrivedRoom
        }

        // 2. Advance simulation clock if not paused
        if (!pausedByMenu && nextState.time.speed != SimSpeed.PAUSED && !nextState.gameOverBankrupt) {
          val speedFactor = when (nextState.time.speed) {
            SimSpeed.PAUSED -> 0f
            SimSpeed.NORMAL -> 0.55f // ~1 in-game hour per 5.5 real seconds at 1x
            SimSpeed.DOUBLE -> 1.4f
            SimSpeed.HIGH -> 3.8f
          }
          minuteAccumulator += speedFactor
          if (minuteAccumulator >= 1f) {
            val wholeMinutes = minuteAccumulator.toInt()
            minuteAccumulator -= wholeMinutes
            val prevHour = nextState.time.totalHoursElapsed
            val prevCash = nextState.cash
            val prevFailed = nextState.failedContracts.size
            nextState = SimulationEngine.advanceMinutes(nextState, wholeMinutes)

            if (nextState.time.totalHoursElapsed > prevHour) {
              if (nextState.cash > prevCash) {
                audioEngine.playSfx(SoundEffect.CASH_IN)
              } else if (nextState.failedContracts.size > prevFailed) {
                audioEngine.playSfx(SoundEffect.ALERT_PENALTY)
              } else {
                audioEngine.playSfx(SoundEffect.BROADCAST_JINGLE)
              }
              // Autosave every 6 in-game hours
              if (nextState.time.totalHoursElapsed % 6 == 0) {
                saveRepo.autosave(nextState)
              }
            }
          }
        }

        if (arrivedRoom != null) {
          audioEngine.playSfx(SoundEffect.ELEVATOR_DING)
        }

        tickCounter++
        val refreshedSlots = if (tickCounter % 100 == 0) saveRepo.listSlots() else currentUi.saveSlots

        if (nextState !== gs || arrivedRoom != null || refreshedSlots != currentUi.saveSlots) {
          _uiState.update {
            it.copy(
              gameState = nextState,
              activeRoom = arrivedRoom ?: it.activeRoom,
              saveSlots = refreshedSlots,
              hasAutosave = refreshedSlots.any { meta -> meta.slotId == "autosave" },
            )
          }
        }
      }
    }
  }

  fun startNewGame() {
    minuteAccumulator = 0f
    audioEngine.playSfx(SoundEffect.BROADCAST_JINGLE)
    val fresh = SimulationEngine.createNewGame()
    saveRepo.autosave(fresh)
    _uiState.update {
      it.copy(
        gameState = fresh,
        activeRoom = null,
        showTitleScreen = false,
        showSystemMenu = false,
        showDiagnosticsPanel = false,
        statusBanner = "Welcome to KTVX-95! Tap any room in the tower to walk there.",
        saveSlots = saveRepo.listSlots(),
        hasAutosave = true,
      )
    }
  }

  fun continueAutosave() {
    minuteAccumulator = 0f
    val bundle = saveRepo.loadSlot("autosave") ?: saveRepo.listSlots().firstOrNull()?.let { saveRepo.loadSlot(it.slotId) }
    if (bundle != null) {
      audioEngine.playSfx(SoundEffect.ELEVATOR_DING)
      _uiState.update {
        it.copy(
          gameState = bundle.state,
          activeRoom = null,
          showTitleScreen = false,
          showSystemMenu = false,
          statusBanner = "Resumed ${bundle.meta.label} (${bundle.meta.clockSummary}).",
        )
      }
    } else {
      startNewGame()
    }
  }

  fun navigateToRoom(room: RoomId) {
    audioEngine.playSfx(SoundEffect.CLICK)
    val instant = _uiState.value.settings.instantTravel
    val updated = TowerNavigationEngine.sendPlayerToRoom(_uiState.value.gameState, room, instant)
    _uiState.update {
      it.copy(
        gameState = updated,
        activeRoom = if (instant) room else null,
        statusBanner = if (instant) "Entered ${room.title}." else "Heading to ${room.title} (Floor ${room.floor})...",
      )
    }
  }

  fun openRoomDirectly(room: RoomId) {
    audioEngine.playSfx(SoundEffect.CLICK)
    val updated = TowerNavigationEngine.sendPlayerToRoom(_uiState.value.gameState, room, instantTravel = true)
    _uiState.update {
      it.copy(gameState = updated, activeRoom = room)
    }
  }

  fun closeActiveRoom() {
    audioEngine.playSfx(SoundEffect.CLICK)
    _uiState.update { it.copy(activeRoom = null) }
  }

  fun setSpeed(speed: SimSpeed) {
    audioEngine.playSfx(SoundEffect.CLICK)
    _uiState.update {
      it.copy(gameState = SimulationEngine.setSpeed(it.gameState, speed))
    }
  }

  fun skipHours(hours: Int) {
    minuteAccumulator = 0f
    audioEngine.playSfx(SoundEffect.BROADCAST_JINGLE)
    val prevCash = _uiState.value.gameState.cash
    val next = SimulationEngine.advanceHours(_uiState.value.gameState, hours)
    if (next.cash > prevCash) audioEngine.playSfx(SoundEffect.CASH_IN)
    saveRepo.autosave(next)
    _uiState.update {
      it.copy(
        gameState = next,
        statusBanner = next.lastBroadcastSummary,
        saveSlots = saveRepo.listSlots(),
        hasAutosave = true,
      )
    }
  }

  private fun applyOutcome(outcome: ActionOutcome, sfx: SoundEffect = SoundEffect.CLICK) {
    audioEngine.playSfx(if (outcome.isSuccess) sfx else SoundEffect.ALERT_PENALTY)
    _uiState.update {
      it.copy(
        gameState = outcome.state,
        statusBanner = outcome.message,
      )
    }
  }

  fun purchaseProgramme(programmeId: String) {
    applyOutcome(SimulationEngine.purchaseProgramme(_uiState.value.gameState, programmeId), SoundEffect.CASH_IN)
  }

  fun acceptContract(contractId: String) {
    applyOutcome(SimulationEngine.acceptContract(_uiState.value.gameState, contractId), SoundEffect.CLICK)
  }

  fun scheduleProgramme(day: DayOfWeek, hour: Int, programmeId: String) {
    applyOutcome(SimulationEngine.scheduleProgramme(_uiState.value.gameState, day, hour, programmeId))
  }

  fun clearSlotProgramme(day: DayOfWeek, hour: Int) {
    audioEngine.playSfx(SoundEffect.CLICK)
    _uiState.update {
      it.copy(
        gameState = SimulationEngine.clearSlotProgramme(it.gameState, day, hour),
        statusBanner = "Removed programme from ${day.shortLabel} ${it.gameState.time.formattedHour(hour)}.",
      )
    }
  }

  fun scheduleAd(day: DayOfWeek, hour: Int, contractId: String?) {
    applyOutcome(SimulationEngine.scheduleAd(_uiState.value.gameState, day, hour, contractId))
  }

  fun moveProgrammeSlot(fromDay: DayOfWeek, fromHour: Int, toDay: DayOfWeek, toHour: Int) {
    applyOutcome(SimulationEngine.moveProgrammeSlot(_uiState.value.gameState, fromDay, fromHour, toDay, toHour))
  }

  fun copyDaySchedule(fromDay: DayOfWeek, toDay: DayOfWeek) {
    applyOutcome(SimulationEngine.copyDaySchedule(_uiState.value.gameState, fromDay, toDay))
  }

  fun purchaseNewsStory(storyId: String) {
    applyOutcome(SimulationEngine.purchaseNewsStory(_uiState.value.gameState, storyId), SoundEffect.NEWS_TELETYPE)
  }

  fun commissionProduction(
    title: String,
    genre: ProgrammeGenre,
    budgetTier: Int,
    targetDemographic: DemographicGroup,
    durationHours: Int,
  ) {
    applyOutcome(
      SimulationEngine.commissionProduction(
        _uiState.value.gameState, title, genre, budgetTier, targetDemographic, durationHours
      ),
      SoundEffect.BROADCAST_JINGLE,
    )
  }

  fun takeLoan(amount: Int) {
    applyOutcome(SimulationEngine.takeLoan(_uiState.value.gameState, amount), SoundEffect.CASH_IN)
  }

  fun repayLoan(amount: Int) {
    applyOutcome(SimulationEngine.repayLoan(_uiState.value.gameState, amount), SoundEffect.CLICK)
  }

  fun upgradeTransmitter() {
    applyOutcome(SimulationEngine.upgradeTransmitter(_uiState.value.gameState), SoundEffect.BROADCAST_JINGLE)
  }

  fun upgradeStudio() {
    applyOutcome(SimulationEngine.upgradeStudio(_uiState.value.gameState), SoundEffect.BROADCAST_JINGLE)
  }

  fun predictSlotViewers(day: DayOfWeek, hour: Int): Int {
    return SimulationEngine.predictSlotViewers(_uiState.value.gameState, day, hour)
  }

  fun dismissBanner() {
    _uiState.update { it.copy(statusBanner = null) }
  }

  fun toggleSystemMenu(show: Boolean) {
    audioEngine.playSfx(SoundEffect.CLICK)
    _uiState.update {
      it.copy(
        showSystemMenu = show,
        saveSlots = if (show) saveRepo.listSlots() else it.saveSlots,
      )
    }
  }

  fun toggleDiagnosticsPanel(show: Boolean) {
    audioEngine.playSfx(SoundEffect.CLICK)
    _uiState.update {
      it.copy(
        showDiagnosticsPanel = show,
        showSystemMenu = if (show) false else it.showSystemMenu,
      )
    }
  }

  fun runManualDiagnosticsAudit() {
    audioEngine.playSfx(SoundEffect.CLICK)
    _uiState.update { ui ->
      val gs = ui.gameState
      val audit = com.example.sim.engine.SimulationInvariantChecker.audit(gs)
      val clockLabel = gs.time.formattedClock().substringBefore(" · WK")
      val entry = com.example.sim.model.DiagnosticLogEntry(
        id = "diag_manual_${gs.time.totalHoursElapsed}_${System.nanoTime()}",
        totalHour = gs.time.totalHoursElapsed,
        dayLabel = clockLabel,
        severity = if (audit.allPassed) com.example.sim.model.DiagnosticSeverity.INFO else com.example.sim.model.DiagnosticSeverity.ERROR,
        category = "MANUAL_AUDIT",
        message = if (audit.allPassed) {
          "Manual audit passed (${audit.checks.size}/${audit.checks.size} checks clean)."
        } else {
          "Audit detected ${audit.failures.size} failure(s): ${audit.failures.joinToString { it.name }}"
        },
      )
      ui.copy(
        gameState = gs.copy(diagnosticLogs = (listOf(entry) + gs.diagnosticLogs).take(150)),
        statusBanner = entry.message,
      )
    }
  }

  fun updateSettings(transform: (AccessibilitySettings) -> AccessibilitySettings) {
    val next = transform(_uiState.value.settings)
    saveRepo.saveAccessibilitySettings(next)
    audioEngine.configureMusic(
      sfx = next.sfxVolume,
      music = next.musicVolume,
      trackId = next.selectedMusicTrackId,
      autoCycle = next.autoCycleMusic,
    )
    _uiState.update { it.copy(settings = next) }
  }

  fun selectMusicTrack(trackId: String) {
    audioEngine.playSfx(SoundEffect.CLICK)
    updateSettings {
      it.copy(
        selectedMusicTrackId = com.example.assets.AssetManifest.musicTrackById(trackId).id,
        musicVolume = if (it.musicVolume <= 0.01f) 0.45f else it.musicVolume,
      )
    }
  }

  fun nextMusicTrack() {
    val nextId = audioEngine.nextTrack()
    audioEngine.playSfx(SoundEffect.CLICK)
    val trackTitle = com.example.assets.AssetManifest.musicTrackById(nextId).title
    _uiState.update { state ->
      val updated = state.settings.copy(selectedMusicTrackId = nextId)
      saveRepo.saveAccessibilitySettings(updated)
      state.copy(
        settings = updated,
        statusBanner = if (updated.musicVolume > 0.01f) "Now Playing: $trackTitle" else "Selected Track: $trackTitle (Muted)",
      )
    }
  }

  fun saveToSlot(slotId: String, label: String) {
    saveRepo.saveToSlot(slotId, label, _uiState.value.gameState)
    audioEngine.playSfx(SoundEffect.CASH_IN)
    _uiState.update {
      it.copy(
        saveSlots = saveRepo.listSlots(),
        hasAutosave = true,
        statusBanner = "Saved game to '$label'.",
      )
    }
  }

  fun loadSlot(slotId: String) {
    val bundle = saveRepo.loadSlot(slotId)
    if (bundle != null) {
      minuteAccumulator = 0f
      audioEngine.playSfx(SoundEffect.ELEVATOR_DING)
      _uiState.update {
        it.copy(
          gameState = bundle.state,
          activeRoom = null,
          showTitleScreen = false,
          showSystemMenu = false,
          statusBanner = "Loaded '${bundle.meta.label}'.",
        )
      }
    } else {
      _uiState.update { ui ->
        val gs = ui.gameState
        val errEntry = com.example.sim.model.DiagnosticLogEntry(
          id = "diag_load_err_${gs.time.totalHoursElapsed}_${System.nanoTime()}",
          totalHour = gs.time.totalHoursElapsed,
          dayLabel = gs.time.formattedClock().substringBefore(" · WK"),
          severity = com.example.sim.model.DiagnosticSeverity.ERROR,
          category = "PERSISTENCE",
          message = "Failed to load save slot '$slotId'.",
        )
        ui.copy(
          gameState = gs.copy(diagnosticLogs = (listOf(errEntry) + gs.diagnosticLogs).take(150)),
          statusBanner = "Could not load save slot '$slotId'.",
        )
      }
    }
  }

  fun deleteSlot(slotId: String) {
    saveRepo.deleteSlot(slotId)
    _uiState.update {
      val list = saveRepo.listSlots()
      it.copy(saveSlots = list, hasAutosave = list.any { m -> m.slotId == "autosave" })
    }
  }

  fun exportSaveJson(): String {
    return saveRepo.exportStateJson(_uiState.value.gameState)
  }

  fun importSaveJson(json: String): Boolean {
    val imported = saveRepo.importStateJson(json)
    if (imported == null) {
      _uiState.update { ui ->
        val gs = ui.gameState
        val errEntry = com.example.sim.model.DiagnosticLogEntry(
          id = "diag_import_err_${gs.time.totalHoursElapsed}_${System.nanoTime()}",
          totalHour = gs.time.totalHoursElapsed,
          dayLabel = gs.time.formattedClock().substringBefore(" · WK"),
          severity = com.example.sim.model.DiagnosticSeverity.ERROR,
          category = "PERSISTENCE",
          message = "Save JSON import failed validation or parsing.",
        )
        ui.copy(gameState = gs.copy(diagnosticLogs = (listOf(errEntry) + gs.diagnosticLogs).take(150)))
      }
      return false
    }
    minuteAccumulator = 0f
    saveRepo.autosave(imported)
    audioEngine.playSfx(SoundEffect.CASH_IN)
    _uiState.update {
      it.copy(
        gameState = imported,
        activeRoom = null,
        showTitleScreen = false,
        showSystemMenu = false,
        saveSlots = saveRepo.listSlots(),
        hasAutosave = true,
        statusBanner = "Imported save (${imported.stationName}, ${imported.time.formattedClock()}).",
      )
    }
    return true
  }

  fun autosaveOnPause() {
    if (!_uiState.value.showTitleScreen) {
      saveRepo.autosave(_uiState.value.gameState)
    }
    audioEngine.onLifecyclePause()
  }

  fun onResumeApp() {
    audioEngine.onLifecycleResume()
  }

  override fun onCleared() {
    audioEngine.stopMusic()
    super.onCleared()
  }
}
