# gRPC control plane — port 55051 (`ControlDeviceService`)

The BRAVIA Connect gRPC plane is the richest local interface (push state, now-playing
metadata, transport commands, extended settings, calibration flows). It is also the one
that requires Sony Seeds session credentials, i.e. a Sony account. **Bravissima v1 does
not depend on it**; this document records what it offers, why it cannot be used
accountless, and how an optional future mode could use it.

## Service

- Transport: **h2c** (HTTP/2 cleartext, no TLS), port `55051` (advertised in mDNS).
- Service name: `jp.co.sony.hes.ssh.controldevice.v1.ControlDeviceService`.
- gRPC server reflection is enabled and lists only that service (plus reflection and
  `grpc.health.v1.Health`). `jp.co.sony.hes.ssh.setup.tv.v1.SetupService`
  (`RegisterDevice`, `CancelRegisterDevice`, `TransferWifiInfo`) exists in the app for TV
  onboarding but is **not** exposed by the Bar 9.
- Keepalives must be gentle; community clients disable keepalive pings because the device
  answers `too_many_pings` otherwise.

### RPCs

| RPC | Purpose |
|---|---|
| `ConfirmSignin` | handshake step 1 (`auth_data = SHA256(device_id)` in the app's flow) |
| `ConfirmKeys` | handshake step 2 (`key_data = HMAC-SHA256(hmac_key, session_id)`) |
| `GetNonce` | optional nonce step |
| `GetSessionRandom` | returns `session_random` + initial 32-byte `auth_token` |
| `GetCapabilities` | unauthenticated; returns the capability JSON (see below) |
| `GetStatesWithAuth` | read field paths; HMAC-signed; response carries rolled `auth_token` |
| `ExecCommandWithAuth` | write a field path (`int_value`, `bool_value`, `string_value`); HMAC-signed |
| `StartNotifyStates` / `StopNotifyStates` | server-streaming state deltas |
| `GenericCommandWithAuth` | exists in app strings; `UNIMPLEMENTED` on the Bar 9 |
| `GetResourcesWithAuth` | resources by URI; `UNIMPLEMENTED` on the Bar 9 |

Wire details (outer envelope `{serialized_request, hmac}`, HMAC over the inner request,
nested session block, response/notify decoders) are documented by
`steamEngineer/pybravia-connect` and `steamEngineer/bravia-quad-homeassistant` and were
not re-derived from Sony code. Bravissima would reimplement only from those public
protocol descriptions plus our own captures if this mode is enabled.

## GetCapabilities (unauthenticated)

- Request: empty protobuf message works.
- Response: gRPC frame — 5-byte prefix (`00` + big-endian length) → protobuf outer
  `field 1` (length-delimited) → inner protobuf `field 1` (length-delimited) → UTF-8 JSON
  `{"capabilities":[…]}`.
- Bar 9 fixture: `docs/protocol/fixtures/capabilities_hta9000_001.441.json` — 238 entries
  with `name`, `type` (`bool|int|enum|any|void|enum-array`), and `props`
  (`get`, `notify`, `commands`, `values`, `min`/`max`/`span`, `security`, …).
- The local capability list is not the whole app feature set: many settings shown by
  BRAVIA Connect (DRC, DSEE, auto standby, eARC, dimmer, HDMI signal format, auto volume,
  360SSM height) are absent from local capabilities on this firmware. Some are readable
  through Sony's cloud `states` API; several are handled locally by TCP 33336 instead.

## Authentication — why a Sony account is required

Observed against the Bar 9:

| Probe | Result |
|---|---|
| `GetCapabilities` (empty request) | OK, 32 KB capability JSON |
| `ConfirmSignin` (empty request) | OK (empty response) |
| `StopNotifyStates` (empty) | OK `08 01` |
| `GetNonce`, `GetSessionRandom`, `ConfirmKeys`, `GetStatesWithAuth`, `ExecCommandWithAuth` | `INVALID_ARGUMENT` (missing/invalid fields) |
| Handshake with a dummy 32-byte `hmac_key` and arbitrary `session_id` | fails at `ConfirmKeys` with `INVALID_ARGUMENT` |
| `StartNotifyStates` unauthenticated | hangs until deadline |

Credentials come from Sony Seeds in the cloud:

1. OAuth 2 + PKCE against `https://v1.api.auth.seeds.services` (CN host variant in app),
   redirect `ssh-app://signin?code=…`.
2. `GET https://v1.api.iot.seeds.services/devices` with the account token lists owned
   devices.
3. `POST /devices/{device_id}/session_keys` returns `device_id`, `key_id`, `session_key`,
   `hmac_key`, `expires_in` (~24 h).
4. Handshake: `ConfirmSignin(auth_data = SHA256(device_id))`,
   `ConfirmKeys(session_id = key_id, key_data = HMAC-SHA256(hmac_key, key_id))`,
   `GetNonce`, `GetSessionRandom(session_id)`, then sign each request with `hmac_key`.
5. The app's rolling `auth_token` chain is an optimization; calling `GetSessionRandom`
   before each RPC also works per community reports.

The device only accepts requests signed with a key it received from Seeds for the owning
account. There is no local key-provisioning RPC on the Bar 9 (its BLE registration
service is the app's cloud device-registration path, tied to Seeds signing).

**Consequence:** "no Sony account" and "gRPC plane" are mutually exclusive unless the user
supplies credentials obtained elsewhere (e.g. imports a session-keys JSON produced with
their own account via an external tool, or completes an optional one-time sign-in). That
is why the accountless TCP/HTTP planes are the primary design and gRPC is deferred.

## What gRPC would add (Bar 9 capabilities)

Beyond TCP 33336: live push state for all paths in the capabilities fixture; now-playing
metadata (`playback_control.title/artist/album/duration/position/playback_state/...`);
transport commands (`playback_control.playback_command` play/pause/prev/next); audio format
/ upmixer / virtualizer details; `sound_setting.sound_effect` (360SSM / Dolby Speaker
Virtualizer / Neural:X); DTS Dialog Control; Voice Zoom full range with `sound_setting.voice_zoom.availability` / `.unavailable_reason`; active virtualizer status via `playback_control.virtualizer`; subwoofer phase;
center-speaker mode/distance; test-tone flows; speaker connection status/history and
wireless frequency band; Sound Field Optimization (`sound_optimization.sound_gps/raee/slm`);
firmware update triggers; EULA/account info.

Some of those are also missing from the local capability list and require
vendor-specific handling; full parity is a research track, not a v1 promise.

## Optional authenticated mode (1.4.0)

Bravissima's default accountless mode still makes zero Sony cloud calls. The optional gRPC
layer now also includes the same OAuth 2 + PKCE sign-in and automatic key refresh flow used
by the official app, with an encrypted manual-import fallback.

- **Sign-in:** the app embeds the public BRAVIA Connect OAuth client identifier and IoT
  `x-api-key` observed from the official APK analysis/community prior art. A Custom Tabs/
  browser PKCE flow opens `https://v1.api.auth.seeds.services/user/authorize`; the
  `ssh-app://signin` redirect returns to Bravissima via deep link. The code is exchanged at
  `/token`; `/devices` selects the Speaker matching our saved mDNS unique id (or the sole
  speaker); `POST /devices/{device_id}/session_keys` yields `key_id`/`hmac_key`/`session_key`
  and expiry.
- **Automatic refresh:** refresh_token → new access_token → new session keys is performed
  proactively an hour before key expiry and reactively once if a handshake/auth fails. If
  the refresh token is invalid/revoked, the UI asks for sign-in again; the accountless app
  keeps working. No rebuild or computer needed when keys expire.
- **Background refresh (WorkManager):** a network-constrained periodic worker runs every
  ~8 h (±2 h flex) to refresh tokens and fetch new session keys even when the app is not
  opened, persisting the Keystore-encrypted bundle for the next session. Sign-out cancels
  the worker. Settings › Sony account detects whether Bravissima is battery-optimized or
  background-restricted (`PowerManager.isIgnoringBatteryOptimizations`,
  `ActivityManager.isBackgroundRestricted`, refreshed on resume), shows a neutral
  "Background activity: Optimized/Unrestricted/Restricted" row, warns only when restricted
  or renewal failed, and offers a shortcut to app settings. WorkManager/Doze/OEM battery optimizations can still delay a run;
  if the refresh token is revoked/expired or the device has no network beyond key lifetime,
  the app asks for sign-in again on next open. Accountless users never schedule this work.
- **Manual fallback:** the advanced dialog still accepts a session-keys JSON object
  (`device_id`, `key_id`, `hmac_key`; optional `session_key`, `expires_at`) when someone
  wants to supply keys directly. The app never embeds user key material or fixtures.
- **Storage:** all credentials and pending PKCE state are encrypted with an Android Keystore
  AES-GCM key in app-private preferences; `allowBackup=false` excludes them from backups.
  Sign-out wipes stored tokens/keys and pending sign-in state; logs/UI state never contain
  secrets.
- **Transport:** `GrpcClient` (OkHttp channel, h2c `:55051`) runs `ConfirmSignin` →
  `ConfirmKeys` → `GetSessionRandom`, then HMAC-SHA256-signed `GetStatesWithAuth` /
  `ExecCommandWithAuth` and the `StartNotifyStates` stream. Requests are serialized; session
  tokens roll with responses; keepalive pings stay off.
- **Curated feature set:** now-playing metadata + prev/play-pause/next transport; sound
  effect mode, subwoofer level, Voice Zoom level, DTS Dialog Control, A/V sync (ARC/HDMI/
  auto), center speaker mode/distance, subwoofer phase/position, wireless frequency band,
  CEC power-off sync, and wireless-speaker connection status. All failures fall back cleanly;
  accountless TCP/HTTP remains the default and complete surface.
- **Not implemented:** firmware triggers, test tones, Sound Field Optimization, account
  management, DSEE and other research/phase-2 capabilities.
- **Testing:** wire codecs, key parsing/redaction/signing, OAuth HTTP client (fake Seeds
  server), and gRPC client (local fake gRPC server) are unit tested. A real-device
  authenticated smoke test requires a Sony account login and is intentionally not automated.

## Setting availability

Curated settings can carry `.availability` (bool) and `.unavailable_reason` (enum)
alongside the value. The Sound screen fetches `sound_setting.av_sync.hdmi_auto.availability`
and `.unavailable_reason` (`not_detect_bar_hub_lipsync_tv`) and renders the toggle grayed
with the reason instead of writing; Voice Zoom uses its own availability/reason pair.
After an accepted `ExecCommandWithAuth`, the optimistic value is kept until a
notification or the next poll confirms it, avoiding stale immediate GetStates races.
