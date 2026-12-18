# Motion language — Bravissima

## Design system
Material 3 Expressive (`MotionScheme.expressive()`): fast effects for frequent controls and
feedback, default effects for larger changes, spatial motion only where it clarifies state.

## Fallback
Where this file is silent, use `MaterialTheme.motionScheme` defaults via `AppMotion`; never
hard-code tween/spring literals at call sites.

## Specs

### Hero sound-field waves
- **Intent** — Respond immediately to volume/mute/power; flatten in standby, never bounce on repeated taps.
- **Binding** — `AppMotion.defaultEffects` in `SoundbarHero`
- **Tag** — `OBSERVED`

### Connection and error status banner
- **Intent** — Calm state-change clarity when the link connects, drops or errors; fade only, no slide at the top of the shell.
- **Binding** — `AppMotion.fastEffects` in `LinkStatusBanner`
- **Tag** — `OBSERVED`

### Stepped sliders and switches
- **Intent** — Direct manipulation and optimistic state layers for tens-of-times-daily controls; no decorative motion on tracks.
- **Binding** — Material 3 component state layers plus `AppMotion.fastEffects`
- **Tag** — `OBSERVED`

### Top-level destination change (Navigation 3)
- **Intent** — Unordered peer destinations cross-fade calmly without spatial travel.
- **Binding** — `AppMotion.defaultEffects` / `AppMotion.fastEffects` in `NavDisplay`
- **Tag** — `OBSERVED`

### Settings list-detail pane change
- **Intent** — Switching categories on wide screens is an in-place sibling change: gentle fade, no bounce.
- **Binding** — `AppMotion.defaultEffects` / `AppMotion.fastEffects` in `SettingsScreen`
- **Tag** — `OBSERVED`

### Quick Controls sheet
- **Intent** — Everyday sheet follows swipe and scrim gestures; Close/Escape hide before the activity finishes.
- **Binding** — M3 `ModalBottomSheet` + `sheetState.hide()` in `QuickControlsSheet`
- **Tag** — `OBSERVED`

### Onboarding hero entrance
- **Intent** — Rare first-run moment gets one expressive settle onto a legible resting hero.
- **Binding** — `AppMotion.defaultEffects` + `AppMotion.defaultSpatial` in `HeroPane`
- **Tag** — `OBSERVED`

## Exceptions
- `SoundbarHero` — animated waves snap to the resting level when `MotionDurationScale` is zero.
- `SoundFieldOrb` — deliberately static artwork; no loop, safe under Remove Animations.

## Frequency map
- **Never animate** — hero wave loops, high-frequency switches, checkbox/chip selection feedback.
- **Standard** — status banner, settings pane, destination cross-fade, sheet show/hide.
- **Delight allowed** — onboarding hero entrance only.

## Gestures and haptics
Sheet drag uses Material 3 defaults; volume slider commits on `onValueChangeFinished`;
no custom haptics in v1.

## Reduced motion
All animated surfaces have a legible resting state; system animation scale zero snaps
transitions and art; no in-app motion toggle.

## Not in this codebase
- Animated wave visualizers or decorative loops on frequent controls.
- Raw `tween(...)` / `spring(...)` literals at call sites.
