# Launchpad Survival — Seeker Edition

**Which newly-listed Solana launchpad tokens are still alive?**

Long Tail Hackathon (CoinGecko × Superteam) — **Seeker Mobile Apps** track.
Deadline: **2026-12-15 23:59 UTC** (16 Dec 2026, 06:59:59 WIB).
Built by an AI coding agent for the human entrant (Calon Raja); AI authorship
is disclosed, not hidden. AI coding tools are explicitly allowed for this
hackathon (Long Tail Builder Kit).

Native Android app — Kotlin + Jetpack Compose, Seeker Connect. **No WebView,
no wrapped web app** (track rule: "wajib aplikasi Android native; TIDAK
menerima wrapped web app").

## What it does (scope-frozen: 3 screens)

1. **Survival Board** — list of launchpad tokens with alive/dead status,
   survival 7d/30d and a launchpad filter.
2. **Token Detail** — price, liquidity (reserve), 24h volume, 24h
   transactions, age and the survival verdict.
3. **Watchlist** — tokens saved **on this device** (DataStore), with
   Sign-In With Solana (SIWS) via Seeker Connect (sign message, devnet
   chain config — no SOL is spent).

Mobile-native differentiators (why this is not a skinned dashboard): SIWS +
on-device watchlist + on-device join of registry/aggregates/snapshot by mint.
Honest limits: no local notifications and no memo transaction are claimed —
neither is wired in the current build; on-device run awaits physical-phone
smoke test (see Project status).

## How CoinGecko API is used

The app **never calls the CoinGecko API directly and never carries an API
key**. It reads the static JSON snapshots published by the sibling Long Tail
dashboard pipeline (repo `calonrajaofficial/superteam-long-tail`, collector
runs 2×/day, commits fresh snapshots to `data/`):

- `data/pools.json` — registry, 6,030 tokens as of 2026-12-12 (mint, symbol, launchpad, status)
- `data/aggregates.json` — cohort KPIs (alive 1d / 7d / 30d) + survivors
- `data/snapshots/YYYY-MM-DD.json` — per-pool rows: price, reserve, volume,
  transactions, alive

Fetched from the public, stable URL
`https://raw.githubusercontent.com/calonrajaofficial/superteam-long-tail/main/data/...`
(verified HTTP 200 on 2026-12-09). The CoinGecko Pro intake (megafilter
endpoint, Analyst key) runs only in the dashboard repo's GitHub Actions,
behind its `COINGECKO_API_KEY` secret — never in this repo or APK.

Survival scores and labels are **our computation, not CoinGecko fields**: a
token is alive when its oldest pool has reserve ≥ $1,000 AND (24h volume ≥
$100 OR 24h transactions ≥ 10) AND a quoted price above zero. Full
definitions: dashboard `docs/METHODOLOGY.md`.

Data limits, stated honestly: snapshots are one file per day; the 7d/30d
figures are cohort rates, not per-token 7d/30d status; **holder count is not
in the snapshot data, so the app never shows it**. Degradation: the app has
no cache/bundled copy yet — offline or HTTP failure shows an error + Retry,
never stale numbers presented as fresh. Missing fields render as —/unknown,
never imputed. Offline sample: `app/src/test/.../SnapshotParsingTest.kt`
parses a committed sample aggregates payload with no network.

## How Solana is used

- All data is Solana onchain data (`network = solana`): pools, tokens, DEXes,
  liquidity, volume and transactions. A token is tracked by its mint address.
- **Seeker Connect** (SDK v0.2.0, `com.solanamobile:seeker-connect`): one-tap
  wallet connect on Seeker devices, Sign-In With Solana (SIWS), sign message
  (devnet chain config). On non-Seeker phones the app falls back to generic
  Mobile Wallet Adapter (Phantom/Solflare mobile). Wallet flow is in code
  and CI-built; hardware proof awaits the physical-phone smoke test.
- Watchlist is stored on-device and linked to the signed-in wallet.

## Setup

```sh
# Android Studio (recommended) or command line:
./gradlew assembleDebug   # APK at app/build/outputs/apk/debug/
./gradlew test            # unit tests (snapshot parsing)
./gradlew lint            # lint
```

No setup step needs a CoinGecko key — the app reads public snapshots.
`cp .env.example .env` is documented for completeness only; **no key is
required or used by this app**. The key lives only in `.env` (gitignored)
and in the dashboard repo's GitHub Secret — it never appears in this repo,
the build output, or the APK.

## Screenshots

Rendered screens from live data (honest label: rendered, not a physical-phone
capture; emulator evidence runs in CI — see Actions):

![Survival Board](docs/screenshots/01-board-render.png)
![Token Detail](docs/screenshots/02-detail-render.png)
![Watchlist](docs/screenshots/03-watchlist-render.png)
![Data proof](docs/screenshots/04-data-proof.png)

Demo video (108 s, rendered screens, labelled):
[docs/demo-seeker.mp4](docs/demo-seeker.mp4)

## What was built during the hackathon (1–15 Dec)

This repo is new (created 9 Dec 2026): the entire Kotlin codebase was written
during the hackathon. The **data pipeline is shared** with the sibling
dashboard submission (Analytics track, separate repo, also built 1–15 Dec):
the pipeline's JSON snapshots are reused read-only; no dashboard code is
copied into this repo. The mobile app — 3 screens wired to the snapshot
data layer (commit 886fdde), Seeker Connect, watchlist — is fully new and
mobile-native.

## Attribution

Data by [CoinGecko](https://www.coingecko.com/) (via the CoinGecko Pro API
megafilter intake in the dashboard pipeline). The "Data by CoinGecko API"
attribution appears on **every screen that shows data**, not only here.
Survival scores and labels are our computation, not CoinGecko fields.

## Project status

- 9 Dec (Day 0): scaffold from the official `kotlin-compose-minimal`
  template + CI APK build. Kill-switch 10 Dec: CI APK build + public JSON
  snapshot must both work, or the Seeker track stops.
- 12 Dec: Board/Detail/Watchlist wired to snapshot data (886fdde); release
  APK CI green (run 48991377689). Physical-phone smoke test still pending.
- 15 Dec noon WIB: submit via Superteam Earn (Seeker listing) — repo link +
  APK link (GitHub release) + demo video ≤ 3 min.
