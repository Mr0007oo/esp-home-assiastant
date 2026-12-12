#!/usr/bin/env python3
"""Install and smoke-test the pinned Silero VAD model in the server image."""

from __future__ import annotations

import argparse
import asyncio
import hashlib
import os
import socket
import sys
import time
from collections import deque
from pathlib import Path
from types import SimpleNamespace
from urllib.request import urlopen

ROOT = Path(__file__).resolve().parents[1]
MODEL_PATH = (
    ROOT
    / "models"
    / "snakers4_silero-vad"
    / "src"
    / "silero_vad"
    / "data"
    / "silero_vad.onnx"
)
UPSTREAM_COMMIT = "5cd7945676eb32225748052e2e6a0580e4686a08"
MODEL_URL = (
    "https://raw.githubusercontent.com/snakers4/silero-vad/"
    f"{UPSTREAM_COMMIT}/src/silero_vad/data/silero_vad.onnx"
)
MODEL_SHA256 = "1a153a22f4509e292a94e67d6f9b85e8deb25b4988682b7e174c65279d8788e3"


def install_model() -> None:
    with urlopen(MODEL_URL, timeout=60) as response:
        model = response.read()
    if not model:
        raise RuntimeError(f"Downloaded empty Silero VAD model from {MODEL_URL}")
    actual_sha256 = hashlib.sha256(model).hexdigest()
    if actual_sha256 != MODEL_SHA256:
        raise RuntimeError(
            f"Silero VAD model checksum mismatch: expected {MODEL_SHA256}, "
            f"received {actual_sha256}"
        )
    MODEL_PATH.parent.mkdir(parents=True, exist_ok=True)
    MODEL_PATH.write_bytes(model)


def verify_image() -> None:
    if not MODEL_PATH.is_file() or MODEL_PATH.stat().st_size == 0:
        raise RuntimeError(f"Required Silero VAD model is missing or empty: {MODEL_PATH}")
    actual_sha256 = hashlib.sha256(MODEL_PATH.read_bytes()).hexdigest()
    if actual_sha256 != MODEL_SHA256:
        raise RuntimeError(
            f"Silero VAD model checksum mismatch: expected {MODEL_SHA256}, "
            f"received {actual_sha256}"
        )

    os.chdir(ROOT)
    sys.path.insert(0, str(ROOT))
    config_path = ROOT / "data" / ".config.yaml"
    config_path.parent.mkdir(parents=True, exist_ok=True)
    created_config = not config_path.exists()
    if created_config:
        config_path.write_text(
            "log:\n  log_dir: /dev\n  log_file: 'null'\n", encoding="utf-8"
        )

    try:
        import numpy as np
        import yaml

        from core.providers.vad.base import VADProviderBase
        from core.websocket_server import WebSocketServer
        import app

        # This follows the voice server's WebSocketServer initialization path
        # without initializing unrelated ASR/LLM providers or making API calls.
        config = yaml.safe_load((ROOT / "config.yaml").read_text(encoding="utf-8"))
        config["selected_module"] = {"VAD": "SileroVAD"}
        config["VAD"]["SileroVAD"]["model_dir"] = str(MODEL_PATH.parents[3])
        config["server"]["auth_key"] = "image-validation-only"
        config["server"]["ip"] = "127.0.0.1"
        config["server"]["port"] = _unused_port()
        config["server"]["http_port"] = _unused_port()
        server = WebSocketServer(config)
        vad = server._vad
        if not isinstance(vad, VADProviderBase):
            raise RuntimeError("Voice server did not initialize the Silero VAD provider")

        input_names = {item.name for item in vad.session.get_inputs()}
        if input_names != {"input", "state", "sr"}:
            raise RuntimeError(f"Unexpected Silero ONNX inputs: {sorted(input_names)}")

        connection = SimpleNamespace(
            client_listen_mode="auto",
            client_audio_buffer=bytearray(),
            client_voice_window=deque(maxlen=5),
            client_have_voice=False,
            vad_last_voice_time=0,
            client_voice_stop=False,
            last_is_voice=False,
        )
        result = vad.is_vad(connection, np.zeros(512, dtype=np.int16).tobytes())
        if not isinstance(result, bool):
            raise RuntimeError("Silero VAD inference did not return a boolean result")

        async def load_test_config():
            return config

        app.load_config = load_test_config
        asyncio.run(_verify_app_startup(app, config))
    finally:
        if created_config:
            config_path.unlink()

    print(
        "Silero VAD image validation: PASS "
        f"(sha256={actual_sha256}, provider initialized, 16 kHz PCM inference passed)"
    )


def _unused_port() -> int:
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        return sock.getsockname()[1]


def _can_connect(port: int) -> bool:
    try:
        with socket.create_connection(("127.0.0.1", port), timeout=0.25):
            return True
    except OSError:
        return False


async def _verify_app_startup(app_module, config: dict) -> None:
    task = asyncio.create_task(app_module.main())
    deadline = time.monotonic() + 10
    try:
        while time.monotonic() < deadline:
            if task.done():
                await task
                raise RuntimeError("Voice server exited before opening listeners")
            if _can_connect(config["server"]["port"]) and _can_connect(
                config["server"]["http_port"]
            ):
                print(
                    "Voice server startup validation: PASS "
                    "(VAD initialized; WebSocket and HTTP listeners opened)"
                )
                return
            await asyncio.sleep(0.1)
        raise RuntimeError("Voice server listeners did not open within 10 seconds")
    finally:
        if not task.done():
            task.cancel()
            try:
                await task
            except asyncio.CancelledError:
                pass


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--download",
        action="store_true",
        help="download the pinned upstream model before verification",
    )
    args = parser.parse_args()
    if args.download:
        install_model()
    verify_image()


if __name__ == "__main__":
    main()
