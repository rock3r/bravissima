# DESIGN.md — Bravissima

- **Foundation** — Material 3 Expressive (`MaterialExpressiveTheme`, `MotionScheme.expressive()`)
- **Color Direction** — Apricot Glaze (Hue 44°, Chroma 64%, Scheme: expressive, Dark: neutral)
- **Dynamic Color** — `Allowed on Android 12+ with custom brand fallback`
- **Light Tokens** — Primary `#9F3D00`, PrimaryContainer `#FFCFBB`, Secondary `#7A5A48`, SecondaryContainer `#F3DDD2`, OnSecondaryContainer `#3A1F14`, Tertiary `#006457`, Surface `#FFF7F4`
- **Dark Tokens** — Primary `#FF9E74`, PrimaryContainer `#5C1F00`, Secondary `#D8B8A4`, SecondaryContainer `#3A2B24`, OnSecondaryContainer `#F3DDD2`, Tertiary `#00DCC1`, Surface `#110E0C`
- **Headline & Display Font** — `Schibsted Grotesk` (Google Fonts via `GoogleFont.Provider`)
- **Supporting Body & UI Font** — `Schibsted Grotesk` (single-family system matching headline)
- **Accent Silhouette** — `MaterialShapes.Cookie12Sided` (1–2 hero badges & status callouts; standard cards use rounded tonal containers)
- **Adaptive Posture** — Compact phone (`< 600dp`) + unfolded/tablet two-pane rail & Navigation 3 scenes (`>= 600dp`)
- **Tabular Figures** — Enabled (`fontFeatureSettings = "tnum"`) on all live counters, metrics, and currency values

## Visual Direction & Domain Exemplars
- **Archetype** — Material 3 Expressive Tactile Craft
- **Brief Summary** — Replace Sony | BRAVIA Connect for discovering, configuring and controlling the soundbar with a native, accountless app: power, volume, inputs, sound settings…

## Color & Atmospheric Polarity
- **Polarity** — Dual Light & Dark (Neutral charcoal dark (`#161616` surface))
- **Primary Seed** — `#B64700`
- **State colour rule** — `primary` means on/selected in switches, every choice group and slider fills; `secondaryContainer` is reserved for quiet actions and the navigation indicator; unselected choices use `surfaceContainerHighest` without borders; cards use `surfaceContainerLow`.
- **Light Scheme** — `primary=#9F3D00`, `primaryContainer=#FFCFBB`, `secondary=#7A5A48`, `secondaryContainer=#F3DDD2`, `tertiary=#006457`, `surface=#FFF7F4`, `surfaceContainer=#F6E6DF`, `onSurface=#17100C`
- **Dark Scheme** — `primary=#FF9E74`, `primaryContainer=#5C1F00`, `secondary=#D8B8A4`, `secondaryContainer=#3A2B24`, `tertiary=#00DCC1`, `surface=#110E0C`, `surfaceContainer=#211C1A`, `onSurface=#EAE7E6`

## Typography & Scannable Hierarchy
- **Display & Headline** — `Schibsted Grotesk` (`DisplayFontFamily`)
- **Body & Labels** — `Schibsted Grotesk` (`BodyFontFamily`)
- **Numeric Discipline** — `fontFeatureSettings = "tnum"` on all live metrics, timestamps, and counters

## Layout, Spatial Architecture & Focal Point
- **Adaptive Breakpoints** — `NavigationSuiteScaffold` compact bar (`< 600dp`) transitioning to navigation rail + Jetpack Navigation 3 `ListDetailSceneStrategy` / `SupportingPaneSceneStrategy` two-pane scenes (`>= 600dp`)
- **Responsive Collections & State** — `GridCells.Adaptive` for cards/grids, `rememberSaveable` across fold/resize, and unlocked `AndroidManifest.xml` orientation/resizability
- **Edge-to-Edge Discipline** — `enableEdgeToEdge()` with explicit `Scaffold` content insets; max 3 distinct data points per card

## Elevation, Shapes & Component States
- **Hero Silhouette** — `MaterialShapes.Cookie12Sided` restricted to 1–2 focal callouts per viewport
- **Surface Hierarchy** — Tonal container layering (`surface` -> `surfaceContainerLow` -> `surfaceContainer` -> `surfaceContainerHigh`) instead of heavy borders

## Motion & Interaction Signature
- **Motion Scheme** — `MotionScheme.expressive()` spatial and effects springs; `MOTION.md` governs shared-element and gesture choreography

## Android Platform Structure
- **Design System Boundary** — Custom or imported design systems override visual tokens and component surfaces only, never Android navigation, window insets, sheets/dialogs, or back behaviour
- **Adaptive Navigation** — Use `NavigationSuiteScaffold` (`NavigationBar` `< 600dp`, `NavigationRail` `>= 600dp`); never combine a drawer/hamburger with bottom tabs, and never use web top link bars, breadcrumbs, or footers
- **Navigation 3 & Multi-Pane Scenes** — Prefer Jetpack Navigation 3 (`androidx.navigation3`) with adaptive scene strategies (`ListDetailSceneStrategy`, `SupportingPaneSceneStrategy`) so list-detail and companion panes expand automatically on foldables and tablets (`>= 600dp`)
- **Adaptive Continuity** — Use `GridCells.Adaptive` for collections, preserve UI/scroll/selection state across fold and window resize via `rememberSaveable` + `ViewModel`, and never lock orientation or resizability in `AndroidManifest.xml`
- **Top App Bars & Up** — Use native `TopAppBar` headers with an Up navigation button on detail routes; never use text breadcrumbs
- **Edge-to-Edge & Insets** — Enforce `enableEdgeToEdge()` with explicit `WindowInsets` (`safeDrawing` / `navigationBars` / `ime`) padding via `Scaffold` `innerPadding`
- **Sheets & Dialogs** — Use `ModalBottomSheet` or native Material `AlertDialog`; never use centered web-style overlay modals or hover tooltips
- **System & Predictive Back** — Rely on system/predictive back instead of in-content "Back" links or web wizard footers; always gate `BackHandler(enabled = hasTransientState)` (or prefer `NavigationBackHandler` on SDK 36+) and never mount `BackHandler(enabled = true)` unconditionally
- **Targets & Scaling** — Keep interactive targets `>= 48.dp`, avoid fixed clipping heights, and scale cleanly with `sp` at `fontScale` up to `2.0`
- **Touch-First Interaction** — No hover-only or pointer-only affordances; all primary actions must be directly tappable or swipeable
- **Brownfield Fidelity** — Refined apps preserve existing Android screen hierarchy and navigation structure without introducing non-native patterns

## Anti-Patterns & Banned Defaults
- Never use stock Android Studio template colors (`Purple40`, `Purple80`, `PurpleGrey40`, `Pink40`)
- Never hardcode `Color(0xFF...)` or `Color.White` / `Color.Black` inside screen composables outside `ui/theme/`
- Never stack simultaneous `CircularProgressIndicator` spinners or ship screens without empty/error states
