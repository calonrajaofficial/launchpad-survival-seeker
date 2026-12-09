# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ============================================================================
# Launchpad Survival — Seeker Edition: wallet (MWA / Seeker Connect) keeps
# Added 2026-12-09 (fix: R8 minification vs MWA/Seeker Connect).
#
# WHY THESE RULES EXIST
# The release build uses minifyEnabled=true + shrinkResources=true
# (app/build.gradle.kts), but this file was still the stock Android Studio
# template: 0 active -keep rules. The Seeker Connect 0.2.0 artifacts ship
# NO consumer ProGuard rules at all — verified 2026-12-09 against Maven
# Central: seeker-connect, seeker-connect-compose and seeker-connect-core
# contain no proguard.txt, and mobile-wallet-adapter-clientlib 2.1.1 ships
# an EMPTY (0-byte) proguard.txt. So R8 gets zero guidance from the
# libraries, and the wallet flow (connect / SIWS sign / devnet memo
# transact / cached-authorization restore) is the exact code path that
# would break only in the release APK — the Android CI builds a DEBUG APK
# (no minification), so CI green does NOT prove the release build works.
#
# SCOPE OF THE KEEPS (deliberately narrow — NOT a blanket keep)
# Only the five small packages that form the wallet IPC boundary are kept:
# the Seeker Connect API (dapp -> wallet) and the Mobile Wallet Adapter
# protocol (association intents + JSON-RPC over WebSocket + auth cache).
# Everything else — our own code, Compose, OkHttp, AndroidX, the
# websocket client — is still minified and shrunk as before.
# No reflection-based serialization is used anywhere in this stack
# (no Gson / kotlinx.serialization in the MWA or Seeker Connect
# dependencies; JSON is built manually with org.json / JsonPack, and a
# bytecode scan found no Class.forName / getDeclared* usage), so the
# keeps below protect the IPC surface and the entry points, not a
# serializer.
# ============================================================================

# --- 1. Seeker Connect public API (com.solanamobile.seekerconnect) ---
# Used directly by MainViewModel: SeekerConnect (connect / restore /
# signMessages / disconnect), SeekerConnectConfig, DappIdentity,
# SeekerConnectException (its .code is read in the catch block),
# SeekerLink / SeekerWallet interfaces, and the authorization model
# classes (SeekerAuthorization, SeekerAccount, StoredAuthorization,
# SeekerSignInPayload / SeekerSignInResult, SeekerSignAndSendOptions,
# SeekerWalletCapabilities, WalletAvailability) plus the authorization
# caches. The auth cache is persisted as JSON in SharedPreferences and
# the flow crosses into the wallet app, so these entry points and their
# members must survive shrinking and obfuscation.
-keep class com.solanamobile.seekerconnect.** { *; }

# --- 2. Seeker Connect Android link (com.solanamobile.seekerconnect.android) ---
# MwaSeekerLink (the LocalAssociationScenario intent handshake with the
# wallet app + the endpoint-specific App Link URI), MwaSeekerWallet
# (authorize / signMessages / signTransactions / signAndSendTransactions —
# the devnet memo transact path in the frozen scope), and
# SharedPreferencesAuthorizationCache (cached-authorization restore).
-keep class com.solanamobile.seekerconnect.android.** { *; }

# --- 3. Seeker Connect Compose UI (com.solanamobile.seekerconnect.compose) ---
# SeekerConnectDialogState (held by MainViewModel), SeekerConnectButton /
# SeekerConnectDialogs (rendered by WalletSection) and the button/dialog
# variants + brand vectors they reference.
-keep class com.solanamobile.seekerconnect.compose.** { *; }

# --- 4. Mobile Wallet Adapter client library (com.solana.mobilewalletadapter.clientlib) ---
# The protocol layer under Seeker Connect: JsonRpc20Client /
# MobileWalletAdapterClient / MobileWalletAdapterSession (JSON-RPC 2.0
# session to the wallet), LocalAssociationScenario /
# LocalAssociationIntentCreator (the intent-based association handshake),
# TransactionVersion (transaction version marker sent in sign requests)
# and the WebSocket transport. These classes are the wire protocol —
# their methods are dispatched through the session, not only through
# direct calls from app code.
-keep class com.solana.mobilewalletadapter.clientlib.** { *; }

# --- 5. Mobile Wallet Adapter common (com.solana.mobilewalletadapter.common) ---
# Protocol contracts and message DTOs (AssociationContract,
# ProtocolContract, WebSocketsTransportContract), the SIWS payload
# (SignInWithSolana / SignInWithSolanaContract — the sign-in message
# the wallet signs), crypto helpers (ECDSAKeys, ECDSASignatures, HKDF),
# JsonPack (manual JSON packing of protocol messages) and the
# Base58 / Identifier utilities the protocol uses.
-keep class com.solana.mobilewalletadapter.common.** { *; }

# --- 6. Our own snapshot models (kotlinx.serialization) ---
# SnapshotSource.kt: TokenRegistryEntry, SnapshotRow, Aggregates, Kpis,
# Survivor — @Serializable data classes decoded from the frozen snapshot
# JSON. kotlinx-serialization ships its own rules for the generated
# $$serializer classes, but the model classes themselves are kept
# explicitly so a future R8/serializer upgrade cannot strip them.
-keep class com.calonraja.launchpadsurvival.data.** { *; }
-keepattributes Signature, *Annotation*

# --- 7. Base58 encoder (io.github.funkatronics:multimult) ---
# Single static utility used by MainViewModel.signMessage to encode the
# SIWS signature bytes for display. Kept so the encoder cannot be
# stripped or renamed out from under the signing flow.
-keep class com.funkatronics.encoders.Base58 { *; }
