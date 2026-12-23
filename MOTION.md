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

### Connected choice groups
- **Intent** — Immediate confirmation without spatial travel: the selected option changes to a fully rounded filled pill while labels stay centred; no check glyph or reserved slot can reflow neighbours.
- **Binding** — `AppMotion.fastEffects` in `ConnectedChoiceGrid` / `ChoiceButton`
- **Tag** — `OBSERVED`

### Keyboard / D-pad focus ring
- **Intent** — Keyboard and D-pad focus is unmistakable without motion; a static 3 dp ring sits 2 dp outside the control shape. Touch presses never show it.
- **Binding** — `Modifier.bravissimaFocusRing` (`Interaction.kt`), no animation
- **Tag** — `OBSERVED`

### Top-level destination change and compact Settings details (Navigation 3)
- **Intent** — Peer tabs cross-fade calmly; a compact Settings detail enters/leaves with a short reversible spatial slide plus fade so predictive Back previews the list; reduced motion uses a plain fade and keyboard-initiated changes do not animate.
- **Binding** — `AppMotion.defaultSpatial` / `defaultEffects` / `fastEffects` in `NavDisplay` (transition, pop and predictive-pop specs)
- **Tag** — `OBSERVED`

### Settings category change (wide) and Technical details
- **Intent** — In-place sibling change on wide screens: gentle fade, no slide or bounce, started immediately on tap. Technical details expands below its header only; press feedback is limited to the header.
- **Binding** — `AppMotion.defaultEffects` / `fastEffects` in `SettingsScreen`
- **Tag** — `OBSERVED`

### Quick Controls sheet
- **Intent** — Everyday sheet follows swipe, scrim, Back and TalkBack dismiss; no Close target sits beside Power. Escape hides before the activity finishes.
- **Binding** — M3 `ModalBottomSheet` + `sheetState.hide()` in `QuickControlsSheet`; dismiss custom accessibility action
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
- `FeatureSlider` — dragging is relative to the thumb and direct; single steps/hold repeats commit optimistically and roll digits only for single steps. Focus ring is drawn statically around the handle.
- `SettingsScreen` — compact detail slide driven by NavDisplay back progress; wide category fade starts on tap; keyboard changes use no transition; reduced motion uses a plain fade.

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
