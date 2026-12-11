#!/usr/bin/env python3
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parent
TEMPLATE = ROOT / "ESP32_WROOM32_INMP441_MAX98357A.example.yaml"
CHECKPOINT = ROOT.parent.parent / "checkpoints" / "STAGE_06_HARDWARE_INTEGRATION_PREPARATION.md"


def fail(message: str) -> int:
    print(f"hardware-preflight: FAIL - {message}")
    return 1


def main() -> int:
    if not TEMPLATE.is_file():
        return fail("placeholder template is missing")

    text = TEMPLATE.read_text(encoding="utf-8")
    if "PLACEHOLDER-ONLY" not in text:
        return fail("placeholder-only safety marker is missing")
    if "CHANGEME" not in text:
        return fail("credential or board placeholders are missing")

    active_yaml = "\n".join(
        line for line in text.splitlines()
        if line.strip() and not line.lstrip().startswith("#")
    )
    active_numeric_pins = re.findall(r"(?<!\w)GPIO(?:_NUM_)?\s*([0-9]+)", active_yaml)
    if active_numeric_pins:
        return fail("numeric GPIO assignment found in placeholder template")

    secret_lines = [
        line.strip()
        for line in text.splitlines()
        if "!secret" in line
    ]
    if len(secret_lines) != 4:
        return fail("expected Wi-Fi SSID/password, API key, and OTA password secret placeholders")

    if not CHECKPOINT.is_file():
        return fail("Stage 06 hardware checkpoint is missing")

    print("hardware-preflight: PASS - placeholder template contains no active numeric GPIOs")
    return 0


if __name__ == "__main__":
    sys.exit(main())
