package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sim.model.GameState
import com.example.sim.model.RoomId
import com.example.sim.model.SimSpeed

@Composable
fun StationHudBar(
  gameState: GameState,
  activeRoom: RoomId?,
  activeTrackTitle: String = "Sign Off",
  isMusicMuted: Boolean = false,
  onSetSpeed: (SimSpeed) -> Unit,
  onSkipOneHour: () -> Unit,
  onOpenSchedule: () -> Unit,
  onOpenRatings: () -> Unit,
  onNextMusicTrack: () -> Unit = {},
  onOpenSystemMenu: () -> Unit,
  onBackToTower: () -> Unit,
) {
  val currentSlot = gameState.schedule.find {
    it.day == gameState.time.day && it.hour == gameState.time.hour
  }
  val currentProg = currentSlot?.programmeId?.let { pid ->
    gameState.archive.find { it.id == pid }
  }

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Prominent Spendable Cash Badge
        Surface(
          color = if (gameState.cash >= 0) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
          else MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.testTag("hud_cash_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Default.AttachMoney,
              contentDescription = "Spendable Cash",
              tint = if (gameState.cash >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "%,d".format(gameState.cash),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = if (gameState.cash >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
            )
          }
        }

        // Clock & Date
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = gameState.time.formattedClock(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("hud_clock_text"),
          )
          Text(
            text = "Rep ${gameState.reputation} · Reach ${gameState.infrastructure.coveragePercent}% · Ads ${gameState.activeContracts.size}/6",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onOpenSystemMenu,
          modifier = Modifier.size(48.dp).testTag("hud_menu_button"),
        ) {
          Icon(Icons.Default.Menu, contentDescription = "System Menu")
        }
      }

      Spacer(Modifier.height(4.dp))

      // Second Row: Speed Controls + Quick Actions + On-Air Status
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SimSpeed.entries.forEach { spd ->
          val selected = gameState.time.speed == spd
          Surface(
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
              .height(36.dp)
              .testTag("speed_${spd.name.lowercase()}")
              .clickable { onSetSpeed(spd) },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (spd == SimSpeed.PAUSED) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = spd.label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(2.dp))
              Text(
                text = spd.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier
            .height(36.dp)
            .testTag("skip_hour_button")
            .clickable { onSkipOneHour() },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.FastForward, contentDescription = "Advance 1 Hour", modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text("+1h", style = MaterialTheme.typography.labelSmall)
          }
        }

        if (activeRoom != null) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
              .height(36.dp)
              .testTag("back_to_tower_button")
              .clickable { onBackToTower() },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Tower View", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier
            .height(36.dp)
            .testTag("hud_schedule_button")
            .clickable { onOpenSchedule() },
        ) {
          Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CalendarMonth, contentDescription = "Schedule", modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Schedule", style = MaterialTheme.typography.labelSmall)
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier
            .height(36.dp)
            .testTag("hud_ratings_button")
            .clickable { onOpenRatings() },
        ) {
          Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.BarChart, contentDescription = "Ratings Graph", modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Ratings", style = MaterialTheme.typography.labelSmall)
          }
        }

        Surface(
          color = if (isMusicMuted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier
            .height(36.dp)
            .testTag("hud_music_chip")
            .clickable { onNextMusicTrack() },
        ) {
          Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.MusicNote, contentDescription = "Switch Station Music", modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
              text = if (isMusicMuted) "Muted" else activeTrackTitle,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
            )
          }
        }
      }

      Spacer(Modifier.height(4.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
          .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "ON AIR: ",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = currentProg?.title ?: "Off-Air Test Pattern (Schedule shows in 6F!)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.tertiary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}
