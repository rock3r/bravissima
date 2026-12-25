# Bravissima — three bold directions (prototypes)

> Prototype-only, debug builds. No production screens or theme tokens were changed.
> Entry point: `dev.sebastiano.bravissima/.prototype.PrototypeActivity` (registered only in
> `app/src/debug/AndroidManifest.xml`).
>
> ```
> adb shell am start -n dev.sebastiano.bravissima/.prototype.PrototypeActivity \
>   --es direction signal|poster|orbit --es screen remote|sound
> # add --ez chrome true to reveal the debug direction/screen switch overlay
> ```

All three read live state and call the real repository actions against the fake HT-A9000
(`10.0.2.2`, fake soundbar copy outside the repo). Volume controls were exercised via adb:
vertical fader 34→42, ribbon 34→50, rotary dial 34→45; values came back in `requests.log`.

## Comparison

`comparison.png` (also individual shots in `shots/`): rows = current app, A, B, C; columns =
Remote on light, Remote on dark, Remote standby, Sound light. Phone 100% text, 1080×2424.

| | A · SIGNAL | B · LAST LIGHT | C · ORBIT |
|---|---|---|---|
| **One-sentence idea** | A late-night broadcast console: huge mono volume counter and a physical fader rule the screen, with small square keys for everything else. | A cinema poster for your living room: oversized serif numerals sit on a horizon of sound-field arcs, with one warm light ribbon for volume. | A single listening instrument: a large rotary dial is the volume control, wrapped in a calibrated scale, with station-like input marks around it. |
| **Composition** | Vertical split: left display + key matrix, right full-height fader; bottom console bank. | Full-bleed poster: huge type top-left, horizon art across middle, controls in a low thumb band. | Radial centre: circular arc scale/dial dominates; controls orbit below; top/bottom chrome is quiet. |
| **Type** | All-caps tracked labels + monospaced tabular numerals. | Serif display (italic for state/titles) against tiny tracked sans metadata. | Extra-bold grotesque numerals/titles + monospaced technical scale labels. |
| **Colour (light / dark)** | Cool industrial grey + signal orange / black graphite + amber. | Warm newsprint cream + tomato / midnight navy + amber lamp. | Porcelain + deep green + teal / deep forest + citron. |
| **Volume control** | Vertical fader with tick scale + drag (relative, slop first) + −1/+1 keys; no track tap. | Horizontal light ribbon with 10 ticks, large sun handle, drag + −1/+1 typographic keys. | 270° rotary dial: angular drag relative to start angle, detents/haptics, custom ± actions, plus −1/+1 round keys. |
| **Navigation** | Two physically boxed console keys: `LISTEN / REMOTE`, `TUNE / SOUND`. | Editorial serif italic acts: `01 Listen`, `02 Sound` with accent rule. | Centred monospaced band markers `• LISTEN 01`, `SOUND 02` with a travelling notch/rule. |
| **Motion** | Mechanical/instant: no decorative motion; fader and LEDs respond directly. | Atmospheric: 280 ms crossfade between acts; sound-field arcs and sun radius ease with real volume; standby drains to a single ember. | Spring-led dial knob/arc follow real volume; direct angular drag, haptic detents; fast colour/state transitions. |
| **State atmosphere** | Standby drops to near-black graphite even in light mode; muted/standby dim the display and kill the active fader colour; night shifts accent amber/ochre. | Standby becomes a black poster with one ember and huge serif *Standby*; muted dims arcs and numerals; night changes warm/cool lamp palette. | Standby collapses the dial to a dark ring with *Standby / SAVED*; muted desaturates ticks/number; night shifts porcelain to warm stone and forest to brass/citron. |
| **Gives up** | Familiarity and density; no card-based grouping; fader needs a long reach if not using the new ± keys. | Compactness: display type consumes vertical space; settings must be quieter and scrolled; 200% text will need a compact serif scale. | Predictability: rotary drag is less obvious/less linear than a slider; dial leaves less room for settings rows. |
| **What could go wrong** | Reads as a hardware/audio-tool rather than a calm living-room app; boxed keys can drift toward web buttons; left column can feel empty. | Poster drama can overpower usability; tiny metadata hurts low vision; serif settings list can become decoration; light/dark contrast fails if accent is too pale. | Users may not realise the ring is draggable; angular drag is awkward one-handed; ticks can look like decoration if they stop matching real state; Sound screen can become a standard list with fancy toggles. |

## Honest critique after first capture, and the single improvement pass

### A · SIGNAL
- **First pass:** strong console identity and unmistakable fader, but the left column stranded a
  large empty hole below the keys, and there were no fine-step controls beside the fader.
- **Still stock:** the 2×2 input grid and Sound rows are structurally conventional button/list
  layouts; the bottom console bank could look like chunky bottom tabs to a sceptic.
- **Decoration vs function:** tick scale and LED status all reflect real state; no decorative
  chrome. `FADER ±1` caption is working copy rather than decoration.
- **Day-30 annoyance:** a 700dp vertical fader is precise but slow for one-tap nudges; Sound
  rows repeat the same boxed ON/OFF key.
- **Improved once:** pushed input/mute/night down into the thumb zone, widened the fader
  column, added 48dp −1/+1 keys under the fader, changed caption to `FADER ±1`. The gap now
  separates display from controls instead of dangling below them.

### B · LAST LIGHT
- **First pass:** strongest emotional/at-a-glance identity, but the bottom navigation was
  accidentally pushed out of frame by the Crossfade weight bug, and the sound-field artwork
  ran at full strength behind settings text.
- **Still stock:** inputs are underlined text tabs, and Sound is still a vertical list of
  label + toggle/stepper; only the typographic treatment and custom serif state words carry it.
- **Decoration vs function:** horizon and arcs are state-driven (volume changes the sun radius
  and arc spread; muted/standby drain them), but on Sound the artwork is borderline atmosphere
  rather than information.
- **Day-30 annoyance:** huge display title eats space; micro-labels (8–10sp) are too small in
  bright light; text-only toggles rely on careful weight/underline cues at 200% text.
- **Improved once:** fixed the weighted Crossfade so `Listen / Sound` navigation sits correctly
  below the thumb band; muted the artwork to 38% on Sound so settings stay readable. Still the
  most recognisable and the most tied to “film night in a dark room”.

### C · ORBIT
- **First pass:** the dial gave the strongest single-control signature and the best light/dark
  pairing, but muted mode left the outer ticks bright while the arc/number dimmed, the dial
  knob was small, and discoverability depended on unlabelled gesture.
- **Still stock:** Sound is still a row list; the input row and bottom band markers resemble
  tabs; round ± buttons are close to stock icon buttons.
- **Decoration vs function:** ticks, mini calibration rulers and arc all read real volume/level;
  no fake equaliser bars.
- **Day-30 annoyance:** rotating around a large circle is less comfortable than a straight
  drag first thing in the morning; the screen offers less room for secondary settings; people
  who don't notice the ring will hunt for a slider.
- **Improved once:** unified muted tick colour with the arc, enlarged the dial knob, and
  replaced the cryptic `PRECISION / 1` caption with `TURN DIAL · ±1` (plus the existing
  accessibility custom actions and ±1 keys).

## Recommendation

**Choose B · LAST LIGHT** as the foundation. It has the clearest one-sentence idea tied to the
product's real context (film night, dark living room, sound as atmosphere), the strongest
contrast of scale, and it is immediately nameable from a cropped screenshot. It also has the
most room to absorb A's operational honesty (numeric precision, fader/step keys) and C's
instrument cohesion (a dial/ribbon that owns sound settings) without diluting the poster.

**A · SIGNAL** is the safest for precision/console credibility; **C · ORBIT** is the most
distinctive instrument and the best candidate if the priority is a single memorable control.
The final choice can mix: e.g. B's poster/type/horizon with A's vertical fader or C's dial as
the volume gesture.
