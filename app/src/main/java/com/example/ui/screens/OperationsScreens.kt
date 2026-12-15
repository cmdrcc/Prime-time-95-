package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.assets.AssetManifest
import com.example.sim.model.DemographicGroup
import com.example.sim.model.GameState
import com.example.sim.model.LedgerCategory
import com.example.sim.model.ProgrammeGenre
import com.example.sim.model.RoomId

@Composable
fun ExecutiveOfficeScreen(
  gameState: GameState,
  onOpenRoom: (RoomId) -> Unit,
  onOpenSystemMenu: () -> Unit,
  onOpenDiagnostics: () -> Unit = {},
  onClose: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "7F · Executive Office",
      subtitle = "Director ${gameState.directorName} · ${gameState.stationName}",
      isOpen = true,
      hoursText = "Open 24 Hours",
      roomId = RoomId.EXECUTIVE_OFFICE,
      onClose = onClose,
    )

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.padding(12.dp).fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val portraitRes = AssetManifest.directorPortrait.drawableRes
          Image(
            painter = painterResource(id = portraitRes),
            contentDescription = AssetManifest.directorPortrait.description,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(72.dp)
              .clip(CircleShape)
              .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(gameState.stationName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("Cash: $%,d · Reputation: ${gameState.reputation}/100".format(gameState.cash), style = MaterialTheme.typography.bodyMedium)
            Text("Coverage: ${gameState.infrastructure.coveragePercent}% of 1,000,000 Regional Market", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }

      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Last Broadcast Report", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
          Text(gameState.lastBroadcastSummary, style = MaterialTheme.typography.bodyMedium)
        }
      }

      Text("Quick Station Jump", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { onOpenRoom(RoomId.PROGRAMME_ARCHIVE) }, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Schedule (6F)")
        }
        Button(onClick = { onOpenRoom(RoomId.DISTRIBUTOR) }, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Buy Shows (2F)")
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { onOpenRoom(RoomId.ADVERTISING_AGENCY) }, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Ad Agency (3F)")
        }
        Button(onClick = { onOpenRoom(RoomId.FINANCIAL_OFFICE) }, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Cash Ledger (3F)")
        }
      }
      OutlinedButton(onClick = onOpenSystemMenu, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text("Saves, Import/Export & Accessibility")
      }
      OutlinedButton(
        onClick = onOpenDiagnostics,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exec_open_diagnostics_button"),
      ) {
        Text("Developer Diagnostics & Ledger Audit")
      }
      Spacer(Modifier.height(52.dp))
    }
  }
}

@Composable
fun NewsroomScreen(
  gameState: GameState,
  onPurchaseNews: (String) -> Unit,
  onClose: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "4F · Newsroom & Teletype Wire",
      subtitle = "License breaking news stories to broadcast Special Reports and ride market surges!",
      isOpen = true,
      hoursText = "Open 24 Hours",
      roomId = RoomId.NEWSROOM,
      onClose = onClose,
    )

    LazyColumn(
      modifier = Modifier.weight(1f).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(gameState.newsStories, key = { it.id }) { story ->
        val hoursRemaining = (story.expiresAtTotalHour - gameState.time.totalHoursElapsed).coerceAtLeast(0)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Image(
                painter = painterResource(id = R.drawable.ui_news_bulletin),
                contentDescription = "News teletype bulletin",
                modifier = Modifier.size(38.dp).padding(end = 8.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text("[${story.category.uppercase()}] ${story.headline}", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Importance ${story.importance} · Interest ${story.audienceInterest} · Freshness ${story.freshness}% · Expires ${hoursRemaining}h",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Button(
                onClick = { onPurchaseNews(story.id) },
                enabled = !story.purchased && gameState.cash >= story.acquisitionCost,
                modifier = Modifier.height(48.dp).testTag("buy_news_${story.id}"),
              ) {
                Text(if (story.purchased) "Licensed" else "$${story.acquisitionCost}")
              }
            }
            Spacer(Modifier.height(4.dp))
            Text(story.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (story.marketBoostPercent > 0) {
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Market Trend: +${story.marketBoostPercent}% boost for ${story.boostedGenre?.label ?: "All Shows"} / ${story.boostedDemographic?.label ?: "All Viewers"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ProductionStudioScreen(
  gameState: GameState,
  onCommission: (String, ProgrammeGenre, Int, DemographicGroup, Int) -> Unit,
  onClose: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var genre by remember { mutableStateOf(ProgrammeGenre.SITCOM) }
  var budgetTier by remember { mutableIntStateOf(2) }
  var demographic by remember { mutableStateOf(DemographicGroup.YOUNG_ADULTS) }
  var duration by remember { mutableIntStateOf(1) }

  val estCost = when (budgetTier) {
    1 -> 3500 * duration
    2 -> 6800 * duration
    else -> 11500 * duration
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "5F · Production Soundstage",
      subtitle = "Commission original KTVX-95 programmes (12 broadcast rights, zero licensing fees afterward!).",
      isOpen = true,
      hoursText = "Open 24 Hours",
      roomId = RoomId.PRODUCTION_STUDIO,
      onClose = onClose,
    )

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Greenlight New Original Show", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Show Title (e.g., Late Night Synth)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("studio_title_input"),
          )

          Text("Genre", style = MaterialTheme.typography.labelMedium)
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(ProgrammeGenre.SITCOM, ProgrammeGenre.SERIES, ProgrammeGenre.DOCUMENTARY, ProgrammeGenre.GAME_SHOW, ProgrammeGenre.CARTOON, ProgrammeGenre.MOVIE)
              .forEach { g ->
                FilterChip(selected = genre == g, onClick = { genre = g }, label = { Text(g.label) })
              }
          }

          Text("Target Demographic", style = MaterialTheme.typography.labelMedium)
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DemographicGroup.entries.forEach { d ->
              FilterChip(selected = demographic == d, onClick = { demographic = d }, label = { Text(d.label) })
            }
          }

          Text("Budget & Production Quality", style = MaterialTheme.typography.labelMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "Indie ($3.5k/h)", 2 to "Standard ($6.8k/h)", 3 to "Prestige ($11.5k/h)").forEach { (tier, label) ->
              FilterChip(selected = budgetTier == tier, onClick = { budgetTier = tier }, label = { Text(label) })
            }
          }

          Text("Duration", style = MaterialTheme.typography.labelMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1, 2, 3).forEach { hrs ->
              FilterChip(selected = duration == hrs, onClick = { duration = hrs }, label = { Text("${hrs}h") })
            }
          }

          Button(
            onClick = {
              onCommission(title, genre, budgetTier, demographic, duration)
              title = ""
            },
            enabled = gameState.cash >= estCost,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("commission_show_button"),
          ) {
            Text("Start Filming (Cost: $%,d)".format(estCost))
          }
        }
      }

      Text("Active & Completed Studio Projects (${gameState.productions.size})", style = MaterialTheme.typography.titleSmall)
      gameState.productions.forEach { proj ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(proj.title, style = MaterialTheme.typography.titleSmall)
              Text(
                if (proj.completed) "IN ARCHIVE" else "${proj.elapsedProductionHours}/${proj.totalProductionHours}h",
                style = MaterialTheme.typography.labelSmall,
                color = if (proj.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
              )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
              progress = { (proj.elapsedProductionHours.toFloat() / proj.totalProductionHours.coerceAtLeast(1)).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
              "${proj.genre.label} · ${proj.durationHours}h · Target Quality ${proj.targetQuality} · ${proj.targetDemographic.label}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun FinanceScreen(
  gameState: GameState,
  onTakeLoan: (Int) -> Unit,
  onRepayLoan: (Int) -> Unit,
  onClose: () -> Unit,
) {
  val isOpen = RoomId.FINANCIAL_OFFICE.isOpenAt(gameState.time.hour)
  var selectedCat by remember { mutableStateOf<LedgerCategory?>(null) }
  val entries = remember(gameState.ledger, selectedCat) {
    gameState.ledger.filter { selectedCat == null || it.category == selectedCat }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "3F · Financial & Banking Office",
      subtitle = "Cash: $%,d · Bank Debt: $%,d (0.5% daily interest)".format(gameState.cash, gameState.infrastructure.outstandingLoan),
      isOpen = isOpen,
      hoursText = RoomId.FINANCIAL_OFFICE.hoursText(),
      roomId = RoomId.FINANCIAL_OFFICE,
      onClose = onClose,
    )

    // Bank Credit Actions
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { onTakeLoan(10000) },
          enabled = isOpen && gameState.infrastructure.outstandingLoan + 10000 <= 60000,
          modifier = Modifier.weight(1f).height(48.dp).testTag("borrow_10k_button"),
        ) {
          Text("Borrow $10k")
        }
        OutlinedButton(
          onClick = { onRepayLoan(10000) },
          enabled = isOpen && gameState.infrastructure.outstandingLoan > 0 && gameState.cash >= 1000,
          modifier = Modifier.weight(1f).height(48.dp).testTag("repay_loan_button"),
        ) {
          Text("Repay Loan")
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(selected = selectedCat == null, onClick = { selectedCat = null }, label = { Text("All (${gameState.ledger.size})") })
      LedgerCategory.entries.forEach { cat ->
        FilterChip(
          selected = selectedCat == cat,
          onClick = { selectedCat = if (selectedCat == cat) null else cat },
          label = { Text(cat.label) },
        )
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(entries, key = { it.id }) { entry ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(entry.description, style = MaterialTheme.typography.titleSmall)
              Text(
                "${entry.dayLabel} · ${entry.category.label} · Bal $%,d".format(entry.balanceAfter),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = if (entry.amount >= 0) "+$%,d".format(entry.amount) else "-$%,d".format(-entry.amount),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (entry.amount >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
            )
          }
        }
      }
      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

@Composable
fun EngineeringScreen(
  gameState: GameState,
  onUpgradeTransmitter: () -> Unit,
  onUpgradeStudio: () -> Unit,
  onClose: () -> Unit,
) {
  val infra = gameState.infrastructure
  val txCost = infra.transmitterLevel * 9000
  val stCost = infra.studioLevel * 8500

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "8F · Broadcast Engineering Dept.",
      subtitle = "Upgrade rooftop transmitter reach across the 1,000,000-viewer market.",
      isOpen = true,
      hoursText = "Open 24 Hours",
      roomId = RoomId.BROADCAST_ENGINEERING,
      onClose = onClose,
    )

    Column(
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Rooftop Transmitter Array (Level ${infra.transmitterLevel}/5)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
          Text("Current Regional Broadcast Coverage: ${infra.coveragePercent}% of 1,000,000 households", style = MaterialTheme.typography.bodyMedium)
          Text("Hourly Power Expense: $${infra.effectiveHourlyPowerCost}/hr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Button(
            onClick = onUpgradeTransmitter,
            enabled = infra.transmitterLevel < 5 && gameState.cash >= txCost,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upgrade_transmitter_button"),
          ) {
            Text(if (infra.transmitterLevel >= 5) "Maximum 100% Reach Reached" else "Upgrade Transmitter ($%,d)".format(txCost))
          }
        }
      }

      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Soundstage & Tape Vault (Level ${infra.studioLevel}/4)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
          Text("Tape Archive Capacity: ${gameState.archive.size} / ${infra.archiveCapacity} tapes", style = MaterialTheme.typography.bodyMedium)
          Text("Upgrading adds +15 tape slots & faster, higher-quality original productions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Button(
            onClick = onUpgradeStudio,
            enabled = infra.studioLevel < 4 && gameState.cash >= stCost,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upgrade_studio_button"),
          ) {
            Text(if (infra.studioLevel >= 4) "Studio Maxed Out" else "Upgrade Studio & Vault ($%,d)".format(stCost))
          }
        }
      }
    }
  }
}

@Composable
fun ReceptionScreen(
  gameState: GameState,
  onClose: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    RoomHeader(
      title = "1F · Station Reception & Memos",
      subtitle = "Daily station memos, staff notes, and KTVX-95 quick-start checklist.",
      isOpen = true,
      hoursText = "Open 24 Hours",
      roomId = RoomId.RECEPTION,
      onClose = onClose,
    )

    LazyColumn(
      modifier = Modifier.weight(1f).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(gameState.memos, key = { it.id }) { memo ->
        Card(
          colors = CardDefaults.cardColors(
            containerColor = if (memo.isUrgent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
          ),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(memo.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(memo.body, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }
  }
}
