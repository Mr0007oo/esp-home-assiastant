# Final Physical Test Readiness

## Overall Status

**SOFTWARE IMPLEMENTATION ACCEPTED; PHYSICAL TESTING BLOCKED**

The repository contains software, firmware source, Docker configuration,
workflows, tests, and project checkpoints. It does not contain an exact
verified board pinout or flash-ready physical-device configuration.

## Implemented Software

- ESP32/Xiaozhi firmware foundation in `firmware/`
- Xiaozhi voice server, management API, and Vue dashboard in `server/`
- Software ESP32 simulator
- Mock Home Assistant adapter and dashboard controls
- Mock OpenClaw adapter and unified request router
- Authenticated management API and per-session provider isolation
- Docker publishing workflow
- Docker build-verification workflow
- Cleanup, Dockerfile, and hardware preflight tooling

Mock functionality is not represented as real Home Assistant, OpenClaw,
microphone, speaker, or ESP32 connectivity.

## Verified Test Results

- Focused Java integration suites: 28 tests passed
- Front complete Java suite: 262 tests executed, 261 passed, 1 existing
  test-context error
- Existing failing test:
  `SharedMcpCatalogServiceTest.unauthorizedRoleCannotProbeAConfiguredService`
- Exact failure: `SpringContextUtils.applicationContext` is null inside a
  direct unit test that invokes `MessageUtils`
- Vue contract tests: 22 passed
- Vue unit tests: 84 passed
- Vue production build: passed
- Python hardware preflight unittest: 1 passed
- Hardware placeholder preflight: passed
- Docker publishing validator: passed
- Docker build-verification validator: passed
- Docker Compose validation: passed
- Dockerfile syntax checks: passed
- Browser E2E: passed for simulator, mock Home Assistant, mock OpenClaw,
  and unified routing
- GitHub-hosted Docker builds: not run

## Hardware Compatibility Evidence

Known from credible documentation:

- ESP32-WROOM-32/ESP32 class exposes 34 GPIO pins and two I2S peripherals.
- GPIO6-11 are normally flash-related and must not be used.
- GPIO16-17 may be unavailable when PSRAM or alternate board routing is used.
- GPIO34-39 are input-only.
- GPIO1/3 are UART TX/RX.
- GPIO0/2/5/12/15 are boot/strapping or JTAG/strapping-sensitive.
- INMP441 is an I2S MEMS microphone with `VDD`, `GND`, `L/R`, `WS`, `SCK`,
  and `SD` breakout pins.
- MAX98357A is a mono I2S amplifier whose breakout supply, gain, SD, and
  speaker circuitry vary by board.

Exact unresolved items:

- Generic 30-pin board revision and physical GPIO header mapping
- Exact ESP32 module flash/PSRAM model
- INMP441 breakout schematic and `L/R` tie
- INMP441 supply and logic voltage
- MAX98357A breakout VIN range
- MAX98357A gain and SD pin circuitry
- Speaker impedance and voltage/power limit
- Speaker polarity
- Shared BCLK/LRCLK compatibility and exact slot/channel mapping
- Confirmed mono/16 kHz/16-bit ESPHome stream behavior
- Confirmed XiaoZhi 16 kHz input/24 kHz output behavior

No exact GPIO configuration is active.

## Firmware Status

- ESPHome is the preferred approach but no pinned ESPHome version or active
  ESPHome YAML exists.
- `firmware/hardware/ESP32_WROOM32_INMP441_MAX98357A.example.yaml` contains
  placeholders only and must not be flashed.
- XiaoZhi firmware remains the fallback and would require a new board identity
  and verified `config.h`.
- No ESP-IDF firmware build was completed.
- No flash, serial, I2S, microphone, speaker, or Wi-Fi hardware test passed.

## Real-Device Backend Integration

The existing XiaoZhi firmware already contains OTA and WebSocket device-facing
contracts:

- OTA endpoint: `/xiaozhi/ota/`
- OTA headers: `Device-Id`, optional `Client-Id`, activation/protocol metadata
- WebSocket: `ws://host:8000/xiaozhi/v1/`
- WebSocket headers: optional authorization, protocol version, device ID,
  and client ID

The real-device path still requires:

- A verified ESP32 board configuration
- Device provisioning/activation credentials
- A reachable OTA and WebSocket server
- A tested reconnection path
- Real audio capture and playback transport verification

Home Assistant, OpenClaw, and the unified router remain software boundaries.
They must not be falsely represented as executing on the ESP32 itself.

## Supervised First-Test Checklist

Before all wiring:

- Use a disconnected, unpowered board and modules.
- Obtain the exact board pinout and breakout schematics.
- Verify the board supply and USB/serial setup.
- Verify INMP441 3.3 V, GND, `L/R`, `SCK`, `WS`, and `SD` pin labels.
- Verify MAX98357A supply, GND, BCLK, LRC, DIN, SD, gain, VIN, and speaker pins.
- Confirm the exact speaker impedance/polarity and amplifier limits.
- Confirm every I2S and power wire against the schematic, not a generic example.
- Verify that no EN reset, GPIO0, flash, UART, JTAG, boot, or strapping conflict
  exists.
- Inspect all connections visually and check continuity/shorts with power off.
- Keep the board away from mains voltage.
- Use an adult-supervised low-voltage test setup.

Initial power:

- Apply power only after the off-power inspection is complete.
- Verify 3.3 V/ground with a meter if available.
- Check for unexpected heat, reset loops, or smoke.
- Do not touch or move wiring while powered.

Firmware:

- Flash only after the GPIO table and secrets are independently reviewed.
- Monitor serial logs without exposing credentials.
- Verify Wi-Fi and OTA/WebSocket startup.
- Verify device registration and activation.
- Verify no boot or flash pin conflict appears.

Audio:

- Test microphone input at low volume first.
- Confirm channel/L/R mapping.
- Test speaker output at low volume first.
- Confirm half-duplex capture and playback do not overlap.
- Verify playback-complete returns the device to listening.
- Test disconnect/reconnect and repeatable recovery.

Shutdown:

- Stop audio and disconnect power.
- Remove or alter wiring only after power is disconnected.
- Record serial errors and exact tested revision.

## Repository Push Readiness

**READY FOR INITIAL COMMIT/PUSH ONLY AFTER USER AUTHORIZATION**

Source imports, checkpoints, Docker workflows, scripts, and documentation exist.
All content is untracked in the current Git state because no commit has been
created; that is intentional under the no-commit restriction. The user must
authorize staging and the first push.

No credentials or private runtime files were identified. Root `.gitignore`
now protects local environment, key, database, build, and cache artifacts.

## Separate Verdicts

1. **Repository push readiness:** READY AFTER USER AUTHORIZATION; no commit/push
   was performed.
2. **Software regression readiness:** READY - focused suites and frontend build
   pass; complete Java suite has one documented unrelated test-context error.
3. **Firmware build readiness:** BLOCKED - ESP-IDF environment and exact board
   hardware evidence are missing.
4. **Physical wiring readiness:** BLOCKED - exact board and breakout
   documentation, GPIO review, and wiring authorization are missing.
5. **First supervised hardware-test readiness:** BLOCKED until wiring and
   firmware gates are complete.
6. **Production deployment readiness:** BLOCKED - no real infrastructure,
   credentials, real integrations, or deployment evidence.

## Information the User Must Supply

- Exact ESP32 30-pin board model/revision and manufacturer pinout
- Exact INMP441 breakout revision/schematic and `L/R` wiring
- Exact MAX98357A breakout revision/schematic
- Breakout supply voltage, gain, SD/shutdown, and speaker rating
- Approved GPIO table
- ESPHome version/framework choice
- Local Wi-Fi and Home Assistant secrets, supplied only through secret files
- OTA/WebSocket server URLs and authorization convention
- Adult-supervised authorization for a low-voltage first test
