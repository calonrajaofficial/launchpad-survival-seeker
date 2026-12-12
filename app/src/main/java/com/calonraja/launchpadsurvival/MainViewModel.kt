package com.calonraja.launchpadsurvival

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import com.calonraja.launchpadsurvival.data.Aggregates
import com.calonraja.launchpadsurvival.data.SnapshotRow
import com.calonraja.launchpadsurvival.data.SnapshotSource
import com.calonraja.launchpadsurvival.data.TokenRegistryEntry
import com.calonraja.launchpadsurvival.data.WatchlistStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalletUiState(
    val address: String? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
)

/** One board row: registry entry joined with its latest snapshot row. */
data class TokenRow(
    val entry: TokenRegistryEntry,
    val snapshot: SnapshotRow?,
) {
    val alive: Boolean get() = snapshot?.alive ?: (entry.status == "alive")
}

data class BoardUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val aggregates: Aggregates? = null,
    val snapshotDate: String? = null,
    val tokens: List<TokenRow> = emptyList(),
    val selectedMint: String? = null,
    val watchedMints: Set<String> = emptySet(),
) {
    val selected: TokenRow? get() = tokens.firstOrNull { it.entry.mint == selectedMint }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val dialogs = SeekerConnectDialogState()

    // Replace with your app's own domain and host a Digital Asset Links file there so
    // wallets can verify your app identity: https://docs.solanamobile.com/android-native/using_mobile_wallet_adapter
    private val seekerConnect = SeekerConnect(
        SeekerConnectConfig(
            identity = DappIdentity("Launchpad Survival", "https://github.com/calonrajaofficial/launchpad-survival-seeker", "favicon.ico"),
            chain = "solana:devnet",
        ),
        MwaSeekerLink(application),
        SharedPreferencesAuthorizationCache(application),
        dialogs,
    )

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    private val _boardState = MutableStateFlow(BoardUiState())
    val boardState: StateFlow<BoardUiState> = _boardState.asStateFlow()

    private val watchlistStore = WatchlistStore(application)

    init {
        seekerConnect.authorization
            .onEach { authorization -> _uiState.update { it.copy(address = authorization?.accounts?.first()?.address) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { seekerConnect.restore() }
        watchlistStore.watchedMints
            .onEach { mints -> _boardState.update { it.copy(watchedMints = mints) } }
            .launchIn(viewModelScope)
        loadBoard()
    }

    /**
     * Load the public JSON snapshots (registry + aggregates + newest daily
     * snapshot) off the main thread and join them by mint. No API key in
     * the app — SnapshotSource reads the dashboard's published files.
     */
    fun loadBoard() {
        _boardState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pools = SnapshotSource.fetchPools()
                val aggregates = SnapshotSource.fetchAggregates()
                val (snapshotDate, rows) = SnapshotSource.fetchLatestSnapshot()
                val byMint = rows.associateBy { it.mint }
                val tokens = pools
                    .map { TokenRow(it, byMint[it.mint]) }
                    .sortedWith(
                        compareByDescending<TokenRow> { it.alive }
                            .thenByDescending { it.snapshot?.reserveInUsd ?: 0.0 },
                    )
                _boardState.update {
                    it.copy(
                        isLoading = false,
                        error = null,
                        aggregates = aggregates,
                        snapshotDate = snapshotDate,
                        tokens = tokens,
                        selectedMint = it.selectedMint ?: tokens.firstOrNull()?.entry?.mint,
                    )
                }
            } catch (e: Exception) {
                _boardState.update {
                    it.copy(
                        isLoading = false,
                        error = "Could not load the survival snapshot. " +
                            "Check your connection and tap Retry. (${e.message})",
                    )
                }
            }
        }
    }

    fun selectToken(mint: String) {
        _boardState.update { it.copy(selectedMint = mint) }
    }

    fun toggleWatch(mint: String) {
        viewModelScope.launch {
            if (mint in _boardState.value.watchedMints) {
                watchlistStore.remove(mint)
            } else {
                watchlistStore.add(mint)
            }
        }
    }

    fun connect(host: ComponentActivity) = host.lifecycleScope.launch {
        perform { seekerConnect.connect(host); null }
    }

    fun signMessage(host: ComponentActivity, message: String) = host.lifecycleScope.launch {
        perform {
            val address = checkNotNull(_uiState.value.address)
            val signature = seekerConnect.signMessages(host, listOf(address), listOf(message.encodeToByteArray())).single()
            "Signature: ${Base58.encodeToString(signature)}"
        }
    }

    fun disconnect() = viewModelScope.launch {
        perform { seekerConnect.disconnect(); null }
    }

    private suspend fun perform(action: suspend () -> String?) {
        _uiState.update { it.copy(isLoading = true, message = null) }
        try {
            val message = action()
            _uiState.update { it.copy(message = message) }
        } catch (e: SeekerConnectException) {
            _uiState.update { it.copy(message = "Failed: ${e.code}") }
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
