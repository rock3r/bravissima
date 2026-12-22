# Motion language — Bravissima

## Design system
Material 3 Expressive (`MotionScheme.expressive()`): fast effects for frequent controls and
state feedback, default effects for larger state changes, spatial motion only when it clarifies state.

## Fallback
Where this file is silent, use `MaterialTheme.motionScheme` defaults via `AppMotion`; never hard-code tween/spring literals.

## Specs

### Hero sound-field waves and power glow
- **Intent** — Immediate state feedback: waves and halo breathe with live volume, contract in mute/standby, and never bounce on repeated taps.
- **Binding** — `AppMotion.defaultEffects` in `SoundbarHero`
- **Tag** — `OBSERVED`

### Connection and error status
- **Intent** — Calm state-change clarity: status cross-fades in place and floating error/notice cards fade in without shifting the layout.
- **Binding** — `AppMotion.fastEffects` in `BravissimaTopBar` and `BravissimaRoot`
- **Tag** — `OBSERVED`

### Volume slider track and steppers
- **Intent** — Confirm a step immediately without deflecting the thumb: track fill eases while the thumb stays direct, including centre-zero bipolar tracks.
- **Binding** — `AppMotion.fastEffects` in `FeatureSlider`
- **Tag** — `OBSERVED`

### Numeric level readouts (Torph text morphing)
- **Intent** — A step is legible immediately: digits roll/slide by place value on ±/external changes, stay direct while dragging, and snap under Remove Animations.
- **Binding** — `TextMorph` with `AppMotion.textMorphDuration` (fast tier; `odometer()` for Volume, `numbers/groups/fade` for other levels)
- **Tag** — `OBSERVED`

### Quick-toggle tiles and connected choice groups
- **Intent** — Immediate, non-bouncing confirmation: container/ink colours ease and the check glyph scales into its fixed slot without reflowing neighbours.
- **Binding** — `AppMotion.fastEffects` in `QuickToggleTile` and `ConnectedChoiceGrid`
- **Tag** — `OBSERVED`

### Top-level destination change (Navigation 3)
- **Intent** — Unordered peer destinations cross-fade calmly without spatial travel.
- **Binding** — `AppMotion.defaultEffects` / `AppMotion.fastEffects` in `NavDisplay`
- **Tag** — `OBSERVED`

### System category change
- **Intent** — In-place sibling change on wide screens: gentle fade, no slide or bounce.
- **Binding** — `AppMotion.defaultEffects` / `AppMotion.fastEffects` in `SystemScreen`
- **Tag** — `OBSERVED`

### Quick Controls sheet
- **Intent** — Everyday sheet follows swipe and scrim gestures; Close/Escape hide before the activity finishes.
- **Binding** — M3 `ModalBottomSheet` + `sheetState.hide()` in `QuickControlsSheet`
- **Tag** — `OBSERVED`

### Onboarding hero entrance
- **Intent** — Rare first-run moment gets one expressive settle onto a legible resting hero.
- **Binding** — `AppMotion.defaultEffects` + `AppMotion.defaultSpatial` in `OnboardingScreen`
- **Tag** — `OBSERVED`

### Connecting / reconnecting surfaces
- **Intent** — Make waiting feel intentional: branded hero, wavy Material 3 progress and
  static tonal skeleton rows keep layout stable; cached controls stay visible on warm
  reconnect with a slim progress line.
- **Binding** — Material `LinearWavyProgressIndicator` in `ConnectingHeroCard` /
  `ConnectingProgressLine`; static `ConnectingSkeletonCard`; no decorative loops.
- **Tag** — `OBSERVED`

### Switches and Material controls
- **Intent** — Frequent controls use Material 3 expressive component defaults; optimistic writes confirm in place and roll back on refusal.
- **Binding** — Material 3 component motion via `MotionScheme.expressive()`
- **Tag** — `OBSERVED`

## Exceptions
- `SoundbarHero` — waves and glow snap to the resting level when `MotionDurationScale` is zero.
- `SoundFieldOrb` — deliberately static artwork; no loop, safe under Remove Animations.
- `FeatureSlider` — dragging uses the direct thumb fraction; only non-drag track fill eases.

## Frequency map
- **Never animate** — decorative loops, chart/list data rows.
- **Standard** — status cross-fade, text-digit morph, tile/choice colour and check, track fill, sheet, category fade.
- **Delight allowed** — onboarding hero entrance; hero wave response to volume.

## Gestures and haptics
Sheet drag uses Material 3 defaults; slider drag is direct, with track easing only after a step; steppers commit optimistically; no custom haptics in v1.

## Reduced motion
Every animated surface has a legible resting state; system animation scale zero snaps Compose transitions, Canvas art and Torph text; no in-app toggle.

## Not in this codebase
- Animated wave visualizers or decorative loops on frequent controls.
- Raw `tween(...)` / `spring(...)` literals at call sites.
