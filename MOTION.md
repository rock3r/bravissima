# Motion language — Bravissima

## Character
The console feels **mechanical and precise, then softly alive**. Material 3 Expressive supplies
springs and shape transitions underneath; values and direct manipulation stay instant. One
authored motion moment may land on a screen (e.g. volume rings), never a pile of identical
fades. No endless decorative loops.

## Binding tokens
Use `AppMotion` (wraps `MaterialTheme.motionScheme`): `fastSpatial`, `fastEffects`,
`defaultSpatial`, `defaultEffects`. Call sites never write raw `tween()`/`spring()` literals.
`AppMotion.textMorphDuration` (200 ms) is reserved for non-drag number readouts.

## Specs

### Console keys — shape morph
- **Intent:** a hard key visibly yields under touch or when live: 6 dp rest corners morph to
  18 dp, fill moves to live accent, label/sub stays anchored.
- **Binding:** `ConsoleKey` / `ConsoleStepKey` / `BravissimaNavItem` use
  `animateDpAsState(..., AppMotion.fastSpatial())`; press via `collectIsPressedAsState`.
- **Tag:** `OBSERVED`

### Volume fader and trims
- **Intent:** direct 1:1 control. The Remote vertical fader tracks the finger with no easing on
  the thumb; starts only after touch slop, no jump on track tap; haptic tick every 5 steps and
  firmer at limits. Sound/Quick trims keep the relative drag after slop, packetless track tap
  does nothing, and hold-to-repeat ± keys commit the final value.
- **Binding:** `SignalVolumeFader` / `FeatureSlider` (`detectVerticalDragGestures`,
  `awaitEachGesture`, `HapticFeedbackType.TextHandleMove`), optimistic repository writes; no
  bounce on readouts.
- **Tag:** `OBSERVED`

### Numerals
- **Intent:** counts are immediate and exact. Volume digits change instantly during drag and
  externally; Torph odometer is allowed only on non-drag trims (Bass/Rear/A-V) via
  `FeatureSlider` with `AppMotion.textMorphDuration`.
- **Binding:** `SignalText` mono/numeric (no morph), `TextMorph` in `FeatureSlider`.
- **Tag:** `OBSERVED`

### Listening-field artwork (onboarding / connecting only)
- **Intent:** onboarding and connecting plates carry the original horizon/arcs artwork; Remote
  has no illustration — the fader, ticks, number and mute key carry live response. Standby
  leaves one horizon ember in connecting/empty plates.
- **Binding:** `SignalFieldArt` Canvas, `animateFloatAsState(..., AppMotion.defaultEffects())`;
  no loops, no artwork behind the Remote fader.
- **Tag:** `OBSERVED`

### Hold-to-power
- **Intent:** power is deliberate. Holding fills a visible charge for 650 ms with linear
  progress, then fires a long-press haptic; releasing early cancels with no state change.
- **Binding:** `HoldPowerKey` using `withFrameNanos` progress + `detectTapGestures(onPress)`.
- **Tag:** `OBSERVED`

### Screen and state transitions
- **Intent:** peer tabs (`LISTEN/TUNE/SYSTEM`) cross-fade only in the same frame as the
  highlight; pushing a Settings detail slides ~32 dp from the end edge with the default spatial
  spring while the list fades; Back/predictive Back reverses exactly. Disclosures anchor the top
  and reveal downward without shifting visible rows.
- **Binding:** `BravissimaRoot` `NavDisplay` transition/pop/predictive-pop specs; `DisclosureCard`
  `expandVertically/shrinkVertically`; keyboard input uses instant transitions.
- **Tag:** `OBSERVED`

### State atmosphere
- **Intent:** muted/night make small tonal palette shifts and status text cross-fades in place;
  standby keeps the normal light/dark theme and dims non-power controls while Power becomes
  the filled hot-accent WAKE key (no near-black takeover). Palette transitions cross-fade for
  night/mute/connection and never block controls.
- **Binding:** `signalColors(state)` tokens; `BravissimaRoot` status `Crossfade` with
  `AppMotion.fastEffects()`.
- **Tag:** `OBSERVED`

### Quick controls sheet
- **Intent:** everyday sheet follows drag, scrim, Back, Escape and TalkBack dismiss; opens fully
  expanded; no close button competing with Power.
- **Binding:** Material 3 `ModalBottomSheet` + `sheetState.hide()`, `QuickControlsActivity`.
- **Tag:** `OBSERVED`

### Onboarding and connecting
- **Intent:** first-run/connecting is calm, not flashy: static field artwork plus a single
  indeterminate progress line; no looping ornament.
- **Binding:** `RemoteConnecting` / onboarding `LinearProgressIndicator`; launch hero content
  no bounce.
- **Tag:** `OBSERVED`

## Reduced motion
System animator scale 0 snaps shape morphs, tactile progress, Torph, field-arc easing and all
screen transitions to their resting state; every state stays legible without motion. No in-app
motion toggle.

## Frequency map
- **Never animate:** value digits, list rows, app bar status, decorative loops, fake meters.
- **Fast spatial/effects:** key press/active shape morph, tab cross-fade, status crossfade,
  sheet open/close, quick trim numerals, palette atmosphere cross-fade.
- **Default spatial/effects:** Settings detail slide, onboarding/connecting field artwork,
  disclosure reveal.
- **Deliberate/rare:** hold-power 650 ms charge, onboarding/search connect transition.

## Not in this codebase
- Animated equalisers/looping waves, bounce on numeric values, neon glow loops, shared-element
  morphs between unrelated surfaces, raw easing/spring curves in screen code.

## Haptics
- One light tick per volume step (every 5 units) while dragging and per repeated trim step;
  firm long-press haptic on completing Hold-to-power and at fader limits where supported.
  Haptics never replace visual/accessible state feedback.
