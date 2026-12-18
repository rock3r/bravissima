#!/usr/bin/env python3
"""Accountless LAN probe for Sony BRAVIA Theatre soundbars (TCP 33336 JSON).

Clean-room reference tool for the protocol described in docs/protocol/lan-tcp.md.
Standard library only. Does not contact Sony cloud services.

Examples:
    python3 tools/probe_bar9.py 192.0.2.10
    python3 tools/probe_bar9.py 192.0.2.10 --enable-external-control --probe
    python3 tools/probe_bar9.py 192.0.2.10 --set audio.nightmode=on --listen 5

Values printed may include identifiers from your own device; do not paste raw output into
public issues without redacting IP/MAC/serial/SSID/device name.
"""

from __future__ import annotations

import argparse
import json
import socket
import sys
import time
from typing import Any

DEFAULT_FEATURES = [
    "main.power",
    "main.volumestep",
    "main.mute",
    "main.input",
    "main.bassstep",
    "main.rearvolumestep",
    "audio.soundfield",
    "audio.360ssm",
    "audio.virtualizer",
    "audio.voiceenhancer",
    "audio.nightmode",
    "audio.voicezoom3",
    "audio.voicezoom3step",
    "audio.imaxmode",
    "audio.avsync",
    "audio.dualmono",
    "audio.drangecomp",
    "audio.aav",
    "hdmi.cec",
    "hdmi.passthrough",
    "hdmi.standbylink",
    "hdmi.audioreturnchannel",
    "bluetooth.connectionquality",
    "system.autostandby",
    "system.netbtstandby",
    "system.autoupdate",
    "system.externalcontrol",
    "system.modeltype",
    "system.version",
    "network.mode",
]

# Values that some firmwares accept as numeric JSON values rather than strings.
NUMERIC_FEATURES = {
    "main.volumestep",
    "main.bassstep",
    "main.rearvolumestep",
    "audio.avsync",
    "audio.voicezoom3step",
}


class JsonStream:
    """Incrementally decodes concatenated JSON objects from a byte stream.

    The device does not delimit objects by newlines (they can arrive adjacent, partial or
    coalesced), so we buffer text and decode complete JSON values by position.
    """

    MAX_BUFFER = 64 * 1024

    def __init__(self) -> None:
        self._text = ""
        self._decoder = json.JSONDecoder()

    def feed(self, data: bytes) -> list[dict[str, Any]]:
        self._text += data.decode("utf-8", errors="replace")
        if len(self._text) > self.MAX_BUFFER:
            self._text = self._text[-self.MAX_BUFFER :]
        out: list[dict[str, Any]] = []
        while True:
            stripped = self._text.lstrip()
            if not stripped:
                self._text = ""
                break
            try:
                obj, end = self._decoder.raw_decode(stripped)
            except json.JSONDecodeError:
                self._text = stripped
                break
            self._text = stripped[end:]
            if isinstance(obj, dict):
                out.append(obj)
        return out


class BarClient:
    def __init__(self, host: str, port: int = 33336, timeout: float = 3.0) -> None:
        self.sock = socket.create_connection((host, port), timeout=timeout)
        self.sock.settimeout(0.25)
        self.stream = JsonStream()
        self._next_id = 0

    def close(self) -> None:
        try:
            self.sock.close()
        except OSError:
            pass

    def _send(self, payload: dict[str, Any]) -> None:
        self.sock.sendall((json.dumps(payload) + "\n").encode("utf-8"))

    def read_available(self, idle: float = 0.35) -> list[dict[str, Any]]:
        objects: list[dict[str, Any]] = []
        deadline = time.monotonic() + idle
        while time.monotonic() < deadline:
            try:
                chunk = self.sock.recv(65536)
            except socket.timeout:
                if objects:
                    break
                deadline = min(deadline, time.monotonic() + 0.05)
                continue
            if not chunk:
                break
            objects.extend(self.stream.feed(chunk))
            deadline = time.monotonic() + idle
        return objects

    def request(
        self, kind: str, feature: str, value: str | None = None, timeout: float = 2.0
    ) -> dict[str, Any] | None:
        self._next_id += 1
        req_id = self._next_id
        payload: dict[str, Any] = {"id": req_id, "type": kind, "feature": feature}
        if kind == "set":
            if value is None:
                raise ValueError("set requires a value")
            if feature in NUMERIC_FEATURES:
                try:
                    payload["value"] = int(value)
                except ValueError:
                    payload["value"] = value
            else:
                payload["value"] = value
        self._send(payload)
        end = time.monotonic() + timeout
        pending: list[dict[str, Any]] = []
        while time.monotonic() < end:
            for obj in self.read_available(idle=0.2):
                if obj.get("type") == "result" and obj.get("id") == req_id:
                    return obj
                pending.append(obj)
            # Keep notifications short-lived; print them as they arrive.
            for obj in pending:
                if obj.get("type") == "notify":
                    print(f"  notify {obj.get('feature')} = {obj.get('value')}")
            pending.clear()
        return None

    def get(self, feature: str) -> str | None:
        result = self.request("get", feature)
        return None if result is None else result.get("value")

    def set(self, feature: str, value: str) -> str | None:
        result = self.request("set", feature, value)
        return None if result is None else result.get("value")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("host", help="soundbar IPv4/hostname")
    parser.add_argument("--port", type=int, default=33336)
    parser.add_argument(
        "--enable-external-control",
        action="store_true",
        help="if External Control is off, set system.externalcontrol=on (unauthenticated)",
    )
    parser.add_argument(
        "--probe",
        action="store_true",
        help="get every feature in the catalogue and print values",
    )
    parser.add_argument(
        "--set",
        action="append",
        default=[],
        metavar="FEATURE=VALUE",
        help="set a feature (repeatable), e.g. --set audio.nightmode=on",
    )
    parser.add_argument(
        "--listen",
        type=float,
        default=0.0,
        metavar="SECONDS",
        help="listen for notifications for N seconds after actions",
    )
    args = parser.parse_args(argv)

    client = BarClient(args.host, args.port)
    try:
        state = client.get("system.externalcontrol")
        print(f"system.externalcontrol = {state!r}")
        if args.enable_external_control and state == "off":
            ack = client.set("system.externalcontrol", "on")
            check = client.get("system.externalcontrol")
            print(f"enable external control -> ack={ack!r}, now={check!r}")
        elif state != "on" and (args.probe or args.set):
            print(
                "External Control is not confirmed on. Re-run with "
                "--enable-external-control if you want this tool to turn it on.",
                file=sys.stderr,
            )

        if args.probe:
            for feature in DEFAULT_FEATURES:
                value = client.get(feature)
                print(f"{feature:32s} {value if value is not None else '<no reply>'}")

        for assignment in args.set:
            if "=" not in assignment:
                print(f"invalid --set {assignment!r}; expected FEATURE=VALUE", file=sys.stderr)
                return 2
            feature, value = assignment.split("=", 1)
            result = client.set(feature, value)
            print(f"set {feature}={value} -> {result!r}")

        if args.listen > 0:
            print(f"listening for notifications for {args.listen:.1f}s ...")
            end = time.monotonic() + args.listen
            while time.monotonic() < end:
                for obj in client.read_available(idle=0.2):
                    if obj.get("type") == "notify":
                        print(f"  notify {obj.get('feature')} = {obj.get('value')}")
        return 0
    except OSError as err:
        print(f"connection error: {err}", file=sys.stderr)
        return 1
    finally:
        client.close()


if __name__ == "__main__":
    raise SystemExit(main())
