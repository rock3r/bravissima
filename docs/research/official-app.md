# Sony | BRAVIA Connect — app analysis

Reference subject: **Sony | BRAVIA Connect**, package `jp.co.sony.hes.home`, version
**3.11.0** (versionCode `31100073`), pulled from the user's reference Android phone on 2026-12-18.

Analysis was done on copies kept outside this repository
(`local analysis/apktool`, `…/jadx`, `…/unpack-split`, `…/libapp.strings`).
Only protocol facts and product observations are recorded here.

## Shape of the app

| Aspect | Fact |
|---|---|
| Framework | Flutter UI (Dart SDK **3.11.5**, `libapp.so` 28 MB AOT) on a native Android shell (`SshApplication`, Kotlin/Java glue + Pigeon channels) |
| APK | Base 61 MB + `arm64-v8a` 23 MB + `en`/`it`/`ja`/`xxhdpi` splits; signed v3 |
| SDK | minSdk 26, targetSdk 36 |
| Native libs | `libflutter`, `libapp`, `libdartjni`, `libSGPSCore`, `libSGPSWrapper`, `libonnxruntime` (17.6 MB), `liblibraee` |
| Application | `jp.co.sony.hes.home.SshApplication`; launcher activity `jp.co.sony.hes.home.MainActivity` |
| Notification | Firebase Messaging (`PushService`, `NotificationActionTrampolineActivity`), `Recorder`-style path for firmware updates via a `connectedDevice` foreground service |
| Widgets / Quick Settings | **None** — the official app has no `AppWidgetProvider` and no `TileService`. Bravissima adds both. |

### Permissions requested (selected)

- Network: `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`,
  `CHANGE_WIFI_MULTICAST_STATE` (mDNS), `ACCESS_LOCAL_NETWORK` (Android 16+ LNP).
- Bluetooth: `BLUETOOTH_SCAN` with `neverForLocation`, `BLUETOOTH_CONNECT`, legacy
  `BLUETOOTH`/`BLUETOOTH_ADMIN`, location for older versions.
- `CAMERA` (QR code pairing), `RECORD_AUDIO` (Sound Field Optimization measurement),
  `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_(CONNECTED_DEVICE)`, `WAKE_LOCK`.
- Analytics/ads: Play services measurement, AD_ID, install referrer, FCM.

### Deep links / exported entry points

- `ssh-app://signin` → `SignInActivity` (OAuth redirect)
- `ssh-app://device-register-callback` → `MainActivity`
- `sonysmarthome://success` → `SimpleSignInActivity`
- `https://sony-bca.onelink.me/…` → `DeviceControlActivity`

## Cloud endpoints (from Dart strings)

| Purpose | Endpoint |
|---|---|
| Auth (OAuth 2 / PKCE) | `https://v1.api.auth.seeds.services` (CN: `https://v1.api-auth.seeds.sony.com.cn`) |
| IoT / device registry & session keys | `https://v1.api.iot.seeds.services` (CN: `https://v1.api-iot.seeds.sony.com.cn`) |
| Data gateway (GraphQL) | `https://v1.api.data-gateway.seeds.services/graphql` |
| Support chatbot | `https://www.sony.com/electronics/support/digibot/api/v1/…` |

Sign-in returns to the custom scheme `ssh-app://signin`. The app registers the device to
the user's Sony account over BLE, caches per-device state with a `capabilityId` and
`attributeId`, and acquires per-device Seeds session keys for the local gRPC plane.

## Local protocols used by the app

| Plane | Evidence in the app | Notes |
|---|---|---|
| mDNS | `MDnsDeviceSearchChannelProxy` using Android `NsdManager`, service type `_sonysmarthome._tcp`, `MulticastLock` | Parses instance name as `modelName-deviceUniqueId` and TXT keys (`mColor`, `mNumber`, `rCounter`, `fwVer`, `protoVer`, `ifVer`, `capId`, `attrId`, `dest`, `fName`, `ipAddr`, `pCode`, `imName`) |
| gRPC `ControlDeviceService` | `jp.co.sony.hes.ssh.controldevice.v1.ControlDeviceService` — `ConfirmSignin`, `ConfirmKeys`, `GetNonce`, `GetSessionRandom`, `GetStatesWithAuth`, `ExecCommandWithAuth`, `GenericCommandWithAuth`, `GetResourcesWithAuth`, `StartNotifyStates`, `StopNotifyStates`, `GetCapabilities` | Main control plane for network models. HMAC-signed with Seeds session keys (~24 h). Port `55051` (also advertised by mDNS) |
| gRPC `SetupService` (TV setup) | `jp.co.sony.hes.ssh.setup.tv.v1.SetupService` — `RegisterDevice`, `CancelRegisterDevice`, `TransferWifiInfo` | TV onboarding; not exposed by the Bar 9 |
| BLE GATT | Sony UUID family `5b833xxx-6bc7-4802-8e9a-723ceca4bd8f`; Pigeon `GattHostApi`, `BleDeviceSearch*`, `BluetoothConnection*` | Device registration, Wi-Fi sharing, TV info, OOBE, optional-speaker pairing; Tandem-over-BLE on models that support it (`isTandemOverBleSshSupported`) |
| BLE Tandem RPCs | `jp.co.sony.hes.ssh.btmodelinitialsequence.v1`, `…btmodeloperation.v1`; `TobChannelProxy`; GATT service `5b833e25` | BLE control path (GetStates/ExecCommand/Notify). Not present on the Bar 9 — see `device-bar9.md` |

The app also reads/writes state through the Sony Seeds **data-gateway GraphQL** and Seeds
device states API; some settings shown in the UI are not readable over the local gRPC
plane (community finding on Quad firmware; see `references.md`).

## Per-model configuration assets

The APK carries JSON configuration rather than hard-coded screens:

- `assets/config/setting/setting_category_item_map_<modelType>.json` — setting tree per
  model type (`0x2500`, `0x2501`, `0x2600`–`0x2605`, `0x2700`, `0x2900`, `0x5100`).
- `assets/config/ui_contents/ui_contents_map_*.json` — setup illustration/video scripts
  per model (`0x2500`, `0x2501`, `0x2601`–`0x2609`, `0x2801`–`0x2805`, `0x2900`–`0x2902`,
  optional speakers `sa-rs3s`, `sa-rs5`, `sa-sw3`, `sa-sw5`).
- `assets/config/forced_fw_update/*.json` — minimum-version gates.
- `assets/sfo/` — Sound Field Optimization material: calibration data
  (`Calib_data*.txt`, `RaeeParam_*.json`), speaker reference folders (`Ref_FY*`), WAV
  sweeps, `sgps/` data. Combined with `libSGPSCore`, `libSGPSWrapper`, `libonnxruntime`.

Across all model files there are **80 distinct setting IDs**; for the Bar 9
(`setting_category_item_map_0x2602.json`) there are **45 leaf items** in seven groups:

| Group | Examples |
|---|---|
| Wireless speaker settings | connection status/history of the subwoofer, wireless frequency band, LDAC-quality-style connection quality |
| Sound settings | Sound Field Optimization, sound effect mode, 360SSM height, iMAX Enhanced, Acoustic Center Sync (center speaker mode + distance), test tones, DSEE Ultimate, DRC, DTS Dialog Control, AV sync (ARC/HDMI auto/manual), Auto Volume, subwoofer phase |
| HDMI settings | Control for HDMI (CEC), TV power-off interlock, HDMI standby through, eARC, HDMI signal format, dual-screen TV video output |
| Bluetooth settings | RX codec / connection quality, Bluetooth playback guide |
| General settings | auto standby, network/Bluetooth standby, auto update, display dimmer, device name, system info, software licence |
| Network settings | connection info, account user list, External Control, device EULA |
| Other | easy initial setup, firmware update progress, 360 Reality Audio guide, Spotify Connect guide |

Model type `0x2602` is **this Bar 9 / `HT-A9000`** (confirmed from the device's own mDNS
TXT record). Other mappings are not yet confirmed — see `device-bar9.md`.

### Local storage schema observed in Dart strings

SQLite tables: `device`, `device_model_info`, `capability_cache(uniqueId, capabilityId,
capabilities)`, `attribute_cache`, `state_cache`, `model_public_key`, `device_fw_update_info`,
`device_oobe_completion_status`, plus chat-bot tables. The capability JSON is cached keyed
by the mDNS `capId` — the same pattern Bravissima should use for transport capabilities.

## What this means for Bravissima

1. The official app is cloud-first (account + Seeds) but the **legacy LAN TCP plane is
   unauthenticated** and enough to bootstrap itself (`set system.externalcontrol on`).
2. Reproducing all gRPC-only features requires Sony Seeds keys; an accountless app cannot
   mint them. The scoping matrix in `docs/scoping.md` separates what is achievable from
   what would need an optional credentials mode.
3. The per-model setting trees confirm the feature inventory Bravissima must cover and
   argue for a capability-driven UI gated by live probes and capability JSON.
4. Sound Field Optimization (SGPS/RAEE/SLM) is tied to proprietary calibration assets and
   on-device algorithms shipped in the APK; it is a research item, not a clean-room v1 item.
