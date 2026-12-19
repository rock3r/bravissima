# Observed device: BRAVIA Theatre Bar 9

All observations below were made on 2026-12-18 from a client on one subnet/VLAN against the
soundbar on another routed subnet/VLAN — across the routed boundary, with no Sony account
involved. Values that identify a household (IP, MAC, serial, friendly name, unique ID) are
intentionally omitted or redacted here; identifiers below are synthetic examples.

## mDNS presence

Browsing `_sonysmarthome._tcp` works across routed VLANs when an mDNS reflector is present:

```
Instance:  BRAVIA Theatre Bar 9-<40-hex unique id>
Host:      sonyaudio.local.:55051
TXT:       capId=0xdeadbeef dest=EU fwVer=001.441 ifVer=10380 imName=HT-A9000
           ipAddr=<soundbar-ip> mColor=Default mNumber=0x2602 protoVer=0x10 rCounter=0x01
```

- Instance name format: `<model marketing name>-<deviceUniqueId>`
- `mNumber=0x2602` is the model type; `imName=HT-A9000` is the identified model name.
- The advertised port is the gRPC port `55051`, not the TCP control port `33336`.
- Host name `sonyaudio.local` resolves via mDNS; the `ipAddr` TXT key also carries the
  IPv4 address.

## BLE presence

- Advertisement local name: `LE_<friendly name>` (e.g. user-set room name).
- Manufacturer data: id **`0x012d` (301, Sony Corporation)**; observed payload starts
  with a board/model encoding including `0x2602` and the device unique ID hash.
- Service UUID list was empty in the scan record on Android; the manufacturer data is the
  reliable fingerprint (`0x012d` + model/unique ID bytes).
- The device advertises with rotating private addresses; identity must be matched by
  advertisement contents, not MAC address.

### GATT services discovered on the Bar 9

Connecting and discovering all services (MTU 517) exposes only:

| Service UUID | Name (from Sony's GATT enum) | Observed characteristics |
|---|---|---|
| `0x1800` | Generic Access | `2a00`, `2a01`, `2aa6` |
| `0x1801` | Generic Attribute | `2a05`, `2b3a`, `2b29`, `2b2a` |
| `5b833e0b-…` | SSH_DEVICE_REGISTRATION | `ca0`–`cd9` subset (network settings capability, destination, interface version, OOB mode/status, firmware version, Seeds signing/registration/data, SSH device id, pairing check, TV power/ARC/ACS hooks) |
| `5b833e0e-…` | SSH_WIFI_SHARING | `c01`, `c03`, `c04`, `cb0`, `cb8`, `cb9`, `cc0`, `cc1`, `cce` |
| `5b833e0f-…` | SSH_TV_PRODUCT_CODE | `cda`, `cdb` |
| `5b833e11-…` | unknown (not in the 2024 enum) | `cdd`, `cde`, `cdf` |

**There is no `5b833e25` (Tandem SSH) service on this model**, and none of the Tandem
families. BLE is used only for setup/registration/Wi-Fi sharing and TV-related hooks; it
is not a control path for the Bar 9. (BLE-only BRAVIA Connect models such as HT-B600 do
expose Tandem-over-BLE; that is out of scope for the Bar 9.)

See `docs/protocol/ble-gatt.md` for the full UUID map and the Tandem-over-BLE summary.

## Network ports

| Port | Service | Auth | Purpose |
|---|---|---|---|
| `55051` | gRPC (h2c, HTTP/2 prior knowledge) `ControlDeviceService` | Seeds HMAC session keys | full BRAVIA Connect control plane |
| `33336` | Line-oriented JSON over TCP | **none** | legacy IP control (requires External Control) |
| `54545` | HTTP/1.1, lighttpd — "Sony Network Device Settings" web UI + FCGI | none | network management, device name, AirPlay, firmware web flow |

Closed/unreachable on this firmware: 80, 443, 1400, 5000, 8080, 33335, 54480.
(One overly aggressive full-range probe returned nothing and is treated as inconclusive;
the three ports above are confirmed by repeated direct connections.)

## External Control bootstrap (key finding)

With External Control off, TCP `33336` still accepted:

```json
{"id":2,"type":"set","feature":"system.externalcontrol","value":"on"}
→ {"id":2,"type":"result","value":"ACK"}
```

and all control features immediately began returning real values instead of `"ERR"`.
This is the accountless bootstrap: the app can enable its own LAN control channel.

## TCP 33336 — verified feature inventory

`get` was sent for ~110 candidate feature names from community documentation plus
plausible gRPC-path translations. The Bar 9 answered with a real value for:

| Area | Features (all `get` verified; see `lan-tcp.md` for write shapes) |
|---|---|
| Transport | `main.power`, `main.volumestep`, `main.mute`, `main.input` |
| Levels | `main.bassstep`, `main.rearvolumestep` |
| Sound | `audio.soundfield`, `audio.360ssm`, `audio.virtualizer`, `audio.voiceenhancer`, `audio.nightmode`, `audio.voicezoom3`, `audio.voicezoom3step`, `audio.imaxmode`, `audio.avsync`, `audio.dualmono`, `audio.drangecomp`, `audio.aav` |
| HDMI | `hdmi.cec`, `hdmi.passthrough`, `hdmi.standbylink`, `hdmi.audioreturnchannel` |
| System | `system.autostandby`, `system.netbtstandby`, `system.autoupdate`, `system.externalcontrol`, `system.modeltype` (`HT-A9000`), `system.version`, `system.serialnumber`, `system.devicename`, `system.destination`, `system.language`, `system.manufacturer`, `system.timezone`, `system.temperature` |
| Network | `network.mode`, `network.dhcp`, `network.ipaddress`, `network.macaddress` |
| Bluetooth | `bluetooth.mode`, `bluetooth.connectionquality` |

Answered `ERR` (among tested candidates): `audio.dtsdialogcontrol`, `audio.swphase`,
`audio.centerlevel`, `audio.subwooferphase`, `hdmi.signalformat`, `hdmi.arc`,
`system.dimmer`, `system.setup`, `system.friendlyname`, `sound_setting.*` dotted paths,
speaker connection-status names, and others. The full candidate list and results are in
`docs/protocol/fixtures/tcp_feature_probe_bar9.json`.

### Notification behavior (verified)

- An open socket receives unsolicited `{"feature","type":"notify","value"}` objects when a
  feature changes, even when the change was made through another connection.
- No subscription step is needed; notifications are broadcast to connected clients.
- `set` replies `{"id","type":"result","value":"ACK"}` and is followed by a `notify` on the
  same socket.
- Replies are **concatenated JSON objects with no delimiter**; the parser must split by
  JSON value boundaries, not newlines. (Requests *are* newline-terminated.)
- DRC (`audio.drangecomp`) and Auto Volume (`audio.aav`) do not notify (community
  observation on this family); poll them.

## HTTP 54545 — management plane

- Root returns a frameset titled "Sony Network Device Settings" (lighttpd).
- Pages: `/menu.html`, `/settings/devicedetails.html`, `/settings/networksettings.html`,
  `/settings/airplay.html`, `/settings/fwupdate.html`, plus their `.js` files.
- API: `POST /fcgi-bin/request.fcgi` with
  `{"type":"http_get","packet":[["feature", …], …]}` →
  `{"type":"http_get_result","packet":[[{"feature","id","value"}, …]],"event_available":[…]}`.
- Verified reads: `network.devicename`, `network.connectiontype` (`wireless`),
  `network.internet` (`ok`), `ssid.name`, `ssid.auth`, `wlan.strength`, `inet4.*`,
  `network.macaddress_wired`/`_wireless`, `inet6.enabled`, `system.version`,
  `system.modelname`.
- Writes are the same shape with `"type":"http_set"` (e.g. `network.devicename`,
  `airplay.accessoryname`, `wlan.*`, `wps.*`, `fw.*`).
- Some features block or time out when unknown (the open request with `fw.check_update`
  timed out). Use short timeouts and one small request at a time.
- No authentication. Treat it as read-mostly for v1.

## gRPC 55051

- Server reflection lists only `jp.co.sony.hes.ssh.controldevice.v1.ControlDeviceService`
  (plus gRPC reflection and health). No `SetupService` on this device.
- Unauthenticated `GetCapabilities` returns a nested protobuf message whose field 1,
  field 1 is a JSON string with **238 capabilities**; saved as
  `docs/protocol/fixtures/capabilities_hta9000_001.441.json`.
- Unauthenticated probes: `ConfirmSignin` (empty) → OK; `StopNotifyStates` → `08 01`;
  `GetCapabilities` → OK. `GetNonce`, `GetSessionRandom`, `ConfirmKeys`,
  `GetStatesWithAuth`, `ExecCommandWithAuth` → `INVALID_ARGUMENT`;
  `GenericCommandWithAuth`/`GetResourcesWithAuth` → `UNIMPLEMENTED`;
  `StartNotifyStates` → hangs (`DEADLINE_EXCEEDED`).
- A full handshake with a random/dummy 32-byte `hmac_key` fails at `ConfirmKeys`
  (`INVALID_ARGUMENT`). So gRPC control requires Sony Seeds-issued session keys (Sony
  account). See `docs/protocol/grpc.md`.

### Capabilities snapshot (238 entries)

- Types: 72 enum, 66 any, 57 bool, 20 void, 17 int, 6 enum-array.
- 236 are get-able; writable (`commands` includes `set`) include `power`, `mute`, `volume`,
  `playback_control.function`, `playback_control.playback_command`,
  `sound_setting.sound_effect`, `sound_setting.sound_field`, `sound_setting.night_mode`,
  `sound_setting.voice_mode`, `sound_setting.voice_zoom`, `sound_setting.voice_zoom.on_off`,
  `sound_setting.av_sync.*`, `sound_setting.dts_dialog_control`, `sound_setting.dual_mono`,
  `sound_setting.imax_enhanced`, `sound_setting.volume.*`,
  `speaker_sound_setting.center_speaker_mode/distance`, `speaker_sound_setting.sw_phase`,
  `speaker_sound_setting.testtone_*`, `speaker_connection_setting.*`,
  `system_setting.cec`, `system_setting.cec_power_off_sync`, `system_setting.friendly_name`,
  `system_setting.nw_bt_standby`, `system_setting.setup_progress`, `system_setting.time_zone`,
  `sound_optimization.*` triggers, `fw_update.*` triggers, and the other flow fields listed
  in the fixture.
- App settings NOT present in this device's capabilities include `sound_setting.drc`,
  `sound_setting.dsee_ultimate`, `system_setting.external_control`, `system_setting.auto_standby`,
  `system_setting.earc`, `system_setting.auto_update`, `system_setting.dimmer`,
  `system_setting.hdmi_signal_format`, `sound_setting.auto_volume`, and
  `speaker_sound_setting.360ssm_height` — several of which the app still displays. On the
  community's Quad firmware those are read through Sony's cloud `states` API instead;
  on the Bar 9, TCP 33336 covers many of them locally.
