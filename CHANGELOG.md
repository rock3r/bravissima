# Changelog

## 1.0.0 — 2026-12-19

First public release: a complete accountless, local-LAN Android controller for the Sony
BRAVIA Theatre Bar 9 (`HT-A9000`, firmware `001.441`).

- All verified TCP 33336 controls and settings: power, volume, mute, inputs, sound field,
  360 Spatial Sound Mapping, Vertical Surround Engine, Voice Enhancer, Voice Zoom + level,
  Night mode, IMAX Enhanced, A/V sync, dual mono, DRC, Auto Volume, bass/rear levels, HDMI
  CEC/passthrough/standby link/ARC, Bluetooth quality/mode, standby/update settings, device
  name, device identity, network diagnostics, diagnostics and External Control consent +
  best-effort revocation.
- Read-only HTTP 54545 management diagnostics in System › Network & diagnostics: connection
  type, internet status, Wi-Fi signal/SSID/security, IPv4/DHCP/gateway/DNS, IPv6, MAC
  addresses and AirPlay name/status.
- mDNS discovery with manual IP entry and user-initiated `/24` subnet scanning, saved-device
  auto-reconnect and mDNS unique-id IP healing.
- Material 3 Expressive adaptive UI (phone/foldable/tablet), original illustrations, motion
  language, TalkBack live announcements, 200% font support, dynamic color + Apricot Glaze
  option.
- Quick Settings popup sheet + toggle tiles and 2×2 / 4×1 Glance widget surfaces with warm
  cache.
- Signed local release build; Apache-2.0 licensed; third-party notices included.

Not in v1 (phase 2 / out of scope): Sony account or authenticated gRPC features, Sound
Field Optimization calibration, firmware flashing, TV control, BLE-only soundbar models,
and cloud services.
