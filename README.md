# Bravissima

A native Android controller for Sony BRAVIA Theatre soundbars — no Sony account, no cloud,
phone on any VLAN as long as it can route to the soundbar's LAN address.

Built first for the **BRAVIA Theatre Bar 9 (`HT-A9000`, model type `0x2602`, firmware
`001.441`)**, capability-driven so the same app can cover other BRAVIA Connect soundbars.

> Status: **v2.1.0 — Signal Console**. A bold redesign of Bravissima in warm anodised
> aluminium and signal orange: a rebuilt Remote with a live Filament 3D speaker scene, a
> cinematic 3D onboarding intro, a discovery flow with direct IPv4 and subnet-range
> scanning, Wireless speakers management, updated adaptive icon, and the full accountless
> feature set (all TCP 33336 controls/settings, HTTP 54545 diagnostics, mDNS + manual
> discovery, External Control consent/revocation, Quick Settings tiles, popup sheet and
> Glance widgets). **v2.1** adds experimental multi-model support for BRAVIA Connect
> Wi-Fi soundbars/home-theatre systems and a 29-unit clean-room 3D model library with
> runtime rig/accessory selection. Verified on the BRAVIA Theatre Bar 9 and Android
> 16/17 emulators. The authenticated gRPC plane (Sony Seeds keys) adds now-playing/transport
> and extended sound/speaker settings (Voice Zoom, HDMI A/V sync, speaker link management);
> credentials are Keystore-encrypted and the default accountless mode never calls Sony
> cloud services. Sound Field Optimization, firmware update flow and TV control remain
> phase 2 / out of scope. See `docs/protocol/grpc.md`, [`docs/scoping.md`](docs/scoping.md),
> [`docs/hardware.md`](docs/hardware.md), [`docs/3d-models.md`](docs/3d-models.md),
> [`docs/roadmap.md`](docs/roadmap.md), [`docs/ux/panel-2026-12-18.md`](docs/ux/panel-2026-12-18.md),
> and [`docs/ux/uxd-panel-2026-12-19.md`](docs/ux/uxd-panel-2026-12-19.md).

## Why this exists

Sony's **BRAVIA Connect** app (`jp.co.sony.hes.home`) requires a Sony account, even though
the soundbar is on your LAN, and is frustrating to use for ordinary control. Bravissima
replaces it with a native, accountless Android app plus widgets and Quick Settings
surfaces.

## Screenshots

<p align="center">
  <img src="https://static.sebastiano.dev/public/e12e9613-e57e-45b3-a9c6-a998ca5a7fd1.png" width="31%" alt="Remote with connected 3D soundbar">
  <img src="https://static.sebastiano.dev/public/0cc1563d-3692-41e9-80c5-2171bcbd28c1.png" width="31%" alt="Sound console">
  <img src="https://static.sebastiano.dev/public/45a7d024-ce7d-4415-98b0-639d1a54134c.png" width="31%" alt="Settings">
</p>
<p align="center">
  <img src="https://static.sebastiano.dev/public/9ff9921a-3277-46a4-a35e-66e558238d1d.png" width="31%" alt="Onboarding search with 3D soundbar">
  <img src="https://static.sebastiano.dev/public/c7a476cc-94e3-4eb7-bc97-2c16b85130e4.png" width="31%" alt="Search options bottom sheet">
</p>

## Hardware support

BRAVIA Connect's official soundbar/home-theatre list spans the BRAVIA Theatre Bar 5–9, Quad,
Trio, System 6, HT-S2000 and HT-AX7. Bravissima **verifies** the HT-A9000 (BRAVIA Theatre Bar 9)
and now carries **experimental** accountless TCP support for the Wi-Fi models that expose
TCP 33336 (Bar 8 / HT-A8000, Bar 7 / HT-A7100, Quad / HT-A9M2, and community-verified HT-A9).
Bluetooth-only models and the gRPC-only Trio are listed with their status in
[`docs/hardware.md`](docs/hardware.md). Clean-room 3D unit models for the supported systems
and accessories are catalogued in [`docs/3d-models.md`](docs/3d-models.md).

<p align="center">
  <img src="https://static.sebastiano.dev/public/7da3082d-fa44-4507-95fe-7db6de66806b.png" width="82%" alt="Clean-room 3D model lineup of supported BRAVIA Theatre systems and accessories">
</p>

## Hard requirements

1. **No Sony account** to discover, enable, configure or control the soundbar.
2. **Works across VLANs.** The phone and soundbar can sit on different VLANs/subnets;
   unicast LAN traffic across the routed boundary works. mDNS discovery runs first; when it
   finds nothing, the **Search again | gear** split button opens a bottom sheet with direct
   IPv4 entry or a subnet probe (TCP 33336 `system.modeltype`) over `/22`–`/30` ranges
   (default `/24`), for networks without an mDNS reflector; once connected, the device is
   remembered and reconnects automatically.
3. **Widgets + Quick Settings toggles and popups** for fast everyday control.
4. **Feature parity** with the official app, to the maximum extent the device exposes
   without Sony cloud credentials (see the parity matrix in `docs/scoping.md` for the
   exact gaps).
5. **Design:** **Signal Console** — a brand-first warm aluminium/graphite instrument hybrid:
   Teenage-Engineering-like hard-key discipline, monospaced counter and vertical fader, with
   Material 3 Expressive springs, adaptive rail/two-pane layouts and accessibility beneath.
   Original technical linework/glyphs only. See `DESIGN.md`, `MOTION.md` and [`docs/ux/`](docs/ux/).

## What we learned (verified on a BRAVIA Theatre Bar 9)

| Thing | Finding |
|---|---|
| Official app | `jp.co.sony.hes.home` 3.11.0 — Flutter (Dart 3.11.5) with a native Android shell. Acquires Sony Seeds OAuth tokens and per-device session keys from the cloud. |
| Local control (accountless) | **TCP 33336 JSON** (legacy IP control) works without any authentication and pushes `notify` state updates to every connected client. |
| Enabling it | When External Control is off, TCP `set system.externalcontrol = on` succeeds **unauthenticated**. Verified on the Bar 9: all control features came alive immediately. |
| Discovery | mDNS `_sonysmarthome._tcp` → `sonyaudio.local:55051` with TXT record (`imName=HT-A9000`, `mNumber=0x2602`, `fwVer=001.441`, `ipAddr=…`). Works across routed VLANs when an mDNS reflector is present. |
| Management HTTP | `:54545` serves a lighttpd web UI and `POST /fcgi-bin/request.fcgi` (`http_get`/`http_set`), useful for network info, device name, firmware status. |
| BLE | The Bar 9 exposes only setup/registration/Wi-Fi-sharing GATT services (`5b833e0b`, `5b833e0e`, `5b833e0f`, `5b833e11`). It does **not** expose the Tandem-over-BLE control service (`5b833e25`), so BLE is not a control path on this model. BLE-only models (e.g. HT-B600) are different. |
| gRPC `:55051` | `ControlDeviceService`: full push/now-playing/extended-settings surface, but `ConfirmKeys` requires Sony Seeds-issued HMAC keys (a dummy key is rejected with `INVALID_ARGUMENT`). Only `GetCapabilities`, `ConfirmSignin` and `StopNotifyStates` answered without valid credentials. |
| Capabilities | Unauthenticated `GetCapabilities` returns a 238-entry JSON schema for this device; stored in [`docs/protocol/fixtures/`](docs/protocol/fixtures/capabilities_hta9000_001.441.json). |

**Bottom line:** TCP 33336 + HTTP 54545 + mDNS cover a large, accountless set of features
(power, volume, mute, inputs, sound field, 360SSM, virtualizer, night mode, DRC,
Auto Volume, AV sync, dual mono, iMAX, HDMI CEC/passthrough/standby link/eARC, Bluetooth
quality, standby/auto-update, device info, diagnostics). Features that exist only on the
gRPC/auth plane (now-playing metadata, transport controls, some speaker/calibration settings,
DTS Dialog Control, SW phase, center speaker sync, test tones, DSEE, 360SSM height) are
listed in the parity matrix. A future optional gRPC transport can cover them *if* the user
supplies Sony Seeds keys; v1 never requires an account.

## Repo layout

```
docs/
  scoping.md              goals, constraints, feature parity matrix, decisions, open questions
  architecture.md         app modules, transports, state, widgets/QS, security, networking
  roadmap.md              milestones and acceptance criteria
  research/
    official-app.md       BRAVIA Connect app analysis (package, components, GATT, assets, cloud)
    device-bar9.md        observations on the Bar 9 (mDNS, BLE, ports, HTTP, TCP, gRPC)
  protocol/
    discovery.md          mDNS + BLE advertisement fingerprint
    lan-tcp.md            TCP 33336 JSON protocol, feature catalog, notifications
    http-management.md    HTTP 54545 FCGI protocol
    ble-gatt.md           Sony GATT service/characteristic map; Tandem Over BLE summary
    grpc.md               ControlDeviceService, auth, why it needs Sony account
    fixtures/             device-observable fixtures (capabilities JSON, probe results)
  ux/
    design-brief.md       Material 3 Expressive, adaptive, motion + illustration direction
    panel-2026-12-18.md   Synthetic UXR triad findings, fixes and remaining follow-ups
    uxd-panel-2026-12-19.md Synthetic craft UXD panel (6 UXD experts + director) decisions
  references.md           prior art and clean-room boundaries
  third-party/
    torph-compose-LICENSE.txt  MIT notice for Torph text morphing
tools/
  probe_bar9.py           accountless TCP probe: reads features, pushes notifications
LICENSE                   Apache License 2.0
NOTICE                    copyright and third-party notices
PRODUCT.md                product facts (android-ux-skills)
DESIGN.md                 Material 3 Expressive design tokens
MOTION.md                 motion language contract
```

Research artifacts (APK copies, decompiled output, extracted strings, prior-art clones) live
**outside this repo** and are never committed.

## Clean-room policy

This is a clean-room interoperability reimplementation of the **wire protocols** observed
on the device and in captures:

- No Sony source code, decompiled code, binaries, fonts, images, sounds, calibration data
  or other assets go into this repository.
- Decompiling the official app is used only to learn protocol facts, which are written
  down as specifications in `docs/protocol/`. Implementation is written from those specs.
- Prior-art descriptions (MIT-licensed community projects) are used as protocol
  cross-checks and credited in [`docs/references.md`](docs/references.md); no code is
  copied.
- Device-specific identifiers (IPs, MACs, serial numbers, friendly names) are not committed.
- Interoperability and reverse engineering for interoperability are protected in many
  jurisdictions (e.g. 17 U.S.C. § 1201(f), EU Software Directive Art. 6). This is not legal
  advice; use on hardware you own.

## Building & local release signing

- `./gradlew :protocol:test :app:testDebugUnitTest :app:assembleDebug` (protocol + app unit
  tests, including synthetic-key gRPC wire/client tests).
- `./gradlew :app:assembleRelease` signs with a locally owned keystore read from
  `~/.bravissima-release/keystore.properties` (override path with
  `BRAVISSIMA_KEYSTORE_PROPERTIES`); the key and passwords live outside the repo and are
  never committed. Back up that folder if you distribute builds.

## License

Licensed under the **Apache License, Version 2.0** — see [`LICENSE`](LICENSE) and
[`NOTICE`](NOTICE). Third-party notices are listed in `NOTICE` and
[`docs/third-party/`](docs/third-party/).
