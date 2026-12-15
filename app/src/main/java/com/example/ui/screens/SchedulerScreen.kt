package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.assets.AssetManifest
import com.example.sim.engine.SimulationEngine
import com.example.sim.model.DayOfWeek
import com.example.sim.model.GameState
import kotlin.math.roundToInt

private sealed interface TraySelection {
  data class Tape(val programmeId: String) : TraySelection
  data class AdSpot(val contractId: String) : TraySelection
  data class MoveProg(val fromDay: DayOfWeek, val fromHour: Int, val title: String) : TraySelection
}

@Composable
fun SchedulerScreen(
  gameState: GameState,
  predictSlotViewers: (DayOfWeek, Int) -> Int = { day, hour ->
    SimulationEngine.predictSlotViewers(gameState, day, hour)
  },
  onScheduleProgramme: (DayOfWeek, Int, String) -> Unit,
  onClearProgramme: (DayOfWeek, Int) -> Unit,
  onScheduleAd: (DayOfWeek, Int, String?) -> Unit,
  onMoveProgramme: (DayOfWeek, Int, DayOfWeek, Int) -> Unit,
  onCopyDay: (DayOfWeek, DayOfWeek) -> Unit,
  onClose: () -> Unit,
) {
  var selectedDay by remember { mutableStateOf(gameState.time.day) }
  var traySelection by remember { mutableStateOf<TraySelection?>(null) }
  var showCopyDialog by remember { mutableStateOf(false) }
  var showArchiveTrayTab by remember { mutableStateOf(true) } // true = Programmes, false = Ads

  // Drag-and-Drop tracking across hour row bounds (plain map prevents snapshot writes during layout)
  val slotBounds = remember { mutableMapOf<Int, Rect>() }
  var draggingProgId by remember { mutableStateOf<String?>(null) }
  var draggingLabel by remember { mutableStateOf("") }
  var dragRootPos by remember { mutableStateOf(Offset.Zero) }
  var rootOrigin by remember { mutableStateOf(Offset.Zero) }
  var hoveredSlotHour by remember { mutableStateOf<Int?>(null) }

  LaunchedEffect(selectedDay) {
    slotBounds.clear()
    hoveredSlotHour = null
    draggingProgId = null
  }

  val daySlots = remember(gameState.schedule, selectedDay) {
    gameState.schedule.filter { it.day == selectedDay }.sortedBy { it.hour }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .onGloballyPositioned { coords ->
        if (coords.isAttached) {
          rootOrigin = coords.boundsInRoot().topLeft
        }
      }
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Header Bar
      Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("6F · 7-Day Broadcast Scheduler", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              Text(
                text = when (val sel = traySelection) {
                  is TraySelection.Tape -> "Tap an hour below (or drag tape) to schedule!"
                  is TraySelection.AdSpot -> "Tap an AD slot below to assign commercial!"
                  is TraySelection.MoveProg -> "Tap destination hour to move '${sel.title}'"
                  null -> "Long-press & drag a tape, or tap-to-select then tap an hour."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
            IconButton(onClick = { showCopyDialog = true }, modifier = Modifier.testTag("copy_day_button")) {
              Icon(Icons.Default.ContentCopy, contentDescription = "Copy Day Schedule")
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_room_button")) {
              Icon(Icons.Default.Close, contentDescription = "Close Scheduler")
            }
          }

          // 7-Day Tabs
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            DayOfWeek.entries.forEach { d ->
              FilterChip(
                selected = selectedDay == d,
                onClick = { selectedDay = d },
                label = {
                  Text(if (d == gameState.time.day) "${d.shortLabel}*" else d.shortLabel)
                },
                modifier = Modifier.testTag("sched_day_${d.shortLabel.lowercase()}"),
              )
            }
          }
        }
      }

      // 24-Hour Schedule List
      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 6.dp)
          .testTag("sched_lazy_list"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(daySlots, key = { "${it.day.name}_${it.hour}" }) { slot ->
          val prog = slot.programmeId?.let { pid -> gameState.archive.find { it.id == pid } }
          val ad = slot.adContractId?.let { cid -> gameState.activeContracts.find { it.id == cid } }
          val isContinuation = prog != null && slot.programmeBlockStartHour != null && slot.programmeBlockStartHour != slot.hour
          val isCurrentHour = selectedDay == gameState.time.day && slot.hour == gameState.time.hour
          val expectedViewers = remember(
            slot,
            prog,
            gameState.reputation,
            gameState.infrastructure.coveragePercent,
            gameState.rivals,
            gameState.newsStories,
            gameState.archive,
            gameState.time.totalHoursElapsed,
          ) {
            SimulationEngine.predictSlotViewers(gameState, selectedDay, slot.hour)
          }
          val isDropHovered = draggingProgId != null && hoveredSlotHour == slot.hour

          Card(
            colors = CardDefaults.cardColors(
              containerColor = when {
                isDropHovered -> MaterialTheme.colorScheme.primaryContainer
                isCurrentHour -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surface
              }
            ),
            border = if (isDropHovered || isCurrentHour) {
              BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            } else null,
            modifier = Modifier
              .fillMaxWidth()
              .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                  slotBounds[slot.hour] = coords.boundsInRoot()
                }
              }
              .testTag("sched_slot_${slot.hour}")
              .clickable {
                when (val sel = traySelection) {
                  is TraySelection.Tape -> {
                    onScheduleProgramme(selectedDay, slot.hour, sel.programmeId)
                    traySelection = null
                  }
                  is TraySelection.AdSpot -> {
                    onScheduleAd(selectedDay, slot.hour, sel.contractId)
                    traySelection = null
                  }
                  is TraySelection.MoveProg -> {
                    onMoveProgramme(sel.fromDay, sel.fromHour, selectedDay, slot.hour)
                    traySelection = null
                  }
                  null -> {}
                }
              },
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              // Hour column
              Column(modifier = Modifier.width(66.dp)) {
                Text(
                  text = gameState.time.formattedHour(slot.hour),
                  style = MaterialTheme.typography.labelMedium,
                  color = if (isCurrentHour) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (prog != null) {
                  Text(
                    text = "Est ${"%,dk".format((expectedViewers / 1000).coerceAtLeast(1))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                  )
                }
              }

              // Programme & Ad Slots
              Column(modifier = Modifier.weight(1f)) {
                if (prog == null) {
                  Text(
                    text = if (traySelection is TraySelection.Tape || traySelection is TraySelection.MoveProg) {
                      "[ Tap here to assign programme ]"
                    } else {
                      "— Empty Programme Slot —"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else if (isContinuation) {
                  Text(
                    text = "↳ (Continued) ${prog.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(prog.genre.colorHex),
                    fontWeight = FontWeight.SemiBold,
                  )
                } else {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                      color = Color(prog.genre.colorHex).copy(alpha = 0.25f),
                      shape = RoundedCornerShape(4.dp),
                    ) {
                      Text(
                        text = "${prog.genre.label} · ${prog.durationHours}h · ${prog.ageRating.code}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(prog.genre.colorHex),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                      )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = prog.title,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  Text(
                    text = "Pop ${prog.popularity} · Fresh ${prog.freshness}% · Rights ${prog.remainingRights} · Exp ${"%,d".format(expectedViewers)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Spacer(Modifier.height(4.dp))

                // Commercial Slot row
                val canInteractAd = traySelection is TraySelection.AdSpot || (ad != null && traySelection == null)
                Surface(
                  color = if (ad != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(6.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ad_slot_${slot.hour}")
                    .then(
                      if (canInteractAd) {
                        Modifier.clickable {
                          when (val sel = traySelection) {
                            is TraySelection.AdSpot -> {
                              onScheduleAd(selectedDay, slot.hour, sel.contractId)
                              traySelection = null
                            }
                            else -> if (ad != null) onScheduleAd(selectedDay, slot.hour, null)
                          }
                        }
                      } else {
                        Modifier
                      }
                    ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = if (ad != null) {
                        "AD: ${ad.clientName} (Min ${"%,d".format(ad.minViewers)} · ${ad.completedBroadcasts}/${ad.requiredBroadcasts})"
                      } else if (traySelection is TraySelection.AdSpot) {
                        "[ Tap to place commercial spot ]"
                      } else {
                        "AD: Empty commercial slot"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = if (ad != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    if (ad != null) {
                      Text("Clear", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                  }
                }
              }

              // Move / Clear buttons for programme (48dp touch targets)
              if (prog != null && !isContinuation) {
                IconButton(
                  onClick = {
                    traySelection = TraySelection.MoveProg(selectedDay, slot.hour, prog.title)
                  },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("move_slot_${slot.hour}"),
                ) {
                  Icon(Icons.Default.SwapVert, contentDescription = "Move Programme", modifier = Modifier.size(18.dp))
                }
                IconButton(
                  onClick = { onClearProgramme(selectedDay, slot.hour) },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("clear_slot_${slot.hour}"),
                ) {
                  Icon(Icons.Default.Delete, contentDescription = "Remove Programme", modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }

      // Bottom Archive / Active Ad Tray (Supports both Drag-and-Drop and Tap-to-Select!)
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = showArchiveTrayTab,
              onClick = { showArchiveTrayTab = true },
              label = { Text("Tape Archive (${gameState.archive.size})") },
              modifier = Modifier.testTag("tray_tapes_tab"),
            )
            FilterChip(
              selected = !showArchiveTrayTab,
              onClick = { showArchiveTrayTab = false },
              label = { Text("Active Ads (${gameState.activeContracts.size})") },
              modifier = Modifier.testTag("tray_ads_tab"),
            )
            if (traySelection != null) {
              TextButton(onClick = { traySelection = null }) {
                Text("Cancel")
              }
            }
          }

          Spacer(Modifier.height(6.dp))

          if (showArchiveTrayTab) {
            if (gameState.archive.isEmpty()) {
              Text(
                "No tapes in archive! Visit the Distributor (2F) to license programmes.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(8.dp),
              )
            } else {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                gameState.archive.forEach { prog ->
                  key(prog.id) {
                    val isSelected = (traySelection as? TraySelection.Tape)?.programmeId == prog.id
                    var chipOrigin by remember(prog.id) { mutableStateOf(Offset.Zero) }
                    Surface(
                      color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                      shape = RoundedCornerShape(8.dp),
                      border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color(prog.genre.colorHex),
                      ),
                      modifier = Modifier
                        .width(176.dp)
                        .testTag("tape_chip_${prog.id}")
                        .onGloballyPositioned { coords ->
                          if (coords.isAttached) {
                            chipOrigin = coords.boundsInRoot().topLeft
                          }
                        }
                        .pointerInput(prog.id, selectedDay) {
                          detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                              draggingProgId = prog.id
                              draggingLabel = prog.title
                              dragRootPos = chipOrigin + startOffset
                              hoveredSlotHour = slotBounds.entries.firstOrNull { it.value.contains(dragRootPos) }?.key
                            },
                            onDrag = { change, dragAmount ->
                              change.consume()
                              dragRootPos += dragAmount
                              hoveredSlotHour = slotBounds.entries.firstOrNull { it.value.contains(dragRootPos) }?.key
                            },
                            onDragEnd = {
                              val hitHour = hoveredSlotHour ?: slotBounds.entries.firstOrNull { it.value.contains(dragRootPos) }?.key
                              if (hitHour != null) {
                                onScheduleProgramme(selectedDay, hitHour, prog.id)
                              }
                              draggingProgId = null
                              hoveredSlotHour = null
                            },
                            onDragCancel = {
                              draggingProgId = null
                              hoveredSlotHour = null
                            },
                          )
                        }
                        .clickable {
                          traySelection = if (isSelected) null else TraySelection.Tape(prog.id)
                        },
                    ) {
                      Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                          painter = painterResource(id = AssetManifest.vhsCoverFor(prog.genre, prog.title)),
                          contentDescription = prog.title,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.size(width = 34.dp, height = 44.dp).clip(RoundedCornerShape(4.dp)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = prog.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = "${prog.genre.label} · ${prog.durationHours}h · ${prog.ageRating.code}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(prog.genre.colorHex),
                          )
                          Text(
                            text = "Q:${prog.quality} P:${prog.popularity} · ${prog.remainingRights} runs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          } else {
            if (gameState.activeContracts.isEmpty()) {
              Text(
                "No active ad contracts! Visit the Advertising Agency (3F) to sign deals.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(8.dp),
              )
            } else {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                gameState.activeContracts.forEach { ad ->
                  key(ad.id) {
                    val isSelected = (traySelection as? TraySelection.AdSpot)?.contractId == ad.id
                    Surface(
                      color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                      shape = RoundedCornerShape(8.dp),
                      border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                      ),
                      modifier = Modifier
                        .width(190.dp)
                        .testTag("ad_chip_${ad.id}")
                        .clickable {
                          traySelection = if (isSelected) null else TraySelection.AdSpot(ad.id)
                        },
                    ) {
                      Column(modifier = Modifier.padding(8.dp)) {
                        Text(ad.clientName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                          "Min ${"%,d".format(ad.minViewers)} · ${ad.completedBroadcasts}/${ad.requiredBroadcasts} spots",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                          "+$${ad.totalPayment} · ${ad.requiredDemographic?.label ?: "Any Demo"}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Floating drag-and-drop badge
    if (draggingProgId != null) {
      val localOffset = dragRootPos - rootOrigin
      Surface(
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(8.dp),
        shadowElevation = 8.dp,
        modifier = Modifier.offset {
          IntOffset((localOffset.x - 60f).roundToInt(), (localOffset.y - 36f).roundToInt())
        },
      ) {
        Text(
          text = "Drop: $draggingLabel",
          color = MaterialTheme.colorScheme.onPrimary,
          style = MaterialTheme.typography.labelMedium,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }

  if (showCopyDialog) {
    AlertDialog(
      onDismissRequest = { showCopyDialog = false },
      title = { Text("Copy ${selectedDay.fullLabel} Lineup To...") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          DayOfWeek.entries.filter { it != selectedDay }.forEach { target ->
            OutlinedButton(
              onClick = {
                onCopyDay(selectedDay, target)
                showCopyDialog = false
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("copy_target_${target.shortLabel.lowercase()}"),
            ) {
              Text("Copy to ${target.fullLabel}")
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCopyDialog = false }) { Text("Done") }
      },
    )
  }
}
