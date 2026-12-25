# LAN TCP control protocol — port 33336

This is the accountless control plane Bravissima uses for the Bar 9. It is a compact
line-oriented JSON protocol (legacy Sony IP control, also called CIS-IP2 in community
work). No authentication, no TLS, no cloud.

Verified on the Bar 9 (`HT-A9000`, fw `001.441`) on 2026-12-18 across routed VLANs/subnets.

## Bootstrap: External Control

The device must have **External Control** enabled (`system.externalcontrol = on`).
With it off, all control features answer `"ERR"`. The device accepts the toggle without
authentication even while it is off:

```json
→ {"id":2,"type":"set","feature":"system.externalcontrol","value":"on"}
← {"id":2,"type":"result","value":"ACK"}
→ {"id":3,"type":"get","feature":"system.externalcontrol"}
← {"feature":"system.externalcontrol","id":3,"type":"result","value":"on"}
→ {"id":4,"type":"get","feature":"main.power"}
← {"feature":"main.power","id":4,"type":"result","value":"on"}
```

Bravissima flow on connect/onboarding:

1. Open TCP to `<host>:33336` (timeout ~2 s). If refused → not this transport.
2. `get system.externalcontrol`.
   - `on` → proceed.
   - `off` → `set system.externalcontrol on`, then re-`get` to confirm. If the user does not
     want the app to change device settings, show a one-time explanatory prompt (it is a
     persistent setting on the bar; the official app exposes the same switch).
   - `ERR` on read (older/other models) → still try the rest; capability-gate by probing.
3. Probe identity (`system.modeltype`, `system.version`) and then feature availability
   (`get` each known feature once; cache which answered vs `ERR`).

`system.externalcontrol` is deliberately hidden from the UI (never toggled off from the
app: it would cut the app's own socket). Reset procedure on Sony's help guide notes that
External Control settings survive a device reset — keep this in mind when offering reset
instructions.

## Framing

- **Client → device:** one JSON object per request, terminated by `\n`.
- **Device → client:** a stream of JSON objects that are **not reliably newline-delimited**.
  Multiple objects can arrive concatenated in one TCP read, and notifications can be
  interleaved between a result and the next read. Parse incrementally with a JSON value
  parser (e.g. `kotlinx.serialization` `Json.decodeFromStream`-style streaming or a
  brace-depth/`raw_decode` loop), never by `readLine()`.
- UTF-8. Objects are small (≤ ~1 KB); accept reads up to a safe cap (e.g. 64 KB) and reject
  malformed batches without killing the connection unless the stream framing is broken.
- **Requests must be paced.** Community work reports the bar handles one request at a time
  (tutti paces three in flight, 60 ms apart, 1.5 s each). A conservative client keeps a
  single in-flight request with a small queue and ~50–60 ms between writes; notifications
  arrive asynchronously.

## Message shapes

### Get

```json
{"id":3,"type":"get","feature":"main.power"}
```

Result:

```json
{"feature":"main.power","id":3,"type":"result","value":"on"}
```

### Set

```json
{"id":4,"type":"set","feature":"main.volumestep","value":42}
```

Result:

```json
{"id":4,"type":"result","value":"ACK"}
```

A subsequent `notify` with the new value usually follows on the same socket. Refusals:
`{"id":4,"type":"result","value":"ERR"}` or `"NAK"` (community docs; verified `ERR` on
unsupported reads). Treat `ERR`, `NAK`, a timeout, or disconnect as **not accepted** and
roll back optimistic UI.

### Notify (unsolicited, broadcast to all connected clients)

```json
{"feature":"audio.nightmode","type":"notify","value":"on"}
```

- Verified: a change made through socket B is pushed as a `notify` to socket A on the same
  connection state, with no subscription.
- Community-verified exceptions: `audio.drangecomp` (DRC) and `audio.aav` (Auto Volume) do
  not notify — poll them while the app is foreground/connected (e.g. every few seconds
  while visible; slower in background widgets).
- Some features (`detail` read-only identifiers) never notify.

### Field notes

- `id`: client-chosen integer; echo it back in results. Notifications have no `id`.
- `value`: for `get` results it is a **string** (numbers arrive quoted, e.g. `"24"`, booleans
  as `"on"`/`"off"`/`"upon"`). For `set`, send numbers as JSON numbers for level features
  (`main.volumestep`, `main.bassstep`, `main.rearvolumestep`, `audio.avsync`,
  `audio.voicezoom3step`) and strings for toggles/choices. Community notes some firmwares
  accept quoted numbers too; serialise from the feature's `FeatureKind`, not by guessing.
- Unknown / unsupported feature → `value: "ERR"` (occasionally no reply).

## Transport pacing and pipelining

Requests are written with a small minimum interval (15 ms in Bravissima) but replies are
correlated by JSON `id`, so multiple reads can be in flight. The Bar 9 queues pipelined
reads and answers them out of order; a full 30-feature probe completes in ~0.6 s instead of
~0.3 s per serialized request. Writes remain serialized; notifications still arrive
interleaved.

## Bar 9 feature catalog (verified `get`)

Legend: **R/W** = read/write, **R** = read-only. Write vocabularies follow community
protocol docs verified on this family and device responses; treat anything marked
*unverified* as probe-gated.

| Feature | Kind | Values / vocabulary | Notes |
|---|---|---|---|
| `main.power` | RW toggle | `on` / `off` | |
| `main.volumestep` | RW level | int `0…100` | send JSON number |
| `main.mute` | RW toggle | `on` / `off` | |
| `main.input` | RW choice | `tv`, `hdmi1`, `spotify`, `bluetooth`, `airplay2` (detect-only for airplay; `360racast`/`other` on some sources) | not all values selectable |
| `main.bassstep` | RW level | `-10…10` with subwoofer; `0…2` (`min`/`mid`/`max`) without | label depends on connected sub |
| `main.rearvolumestep` | RW level | `-10…10` | disabled without rear speakers |
| `audio.soundfield` | RW toggle | `on` / `off` | sound field on/off, distinct from sound-effect mode |
| `audio.360ssm` | RO toggle (observed; `set` returns ERR on 001.441) | `on` / `off` | 360 Spatial Sound Mapping (use gRPC sound effect mode to change when signed in) |
| `audio.virtualizer` | R toggle (treat read-only) | observed `off`; writes not accepted on 001.441 | active virtualizer is reported by gRPC `playback_control.virtualizer`; not a separate toggle |
| `audio.voiceenhancer` | RW toggle | `upon` / `upoff` | Voice Enhancer |
| `audio.nightmode` | RW toggle | `on` / `off` | notifies (verified) |
| `audio.voicezoom3` | RW toggle | `on` / `off` | Voice Zoom on/off |
| `audio.voicezoom3step` | RW level | `0…2` (community; observed `1`) | Voice Zoom level |
| `audio.imaxmode` | RW choice | `auto` / `on` / `off` | iMAX Enhanced |
| `audio.avsync` | RW level | int `0…300` (ms) | A/V sync |
| `audio.dualmono` | RW choice | `main` / `sub` / `main_sub` | |
| `audio.drangecomp` | RW choice | `auto` / `on` / `off` | DRC; **no notify** — poll |
| `audio.aav` | RW toggle | `on` / `off` | Auto Volume; **no notify** — poll |
| `hdmi.cec` | RW toggle | `on` / `off` | Control for HDMI |
| `hdmi.passthrough` | RW choice | `auto` / `on` / `off` | HDMI standby through (community label; verify UI wording) |
| `hdmi.standbylink` | RW choice | `auto` / `on` / `off` | Standby through / link |
| `hdmi.audioreturnchannel` | RW choice | `off`, `arc`, `earc` | negotiated with TV; read-only practically |
| `bluetooth.connectionquality` | RW choice | `prioritysound` / `priorityconnection` | RX codec quality |
| `bluetooth.mode` | RW text | `rx` read; pairing sequence sets `Off`, waits 500 ms, then `RX` | Verified on Bar 9 001.441: all steps ACK and the pairing light turns on; switching input to `bluetooth` first. Restore previous input if refused. |
| `system.autostandby` | RW toggle | `on` / `off` | |
| `system.netbtstandby` | RW toggle | `on` / `off` | Network/Bluetooth standby |
| `system.autoupdate` | RW toggle | `on` / `off` | |
| `system.externalcontrol` | RW toggle | `on` / `off` | bootstrap; hide from normal UI |
| `system.devicename` | RW string | user name | HTTP `network.devicename` also works |
| `system.modeltype` | R | `HT-A9000` | identity |
| `system.version` | R | `001.441` | firmware |
| `system.serialnumber` | R | — | don't log or display publicly |
| `system.destination` | R | `ce` observed (region) | |
| `system.language` | R | `english` observed | |
| `system.manufacturer` | R | `SONY` | |
| `system.timezone` | R | `Europe/Rome|60` observed | |
| `system.temperature` | R | `F:113,C:45` observed | diagnostics only |
| `network.mode` | R | `wireless` observed | |
| `network.dhcp` | R | `on` observed | |
| `network.ipaddress` | R | — | diagnostics |
| `network.macaddress` | R | — | diagnostics; redact in logs |

### Features confirmed NOT available over TCP on the Bar 9

`audio.dtsdialogcontrol`, `audio.swphase`, `audio.centerlevel`, `audio.subwooferphase`,
`hdmi.signalformat`, `system.dimmer`, `system.setup`, `system.friendlyname`,
speaker-connection-status names, all `sound_setting.*` dotted names, and several other
plausible names from the probe list. See
`docs/protocol/fixtures/tcp_feature_probe_bar9.json` for the exact candidate list.

## State machine for the client

- **Connect:** open socket → bootstrap External Control → read identity → sequential probe
  of the feature catalogue (cache per device/model/firmware) → fetch current values.
- **Optimistic updates:** apply a `set` locally, confirm on `ACK` or matching `notify`
  (or echoed value on a subsequent get); on `ERR`/timeout/disconnect roll back and surface
  a concise error. Retry a timed-out `set` by re-reading the feature, never blind-resend a
  toggle twice.
- **Reconnect:** exponential backoff (1 s → 30 s cap) while the device is selected; remember
  whether External Control was reachable; refresh all values after reconnect.
- **Power-off/standby:** the device stays reachable on LAN when network standby is on;
  writes may be refused while off (volume/mute no-op per community notes) — gate controls
  on `main.power` and show standby state in the UI.
- **Network binding:** bind the socket to the current Wi-Fi/Ethernet network so Android's
  default-network switching (Wi-Fi losing validation → cellular) does not silently break
  LAN sockets. Close/reconnect on the bound network being lost, not on every default change.

## References

Community prior art (protocol facts cross-checked, no code copied):
- `steamEngineer/bravia-quad-homeassistant` — `docs/tcp-protocol.md`, const/mapping tables
- `kud/tutti` — Bar 9-verified messaging, pacing, reducer semantics
- `steamEngineer/sony-cispy` — CIS-IP2 command catalogue (for AVRs; broad feature names)
