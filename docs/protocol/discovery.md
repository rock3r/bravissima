# Discovery

Bravissima discovers soundbars on the LAN without Sony cloud services. Two independent
signals are available; either can be used, and a manually entered / stored IP always works
when multicast does not cross a VLAN boundary.

## 1. mDNS — `_sonysmarthome._tcp`

This is the same record the official app reads with Android's `NsdManager`.

| Field | Value |
|---|---|
| Service type | `_sonysmarthome._tcp` |
| Instance name | `<model marketing name>-<deviceUniqueId>` (e.g. `BRAVIA Theatre Bar 9-<40 hex>`) |
| Host / target | `sonyaudio.local` (as reported by the device) |
| Port | `55051` (gRPC). **Not** the TCP control port. |
| IPv4 | A/AAAA record and the `ipAddr` TXT key |

TXT keys observed on the Bar 9 (from the app's parser and the live record):

| Key | Meaning (observed) | Example |
|---|---|---|
| `imName` | Identified model name | `HT-A9000` |
| `mNumber` | Model type code | `0x2602` |
| `mColor` | Colour variant | `Default` |
| `fwVer` | Firmware version | `001.441` |
| `ifVer` | Interface version | `10380` |
| `protoVer` | Protocol version | `0x10` |
| `capId` | Capability cache identifier (hash) | `0xdeadbeef` |
| `attrId` | Attribute cache identifier | (optional) |
| `dest` | Region | `EU` |
| `rCounter` | Reset counter | `0x01` |
| `ipAddr` | Device IPv4 address | (private) |
| `fName` | Friendly name (may be absent) | (user-set) |
| `pCode` | Product code (optional) | (optional) |

Parsing rules from the official app (dex) and confirmed on the live record:

- Split the instance name at the first `-` after the model name: the prefix is the model
  marketing name, the suffix is the device unique ID. Do not split on later hyphens.
- TXT values are raw bytes; decode as UTF-8.
- `imName` / `mNumber` / `capId` are used to identify the model, pick a capability set and
  cache capabilities. `ipAddr` is more reliable than the SRV target for reaching the device
  when routing between VLANs.

### Cross-VLAN note

mDNS is multicast (`224.0.0.251:5353` / `ff02::fb`). Many VLAN setups only deliver it with
an mDNS reflector. On the reference network it does reach VLAN A, but the app must still:

- fall back to a stored IP / manual IP entry,
- resolve `sonyaudio.local` best-effort and otherwise use the stored IP,
- probe the configured host on TCP `33336` (and `54545` for management) directly.

Recommended: give the soundbar a DHCP reservation and store its IPv4 address.

### Android

Use `NsdManager.discoverServices("_sonysmarthome._tcp", PROTOCOL_DNS_SD, listener)`, hold a
`WifiManager.MulticastLock` while discovering, resolve each service (`resolveService` or
`registerServiceInfoCallback` on API 34+), and require the `CHANGE_WIFI_MULTICAST_STATE`
and `ACCESS_NETWORK_STATE` permissions. Android's NsdManager does not expose raw TXT bytes
on all versions — read `serviceInfo.attributes` (API 21+, `Map<String, ByteArray>`). Handle
`onServiceLost` and Rediscovery when the stored address stops answering.

Bravissima's protocol layer takes a `DiscoveredDevice(modelName, uniqueId, host, port,
txt)` value object so NsdManager details stay in the Android layer and unit tests can feed
fixtures.

## 2. BLE advertisement (supplementary)

The soundbar advertises continuously while not connected to a BLE central:

- Local name: `LE_<friendly name>` (shortened when too long; nameless ads occur).
- Manufacturer data id `0x012d` (Sony Corporation). On the Bar 9 the payload encodes the
  model type `0x2602` and a truncated unique ID that matches the mDNS instance suffix.
- Rotating private LE addresses — **never** use the BLE address as identity.
- The device accepts one BLE central at a time; the official app takes over the connection
  when open.

BLE discovery is useful to (a) show nearby devices before an IP is known, (b) resolve a
changed IP? — no, the advertisement does not carry the IP. It is therefore optional for
v1; the mDNS + manual IP path is sufficient. BLE setup/provisioning for new devices is
out of scope for the Bar 9.

See `ble-gatt.md` for the GATT profile and why BLE is not a control channel on this model.

## 3. User-initiated /24 subnet probe

When mDNS multicast does not cross VLANs (the common case), Bravissima offers an explicit
**Scan subnet** action on onboarding. Given a /24 prefix (`192.0.2` or
`192.0.2.0/24`), it probes TCP `33336` on hosts `.1`–`.254` concurrently (48 workers,
350 ms timeout, ~1 s on the reference network) and asks each responder for
`system.modeltype`. A response like `HT-A9000` identifies a supported soundbar and its
address is offered for one-tap connect. Calls are user-initiated only and never run in the
background. Implementation: `protocol/.../discovery/SubnetScanner.kt`.

## 4. Manual address / stored device

- User enters an IPv4 address or hostname; validate by opening TCP `33336` and issuing a
  read (`system.modeltype`, `system.externalcontrol`). A model type response confirms the
  device and gives `HT-A9000`-style identity.
- Persist the chosen device in DataStore (unique ID from mDNS if available, else model +
  address).
- When a connection fails N times, re-run mDNS discovery for a matching unique ID/model
  and offer the new address; never silently move to an unauthenticated device without
  showing what was found (the TCP port has no authentication).
