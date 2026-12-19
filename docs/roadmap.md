# Roadmap

Assumes **Option A** (accountless-first) from `scoping.md`; a seam is kept for an optional
gRPC transport later if the user wants it.

## M0 — Research, scoping, clean-room setup (done)

- [x] Analyze BRAVIA Connect 3.11.0 (manifest, Flutter assets,
      GATT map, cloud/local endpoints (artifacts kept outside repo).
- [x] Probe the Bar 9 across routed VLANs/subnets: mDNS, BLE GATT, TCP 33336, HTTP 54545, gRPC 55051.
- [x] Verify accountless bootstrap (`set system.externalcontrol on`) and push notifications.
- [x] Verify gRPC handshake rejects arbitrary HMAC keys; record capability JSON fixture.
- [x] Write protocol specs, device/app research, scoping matrix, architecture, UX brief.
- [x] Clean-room policy + external analysis store + `.gitignore`.

See [`ux/panel-2026-12-18.md`](ux/panel-2026-12-18.md) for the synthetic UXR triad sweep (Gemini Helium personas; Neon synthesis; Carbon UXD/PM), the 15 Must-Fix items and what landed in the polish pass.

## M1 — Protocol core (`:protocol`) — done

- Gradle project scaffold (`settings.gradle.kts`, `libs.versions.toml`, `:protocol`, `:app`),
  Kotlin 2.4, AGP 9.x, Gradle 9.x, minSdk 36 / target 37, Compose + Material 3 Expressive.
  Multi-device repository shape with one enabled device profile (HT-A9000).
- `:protocol` pure Kotlin/JVM:
  - JSON stream splitter (concatenated objects, partial reads, size caps) + tests.
  - Feature catalogue: kinds, vocabularies, notifies/poll flags; TcpJsonTransport; HTTP
    FCGI client/parsers; `DiscoveredDevice` + mDNS TXT parser.
  - Reducer: optimistic writes, ACK/notify/ERR/timeout rollback, availability cache,
    polling schedule, reconnect/backoff; fake TCP device simulator.
  - Redaction helpers (IP/MAC/serial/SSID/hex) + wire log ring.
- Tool: `tools/probe_bar9.py` (committed) used to validate the spec on hardware.
- **Exit:** `:protocol:test` green with fixtures; live smoke test against the Bar 9
  (read features, toggle night mode, notifications observed from a second connection).

## M2 — App foundation + design system — done

- `PRODUCT.md` validated by `design-android-ui` (`android-ux product check`).
- Run **Android UX Studio** with the user (Material 3 Expressive path) → `DESIGN.md` +
  theme files applied; `MOTION.md` created with `OPEN`/`DECIDED` entries.
- `:app` skeleton: Compose, Material 3 Expressive theme, Navigation 3 +
  `NavigationSuiteScaffold`, edge-to-edge, adaptive scene strategies, Hilt or manual DI,
  DataStore, Keystore placeholder, foreground/background connection lifecycle.
- Android manifest: permissions (`INTERNET`, `ACCESS_NETWORK_STATE`,
  `CHANGE_WIFI_MULTICAST_STATE`, `POST_NOTIFICATIONS` only if notifications used), no
  location/BLE needed for TCP/mDNS; exported components minimal; no orientation locks.
- **Exit:** debug build installs on an Android phone/emulator; navigable adaptive shell; Studio
  theme applied; `adaptive detect --tier 3` clean; unit tests pass.

## M3 — Onboarding + Remote UI — core done

- Discovery: NsdManager `_sonysmarthome._tcp`, manual IP entry, identity validation, store
  device, rediscovery offer.
- Onboarding flow: discover → connect → External Control bootstrap (one-time explainer
  + consent) → capability probe → success illustration.
- Remote screen: hero illustration (power/volume state), power, volume rail (Animatable),
  mute, input picker, sound field/360SSM, night mode, voice enhancer, sound effect mode
  (where supported), bass/rear levels, connection/standby/error states.
- Settings: Sound / HDMI / Bluetooth / General / Network groups, driven by probed
  availability (hidden when unsupported), pickers as M3 bottom sheets/dialogs.
- Device screen: model/firmware/network info, diagnostics (redacted), about/licences.
- **Exit:** full accountless flow on the Bar 9 across VLANs; reconnection/rollback verified;
  Compose previews + UI tests; adaptive reference sizes checked.

## M4 — Quick surfaces — done

- Quick Settings: main popup tile (`QuickControlsActivity`), toggle tiles (night mode,
  sound field, voice enhancer, power); pending-intent/Android 14+ compliance; optimistic
  toggles with rollback.
- Glance widgets: compact 2×2 and wide 4×1, responsive sizing, Material You colors, actions
  with short connection budget, cache updates.
- Optional: media-style notification/quick settings deep link; settings for surfaces.
- **Exit:** toggle power/volume/night mode from QS/widget with app cold; state reflected
  back within widget refresh; tests for tile/widget action logic.
- **Verified:** QS main popup + Night mode toggle driven with `cmd statusbar click-tile`
  against the live Bar 9 (volume keys 27→28→27, Night mode off→on→off); Glance 2×2 widget
  pinned via Settings → Add home-screen widget, +5 volume action confirmed on the bar
  (22→27) and warm-cache state refresh confirmed. `SurfaceLogicTest` covers tile/widget
  projection, clamping, and warm-cache fallback.

## M5 — Polish, accessibility, motion & adaptive audits — done for v1 (M5 exit verified)

- Original illustration set (hero, onboarding, connecting, standby, empty, error, sound
  modes) in Compose vector/Canvas + Lottie with resting frames and pause controls.
- Motion per `MOTION.md`: container transforms, cross-fades, predictive back, gesture
  velocity, reduced-motion resting states; no raw token literals; review with
  `review-android-motion`; optimize frame drops with `optimize-android-motion`.
- Accessibility pass: TalkBack, font scale, target sizes, contrast, focus order, labels.
- Run `improve-android-adaptive` audits + `adaptive capture`/`adaptive test` at phone
  portrait/landscape, foldable, tablet sizes; record device tests; fix all `fail`/`review`.
- Diagnostics/error copy polish; performance (cold start, scroll, widget update).
- **Exit:** adaptive Tier 3 static clean and device tests run; motion detection clean;
  no unredacted identifiers in diagnostics; release build signed locally (user-owned key).
- **Status:** original Canvas illustrations (soundbar scene, sound-field orb states) and
  launcher icon in place; motion bindings implemented and recorded `OBSERVED` in
  `MOTION.md` (human ratification remains yours); accessibility pass at 200% font, TalkBack
  announcements, contrast unit tests, 48 dp targets; 6-size adaptive test clean; DHCP tip,
  theme toggle, auto-discovery preference, volume-key stepping, mDNS unique-id IP healing,
  Bluetooth-mode IA split + pairing hint, scroll-tail audit and forget-revocation fallback
  landed; release APK signed locally and signature-verified. Remaining non-code gate:
  moderated real-user sessions on physical hardware; adaptive.json records 10 pass / 2 n/a
  and 5 honestly unverified device tests (Multi-Resume, trackpad click, stylus handwriting
  IME, text-field shortcuts, hover states).

## v1.0.0 — accountless scope complete (2026-12-19)

- All verified TCP 33336 features are exposed: power/volume/mute/input, sound field, 360SSM,
  virtualizer, Voice Enhancer, Voice Zoom + level, Night mode, iMAX, A/V sync, dual mono,
  DRC, Auto Volume, bass/rear levels, HDMI CEC/passthrough/standby link/ARC, Bluetooth
  quality/mode, auto/network-BT standby, auto update, device name, model/firmware/serial/
  region/language/manufacturer/timezone/temperature, network diagnostics, External Control
  consent + best-effort revocation.
- Pushes/unsupported names confirmed not on TCP (`audio.dtsdialogcontrol`, `swphase`, etc.)
  stay honestly hidden; HTTP 54545 read management is surfaced in Settings → Connection &
  diagnostics (connection type, internet status, Wi-Fi strength/SSID/security, IPv4/DHCP/
  gateway/DNS, IPv6, wired/wireless MACs, AirPlay name/status) with its own refresh + error
  handling. Firmware trigger and router WLAN admin actions remain intentionally excluded.
- Version bumped to **1.0.0**; signed release APK verified; tag `v1.0.0`.

## M6 — Phase 2: research / optional (only if the user opts in)

- **Optional gRPC transport (1.2.0):** Sony Seeds OAuth PKCE sign-in from the app,
  automatic session-key refresh (1 h before expiry + reactive retry + WorkManager ~8 h
  background refresh while unused, battery/background-restriction detection with settings
  shortcut), encrypted Keystore storage, no-backup, sign-out wipe,
  manual key import fallback, HMAC handshake/GetStates/
  Exec/Notify, now-playing/transport on Remote and curated extended sound/speaker settings
  under Sound; Sony account management lives in Settings › Sony account. Accountless mode remains zero-cloud. Real-key hardware smoke test is
  manual/private; Sound Field Optimization, test tones, firmware triggers and BLE-only models
  remain research tracks.
- **BLE-only models** (HT-B600 family): Tandem-over-BLE transport, device registration/Wi-Fi
  sharing onboarding, capability alias mapping.
- **Sound Field Optimization** feasibility (SGPS/RAEE/SLM): needs own audio measurement and
  algorithm; no Sony calibration data/ONNX model. Research spike only after v1.
- **Firmware update** flow (HTTP/gRPC triggers) with explicit consent.
- Multi-device / multi-model management, TV companion features, other form factors.
