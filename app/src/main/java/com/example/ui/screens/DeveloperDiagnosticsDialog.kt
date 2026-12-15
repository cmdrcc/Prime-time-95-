package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sim.engine.SimulationInvariantChecker
import com.example.sim.model.DiagnosticSeverity
import com.example.sim.model.GameState

@Composable
fun DeveloperDiagnosticsDialog(
  gameState: GameState,
  onRunAudit: () -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val liveAudit = remember(gameState) { SimulationInvariantChecker.audit(gameState) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.62f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss,
      )
      .padding(10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(16.dp),
      tonalElevation = 10.dp,
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxWidth()
        .fillMaxHeight(0.92f)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .testTag("diagnostics_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Default.Build,
              contentDescription = "Developer Diagnostics",
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
            Column {
              Text(
                text = "Developer Diagnostics & Audit",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text = "${gameState.time.formattedClock()} · ${if (liveAudit.allPassed) "All Invariants Clean" else "${liveAudit.failures.size} Failure(s)"}",
                style = MaterialTheme.typography.bodySmall,
                color = if (liveAudit.allPassed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_diagnostics_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close Diagnostics")
          }
        }

        Spacer(Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            label = { Text("Calc", maxLines = 1) },
            modifier = Modifier.weight(1f).testTag("diag_tab_calc"),
          )
          FilterChip(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            label = { Text("Ledger", maxLines = 1) },
            modifier = Modifier.weight(1f).testTag("diag_tab_tx"),
          )
          FilterChip(
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            label = {
              val errCount = liveAudit.failures.size + gameState.diagnosticLogs.count { it.severity == DiagnosticSeverity.ERROR }
              Text(if (errCount > 0) "Audit ($errCount)" else "Audits", maxLines = 1)
            },
            modifier = Modifier.weight(1f).testTag("diag_tab_errors"),
          )
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when (selectedTab) {
            0 -> SimulationCalculationsTab(gameState = gameState)
            1 -> TransactionLogsTab(gameState = gameState)
            else -> SystemErrorsAndAuditTab(
              gameState = gameState,
              liveAudit = liveAudit,
              onRunAudit = onRunAudit,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SimulationCalculationsTab(gameState: GameState) {
  val diag = gameState.lastHourDiagnostics
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Cash Reconciliation Equation", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
          val expected = gameState.openingCash +
            gameState.totalRevenueEarned +
            gameState.totalLoansDrawn -
            gameState.totalExpensesPaid -
            gameState.totalLoansRepaid
          val match = expected == gameState.cash.toLong()
          Text(
            text = "Actual Cash: $%,d · Expected: $%,d (%s)".format(
              gameState.cash, expected, if (match) "EXACT MATCH" else "MISMATCH"
            ),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (match) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
          )
          Text(
            text = "Open $%,d + Rev $%,d + Loans $%,d - Exp $%,d - Repaid $%,d".format(
              gameState.openingCash,
              gameState.totalRevenueEarned,
              gameState.totalLoansDrawn,
              gameState.totalExpensesPaid,
              gameState.totalLoansRepaid,
            ),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
          )
        }
      }
    }

    if (diag == null) {
      item {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
          Text(
            text = "No broadcast hour has completed yet. Advance time by at least 1 hour to inspect audience, cost, and diversity math.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    } else {
      item {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Last Broadcast Hour #${diag.totalHour} (${diag.clockLabel})",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text("Programme: ${diag.airedTitle} ${if (diag.isDeadAir) "[DEAD AIR]" else ""}", style = MaterialTheme.typography.bodyMedium)
            Text(
              text = "Viewers: %,d (Predicted: %,d) · Share: %.1f%% · Active Market: %,d".format(
                diag.playerViewers, diag.predictedViewers, diag.marketSharePercent, diag.totalActiveViewers
              ),
              style = MaterialTheme.typography.bodySmall,
              fontFamily = FontFamily.Monospace,
            )
            Text(
              text = "Rivals: Ch.4 = %,d · Ch.9 = %,d".format(diag.rival1Viewers, diag.rival2Viewers),
              style = MaterialTheme.typography.bodySmall,
              fontFamily = FontFamily.Monospace,
            )
            Text(
              text = "Freshness: ${diag.freshnessBefore}% -> ${diag.freshnessAfter}% · Same-Genre Streak: ${diag.consecutiveSameGenreHours} (${if (diag.diversityPenaltyApplied) "PENALTY APPLIED" else "OK"})",
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              text = "Hour Finance: AdRev +$${diag.adRevenueEarned} | Power -$${diag.powerCost} | Payroll -$${diag.salaryCost} | Upkeep -$${diag.upkeepCost} | Interest -$${diag.interestCost} | Penalty -$${diag.adPenaltyIncurred} => Net ${if (diag.netCashDelta >= 0) "+" else ""}$${diag.netCashDelta} · Rep ${if (diag.reputationDelta >= 0) "+" else ""}${diag.reputationDelta}",
              style = MaterialTheme.typography.bodySmall,
              fontFamily = FontFamily.Monospace,
            )
          }
        }
      }

      if (diag.demographicDetails.isNotEmpty()) {
        item {
          Text("Demographic Market Split (Last Hour)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(diag.demographicDetails, key = { it.demographic.name }) { d ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = "${d.demographic.label} · Active Pool: %,d -> Player: %,d".format(d.activePool, d.playerViewers),
                style = MaterialTheme.typography.labelLarge,
              )
              Text(
                text = "Scores -> Player=%.1f | Ch.4=%.1f | Ch.9=%.1f | Outside=%.1f".format(
                  d.playerScore, d.rival1Score, d.rival2Score, d.outsideFriction
                ),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    item {
      Text("Rival Economic Audit", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    }
    items(gameState.rivals, key = { it.id }) { rival ->
      val expectedRival = rival.initialCashBaseline + rival.totalRevenueEarned + rival.totalLoanDraws - rival.totalExpensesPaid
      val ok = rival.cash == expectedRival
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "${rival.name} (Tx Lv.${rival.transmitterLevel}, ${rival.coveragePercent}% cov, Rep ${rival.reputation}) ${if (rival.isBankrupt) "[BANKRUPT]" else ""}",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "Cash=$%,d (Expected=$%,d %s) | Debt=$%,d | Ads=%dW/%dF".format(
              rival.cash, expectedRival, if (ok) "OK" else "ERR", rival.outstandingLoan,
              rival.completedContractsCount, rival.failedContractsCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
          )
          Text(
            text = "Open=$%,d + Rev=$%,d + Loans=$%,d - Exp=$%,d".format(
              rival.initialCashBaseline, rival.totalRevenueEarned, rival.totalLoanDraws, rival.totalExpensesPaid
            ),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun TransactionLogsTab(gameState: GameState) {
  if (gameState.ledger.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text("No ledger entries recorded yet.", style = MaterialTheme.typography.bodyMedium)
    }
    return
  }
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items(gameState.ledger, key = { it.id }) { entry ->
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(10.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(entry.description, style = MaterialTheme.typography.labelLarge)
            Text(
              text = "Hr ${entry.totalHour} · ${entry.dayLabel} · ${entry.category.label} · Bal $%,d".format(entry.balanceAfter),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = if (entry.amount >= 0) "+$%,d".format(entry.amount) else "-$%,d".format(-entry.amount),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = if (entry.amount >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
private fun SystemErrorsAndAuditTab(
  gameState: GameState,
  liveAudit: com.example.sim.engine.AuditReport,
  onRunAudit: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    item {
      Button(
        onClick = onRunAudit,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("diag_run_audit_button"),
      ) {
        Icon(Icons.Default.VerifiedUser, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Run Full State Invariant Audit")
      }
    }

    item {
      Text("Live Invariant Checks (${liveAudit.checks.count { it.passed }}/${liveAudit.checks.size} Passed)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    }

    items(liveAudit.checks, key = { it.name }) { check ->
      Surface(
        color = if (check.passed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
          Icon(
            imageVector = if (check.passed) Icons.Default.VerifiedUser else Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = if (check.passed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
          )
          Spacer(Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${if (check.passed) "[PASS]" else "[FAIL]"} ${check.name}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = check.detail,
              style = MaterialTheme.typography.bodySmall,
              fontFamily = FontFamily.Monospace,
            )
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(4.dp))
      Text("Diagnostic Event & Error Log (${gameState.diagnosticLogs.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    }

    if (gameState.diagnosticLogs.isEmpty()) {
      item {
        Text(
          text = "No simulation warnings or system errors logged.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).fillMaxWidth().padding(12.dp),
        )
      }
    } else {
      itemsIndexed(gameState.diagnosticLogs, key = { idx, log -> "${idx}_${log.id}" }) { _, log ->
        val bg = when (log.severity) {
          DiagnosticSeverity.ERROR -> MaterialTheme.colorScheme.errorContainer
          DiagnosticSeverity.WARN -> MaterialTheme.colorScheme.secondaryContainer
          DiagnosticSeverity.INFO -> MaterialTheme.colorScheme.surfaceVariant
        }
        Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              text = "[${log.severity.name}] ${log.category} · Hr ${log.totalHour} (${log.dayLabel})",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(log.message, style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }
}
