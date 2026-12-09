package com.calonraja.launchpadsurvival.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Screen 1 (scope-frozen) — Survival Board: list of launchpad tokens with
 * alive/dead status + survival 7d/30d + launchpad filter.
 * Data layer (SnapshotSource) lands 10 Dec (Hari 1); this scaffold wires the
 * navigation + attribution so the build compiles and the layout is reviewable.
 */
@Composable
fun SurvivalBoardScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("Survival Board", style = MaterialTheme.typography.titleLarge)
        Text(
            "Which newly-listed Solana launchpad tokens are still alive? " +
                "Token list + alive/dead verdict + 7d/30d survival load here " +
                "from the public JSON snapshot (no API key in the app).",
            style = MaterialTheme.typography.bodyMedium,
        )
        AttributionFooter()
    }
}

/** Screen 2 (scope-frozen) — Token Detail: price, liquidity, volume, verdict. */
@Composable
fun TokenDetailScreen(mint: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("Token Detail", style = MaterialTheme.typography.titleLarge)
        Text(
            "Mint: $mint\nPrice, reserve (liquidity), 24h volume, 24h transactions, " +
                "age and the survival verdict load here from the daily snapshot.\n" +
                "Note: holder count is NOT in the snapshot data, so it is never shown.",
            style = MaterialTheme.typography.bodyMedium,
        )
        AttributionFooter()
    }
}

/**
 * Screen 3 (scope-frozen) — Watchlist: tokens saved on this device
 * (DataStore) + Seeker Connect sign-in (SIWS) + devnet memo transaction.
 * The wallet UI lives here; the connect/sign/disconnect callbacks come from
 * MainViewModel (template wiring, kept intact).
 */
@Composable
fun WatchlistScreen(
    walletAddress: String?,
    isLoading: Boolean,
    message: String?,
    onConnect: () -> Unit,
    onSignMessage: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("Watchlist", style = MaterialTheme.typography.titleLarge)
        Text(
            "Tokens you watch live on this device. Sign in with Solana (SIWS) " +
                "to link your watchlist to your wallet.",
            style = MaterialTheme.typography.bodyMedium,
        )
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
