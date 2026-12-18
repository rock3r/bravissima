# MOTION.md — Bravissima

- **Design system:** Material 3 Expressive (`MaterialTheme.motionScheme`, `MotionScheme.expressive()`).
- **Token access:** call sites use `AppMotion` (`ui/motion/AppMotion.kt`), which resolves every
  spec from `MaterialTheme.motionScheme`; no raw tween/spring literals at call sites.
- **Reduced motion:** all animated surfaces have a legible resting state; the hero waves
  settle to a static level when animation scale is zero.

Entries are tagged `DECIDED` (human-ratified), `OBSERVED` (consistent in code, not yet
ratified), or `OPEN` (needs a product/design decision). Do not treat `OBSERVED` as ratified.

## Motion entries

### Hero sound-field waves (volume / mute / power state)
- **Intent** — Immediate input feedback and state clarity: the sound waves breathe with
  live volume, flatten in mute/standby, and never bounce or distract on repeated taps.
- **Binding** — `AppMotion.defaultEffects<Float>()` in `SoundbarHero` (`animateFloatAsState`).
- **Status** — `OBSERVED`
- **Reduced motion** — target level is applied immediately; bar/indicator state still
  communicates on/off/mute.

### Connection / error status banner
- **Intent** — State-change clarity when the link connects, drops, reconnects, or reports an
  error; quick fade, no spatial motion at the top of the shell.
- **Binding** — `AppMotion.fastEffects<Float>()` with `fadeIn`/`fadeOut` in `LinkStatusBanner`.
- **Status** — `OBSERVED`

### Slider values (volume, levels)
- **Intent** — Direct manipulation while dragging; value snaps/commits on release through the
  controller's optimistic write path. No decorative motion on the track.
- **Binding** — Material 3 `Slider` defaults + local drag state; commit on
  `onValueChangeFinished`. Gesture velocity/handoff tracked as `OPEN` for custom thumb work.
- **Status** — `OBSERVED`
- **Reduced motion** — system animation scale shortens Material ripple/state layers; value
  updates remain immediate.

### Switches, chips, buttons (quick toggles, input chips, power/mute)
- **Intent** — Frequent controls (tens/day): Material 3 state-layer and fast scheme only;
  optimistic local state confirms on ACK/notify and rolls back on refusal.
- **Binding** — Material 3 expressive component defaults + `MaterialTheme.motionScheme`.
- **Status** — `OBSERVED`

## OPEN

- **Screen transitions (Navigation 3)** — currently `NavDisplay` defaults; decide whether to
  use `fadeIn/fadeOut` with `defaultEffectsSpec` for top-level destinations and shared-axis
  for list-detail (requires human decision; status `OPEN`).
- **Quick Controls popup enter/exit** — window currently has no custom animation; decide
  between spatial expand from the tile or a quick fade (`OPEN`).
- **Onboarding illustration** — static hero today; adding a one-time wave/entrance animation
  is `OPEN` (rare/first-run allows expressive motion, must land on a legible resting frame).
- **Settings list-detail pane transition** — static panes today; decide spatial motion when
  switching categories on wide screens (`OPEN`).
