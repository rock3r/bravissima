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
- **Intent** — Confirm a step immediately without deflecting the thumb: relative horizontal drags start only after touch slop beats vertical movement, track fill eases while the thumb stays direct (including centre-zero bipolar tracks), track taps do nothing, and hold-to-repeat updates live then commits the final value.
- **Binding** — `AppMotion.fastEffects` in `FeatureSlider` (track fill; focus ring is static)
- **Tag** — `OBSERVED`

### Numeric level readouts (Torph text morphing)
- **Intent** — A step is legible immediately: digits roll/slide by place value on ±/external changes, stay direct while dragging, and snap under Remove Animations.
- **Binding** — `TextMorph` with `AppMotion.textMorphDuration` (fast tier; `odometer()` for Volume, `numbers/groups/fade` for other levels)
- **Tag** — `OBSERVED`

### Connected choice groups
- **Intent** — Immediate confirmation without spatial travel: selected option becomes a fully rounded primary pill, unselected options use tonal neutral shapes, labels stay centred, and 2 dp gaps keep the group connected; no check glyph or reserved slot can reflow neighbours.
- **Binding** — `AppMotion.fastEffects` in `ConnectedChoiceGrid` / `ChoiceButton`
- **Tag** — `OBSERVED`

### Keyboard / D-pad focus ring
- **Intent** — Keyboard and D-pad focus is unmistakable without motion; a static 3 dp ring sits 2 dp outside the control shape. Touch presses never show it.
- **Binding** — `Modifier.bravissimaFocusRing` (`Interaction.kt`), no animation
- **Tag** — `OBSERVED`

### Top-level destination change, compact Settings details and disclosures (Navigation 3)
- **Intent** — Peer tabs use the fast effects fade started in the same frame as the highlight; a compact Settings detail slides ~32 dp from the end edge with the default spatial spring while the list fades out fast, and Back/predictive Back runs the exact reverse. Technical details and Advanced anchor to the top and reveal rows downward without moving already-visible rows.
- **Binding** — `AppMotion.defaultSpatial` / `defaultEffects` / `fastEffects` in `NavDisplay` (transition, pop and predictive-pop specs), `DisclosureCard`, `SettingsScreen`
- **Tag** — `OBSERVED`

### Settings category change (wide)
- **Intent** — In-place sibling change on wide screens: gentle fade, no slide or bounce, started immediately on tap. Open category name appears as the pane heading.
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

### Shared widget and tile state
- **Intent** — Widget state changes are immediate and optimistic; taps show the target before the device confirms, cold taps show Reconnecting…, failures restore the confirmed value and show Unreachable with Retry. No decorative motion.
- **Binding** — Glance `WidgetUpdater` state revision + `SurfaceActionCoordinator`; tiles use shared `QuickSurfaceProjector`
- **Tag** — `OBSERVED`
