# Tools

## `probe_bar9.py`

Small standard-library probe for the accountless TCP control plane (port 33336)
described in `docs/protocol/lan-tcp.md`. Works from any machine that can route to the
soundbar (including another VLAN/subnet).

```sh
# read-only probe of the everyday features
python3 tools/probe_bar9.py <soundbar-ip> --probe

# one-time bootstrap if External Control is off, then probe
python3 tools/probe_bar9.py <soundbar-ip> --enable-external-control --probe

# toggle a feature and watch notifications (from another terminal, change it in the app)
python3 tools/probe_bar9.py <soundbar-ip> --set audio.nightmode=on --listen 5
```

Notes:
- The tool sends the unauthenticated `set system.externalcontrol on` only when you pass
  `--enable-external-control` and the device reports it off. This is a persistent device
  setting (the same switch the official app exposes as *External Control*).
- Output can include your device name, IP, MAC or serial number. Redact before pasting
  anywhere public.
- Our probe verified the Bar 9 feature catalogue on 2026-12-18; see
  `docs/protocol/fixtures/tcp_feature_probe_bar9.json` for the supported/unsupported list.
