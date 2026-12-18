# BLE / GATT

Sony BRAVIA soundbars expose a GATT server in the UUID family
`5b833xxx-6bc7-4802-8e9a-723ceca4bd8f` (services `5b833eXX-…`) plus standard GAP/GATT
services. The official app uses BLE for onboarding, device registration, Wi-Fi sharing,
TV hooks and (on some models) Tandem-over-BLE control.

**On the Bar 9 BLE is not a control path.** Full service discovery on the device shows
only registration / Wi-Fi sharing / TV product code / an unknown service. The Tandem SSH
control service is absent. Bravissima therefore controls the Bar 9 over LAN and uses BLE
only if a future BLE-only model is supported.

## UUID conventions

- Service base: `5b833eXX-6bc7-4802-8e9a-723ceca4bd8f`
- Characteristic base: `5b833cXX-6bc7-4802-8e9a-723ceca4bd8f`
- Standard GATT CCCD `00002902-…`.

### Service map (from the official app's GATT enum)

| UUID suffix | Name | Notes |
|---|---|---|
| `…e00`, `…e08` | WIFI_CONNECTION / WIFI_CONNECTION2 | legacy Wi-Fi setup |
| `…e01`, `…e02`, `…e03`, `…e09` | BT_CONNECTION / BT_MULTI_AUDIO / BT_BROADCAST_AUDIO / PARTY_CONNECT | Bluetooth audio features |
| `…e04` | NW_SETTING_WITH_EXT_APP_SERVICE | network settings |
| `…e05`, `…e26`, `…e28`, `…e0c`, `…e0d` | BLUETOOTH_PAIRING / COMPLETE_NAME / CTKD_PAIRING / LE pairing services | Bluetooth pairing |
| `…e06`, `…e0a` | BLUETOOTH_IAP_CONNECTION(_MC) | iOS accessory protocol over BT |
| `…e07` | MODEL_INFORMATION_SERVICE | model info |
| `…e0b` | **SSH_DEVICE_REGISTRATION** | present on Bar 9; account registration, OOBE, TV/ARC/ACS info |
| `…e0e` | **SSH_WIFI_SHARING** | present on Bar 9; SoftAP/SSID/password/IP sharing, RSA key info |
| `…e0f` | **SSH_TV_PRODUCT_CODE** | present on Bar 9; TV product code trigger/status |
| `…e10` | SSH_LAUNCH_TV_FUNCTION_SERVICE | launch TV function |
| `…e25` | **TANDEM_SSH_SERVICE** | **not present on Bar 9**; Tandem-over-BLE control (BLE-only models) |
| `…e20`, `…e21`, `…e23`, `…e24` | TANDEM_V2_HPC / V2_MC / V1_MC / V1_FIESTABLE | Tandem variants |
| `…e27` | LE_AUDIO_CAPABILITY_FOR_HPC | LE Audio |
| `…e30` | BLANC_FOTA_SERVICE | firmware over BLE |
| `…e11` | (unknown, newer than the app's enum) | observed on Bar 9: chars `cdd`, `cde`, `cdf` |

### Characteristics observed on the Bar 9

`SSH_DEVICE_REGISTRATION` (`5b833e0b-…`):

| Char | Name | Observed properties |
|---|---|---|
| `ca0` | SSH network settings capability | read |
| `ca1` | Destination | read |
| `ca2` | SSH interface version | read (ASCII, e.g. `10380`) |
| `ca4` | Out-of-band mode | write |
| `ca5` | SSH service version | read |
| `ca6` | SSH firmware version | read |
| `ca7` | Out-of-band preparation | write |
| `ca8` | SSH setup completion flag | read |
| `cb2` | Seeds signing device information | notify |
| `cb3` | Seeds signing and device registration | write |
| `cb4` | Seeds signing and device registration status | notify |
| `cb5` | SSH device id | notify |
| `cb7` | SSH pairing check | read |
| `cb8` | Notification trigger | write |
| `cca` | HDMI connected-device hash trigger | write |
| `ccb` | HDMI connected-device hash status | notify |
| `ccc` | SSH OOBE mode status | read+notify |
| `ccd` | SSH OOBE mode change trigger | write |
| `ccf` | SSH TV power trigger | write |
| `cd0` | SSH TV power status | notify |
| `cd1` | SSH HDMI ARC connection trigger | write |
| `cd2` | SSH HDMI ARC connection status | notify |
| `cd3` | SSH ACS support info get trigger | write |
| `cd4` | SSH ACS support info | notify |
| `cd5` | SSH ACS cable connection trigger | write |
| `cd6` | SSH ACS cable connection status | notify |
| `cd7` | SSH ACS TV speaker setting trigger | write |
| `cd8` | SSH ACS TV speaker status | notify |
| `cd9` | SSH ACS test tone playback trigger | write |

`SSH_WIFI_SHARING` (`5b833e0e-…`):

| Char | Name | Observed properties |
|---|---|---|
| `c01` | Connection control | write |
| `c03` | SSID information | write |
| `c04` | Password information | write |
| `cb0` | IP information | notify |
| `cb8` | Notification trigger | write |
| `cb9` | SSH connection status | read+notify |
| `cc0` | SSH RSA public key generation trigger | write |
| `cc1` | SSH RSA public key information | notify |
| `cce` | Notification trigger | write |

`SSH_TV_PRODUCT_CODE` (`5b833e0f-…`): `cda` trigger (write), `cdb` product code
(notify).

Unknown service `5b833e11-…`: `cdd` (write), `cde`/`cdf` (notify).

MTU 517 negotiated fine; standard `1800`/`1801` services present.

No vendor pairing/bonding is needed to connect to the registration/Wi-Fi-sharing services.

## Tandem Over BLE (for future BLE-only models)

Community-verified on **HT-B600** (a Bluetooth-only BRAVIA Connect soundbar). Kept here
as protocol knowledge; **not used on the Bar 9** because service `…e25` is absent.

- **GATT:** service `5b833e25-…` (Tandem SSH)
  - `5b833c66-…` — write phone → bar
  - `5b833c67-…` — notify bar → phone
  - `5b833c93-…` — notify; MTU-determined flag (`0x01`)
  - `5b833ca2-…` — read; interface version ASCII (e.g. `10330`)
  - `5b833c91-…` — writable value length; devices may never answer reads — do not read it
- **Session prep:** enable notifications on `c93`, wait for `0x01`, enable on `c67`.
  Never read `c91` on models that wedge on it.
- **Framing:** `>` + escaped(content) + `<`;
  content = `[type:1][seq:1][len:4 BE][payload][checksum:1 = sum(content)&0xFF]`.
  Escaping: `3C→3D 2C`, `3D→3D 2D`, `3E→3D 2E`.
- **Frame types:** `1` ACK, `7` DATA_SSH, `39` LARGE_DATA_SSH (payload > 245 B).
  Alternate-bit ARQ sequence numbers; ACK carries `received_seq ^ 1`.
  Write chunks sized to the negotiated MTU with pacing (community used 17-byte chunks at
  250 ms on a 23-byte MTU; larger negotiated MTUs can use larger chunks but keep pacing).
- **Payload:** 4-byte message type + hand-encoded protobuf body.
  - `00000100` GET_STATES req / `00000101` resp
  - `00000104` NOTIFY_STATES
  - `00000110` GET_CAPABILITIES req / `00000111` resp
  - `00000202` EXEC_COMMAND req / `00000203` resp
- **Aliases:** on BLE the device uses short capability aliases (`Aa` power, `Va` volume,
  `Vb` mute, `Pa` playback_control.function, `Vd` subwoofer volume, `Se` night mode,
  `Bb` pairing mode, `Bp0a`/`Bp0b` pairing status/result, …) discovered from
  GetCapabilities. GET_STATES body is repeated field 1 alias strings; EXEC_COMMAND wraps a
  command detail `{field 1: alias, field 2: 1, typed value}` in outer field 1.
  State responses use wrapper fields 2=int / 3=bool / 5=string / 6=enum index; ExecCommand
  value fields are 4=int / 5=bool / 6=string (asymmetric — verified in prior art).

Details and byte-level examples: `masahikotanaka0000/bravia-connect-ble` (`tob.py`,
README) and `pybravia-connect` (same message definitions as gRPC). Bravissima's v1 scope
does not implement Tandem; a future BLE transport would follow this section.
