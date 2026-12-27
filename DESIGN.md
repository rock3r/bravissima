# DESIGN.md — Bravissima

## The world: Signal Console

Bravissima is not a stock Material app. It is a **warm signal console for a living room**:
the clear, numbered confidence of broadcast/radio hardware, softened by Material 3 Expressive
behaviour and a dark-room temperament. The phone behaves like one well-made instrument:
a dominant volume readout and fader, terse silkscreen labels, hard keys that soften when live.

**Rule of roles:** the console decides how Bravissima looks; Material 3 Expressive decides how
it responds (springs, shape morph, adaptive layout, accessibility). Never let M3 defaults paint
the surface; never make the console look like a toy or a developer dashboard.

**Brand first:** the brand palette is the default. Dynamic wallpaper colour is an opt-in in
Settings → App colours & widgets and must never replace the default identity.

## Palette (Signal Aluminium)

Dark is the reference room; light is warm anodised aluminium, not an inversion.

| Role | Light | Dark |
|---|---|---|
| Background / surface | `#ECEAE3` warm aluminium | `#12110F` warm graphite |
| Surface low / high | `#E4E1D8` / `#D5D0C4` | `#1C1A16` / `#2D2923` |
| Ink / muted ink | `#171510` / `#4A453D` | `#F4EEE2` / `#BDB4A5` |
| Line | `#C4BEB1` | `#3D3830` |
| Burnt signal orange (M3 primary/actions/focus) | `#B93F10` on `#FFF7EE` | `#F2A64B` on `#211407` |
| Live key accent | `#E35514` on `#1A110B` | `#F2A64B` on `#1F1407` |
| Power / signal hot | `#B93F10` | `#E35514` |
| Tertiary (rare) | `#386B61` | `#80BCAA` |
| Error | `#A8241B` | `#F2B8B5` |

- **Accent pairs:** light night fill `#9A4710` uses cream ink; standard signal fill `#E35514`
  uses dark ink; dark amber uses dark ink. Small status labels use normal ink/sub ink with the
  square marker carrying the accent. No faded captions on filled keys.
- **Accent means live or action.** Signal orange/amber appears on the active level, selected
  key, primary action and power — never as decoration or headings. Target < 10% of a screen.
- **Atmosphere carries state without hijacking the theme.** Standby keeps the normal light or
  dark theme (no near-black takeover): non-power controls dim/disable, the saved level stays
  visible, inputs remain available (last-used outlined in accent) and Power becomes a filled
  hot-accent WAKE key with contrasting ink. Muted desaturates the live accent to warm grey
  while keeping shape/label state. Night mode warms and lowers the room slightly (light:
  stone `#E5E0D5`; dark: `#0E0E0C`) and shifts the accent to brass/ochre.
- **Red is for errors only.** No purple/blue gradients, glass blur for decoration, neon glow,
  floating blobs, giant rounded cards, or fake EQ bars. Any meter/art must reflect real state.

## Typography

- **Voice:** Schibsted Grotesk (Google Fonts, OFL) for language — sentence case, medium/regular
  body at 15–16 sp, bold titles. Quiet, never all-caps prose.
- **Instrument:** system monospace (`MonoFontFamily`) for numerals, short silkscreen labels
  (11–12 sp, bold, tracked), unit marks and keys. No bundled third-party mono font.
- **Scale contrast is intentional:** volume readout is 96 sp on phone (136–208 sp on wide),
  capped to 52–64 sp at 200% font scale; body is 15–16 sp; labels are 11–12 sp minimum.
- **Silkscreen rule:** uppercase tracked mono is only for 1–2 word labels/key legends. Never
  set sentences, helpers or errors in mono caps. No functional text below 11 sp.
- Tabular figures (`fontFeatureSettings = "tnum"`) on live values. Numerals change instantly
  and never bounce.

## Shape, surfaces and components

- **One closed kit** in `ui/components/SignalKit.kt`: `SignalText`, `ConsolePanel` (flat 5 dp
  hairline plate), `ConsoleKey`, `HoldPowerKey`, `SignalVolumeFader`, `ConsoleStepKey`,
  `SignalSectionLabel`, `ConsoleArrow`, `SignalFieldArt`. Settings/Sound use the same kit
  through the restyled design-kit primitives.
- **Keys:** flat 6 dp corners at rest; **active or pressed morph to 18 dp** and fill with the
  live accent. State is carried by shape, weight, inverse fill and an ON/OFF/SELECTED legend,
  never colour alone. Minimum target 52 × 48 dp.
- **Surfaces:** flat hairline panels (`1 dp` line) or bare background sections; no shadowed
  tonal layers, pastel cards, pill buttons, FABs or cookie shapes. `MaterialShape`/cookie
  sugar is banned.
- **Switches:** custom console rocker in `DesignKit.kt` (square rest, rounded live, centre
  notch), not `androidx.compose.material3.Switch`.
- **M3 Expressive components** (dialogs, text fields, sheets, dialogs, progress) may be used
  for platform behaviour and a11y, but carry `AppShapes` (3/5/7/9/12 dp) and brand colours;
  default pastel/pill styling is not allowed on a primary surface.
- **Power safety:** `HoldPowerKey` requires a ~650 ms hold with a visible charge fill and
  long-press haptic; TalkBack activation maps to the semantic action. Never a bare one-tap
  power control near volume.
- **Volume:** vertical fader on Remote is the signature control: direct 1:1 relative drag
  after touch slop, no track-tap jump, per-step haptic ticks, 48 dp −1/+1 keys, and
  accessibility `setProgress` + custom actions. Precision before decoration. On Sound/Quick,
  trims use the tick-bar with 48–56 dp square ± keys. Torph digit morph is reserved for
  non-drag numeric readouts.
- **Copy:** labels and controls use the product's words; delete explanatory prose from main
  controls. No protocol names, ports or implementation notes outside diagnostics/advanced.
  Helpers are limited to a short consequence line where a setting is ambiguous.

## Illustration, icons and surfaces

- **Original linework only.** `SignalFieldArt`: horizon rule, concentric arcs and a low warm
  sun/half-orb for onboarding/connecting and empty states only. Remote carries no illustration:
  the number, fader and mute key are the hero. Tick scales always mirror real values. No Sony
  artwork/fonts/icons; no stickers in cards.
- **Icons:** authored simple geometry — console chevrons, power ring, level ticks, soundbar
  glyph. No emoji, no stock Material icons as primary affordance where a console glyph fits.
- **Navigation:** bottom console bank (`LISTEN 01 / TUNE 02 / SYSTEM 03`) in mobile with
  selected ink key; left console rail on ≥600 dp. Not a Material NavigationBar/Rail with
  floating pill indicators. Labels are terse, state is also announced via semantics.
- **Adaptive layout:** phone (<600 dp) stacks with scroll; wide (≥600 dp) uses a left rail and
  true two-pane/pane compositions (Remote centres an instrument stage with a bottom control
  deck; Settings is list-detail; Sound is two columns). Never stretch phone cards across a
  tablet or tile identical cards.
- **Insets/edge-to-edge:** status-bar inset handled once by the shell/screen header; content
  scrolls behind the bottom bank with `LocalBottomContentInset` (68 dp, 88 dp at ≥150% font).
  Predictive back, fold/resize continuity and saved scroll remain intact.

## Accessibility & interaction floor

- 48 dp targets everywhere; 200% text reflows and scrolls, never clips controls; key legends
  may grow to two lines. WCAG AA (4.5:1 body, 3:1 large/UI) verified by `ThemeContrastTest`
  and surface-state tests. Focus ring: 3 dp primary ring 2 dp outside control; keyboard/D-pad
  operable with visible focus. State announced by wording and shapes, not colour alone.
- Reduced motion: animator scale zero snaps shape/animation and leaves legible states.

## Forbidden

- Stock Material 3 look: `ElevatedCard`/`Card`/pill buttons/FAB/tonal pastel stacks, Material
  `Switch`, floating pill navigation indicators, cookie shapes, default dynamic-colour
  wallpaper as the brand, wavy progress decoration.
- Returning to the old Apricot Glaze palette or calling the brand "Apricot Glaze".
- Raw `Color(0x…)` literals in screens outside `ui/theme/` and `SignalKit` state-atmosphere
  palette; raw tween/spring literals at call sites (use `AppMotion`/`MaterialTheme.motionScheme`).
- Decorative loops, fake equaliser bars/meters not tied to real state, tiny grey microcopy
  (<11 sp), explanatory interface prose on primary controls.

## Signed-in-only controls

gRPC-backed controls (Additional sound, Speakers, diagnostics details, Now playing
transport) are never hidden silently when signed out: they stay in place, grayed out
and read-only, with a bold accent-ink **Requires login** label. Accent-ink in the light
theme is deep signal orange `#9F340D` and in dark `#F2A64B`, maintaining at least 4.5:1
contrast on panels.

## Interactive 3D system

The Remote tab renders the connected hardware above the volume readout with Filament:
the HT-A9000 soundbar alone, plus the SA-SW5 subwoofer and SA-RS5 rear speakers when the
signed-in gRPC `speaker_connection_setting.connection_status.*` values report them linked.
The scene uses real metres, a three-quarter orbit camera (drag to rotate, double-tap or
accessibility "Reset view"), neutral studio lighting and the same graphite/cream palette as
the console. It is one accessibility image node describing the rendered system; the model
assets and their generation notes live in `docs/3d-models.md`.

## Wireless speakers

Settings › Wireless speakers lists the soundbar, subwoofer(s), rear left and rear right with
connection status, model and firmware (signed-in gRPC only; grayed "Requires login" rows when
signed out). Linking uses `start_manuallink_enum` (`add_all` / `replace_sw` / `replace_rear`)
behind a destructive-action confirmation, then `complete_manuallink` / `cancel_manuallink`
while `manuallink_state` is active; the wireless frequency band stays editable there.

## Onboarding

Onboarding is a short film in the console language, not a stack of stock Material forms:
no wordmark row; one fixed full-screen Filament stage behind the page performs a close-up
pan across the HT-A9000, pauses at the right-end command LED, blinks it and fires a
full-screen burst, then an animated camera projection settles the scene into a persistent
bottom slot while the permission page fades in. Later steps keep the stage at the bottom
and blink the RGB command LED green when a step completes; a tiny white power LED sits
roughly 2 cm to its right. The RGB command LED is prepared for white normal commands, green
paired, red errors and blue Bluetooth pairing. First connects probe External Control read-only, so the consent dialog only appears when
enabling it would actually change the bar; if it is already on, onboarding goes straight to
Remote. The final handoff to Remote is a lightweight Canvas silhouette travelling from the onboarding slot to the live Remote scene (never a
second opaque Filament surface). Discovery is just the title, a split **Search again | gear**
control, a looping scan rule/status and the live result list; the gear opens a console bottom
sheet with direct IPv4 and subnet-range modes (numeric segmented IPv4 fields and a `/22`–`/30`
range picker, `/24` default). The searching magnifier is drawn over the live 3D soundbar
instead of a separate soundbar illustration, and the RGB command LED sits off at rest beside
the dim white power LED.
