# Bravissima

## Platform & Form Factors
Android, Jetpack Compose. Phone first; foldables and tablets supported (adaptive layouts,
unlocked orientation). **minSdk 36 (Android 16)**, target API 37. Package
`dev.sebastiano.bravissima`.

## Users
The owner of a Sony BRAVIA Theatre Bar 9 whose phone lives on a different VLAN from the
soundbar and who wants fast, everyday control without signing in to Sony.

## Product Purpose
Replace Sony | BRAVIA Connect for discovering, configuring and controlling the soundbar with
a native, accountless app: power, volume, inputs, sound settings, deeper device settings, and
quick surfaces (widgets and Quick Settings). Success is a one-tap everyday experience that
never asks for a Sony account and works across VLANs.

## Positioning
The only native Android controller for BRAVIA Theatre soundbars that needs no Sony account,
no cloud and no phone on the soundbar's VLAN, and adds first-class widgets and Quick Settings
controls the official app does not have.

## Operating Context
Phone and soundbar may sit on different VLANs/subnets (routed); home listening; one-handed quick actions
many times a day; occasional deep settings; interruptions and standby. No internet dependency.

## Capabilities and Constraints
- Accountless local control via TCP 33336 (requires External Control; the app auto-enables it
  on first connect with a one-time explainer), HTTP 54545 management reads, mDNS discovery
  with manual/stored IP fallback.
- Features that exist only on the Sony Seeds-authenticated gRPC plane are optional: a user can
  sign in with a Sony account in-app (or import keys as an advanced fallback) for now-playing,
  transport and extended sound/speaker controls; background refresh keeps keys alive. Without
  an account those controls are hidden rather than faked.
- Architected for multiple devices; **only the HT-A9000 / BRAVIA Theatre Bar 9 is supported
  for now**.
- BLE is not a control path on the Bar 9 (no Tandem service); BLE-only models are out of v1
  scope unless requested.
- Sound Field Optimization (microphone calibration) is deferred to phase 2.
- Quick surfaces: one "Soundbar" launcher tile opening the popup (power, volume, mute,
  input, full-width sound shortcuts) plus shared-state toggle tiles (night mode, sound
  field, voice enhancer, power); responsive 2×2, 4×1 and 4×3 widgets with setup, optimistic
  action, Reconnecting… and Retry/Unreachable states.
- No firmware flashing in v1; show versions/diagnostics only.

## Brand Commitments
- Name: **Bravissima**.
- Visual world: **Signal Console** — a warm aluminium/graphite listening instrument with burnt
  signal orange (light) / amber lamp (dark), monospaced numerals and silkscreen labels, flat
  hairline plates, square-at-rest keys that round when live, and a dominant volume fader.
  Material 3 **Expressive** supplies adaptive layout, springs and accessibility behaviour, not
  the stock card/pill/switch look. Brand palette is the default; dynamic wallpaper colour is
  opt-in. See `DESIGN.md` and `MOTION.md`.
- Original technical linework and glyphs only (no Sony assets, fonts, artwork or imitation of
  Sony's app). Adaptive across devices, purposeful motion, reduced-motion parity.
- Same functionality as the official app to the maximum extent possible accountless.
- Convenience is designed for the sofa in a dark living room: one-handed first-screen access
  to power, volume, mute, input and night mode; power is hold-to-activate; volume is precise
  and haptic.

## Evidence on Hand
- Protocol specifications and device fixtures: `docs/protocol/`.
- App and device research: `docs/research/`.
- Clean-room analysis artifacts outside the repo: `local analysis/`.
- Implemented: Signal Console adaptive icon (orange field orb + sound waves over an anodised soundbar slab, with Android 13+ monochrome themed-icon layer) and Canvas illustration set (soundbar hero, search/empty/
  error/sound-field orbs), visual tokens (`DESIGN.md`, `Color.kt`), `MOTION.md`, product
  copy, synthetic UXR panel record (`docs/ux/panel-2026-12-18.md`). Still absent by design:
  real-user testimonials/sessions (moderated hardware sessions remain a pre-launch gate).

## Product Principles
1. Accountless and local-first; nothing leaves the LAN.
2. Glanceable in under two seconds: everyday controls and surfaces first.
3. Honest about device capabilities: hide what the device cannot do, explain errors plainly.
4. Quiet and private: no telemetry, no ads, redacted diagnostics.
5. Adaptive and accessible by default.

## Accessibility & Inclusion
Targets at least 48 dp; TalkBack labels and state announcements; font-scale tolerance; contrast
from the design system; reduced-motion resting states; no color-only state; keyboard/D-pad
focus order; not hover-only (per the android-ux-skills standards).

## Explicit Non-Goals
Sony TV/Google TV remote features; cloud sync/accounts; ads or analytics; copying Sony assets
or copy; iOS; firmware flashing; BLE-only soundbar models in v1.

## Screens & Flows in Mind
- **Remote**: hero soundbar illustration + power, volume, mute, input, sound field, night mode.
- **Sound / Settings**: grouped settings driven by live capability probes; list-detail on wide
  windows.
- **Onboarding**: discover (mDNS/manual IP), connect, External Control explainer, capability
  probe, success illustration.
- **Device**: model/firmware/network info, redacted diagnostics, licences.
- **Quick Settings**: main popup tile plus toggle tiles (night mode, sound field, voice,
  power).
- **Widgets**: compact 2×2 and wide 4×1 with power/volume/input/toggles.
