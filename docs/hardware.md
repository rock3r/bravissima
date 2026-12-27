# Hardware support

Bravissima's accountless control path is Sony's local LAN interface (mDNS `_sonysmarthome._tcp`,
TCP 33336 External Control, optional HTTP 54545 management). **HT-A9000 / BRAVIA Theatre Bar 9**
is the verified reference device. Since v2.1.0, Bravissima also includes **experimental** probing for
other BRAVIA Connect soundbars and home-theatre systems that expose TCP 33336.

## What Sony's official app supports

Sony's public "[BRAVIA Connect] app compatible models" article (support article 00338136 /
00305900, updated 2026-11-26; wording varies by region) lists:

### Sound bars & home theatre systems

| Sony marketing name | Model code(s) | Official app link | Bravissima accountless LAN support |
| --- | --- | --- | --- |
| BRAVIA Theatre Bar 9 | HT-A9000 | Wi-Fi | **Verified** (TCP + signed-in gRPC features tested as available) |
| BRAVIA Theatre Bar 8 | HT-A8000 | Wi-Fi | **Experimental** TCP |
| BRAVIA Theatre Bar 7 | HT-A7100 | Wi-Fi | **Experimental** TCP |
| BRAVIA Theatre Quad | HT-A9M2 | Wi-Fi | **Experimental** TCP |
| BRAVIA Theatre Trio | HT-A8 | Wi-Fi | Not yet: TCP 33336 is blocked on the Trio; needs a gRPC-only connection path |
| BRAVIA Theatre Bar 5 | HT-B500, HT-BC50, HT-BD50 | Bluetooth LE | Not supported: Bluetooth-only model |
| BRAVIA Theatre Bar 6 | HT-B600, HT-BD60 | Bluetooth LE | Not supported: Bluetooth-only model |
| BRAVIA Theatre System 6 | HT-S60 | Bluetooth LE | Not supported: Bluetooth-only model |
| HT-S2000 | HT-S2000 | Bluetooth LE | Not supported: Bluetooth-only model |
| HT-AX7 | HT-AX7 | Bluetooth LE | Not supported: Bluetooth-only model |

Also included in the experimental TCP registry: **HT-A9 / BRAVIA Theatre A9** (community-verified
TCP, not on Sony's BRAVIA Connect list — Sony's earlier Music Center model).

Sony's article also lists BRAVIA TVs (A95L, BRAVIA 5/7/7 II/8/9/9 II). Bravissima currently
targets soundbars and home-theatre systems only; TV control is out of scope.

### How these support tiers were determined

- Sony's official compatible-model list gives the product list and whether Wi-Fi or Bluetooth LE
  is the app link.
- The MIT-licensed community project
  [`steamEngineer/bravia-quad-homeassistant`](https://github.com/steamEngineer/bravia-quad-homeassistant)
  documents the local transport matrix verified by owners:

  | Model | TCP 33336 | gRPC 55051 |
  | --- | --- | --- |
  | HT-A9M2 (Quad) | ✓ | ✓ |
  | HT-A8000 (Bar 8) | ✓ | partial |
  | HT-A9000 (Bar 9) | ✓ (also verified by Bravissima) | ✓ (signed-in features Bravissima uses) |
  | HT-A9 | ✓ | ✗ |
  | HT-A8 (Trio) | ✗ (blocked) | ✓ |
  | HT-B600/BD60, HT-S60, HT-AX7, HT-S2000 | Bluetooth only | — |

- Public Sony help-guide / app-store notes (and the local APK's UI strings) also show the
  Bluetooth-only nature of the Bar 5/6, System 6 and HT-S2000 family and regional aliases
  `HT-BC50`, `HT-BD50`, `HT-BD60`.

## What experimental support does in the app

- **Discovery:** the model catalogue resolves known marketing names and codes from mDNS
  (`imName` / instance name) and subnet scans (`system.modeltype`). Recognised Wi-Fi models are
  connectable and labeled **Experimental — untested**; Bluetooth-only and gRPC-only models are
  shown with the reason they cannot connect accountlessly; unknown devices stay unsupported.
- **Control:** on connect, Bravissima probes the same TCP feature catalogue and only exposes
  controls the bar actually answers. Shell/Quick Settings/widgets follow the probed features.
- **Consent:** first-connect still reads `system.externalcontrol` read-only and only asks to
  enable it when it is actually off.
- **3D scene:** only the HT-A9000 has a modelled Filament stage. Other models get a neutral
  generic soundbar graphic instead of pretending to be a Bar 9.
- **gRPC:** signed-in features are untested on other models. Their capability availability
  flags are honoured where available, but some models (e.g. Trio HT-A8) reject bulk queries
  containing unadvertised paths, and HT-A8 cannot be discovered/connected through the TCP-only
  path yet.

## Not yet supported

- Bluetooth LE (Tandem) control for Bar 5/6, System 6, HT-S2000, HT-AX7.
- gRPC-only connections for HT-A8 (Trio).
- Model-specific accessory layout discovery beyond the fixed rigs and gRPC model-name mapping;
  the full clean-room unit library and runtime rig selection are documented in
  [`docs/3d-models.md`](3d-models.md).
- Older Sony soundbars outside the official BRAVIA Connect list (HT-A3000/A5000/A7000 etc.),
  although some may expose TCP 33336; use **Search options → IP address** to try one and report
  what the probe finds.

If you test an experimental model, a log of which TCP features were available/unavailable and
the model/firmware string (no accounts, keys, MACs, IPs or serials) is enough to turn it into a
verified model.

## Sources

- Sony support: "BRAVIA Connect app compatible models" — https://support.sony.jp/electronics/support/articles/00305900
  (also https://www.sony.com/electronics/support/articles/00305900)
- Sony support: optional speakers / BRAVIA Connect compatible devices — https://www.sony.com/electronics/support/articles/00345716
- `steamEngineer/bravia-quad-homeassistant` README, "Device compatibility" — https://github.com/steamEngineer/bravia-quad-homeassistant#device-compatibility
- `docs/references.md` for the clean-room policy and prior-art credits.
