package com.calonraja.launchpadsurvival.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calonraja.launchpadsurvival.BoardUiState
import com.calonraja.launchpadsurvival.TokenRow
import java.util.Locale

/**
 * Screen 1 (scope-frozen) — Survival Board: cohort KPIs + launchpad/status
 * filters + token list (alive first, then reserve) from the public JSON
 * snapshot. Tap a token to open Token Detail.
 */
@Composable
fun SurvivalBoardScreen(
    state: BoardUiState,
    onTokenClick: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("Survival Board", style = MaterialTheme.typography.titleLarge)
        Text(
            "Which newly-listed Solana launchpad tokens are still alive?",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(8.dp))

        when {
            state.isLoading -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Text("  Loading snapshot…", style = MaterialTheme.typography.bodyMedium)
                }
            }
            state.error != null -> {
                Text(state.error, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Button(onClick = onRetry) { Text("Retry") }
            }
            else -> {
                state.aggregates?.kpis?.let { kpis ->
                    Text(
                        "${kpis.tokensTracked} tokens tracked · " +
                            "${pct(kpis.aliveNow)} alive now · " +
                            "7d survival ${pct(kpis.alive7d)} · " +
                            "30d survival ${pct(kpis.alive30d)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                state.snapshotDate?.let {
                    Text(
                        "Snapshot: $it (public JSON, no API key in app)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(8.dp))
                BoardList(state = state, onTokenClick = onTokenClick)
            }
        }
        AttributionFooter()
    }
}

@Composable
private fun BoardList(state: BoardUiState, onTokenClick: (String) -> Unit) {
    var statusFilter by remember { mutableStateOf("all") }
    var launchpadFilter by remember { mutableStateOf<String?>(null) }
    val launchpads = remember(state.tokens) {
        state.tokens.map { it.entry.launchpad }.filter { it.isNotBlank() }
            .distinct().sorted()
    }
    val visible = state.tokens.filter { row ->
        (statusFilter == "all" ||
            (statusFilter == "alive" && row.alive) ||
            (statusFilter == "dead" && !row.alive)) &&
            (launchpadFilter == null || row.entry.launchpad == launchpadFilter)
    }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("all" to "All", "alive" to "Alive", "dead" to "Dead").forEach { (key, label) ->
            FilterChip(
                selected = statusFilter == key,
                onClick = { statusFilter = key },
                label = { Text(label) },
            )
        }
        launchpads.forEach { pad ->
            FilterChip(
                selected = launchpadFilter == pad,
                onClick = { launchpadFilter = if (launchpadFilter == pad) null else pad },
                label = { Text(pad) },
            )
        }
    }
    Text(
        "${visible.size} tokens",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(vertical = 4.dp),
    )
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(visible, key = { it.entry.mint }) { row ->
            TokenCard(row = row, watched = row.entry.mint in state.watchedMints) {
                onTokenClick(row.entry.mint)
            }
        }
    }
}

@Composable
private fun TokenCard(row: TokenRow, watched: Boolean, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = row.entry.symbol.ifBlank { "?" } +
                        if (watched) "  ★" else "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (row.alive) "ALIVE" else "DEAD",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (row.alive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
            Text(row.entry.name, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${row.entry.launchpad} · cohort ${row.entry.cohortDate} · " +
                    "reserve ${usd(row.snapshot?.reserveInUsd)} · " +
                    "24h vol ${usd(row.snapshot?.volumeUsdH24)}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Screen 2 (scope-frozen) — Token Detail for the selected board token. */
@Composable
fun TokenDetailScreen(
    state: BoardUiState,
    onToggleWatch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Text("Token Detail", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        val row = state.selected
        if (row == null) {
            Text(
                if (state.isLoading) {
                    "Loading snapshot…"
                } else {
                    "Pick a token on the Survival Board to see its detail here."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            val entry = row.entry
            val snap = row.snapshot
            Text(
                "${entry.symbol} — ${entry.name}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Verdict: ${if (row.alive) "ALIVE" else "DEAD"} " +
                    "(reserve ≥ $1,000 and (24h volume ≥ $100 or ≥ 10 tx) and price > 0)",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            DetailLine("Launchpad", entry.launchpad)
            DetailLine("Cohort date", entry.cohortDate)
            DetailLine("First pool", entry.firstPoolCreatedAt)
            DetailLine("Price (USD)", snap?.priceUsd?.let { price(it) } ?: "—")
            DetailLine("Reserve / liquidity (USD)", usd(snap?.reserveInUsd))
            DetailLine("24h volume (USD)", usd(snap?.volumeUsdH24))
            DetailLine("24h transactions", snap?.txH24?.toString() ?: "—")
            DetailLine(
                "Pool age at snapshot",
                snap?.ageHours?.let { String.format(Locale.US, "%.1f h", it) } ?: "—",
            )
            DetailLine("Snapshot date", state.snapshotDate ?: "—")
            DetailLine("GT score", entry.gtScore?.let {
                String.format(Locale.US, "%.1f", it)
            } ?: "— (not enriched yet)")
            DetailLine("Mint authority", entry.mintAuthority ?: "— (not enriched yet)")
            DetailLine("Freeze authority", entry.freezeAuthority ?: "— (not enriched yet)")
            DetailLine("Mint", entry.mint)
            Text(
                "Holder count is NOT in the snapshot data, so it is never shown.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(12.dp))
            val watched = entry.mint in state.watchedMints
            if (watched) {
                OutlinedButton(onClick = { onToggleWatch(entry.mint) }) {
                    Text("★ Watching — tap to remove")
                }
            } else {
                Button(onClick = { onToggleWatch(entry.mint) }) {
                    Text("☆ Add to watchlist")
                }
            }
        }
        AttributionFooter()
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Screen 3 (scope-frozen) — Watchlist: tokens saved on this device
 * (DataStore, joined with live snapshot rows) + Seeker Connect sign-in
 * (SIWS). Wallet callbacks come from MainViewModel.
 */
@Composable
fun WatchlistScreen(
    state: BoardUiState,
    walletAddress: String?,
    isLoading: Boolean,
    message: String?,
    onConnect: () -> Unit,
    onSignMessage: () -> Unit,
    onDisconnect: () -> Unit,
    onTokenClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val watched = state.tokens.filter { it.entry.mint in state.watchedMints }
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("Watchlist", style = MaterialTheme.typography.titleLarge)
        Text(
            "Tokens you watch live on this device. Sign in with Solana (SIWS) " +
                "to link your watchlist to your wallet.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(8.dp))
        if (watched.isEmpty()) {
            Text(
                "No watched tokens yet — open a token on the Board and tap " +
                    "\"Add to watchlist\".",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(watched, key = { it.entry.mint }) { row ->
                    TokenCard(row = row, watched = true) { onTokenClick(row.entry.mint) }
                }
            }
        }
        WalletSection(
            walletAddress = walletAddress,
            isLoading = isLoading,
            message = message,
            onConnect = onConnect,
            onSignMessage = onSignMessage,
            onDisconnect = onDisconnect,
        )
        AttributionFooter()
    }
}

/**
 * Attribution — REQUIRED on every screen that shows CoinGecko data
 * (Long Tail rules §1.3; README-only attribution is NOT enough).
 */
@Composable
fun AttributionFooter(modifier: Modifier = Modifier) {
    Text(
        text = "Data by CoinGecko API",
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier.padding(top = 16.dp),
    )
}

private fun pct(fraction: Double): String =
    String.format(Locale.US, "%.1f%%", fraction * 100)

private fun usd(value: Double?): String =
    value?.let { "$" + String.format(Locale.US, "%,.0f", it) } ?: "—"

private fun price(value: Double): String =
    if (value >= 0.01) {
        "$" + String.format(Locale.US, "%.4f", value)
    } else {
        "$" + String.format(Locale.US, "%.2e", value)
    }
