package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.assets.AssetManifest
import com.example.persistence.SaveSlotMeta
import com.example.sim.model.AccessibilitySettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TitleScreen(
  hasAutosave: Boolean,
  saveSlots: List<SaveSlotMeta>,
  onNewGame: () -> Unit,
  onContinue: () -> Unit,
  onOpenMenu: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 580.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          AssetManifest.titleBanner.drawableRes?.let { resId ->
            Image(
              painter = painterResource(id = resId),
              contentDescription = AssetManifest.titleBanner.description,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.height(16.dp))
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            AssetManifest.directorPortrait.drawableRes?.let { portraitRes ->
              Image(
                painter = painterResource(id = portraitRes),
                contentDescription = AssetManifest.directorPortrait.description,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(64.dp)
                  .clip(CircleShape)
                  .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
              )
              Spacer(Modifier.width(12.dp))
            }
            Column {
              Text(
                text = "PRIME TIME '95",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "KTVX-95 Independent Television Simulation",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(Modifier.height(12.dp))
          Text(
            text = "Monday morning, 1995. You've just been appointed Programming Director of a struggling independent TV station. Walk the 8-floor broadcast tower, license VHS masters, close ad deals, scoop breaking wire news, and outsmart rival Channels 4 and 9.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Spacer(Modifier.height(20.dp))

          if (hasAutosave || saveSlots.isNotEmpty()) {
            Button(
              onClick = onContinue,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("continue_game_button"),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("Continue Station", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
          }

          Button(
            onClick = onNewGame,
            colors = if (hasAutosave) {
              ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            } else {
              ButtonDefaults.buttonColors()
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("new_game_button"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Start New Game (Mon 8:00 AM)", style = MaterialTheme.typography.titleMedium)
          }

          Spacer(Modifier.height(10.dp))

          OutlinedButton(
            onClick = onOpenMenu,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("title_settings_button"),
          ) {
            Icon(Icons.Default.Settings, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Saves, Import/Export & Accessibility")
          }
        }
      }
    }
  }
}

@Composable
fun SystemMenuDialog(
  settings: AccessibilitySettings,
  saveSlots: List<SaveSlotMeta>,
  inActiveGame: Boolean,
  onDismiss: () -> Unit,
  onNewGame: () -> Unit,
  onSaveSlot: (slotId: String, label: String) -> Unit,
  onLoadSlot: (slotId: String) -> Unit,
  onDeleteSlot: (slotId: String) -> Unit,
  onExportJson: () -> String,
  onImportJson: (String) -> Boolean,
  onUpdateSettings: ((AccessibilitySettings) -> AccessibilitySettings) -> Unit,
  onOpenDiagnostics: () -> Unit = {},
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var importPasteText by remember { mutableStateOf("") }
  var feedbackText by remember { mutableStateOf<String?>(null) }

  val exportFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      val json = onExportJson()
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(json.toByteArray(Charsets.UTF_8))
        }
      }.onSuccess {
        feedbackText = "Exported save file successfully."
      }.onFailure {
        feedbackText = "Failed to export file: ${it.message}"
      }
    }
  }

  val importFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      val text = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
      }.getOrNull()
      if (text != null && onImportJson(text)) {
        feedbackText = "Imported save file!"
      } else {
        feedbackText = "Invalid Prime Time '95 save file."
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .padding(12.dp)
        .widthIn(max = 620.dp)
        .fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("System, Saves & Accessibility", style = MaterialTheme.typography.headlineSmall)
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_system_menu")) {
            Icon(Icons.Default.Close, contentDescription = "Close Menu")
          }
        }

        if (feedbackText != null) {
          Spacer(Modifier.height(6.dp))
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = feedbackText!!,
              modifier = Modifier.padding(10.dp),
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }

        Spacer(Modifier.height(12.dp))
        Text("Audio & Music Deck", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        val activeTrack = AssetManifest.musicTrackById(settings.selectedMusicTrackId)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Default.MusicNote,
              contentDescription = "Station Music Track",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Column {
              Text(
                text = "Station BGM: ${activeTrack.title}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.testTag("active_music_track_label"),
              )
              Text(
                text = activeTrack.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          OutlinedButton(
            onClick = {
              val tracks = AssetManifest.musicTracks
              val idx = tracks.indexOfFirst { it.id == activeTrack.id }
              val next = tracks[(idx + 1).mod(tracks.size)]
              onUpdateSettings { it.copy(selectedMusicTrackId = next.id) }
            },
            modifier = Modifier.height(48.dp).testTag("next_music_track_button"),
          ) {
            Icon(Icons.Default.SkipNext, contentDescription = "Next Track", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Switch")
          }
        }
        Spacer(Modifier.height(6.dp))
        AssetManifest.musicTracks.forEach { track ->
          val selected = track.id == activeTrack.id
          Surface(
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 3.dp)
              .testTag("music_track_${track.id}")
              .clickable {
                onUpdateSettings {
                  it.copy(
                    selectedMusicTrackId = track.id,
                    musicVolume = if (it.musicVolume <= 0.01f) 0.45f else it.musicVolume,
                  )
                }
              },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = track.title,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = track.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = if (selected) "PLAYING" else if (track.durationSeconds > 0) "${track.durationSeconds / 60}:%02d".format(track.durationSeconds % 60) else "SYNTH",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        SettingSwitchRow(
          title = "Auto-Cycle Broadcast Playlist",
          subtitle = "Rotate automatically through added station music tracks",
          checked = settings.autoCycleMusic,
          testTag = "toggle_auto_cycle_music",
          onCheckedChange = { c -> onUpdateSettings { it.copy(autoCycleMusic = c) } },
        )
        Spacer(Modifier.height(4.dp))
        Text("Music Volume: ${(settings.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(
          value = settings.musicVolume,
          onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } },
          valueRange = 0f..1f,
        )
        Text("TV Jingles & SFX Volume: ${(settings.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(
          value = settings.sfxVolume,
          onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } },
          valueRange = 0f..1f,
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text("Accessibility Settings", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text("Text Size Scale: ${(settings.textScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(
          value = settings.textScale,
          onValueChange = { v -> onUpdateSettings { it.copy(textScale = v) } },
          valueRange = 0.85f..1.35f,
        )

        SettingSwitchRow(
          title = "Instant Character Travel",
          subtitle = "Skip elevator & corridor walking and enter rooms immediately",
          checked = settings.instantTravel,
          testTag = "toggle_instant_travel",
          onCheckedChange = { c -> onUpdateSettings { it.copy(instantTravel = c) } },
        )
        SettingSwitchRow(
          title = "Pause During Management",
          subtitle = "Automatically pause the clock while inside rooms & scheduler",
          checked = settings.pauseDuringManagement,
          testTag = "toggle_pause_management",
          onCheckedChange = { c -> onUpdateSettings { it.copy(pauseDuringManagement = c) } },
        )
        SettingSwitchRow(
          title = "Reduced Motion Mode",
          subtitle = "Disable flashing antenna waves & smooth-step transitions",
          checked = settings.reducedMotion,
          testTag = "toggle_reduced_motion",
          onCheckedChange = { c -> onUpdateSettings { it.copy(reducedMotion = c) } },
        )
        SettingSwitchRow(
          title = "High-Contrast Interface",
          subtitle = "Switch to high-visibility black, yellow, and white palette",
          checked = settings.highContrastMode,
          testTag = "toggle_high_contrast",
          onCheckedChange = { c -> onUpdateSettings { it.copy(highContrastMode = c) } },
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text("Save Games & New Game", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          if (inActiveGame) {
            Button(
              onClick = {
                onSaveSlot("slot_1", "Manual Slot 1")
                feedbackText = "Saved to Manual Slot 1."
              },
              modifier = Modifier.weight(1f).height(48.dp).testTag("save_slot_1_button"),
            ) {
              Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Save Slot 1")
            }
            Button(
              onClick = {
                onSaveSlot("slot_2", "Manual Slot 2")
                feedbackText = "Saved to Manual Slot 2."
              },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Save Slot 2")
            }
          }
          OutlinedButton(
            onClick = {
              onNewGame()
              feedbackText = "Started fresh game."
            },
            modifier = Modifier.weight(1f).height(48.dp).testTag("menu_new_game_button"),
          ) {
            Text("New Game")
          }
        }

        Spacer(Modifier.height(10.dp))
        if (saveSlots.isEmpty()) {
          Text("No local save files yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          val fmt = remember { SimpleDateFormat("MMM dd HH:mm", Locale.US) }
          saveSlots.forEach { slot ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
              Row(
                modifier = Modifier.padding(10.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(slot.label, style = MaterialTheme.typography.titleSmall)
                  Text(
                    "${slot.clockSummary} · $${slot.cash} · ${fmt.format(Date(slot.savedAtMillis))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row {
                  Button(
                    onClick = { onLoadSlot(slot.slotId) },
                    modifier = Modifier.height(44.dp),
                  ) {
                    Text("Load")
                  }
                  if (slot.slotId != "autosave") {
                    IconButton(onClick = { onDeleteSlot(slot.slotId) }) {
                      Icon(Icons.Default.Delete, contentDescription = "Delete Save")
                    }
                  }
                }
              }
            }
          }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text("Import / Export Save (JSON)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          if (inActiveGame) {
            OutlinedButton(
              onClick = { exportFileLauncher.launch("primetime95_save.json") },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Export File")
            }
            OutlinedButton(
              onClick = {
                clipboard.setText(AnnotatedString(onExportJson()))
                feedbackText = "Save JSON copied to clipboard."
              },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Text("Copy JSON")
            }
          }
          OutlinedButton(
            onClick = { importFileLauncher.launch(arrayOf("application/json", "*/*")) },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Import File")
          }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = importPasteText,
          onValueChange = { importPasteText = it },
          label = { Text("Or paste exported Save JSON here") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Button(
          onClick = {
            if (onImportJson(importPasteText)) {
              feedbackText = "Save JSON imported successfully!"
              importPasteText = ""
            } else {
              feedbackText = "Could not parse Save JSON."
            }
          },
          enabled = importPasteText.isNotBlank(),
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Import Pasted JSON")
        }

        if (inActiveGame) {
          HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
          Text("Developer Tools", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.height(6.dp))
          OutlinedButton(
            onClick = onOpenDiagnostics,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("system_open_diagnostics_button"),
          ) {
            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Developer Diagnostics & Audit")
          }
        }
      }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
