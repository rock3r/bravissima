# UX & design brief (android-ux-skills)

The app is built with the user's `rock3r/android-ux-skills` workflow. This brief records
the design contract before any app code; concrete color/type/shape tokens come from
Android UX Studio (`DESIGN.md`), and motion bindings land in `MOTION.md`.

## Workflow (per the skills)

1. **`design-android-ui`** — write and validate `PRODUCT.md` (interview; done from the
   user's confirmed requirements), then open **Android UX Studio** for the **Material 3
   Expressive** path: Foundation → Color → Typography → Shape & Preview → Review & Apply.
   Studio writes `DESIGN.md` + theme files. Product facts stay in `PRODUCT.md`; visual
   choices happen in the Studio, not in chat.
2. **Build adaptive from day one** (`improve-android-adaptive`):
   - Manifest: unlocked orientation, resizeable, no `<supports-screens>` opt-outs.
   - Navigation 3 + `NavigationSuiteScaffold` (bottom bar `<600 dp`, rail `≥600 dp`).
   - `ListDetailSceneStrategy` / `SupportingPaneSceneStrategy` scene strategies.
   - `GridCells.Adaptive`, `rememberSaveable`/ViewModel state continuity, edge-to-edge +
     insets, `ModalBottomSheet`/M3 dialogs, predictive back.
   - Run `android-ux adaptive detect --tier 3`, `adaptive status`, and device
     `adaptive capture`/`adaptive test` at the reference window sizes; never claim a tier
     passed from static checks alone.
3. **Motion** (`animate-compose` + `improve-android-motion`):
   - `MOTION.md` stores design intent + code bindings with `DECIDED` / `OBSERVED` / `OPEN`
     provenance. Only the user marks entries `DECIDED`.
   - Resolve every spec from `MaterialTheme.motionScheme` tokens or `AppMotion` tokens — no
     raw `tween(300)`/`spring(...)` literals at call sites.
   - Usage-frequency ceiling: 100+/day → state layer only; tens/day → fast tier; occasional
     → default; rare/first-run → expressive/celebratory allowed.
   - One element expanding to detail → container transform; parent→child → forward/back;
     ordered peers → lateral; unordered top destinations → cross-fade; in-place appearance
     → enter/exit (spatial + effects in, effects only out).
   - `Animatable` + release velocity for gesture-driven controls (volume slider, sheet
     drags). Frame-rate values read in lambda modifiers (`offset {}`, `graphicsLayer {}`).
   - Reduced motion: all states legible at rest when animations are off; Lottie lands on a
     legible resting frame or reduced-motion marker; >5 s self-running loops stop or expose
     a pause control.
   - After edits run the bundled `android-ux detect <files>` when required; review with
     `review-android-motion` (isolated assessment + rule pass).
4. **Illustrations** — original artwork only (no Sony assets). Compose Canvas/vector
   drawables and our own Lottie files. Treat as Lottie for motion obligations: resting
   frame, reduced-motion, performance budget, no decorative loops on frequent controls.

## Product shape

- Android, Kotlin + Compose, Material 3 **Expressive**, adaptive, dynamic color.
- Single soundbar first (BRAVIA Theatre Bar 9), capability-driven UI.
- Top-level destinations: **Remote**, **Sound**, **Settings**, **Device**. Settings and
  Device use list-detail on wide windows; Remote uses a supporting pane (hero/illustration
  + controls) on wide windows.
- Visual anchor: an original abstract soundbar + sound-field "orb/waves" illustration that
  reflects power, volume, mute and sound-field state without being a literal copy of any
  Sony artwork.
- Fast surfaces: Quick Settings popup + toggles, Glance widgets — same design language,
  compact, thumb-friendly, Material You.

## Screen state inventory (every screen)

Loading / connecting / disconnected / error / standby (power off) / feature unavailable
(hidden or explained) / reduced-motion rest states / large-font / RTL-safe.

## Motion intent to be ratified in `MOTION.md`

| Moment | Intent (suggested, `OPEN` until approved) | Likely binding |
|---|---|---|
| Bottom-bar/rail destination change | Calm cross-fade between unordered peers | `MaterialTheme.motionScheme.defaultEffectsSpec` / Navigation 3 defaults |
| Open a setting category / detail | Spatial forward/back with shared axis; predictive back | Navigation 3 transitions + `AppMotion` |
| Power toggle + hero illustration | State change clarity; expressive spatial settle, not bouncy on repeated taps | `AppMotion.toggle` (fast spatial) |
| Volume drag | Direct manipulation; no decorative lag; velocity handoff on release | `Animatable` + `animateTo(..., initialVelocity)`; effects for fill |
| Mute / night / sound-field chip toggles | Immediate feedback; frequent → fast/effects tier | `AppMotion.chipToggle` |
| Quick Settings popup activity | Fast in/out (spatial + fade enter, effects exit) | `AppMotion.popupEnter/Exit` |
| Connection/standby/error illustration | Rare-first, explain state; Lottie with resting frame + pause if long | `AppMotion.illustration` |
| Onboarding illustrations | Rare celebration allowed; skip/reduced-motion safe | own Lottie + `rememberReducedMotion` |

Final specs, spring tokens and durations are chosen with the skills' rules and the Studio
result; nothing in this table is `DECIDED` until the user confirms.

## Adaptive layout contract

- `< 600 dp`: bottom `NavigationBar`; single pane; Remote vertically scrollable with a
  pinned transport bar + volume rail/thumb zone.
- `600–839 dp`: `NavigationRail`; two-pane list-detail for Settings/Device; Remote
  supporting pane.
- `≥ 840 dp`: expanded rail; list-detail with supporting hero; max content width ~840 dp,
  `GridCells.Adaptive(320.dp)` for settings cards.
- Landscape/foldable: no orientation lock; fold-separating layouts; `rememberSaveable` for
  scroll/selection/unsaved text; no clipping at reference sizes.

## Accessibility checklist

- `>= 48 dp` targets and spacing; TalkBack labels/state descriptions; live regions on
  connection/power; font scale up to 200% without truncation of critical controls;
  contrast from Studio tokens; never color-only state; haptics optional and off by default
  for destructive-ish actions; reduced-motion honored; keyboard/D-pad focus order; no
  hover-only affordances.

## Non-visual constraints

- No Sony assets, copy, icons, fonts, sounds, calibration data or screenshots.
- Product copy in English initially (the user writes English; i18n-ready string resources).
- Privacy: no analytics; diagnostics redacted.
