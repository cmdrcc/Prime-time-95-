package com.example.persistence

import android.content.Context
import com.example.sim.model.AccessibilitySettings
import com.example.sim.model.GameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

data class SaveSlotMeta(
  val slotId: String,
  val label: String,
  val savedAtMillis: Long,
  val clockSummary: String,
  val cash: Int,
  val stationName: String,
)

data class SaveBundle(
  val meta: SaveSlotMeta,
  val state: GameState,
)

class SaveRepository(private val context: Context) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val bundleAdapter = moshi.adapter(SaveBundle::class.java)
  private val stateAdapter = moshi.adapter(GameState::class.java)
  private val settingsAdapter = moshi.adapter(AccessibilitySettings::class.java)

  private val savesDir: File
    get() = File(context.filesDir, "pt95_saves").apply { if (!exists()) mkdirs() }

  private val settingsFile: File
    get() = File(savesDir, "accessibility_settings.json")

  fun saveToSlot(slotId: String, label: String, state: GameState): SaveSlotMeta {
    val meta = SaveSlotMeta(
      slotId = slotId,
      label = label,
      savedAtMillis = System.currentTimeMillis(),
      clockSummary = state.time.formattedClock(),
      cash = state.cash,
      stationName = state.stationName,
    )
    val json = bundleAdapter.toJson(SaveBundle(meta, state))
    File(savesDir, "$slotId.json").writeText(json)
    return meta
  }

  fun autosave(state: GameState): SaveSlotMeta {
    return saveToSlot("autosave", "Autosave", state)
  }

  fun loadSlot(slotId: String): SaveBundle? {
    val file = File(savesDir, "$slotId.json")
    if (!file.exists()) return null
    val bundle = runCatching { bundleAdapter.fromJson(file.readText()) }.getOrNull() ?: return null
    return bundle.copy(state = normalizeLoadedState(bundle.state))
  }

  fun listSlots(): List<SaveSlotMeta> {
    val files = savesDir.listFiles { _, name ->
      name.endsWith(".json") && name != "accessibility_settings.json"
    } ?: return emptyList()
    return files.mapNotNull { file ->
      runCatching { bundleAdapter.fromJson(file.readText())?.meta }.getOrNull()
    }.sortedByDescending { it.savedAtMillis }
  }

  fun deleteSlot(slotId: String) {
    File(savesDir, "$slotId.json").delete()
  }

  fun exportStateJson(state: GameState): String {
    return stateAdapter.toJson(state)
  }

  fun importStateJson(json: String): GameState? {
    return runCatching {
      val trimmed = json.trim()
      // Support both raw GameState JSON and SaveBundle JSON
      val raw = if (trimmed.contains("\"meta\"") && trimmed.contains("\"state\"")) {
        bundleAdapter.fromJson(trimmed)?.state
      } else {
        stateAdapter.fromJson(trimmed)
      }
      raw?.let { normalizeLoadedState(it) }
    }.getOrNull()
  }

  private fun normalizeLoadedState(state: GameState): GameState {
    val validSchedule = if (state.schedule.size == 168) {
      state.schedule
    } else {
      val byKey = state.schedule.associateBy { it.day to it.hour }
      buildList {
        for (day in com.example.sim.model.DayOfWeek.entries) {
          for (hour in 0..23) {
            add(byKey[day to hour] ?: com.example.sim.model.ScheduleSlot(day = day, hour = hour))
          }
        }
      }
    }
    val safeArchive = state.archive.map {
      it.copy(
        remainingRights = it.remainingRights.coerceAtLeast(0),
        repetitionFatigue = it.repetitionFatigue.coerceIn(0, 100),
      )
    }
    return state.copy(
      saveVersion = 2,
      reputation = state.reputation.coerceIn(1, 100),
      archive = safeArchive,
      schedule = validSchedule,
    )
  }

  fun saveAccessibilitySettings(settings: AccessibilitySettings) {
    runCatching {
      settingsFile.writeText(settingsAdapter.toJson(settings))
    }
  }

  fun loadAccessibilitySettings(): AccessibilitySettings {
    if (!settingsFile.exists()) return AccessibilitySettings()
    return runCatching {
      settingsAdapter.fromJson(settingsFile.readText())
    }.getOrNull() ?: AccessibilitySettings()
  }
}
