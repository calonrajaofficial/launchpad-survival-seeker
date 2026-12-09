package com.calonraja.launchpadsurvival.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import com.calonraja.launchpadsurvival.MainViewModel

/**
 * Wallet section (Seeker Connect) — kept from the official
 * kotlin-compose-minimal template, moved into the Watchlist screen.
 * Chain: solana:devnet (see MainViewModel). The devnet memo transaction
 * demo is added 11 Dec (Hari 2); sign-message works from the scaffold.
 */
@Composable
fun WalletSection(
    walletAddress: String?,
    isLoading: Boolean,
    message: String?,
    onConnect: () -> Unit,
    onSignMessage: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (walletAddress == null) {
            SeekerConnectButton(onClick = onConnect, enabled = !isLoading)
        } else {
            Text(
                text = "Connected: ${walletAddress.take(4)}…${walletAddress.takeLast(4)}",
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onSignMessage, enabled = !isLoading) {
                Text("Sign message")
            }
            OutlinedButton(onClick = onDisconnect, enabled = !isLoading) {
                Text("Disconnect")
            }
        }
        message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun WalletDialogs(viewModel: MainViewModel) {
    SeekerConnectDialogs(viewModel.dialogs)
}
