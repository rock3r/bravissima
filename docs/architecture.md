# Architecture

Native Android app, Kotlin + Jetpack Compose, Material 3 Expressive, adaptive from day one.
`minSdk 36` (Android 16), `targetSdk 37`. No Sony account, no cloud, no telemetry.

Multi-device by architecture: `DeviceRepository` is per `deviceId` (unique ID/model), with
capability cache keyed by model + firmware + capability ID; v1 enables only the HT-A9000 /
BRAVIA Theatre Bar 9 device profile. Other models, BLE-only devices and gRPC are phase 2+.

## Modules

```
:protocol   Pure Kotlin/JVM — no Android dependencies, fully unit-testable
  transport/    SoundbarTransport interface; TcpJsonTransport; HTTP management client
                model; (future) GrpcTransport, TandemBleTransport
  wire/         JSON stream splitter (concatenated objects), request/response codecs,
                feature catalogue + value kinds, notification parsing, error mapping
  state/        DeviceState, reducer (optimistic set + ACK/notify confirm + rollback),
                capability/availability cache, poll schedule
  discovery/    DiscoveredDevice model, mDNS TXT parser, identity matching
  fixtures/     Device fixtures + a fake TCP device simulator for tests

:app        Android — Compose UI, Android UX Studio theme, adaptive navigation (Navigation 3
            + NavigationSuiteScaffold), DataStore, Keystore (future gRPC keys), Glance
            widgets, TileService(s) + quick-controls Activity, diagnostics, NsdManager,
            network binding, accessibility, original illustrations/Lottie
```

The `:protocol` module is deliberately free of Android types so the wire behavior can be
tested on the JVM against fixtures and a loopback fake device.

## Core abstractions

```kotlin
interface SoundbarTransport {
    val events: Flow<TransportEvent>          // StateChanged, Availability, Connection
    suspend fun connect(config: DeviceConfig)
    suspend fun read(feature: FeatureKey): FeatureValue
    suspend fun write(feature: FeatureKey, value: FeatureValue): WriteResult
    suspend fun close()
}
```

- `FeatureKey` is a sealed/enum catalogue of known features (key string, default value kind,
  `notifies`, category, UI metadata). Unknown keys stay raw and are hidden unless probed.
- `FeatureValue` carries the wire string plus a parsed type (toggle, level, choice, text,
  enum index).
- The app never talks to sockets directly; a single `DeviceRepository` owns the active
  transport, serializes requests (one in flight, ~60 ms pacing), maintains `DeviceState`
  and exposes immutable snapshots (`StateFlow`) to UI, widgets, tiles and notification.

### Connection & lifecycle

- **Transports:** primary TCP `:33336`; HTTP `:54545` used lazily by diagnostics/management
  screens only; gRPC/BLE not wired in v1.
- **Onboarding:** discover via `NsdManager` (`_sonysmarthome._tcp`) + manual IP; validate by
  connecting to TCP 33336 and reading identity; bootstrap External Control (with one-time
  explanation); probe the feature catalogue once (cache per model+fw) and fetch values.
- **Rediscovery:** on repeated connection failures, re-run mDNS for the same unique ID and
  offer the new IP; never silently switch devices.
- **Management plane:** HTTP 54545 FCGI (`HttpManagementClient`) is read-only inside
  Settings → Connection & diagnostics, fetched after connect/on Refresh with a 2.2 s timeout;
  values are plain-English formatted and failures never block TCP control.
- **Session scope:** the connection is owned by an application-scoped repository used while
  the UI is visible or a quick surface requests it. Quick actions (widget/tile) open a
  short-lived session (≤ 4 s budget) if needed, perform the action, update the cache, and
  close. No permanent foreground service in v1 (a foreground service is considered later
  only if quick-surface latency demands it).
- **Network binding:** bind LAN sockets to the active Wi-Fi/Ethernet `Network` so Android's
  default-network switches (Wi-Fi validation blip → cellular) don't break the connection;
  only close/retry when the bound network is lost/replaced.
- **Backoff:** 1 s → 30 s while the app is foreground; quick actions attempt one immediate
  connect with a hard timeout.

### State model & reducer

- `DeviceState`: per-feature `FeatureState` = value + availability (`Unknown`,
  `Supported`, `Refused`, `Unavailable(reason)`) + freshness; plus `link` state
  (Disconnected, Connecting, Connected, Standby, Error).
- **Writes:** optimistic apply → on `ACK` wait for `notify`/re-read (confirm); `ERR`/`NAK`/
  timeout/disconnect rolls back to prior value and surfaces an inline error. A timed-out
  write is reconciled with a `get`, never blindly retried.
- **Notifications:** apply `notify` updates immediately; a notify also confirms a pending
  write for that feature.
- **Polling:** only for documented no-notify features (`audio.drangecomp`, `audio.aav`)
  while connected/foreground; pause in background; widget reads cached state.
- **Capability gating:** features are shown only if the probe answered (value or explicit
  refusal cached per model/fw); unsupported controls are hidden, not greyed, per app design.
- **Single-publish probe + warm reconnect:** `connect` keeps previous features while
  `CONNECTING` on the same host and publishes the full probe result in one `SoundbarState`
  update (merging newer notifications), so screens/widgets never flash a half-populated
  “Connected” UI. If a saved IP times out, the repository runs a bounded mDNS lookup for the
  same unique device id, and only on a match updates the stored host with a visible notice.

### Threading

- Coroutines; transport reads on `Dispatchers.IO`, JSON parsing in the protocol layer,
  state updates on a single serialized context/actor (Mutex or Channel) so request IDs and
  ordering stay deterministic. UI consumes `StateFlow` via `collectAsStateWithLifecycle`.

## Quick Settings & widgets

### Quick Settings

- **Main popup tile (`SoundbarTileService`)**: tapping opens `QuickControlsActivity`
  (translucent Compose activity hosting an M3 `ModalBottomSheet`) via
  `startActivityAndCollapse(PendingIntent)` (API 34+ requires the PendingIntent form). The
  sheet shows power, mute, stepped volume, 2×2 input selector, Night mode, Sound field,
  360 SSM and Voice Enhancer; it keeps focus for hardware volume keys (±1 soundbar step)
  and dismisses on swipe, scrim, Back, Close, or Escape with sheet hide motion.
- **Individual toggle tiles** (opt-in, added by the user from the QS edit screen):
  Night mode, Sound field, Voice enhancer, Power. Each uses `TileService` with optimistic
  state from cache, `requestTileUpdate` on state changes, and a short coroutine with timeout
  for the actual write; errors revert the tile and show a toast/snackbar only from the app.
- Tile lifecycle: no long blocking in `onClick`; services declared with
  `android:icon`, `android:label`, `android:permission="android.permission.BIND_QUICK_SETTINGS_TILE"`,
  intent-filter `android.service.quicksettings.action.QS_TILE`, and
  `TOGGLEABLE_TILE` metadata for boolean ones; `QS_TILE_PREFERENCES` optional long-press
  target to the app's settings.

### Glance widgets (Jetpack Glance)

- Sizes: compact 2×2 (status/name, power, volume ±5 steppers, big volume readout) and wide
  4×1 (volume, power, mute, Night mode when supported). Adaptive content via
  `SizeMode.Responsive`.
- Material You dynamic colors + dark theme; 48 dp touch targets; icon chips use vector
  drawables with content descriptions.
- Warm state comes from `SurfaceCache` (SharedPreferences) projected through
  `QuickSurfaceProjector`; while a session is warm/live the projection is live, while a
  cold process shows last-known values with an honest “Last seen” status (never a false
  “Connecting…” flash). Actions run in Glance `ActionCallback`s that connect if needed,
  reconcile bounds, write through the repository, update cache and `updateAll`.
- No periodic background polling in v1; optional WorkManager refresh (≥ 15 min) only if
  requested later. Clicking the widget body opens the app.

### Optional media notification (later)

A `MediaSession` + notification with play/pause/volume could mirror the fast surfaces if
gRPC/now-playing is added; not part of v1.

## UI structure & adaptive navigation

- **Navigation 3** (`androidx.navigation3`) with `NavigationSuiteScaffold`:
  - `< 600 dp`: bottom `NavigationBar`.
  - `≥ 600 dp`: `NavigationRail`; `≥ 840/1200 dp`: expanded rail / permanent drawer as per
    adaptive guidance.
- Top-level destinations: **Remote** (hero + transport + quick controls), **Sound**
  (sound settings), **Settings** (device settings, HDMI, Bluetooth, general, network),
  **Device** (diagnostics, network info, firmware, about). With Navigation 3 scene
  strategies: Settings/Device use **list-detail** on expanded widths (category list + pane;
  on phone a detail screen); Remote uses a **supporting pane** on wide screens (hero/
  illustration left, controls right).
- Remote screen adapts to landscape and foldables without orientation locks; state
  survives config changes via ViewModel + `rememberSaveable`.
- All controls use `>= 48 dp` targets, focusable/clickable semantics, TalkBack labels,
  live regions for power/connection changes, font-scale tolerance.
- Edge-to-edge (`enableEdgeToEdge`), insets via `Scaffold` and `ime` padding; predictive
  back (no unconditional `BackHandler`; `NavigationBackHandler` / `PredictiveBackHandler`
  only for transient state); M3 `ModalBottomSheet`/dialogs for pickers; no web-style modals.
- Visual identity follows `DESIGN.md` produced via `rock3r/android-ux-skills`
  (`design-android-ui` → Android UX Studio). Motion follows `MOTION.md` (`animate-compose`
  tokens, no raw literals). See `docs/ux/design-brief.md`.

## Illustrations & motion

- Original vector/Compose artwork and our own Lottie files only (no Sony assets): an
  abstract soundbar with reactive sound-field waves/orb; speaker/subwoofer/rear icons drawn
  for this app; onboarding, connecting, standby, empty, error and success illustrations.
- Lottie loops obey reduced-motion (land on a legible resting frame) and have a pause
  affordance if they run > 5 s; decorative loops stay off frequent controls.
- Motion tokens via `MaterialTheme.motionScheme` + project `AppMotion`; spatial springs
  for state/shape changes, effects for color/opacity; gestures use `Animatable` with
  velocity handoff; frame-rate reads in lambda modifiers.

## Security, privacy, diagnostics

- **Threat model:** LAN TCP/HTTP have no authentication; any device on the LAN could answer.
  Bind the socket to the LAN, store the chosen device's unique ID/model, validate identity
  on connect, and show the discovered model/name before saving. Do not run device control
  over the internet or non-private addresses.
- No secrets stored for v1. If optional gRPC keys arrive later: Android Keystore-encrypted
  storage, excluded from backup/transfer, never logged.
- Diagnostics screen: last N wire exchanges with redaction of IP, MAC, serial, SSID, device
  name, long hex; copyable report; never auto-sent anywhere.
- No analytics, crash reporting SDK, or ads.

## Testing strategy

- `:protocol` JVM tests: JSON stream splitter (concatenated/partial/malformed), feature
  codecs (all value kinds), notification parsing, reducer (optimistic, ACK/notify/ERR/
  timeout/rollback), External Control bootstrap, reconnect/backoff, capability-gating,
  redaction, HTTP FCGI parsing. Fake TCP device simulator to drive tests.
- `:app` tests: ViewModel tests with fake transport; Compose UI tests/previews; Glance
  widget logic; tile click logic; screenshot/manual verification via emulator/device.
- `rock3r/android-ux-skills` gates: `adaptive detect --tier 3`, `adaptive status`,
  `adaptive capture/test` on emulator reference sizes; motion `detect` after edits;
  `review-android-motion` before merging motion work.
- Manual device verification against the Bar 9 across routed VLANs/subnets (power, volume, input,
  notifications from another client, External Control already on, no-account flow).
