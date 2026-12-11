# Stage 01 - ESP32 Voice Assistant Hardware Requirements

## Project Status

The repository currently contains [README.md](../README.md) and this requirements document. No dashboard, backend source, API routes, dependency manifest, test configuration, or ESPHome configuration is present in the repository. No ESPHome version, framework, or wiring map has been selected.

Physical wiring and flashing are deferred. The GPIO and I2S evidence below remains required before firmware configuration or hardware testing, but it does not block software development.

## Confirmed Stage Requirements

- Board: generic ESP32-WROOM-32, 30-pin board
- Microphone: INMP441 external I2S microphone
- Amplifier/speaker: MAX98357A external I2S amplifier and speaker
- ESPHome Voice Assistant using the Home Assistant Assist pipeline
- Operating mode: half-duplex only
- Audio format: mono, 16 kHz, 16-bit
- Streaming: disabled for the initial firmware
- Secrets: Wi-Fi and Home Assistant credentials must remain in ESPHome secrets, never in committed YAML or logs

## Verified I2S Information Still Required

The following exact connections must be confirmed from the physical board or an existing schematic:

| Function | Required confirmation |
|---|---|
| ESP32 3.3 V and GND | Which power and ground pins connect to the INMP441 and MAX98357A |
| INMP441 SCK | ESP32 GPIO number for I2S serial clock (BCLK) |
| INMP441 WS | ESP32 GPIO number for I2S word-select/left-right clock |
| INMP441 SD | ESP32 GPIO number receiving microphone data |
| INMP441 L/R | Whether L/R is tied low or high and the resulting I2S channel |
| INMP441 VDD | Confirmed 3.3 V connection and decoupling |
| MAX98357A BCLK | ESP32 GPIO number for I2S serial clock |
| MAX98357A LRC | ESP32 GPIO number for I2S word-select/left-right clock |
| MAX98357A DIN | ESP32 GPIO number transmitting audio data |
| MAX98357A gain | Gain pin configuration and whether it is tied high, low, or floating |
| MAX98357A SD | Shutdown pin connection or ESP32 GPIO if it is externally controlled |
| Speaker | Speaker voltage/current limits and two-wire polarity |
| Shared I2S clock | Whether the microphone and amplifier share compatible BCLK and LRCLK signals |

Also confirm that the selected ESP32 pins are not required for boot strapping, USB/UART, flash, or another reserved function.

## INMP441 Slot/Channel Evidence Needed

The first configuration must not assume a microphone channel or I2S slot format. Before generating YAML, provide evidence for all of the following:

- The installed ESPHome/ESP-IDF I2S API and whether it supports separate I2S microphone and speaker devices
- The ESPHome INMP441 channel or `left/right` setting used by the project
- Whether the INMP441 `L/R` pin is grounded or held high
- The I2S slot mode, slot width, and channel/slot mapping
- Confirmation that the ESPHome microphone publishes a mono, 16 kHz, 16-bit stream
- Confirmation that the selected ESPHome speaker accepts or outputs mono, 16 kHz, 16-bit audio

## Missing Firmware Inputs

- ESPHome YAML filename and device name
- ESPHome version to pin
- ESP32 Arduino/ESP-IDF framework choice
- Wi-Fi secret names and values, kept outside source control
- API encryption key or a project convention for generated ESPHome keys
- OTA password or project convention
- Home Assistant ESPHome API connection details
- Verified GPIO assignment table

## Hardware Gate (Deferred)

No firmware YAML or build has been produced because the physical pin assignments and I2S evidence are absent. Do not treat firmware as flash-ready until these are confirmed.

## Software-First Investigation Findings

Repository inspection found no existing dashboard or backend implementation to extend. There are consequently no existing routes, API endpoints, services, dependencies, or tests to reuse or accurately map in this checkout. Do not create a replacement frontend or duplicate backend under the assumption that one is absent elsewhere; first establish whether the application source is stored in another repository or workspace.

## Proposed Simulated-Device Boundary

When the existing backend source is available, implement the simulated ESP32 as a backend service/adapter consumed through the existing API and dashboard patterns. Keep simulation clearly marked and separate from any live ESPHome connection. The simulator must not claim Home Assistant or OpenClaw connectivity.

Expose these device states with explicit meanings:

| State | Meaning |
|---|---|
| `simulated` | Local simulator is active; no physical ESP32 connection is asserted |
| `connected` | A real device connection has been established and verified |
| `disconnected` | A previously connected device has lost its connection |
| `unavailable` | Device status cannot currently be determined or the device has not been provisioned |
| `error` | An explicit device or integration failure has been reported |

Represent assistant activity separately from connectivity: `idle`, `listening`, `processing`, and `speaking`. A response completes back to `listening` only after playback is reported finished, preserving half-duplex behavior. Do not report simulated activity as live microphone capture or speaker playback.

## Required Simulator Scenarios

1. Start in `simulated`; begin a request and transition `listening` → `processing` → `speaking` → `listening` after response playback completes.
2. Complete a response and expose a distinct completed-response result without remaining in `speaking`.
3. Simulate connection loss from `connected` and transition to `disconnected`; stop accepting live-device events while disconnected.
4. Recover from `disconnected` to `connected`; allow a new request and verify normal half-duplex progression.
5. Surface a reported integration/device failure as `error` with a useful, non-secret diagnostic.
6. Represent an uninitialized or unknown device as `unavailable`, not as connected or simulated.

## Staged Implementation Plan

1. **Locate the application source and conventions.** Identify the authoritative dashboard/backend workspace, existing route/API patterns, service boundaries, dependencies, and test commands. If this repository is intended to contain them, agree on the minimal application foundation before creating it.
2. **Add the simulated-device backend contract.** Implement state and event transitions behind the existing backend architecture. Add focused unit tests for the simulator scenarios; no Home Assistant, OpenClaw, or hardware connection is claimed at this stage.
3. **Expose simulation in the existing dashboard.** Reuse current screens, API clients, and styling. Show simulation status and activity distinctly, and provide only the interaction needed to exercise a request/response cycle.
4. **Integrate Home Assistant.** Add a separately configured adapter for entity state and smart-home actions, keeping execution and entity ownership in Home Assistant. Test unavailable credentials/service and error paths without logging secrets; report connected only after a successful check.
5. **Integrate OpenClaw.** Add an adapter for general questions and complex tasks through the existing backend boundary. Keep failures explicit and verify service connectivity before reporting it as connected.
6. **Run end-to-end software tests.** Exercise dashboard → backend → simulator and then the Home Assistant/OpenClaw adapters with controlled test doubles or test services. Confirm half-duplex ordering, recovery, honest status labels, and no secret leakage.
7. **Return to hardware only after software verification.** Confirm the GPIO/I2S evidence in this document, then establish a pinned ESPHome configuration and perform hardware tests. No physical configuration or flashing is part of the current task.

## First Implementation Milestone

**Milestone 1: Locate and map the authoritative dashboard/backend source.** It is the smallest safe prerequisite because this repository currently has no application code to extend; implementing a simulator now would force an invented API or a duplicate app.

Acceptance tests for this milestone:

- The authoritative dashboard and backend source locations are identified, or the project owner confirms that this repository is intended to receive a new minimal application foundation.
- Existing dashboard routes, backend API endpoints, service modules, dependency manifests, and test commands are recorded from those sources.
- The simulator integration point is chosen from existing conventions; no second frontend or duplicate API is introduced.
- No live credentials are added, no integrations are claimed connected, and no hardware is configured or flashed.

After this milestone, implement the simulator contract and its focused transition tests as the first code change.
