# UI critique

**Refine** for dev.sebastiano.bravissima on an Android emulator (Android with Material 3 Expressive).

Bravissima should feel like one trustworthy piece of audio hardware that works by thumb in the dark. The console identity is right: aluminium and graphite surfaces, square keys that round when active, a big number and a real fader. Keep all of it. The trouble is that the instrument lies (the fader jumps, the number lags), lacks a key (mute), and is covered in captions that say nothing. So: make the volume deck exact, give mute the empty space beside − and +, and delete every word, number and ornament that carries no state. That deletion also pays for large text, because one-line keys and a one-line navigation bar leave room to grow. Then lock a small set of shared rules: one key, one switch, one header, one ink rule on accent fills, one focus ring, and one name per destination. Wider windows regroup the same parts into panes instead of stretching them. Standby stays near-black, but whatever still works must look as if it works. Do not return to stock Material forms and do not answer confusion with more text.

## Must fix

### e258ad-01 Volume fader starts each new drag from an old level, and the big number lags until release

- **Change:** Begin every drag at the level shown at that moment, whatever last changed it: a drag, a step, mute, the TV remote or a reconnect. The thumb must not move until the finger does. Drive the thumb, fill, ticks and large number from one live drag value, with no digit animation while dragging. Keep the existing rule that a tap on the track does nothing. If the soundbar reports a new level mid-drag, the finger wins until release. Use the same behaviour wherever the volume fader or bar appears.
- **Done when:** On Remote, drag up about 60 dp, release, then drag down about 30 dp. The second drag starts with no jump and ends lower than it began. Repeat after a + step, after an input change and after leaving and returning to the tab. In a recording of a slow drag, the large number changes in step with the thumb and equals the final value before release. An automated test covers two consecutive drags in both directions.
- **Cause:** The drag appears to use a volume captured when the screen was first shown, not the current one. I dragged from 30 to 47; the next downward drag snapped the thumb to about 30 before moving and ended at 23. Other reviewers saw a downward drag raise the volume. The large number follows the committed value rather than the drag value, so it stays wrong for the whole gesture and hides the jump.
- **Basis:** blocker, confirmed, raised by interaction, platform, newcomer. [director-02](evidence/director-02.png), [director-03](evidence/director-03.png), [interaction-14](evidence/interaction-14.png), [interaction-20](evidence/interaction-20.png), [platform-66](evidence/platform-66.png)
- **Guideline:** [motion.interruptible](https://github.com/emilkowalski/skills/blob/main/skills/review-animations/STANDARDS.md)

![director-02](evidence/director-02.png)

### e258ad-02 Remote has no mute key, although mute is an everyday task and space sits empty beside − and +

- **Change:** Add one MUTE key on the same row as − and +, filling the free width to their left and matching their height and shape. One tap mutes; another restores the exact level. While muted, the key takes the active fill and rounded shape, the status line reads MUTED · TV, and the number and fader stay at the saved level but dim. Pressing + or dragging up unmutes. Pressing − or dragging down lowers the saved level and stays silent. If the soundbar reports a different mute state, show that. Disable the key in standby. Keep mute off the Sound tab so it has one home.
- **Done when:** At level 22 with TV active, one tap on MUTE shows MUTED · TV, a filled rounded key and a dimmed 22. A second tap returns to ON · TV at 22. The key is visible without scrolling on a phone at 100% text, is at least 48 dp high, sits beside − and + at every width, and exposes a name and an on/off state to accessibility services.
- **Cause:** The redesign dropped mute from the main deck, although PRODUCT.md lists it for Remote. Tapping the number does nothing. Dragging to 0 is slow, loses the previous level and shows no muted state.
- **Basis:** major, confirmed, raised by visual, interaction, newcomer, regular, accessibility, platform. [director-01](evidence/director-01.png), [director-05](evidence/director-05.png), [director-11](evidence/director-11.png), [director-18](evidence/director-18.png), [regular-11](evidence/regular-11.png)
- **Guideline:** [craft.hierarchy](https://developer.apple.com/design/human-interface-guidelines/layout)

![director-01](evidence/director-01.png)

### e258ad-03 At 200% text, shortcuts are trapped behind navigation and labels are cut across the app

- **Change:** Pad every scrolling page by the measured height of the navigation bar plus normal spacing. Give keys, rail items and rows a minimum height, never a fixed one. Let the rail widen with its labels. When a label does not fit its column, reduce the number of columns; let descriptions, model names and disclosure titles wrap. The large number never drops below its 100% size. Scrolled content passes under an opaque or scrimmed status area, not a hard cut line. Removing filler captions and tab numbers (separate issues) supplies much of the space.
- **Done when:** At 200% text on compact, medium and expanded widths, scroll Remote to the end: Night, Sound field and Voice are fully above the navigation with label and ON/OFF readable. The rail shows full names. AUTO, Technical details and Bravia Theatre Bar 9 (HT-A9000) appear in full. The large number is at least as tall as at 100%. At 130% text no shortcut label is cut.
- **Cause:** Sizes are fixed where they should follow text. Remote reserves too little room for a navigation bar that grows to 109 dp. Shortcut keys stay 54 dp high and the rail stays 116 dp wide. Several labels are limited to one line and cut without an ellipsis. The large number shrinks from about 113 dp to 68 dp high.
- **Basis:** blocker, confirmed, raised by visual, interaction, newcomer, regular, accessibility, platform. [director-14](evidence/director-14.png), [director-15](evidence/director-15.png), [director-16](evidence/director-16.png), [director-17](evidence/director-17.png), [accessibility-14](evidence/accessibility-14.png), [accessibility-15](evidence/accessibility-15.png), [accessibility-19](evidence/accessibility-19.png), [accessibility-30](evidence/accessibility-30.png)
- **Guideline:** [access.scaling](https://www.w3.org/TR/WCAG22/#resize-text)

![director-14](evidence/director-14.png)

### e258ad-04 Every key carries a filler caption: INPUT, CHOICE or SELECTED

- **Change:** Make the key one centred line by default. Allow a second line only when it carries state that changes: ON or OFF on sound shortcuts. Remove INPUT, CHOICE, SELECTED and the repeated value beside each group heading. Show selection by fill plus the rounded shape, and expose it as a selected state to accessibility services. On the volume deck remove MASTER VOLUME, 0—100 and FADER with their rules. Give one-shot actions a separate key style: neutral, outlined and square, never the active fill. Drop the captions under Add widget and Add Quick Settings tile.
- **Done when:** No screen shows INPUT as a key caption, or CHOICE or SELECTED anywhere. The current input is named only by its key and the status line. In a greyscale screenshot, the selected input and Voice zoom level can still be identified by shape and fill. Add widget cannot be mistaken for a selected option.
- **Cause:** The shared key component always asks for a second line, so screens fill it with words that repeat the heading or the fill. CHOICE reads like placeholder text. Section headers then repeat the selected value again. The same component also draws one-shot actions, so Add widget looks like a setting that is switched on.
- **Basis:** major, confirmed, raised by visual, interaction, newcomer, regular. [director-01](evidence/director-01.png), [director-11](evidence/director-11.png), [director-12](evidence/director-12.png), [accessibility-14](evidence/accessibility-14.png), [visual-27](evidence/visual-27.png), [visual-29](evidence/visual-29.png)
- **Guideline:** [slop.explaining](https://developer.apple.com/design/human-interface-guidelines/writing)

![director-01](evidence/director-01.png)

### e258ad-05 Labels on accent keys and small orange text lack contrast, worst with Night mode in light

- **Change:** Pair each accent fill with its own ink: full-strength dark ink on signal orange and on dark-theme amber, near-white ink on Night's burnt amber in light. Do not fade captions on filled keys. Use the accent for fills, ticks and the square status marker, not for small text in light: set ON · TV, OPEN and CLOSE in normal ink and let the marker carry the colour. Define these pairs once in the theme so any palette, including wallpaper colours, must meet them.
- **Done when:** Measure the label and caption on an active key in light, light with Night, dark, and dark with Night: each is at least 4.5:1. The status line and disclosure labels also reach 4.5:1 on their backgrounds. No screen applies its own opacity to text on an accent fill.
- **Cause:** One dark ink is used on every accent fill, with captions faded further. By estimate from the captures, dark ink on signal orange is near 5:1, but on Night's burnt amber it falls to about 3.6:1 and captions go lower. One reviewer asked for light ink on both fills. I reject that for signal orange, where white is only about 3.8:1. Small orange text such as ON · TV and OPEN also falls below 4.5:1 on aluminium.
- **Basis:** major, confirmed, raised by visual, accessibility. [director-24](evidence/director-24.png), [director-25](evidence/director-25.png), [director-01](evidence/director-01.png), [director-30](evidence/director-30.png), [visual-29](evidence/visual-29.png)
- **Guideline:** [access.contrast](https://www.w3.org/TR/WCAG22/#contrast-minimum)

![director-24](evidence/director-24.png)

### e258ad-06 Keyboard focus is invisible on the volume fader and barely visible on other controls

- **Change:** Apply the ring already specified in MOTION.md, static, 3 dp thick and 2 dp outside the shape, to every focusable control: the fader, power, mute, steppers, keys, switches, sliders, rail and bar items, Settings rows and Back. The ring follows the control's current shape and uses a colour with at least 3:1 contrast against both the page and panel surfaces in every theme, including standby. Parents must not clip it. Touch never shows it. Focus order runs navigation, power, volume, mute, steppers, inputs, shortcuts.
- **Done when:** With a keyboard, Tab through Remote, Sound and Settings in light, dark and standby. Every stop, including the first, shows a complete ring that can be found in a still screenshot. With the fader focused, Up and Down change the level while the ring stays visible. Tapping the same controls shows no ring.
- **Cause:** The custom controls do not draw the documented focus ring. With the fader reported as focused, the screen looks identical to the unfocused one. The rail and − only turn a slightly darker grey, and the first Tab shows nothing at all.
- **Basis:** major, confirmed, raised by accessibility, platform. [director-19](evidence/director-19.png), [director-20](evidence/director-20.png), [director-22](evidence/director-22.png), [director-23](evidence/director-23.png), [accessibility-26](evidence/accessibility-26.png)
- **Guideline:** [access.keyboard](https://www.w3.org/TR/WCAG22/#focus-visible)

![director-19](evidence/director-19.png)

### e258ad-07 Standby hides the status icons in light appearance, and the palette snaps between near-black and cream

- **Change:** Choose light or dark system icons from the background actually drawn at the top of the screen, and apply the same rule to the navigation area. Cross-fade the whole palette on wake, standby and Night mode with the existing default effects spec, about 250–300 ms, and switch the icons near the midpoint. Controls respond as soon as the state changes and do not wait for the fade. Nothing moves or scales. Keep the short fade with reduced motion; with system animations off, snap.
- **Done when:** With the phone in light appearance and the soundbar in standby, the clock, signal and Wi-Fi icons are clearly readable. They are also readable when the bar is on, in Night mode and in dark appearance. A recording of wake and of power-off shows several intermediate palette frames and ends within 300 ms of the state change. An input can be tapped during the fade.
- **Cause:** Standby swaps in a near-black palette, but the system icons still follow the phone's light or dark setting, so the clock, signal and Wi-Fi turn black on black. The palette itself changes in one frame, so waking flashes a bright screen in a dark room.
- **Basis:** major, confirmed, raised by visual, newcomer, platform, interaction. [director-06](evidence/director-06.png), [director-07](evidence/director-07.png), [interaction-04](evidence/interaction-04.png), [interaction-67](evidence/interaction-67.png)
- **Guideline:** [android.insets](https://developer.android.com/design/ui/mobile/guides/foundations/system-bars)

![director-06](evidence/director-06.png)

## Should fix

### e258ad-08 Holding − or + changes the volume by only one step

- **Change:** Step once on press. After about 400 ms, repeat at a steady rate until release: roughly 8 steps per second down and 5 up, because overshooting upward is the louder mistake. The number and thumb update on every step. Stop at once on release, when the finger leaves the key, or at 0 or 100. Apply the same behaviour to the Sound steppers, using one rate for both directions there. A quick tap remains exactly one step.
- **Done when:** From 40, holding − for two seconds lowers the level by at least 10, with the number and thumb moving throughout. The level stops changing on release. Holding + for the same time moves it less. A quick tap changes it by exactly 1.
- **Cause:** The steppers act on release and never repeat, although MOTION.md specifies hold-to-repeat with live updates. I held − for two seconds and the level went from 23 to 22. The lit key suggests that something is happening.
- **Basis:** major, confirmed, raised by interaction, regular. [director-04](evidence/director-04.png), [interaction-16](evidence/interaction-16.png), [regular-10](evidence/regular-10.png)

![director-04](evidence/director-04.png)

### e258ad-09 Standby hides that one tap on an input wakes the bar, and asks for a hold instead

- **Change:** In standby, Power wakes the bar on a single tap and reads POWER / WAKE. When on, it still needs the filling hold and reads POWER / HOLD. A short tap while on starts the fill and lets it drain back, showing that a hold is needed. Draw all four inputs as available in standby, with readable labels and visible outlines, and give the last-used one an accent outline. Power keeps the strongest emphasis. Volume, mute and shortcuts stay clearly dimmer. Screen reader activation should perform the action without a timed hold.
- **Done when:** In standby, one tap on Power wakes the bar on its last input, and one tap on TV or HDMI wakes it on that input. In a still screenshot of standby, the four inputs are visibly brighter than − and + and the shortcuts, and the last-used one stands out. When on, a 200 ms tap on Power shows a brief fill and does not turn the bar off; a full hold does.
- **Cause:** Two rules compete. Tapping any input wakes the bar, yet the last-used input is drawn as dim as the disabled shortcuts, while Power demands a hold. The hold cannot prevent accidental waking when the four keys below it wake on a tap. I therefore depart from the documented hold for waking only: it costs effort every evening and protects nothing. Turning off still interrupts people, so that hold stays.
- **Basis:** major, confirmed, raised by regular, platform, newcomer. [director-07](evidence/director-07.png), [director-08](evidence/director-08.png), [regular-05](evidence/regular-05.png), [regular-08](evidence/regular-08.png), [newcomer-02](evidence/newcomer-02.png)
- **Guideline:** [craft.states](https://impeccable.style)

![director-07](evidence/director-07.png)

### e258ad-10 Navigation names differ from the screens they open, and 01–03 mean nothing

- **Change:** Use Remote, Sound and Settings for the visible label, page title and accessibility name, and delete 01, 02 and 03. Set these labels in the sans face, sentence case, because SETTINGS in wide monospace capitals would not fit a phone tab at 200% text. Keep the console key shape, with the active tab filled and rounded. The bar becomes one line with a minimum item height of 48 dp.
- **Done when:** Each tab's visible word matches its page and its accessibility name. No index numbers remain. At 200% text on a phone, all three labels are complete, and the bar is clearly shorter than the current 109 dp items.
- **Cause:** Themed tab words were added over the original names. TUNE opens Sound, SYSTEM opens Settings, and accessibility names use the second set. The numbers take a full line on phones and squeeze the rail labels on tablets.
- **Basis:** minor, confirmed, raised by interaction, newcomer, regular, platform. [director-10](evidence/director-10.png), [director-28](evidence/director-28.png), [director-18](evidence/director-18.png)
- **Guideline:** [slop.explaining](https://developer.apple.com/design/human-interface-guidelines/writing)

![director-10](evidence/director-10.png)

### e258ad-11 Switches show the same “I” when off and on, and related controls misstate their state

- **Change:** Switch: keep the square form. Off has a hollow, quieter thumb with no mark and a track outline of at least 3:1. On has the accent track, a solid thumb and the “I”. Steppers: enabled keys have the outlined key shape used on Remote; disabled ones keep the same outline and dim, never gaining emphasis. Radio: both states are circles, and the unselected outline reaches 3:1. Define each control once and use it on Sound, Settings and quick surfaces.
- **Done when:** In a greyscale screenshot of Sound, someone can say which switches are on without comparing rows. Off tracks have a visible edge in light and dark. At 0 ms, A/V sync's − looks quieter than its +. On App colors & widgets, both options read as one single-choice group.
- **Cause:** The custom controls were styled without a full set of states. The thumb always carries the power symbol for on, the off track nearly matches its panel, a disabled − gains a box that enabled ones lack, and an unselected radio is drawn as a faint square like a checkbox. I am not acting on the claimed missing gesture-bar padding: content scrolling behind that bar is correct edge-to-edge behaviour, and the ends I checked cleared it.
- **Basis:** minor, confirmed, raised by visual, interaction, newcomer, accessibility, platform. [director-10](evidence/director-10.png), [director-11](evidence/director-11.png), [visual-29](evidence/visual-29.png), [accessibility-11](evidence/accessibility-11.png)
- **Guideline:** [craft.states](https://impeccable.style)

![director-10](evidence/director-10.png)

### e258ad-12 Sound mixes dialogue, late-night and specialist controls with no visible grouping

- **Change:** Replace Sound processing with three panels: Dialogue (Voice enhancer, Voice zoom), Late listening (Night mode, Auto volume, Dynamic range) and Surround (Sound field, Vertical surround engine, IMAX Enhanced). Order them Dialogue, Late listening, Surround, Levels. Off/Auto/On settings and Dual mono become one-line rows showing the current value; a tap opens the options in place. Use the same row in TV & HDMI. Advanced keeps only Dual mono and signed-in extras. Opening a disclosure scrolls its first options clear of the navigation. If the device ignores Voice zoom while the enhancer is off, disable it then. Add no new descriptions.
- **Done when:** On a phone at 100% text, Voice enhancer and Voice zoom are visible together under Dialogue without scrolling. Night mode and Dynamic range share a panel. IMAX Enhanced, Dynamic range and each TV & HDMI choice take one row until tapped. Opening any row or Advanced brings its first options fully into view above the navigation.
- **Cause:** Controls follow the device's feature list, not what people want to fix. Voice enhancer and Voice zoom overlap, Dynamic range hides in Advanced although it resembles Night mode, and rare modes occupy full-width keys. One reviewer wanted a single Dialogue control. I group instead of merging because the bar accepts the two settings independently, and hiding one behind the other would misreport it.
- **Basis:** major, confirmed, raised by regular, newcomer. [director-11](evidence/director-11.png), [director-12](evidence/director-12.png), [regular-17](evidence/regular-17.png), [visual-27](evidence/visual-27.png), [accessibility-14](evidence/accessibility-14.png)
- **Guideline:** [craft.hierarchy](https://developer.apple.com/design/human-interface-guidelines/layout)

![director-11](evidence/director-11.png)

### e258ad-13 Settings drops the open page at medium width and stretches a phone list across it

- **Change:** From 600 dp, show Settings as list and detail, driven by the same selection at every width. At medium, slim the rail to its label width and use a list of about 200–220 dp with the detail beside it. If large text leaves the detail under about 300 dp, show one pane, and make it the open page rather than the list. Remove the wide gutter between the panes at expanded width so they share the header's edges. Keep the scroll position and open disclosures when the window changes.
- **Done when:** Open Connection & diagnostics at 412 dp, expand Technical details, then switch to 700 dp and 1280 dp and back. The page stays open and expanded at every step. At 700 dp and 100% text the list and detail are visible together. At 200% text the open page still shows.
- **Cause:** Medium width uses the single-pane layout without honouring the open page. I opened Connection & diagnostics at 412 dp; 700 dp showed the list, then 1280 dp showed the page again. The selection survives, but the medium layout ignores it. DESIGN.md promises two panes from 600 dp.
- **Basis:** major, confirmed, raised by platform. [director-30](evidence/director-30.png), [director-31](evidence/director-31.png), [director-33](evidence/director-33.png), [platform-47](evidence/platform-47.png)
- **Guideline:** [android.adaptive](https://developer.android.com/design/ui/mobile/guides/layout-and-content/adapt-layout)

![director-30](evidence/director-30.png)

### e258ad-14 On tablets the volume number, fader and keys are scattered across the screen

- **Change:** At expanded width, use two panes under the shared header. The volume pane, limited to about 480 dp, holds the number, status line, fader, mute, − and + as one instrument, and the fader takes the available height. The second pane holds Inputs as a 2×2 grid and the shortcuts as a full-width row below it, so both blocks share the same left and right edges. Medium keeps the single column with a capped content width. Align labels and values on diagnostics rows by their text baseline.
- **Done when:** At 1280×800, the number and fader sit in one pane no wider than about 480 dp, and the fader is visibly taller than on the phone. Inputs and shortcuts align on both edges with no empty half-row. All Remote controls fit without scrolling at 100% text. Diagnostics labels and values share a baseline.
- **Cause:** The expanded layout widens the phone page instead of regrouping it. The number sits about 770 dp from its fader, the fader keeps its phone height, and three shortcuts sit beside a two-row input block with a hole beneath them.
- **Basis:** minor, confirmed, raised by platform, visual. [director-18](evidence/director-18.png), [director-17](evidence/director-17.png), [platform-20](evidence/platform-20.png)
- **Guideline:** [android.adaptive](https://developer.android.com/design/ui/mobile/guides/layout-and-content/adapt-layout)

![director-18](evidence/director-18.png)

### e258ad-15 Sound-wave arcs, stray dots and a divider run behind the fader

- **Change:** Remove the arcs, dome, floating dots, orange baseline and the full-width divider from Remote at every width and in every state. Do not replace them with other decoration: the number, fader and mute key are the hero. Let the ticks and fill carry the live response to volume. Update MOTION.md so the documented hero motion belongs to the fader. Keep the illustration for onboarding and empty states if it is used there.
- **Done when:** On Remote at compact, medium and expanded widths, at 100% and 200% text, on and in standby, no arc, dot or line appears that does not belong to a control or label. Nothing is drawn behind the fader panel.
- **Cause:** The hero illustration predates the console layout and is positioned independently of it. On phones the fader covers most of it, dots float near the header, and in standby one orange dot remains on the divider. It repeats the level already shown by the number, thumb and ticks. MOTION.md allows a wave response, but here it reads as a drawing error.
- **Basis:** minor, confirmed, raised by visual. [director-01](evidence/director-01.png), [director-07](evidence/director-07.png), [director-14](evidence/director-14.png), [director-18](evidence/director-18.png)
- **Guideline:** [craft.rhythm](https://impeccable.style)

![director-01](evidence/director-01.png)

### e258ad-16 Page headers, the Power key and capitalisation change from screen to screen

- **Change:** Use one header: page title on the left, Power on the right with the same size and position on Remote and Sound. Remote's title is the soundbar name; the others use the page name. Remove the BRAVISSIMA line and the DEMO SOUNDBAR subtitle. One type rule: monospace capitals for section labels, short key labels and units; tabular numerals for values; sentence-case sans for titles, setting names, list rows and descriptions, at every width. In Settings, drop the label inside the device card, let that card head the soundbar rows, and call the second group App.
- **Done when:** Switching between Remote and Sound at 100% text does not move or resize Power. Bass level, Voice zoom and Dual mono share one text style. Settings rows look the same at 412 and 1280 dp. No heading is repeated directly above itself, and BRAVISSIMA appears only in About and onboarding.
- **Cause:** Each page has its own header and type choices. Power moves and shrinks between Remote and Sound, the brand line is repeated above every title, and Settings rows switch from sentence-case sans on phones to monospace capitals on tablets. Settings also stacks SOUNDBAR over SOUNDBAR.
- **Basis:** minor, confirmed, raised by visual, newcomer. [director-01](evidence/director-01.png), [director-10](evidence/director-10.png), [director-28](evidence/director-28.png), [director-33](evidence/director-33.png)
- **Guideline:** [craft.rhythm](https://impeccable.style)

![director-01](evidence/director-01.png)

### e258ad-17 Settings' Back button has no reported name, and keys expose their name and state twice

- **Change:** Give each interactive component one name, one role and one state. Back is named “Back” and uses the same arrow family as the rows, pointing left. Inputs and choices announce their name and whether they are selected. Shortcuts, mute and switches announce their name and on or off. Power announces what activation will do. Visible child text is not announced separately. Names use normal words, not spelled-out capitals.
- **Done when:** With TalkBack on, Back in every Settings page says “Back, button”. TV says its name and selected state once. Night mode says its name and on or off once. No control is announced as unlabelled, and no word repeats within one announcement.
- **Cause:** The custom header and key components do not define one clean accessibility description. The element list shows an unlabelled 48 dp Back button and names such as “TV, SELECTED, TV, SELECTED”. The list is a partial view and nobody listened to TalkBack, so this stays plausible.
- **Basis:** major, plausible, raised by accessibility, visual. [director-30](evidence/director-30.png), [director-34](evidence/director-34.png), [director-01](evidence/director-01.png), [accessibility-17](evidence/accessibility-17.png)
- **Guideline:** [access.names](https://www.w3.org/TR/WCAG22/#name-role-value)

![director-30](evidence/director-30.png)

### e258ad-18 The new tab lights up while the old page stays for about half a second

- **Change:** Start the page fade in the same frame as the highlight, as MOTION.md already specifies, and change the tab's colour and shape together. Make the first visit as quick as later ones by preparing the neighbouring pages once Remote is idle, or by showing the page header and panels first and filling the rest. Use a fade only, with no slide.
- **Done when:** On a mid-range phone with a release build, a recording of the first switch to Sound after a cold start shows its title within 100 ms of the tab highlight and a settled page within 300 ms. The tab's colour and corners change together. Tapping another tab during the fade goes straight there.
- **Cause:** The highlight changes at once, but the page waits, probably for Sound to be built on its first visit. In my recording the tab lit by 67 ms and the page changed after 500 ms. The tab also turns black as a square and rounds only later. Exact timing on a phone is unproven because this is an emulator.
- **Basis:** minor, confirmed, raised by interaction. [director-09](evidence/director-09.png), [interaction-17](evidence/interaction-17.png)
- **Guideline:** [motion.timing](https://github.com/emilkowalski/skills/blob/main/skills/review-animations/STANDARDS.md)

![director-09](evidence/director-09.png)

## Polish

### e258ad-19 The Spotify guide tells the owner to use a network setup this product exists to avoid

- **Change:** Remove the guide page. Keep one Spotify row in Settings that opens the Spotify app directly, or its store page when it is not installed, with the row label reflecting which will happen. Leave network requirements to Spotify's own help. Do not add a prompt or banner to Remote.
- **Done when:** Settings has one Spotify row and no guide page. Tapping it opens Spotify when installed and the store listing when not. No text in the app says the phone and soundbar must share a Wi-Fi network.
- **Cause:** A whole Settings page explains how to use another app. Its first step requires the same Wi-Fi network, although the intended owner keeps the phone and soundbar on different networks. Whether Spotify itself works across them was not tested.
- **Basis:** minor, plausible, raised by regular. [regular-31](evidence/regular-31.png), [director-28](evidence/director-28.png)
- **Guideline:** [slop.labour](https://developer.gnome.org/hig/principles.html)

![regular-31](evidence/regular-31.png)

## Keep

- The console identity: aluminium with signal orange, graphite with amber, hairline panels, and square keys that round when active.
- The very large volume number beside a physical-looking fader, readable at arm's length.
- Hold-to-turn-off with a fill that follows the hold and cancels cleanly on early release.
- A tap on the fader track does nothing, so a stray touch cannot make the room loud.
- One tap on an input in standby wakes the bar on that input.
- Power, volume, inputs and the three sound shortcuts fit on one phone screen at 100% text, with no account needed.
- Night mode is one tap on and one tap off from Remote, and leaves the volume level unchanged.
- System Back returns from a Settings page to the list, and expanded Settings shows list and detail together.

## Signature moves

- **The saved-level notch:** When the bar is muted or in standby, the fader keeps a single bright notch at the level that will return, while the thumb and fill go quiet. It answers “how loud will it be when I bring it back?” without any text, and gives mute and standby one shared visual language. On unmute or wake, the fill rises to the notch in one short, non-bouncing move; with animations off it simply appears.
- **A fader you can use without looking:** Give the fader a light haptic tick at every fifth level, matching the drawn tick marks, and a firmer one at 0 and 100. In a dark room, people can lower the sound by feel while watching the film. It makes the instrument idea physical instead of decorative. MOTION.md excludes custom haptics from v1, so plan it for the next version, respect the system touch-feedback setting, and never tick for changes the finger did not make.

## Scores

| Area | Director (1 to 5) |
| --- | --- |
| visual | 3 |
| motion | 2 |
| usability | 1 |
| content | 2 |
| accessibility | 2 |
| platform | 3 |
| adaptivity | 2 |

## Panel

- **Visual designer** (google/gemini-helium, 47 captures): Bravissima succeeds at the hardest thing: it could not be mistaken for any other app. Its warm signal-console aesthetic — aluminium and signal orange in light, graphite and warm amber in dark, hairline panels, tactile fader cap, square-to-round active morphs, and near-black standby — feels crafted like a piece of living-room audio hardware rather than a generic smart-home template. Right now, however, polish leaks through the system seams. The one move that would lift the whole product from promising to museum-grade is stripping away redundant scaffolding and locking down one shared control system: remove the stray unclipped wave arcs/dots and filler CHOICE/INPUT/SELECTED sub-labels, unify header/switch/stepper rules across every tab, restore Mute in the empty Remote slot, fix Light-mode Standby status-bar polarity, and give large-text/wide-screen scroll views proper insets so controls never clip behind system bars.
  - Not tested: Offline, reconnecting, and error banner states (simulated soundbar remained connected throughout).
  - Not tested: Onboarding and empty-state discovery flow (excluded per review brief restrictions).
  - Not tested: Home/lockscreen Glance widgets and Quick Settings tile popup sheet.
  - Not tested: Sony account sign-in, Spotify Connect setup guide, Bluetooth, Power & standby, and About screens.
  - Not tested: Keyboard / D-pad focus ring visibility and traversal order.
  - Not tested: Detailed animation/spring timing across tab switches, slider drags, and Torph digit morphing (motion scored null).
  - Not tested: Dynamic wallpaper color palette mode (reviewed on default Signal Aluminium theme).
- **Interaction and motion designer** (claude-code/claude-opus-5-6, 67 captures): At rest this feels like a real instrument: a big number, a proper fader, keys that round when they engage. Then I touched the fader twice and lost trust in it. The first drag after opening Listen works. Every later drag starts from the level the screen opened with, so pulling down from 31 raised the volume to 48. The big readout stays on the old number until release, holding minus moves one step in 2.5 seconds, and I found no mute on Listen or Tune. Those four faults hit the one control people use every night. Around them the work is better: hold-to-power fills under the finger and cancels cleanly, Settings opens and backs out quickly, Tune's bass slider tracks properly, and night mode and voice are one tap away. At 200% text the sound shortcuts are stuck behind the navigation bar. Fix the fader before release; most of the rest is refinement.
  - Not tested: Quick Controls sheet, home and lock screen widgets, and Quick Settings tiles: not reachable from inside the app with these tools.
  - Not tested: Muted state: no mute control was found on Listen or Tune.
  - Not tested: Reconnecting, offline, empty and onboarding states: I did not trigger them, to avoid scanning or forgetting the soundbar.
  - Not tested: True double-tap speed and reversing an animation midway: taps were sent one after another, with a capture between them.
  - Not tested: Predictive Back preview during a slow edge swipe: only the Back action was used.
  - Not tested: Haptics, frame rate and real network delay: not observable on this emulator with a simulated soundbar.
  - Not tested: Whether the soundbar receives volume changes during a drag or only on release: only the on-screen value was visible.
  - Not tested: Reduced motion was checked on a tab change and the bass slider only, not on power, night mode or the Advanced section.
  - Not tested: The Settings Back button appears unlabelled in the element list. I did not confirm this with a screen reader.
  - Not tested: Medium width, and Tune and Settings at expanded width or 200% text.
- **First-time user** (google/gemini-helium, 22 captures): As a newcomer with two minutes of patience, Bravissima's dark console look immediately feels purposeful—and waking the soundbar, adjusting volume, switching on Night mode, and finding Voice zoom are mostly fast once you get past the terminology. Three things tripped me up most: there is no Mute button anywhere on the Remote or Sound screens despite an obvious gap next to −/+; every switch on Sound shows a vertical "on" bar (\|) inside the thumb even when OFF; and scaling text to 200% traps the Remote tab's Sound Shortcuts almost completely behind the bottom nav bar. On the copy side, repeating INPUT and CHOICE under every button, using LISTEN/TUNE/SYSTEM 01–03 instead of the actual screen names, and not clarifying how Voice enhancer and Voice zoom relate add unnecessary reading. Fixing those gaps would turn a handsome remote into an effortless everyday one.
  - Not tested: Quick Settings tile and Quick Controls bottom sheet
  - Not tested: Home screen and lockscreen widgets (2×2, 4×1, 4×3)
  - Not tested: Tablet/foldable widths (medium and expanded viewports) and reduced motion
  - Not tested: Offline, reconnecting, error, empty, and onboarding states
  - Not tested: Sony account sign-in, network scanning, and forgetting the soundbar (excluded by brief)
  - Not tested: Standby appearance when the device system theme is set to dark
- **Daily user and product manager** (claude-code/claude-opus-5-6, 47 captures): I open this many times a night, and the core is right: power, volume, input and sound aids share one screen with no account or preamble. Film night can be one tap plus a fader drag, because tapping an input wakes the bar. Late listening is one tap on and one tap off. Dialogue help is one labelled key. But the remote has no mute that I could find, on the Listen or Sound tab, on phone or tablet. The workaround loses my level. The best shortcut in the app, tap TV to wake, is drawn as the dimmest input in standby while the screen promotes a hold. Holding − moves one step. At 200% text the sound shortcuts are stuck behind the navigation. The roadmap should start with deletion: INPUT under every input, CHOICE under every choice, repeated values, 01/02/03, MASTER VOLUME plus 0—100 plus FADER. That noise costs the space mute needs. Then use one name per place and one clear dialogue control. Strong bones, too many captions, one missing key.
  - Not tested: Quick Controls sheet, home and lock screen widgets, and Quick Settings tiles: not opened, so mute may exist there.
  - Not tested: A muted state set from outside the app: I found no in-app control to create it.
  - Not tested: Offline, reconnecting and onboarding states: not reached; scanning and forgetting the soundbar were off limits.
  - Not tested: Sony account sign-in and the extra sound controls it unlocks.
  - Not tested: TalkBack speech: names were read from the element list only, so what is actually announced is unconfirmed.
  - Not tested: Medium width, reduced motion and keyboard focus order.
  - Not tested: Whether Voice zoom has any audible effect while Voice enhancer is off: the soundbar is simulated.
  - Not tested: Bluetooth, soundbar details and About pages, and the expanded layouts of Sound and Settings.
- **Accessibility specialist** (google/gemini-helium, 40 captures): The dark signal-console aesthetic feels strong and easy on low-vision eyes at 100% text, and the expanded tablet layouts genuinely shine — especially two-column Sound and three-pane Settings with preserved state across resize. However, flipping text to 200% reveals serious scaling failures that directly break everyday use: on phone, the entire Sound Shortcuts row (Night mode, Sound field, Voice enhancer) gets buried behind the expanded bottom nav bar; across all widths, those shortcut buttons clip ON/OFF states inside a fixed 54.1 dp height; on tablets, the rail clips tab names to LIS, TUN, and SYS; the hero volume numeral shrinks instead of staying prominent; and labels like SELECTED clip to SELECT. Keyboard focus is also invisible on the Volume fader and lacks a clear focus ring on steppers, Settings detail Back buttons are unlabelled, and Mute is absent from both Remote and Sound. Fixing container heights, bottom padding, focus rings, and semantics would quickly bring accessibility up to match the strong tablet architecture.
  - Not tested: Quick Controls bottom sheet (launched from the Quick Settings tile outside the app)
  - Not tested: Home screen and lock screen widgets
  - Not tested: Empty/onboarding, offline/reconnecting, and error states (account sign-in, network scan, and forget were left alone per instructions)
  - Not tested: Actual spoken TalkBack output (judged from element list names and states only)
  - Not tested: Keyboard arrow adjustments on sliders and Enter/Space activation on focused controls
  - Not tested: 130% text scale and non-English or longer localized strings
  - Not tested: Measured contrast ratios with a colorimeter (contrast judgments are visual and zoom-based)
- **Native platform designer** (claude-code/claude-opus-5-6, 67 captures): This was built for Android, not ported. It has a bar when compact, a rail when wider, real list-detail Settings on a tablet, and Back that goes where I expect. The console look is a deliberate departure and mostly earns its place, especially in dark. The failures are in the custom parts that replaced standard ones. The fader is the worst: after the first drag, each new drag starts from an old volume, so dragging up can turn the sound down and dragging down can turn it up. That breaks the main job of a remote, and I would not ship it. The custom rail cuts its labels to LIS, TUN and SYS at 200% text, and on a phone the late-listening shortcuts get stuck behind the navigation bar. Keyboard focus is invisible on the fader, and I found no mute on the main screen. The 700 dp layout is still a phone page beside a rail, and unfolding loses your place in Settings. Film night worked, late listening was one tap each way at normal text size, and Voice was already on and easy to find.
  - Not tested: Quick Controls sheet, Quick Settings tiles and home or lock screen widgets, which sit outside the app.
  - Not tested: Predictive Back preview during a slow edge gesture; I only used the completed Back action.
  - Not tested: Reconnecting, offline and first-run onboarding states.
  - Not tested: Reduced motion.
  - Not tested: Phone landscape and other short windows, split screen and a real fold posture.
  - Not tested: TalkBack. The detail-page back button appeared without a label in the element list, but I did not confirm what is spoken.
  - Not tested: Holding Power with a keyboard or D-pad.
  - Not tested: Wallpaper colours, and the system prompts for adding a widget or tile.
- **Design director** (claude-code/claude-opus-5-6, 34 captures): decided the outcome

The reviewers are AI models with assigned viewpoints. They do not replace testing with people.
