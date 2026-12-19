# GPT-6.3 Astra critique — resolution log (v1.3.0)

Implemented in the bug-fix commit and v1.3.0:

- **Trust:** privacy copy now says "No account required" and distinguishes optional Sony
  cloud access; import dialog explains refresh-token renewal; Forget clears credentials,
  background work, cached quick surfaces and External Control consent; consent is saved only
  after a successful first connection; reconnect/refresh no longer silently re-enables
  External Control.
- **Auth bugs:** browser launch failure/cancel is recoverable; reauth keeps sign-out;
  imported keys without refresh tokens stay valid until expiry; background worker metadata
  is observed live and cannot resurrect keys after sign-out/forget/account switch; command
  errors persist through polling; initial host attach races fixed; offline notice timer
  persists across reconnect phases.
- **IA:** System → Settings with task-based landing/destination pages; Now playing moved to
  Remote for active sessions; extended sound/speaker controls moved to Sound; authenticated
  system/status details under Connection & diagnostics; Sony account is a state-driven
  management page; battery status neutral and only warns when actionable.
- **Everyday UI:** Remote header/hero/shortcuts simplified; Quick Controls fully expanded,
  bidirectional power, clearer handoff; onboarding compact with rationale before permission,
  reduced states and manual IP/scan copy; widget stale labelling, ±5 chip labels, larger
  header target, wide widget volume ±5; revised plain-English labels/hints; consolidated
  diagnostics with collapsible technical details; large-font adaptive account actions.
- **Discovery/onboarding bugs:** stops only on supported models, respects stored
  auto-discovery opt-out, no auto-expanded manual tools.

Residual / follow-up:
- Real Bar 9 check: `audio.soundfield` toggles on/off with ACK, while `audio.360ssm`
  returns ERR to `set` regardless of Sound field (and remains `on` while Sound field is
  off). Treated as read-only on firmware 001.441 and removed from interactive accountless
  toggles; the gRPC Sound effect mode is the control path when signed in. No dependency
  hint invented.
- Device verification still pending for signed-in Sony account UI, real-bar gRPC controls,
  WorkManager refresh/forget on the Pixel, and widget 2×2/4×1 on the real launcher.
- Adaptive matrix items still needing hardware: Multi-Resume, trackpad click, stylus
  handwriting IME, text-field shortcuts, hover states.
