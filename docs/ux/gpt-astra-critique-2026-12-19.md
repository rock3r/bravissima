# Bravissima — independent UX and code review

## Verdict

**The fundamental design problem is that implementation complexity is leaking into the product.** Remote is recognizably a soundbar remote. System increasingly resembles a configuration utility for the software that powers it.

The highest-value improvement is to organize controls around what people want to accomplish, not how Bravissima communicates with the soundbar. A user shouldn't have to understand authentication, session keys or network protocols to adjust a subwoofer.

I'd retain the three-tab architecture and Material 3 Expressive visual identity. The next iteration should concentrate on simplification, trustworthy state reporting and removing unnecessary decisions.

### Priority summary

| Priority | Finding | Impact |
|---|---|---|
| Must-fix | Privacy claims contradict optional Sony authentication | Trust |
| Must-fix | Forgetting a soundbar leaves associated state behind | Privacy and safety |
| Must-fix | Sign-in and renewal journeys have dead ends | Feature availability |
| Should-fix | Authenticated extras duplicates the app's navigation | Discoverability |
| Should-fix | Onboarding overexplains failure and hides recovery | Setup completion |
| Should-fix | Remote and Quick Controls repeat too much information | Everyday usability |
| Should-fix | Connection and battery states are misleading | Confidence |
| Nice polish | Excessive borders, helper text and inconsistent terminology | Visual refinement |

**Evidence:** Screenshots 01–16 and current source. Screenshot 16 predates the battery-status addition; that section was reviewed directly in source. Implementation findings are based on static inspection, not reproduced hardware failures.

Source paths below are relative to `app/src/main/java/dev/sebastiano/bravissima/`, unless otherwise specified.

---

# 1. Must-fix blockers

## 1.1 The privacy promise needs updating

**Screenshots:** 05, 06, 12, 13, 16  
**Source:** `ui/screens/SystemScreen.kt` → `AboutCard`, `ui/BravissimaRoot.kt` → `LocalNetworkPermissionScreen`, `ui/screens/OnboardingScreen.kt` → `HeroPane`

These statements are no longer universally accurate:

- “Local control only. No Sony account, no cloud service…”
- “Nothing is sent to the internet.”
- “Local · No account”

A signed-in installation contacts Sony periodically, including when the app isn't open. The app should distinguish its default behavior from its optional capabilities.

The positioning should be **no account required**, not **no account exists**.

| Location | Proposed copy |
|---|---|
| Onboarding badge | **No account required** |
| Onboarding description | Control your BRAVIA Theatre soundbar directly over your home network. |
| Permission rationale | Bravissima needs local network access to find and control your soundbar. |
| About | Everyday controls work over your local network without a Sony account. Bravissima collects no analytics. |
| Sony sign-in | Signing in lets Bravissima contact Sony to enable additional controls and renew access automatically. |

Keep the unencrypted local-control disclosure, but treat it as a separate safety consideration.

The manual import dialog also claims that “nothing is fetched from Sony.” However, `GrpcRepository.importKeys()` supports credentials containing a refresh token and schedules background renewal when one is present. The disclosure needs to reflect the actual imported credential type.

---

## 1.2 Forgetting a soundbar doesn't fully forget it

**Screenshots:** 05, 06  
**Source:** `data/DeviceRepository.kt:222–244`, `data/DeviceStore.kt`, `data/GrpcRepository.kt`, `quick/SurfaceCache.kt`

The current forget implementation removes the saved device and attempts to disable External Control. It doesn't explicitly clear:

- Stored Sony credentials.
- Scheduled background credential renewal.
- Cached widget and Quick Settings state.
- Previously accepted External Control consent.

The consequence is potentially surprising: someone can forget their soundbar while background renewal continues and the old soundbar's controls remain represented on their home screen.

There's also a consent issue. The acceptance flag is stored globally, survives forgetting and is saved before the initial connection has succeeded. A subsequent connection to another device can bypass the disclosure.

### Recommended redesign

Move **Forget soundbar** out of About and into the soundbar's own settings.

Use one concise confirmation dialog:

> **Forget Living Room Soundbar?**
>
> This removes the soundbar and its saved sign-in details from this phone. You'll need to set it up again.
>
> ☑ Turn off External Control on the soundbar  
> Other local remote apps may stop working.

**Cancel** · **Forget soundbar**

Make the implementation match the promise: remove associated credentials, cancel renewal work, invalidate quick-surface data and reset device consent.

If External Control cannot be disabled, show:

> **External Control may still be on**  
> Turn it off in the soundbar's advanced settings to prevent other devices on your network from controlling it.

Also review automatic re-enablement in `DeviceRepository.connectStored()` and `SoundbarController.refreshAll()`. If someone deliberately disables External Control on the soundbar, reconnecting or refreshing shouldn't silently reverse that decision.

---

## 1.3 Sign-in and credential renewal have several broken journeys

**Screenshot:** 16  
**Source:** `ui/screens/SystemScreen.kt:820–949`, `data/GrpcRepository.kt`, `data/GrpcRefreshWorker.kt`

These need addressing before cosmetic improvements to the authentication card.

| Problem | User-visible consequence | Recommendation |
|---|---|---|
| Browser launch failures are swallowed, and the signing-in state has no cancel action. | Returning without completing sign-in can leave an indefinite spinner. | Provide **Cancel** and **Try again**. Handle browser launch failure. |
| “Refresh” reads soundbar settings, not credentials. | Users press it expecting to renew the expiring keys immediately above it. | Remove it or rename it **Reload settings**. |
| The expiry helper promises “auto-refresh soon” regardless of credential type. | Imported keys can be incorrectly presented as automatically renewable. | Base the message on actual renewal capability. |
| Reauthentication hides normal management actions. | Users with expired credentials cannot use the normal sign-out/removal action. | Always offer **Sign out** or **Remove keys** when stored credentials exist. |
| Background work updates storage but doesn't directly update the displayed account state. | The expiry shown on screen can become stale. | Observe persisted renewal state and surface the latest outcome. |
| Connected status takes precedence over authenticated command errors. | A refused setting can silently revert while the card still says “Connected.” | Surface command errors beside the affected control. |

Two particularly important code-level findings:

**Imported credentials can stop working before expiry.**  
`GrpcRepository.connect()` invokes proactive renewal when less than an hour remains, without first checking whether a refresh token exists. `refreshMaterial()` then throws if there isn't one. Valid manually imported credentials can consequently be treated as expired early.

**The first authenticated connection can miss its device attachment.**  
`BravissimaApplication.kt:68–77` observes changes to the connection phase and reads the saved host when the phase becomes connected. `connectAndSave()` persists that host after connecting. On initial setup, the saved host may not exist when the observer runs. Observe both connection and stored-device changes.

These should be regression-tested independently of the UI redesign.

---

# 2. Should-fix: information architecture

## 2.1 Authenticated extras should not be a second app inside System

**Screenshot:** 16  
**Source:** `ui/screens/SystemScreen.kt` → `GrpcExtendedCard`, `data/GrpcCatalog.kt`

This is the biggest structural issue.

The signed-in card currently contains:

1. An explanation of authentication.
2. Connection status.
3. Authentication method.
4. Background battery policy.
5. Credential expiry.
6. Device identifier.
7. Three competing account actions.
8. Manual JSON import.
9. Now playing and media controls.
10. Extended sound settings.
11. Speaker configuration.
12. Additional system settings.

That is effectively another app nested inside one card.

**Authentication is an access mechanism, not a destination.**

### Proposed navigation

| Remote | Sound | Settings |
|---|---|---|
| Power and volume | Sound effects | Soundbar details |
| Mute | Dialogue | HDMI and TV control |
| Input | Night listening | Bluetooth |
| Now playing | Bass and speaker levels | Power and standby |
| Sound shortcuts | Speaker configuration | Sony account |
| | Audio/video sync | App appearance |
| | Advanced audio modes | Widgets and Quick Settings |
| | | Connection and diagnostics |
| | | About |

Rename **System → Settings**. System suggests the soundbar's operating system, whereas this destination also manages the Android app, account and shortcuts.

When additional controls become available:

- Put Now playing on Remote.
- Put subwoofer level alongside bass and rear speaker levels.
- Put Voice Zoom beside dialogue controls.
- Put speaker configuration under Sound.
- Put HDMI-related options beside existing HDMI settings.

Reconcile overlapping controls rather than exposing both implementations simultaneously.

The unauthenticated experience should remain complete and free of disabled promotional controls.

---

## 2.2 Replace the authentication card with a state-driven account section

**Screenshot:** 16  
**Source:** `ui/screens/SystemScreen.kt:867–948`

The current introduction is developer documentation:

> Optional authenticated gRPC extras (now playing, transport, extended sound and speaker settings). Sign in with your Sony account to obtain and refresh session keys automatically…

“Authenticated,” “gRPC,” “transport” and “session keys” are all unnecessary in the default journey.

### Signed out

> **Additional controls**  
> See what's playing and adjust more sound and speaker settings with your Sony account.
>
> **Sign in with Sony**
>
> Advanced options ⌄

Under Advanced options: **Import session keys**.

Introduce JSON and field names only inside the actual import dialog.

### Signed in and healthy

> **Sony account**  
> Connected · Access renews automatically
>
> Manage account ›

That's enough for the Settings landing page. Stop showing introductory copy once the user has signed in.

Inside Manage account:

| | |
|---|---|
| Connection | Connected |
| Automatic renewal | On |
| Last renewed | Today, 10:42 |
| Background activity | Optimized |
| Advanced details | › |
| Sign out | |

Device ID and exact credential expiry belong in Advanced details.

A healthy Sony-backed session shouldn't feel like a countdown to the next problem.

### Imported keys without automatic renewal

> **Imported session keys**  
> Access expires tomorrow at 14:30.
>
> **Replace keys** · Remove keys

“Switch account” is misleading when the user has never signed into an account.

### Renewal genuinely requires intervention

> **Sign in again to restore additional controls**  
> Your regular remote controls still work.
>
> **Sign in with Sony** · Sign out

For a temporary network failure, use a different message:

> Couldn't renew access. Bravissima will try again automatically.

Don't make the user sign in again unless that is actually necessary.

### Sign-out confirmation

Replace “Remove authenticated keys?” and “Accountless TCP and HTTP features stay available” with:

> **Sign out of Sony?**  
> Additional controls will become unavailable. You can still control your soundbar over your home network.

**Cancel** · **Sign out**

Use the same action name throughout the journey.

---

## 2.3 Battery optimization should not look like a malfunction

**Source:** `ui/screens/SystemScreen.kt:1014–1065`  
**Not present in screenshot 16.**

Current copy:

> Android battery optimization may delay background key refresh. Set Bravissima to Unrestricted battery usage for reliable refresh.

This makes Android's default battery policy sound like an application error. It also recommends relaxing a system protection before there's evidence that renewal is failing.

The background worker runs periodically with considerable margin before the expected expiry. Explain actual renewal health, not just Android's scheduling policy.

| Condition | Recommended presentation |
|---|---|
| Normally optimized | **Background activity · Optimized** — no warning |
| Unrestricted | **Background activity · Unrestricted** |
| Explicitly restricted | **Background renewal may be delayed.** Allow background activity to keep additional controls available. |
| Repeated renewal failure | **Access couldn't renew in the background.** Review battery settings or open Bravissima periodically. |

The most useful piece of information is **Last renewed successfully**, which isn't currently exposed.

Also, the button labeled **Open app battery settings** launches `ACTION_APPLICATION_DETAILS_SETTINGS`, which opens app information rather than necessarily opening the battery page.

Rename it **Open app settings** and explain where to go next, unless a supported direct destination is available.

---

## 2.4 Settings should lead with the soundbar, not the app's color palette

**Screenshots:** 03–06, 11, 16  
**Source:** `ui/screens/SystemScreen.kt` → `SystemCategoryContent`

The first thing I see when opening System is a palette preview. Then an explanation of dynamic colors, an automatic search preference, hardware volume documentation and a widget button.

On current source, the entire authenticated card follows before HDMI.

The actual soundbar settings are being pushed progressively farther away.

You already have a category model for wider layouts. Reuse it for a compact Settings landing page.

```text
Settings

Living Room Soundbar
BRAVIA Theatre Bar 9 · Connected                ›

Soundbar
  HDMI and TV control                           ›
  Bluetooth                                     ›
  Power and standby                             ›
  Speaker connections                           ›

Bravissima
  Sony account                        Connected ›
  App colors                          Wallpaper ›
  Widgets and Quick Settings                    ›

Support
  Connection and diagnostics                    ›
  About Bravissima                              ›
```

The soundbar row opens model, firmware, rename, connection information and Forget soundbar.

This replaces an increasingly long scrolling form with predictable destinations.

### Simplify appearance settings

The Apricot Glaze swatches in screenshots 03 and 11 look interactive, but they're decorative. More confusingly, they represent the inactive palette while wallpaper colors are enabled.

Replace the switch and explanatory paragraph with:

> **App colors**  
> ◉ Use wallpaper colors  
> ○ Apricot Glaze

Place a small preview beside each option, or omit previews entirely.

### Clean up the App section

| Current | Recommendation |
|---|---|
| Search nearby soundbars automatically | **Search automatically during setup** |
| Off skips local multicast on first launch… | Delete. |
| Hardware volume keys step the soundbar volume by ±1… | One-time Remote tip: **Use your phone's volume buttons to adjust the soundbar.** |
| Saving a device never changes your soundbar's other settings. | Delete from App settings. |
| Add home-screen widget | **Add widget** |

Add a neighboring destination explaining how to add the Android Quick Settings tiles. They're one of Bravissima's differentiating features, yet considerably less discoverable than the widget.

---

# 3. Should-fix: onboarding

## 3.1 Android asks for permission before Bravissima explains why

**Screenshot:** 12  
**Source:** `ui/BravissimaRoot.kt:111–133`

The first interaction is an Android permission prompt asking to determine the relative position of nearby devices.

That wording is unexpectedly invasive for a soundbar remote. Android controls the wording; Bravissima controls the timing.

The existing permission explanation effectively appears after denial because the request launches immediately.

Start with:

> **Connect to your soundbar**  
> Allow nearby device access so Bravissima can find and control your soundbar on your home network.
>
> **Continue**

After a permanent denial, provide **Open app settings** and recheck permission when returning to the app.

### External Control consent

Retain the safety disclosure, but remove protocol terminology:

> **Allow local remote control?**  
> Bravissima needs to enable External Control on your soundbar.
>
> Commands aren't encrypted. Other devices that can reach your soundbar may also control it without a password.
>
> Only enable this on a trusted network.

**Cancel** · **Enable and connect**

Port numbers and VLAN terminology do not help someone make this decision.

---

## 3.2 The search flow says the same thing repeatedly

**Screenshots:** 13–15  
**Source:** `ui/screens/OnboardingScreen.kt` → `DiscoveryPane`

Screenshot 13 contains:

- “Find your soundbar”
- “Searching your Wi-Fi network for the soundbar…”
- A progress indicator
- “Looking for your soundbar…”

Screenshot 14 announces the failure above the empty-state card, repeats it inside the card and starts another explanation below it.

Meanwhile, the hero consumes approximately half the available screen.

### Proposed searching state

> **Find your soundbar**
>
> Searching your network…  
> [progress indicator]
>
> **Enter IP address**  
> Scan another network ›

### Proposed empty state

> **No soundbar found**  
> Check that your soundbar is on and connected to your network.
>
> **Search again**
>
> Enter IP address  
> Scan another network ›

Reduce the onboarding illustration substantially once searching begins. It shouldn't compete with the recovery options.

**Keep manual IP entry immediately accessible.** `PRODUCT.md` specifically identifies owners with the phone and soundbar on separate VLANs as a core audience. For those users, manual setup isn't an obscure troubleshooting feature.

### Manual connection cleanup

| Current | Replacement |
|---|---|
| Soundbar on another network or VLAN? | **Connect by IP address** |
| Soundbar IP address (e.g. 192.168…) | **IP address** |
| Don't know the IP? Scan that network's subnet | **Scan another network** |
| Wi-Fi search doesn't cross VLANs. Scanning a /24 subnet… | Search this address range for compatible soundbars. Only scan networks you manage. |

Use an example placeholder rather than a long floating label. Show the resulting address range before the optional scan begins. Don't present a hardcoded subnet as though it was detected automatically.

Move DHCP reservation advice to troubleshooting.

### Source-level issues affecting onboarding

`OnboardingScreen.kt:85–118`:

- Discovery stops when **any** device appears, including an unsupported model. Continue searching until a supported soundbar is found or the search completes.
- Automatic discovery initially collects with `initialValue = true`. This can briefly disregard a stored opt-out.
- Automatic network-tool expansion after a failed search exposes both manual methods at once. Let the user expand the method they intend to use.

---

# 4. Should-fix: everyday controls

## 4.1 Remote communicates every state too many times

**Screenshots:** 01, 09  
**Source:** `ui/screens/RemoteScreen.kt`, `ui/components/DesignKit.kt`

The Remote screen represents:

- Power through the subtitle, power button and illustration.
- Volume through the subtitle, large number, slider and reactive illustration.
- Input through the subtitle and selected grid cell.
- Each sound toggle through text, switch position, thumb glyph, background and border.

This is too much competing information for something intended to be understood at a glance.

### Header

Keep the device name. Remove the healthy-state subtitle, or use it for genuinely useful context such as audio format.

Change the powered-on button from **On** to **Turn off**. The current label describes state, whereas neighboring controls such as Mute describe actions.

In standby, avoid rendering two separate Turn on buttons.

### Volume hero

Reduce the illustration height by approximately a third. In both themes the illustration occupies considerably more space than the controls.

Let volume be the focal point:

```text
Living Room Soundbar                 ⏻ Turn off

         [smaller illustration]

Volume                27               Mute
  −   ━━━━━━━━━●━━━━━━━━━━━━━━━━━━━    +
```

The saved space could accommodate Now playing when available without making everyday sound shortcuts less accessible.

### Quick settings

Rename **Quick settings → Sound shortcuts**, or omit the heading.

“Quick Settings” already has a specific Android meaning, especially in an app that actually provides Quick Settings tiles.

Remove the small On/Off sublabels. Switch position, check/cross glyph and selected container already communicate state. Preserve the semantic state for TalkBack.

Use either a strongly selected outline or a strongly selected background, rather than both.

---

## 4.2 Sound descriptions should explain what users will hear

**Screenshots:** 02, 10  
**Source:** `ui/FeatureLabels.kt`, `ui/screens/SoundScreen.kt`

Several descriptions are either tautological or unnecessarily technical.

| Current | Suggested copy |
|---|---|
| Turns the sound field processing on or off | Adds a surround sound effect. |
| Virtualizes overhead channels from your bar and rear speakers | Creates the impression of sound around and above you. |
| Vertical surround processing for non-height sources | Adds a sense of height to regular surround sound. |
| Compresses loud peaks for late listening | Reduces sudden loud sounds. |
| Adjust bass from −10 to +10 | Remove; show slider endpoints if useful. |
| Adjust rear speakers from −10 to +10 | Remove. |
| Dynamic Range Compressor | Dynamic range |
| Dialogue boost strength | Remove where the labeled scale already explains it. |

Retain recognizable Sony feature names where they help users match the physical remote and documentation.

### Clarify dependencies

Screenshots 02 and 10 show **Sound field off** and **360 Spatial Sound Mapping on** simultaneously.

Even if the device legitimately stores both values, it's unclear whether the latter is actually audible.

Verify their hardware relationship. If one setting is configured but currently inactive, communicate that:

> **360 Spatial Sound Mapping**  
> Available when Sound field is on.

Don't arbitrarily disable independent settings, but don't leave the user guessing which mode is effective.

The authenticated sound-effect description in `data/GrpcCatalog.kt` is the strongest example of implementation leakage:

> Requires authenticated gRPC; overrides the TCP sound-field/virtualizer split

Replace it with:

> Choose how the soundbar creates surround sound.

Then represent the effective mode consistently across Remote and Sound.

---

## 4.3 Quick Controls should open fully expanded

**Screenshots:** 07, 08  
**Source:** `quick/QuickControlsActivity.kt:130`

Screenshot 07 is the most obvious layout problem in the walkthrough. The half-expanded sheet cuts through the first row of sound toggles, with the gesture navigation handle occupying the same area.

Screenshot 08 demonstrates that the complete sheet fits on the device.

**Open the sheet fully expanded.** Set `skipPartiallyExpanded` to `true`, retaining scrolling for smaller windows and larger text.

Other improvements:

- Remove the repeated volume from the subtitle.
- Remove the extra outer Input card outline.
- Provide power control in both directions. Currently the sheet offers Turn on in standby but no equivalent when powered.
- Replace **Open Sound →** with **More sound settings** and a proper directional icon.
- If no soundbar has been configured, show **Set up a soundbar** rather than an empty control sheet.

The sheet should be understood as a compact Remote, not a separate destination.

---

## 4.4 Distinguish standby, reconnecting and stale state

**Source:** `ui/screens/RemoteScreen.kt`, `ui/StatusText.kt`, `ui/BravissimaRoot.kt`, `quick/Tiles.kt`, `widget/SoundbarWidget.kt`

The permanent status strip on Sound and System consumes useful space when everything is fine.

Use a compact device subtitle instead, promoting the status into a contextual banner only when something needs attention.

| State | Recommended copy |
|---|---|
| Initial connection | Connecting to Living Room Soundbar… |
| Brief interruption | Reconnecting… |
| Sustained failure | Can't reach your soundbar. Check your network. **Retry** |
| Standby | Soundbar in standby. **Turn on** |
| Failed setting | Couldn't change Night mode. **Try again** |

“Waking the soundbar. Cached controls unlock automatically once it answers” exposes implementation details and implies a wake operation that may not actually be happening.

The delayed offline-error logic also deserves testing. The eight-second timer restarts across connection-phase changes, so repeated automatic attempts may postpone useful troubleshooting feedback.

Finally, the current **Retry** action refreshes device state rather than necessarily repeating the failed command. Either retry the intended action safely or label it **Refresh**.

### Widgets and Quick Settings

Three important inconsistencies surfaced in source:

1. **The main Soundbar tile can present cached information as live.** It checks cached power state before considering whether the snapshot is live. Individual toggle tiles and the widget identify stale data more clearly.
2. **Compact widget volume buttons change volume by five**, while the Remote and hardware buttons change it by one. Identical plus/minus glyphs communicate identical behavior. Standardize the step or label the widget controls ±5.
3. **The wide widget doesn't expose volume adjustment.** I'd prioritize volume −/+ over Night mode on a limited-width remote.

Cached data is useful. It should never masquerade as confirmed live state.

---

# 5. Nice polish

## 5.1 Reduce the visual scaffolding

**Screenshots:** 01–11

The light theme feels particularly gray and boxed-in. The dark theme has the same structural problem, although the tonal separation is more forgiving.

The recurring pattern is:

> Rounded bordered card → rounded bordered group → rounded bordered control → outlined switch.

This creates unnecessary visual noise.

I'd make the following changes:

- Use tonal surfaces without borders for primary section cards.
- Reserve outlines for interactive choices, editable fields and selected states.
- Standardize section typography. Input currently has less visual weight than Quick settings.
- Replace the persistent device-name field and disabled Save button with a **Soundbar name · Living Room Soundbar ›** row that opens a rename dialog.
- Remove the single-item overflow menus. “Refresh soundbar state” can become a contextual action when necessary.

The Material 3 Expressive identity doesn't need replacing. It needs fewer competing containers.

---

## 5.2 Tighten HDMI, Bluetooth and diagnostics vocabulary

**Screenshots:** 03–06, 11  
**Source:** `ui/FeatureLabels.kt`, `ui/ManagementFormatter.kt`, `ui/screens/SystemScreen.kt`

| Current | Suggested |
|---|---|
| Control for HDMI (CEC) | HDMI control (CEC) |
| HDMI passthrough | HDMI standby passthrough |
| Passes the HDMI input through when the bar is in standby | Sends video and audio to the TV while the soundbar is in standby. |
| HDMI standby link | TV power sync |
| Audio return channel | TV audio (ARC/eARC) |
| Bluetooth sound quality | Connection priority |
| Bluetooth mode · Receiver mode | Bluetooth mode · Receiver |
| Network / Bluetooth standby | Network and Bluetooth standby |
| Automatic software update | Automatic updates |
| Installs software updates automatically | Remove. |
| Network & diagnostics | Connection and diagnostics |
| Network management (HTTP 54545) | Network details |
| Management connection | Connection type |
| About & forget | About Bravissima |

Preserve Sony terminology when it helps match the hardware's own settings. Use descriptions to explain consequences, particularly what the different **Auto** options actually do where verified.

For diagnostics, show network type, Wi-Fi name, signal, IP address, model and firmware first. Consolidate duplicated DHCP and IP information from the two data sources.

Move MAC addresses, serial number, ports and detailed network information under **Technical details**.

The Bluetooth pairing instruction deserves an especially aggressive edit.

**Current:**

> To pair a new phone or tablet, put the soundbar in pairing mode with its Bluetooth / PAIRING button. Remote pairing over TCP 33336 isn't exposed by this soundbar.

**Replace with:**

> To pair a device, use the Bluetooth/PAIRING button on your soundbar.

Nobody needs an explanation of the missing API.

---

## 5.3 Address large-text and interaction-target risks

**Screenshots:** 01, 07, 08, 16  
**Source:** `ui/components/DesignKit.kt`, `ui/components/Controls.kt`, `ui/screens/SystemScreen.kt`, `widget/SoundbarWidget.kt`

| Area | Finding |
|---|---|
| Account actions | Three adjacent text buttons already consume most of the available width in screenshot 16. Use a management destination or stacked actions. |
| Long effect names | The two-line choice-grid limit risks truncating Dolby Speaker Virtualizer and similar labels, especially in three columns. Use single-select lists for long choices. |
| Diagnostics expansion | Make the entire collapsed container tappable, with an explicit minimum 48 dp interactive height. The current click target is attached to the inner header. |
| Authenticated switches | Make the whole preference row toggleable, consistent with ordinary Sound settings. |
| Widget header | The compact widget's app-opening header is 32 dp high. Enlarge the tappable region. |
| TalkBack | Check whether live regions and explicit `StateChangeAnnouncer` calls announce the same state changes repeatedly. |

Test at 1.3×, 1.5× and 2× text scaling, particularly with a long soundbar name, volume 100 and translated labels.

---

# 6. Developer documentation that has leaked into the UI

These are the phrases I'd explicitly remove from everyday surfaces in the next copy pass.

| Existing phrase | Replace with / move to |
|---|---|
| Authenticated extras | Additional controls |
| Authenticated gRPC extras | Delete |
| Transport | Playback controls |
| Overrides the TCP sound-field/virtualizer split | Developer documentation |
| Accountless TCP and HTTP features | Regular remote controls |
| Remote pairing over TCP 33336 isn't exposed | Delete |
| Off skips local multicast | Delete |
| Cached controls unlock automatically | Reconnecting… |
| Network management (HTTP 54545) | Network details |
| Unauthenticated LAN control | Other devices can control the soundbar without a password |
| No active media session reported by the soundbar | Nothing playing |
| Format: lpcm | Audio · LPCM |
| Key validity | Advanced account details |
| Device ID | Advanced account details |
| Advanced: import keys JSON | Import session keys |
| Raw wire identifiers and response codes in errors | Technical error details |

For Now playing specifically, don't present enabled previous/play/next controls when playback capability is unknown. A TV input producing LPCM audio isn't necessarily a controllable music session.

---

# Top 5 cleanup moves

In recommended implementation order:

| # | Change | Impact | Effort |
|---|---|---|---|
| **1** | Correct privacy disclosures, External Control consent and Forget behavior. | Critical trust improvement | Medium |
| **2** | Fix Sony sign-in recovery and credential renewal states. Collapse healthy account management into a single row. | Very high | Medium–high |
| **3** | Move authenticated controls into Remote and Sound. Reorganize System into task-based Settings. | Very high | Medium–high |
| **4** | Halve onboarding's visual and verbal overhead while keeping direct IP entry accessible. | High | Low–medium |
| **5** | Simplify Remote state duplication, remove unnecessary outlines and fully expand Quick Controls by default. | High, every interaction | Low–medium |

**The design principle I'd use for the next release:** Someone should be able to use Bravissima indefinitely without learning what gRPC, session keys, TCP, multicast or a management port are. Those details can remain available to people who deliberately seek them out. They shouldn't define the everyday experience.
