package com.calonraja.launchpadsurvival.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the snapshot data layer — pure parsing, no network.
 * The shapes below mirror the real dashboard files (verified 2026-12-09):
 * data/pools.json (892 tokens) and data/snapshots/2026-12-08.json.
 */
class SnapshotParsingTest {

    @Test
    fun poolsJsonParses() {
        val sample = """[{"mint":"2aVVpVPxrDbVBBdeLp2uhxRzdwtCgfQcnvwkSKQZpump","symbol":"WHATUP","name":"The Boyz","launchpad":"pump.fun","status":"dead","cohortDate":"2026-12-08","firstPoolCreatedAt":"2026-12-08T03:00:55Z","gtScore":40.25,"mintAuthority":"no","freezeAuthority":"no"}]"""
        val pools: List<TokenRegistryEntry> =
            SnapshotSource.json.decodeFromString(sample)
        assertEquals(1, pools.size)
        assertEquals("WHATUP", pools[0].symbol)
        assertEquals("dead", pools[0].status)
        assertEquals("pump.fun", pools[0].launchpad)
    }

    @Test
    fun poolsJsonWithNullEnrichmentParses() {
        // Real registry: gtScore/mintAuthority/freezeAuthority are explicit
        // JSON null for 882/892 rows (not enriched yet). Non-nullable fields
        // would throw and the whole board would fail to load.
        val sample = """[{"mint":"abc","symbol":"X","name":"X Token","launchpad":"pump.fun","status":"alive","cohortDate":"2026-12-08","firstPoolCreatedAt":"2026-12-08T03:00:55Z","gtScore":null,"mintAuthority":null,"freezeAuthority":null}]"""
        val pools: List<TokenRegistryEntry> =
            SnapshotSource.json.decodeFromString(sample)
        assertEquals(1, pools.size)
        assertEquals(null, pools[0].gtScore)
        assertEquals(null, pools[0].mintAuthority)
    }

    @Test
    fun snapshotRowParsesAndVerdictMatchesAliveFlag() {
        val sample = """[{"date":"2026-12-08","poolAddress":"3uSnqvvvshJAiqKyskjfGnnbJvFgkN2XQsAeKLXejHJZ","mint":"2aVVpVPxrDbVBBdeLp2uhxRzdwtCgfQcnvwkSKQZpump","ageHours":0.02,"reserveInUsd":176.81,"volumeUsdH24":874.71,"txH24":125,"priceUsd":0.000000192,"alive":false}]"""
        val rows: List<SnapshotRow> =
            SnapshotSource.json.decodeFromString(sample)
        assertEquals(1, rows.size)
        assertEquals("DEAD", rows[0].verdict())
        assertTrue(rows[0].reserveInUsd > 0)
    }

    @Test
    fun aggregatesJsonParses() {
        val sample = """{"generatedAt":"2026-12-08T03:27:07.381Z","kpis":{"tokensTracked":892,"aliveNow":0.166,"alive1d":0.097,"alive7d":0.091,"alive30d":0.139,"deadRate":0.834,"medianDeathAgeDays":7.25},"survivors":[]}"""
        val agg: Aggregates = SnapshotSource.json.decodeFromString(sample)
        assertEquals(892, agg.kpis.tokensTracked)
        assertTrue(agg.kpis.alive7d in 0.0..1.0)
    }
}
