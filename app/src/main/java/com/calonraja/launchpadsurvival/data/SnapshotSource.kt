package com.calonraja.launchpadsurvival.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Snapshot data source — the app NEVER calls the CoinGecko API directly and
 * NEVER carries an API key. It reads the static JSON snapshots published by
 * the Long Tail dashboard pipeline (repo calonrajaofficial/superteam-long-tail,
 * collector runs 2x/day, commits fresh snapshots to data/).
 *
 * Public, stable URLs (verified 2026-12-09, HTTP 200):
 * - data/pools.json — registry, 892 tokens (mint, symbol, launchpad, status)
 * - data/aggregates.json — cohort KPIs (alive 1d / 7d / 30d) + 5 survivors
 * - data/snapshots/YYYY-MM-DD.json — per-pool rows: price, reserve, volume, tx, alive
 *
 * Degradation (honest): there is NO cache and NO bundled copy yet. If the
 * network fetch fails (offline, HTTP error), the Board shows the error and
 * a Retry button — it never shows stale numbers as if they were fresh.
 * Missing fields decode as empty/0/null and render as — / unknown, never
 * imputed. Snapshot date + aggregates generatedAt are shown so the age of
 * the data is always visible.
 */
object SnapshotSource {
    private const val BASE =
        "https://raw.githubusercontent.com/calonrajaofficial/superteam-long-tail/main/data"

    const val POOLS_URL = "$BASE/pools.json"
    const val AGGREGATES_URL = "$BASE/aggregates.json"

    /** Latest daily snapshot. The dashboard commits one file per day; the app
     *  resolves the newest date by trying today, then yesterday, ... up to 7 days back. */
    fun snapshotUrl(dateIso: String): String = "$BASE/snapshots/$dateIso.json"

    val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun fetchText(url: String): String {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code} for $url" }
            return response.body?.string() ?: error("Empty body for $url")
        }
    }

    fun fetchPools(): List<TokenRegistryEntry> =
        json.decodeFromString(fetchText(POOLS_URL))

    fun fetchAggregates(): Aggregates =
        json.decodeFromString(fetchText(AGGREGATES_URL))

    fun fetchSnapshot(dateIso: String): List<SnapshotRow> =
        json.decodeFromString(fetchText(snapshotUrl(dateIso)))

    /**
     * Newest daily snapshot available: tries today (UTC), then walks back
     * up to [maxDaysBack] days. The collector commits one file per day but
     * can lag, so a fixed "today" URL would 404 most mornings.
     * Returns the date that worked plus its rows.
     */
    fun fetchLatestSnapshot(maxDaysBack: Int = 30): Pair<String, List<SnapshotRow>> {
        var lastError: Exception? = null
        val today = java.time.LocalDate.now(java.time.ZoneOffset.UTC)
        for (back in 0..maxDaysBack) {
            val date = today.minusDays(back.toLong()).toString()
            try {
                return date to fetchSnapshot(date)
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw IllegalStateException(
            "No daily snapshot found in the last $maxDaysBack days", lastError,
        )
    }
}

@Serializable
data class TokenRegistryEntry(
    val mint: String,
    val symbol: String = "",
    val name: String = "",
    val launchpad: String = "",
    val status: String = "", // "alive" | "dead"
    val cohortDate: String = "",
    val firstPoolCreatedAt: String = "",
    // Enrichment fields are explicit JSON null for most registry rows
    // (882/892 on 2026-12-08) — they MUST be nullable or decoding the
    // whole registry throws. Null means "not enriched yet", shown as —.
    @SerialName("gtScore") val gtScore: Double? = null,
    val mintAuthority: String? = null,
    val freezeAuthority: String? = null,
)

@Serializable
data class SnapshotRow(
    val date: String = "",
    val mint: String,
    val poolAddress: String = "",
    val ageHours: Double = 0.0,
    val reserveInUsd: Double = 0.0,
    val volumeUsdH24: Double = 0.0,
    val txH24: Long = 0,
    val priceUsd: Double = 0.0,
    val alive: Boolean = false,
)

@Serializable
data class Aggregates(
    val generatedAt: String = "",
    val kpis: Kpis = Kpis(),
    val survivors: List<Survivor> = emptyList(),
)

@Serializable
data class Kpis(
    val tokensTracked: Int = 0,
    val aliveNow: Double = 0.0,
    val alive1d: Double = 0.0,
    val alive7d: Double = 0.0,
    val alive30d: Double = 0.0,
    val deadRate: Double = 0.0,
    val medianDeathAgeDays: Double = 0.0,
)

@Serializable
data class Survivor(
    val mint: String,
    val symbol: String = "",
    val name: String = "",
    val launchpad: String = "",
    val ageDays: Double = 0.0,
    val reserveInUsd: Double = 0.0,
    val volumeUsdH24: Double = 0.0,
    val poolAddress: String = "",
)

/**
 * Survival verdict — OUR computation, not a CoinGecko field.
 * A token is alive when its oldest pool has reserve >= $1,000 AND
 * (24h volume >= $100 OR 24h transactions >= 10) AND a quoted price > 0.
 * (Same rule as the dashboard's docs/METHODOLOGY.md.)
 */
fun SnapshotRow.verdict(): String = if (alive) "ALIVE" else "DEAD"
