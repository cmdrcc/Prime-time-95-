package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sim.model.AudienceSnapshot
import com.example.sim.model.GameState
import com.example.sim.model.RoomId

@Composable
fun RatingsAndRivalsScreen(
  gameState: GameState,
  onClose: () -> Unit,
) {
  val history = gameState.ratingsHistory.takeLast(24)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "8F · Ratings Lab & Competitor Offices",
      subtitle = "1,000,000-viewer market telemetry: Actual vs Predicted vs Ad Target, plus Channels 4 & 9.",
      isOpen = true,
      hoursText = "Open 24 Hours",
      roomId = RoomId.COMPETITOR_OFFICES,
      onClose = onClose,
    )

    LazyColumn(
      modifier = Modifier.weight(1f).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Ratings Graph Card
      item {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text("Hourly Viewership Graph (Last ${history.size} Broadcasts)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("● Actual", style = MaterialTheme.typography.labelSmall, color = Color(0xFF39FF88))
              Text("--- Predicted", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB000))
              Text("■ Ad Min Required", style = MaterialTheme.typography.labelSmall, color = Color(0xFFEF4444))
            }
            Spacer(Modifier.height(8.dp))
            if (history.isEmpty()) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(160.dp),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.Center,
                ) {
                  Text(
                    "No broadcast hours completed yet. Advance the clock (+1h or Play) to populate ratings telemetry!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            } else {
              RatingsHistoryGraph(
                snapshots = history,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(190.dp)
                  .testTag("ratings_graph_canvas"),
              )
            }
          }
        }
      }

      // Rival Stations Comparison
      item {
        Text("Competing Regional Stations", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
      }
      items(gameState.rivals, key = { it.id }) { rival ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${rival.name} (Ch. ${rival.channelNumber})", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "%,d viewers".format(rival.lastHourViewers),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text("${rival.personality.label} — ${rival.personality.motto}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Cash: $${"%,d".format(rival.cash)} · Rep: ${rival.reputation} · Reach: ${rival.coveragePercent}% · Last Show: ${rival.lastShowTitle}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.tertiary,
            )
            Text(
              text = "Active Ads: ${rival.activeContracts.size} · Completed: ${rival.completedContractsCount} · Failed: ${rival.failedContractsCount}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Historical Ratings Table
      item {
        Text("Historical Broadcast Ratings (${gameState.ratingsHistory.size} hrs)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
      }
      items(gameState.ratingsHistory.reversed().take(48), key = { it.totalHour }) { snap ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Column(modifier = Modifier.padding(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${snap.day.shortLabel} ${"%02d:00".format(snap.hour)} · ${snap.playerShowTitle}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
              Text(
                text = "%,d".format(snap.playerViewers),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
            Text(
              text = "Predicted: %,d · Ch.4: %,d · Ch.9: %,d".format(snap.predictedViewers, snap.rival1Viewers, snap.rival2Viewers),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (snap.requiredAdViewers > 0) {
              Text(
                text = "Ad (${snap.adContractClient ?: "Spot"}): Req ${"%,d".format(snap.requiredAdViewers)} — ${if (snap.adMet) "MET!" else "MISSED"}",
                style = MaterialTheme.typography.labelSmall,
                color = if (snap.adMet) Color(0xFF39FF88) else Color(0xFFEF4444),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RatingsHistoryGraph(
  snapshots: List<AudienceSnapshot>,
  modifier: Modifier = Modifier,
) {
  Canvas(
    modifier = modifier
      .background(Color(0xFF0B1120), RoundedCornerShape(8.dp))
      .padding(10.dp)
  ) {
    if (snapshots.isEmpty()) return@Canvas
    val maxVal = snapshots.maxOf {
      maxOf(it.playerViewers, it.predictedViewers, it.requiredAdViewers, 50000)
    }.toFloat()
    val w = size.width
    val h = size.height

    // Horizontal grid lines (25%, 50%, 75%)
    for (i in 1..3) {
      val y = h * (1f - i / 4f)
      drawLine(Color(0xFF1E293B), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
    }

    val count = snapshots.size
    val stepX = if (count <= 1) w else w / (count - 1).toFloat()

    // 1. Required Ad Contract bars / markers
    snapshots.forEachIndexed { idx, snap ->
      if (snap.requiredAdViewers > 0) {
        val x = if (count == 1) w / 2f else idx * stepX
        val yReq = h - (snap.requiredAdViewers / maxVal) * h
        drawLine(
          color = Color(0xFFEF4444).copy(alpha = 0.7f),
          start = Offset((x - 10f).coerceAtLeast(0f), yReq),
          end = Offset((x + 10f).coerceAtMost(w), yReq),
          strokeWidth = 4f,
        )
      }
    }

    // 2. Predicted Viewership dashed amber line
    if (count > 1) {
      val predPath = Path()
      snapshots.forEachIndexed { idx, snap ->
        val x = idx * stepX
        val y = h - (snap.predictedViewers / maxVal) * h
        if (idx == 0) predPath.moveTo(x, y) else predPath.lineTo(x, y)
      }
      drawPath(
        path = predPath,
        color = Color(0xFFFFB000),
        style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
      )
    }

    // 3. Actual Viewership solid CRT green line + dots
    val actualPath = Path()
    snapshots.forEachIndexed { idx, snap ->
      val x = if (count == 1) w / 2f else idx * stepX
      val y = h - (snap.playerViewers / maxVal) * h
      if (idx == 0) actualPath.moveTo(x, y) else actualPath.lineTo(x, y)
      drawCircle(Color(0xFF39FF88), radius = 5f, center = Offset(x, y))
    }
    if (count > 1) {
      drawPath(
        path = actualPath,
        color = Color(0xFF39FF88),
        style = Stroke(width = 3.5f),
      )
    }
  }
}
