# Changelog

## Unreleased

- **Live hardware LEDs:** the 3D stage now overlays state-aware LEDs. Soundbar LEDs are dark in standby; when on, the right power LED is white (blue in Bluetooth mode, blinking blue while pairing) and flashes white on commands; the left command LED blinks white on commands, green when pairing completes, red on errors and blue while pairing. Satellites show red when off and green when on, with up to three white battery bars from signed-in gRPC `battery.life.rl/rr`; subwoofers show red when off and green when on. Reduced motion uses steady colours instead of blinking.
- **Tactile console keys:** console keys, action keys, power, step keys, bottom tabs and onboarding split/range keys are now rendered as matte moulded keycaps — a raised, flat top face over a darker rim/skirt, a tileable normal-lit pebble microtexture, crisp top rim light and lower rim shade, a contact shadow, and a pressed state that sinks into the panel. No gloss gradients; applies across light/dark and accent/hot fills while keeping text, focus rings and accessibility semantics unchanged.

## 2.1.0 — 2026-12-27

- **3D display model library (Astra 6.3):** 29 independently modelled, validated GLB units covering all supported BRAVIA Connect bars/systems (HT-A9000, HT-A8000, HT-A7100, HT-A9M2 + control, HT-A8 + front speakers, HT-B500 + sub, HT-B600 + sub, HT-S60 five-piece system, HT-S2000, HT-AX7 + rears, HT-A9 + control) and the optional subs/rears (SA-SW3, SA-SW5, SA-SW7/8/9, SA-RS3S, SA-RS5, SA-RS8/9). Adds generator/validator/lineup tooling, Blender previews and a dimensions/source manifest in `docs/3d-models.md`; the original three GLBs remain byte-identical.
- **Runtime 3D rig selection:** the Remote stage now selects the right clean-room rig from the connected model (HT-A9000/8000/7100/S2000 use the original bar-led camera, while fixed systems like Quad, Trio, Bar 5/6, System 6 and AX7 get bounds-framed multi-unit scenes). Connected gRPC subwoofer/rear model names choose the matching SA-SW*/SA-RS* GLBs, including dual subwoofers; unknown models keep the neutral generic stage.
- **Experimental multi-model support:** added a public BRAVIA Connect model catalogue (Sony's compatible-model list + community transport data) and removed the HT-A9000-only connection gate. TCP-capable models (HT-A8000 / Bar 8, HT-A7100 / Bar 7, HT-A9M2 / Quad, and HT-A9) are now discoverable/scannable and connect through the same capability-probed accountless TCP path, clearly labelled **Experimental**; Bluetooth-only models (Bar 5/6, System 6, HT-S2000, HT-AX7) and the gRPC-only Trio (HT-A8) show why they cannot connect yet. Each supported Wi-Fi system gets its own clean-room 3D rig and accessory selection (below); see `docs/hardware.md` for the compatibility matrix and sources.

## 2.0.0 — 2026-12-27

- **Skeleton alignment:** the Remote loading skeleton now uses the same 118 dp disabled fader panel (border, background, tick scale and thumb) as the connected Remote and drops the extra progress rule that shifted everything down, so the Mute/−/+ row, input grid, shortcuts and Now playing card line up with the real layout. Removed the same top progress shift from the Sound and Quick Controls skeletons.
- **Power key:** the hold-to-turn-off interaction now drains live orange down the key as a visible countdown (full orange at press → panel revealed as the 650 ms elapses → long-press haptic and power command). Gesture handling was hardened to track the pointer directly, and diagnostic `BravissimaPower` logs record tap/hold completion, early release and command results (state, link, pending, error — no secrets) to diagnose intermittent power failures.
- **Standby fader:** disabled volume fader thumb no longer uses a translucent fill that let the rail and ticks show through (looking broken). In standby/disabled it is now an opaque ghost key with a hairline outline and centred grip, so the saved level reads as intentionally locked rather than glitched.
- **Ping-pong scan & sequenced handoff:** the scan rule now glides right-to-left back and forth instead of teleporting to the start. Completing onboarding now moves the soundbar silhouette to the Remote scene position on a clean backdrop first; only after it lands does the Remote UI fade in beneath it, so the end state no longer fades in while the shared element is still travelling.
- **Consent only when enabling External Control:** first-time onboarding connects read `system.externalcontrol` without changing it. If the soundbar already has External Control on, Bravissima saves it and goes straight to Remote with no prompt; the **Allow local remote control?** dialog only appears when External Control is actually off and confirming will enable it (cancelling leaves the bar untouched).
- **Smoother onboarding camera:** the intro camera now follows a C1 cubic-Hermite track with a dolly arc, drifting pitch/yaw and a long eased settle instead of linked smoothsteps; it holds still through the LED burst and timing is unchanged. Discovery's not-found state now points cross-VLAN households to the IP/subnet tools ("Connect by IP or subnet").
- **Onboarding cinema & discovery cleanup (with Astra 6.3 + android-ux-skills review):** no top wordmark row; one fixed full-screen Filament stage sits behind the setup page and drives the intro — close-up pan across the bar width, pause at the right end, command LED blink, full-screen orange/green burst, then an off-centre camera projection settles the scene into the bottom slot while permission content fades in (no SurfaceView resize, so no clear-colour seam/banding). Skip on tap; reduced motion jumps to the resting state. Discovery lost the LOCAL LINK panel and title blurb: a compact **Search again | gear** split button sits above a looping scan rule, status copy and the live soundbar result list; the gear opens a console bottom sheet with Direct IP and Subnet tabs. IP and subnet use a numeric segmented IPv4 field (auto-advancing groups, dots always in place, no full keyboard); subnet takes a full address and a range picker (`/22`–`/30`, default `/24`, host bits masked by the scanner). Sheet content scrolls and the primary action stays pinned above the numeric IME. The vector illustrations are gone — a drifting magnifier sits over the live 3D bar. The bar shows both front LEDs ~2 cm apart: a dim white power LED and an RGB command LED that is off at rest and only blinks during a pulse (white commands, green pairing, red errors, blue Bluetooth pairing). Completing onboarding hands off a lightweight Canvas soundbar silhouette from the bottom stage to the Remote 3D scene instead of spawning a second opaque Filament surface.
- **3D connected system:** Remote now renders the connected hardware above the volume readout with Filament: Astra 6.3–built GLB models of the HT-A9000 soundbar, SA-SW5 subwoofer and SA-RS5 rear speakers (from official dimensions/product photos) appear as the soundbar alone or with whichever subwoofer/rears the signed-in gRPC state reports connected. Drag to orbit, double-tap (or accessibility Reset view) to reset; the scene is announced as a single 3D image node.
- **Wireless speakers management:** new Settings › Wireless speakers page with signed-in status/model/firmware for the soundbar, subwoofer(s) and rear speakers, a link-status row, guarded start/replace linking actions (add all / replace subwoofer / replace rear speakers with confirmation) plus complete/cancel linking and the wireless frequency band control. Signed out, the rows are grayed with accent **Requires login**.
- **New adaptive icon:** Nano Banana 3 (Gemini image model) explored the mark in SVG; the chosen direction is a live-orange field orb emitting two bold sound waves over a cream anodised soundbar slab with a burnt-orange slot, on flat warm graphite. Replaces the detailed orb/pill/waves icon with a bolder, 48 dp-legible mark, adds Android 13+ monochrome themed-icon support, and keeps the artwork inside the adaptive safe zone. Source SVG is in `docs/ux/bold-redesign/app-icon.svg`.
- **New visual world — Signal Console:** warm anodised aluminium + burnt signal orange (light),
  warm graphite + amber lamp (dark); brand palette is now the default and wallpaper colours
  are opt-in. State is atmosphere: mute desaturates, night warms the room, standby keeps the
  normal theme with non-power controls ghosted and Power as a filled WAKE key.
- **Foundation rewritten:** `SignalKit` (flat hairline plates, console keys with 6→18 dp
  shape morph, hold-to-power 650 ms, vertical fader with direct relative drag and ±1 keys,
  console step keys, section labels, original volume-driven field artwork), Mono instrument
  typography, 3–12 dp console shapes, custom rocker switches, custom console bottom bank/rail
  (`LISTEN / TUNE / SYSTEM`).
- **Every surface:** Remote rebuilt around the volume instrument, connected 3D speaker stage
  and thumb-zone key matrix; Sound restyled with console trims and labels; Settings
  landing/details/list-detail flattened and de-iconised; onboarding rebuilt as a cinematic
  Filament intro plus console setup pages; Quick Controls sheet rebuilt with console keys;
  notices/loading/permission/connecting screens restyled; launcher icon and widget preview
  colours brought into the new palette.
- **Safety & accessibility:** hold-to-power prevents accidental power changes; fader keeps
  relative drag after touch slop, no track-tap jump, haptics and accessibility setProgress /
  custom actions; 200% text and reduced motion pass; new contrast/state token tests.
- Docs rewritten: `DESIGN.md`, `MOTION.md`, `PRODUCT.md`; README design section updated.
- Write timeouts are reconciled with one `get` before rollback: if the bar applied the change but its reply arrived late, the control stays applied with no error notice. TCP request timeout raised from 2.5 s to 3.5 s to avoid false timeouts under rapid tapping.
- Loading/reconnecting states now mirror the connected Signal Console layout instead of generic hero cards: Remote keeps the volume stage/fader, key row, input grid, sound shortcuts and Now playing card; Sound keeps the same Dialogue/Late listening/Surround/Levels panels with ghost toggles, choices and sliders; Settings keeps the real home list and per-destination groups; Quick Controls keeps its volume/input/shortcuts stack. Labels stay real, controls are non-interactive, and a thin accent progress rule marks activity.
- Sony sign-in waiting state redesigned in the Signal Console language: staged status (waiting for browser → verifying approval → linking soundbar), a numbered step list with text statuses, calm progress rule, clear privacy note, and consistent console action keys (“Open browser again” / “Cancel sign-in”) instead of the stock spinner/button row.
- HDMI A/V sync automatic now respects the bar's `sound_setting.av_sync.hdmi_auto.availability` / `.unavailable_reason`: it is grayed with an explanation (e.g. “TV doesn't support automatic lip-sync”) when the TV cannot auto-detect, and gRPC writes no longer trigger an immediate stale GetStates that made the switch snap back off after an ACK.
- Vertical Surround Engine is now shown properly as a read-only status from signed-in gRPC `playback_control.virtualizer` (Active / Inactive with the active engine, e.g. 360SSM), with a grayed **Requires login** row when signed out. The speculative TCP `audio.virtualizer` toggle was wrong and the feature is now read-only; Sound field remains the accountless surround control and Sound effect mode is the signed-in selector.
- Voice Zoom is now handled through the signed-in gRPC plane with its full official schema: `sound_setting.voice_zoom.on_off`, `.voice_zoom` level (−15…15), `.availability` and `.unavailable_reason`. It shows a grayed **Requires login** row when signed out, an explained unavailable state (compatible BRAVIA TV / input / audio mode / picture mode) instead of failing writes, and a console toggle + level stepper when available. TCP `audio.voicezoom3` stays unused because the Bar 9 rejects writes.
- Signed-in-only settings and commands are now always visible when signed out, grayed out with a bold accent-coloured **Requires login** label: Additional sound, Speakers, Additional details (diagnostics), and Now playing transport on Remote.
- Refinements after first real-device feedback: connecting always uses the normal light/dark theme with a skeleton/loading state (no stale standby colouring); standby follows the normal theme instead of near-black with a filled high-contrast Power/WAKE key; sound toggles respond to touch again; all console keys/level controls give haptic feedback; Sound gains a Dialogue/Late/Levels flow without a single-item Advanced disclosure; error notices are compact inverted floating bars with animated enter/exit; added Settings › About › Open source licenses; Glance widget layouts and previews rebuilt in the Signal Console language (light/dark, mono numbers, console keys, normal-theme standby).

## 1.5.4 — 2026-12-25

- **Lock-screen widget redesign:** warm-dark "listening stage" card with sound-field artwork and apricot glow, device name + status line, instrument volume readout with 5-segment meter, and stateful controls: active shows Mute/Power header + −5/+5 footer; standby shows a full-width Turn on button. Fixes the clipped compact layout.

## 1.5.3 — 2026-12-24

- **Lock-screen widget:** tall/lock-screen layout now matches the redesigned widget: name/status with Mute and Power on top, large centred volume number, and a −5/+5 footer. On taller layouts the footer grows to 64 dp.

## 1.5.2 — 2026-12-24

- **Snackbars:** removed Dismiss buttons; transient notices now dismiss automatically after 5 seconds. Connection-failure snackbars keep their Retry action.

## 1.5.1 — 2026-12-24

Follow-up fixes from the second main-app panel and surfaces review.

- **Slider safety:** vertical scrolling that starts on a slider no longer changes a level and track taps do nothing; relative horizontal drags still start after touch slop, hold-to-repeat still commits the final value, and disabled/muted tracks are distinct.
- **Voice zoom:** one Voice zoom single-select (Off, Low, Medium, High) under Voice enhancer; Off sends off, Low/Medium/High send on + levels 0/1/2 as one optimistic combined change with rollback.
- **Top bar, insets and navigation:** edge-to-edge headers behind the status bar, vertically centred title/back/action line, aligned 16 dp content margins, content scrolling behind the bottom bar with bottom inset padding, icon-only navigation indicators, 32 dp detail slide on phones with predictive back, fast tab fade, tab scroll preservation, no duplicate state keys on compact↔medium resize (also fixed a resize crash caught by the regression test).
- **Standby and settings:** standby inputs stay enabled and wake+select in one tap with pending tonal state; network standby turning off asks for confirmation; checked disabled switches keep a visible track; Technical details and Advanced use a top-anchored disclosure; Advanced folds IMAX/DRC/Dual mono with a changed-values summary; Sound order is Levels → Processing → Advanced; Dual mono options renamed Main audio/Second audio/Both; diagnostics loads on open with no Refresh row and merged network facts; Soundbar facts split into three groups without Manufacturer; rename validates >32 characters with counter, disables Save and focuses the field; wide Settings has a category heading, centred capped detail and wider list at large text; InfoRow values start in a fixed column near labels; option order puts Off first; choice spacing 4/8/24; expanded Remote volume pane is dominant; navigation icons and copy polished.
- **Accessibility semantics:** removed duplicate content descriptions from controls, one focusable node per control with matching roles and selected/expanded/value state, sliders expose range and spoken units, headings on card/pane titles, Mute as a button with on/off state.
- **Surfaces:** speaker-with-waves mute icon, small widgets show number/−5/+5/Mute or Turn on (Power only on tall), tall widget fills its height with ≥72 dp steps, name/glyph context and exceptional statuses, forced tiny widgets show state and open popup instead of Enlarge text; setup uses a filled button; uniform 8 dp insets; Soundbar tile is active when on, inactive in standby/unreachable and unavailable during setup; distinct soundbar-anchored tile icons; unreachable popup shows only name/Unreachable/Retry; popup status icons readable in light/dark; 200% popup scrolls clear of gesture bar; widget dark theme verified; launcher widget taps verified.

## 1.5.0 — 2026-12-24

Critique pass fixes from the six-seat Pioneer UI panel and the widget/tiles/popup review.

- **Level control:** rebuilt shared slider for volume, bass, rear and A/V sync — relative
  drags, track tap steps by one, hold-to-repeat (400 ms then ~8 steps/s), 10 ms A/V sync
  steps with intermediate device values, 48 dp touch target with 8 dp gaps, expressive
  vertical handle and gap, focus ring around the handle, digit roll only for single steps.
- **Mute as a state:** constant Mute toggle and position, filled when muted, subdued number
  and neutral track, Muted status on Remote/Sound/popup, raising volume unmutes, lowering
  stays muted, reserved three-digit width.
- **Choice groups:** measured Material 3 Expressive connected button groups — separate
  centred buttons, no outline/dividers/check slot, selected pill, primary for Input and
  secondary for other settings, automatic 1-row / 2-column / single-column fit.
- **Focus, navigation and accessibility:** shared 3 dp ring 2 dp outside every focusable
  control (keyboard/D-pad only), Remote at the bottom of the back stack, compact Settings
  details as real Navigation 3 entries with predictive back slide/fade, saved rename
  dialog/draft/cursor, Technical details and per-detail scroll state across resizes,
  adjustable/selected/toggle/heading semantics, 200% text rail and header fixes.
- **Truthful power and chrome:** one stable top-bar power action on Remote and Sound;
  removed every top-bar Refresh and reload on foreground/page open; Retry after read
  failure; single loading Refresh on Connection & diagnostics; Voice zoom grouped below
  Voice enhancer; full-width shortcut switch rows; outlined Settings icons, shared card
  title pattern, capped wide Settings detail (640 dp) and 320 dp list, aligned Sound
  columns, moved Automatic firmware updates, direct Add Quick Settings tile prompt,
  removed setup auto-search switch, Spotify polish.
- **Widgets:** responsive layouts by available space/text size; tall widget shows only a
  large volume number (meter/artwork removed, Glance 10-child Row bug gone); launcher 2×2
  uses status/power/volume/mute/steps; 150×150 and 4×1 layouts fit 48 dp targets; 110×110
  and 56 dp tall are unsupported; setup-only state; last confirmed state never disables by
  age; optimistic taps coalesce to one final write; Reconnecting… then Unreachable + Retry;
  Glance state revision recomposes open sessions immediately; static 2×2 add-widget preview.
- **Tiles:** shared snapshot; Soundbar tile is a plain launcher (never lit, always tappable);
  toggles keep last confirmed state while checking, become unavailable on failure/after
  3 s, before setup and (sound toggles) in standby; soundbar-anchored icon family.
- **Popup:** no Close target beside Power; power/Retry at row end; reserved status line with
  Muted/Standby/Reconnecting…/Unreachable; full-width switch rows; shared disabled and mute
  treatments; TalkBack dismiss action; fits on one screen at 100% text.

## 1.4.6 — 2026-12-20

- Lockscreen widget visual redesign focused on basics: header (name/status, power, mute),
  a tonal volume instrument panel with large readout + original abstract soundbar/wave
  artwork, a 10-segment volume meter, and full-width −5/+5 controls. Removed the extra
  Sound field/Voice feature chips.

## 1.4.5 — 2026-12-20

- Lockscreen widget: give the volume row 84dp height (readout box 80dp, 40sp digit) so the
  large volume number is not clipped at its baseline.

## 1.4.4 — 2026-12-20

- Redesign the 4×3 lockscreen widget so the card is no longer mostly empty: header row,
  large centred volume readout with ±5 controls, and a bottom row of labelled Sound field /
  Night mode (or Voice) toggle chips; rows distribute across the full lockscreen height.

## 1.4.3 — 2026-12-20

- Fix the 4×3 lockscreen widget layout: the volume label box no longer requests full size
  next to the weighted row, so the ±5 volume buttons render on the right instead of being
  pushed out of the lockscreen card.

## 1.4.2 — 2026-12-20

- Add a dedicated 4×3 / lock-screen widget layout (250×180dp responsive size) with larger
  header, power/mute chips, big volume readout and ±5 buttons; fixes the sparse 4×1 strip
  appearing in the Android 16 QPR2+ lock-screen widget slot. Existing 2×2 and 4×1 home
  layouts unchanged.

## 1.4.1 — 2026-12-20

- **Faster reconnect without a foreground service:** TCP requests are now pipelined
  (id-correlated, 15 ms write pacing instead of serializing each request behind the
  previous reply) and the feature probe runs concurrently. On the real Bar 9, 30 feature
  reads complete in ~0.6 s pipelined vs ~0.3 s per sequential request. Transport/bootstrap
  timeouts now leave the link DISCONNECTED instead of falsely promoting an empty
  Connected state, so reconnect/retry works.
- **Connecting states:** branded connecting/reconnecting surfaces with the soundbar hero,
  wavy Material 3 progress, and tonal skeleton cards for Input/Sound shortcuts/Sound/
  Settings/Quick Controls; warm reconnects keep cached controls visible with a slim
  progress line. Static skeletons; no decorative loops.

## 1.4.0 — 2026-12-20

- **Bluetooth pairing system** in Settings → Bluetooth:
  - **Pair this phone** enables soundbar pairing mode then opens Android Bluetooth settings;
    **Pair another device** enables pairing mode and shows instructions; both show active
    state, connection/result, and a Done/Stop action.
  - Signed-in gRPC path uses `bluetooth_setting.pairing_mode` (`pairing`/`off`) and reads
    `pairing_a2dp_0.status` / `.result`; accountless fallback uses the TCP sequence
    `main.input=bluetooth` → `bluetooth.mode=Off` → 500 ms → `RX` (verified ACK and pairing
    light on real Bar 9 001.441), restoring the previous input on refusal.
  - If gRPC is connected but refuses the pairing setting, the app falls back to TCP.
- **Spotify Connect setup guide** in Settings: read-only `playback_control.spotify.status`
  / playlist status, same-Wi-Fi steps, Open/Get Spotify, Spotify Connect help link, and
  explicit note that Spotify sign-in stays inside the Spotify app.
- Catalog now polls Bluetooth pairing and Spotify status paths; tests for TCP pairing
  sequence/restore and catalog coverage.
- Remote now-playing card stays hidden for TV/Bluetooth inputs that report a playback
  state but no track metadata (observed on real Bar 9).

## 1.3.2 — 2026-12-20

- Retry the soundbar connection immediately when MainActivity resumes while disconnected,
  instead of waiting for the reconnect backoff after the bar/network becomes available.

## 1.3.1 — 2026-12-20

- Treat `audio.360ssm` as read-only on HT-A9000 firmware 001.441 (`set` returns ERR even
  with Sound field on); remove it from auto/remote/Quick Controls interactive toggles so
  tapping it no longer produces a refused-write error. Sound Field remains controllable;
  gRPC Sound effect mode remains the signed-in control.

## 1.3.0 — 2026-12-20

UX/UI cleanup from the independent GPT-6.3 Astra walkthrough critique, on top of the
bug fixes landed in 1.2.3-era commits:

- **Settings IA:** renamed System → Settings with a task-based landing page (Soundbar,
  TV & HDMI, Bluetooth, Power & standby, Sony account, App colors & widgets, Connection
  & diagnostics, About). Device name is now a dialog row; Forget lives under Soundbar with
  an External Control opt-out checkbox; About no longer mixes in forget.
- **Authenticated controls moved out of Settings:** Now playing appears on Remote only for
  active controllable sessions; additional sound/speaker controls live in Sound (with
  overlapping accountless controls hidden while connected); authenticated system/status
  details live in Connection & diagnostics. Sony account is a state-driven management page
  (signed out / signing in / healthy / imported / reauth) with neutral battery status,
  last renewed, advanced details, and clearer sign-out/remove dialogs.
- **Trust & privacy copy:** "No account required" instead of absolute no-cloud claims;
  consent dialog explains External Control without port/VLAN jargon; manual import
  disclosure explains optional refresh-token renewal; battery optimization is shown as
  "Optimized" without warnings unless restricted or renewal fails.
- **Remote & Quick Controls:** simplified Remote header (Turn off action, no healthy
  subtitle), smaller hero, "Sound shortcuts" with no duplicate On/Off sublabels or tile
  borders, Quick Controls opens fully expanded, adds power in both directions, removes
  duplicate volume subtitle/borders, and uses "More sound settings".
- **Onboarding:** rationale before Android's nearby-devices prompt with settings recovery;
  compact hero; single searching/empty messages; manual IP entry and "Scan another
  network" without protocol jargon; no auto-expanded manual tools.
- **Widgets & Quick Settings:** cached main tile no longer looks live; widget volume chips
  display their ±5 step, compact header has a 48 dp target, wide widget prioritises
  volume −/+ over Night mode.
- **Labels & diagnostics:** plain-English HDMI/Bluetooth/DRC labels and hints, consolidated
  connection summary with collapsible technical details, TTS/announcement duplicate live
  regions removed, adaptive account action layout for large fonts.

## 1.2.2 — 2026-12-20

- Show background-refresh/battery-optimization posture in Authenticated extras: detects
  battery optimization and background restriction, updates on resume, explains impact and
  links to app battery settings.
- Delay accountless TCP connection-error notices until a disconnect persists for 8 seconds
  (in-session command errors still surface immediately); temporary browser-handoff/network
  blips now show “Reconnecting…” without an alarm.

## 1.2.1 — 2026-12-20

- Add WorkManager background refresh (`GrpcKeyRefreshWorker`, network-constrained,
  ~8 h ±2 h flex) so Sony access/session keys refresh while the app is unused; sign-out
  cancels the work; refreshed bundle stays Keystore-encrypted; accountless installs never
  schedule it.
- Update authenticated-extras copy/docs to explain background refresh and its limitations.

## 1.2.0 — 2026-12-20

- Add in-app **Sony Seeds OAuth 2 + PKCE sign-in** (browser/Custom Tabs, `ssh-app://signin`
  deep-link capture, token exchange, device lookup by soundbar unique ID, session-key
  fetch) with public BRAVIA Connect client identifiers observed from the official APK.
- **Automatic session-key refresh** via refresh_token one hour before expiry, plus one
  reactive refresh/retry on handshake auth failure; re-authentication prompt when refresh
  fails. No manual re-keying or rebuild when keys expire.
- Keep encrypted manual session-keys import as an advanced fallback; add sign-out wipe of
  tokens/keys/pending PKCE state; manifest `allowBackup=false`.
- Add fake-Seeds HTTP tests for PKCE URL, token exchange/refresh, device selection and key
  fetch; build/version bumped to 1.2.0.

## 1.1.0 — 2026-12-20

- Add optional **authenticated gRPC extras** using user-supplied Sony Seeds session keys:
  now-playing metadata, transport (prev/play-pause/next), sound effect mode, subwoofer level,
  Voice Zoom level, DTS Dialog Control, A/V sync (ARC/HDMI/auto), center speaker mode and
  distance, subwoofer phase/position, wireless frequency band, CEC power-off sync, wireless
  speaker status.
- BYO-keys boundary: no Sony cloud/OAuth/key retrieval, no embedded credentials or client IDs,
  keys encrypted with Android Keystore (`allowBackup=false`), expire-aware and wipeable;
  accountless TCP/HTTP remains default and complete.
- Curated settings under System › Authenticated extras; invalid/expired keys rejected with
  plain errors.
- gRPC wire codecs, HMAC signing, key parsing/redaction, client handshake/states/exec against
  a local fake gRPC server, plus import/storage UI.
- Dependencies: `io.grpc:grpc-okhttp` / `grpc-stub` (runtime), `grpc-netty-shaded` (tests).

## 1.0.0 — 2026-12-19

First public release: a complete accountless, local-LAN Android controller for the Sony
BRAVIA Theatre Bar 9 (`HT-A9000`, firmware `001.441`).

- All verified TCP 33336 controls and settings: power, volume, mute, inputs, sound field,
  360 Spatial Sound Mapping, Vertical Surround Engine, Voice Enhancer, Voice Zoom + level,
  Night mode, IMAX Enhanced, A/V sync, dual mono, DRC, Auto Volume, bass/rear levels, HDMI
  CEC/passthrough/standby link/ARC, Bluetooth quality/mode, standby/update settings, device
  name, device identity, network diagnostics, diagnostics and External Control consent +
  best-effort revocation.
- Read-only HTTP 54545 management diagnostics in System › Network & diagnostics: connection
  type, internet status, Wi-Fi signal/SSID/security, IPv4/DHCP/gateway/DNS, IPv6, MAC
  addresses and AirPlay name/status.
- mDNS discovery with manual IP entry and user-initiated `/24` subnet scanning, saved-device
  auto-reconnect and mDNS unique-id IP healing.
- Material 3 Expressive adaptive UI (phone/foldable/tablet), original illustrations, motion
  language, TalkBack live announcements, 200% font support, dynamic color + Apricot Glaze
  option.
- Quick Settings popup sheet + toggle tiles and 2×2 / 4×1 Glance widget surfaces with warm
  cache.
- Signed local release build; Apache-2.0 licensed; third-party notices included.

Not in v1 (phase 2 / out of scope): Sony account or authenticated gRPC features, Sound
Field Optimization calibration, firmware flashing, TV control, BLE-only soundbar models,
and cloud services.
