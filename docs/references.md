# References & clean-room boundaries

## Primary observations (this project)

- Device: BRAVIA Theatre Bar 9 (`HT-A9000`, model `0x2602`, fw `001.441`) on a routed VLAN,
  probed 2026-12-18. Raw captures and the APK analysis live outside this repo in
  `local analysis/` and are not committed.
- Official app: Sony | BRAVIA Connect `jp.co.sony.hes.home` 3.11.0, pulled from the user's
  reference Android phone. Used for protocol facts only (manifest, Flutter assets/config, GATT map,
  endpoint strings, component list). No code, assets or copy copied.
- On-device interface: mDNS `_sonysmarthome._tcp`, TCP 33336, HTTP 54545, gRPC 55051
  reflection/`GetCapabilities`.

## Prior art (protocol cross-checks; MIT-licensed unless noted)

| Project | What we used |
|---|---|
| [`steamEngineer/bravia-quad-homeassistant`](https://github.com/steamEngineer/bravia-quad-homeassistant) | TCP 33336 protocol reference, gRPC field paths/notify notes, gRPC↔TCP mapping, Seeds auth lifecycle, model compatibility notes |
| [`steamEngineer/pybravia-connect`](https://github.com/steamEngineer/pybravia-connect) | gRPC `ControlDeviceService` schema/wire notes, capability helper behavior |
| [`steamEngineer/sony-cispy`](https://github.com/steamEngineer/sony-cispy) | CIS-IP2 feature catalogue (used to broaden our TCP probe candidate list) |
| [`masahikotanaka0000/bravia-connect-ble`](https://github.com/masahikotanaka0000/bravia-connect-ble) | Tandem-over-BLE protocol summary, BLE advertisement fingerprint, BLE-only model behavior |
| [`kud/tutti`](https://github.com/kud/tutti) | Independent Bar 9 verification of TCP 33336 messaging/pacing/reducer semantics, HTTP 54545 management reads, LAN socket binding, Android adaptive/motion practice |

We cloned these only into `local analysis/prior-art/` for reading. No source files
are copied into Bravissima. If any prior-art code is ever reused, it must be done under its
MIT license with attribution; the default plan is independent reimplementation from the
specs in `docs/protocol/`.

## Documentation & standards

- Sony Help Guide, BRAVIA Theatre Bar 9 / Bar 8 — Network Settings (External Control
  description): https://helpguide.sony.net/ht/208283c/v1/en/contents/071_Network_Settings.html
- `rock3r/android-ux-skills` (local checkout `~/src/android-ux-skills`): `STANDARDS.md`,
  `design-android-ui`, `animate-compose`, `improve-android-adaptive`,
  `improve-android-motion`, `review-android-motion`, `optimize-android-motion`.
- Android developer docs: adaptive app quality guidelines, Jetpack Compose
  animation/Navigation 3, Glance app widgets, Quick Settings `TileService`, Network binding.

## Legal note

Interoperability reverse engineering of protocols for hardware you own is generally
protected (e.g. 17 U.S.C. § 1201(f) in the US, Article 6 of the EU Software Directive).
Sony, BRAVIA and BRAVIA Theatre are trademarks of their owners; Bravissima is unaffiliated
and uses names only to identify the hardware. Nothing here is legal advice. No Sony cloud
service is accessed by the app; credentials are never embedded.


## Third-party runtime libraries

- **Torph for Jetpack Compose** (MIT, © 2026 Chris Sinco, https://github.com/c5inco/torph-compose) —
  used at runtime for level-readout text morphing (`TextMorph` / `odometer()`). No code copied.
  License text: `docs/third-party/torph-compose-LICENSE.txt`.
