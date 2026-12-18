# HTTP management plane — port 54545

The Bar 9 serves a small lighttpd web interface ("Sony Network Device Settings") and a
JSON/FCGI endpoint used by that web UI. It is unauthenticated and independent of External
Control. Bravissima uses it read-mostly for diagnostics, network details, device name and
firmware version.

Verified on the Bar 9 on 2026-12-18.

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/` | frameset; `/header.html`, `/menu.html` |
| GET | `/settings/devicedetails.html`, `/settings/devicedetails.js` | network details page |
| GET | `/settings/networksettings.html` (+ `.js`) | Wi-Fi / WPS / IP settings |
| GET | `/settings/airplay.html` (+ `.js`) | AirPlay name |
| GET | `/settings/fwupdate.html` (+ `.js`) | firmware update web flow |
| POST | `/fcgi-bin/request.fcgi` | JSON request/response (below) |

Headers identify `lighttpd/1.4.59-devel-ha/...`. The web UI is largely a 2015-era frameset;
we do not reuse or load it.

## Request

`POST /fcgi-bin/request.fcgi`, `Content-Type: application/json`.

Read:

```json
{"type":"http_get","packet":[["network.connectiontype","network.internet","wlan.strength"]]}
```

`packet` is an array of arrays of feature names (groups). A single group with a few
features is recommended; very large groups risk timeouts.

Write:

```json
{"type":"http_set","packet":[{"id":1,"feature":"network.devicename","value":"Example Soundbar"}]}
```

### Response

Read:

```json
{
  "type": "http_get_result",
  "packet": [[
    {"feature":"network.connectiontype","id":0,"value":"wireless"},
    {"feature":"network.internet","id":0,"value":"ok"},
    {"feature":"wlan.strength","id":0,"value":"Excellent"}
  ]],
  "event_available": [0,0,0,0,0,0,0,0,0,0,0]
}
```

Write (web UI JS expects):

```json
{"type":"http_set_result","packet":[{"id":1,"feature":"network.devicename","value":"ACK"}]}
```

- Values are strings; refusals are `"ERR"` or `"NAK"` (or the key may be missing).
- Unknown or unreachable features can make the request hang (e.g. `fw.check_update` timed
  out) — always use short timeouts (≤ 2–3 s) and keep requests small. Missing keys =
  not reported; do not retry in a tight loop.

## Feature keys observed

Verified reads on the Bar 9:

| Key | Example / meaning |
|---|---|
| `system.version` | `001.441` |
| `system.modelname` | `BRAVIA Theatre Bar 9` |
| `network.devicename` | user-set device name |
| `network.connectiontype` | `wireless` / `wired` |
| `network.internet` | `ok` / failure text |
| `ssid.name`, `ssid.auth` | current Wi-Fi SSID / security (treat as private) |
| `wlan.strength` | `Excellent` (scale unknown) |
| `inet4.dhcp` | `on`/`off` |
| `inet4.ipaddress`, `inet4.subnetmask`, `inet4.gateway`, `inet4.dns1`, `inet4.dns2` | IPv4 config |
| `network.macaddress_wired`, `network.macaddress_wireless` | MACs (redact in logs) |
| `inet6.enabled` | `on`/`off` |
| `airplay.accessoryname`, `airplay.accessoryname_status` | AirPlay name/status |
| `wps.refreshpin`, `wlan.reconnect`, `wlan.connect`, `wlan.connect_manual` | network page actions |

Audio features sent to this endpoint return `ERR` when External Control is off (it shares
the device feature backend). Keep audio control on TCP 33336.

Features used by the firmware page (`fw.check_update`, `fw.upload`, `fw.request_update`,
`fw.update`) are deliberately **not** implemented in v1: they may contact Sony services or
start an update; that is a separately confirmed feature with an explicit user action.

## Use in Bravissima (v1)

- **Device details / diagnostics screen** (read-only): connection type, internet status,
  IPv4, Wi-Fi strength, MACs (redacted by default with a reveal action).
- **Device name**: optional write via `network.devicename` (same value as TCP
  `system.devicename`; use one path consistently — TCP is the main transport, HTTP is a
  diagnostic fallback).
- **Firmware info**: current version already comes from TCP/mDNS; do not trigger updates
  in v1.
- **No audio control** over HTTP; it remains on TCP.

## Security notes

- No authentication, plain HTTP on the LAN. Treat all responses as untrusted input; never
  render HTML from the device. Only send the small allowlist of keys above.
- Never log SSID, IP, MAC or device names by default. Diagnostics export must be redacted.
