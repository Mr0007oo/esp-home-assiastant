# esp-home-assiastant

A software-first ESP32 voice-assistant project that combines the imported Xiaozhi
firmware and server applications with a simulated ESP32, mock Home Assistant,
mock OpenClaw, and unified request routing.

## Repository layout

- `firmware/` - imported Xiaozhi ESP32 firmware source and build tooling
- `server/` - imported Xiaozhi voice backend, management API, and Vue dashboard
- `checkpoints/` - implementation, verification, hardware, and deployment records
- `scripts/codespace-cleanup.sh` - safe local cleanup utility

## Current status

Stages 01-05 software work is implemented and recorded. Stage 06 is hardware
preparation only: no GPIO assignments are active, no firmware is flash-ready,
and no physical microphone, amplifier, wiring, Wi-Fi, or audio test has passed.

Home Assistant and OpenClaw integrations are mock integrations unless real
credentials and external services have been configured and verified separately.

## Running local software checks

```sh
python3 scripts/validate-docker-publishing.py
python3 firmware/hardware/check_hardware_preflight.py

cd server/main/manager-api
mvn -B -Dtest=SimulatorServiceTest,MockHomeAssistantProviderTest,HomeAssistantAdapterTest,MockOpenClawProviderTest,OpenClawAdapterTest,UnifiedRequestRouterTest test

cd ../manager-web
npm ci
npm test
npm run build
```

Docker publishing is build-only or release/manual gated. Required secrets are
`DOCKERHUB_USERNAME` and `DOCKERHUB_TOKEN`; no credentials are stored in source.

## Hardware gate

Physical wiring and flashing require the exact ESP32 board pinout and exact
INMP441 and MAX98357A breakout schematics. The proposed GPIO table in
`checkpoints/STAGE_06_HARDWARE_INTEGRATION_PREPARATION.md` is provisional.
The ESP32 `EN`/`CHIP_PU` pin is the whole-chip reset pin and is not a
TTS-only stop control.
