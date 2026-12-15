package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sim.model.RoomId
import com.example.ui.GameUiState
import com.example.ui.GameViewModel
import com.example.ui.components.TowerSectionView
import com.example.ui.screens.AdvertisingScreen
import com.example.ui.screens.DeveloperDiagnosticsDialog
import com.example.ui.screens.DistributorScreen
import com.example.ui.screens.EngineeringScreen
import com.example.ui.screens.ExecutiveOfficeScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.NewsroomScreen
import com.example.ui.screens.ProductionStudioScreen
import com.example.ui.screens.RatingsAndRivalsScreen
import com.example.ui.screens.ReceptionScreen
import com.example.ui.screens.SchedulerScreen
import com.example.ui.screens.StationHudBar
import com.example.ui.screens.SystemMenuDialog
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.PrimeTimeTheme

class MainActivity : ComponentActivity() {

  private val viewModel: GameViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      PrimeTimeApp(uiState = uiState, viewModel = viewModel)
    }
  }

  override fun onPause() {
    super.onPause()
    viewModel.autosaveOnPause()
  }

  override fun onResume() {
    super.onResume()
    viewModel.onResumeApp()
  }
}

@Composable
fun PrimeTimeApp(
  uiState: GameUiState,
  viewModel: GameViewModel,
) {
  PrimeTimeTheme(
    highContrast = uiState.settings.highContrastMode,
    textScale = uiState.settings.textScale,
  ) {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (uiState.showTitleScreen) {
          TitleScreen(
            hasAutosave = uiState.hasAutosave,
            saveSlots = uiState.saveSlots,
            onNewGame = { viewModel.startNewGame() },
            onContinue = { viewModel.continueAutosave() },
            onOpenMenu = { viewModel.toggleSystemMenu(true) },
          )
        } else {
          // Back navigation inside secondary screens returns cleanly to the 8-floor Tower
          BackHandler(enabled = uiState.activeRoom != null && !uiState.showSystemMenu && !uiState.showDiagnosticsPanel) {
            viewModel.closeActiveRoom()
          }
          BackHandler(enabled = uiState.showSystemMenu) {
            viewModel.toggleSystemMenu(false)
          }
          BackHandler(enabled = uiState.showDiagnosticsPanel) {
            viewModel.toggleDiagnosticsPanel(false)
          }

          Column(modifier = Modifier.fillMaxSize()) {
            val activeTrack = com.example.assets.AssetManifest.musicTrackById(uiState.settings.selectedMusicTrackId)
            StationHudBar(
              gameState = uiState.gameState,
              activeRoom = uiState.activeRoom,
              activeTrackTitle = activeTrack.title,
              isMusicMuted = uiState.settings.musicVolume <= 0.01f,
              onSetSpeed = { viewModel.setSpeed(it) },
              onSkipOneHour = { viewModel.skipHours(1) },
              onOpenSchedule = { viewModel.openRoomDirectly(RoomId.PROGRAMME_ARCHIVE) },
              onOpenRatings = { viewModel.openRoomDirectly(RoomId.COMPETITOR_OFFICES) },
              onNextMusicTrack = { viewModel.nextMusicTrack() },
              onOpenSystemMenu = { viewModel.toggleSystemMenu(true) },
              onBackToTower = { viewModel.closeActiveRoom() },
            )

            // Non-blocking status ticker strip (never covers bottom tape/action trays)
            AnimatedVisibility(
              visible = uiState.statusBanner != null,
              enter = fadeIn(),
              exit = fadeOut(),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                tonalElevation = 6.dp,
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = uiState.statusBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(8.dp))
                  TextButton(onClick = { viewModel.dismissBanner() }) {
                    Text("OK")
                  }
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              when (uiState.activeRoom) {
                null -> TowerSectionView(
                  gameState = uiState.gameState,
                  reducedMotion = uiState.settings.reducedMotion,
                  highContrast = uiState.settings.highContrastMode,
                  onRoomTapped = { room -> viewModel.navigateToRoom(room) },
                )
                RoomId.RECEPTION -> ReceptionScreen(
                  gameState = uiState.gameState,
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.DISTRIBUTOR -> DistributorScreen(
                  gameState = uiState.gameState,
                  onBuyProgramme = { viewModel.purchaseProgramme(it) },
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.ADVERTISING_AGENCY -> AdvertisingScreen(
                  gameState = uiState.gameState,
                  onAcceptContract = { viewModel.acceptContract(it) },
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.FINANCIAL_OFFICE -> FinanceScreen(
                  gameState = uiState.gameState,
                  onTakeLoan = { viewModel.takeLoan(it) },
                  onRepayLoan = { viewModel.repayLoan(it) },
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.NEWSROOM -> NewsroomScreen(
                  gameState = uiState.gameState,
                  onPurchaseNews = { viewModel.purchaseNewsStory(it) },
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.PRODUCTION_STUDIO -> ProductionStudioScreen(
                  gameState = uiState.gameState,
                  onCommission = { t, g, b, d, h -> viewModel.commissionProduction(t, g, b, d, h) },
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.PROGRAMME_ARCHIVE -> SchedulerScreen(
                  gameState = uiState.gameState,
                  predictSlotViewers = { d, h -> viewModel.predictSlotViewers(d, h) },
                  onScheduleProgramme = { d, h, pid -> viewModel.scheduleProgramme(d, h, pid) },
                  onClearProgramme = { d, h -> viewModel.clearSlotProgramme(d, h) },
                  onScheduleAd = { d, h, cid -> viewModel.scheduleAd(d, h, cid) },
                  onMoveProgramme = { fd, fh, td, th -> viewModel.moveProgrammeSlot(fd, fh, td, th) },
                  onCopyDay = { fd, td -> viewModel.copyDaySchedule(fd, td) },
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.EXECUTIVE_OFFICE -> ExecutiveOfficeScreen(
                  gameState = uiState.gameState,
                  onOpenRoom = { viewModel.openRoomDirectly(it) },
                  onOpenSystemMenu = { viewModel.toggleSystemMenu(true) },
                  onOpenDiagnostics = { viewModel.toggleDiagnosticsPanel(true) },
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.COMPETITOR_OFFICES -> RatingsAndRivalsScreen(
                  gameState = uiState.gameState,
                  onClose = { viewModel.closeActiveRoom() },
                )
                RoomId.BROADCAST_ENGINEERING -> EngineeringScreen(
                  gameState = uiState.gameState,
                  onUpgradeTransmitter = { viewModel.upgradeTransmitter() },
                  onUpgradeStudio = { viewModel.upgradeStudio() },
                  onClose = { viewModel.closeActiveRoom() },
                )
              }
            }
          }

          if (uiState.gameState.gameOverBankrupt) {
            AlertDialog(
              onDismissRequest = {},
              title = { Text("Station Foreclosed!") },
              text = {
                Text("KTVX-95 fell deeper than -$25,000 in debt. Start a fresh broadcast week or load an earlier save.")
              },
              confirmButton = {
                Button(onClick = { viewModel.startNewGame() }) {
                  Text("New Game")
                }
              },
              dismissButton = {
                TextButton(onClick = { viewModel.toggleSystemMenu(true) }) {
                  Text("Load Save")
                }
              },
            )
          }
        }

        if (uiState.showSystemMenu) {
          SystemMenuDialog(
            settings = uiState.settings,
            saveSlots = uiState.saveSlots,
            inActiveGame = !uiState.showTitleScreen,
            onDismiss = { viewModel.toggleSystemMenu(false) },
            onNewGame = { viewModel.startNewGame() },
            onSaveSlot = { id, label -> viewModel.saveToSlot(id, label) },
            onLoadSlot = { id -> viewModel.loadSlot(id) },
            onDeleteSlot = { id -> viewModel.deleteSlot(id) },
            onExportJson = { viewModel.exportSaveJson() },
            onImportJson = { json -> viewModel.importSaveJson(json) },
            onUpdateSettings = { viewModel.updateSettings(it) },
            onOpenDiagnostics = { viewModel.toggleDiagnosticsPanel(true) },
          )
        }

        if (uiState.showDiagnosticsPanel) {
          DeveloperDiagnosticsDialog(
            gameState = uiState.gameState,
            onRunAudit = { viewModel.runManualDiagnosticsAudit() },
            onDismiss = { viewModel.toggleDiagnosticsPanel(false) },
          )
        }
      }
    }
  }
}
