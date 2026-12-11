# Release signing — Launchpad Survival (Seeker Edition)

**Status:** signing config (C-3) ada di `app/build.gradle.kts` sejak 2026-12-11.
Keystore + password TIDAK PERNAH ada di repo ini.

## How it works

`app/build.gradle.kts` reads four properties. When all four are present,
`assembleRelease` signs the APK with the release keystore. When any is
absent, `assembleRelease` still builds (unsigned) — enough to prove the
R8/ProGuard rules work, but NOT acceptable for the dApp Store (the portal
rejects unsigned/debug APKs).

| Property | Meaning |
|---|---|
| `releaseStoreFile` | Path to the release keystore file (e.g. `~/.keystores/launchpad-survival.keystore`) |
| `releaseStorePassword` | Keystore password |
| `releaseKeyAlias` | Key alias (e.g. `launchpad-survival`) |
| `releaseKeyPassword` | Key password |

## Local build (publisher machine only)

Put the four lines in `~/.gradle/gradle.properties` (NOT in the repo),
then:

```bash
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Verify it is signed (and not the debug key):

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
# DN must NOT be "CN=Android Debug". Record the SHA-256 fingerprint.
```

## CI build (GitHub Actions)

The release job (see `ci-release-workflow-android.yml`, kept in the team
workspace because workflow files cannot be pushed via the GitHub API)
expects four repository secrets:

| Secret | Content |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | The keystore file, base64-encoded (`base64 -w0 file.keystore`) |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias |
| `RELEASE_KEY_PASSWORD` | Key password |

The job decodes the keystore to a temp file, writes the four properties
to `gradle.properties`, runs `./gradlew assembleRelease`, and uploads
`app-release.apk` as an artifact. It never prints a secret to the log.

## Rules (hard)

- The keystore is created ONCE by the publisher (user) on their own
  machine (`keytool -genkey`, RSA 2048, validity 10000). Losing it means
  the app can never be updated again. Leaking it means anyone can ship
  updates in the publisher's name.
- NEVER commit a keystore, a password, or a base64 keystore to this repo.
- NEVER send the keystore or its passwords to the team/chat. The team
  only ever needs to know: "keystore exists" + the SHA-256 fingerprint
  of the first signed release (for update verification).
- The keystore for the dApp Store is DIFFERENT from any Google Play
  keystore (if one ever exists).
