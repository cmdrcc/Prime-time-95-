package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.assets.AssetManifest
import com.example.sim.model.AdContract
import com.example.sim.model.ContractDifficulty
import com.example.sim.model.GameState
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RoomId

@Composable
fun DistributorScreen(
  gameState: GameState,
  onBuyProgramme: (String) -> Unit,
  onClose: () -> Unit,
) {
  val isOpen = RoomId.DISTRIBUTOR.isOpenAt(gameState.time.hour)
  var selectedGenre by remember { mutableStateOf<ProgrammeGenre?>(null) }

  val filtered = remember(gameState.distributorInventory, selectedGenre) {
    gameState.distributorInventory.filter { selectedGenre == null || it.genre == selectedGenre }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "2F · Film & TV Rights Distributor",
      subtitle = "Buy broadcast rights into your Tape Archive (${gameState.archive.size}/${gameState.infrastructure.archiveCapacity}). Inventory rotates daily.",
      isOpen = isOpen,
      hoursText = RoomId.DISTRIBUTOR.hoursText(),
      roomId = RoomId.DISTRIBUTOR,
      onClose = onClose,
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = selectedGenre == null,
        onClick = { selectedGenre = null },
        label = { Text("All (${gameState.distributorInventory.size})") },
      )
      ProgrammeGenre.entries.forEach { g ->
        FilterChip(
          selected = selectedGenre == g,
          onClick = { selectedGenre = if (selectedGenre == g) null else g },
          label = { Text(g.label) },
        )
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(filtered, key = { it.id }) { prog ->
        val topDemo = prog.demographicAppeal.maxByOrNull { it.value }?.key
        val canAfford = gameState.cash >= prog.purchasePrice
        val coverRes = AssetManifest.vhsCoverFor(prog.genre, prog.title)
        val genreIconRes = AssetManifest.genreIconFor(prog.genre, prog.title)

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              painter = painterResource(id = coverRes),
              contentDescription = "${prog.title} VHS cover artwork",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(width = 64.dp, height = 84.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, Color(prog.genre.colorHex), RoundedCornerShape(6.dp)),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                      painter = painterResource(id = genreIconRes),
                      contentDescription = prog.genre.label,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("${prog.title} (${prog.productionYear})", style = MaterialTheme.typography.titleSmall)
                  }
                  Text(
                    text = "${prog.genre.label} · ${prog.durationHours}h · ${prog.ageRating.code} · ${prog.remainingRights} runs",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(prog.genre.colorHex),
                  )
                }
                Button(
                  onClick = { onBuyProgramme(prog.id) },
                  enabled = isOpen && canAfford,
                  modifier = Modifier.height(48.dp).testTag("buy_prog_${prog.id}"),
                ) {
                  Text("$${prog.purchasePrice}")
                }
              }
              Spacer(Modifier.height(4.dp))
              Text(prog.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Quality ${prog.quality} · Pop ${prog.popularity} · Appeal: ${topDemo?.label ?: "General"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
          }
        }
      }
      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

@Composable
fun AdvertisingScreen(
  gameState: GameState,
  onAcceptContract: (String) -> Unit,
  onClose: () -> Unit,
) {
  val isOpen = RoomId.ADVERTISING_AGENCY.isOpenAt(gameState.time.hour)
  var tabIndex by remember { mutableIntStateOf(0) }
  var difficultyFilter by remember { mutableStateOf<ContractDifficulty?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "3F · Advertising Agency",
      subtitle = "Sign commercial contracts. Spots count when aired broadcasts meet the minimum viewers!",
      isOpen = isOpen,
      hoursText = RoomId.ADVERTISING_AGENCY.hoursText(),
      roomId = RoomId.ADVERTISING_AGENCY,
      onClose = onClose,
    )

    TabRow(selectedTabIndex = tabIndex) {
      Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Available (${gameState.availableContracts.size})") }, modifier = Modifier.testTag("ads_tab_available"))
      Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Active (${gameState.activeContracts.size})") }, modifier = Modifier.testTag("ads_tab_active"))
      Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Done (${gameState.completedContracts.size})") }, modifier = Modifier.testTag("ads_tab_completed"))
      Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Failed (${gameState.failedContracts.size})") }, modifier = Modifier.testTag("ads_tab_failed"))
    }

    if (tabIndex == 0) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(selected = difficultyFilter == null, onClick = { difficultyFilter = null }, label = { Text("All Tiers") })
        ContractDifficulty.entries.forEach { diff ->
          FilterChip(
            selected = difficultyFilter == diff,
            onClick = { difficultyFilter = if (difficultyFilter == diff) null else diff },
            label = { Text(diff.label) },
          )
        }
      }
    }

    val list: List<AdContract> = when (tabIndex) {
      0 -> gameState.availableContracts.filter { difficultyFilter == null || it.difficulty == difficultyFilter }
      1 -> gameState.activeContracts
      2 -> gameState.completedContracts.reversed()
      else -> gameState.failedContracts.reversed()
    }

    LazyColumn(
      modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (list.isEmpty()) {
        item {
          Text(
            text = "No contracts in this tab yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
      items(list, key = { it.id }) { c ->
        val hoursLeft = if (tabIndex == 1) (c.deadlineTotalHours - gameState.time.totalHoursElapsed).coerceAtLeast(0) else c.durationHoursLimit
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(id = R.drawable.ui_ad_folder),
              contentDescription = "Advertising contract folder",
              modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${c.clientName} — ${c.productTitle}", style = MaterialTheme.typography.titleSmall)
                  Text("\"${c.tagline}\" · ${c.difficulty.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (tabIndex == 0) {
                  Button(
                    onClick = { onAcceptContract(c.id) },
                    enabled = isOpen && gameState.activeContracts.size < 6,
                    modifier = Modifier.height(48.dp).testTag("accept_contract_${c.id}"),
                  ) {
                    Text("Sign Deal")
                  }
                }
              }
              Spacer(Modifier.height(6.dp))
              Text(
                text = "Min Viewers: %,d · Spots: ${c.completedBroadcasts}/${c.requiredBroadcasts} · Window: ${hoursLeft}h".format(c.minViewers),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Payout: +$${c.totalPayment} · Fail Penalty: -$${c.failurePenalty} · Target: ${c.requiredDemographic?.label ?: "Any Audience"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
          }
        }
      }
      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

@Composable
fun RoomHeader(
  title: String,
  subtitle: String,
  isOpen: Boolean,
  hoursText: String,
  roomId: RoomId? = null,
  onClose: () -> Unit,
) {
  Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
    Column(modifier = Modifier.fillMaxWidth()) {
      if (roomId != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
        ) {
          Image(
            painter = painterResource(id = AssetManifest.roomBackgroundFor(roomId)),
            contentDescription = "${roomId.title} room backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.78f))
                )
              )
          )
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 2)
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_room_button")) {
              Icon(Icons.Default.Close, contentDescription = "Return to Tower", tint = Color.White)
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          IconButton(onClick = onClose, modifier = Modifier.testTag("close_room_button")) {
            Icon(Icons.Default.Close, contentDescription = "Return to Tower")
          }
        }
      }

      if (!isOpen) {
        Surface(
          color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(6.dp))
            Text(
              text = "CLOSED FOR BUSINESS ($hoursText). Advance time until morning to sign new deals!",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}
