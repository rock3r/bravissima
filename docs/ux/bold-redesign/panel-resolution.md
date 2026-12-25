# Bold redesign — Pioneer UI critique resolution (2026-12-25)

Panel: full six-seat panel + director (`google/gemini-helium`, `claude-code/claude-opus-5-6`),
run against the built app on the fake HT-A9000 emulator (emulator-5600).
Full report: [`panel-report-2026-12-25.md`](panel-report-2026-12-25.md) (raw artifacts in
`/Users/rock3r/critiques/bravissima-redesign-20261225-1703/`).

**Verdict before fixes:** `refine` — 7 must-fix, 11 should-fix, 1 polish. Scores: visual 3,
motion 2, usability 1, content 2, accessibility 2, platform 3, adaptivity 2.
The director kept the console identity, fader/mute direction, hold-to-power and thumb-zone
layout; all seven must-fix issues were real and fixed, except where noted below.

## Fixed

- **e258ad-01 (blocker, fader):** fader now captures the live value via `rememberUpdatedState`
  at every drag start, drives the thumb/fill/ticks and the large number from one live preview
  value during drag, and commits on release. Two consecutive drags in both directions verified
  (30→61→47 in emulator automation, plus reverse case), no snap/jump, no track-tap jump.
- **e258ad-02 (mute key):** MUTE key added beside −/+ on Remote (filling the free width), active
  fill/rounded when muted; status reads `MUTED · TV`, number/fader dim; tapping + or dragging up
  unmutes, −/down stays muted; standby disables it. Verified tap/unmute via emulator.
- **e258ad-03 (200% text):** scrolling content is padded by the measured bottom navigation
  bar (`onSizeChanged` → `LocalBottomContentInset`); fixed key heights removed; all key labels
  can wrap two lines; rail widens with text scale and uses full names; fixed-width labels now
  wrap (Settings device model, disclosures, advanced choices); volume readout capped at 56 sp
  at 200% so rendered size stays ≥100%. Verified Remote 200% scrolled to end above nav,
  Sound/Settings 200% and medium 200% layouts.
- **e258ad-04 (filler captions):** `ConsoleKey` is one line by default; INPUT/CHOICE/SELECTED
  captions removed; input selection uses fill + rounded shape; group headings no longer repeat
  the current value; volume deck labels (`MASTER VOLUME`, `0—100`, `FADER`) removed; one-shot
  actions now use neutral outlined `ConsoleActionKey` (Add widget / Add Quick Settings tile,
  Continue, Connect, Retry, Sign in with Sony) without captions.
- **e258ad-05 (contrast):** accent fills now carry paired ink (signal orange `#E35514` with dark
  ink, light Night `#9A4710` with cream ink, dark amber with dark ink); no faded captions on
  filled keys; small orange text moved to ink/sub with the square marker carrying colour
  (Remote status, disclosure Open/Close); `ThemeContrastTest` passes.
- **e258ad-06 (focus rings):** `bravissimaFocusRing` is applied outside clipping shapes on
  ConsoleKey, ConsoleStepKey, HoldPowerKey, SignalVolumeFader, switches, rows, nav items and
  Back; fader also supports keyboard Up/Down/Page keys. Verified Tab shows complete rings on
  Power and fader.
- **Follow-up after panel (standby theme):** near-black standby was removed after user
  feedback; standby now keeps the normal light/dark theme, dims non-power controls, keeps
  inputs available and renders Power as a high-contrast filled WAKE key. System-bar polarity
  follows the actual light/dark theme; connecting now always shows the normal theme with a
  skeleton/loading state rather than stale standby colours.
- **e258ad-07 (system bars & palette):** MainShell selects status/navigation icon polarity from
  the actual target palette (standby near-black → light icons) and switches near the midpoint
  of the 250–300 ms animated palette cross-fade using `animatedSignalColors`; reduced motion
  snaps. Verified light-theme standby readable icons.
- **e258ad-08 (stepper hold):** ConsoleStepKey steps on press, repeats after 400 ms (down
  125 ms, up 200 ms), updates every step and stops on release; Sound's LevelStepButton already
  repeats. Verified 40→27 in 2 s hold and +1 tap → 28.
- **e258ad-09 (standby waking):** Power is single-tap WAKE in standby (hold remains for turning
  off); inputs remain available with the last-used input outlined in accent; volume, mute and
  shortcuts stay dim/disabled; verified tap wakes standby → on.
- **e258ad-10 (navigation names):** visible/accessible names now Remote / Sound / Settings,
  sentence-case sans, numbers removed; console key shape and selected fill kept.
- **e258ad-11 (control states):** switch off = hollow outlined track/thumb (≥3:1) with no mark;
  on = accent track + solid thumb + "I"; disabled steps keep the same outlined key and dim;
  radio indicators are both circles with ≥3:1 outline; disabled state/labels fixed.
- **e258ad-12 (Sound hierarchy):** panels regrouped to Dialogue (Voice enhancer + Voice zoom),
  Late listening (Night mode, Auto volume, Dynamic range), Surround (Sound field, Vertical
  surround engine, IMAX Enhanced), Levels; Dynamic range/IMAX/Dual mono are one-line current-
  value rows expanding options in place and auto-scrolling. Verified Dynamic range expansion.
- **e258ad-13 & platform-f6/f7 (Settings adaptivity):** `wideLayout` is passed from MainShell;
  list-detail uses the shared selected id at ≥600 dp with a slimmer rail at medium widths;
  selection and expanded Technical details survive 412→700→1280 transitions. Verified 700 and
  wider two-pane + expanded state.
- **e258ad-14 (tablet Remote):** expanded layout recomposed as two panes — volume instrument
  (number, status, fader, mute, −, +) capped at ~470 dp and input/shortcut panes sharing edges
  with no empty half-row; verified at 1280×800.
- **e258ad-15 (stray artwork):** removed arcs, dots, divider and field art from Remote; artwork
  remains for onboarding/connecting/empty states; MOTION.md updated.
- **e258ad-16 (headers/type):** one header pattern (page title left, 112 dp Power right on
  Remote and Sound), brand line and Sound subtitle removed, sentence-case sans for setting
  names/rows, mono caps only for section labels/short keys/units, Settings device row heads
  soundbar rows, second group renamed App; Settings nav rows sentence-case sans.
- **e258ad-17 (names/duplicates):** Back button named `Back` (role Button); ConsoleKey,
  HoldPowerKey, steps, rows, nav and switch use one semantic node with name + state + action;
  decorative switch has cleared semantics to avoid duplicate Switch nodes.
- **e258ad-18 (tab timing):** partially addressed by removing numbers/widening rail and using
  lighter labels; first-visit cold-compose delay still exists on the emulator — deferred as a
  known minor follow-up (precompose/idle warmup) rather than adding cross-surface complexity.
- **e258ad-19 (Spotify guide):** guide page removed from Settings destinations; one Spotify
  row opens Spotify directly or its store listing; no same-Wi-Fi instruction in the app.

## Rejected / deferred (with reason)

- **Voice zoom disabled when Voice enhancer is off (panel conditional suggestion):** not
  implemented; hardware behavior of the independent features was not verified on the real Bar 9
  and the fake server exposes them independently. Hiding/disabling could misreport device state.
- **Saved-level notch signature move:** not implemented in this pass; current muted/standby
  keeps the saved number and dimmed fader without a separate notch. Haptics at 0/100 were added.
- **e258ad-18 full precompose / instant tab content:** deferred; highlight updates immediately
  but first cold build of Sound can still take >100 ms on emulator. No synthetic page transition
  change was added that would compromise the peer fade.
- **Returning to Material stock switches/cards/pills for familiarity:** rejected; the panel's
  fixes were implemented within the brand console kit, and the deliberate non-stock direction
  remains.

## Untested / limits

- Real Sony Bar 9 and real phone were not used in this redesign pass (emulator + fake HT-A9000
  only, per brief); haptics strength, real touch latency and TalkBack speech were not felt/heard.
- Quick Settings tiles and Glance widget logic were unchanged in this pass except palette
  tokens/preview colours; no widget host/launcher interaction was exercised by the panel.
- Sony account sign-in, network subnet scan, forget/revoke, Bluetooth pairing, Spotify Installed
  path and error/reconnecting states were left untested by panel brief; connecting/skeleton
  rendering was restyled and compiled.
- First-switch tab timing on physical hardware is unmeasured (emulator cold-compose).

- **Voice zoom and Vertical Surround (post-install feedback):** Voice Zoom returned
  through signed-in gRPC using the official schema (`sound_setting.voice_zoom.on_off`,
  `.voice_zoom` −15…15, `.availability`, `.unavailable_reason`): grayed "Requires login"
  row when signed out, an explained unavailable row when the bar reports an unsupported
  TV/input/audio/picture mode, and a console toggle + level stepper when available.
  Vertical Surround Engine is shown as a read-only status from signed-in gRPC
  `playback_control.virtualizer` (Active / Inactive with the active engine), not a
  writable toggle. Signed-in-only gRPC groups (Additional sound, Speakers, Additional
  details) and Now playing transport stay grayed with an accent "Requires login" label
  when signed out.
