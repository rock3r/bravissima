# Scoping

## Problem

Sony's official **BRAVIA Connect** app (`jp.co.sony.hes.home`) requires a Sony account and
is unpleasant for routine control of a soundbar that lives on the LAN. The phone can route
to the soundbar's VLAN, the soundbar speaks unauthenticated local protocols, and yet the
official app gates everything behind cloud auth.

## Goals

1. **Accountless**: never require a Sony account, OAuth, or cloud service to discover,
   enable, configure, or control the soundbar.
2. **Cross-VLAN**: works with the phone and soundbar on different VLANs/subnets (unicast
   works; mDNS via reflector or stored IP).
3. **Fast surfaces**: home-screen widgets and Quick Settings toggles/popups.
4. **Feature parity**: cover the official app's soundbar features as fully as the device
   exposes locally, and document the gaps honestly.
5. **Design**: native Android app, Material 3 Expressive, adaptive across phone / foldable /
   tablet, smooth purposeful motion, original illustrations, built with
   `rock3r/android-ux-skills`.

## Non-goals (v1)

- No Sony TV remote / Google TV / app-list features (the official app also controls BRAVIA
  TVs; Bravissima v1 is a soundbar controller).
- No Sony account sign-in, no cloud sync, no ads/analytics.
- No firmware flashing (display current version only; link to Sony's official path if
  needed).
- No copying of Sony assets, copy, event data, calibration data or code.
- No iOS app.
- No BLE-only soundbar models in v1 (see `research/device-bar9.md`; BLE is not a control
  path on the Bar 9).

## Constraints (verified on the reference device)

| Constraint | Evidence |
|---|---|
| Reference device | BRAVIA Theatre Bar 9 (`HT-A9000`, model type `0x2602`, fw `001.441`, EU) |
| Cross-VLAN reachability | Across routed VLANs/subnets: TCP 33336, HTTP 54545, gRPC 55051 reachable; mDNS `_sonysmarthome._tcp` visible |
| Accountless control exists | TCP 33336 is unauthenticated; `set system.externalcontrol on` works while it is off |
| Accountless push state | TCP `notify` messages broadcast to connected sockets |
| Accountless diagnostics | HTTP 54545 FCGI reads network/system info |
| gRPC requires account | `ConfirmKeys` rejects keys not issued by Sony Seeds; dummy key → `INVALID_ARGUMENT` |
| BLE cannot control Bar 9 | GATT discovery shows no Tandem SSH service (`5b833e25` absent) |
| No accountless transport for gRPC-only features | Only `GetCapabilities` / `ConfirmSignin` / `StopNotifyStates` answered unauthenticated |

During the reverse-engineering probe we sent `set system.externalcontrol on` to the bar;
**External Control is currently enabled on the device** as a result. It is a normal device
setting the app would need anyway.

## Transport strategy

| Plane | Role in Bravissima | Auth |
|---|---|---|
| TCP `:33336` JSON | **Primary control plane**: state, commands, notifications, bootstrap of External Control | none |
| HTTP `:54545` FCGI | **Diagnostics / management (read-mostly)**: network info, device name, firmware version | none |
| mDNS `_sonysmarthome._tcp` | Discovery + TXT model/capability hints; fallback to stored IP | none |
| BLE | Not used for Bar 9 (setup only services); future BLE-only models | n/a |
| gRPC `:55051` | **Deferred optional mode** for features only it exposes; needs user-supplied Sony Seeds keys | Seeds HMAC |

## Feature parity matrix — BRAVIA Connect vs Bravissima v1 (accountless)

Legend: ✅ = accountless via TCP/HTTP; ◐ = partial / value differs / needs probe; ✗ = not
available accountless (gRPC/auth plane only); 🔬 = research/not clean-room in v1.

### Remote / everyday controls

| Official app feature | Accountless path | Status |
|---|---|---|
| Power on/off | TCP `main.power` | ✅ |
| Volume 0–100 | TCP `main.volumestep` | ✅ |
| Mute | TCP `main.mute` | ✅ |
| Input / source select | TCP `main.input` (`tv`, `hdmi1`, `spotify`, `bluetooth`, `airplay2` detect-only) | ✅ |
| Sound field on/off | TCP `audio.soundfield` | ✅ |
| Sound effect mode (360SSM / Dolby Speaker Virtualizer / Neural:X) | gRPC `sound_setting.sound_effect`; TCP has `audio.360ssm` + `audio.virtualizer` but the mode-selection vocabulary is not confirmed | ◐ / ✗ |
| 360SSM toggle | TCP `audio.360ssm` read-only on 001.441 (`set` ERR); gRPC `sound_effect` mode when signed in | ◐ |
| Night mode | TCP `audio.nightmode` | ✅ |
| Voice Enhancer | TCP `audio.voiceenhancer` (`upon`/`upoff`) | ✅ |
| Voice Zoom / level | signed-in gRPC `sound_setting.voice_zoom.on_off` + `.voice_zoom` (−15…15) with `.availability` / `.unavailable_reason`; TCP writes rejected on 001.441 | ✅ signed-in only, explained when unavailable |
| Vertical Surround Engine | signed-in gRPC `playback_control.virtualizer` (read-only status) | ✅ read-only status; no standalone toggle |
| Bass level | TCP `main.bassstep` (−10…10 with sub; min/mid/max without) | ✅ |
| Rear speaker level | TCP `main.rearvolumestep` | ✅ |
| Subwoofer level | gRPC `sound_setting.volume.subwoofer`; TCP only has `main.bassstep` | ✗ (bass ◐) |
| iMAX Enhanced | TCP `audio.imaxmode` | ✅ |
| DRC | TCP `audio.drangecomp` (poll) | ✅ |
| Auto Volume | TCP `audio.aav` (poll) | ✅ |
| AV sync | TCP `audio.avsync` (single value; gRPC splits ARC/HDMI auto/manual) | ◐ |
| Dual mono | TCP `audio.dualmono` | ✅ |
| Now playing (title/artist/album/art/position/format) | gRPC `playback_control.*` | ✗ |
| Transport play/pause/prev/next | gRPC `playback_control.playback_command` | ✗ |
| Device on/off state in widgets/QS | TCP `main.power` / `main.volumestep` / `main.mute` | ✅ |

### Settings tree for the Bar 9 (45 leaf settings in the official app config)

| Setting group / item | Official app path | Accountless | Notes |
|---|---|---|---|
| Wireless speaker connection status / history | gRPC `speaker_connection_setting.*` | ✗ | not on TCP |
| Wireless frequency band | gRPC `speaker_connection_setting.wireless_frequency_band` | ✗ | |
| Wireless speaker connection quality (LDAC-style) | gRPC (`speaker_connection_setting.connection_quality` absent from local caps) | ✗ | |
| Sound Field Optimization (SGPS/RAEE/SLM measurement) | gRPC `sound_optimization.*` + phone mic + proprietary assets/ONNX | 🔬 | major research item |
| Sound effect mode (see above) | gRPC `sound_setting.sound_effect` | ◐ / ✗ | |
| 360SSM height | gRPC `speaker_sound_setting.360ssm_height` (not in local caps) | ✗ | |
| iMAX Enhanced | TCP `audio.imaxmode` | ✅ | |
| Acoustic Center Sync (center speaker mode/distance) | gRPC `speaker_sound_setting.center_speaker_*` | ✗ | |
| Test tone (user focus / playback focus) | gRPC `speaker_sound_setting.testtone_*` | ✗ | |
| DSEE Ultimate | gRPC/cloud (`sound_setting.dsee_ultimate`, not in local caps) | ✗ | |
| DRC | TCP `audio.drangecomp` | ✅ | |
| DTS Dialog Control | gRPC `sound_setting.dts_dialog_control` | ✗ | |
| AV sync (ARC / HDMI auto / manual) | TCP `audio.avsync` single slider; gRPC has ARC, HDMI auto & manual separately | ◐ | TCP `tv.avsync` read-only detail exists |
| Auto Volume | TCP `audio.aav` | ✅ | |
| Subwoofer phase | gRPC `speaker_sound_setting.sw_phase` | ✗ | |
| HDMI CEC (Control for HDMI) | TCP `hdmi.cec` | ✅ | |
| TV power-off interlock (CEC power off sync) | gRPC `system_setting.cec_power_off_sync` | ✗ | |
| HDMI standby through | TCP `hdmi.standbylink` / `hdmi.passthrough` | ✅ | terminology to confirm |
| eARC / audio return | TCP `hdmi.audioreturnchannel` (`off`/`arc`/`earc`, negotiate) | ✅ read; writing likely ineffective | |
| HDMI signal format | gRPC path not in local caps; TCP unsupported; app setting exists | ✗ | |
| Dual-screen TV video output | gRPC/cloud only | ✗ | |
| Bluetooth connection quality (RX codec) | TCP `bluetooth.connectionquality` | ✅ | |
| Bluetooth pairing / input guide | TCP `main.input=bluetooth` + `bluetooth.mode` `Off` → 500 ms → `RX` (verified ACK + pairing light on Bar 9); signed-in gRPC `bluetooth_setting.pairing_mode` + pairing status/result; app offers Pair this phone (opens Bluetooth settings) / Pair another device | ✅ | |
| Auto standby | TCP `system.autostandby` | ✅ | |
| Network/Bluetooth standby | TCP `system.netbtstandby` | ✅ | |
| Auto update | TCP `system.autoupdate` | ✅ | |
| Display dimmer | gRPC `system_setting.dimmer`; TCP unsupported | ✗ | |
| Device name | TCP `system.devicename`; HTTP `network.devicename` | ✅ | |
| System info (model, fw, serial, addresses, temp) | TCP read + HTTP read | ✅ | serial/temperature diagnostics-only |
| Software licence | static; reproduce our own notices | ✅ (own text) | do not copy Sony text |
| Network connection info | HTTP + TCP | ✅ | |
| Account management (user list) | gRPC `account_info.*` / cloud; not applicable without account | n/a | |
| External Control | TCP `system.externalcontrol` | ✅ | bootstrap only |
| Device EULA / privacy | cloud/device text | n/a | omit |
| Easy initial setup / tutorials / 360RA & Spotify guides | app static assets | ◐ | own onboarding/help copy only; Spotify Connect setup guide + Open/Get Spotify + read-only `playback_control.spotify.status` |
| Firmware update progress | gRPC `fw_update.*` / HTTP `fw.*` | ◐ | show current version; updating out of scope v1 |

### Other official app features

| Feature | Accountless? | Plan |
|---|---|---|
| Discover devices on LAN (mDNS) | ✅ | NsdManager + manual IP fallback |
| Device setup / Wi-Fi provisioning | setup only via BLE + cloud | Out of scope; device is already on Wi-Fi |
| Multi-user account registration, 20 users | cloud | Not applicable |
| Push notifications (new features, promos) | cloud | None (no telemetry) |
| TV control / TV settings / app launcher | separate protocols | Out of scope (soundbar only) |
| Firmware update | partial | Display version + release notes link; no flashing v1 |
| Sound Field Optimization calibration | 🔬 | Deferred research; tied to Sony calibration/ONNX assets |
| Test tone | gRPC only | ✗ accountless (list as gap) |
| Support / chatbot | cloud | none |

## The parity tension (decision needed from the user)

"All features the official app supports" and "no Sony account" conflict for the gRPC-only
items above (now-playing/transport, several sound/speaker settings, calibration flows).
Options:

- **A — Accountless-first (recommended):** ship everything TCP/HTTP gives; show gRPC-only
  settings as unavailable where the device does not expose them locally. Honest and
  robust; no cloud.
- **B — Optional expert gRPC mode:** same as A, plus an opt-in "import Sony Seeds session
  keys" path for people who already have keys (never required, never prompts at first
  run). Adds now-playing/transport and extra settings where the device accepts them.
- **C — Full parity with optional one-time sign-in:** contradicts requirement 1 unless the
  user accepts it as optional.

The docs and roadmap assume **A** with a clean seam for **B** later.

## Product & design requirements

- Native Android: Kotlin, Jetpack Compose, Material 3 **Expressive**, minSdk 26, target 37
  (device runs Android 17 / API 37; official app minimum is 26).
- Adaptive from day one per `improve-android-adaptive`: unlocked orientation, resizeable,
  `NavigationSuiteScaffold` (`NavigationBar` < 600 dp / `NavigationRail` ≥ 600 dp), Navigation 3
  scene strategies (list-detail / supporting pane), `GridCells.Adaptive`, edge-to-edge with
  insets, state preserved in `rememberSaveable`/`ViewModel`.
- Motion per `animate-compose` and `android-ux-skills`: project `MOTION.md`, tokens from
  `MaterialTheme.motionScheme`, no raw `tween(300)` literals, usage-frequency gating,
  reduced-motion resting states, gesture velocity handoff, pause controls for illustrative
  loops.
- Visual identity per `design-android-ui`: write/validate `PRODUCT.md` (interview), run the
  Android UX Studio for color/typography/shape, apply resulting `DESIGN.md`, then build
  adaptive with the design system.
- Original illustrations only: vector/Compose-drawn or our own Lottie animations (soundbar,
  sound waves, speakers); never Sony artwork, icons, fonts, videos or calibration assets.
- Surfaces beyond the phone UI:
  - **Quick Settings tile (main)** — tap opens a compact popup (dialog-style Activity via
    `TileService` `startActivityAndCollapse`): power, volume slider, mute, input, night
    mode, sound field.
  - **Quick toggle tiles** — optional fixed tiles (Night mode, Sound field, Voice
    enhancer, Power) or a single configurable tile; ensure Android 14+ pending-intent
    rules and that tiles never block on I/O.
  - **Glance widgets** — compact (2×2) and wide (4×1) widget with power/mute/volume/input
    and sound toggles; tap targets call short foreground/background work; state refreshed
    from cached value + on interaction (no always-on service).
  - **Media-style notification (optional, later)** — controls + session name; not required
    by v1 but designed into the architecture.
- Accessibility: ≥ 48 dp targets, TalkBack labels, live regions for state changes, respects
  font scale, no reliance on color alone, reduced-motion support.
- Privacy/security: no telemetry, no analytics, no ads; diagnostics redact IP/MAC/serial/
  SSID/device name by default; secrets (if optional gRPC keys ever exist) in Keystore,
  excluded from backup.

## Decisions (2026-12-18)

1. **Accountless-first + gRPC in phase 2** — v1 ships everything TCP 33336 / HTTP 54545
   expose; gRPC-only features are phase 2 behind optional user-supplied Seeds keys.
2. **Name/package** — Bravissima, `dev.sebastiano.bravissima`.
3. **Scope** — architected for multiple devices; the HT-A9000 / BRAVIA Theatre Bar 9 is the
   verified reference. Experimental TCP probing for other BRAVIA Connect Wi-Fi models lives
   in `docs/hardware.md`; BLE-only models are not supported.
4. **Min Android** — minSdk 36 (Android 16), target 37. No legacy-device compromises.
5. **Design** — Material 3 Expressive, adaptive, purposeful smooth motion, original
   illustrations, using `rock3r/android-ux-skills`.
6. **External Control** — the app auto-enables it on first connect with a one-time
   explainer (approved).
7. **Quick surfaces** — one "Soundbar" popup tile (power, volume, mute, input, night mode,
   sound field) + toggle tiles (Night mode, Sound field, Voice enhancer, Power); widgets
   2×2 compact and 4×1 wide (approved).
8. **Sound Field Optimization** (phone-mic calibration) — deferred to phase 2.

## Open questions for the user

1. **Firmware updates**: display current version only (proposed), or investigate update
   triggers later?
2. **Design sources**: any palette/font/Figma to seed Android UX Studio, or start clean
   with Material 3 Expressive + dynamic color?
