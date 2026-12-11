# Stage 06 - ESP32 Hardware Integration Preparation

## Status

**PREPARATION COMPLETE - NOT FLASH-READY**

This stage produces a technical and safety plan only. It does not activate GPIO
assignments, connect components, flash firmware, or claim that any microphone,
amplifier, speaker, Wi-Fi, or I2S test passed.

## Verified Component Information

### ESP32-WROOM-32

Espressif documents ESP32 as a 34-GPIO chip family member with Wi-Fi and
Bluetooth, two I2S peripherals, and DMA/capable I2S receiver/transmitter
channels. A "30-pin" ESP32 development board is a board/package designation,
not an Espressif module guarantee; the exact module, flash, and exposed-pin
layout must come from the board silkscreen and manufacturer schematic.

Sources:

- [ESP32 Datasheet](https://documentation.espressif.com/esp32_datasheet_en.pdf)
- [ESP-IDF GPIO Summary](https://docs.espressif.com/projects/esp-idf/en/stable/esp32/api-reference/peripherals/gpio.html)
- [ESP-IDF I2S Peripheral](https://docs.espressif.com/projects/esp-idf/en/stable/esp32/api-reference/peripherals/i2s.html)

Confirmed restrictions:

- GPIO6 through GPIO11 are normally connected to integrated flash and must not
  be used for external I/O.
- GPIO16 and GPIO17 may be unavailable on modules using PSRAM or alternate
  flash/PSRAM routing.
- GPIO34 through GPIO39 are input-only and lack internal pull-up/pull-down
  support.
- GPIO1 and GPIO3 are UART TX/RX.
- GPIO0, GPIO2, GPIO12, and GPIO15 are strapping or boot-sensitive pins.
- GPIO12 is also associated with JTAG and should be avoided.
- GPIO13 through GPIO15 are JTAG pins and are not preferred for general I/O
  until debug usage is confirmed.
- GPIO5 is a strapping pin and should be avoided.
- ADC2 pins should not be used for analog capture while Wi-Fi is active.

### INMP441

The INMP441 is a digital MEMS microphone with an I2S/TDM-compatible interface.
Its breakout commonly exposes:

- `VDD`
- `GND`
- `L/R`
- `WS`
- `SCK`
- `SD`

The exact breakout schematic must be verified before wiring. The part requires
a clean 3.3 V supply and decoupling; do not assume a different breakout has
the same VDD or logic-level treatment.

The `L/R` pin selects or determines the I2S channel mapping and must be tied
low or high exactly as the breakout documentation requires. It is unresolved
whether the project board should use left or right until the physical pin and
datasheet/breakout evidence are confirmed.

Sources:

- [INMP441 Manufacturer Datasheet](https://invensense.tdk.com/wp-content/uploads/2015/02/INMP441.pdf)
- [ESPHome I2S Microphone](https://esphome.io/components/microphone/i2s_audio/)

### MAX98357A

The MAX98357A is a mono Class-D I2S amplifier. Its breakout commonly exposes
BCLK, LRC/WS, DIN, GAIN_SLOT, SD, GND, VIN, and speaker terminals.

The amplifier's supply and speaker rating must be read from the exact breakout
datasheet. The IC is 2.5 V to 5.5 V supply capable, but that does not prove that
every breakout is safe to power from 5 V or that all boards expose 5 V and 3.3 V
logic correctly. Use 3.3 V only if the selected breakout explicitly supports it
and the exact gain/shutdown pin circuitry is verified.

Sources:

- [MAX98357A/MAX98357B Datasheet](https://www.analog.com/media/en/technical-documentation/data-sheets/max98357a-max98357b.pdf)
- [ESPHome I2S Speaker](https://esphome.io/components/speaker/i2s_audio/)

## Proposed GPIO Assignment

All assignments are **PROVISIONAL**. They are not active in firmware or flashing
configuration.

| Signal | Proposed ESP32 GPIO | Module pin | Direction | Confidence / reason | Concern |
|---|---:|---|---|---|---|
| Microphone BCLK/SCK | GPIO26 | INMP441 SCK | ESP32 output | Medium; DAC-capable RTC GPIO but not strapping/flash/JTAG | Confirm board pin and I2S clock compatibility |
| Shared LRCLK/WS | GPIO25 | INMP441 WS + MAX98357A LRC | ESP32 output | Medium; not flash/JTAG/strap | Same clock must feed both modules |
| Microphone serial data | GPIO32 | INMP441 SD | ESP32 input | Medium; ADC1 GPIO and safe I/O | Confirm physical level and input mapping |
| Amplifier serial data | GPIO33 | MAX98357A DIN | ESP32 output | Medium; ADC1 GPIO and safe I/O | Confirm breakout DIN logic level |
| Amplifier shutdown | GPIO27 or no GPIO | MAX98357A SD | ESP32 output or tie-high | Low; no verified schematic | Physical control behavior is unresolved |
| MAX98357A gain | No GPIO | GAIN_SLOT | Passive breakout setting | Low; exact breakout pin voltage/strap | Read schematic; do not guess gain state |
| INMP441 channel select | No GPIO | L/R | Tie low/high by breakout pin | Low; exact breakout circuit | Determines left/right channel |
| Amplifier BCLK | Shared GPIO26 | MAX98357A BCLK | ESP32 output | Medium | Must share exactly the same clock |
| Speaker | GPIO33 data plus common BCLK/WS | Speaker +/- | Passive audio | Low | Speaker impedance/polarity/rating unresolved |

Existing XiaoZhi generic breadboard config uses 25/26/32 for microphone and
33/14/27 for speaker. It must not be treated as confirmed for this board:
GPIO14 is JTAG-associated and the exact breakout/wiring is absent.

Avoided pins:

- GPIO0, GPIO2, GPIO5, GPIO12, GPIO15: strapping or boot-sensitive.
- GPIO6-11: flash.
- GPIO16-17: reserved flash/PSRAM risk.
- GPIO34-39: input-only.
- GPIO1/3: UART flashing/debug.
- GPIO12-15: JTAG/debug considerations.

Final GPIO approval requires the exact board revision and both breakout
schematics or measured pin documentation.

## Electrical Compatibility

### INMP441

- 3.3 V supply domain is preferred for this project.
- Confirm 3.3 V, GND, decoupling, and physical L/R tie from the exact breakout.
- Confirm logic/data voltage compatibility at ESP32 GPIO32.
- Do not connect VIN to 5 V unless the exact breakout documentation permits it.

### MAX98357A

- Confirm breakout VIN range and whether the board is 3.3 V-only or 5 V-rated.
- Confirm that ESP32 3.3 V logic is accepted on BCLK/LRC/DIN.
- Confirm SD shutdown behavior and gain pin voltage options.
- Confirm speaker impedance and power rating.
- Keep amplifier and board grounds common.
- Use separate decoupling as close to the breakout as practical.

## Half-Duplex Audio Architecture

Required state order:

`LISTEN -> CAPTURE -> PROCESS -> RESPONSE -> PLAYBACK -> LISTEN`

Rules:

- Microphone capture and speaker playback must not overlap.
- ESP32 and server must report an explicit listening state only after capture
  starts.
- Speaker playback must not start until processing and response generation
  complete.
- Listening resumes only after playback reports finished.
- No barge-in, no wake-time barge-in, and no unbounded microphone buffer.
- Short output responses are preferred.
- Disconnection, I2S setup failure, underrun, and timeout must return explicit
  error/recovery states.

The I2S clock and frame clock should be shared when both modules are physically
compatible and configured with the same sample rate, channel format, slot width,
and I2S mode. ESP32 I2S controllers support RX/TX simplex channels, and a shared
configuration is required for full duplex. This project deliberately chooses
simplex/half-duplex behavior rather than enabling capture and playback together.

## Firmware Selection

ESPHome is the preferred first approach because it provides ESP32 I2S
microphone/speaker components and Voice Assistant with Home Assistant.

ESPHome evidence:

- [I2S Audio component](https://esphome.io/components/i2s_audio/)
- [I2S Audio Microphone](https://esphome.io/components/microphone/i2s_audio/)
- [I2S Audio Speaker](https://esphome.io/components/speaker/i2s_audio/)
- [Voice Assistant](https://esphome.io/components/voice_assistant/)

ESPHome may support the hardware only after:

- ESP32 board target is identified.
- GPIO map is measured or verified.
- INMP441 channel/LR tie is confirmed.
- 16 kHz/16-bit result is verified through the actual ESPHome stream.
- MAX98357A sample, channel, and slot width compatibility is verified.
- No boot/flash/JTAG pin conflict remains.

XiaoZhi firmware is the fallback rather than the primary approach. It already
supports the existing server protocol and generic ESP32 board classes, including
simplex and duplex I2S board implementations. Reusing it requires:

- A new board directory/identity for this exact board and I2S hardware.
- Pin assignments in a custom `config.h`.
- Verification of the `NoAudioCodecSimplex` implementation and its expected
  16 kHz input/24 kHz output behavior.
- OTA/WebSocket configuration.
- A real-board build and I2S smoke test.

Do not overwrite the existing `bread-compact-esp32` board definition.

## Backend Connectivity Contract

The existing XiaoZhi firmware implementation sends OTA HTTP requests with:

- `Device-Id`
- optional `Client-Id`
- `Activation-Version`
- User-Agent and protocol capabilities

It opens the Xiaozhi WebSocket with:

- `Authorization` when configured
- `Protocol-Version`
- `Device-Id`
- `Client-Id`

The server contract is:

- OTA endpoint: `/xiaozhi/ota/`
- WebSocket: `ws://host:8000/xiaozhi/v1/`
- Management API context: `/xiaozhi`

The exact OTA URL, WebSocket URL, activation token, and server secret remain
runtime configuration. They must not be committed or embedded in flash configs.

The existing server retains device registration and activation authority. The
ESP32 must not bypass that path or move smart-home/Home Assistant/OpenClaw
execution into the firmware. Dashboard/provider/router authority remains on the
server.

## Safe Preparation Files

The following files are placeholders only:

- `firmware/hardware/ESP32_WROOM32_INMP441_MAX98357A.example.yaml`
- `firmware/hardware/check_hardware_preflight.py`
- `firmware/scripts/tests/test_hardware_preflight.py`

The YAML contains no active numeric GPIO assignments and must not be built or
flashed.

## Validation Results

- Placeholder preflight: passed.
- Placeholder unittest: passed.
- Firmware build script help: passed.
- Firmware board variant listing: passed; 197 variants listed.
- ESP-IDF build: not run; `IDF_PATH`/ESP-IDF is not initialized for a classic
  ESP32 build in the current environment.
- Focused Java Stage 02-04 regressions: 28 tests passed.
- Vue contract/unit tests: 22 contract tests and 84 unit tests passed.
- Vue production build: passed.
- Physical wiring, flashing, I2S capture, speaker playback, and Wi-Fi hardware
  tests: not performed.

## Validation

No ESP-IDF environment or physical ESP32 was used for flashing or wiring.

Run:

```sh
python3 firmware/hardware/check_hardware_preflight.py
python3 -m unittest firmware/scripts/tests/test_hardware_preflight.py -v
python3 firmware/scripts/build.py --help
python3 firmware/scripts/build.py --list-boards --json
```

Also run the existing software suites:

```sh
cd server/main/manager-api
mvn -B -Dtest=SimulatorServiceTest,HomeAssistantAdapterTest,OpenClawAdapterTest,UnifiedRequestRouterTest test

cd ../manager-web
npm test
npm run build
```

Physical validation is not claimed unless a later authorized session reports:

- board and breakout identity
- exact pin/schematic evidence
- board 3.3 V/5 V limits
- I2S sample/slot/channel test
- microphone recording test
- amplifier playback test
- no clipped or noisy shared clocks
- half-duplex listen/playback state test

## Unknowns Requiring Physical Inspection

- Exact ESP32 30-pin board revision and module flash/PSRAM type.
- Which physical header pin corresponds to each GPIO.
- INMP441 breakout L/R tie.
- INMP441 breakout supply and logic voltage.
- MAX98357A breakout supply, gain tie, shutdown tie, and speaker rating.
- Whether BCLK/LRCLK are 3.3 V-compatible and electrically shareable.
- Whether a 16 kHz mono 16-bit stream is produced/accepted by ESPHome or XiaoZhi.
- Whether separate or full-duplex I2S is required by the selected firmware.
- Whether the board's USB/UART/JTAG strapping pins conflict with the assignment.

## Exact Steps Before Wiring

1. Obtain the exact ESP32 board schematic or manufacturer pinout.
2. Obtain INMP441 and MAX98357A breakout schematics.
3. Complete an approved GPIO table with no boot/flash/JTAG conflicts.
4. Set a pinned ESPHome or XiaoZhi firmware version.
5. Add only placeholder-safe Wi-Fi/OTA/API secrets outside source control.
6. Perform a powered-away continuity and voltage review with adult supervision.
7. Supervise the physical wiring and first low-voltage test.
8. Test I2S and audio without flashing until the exact firmware configuration is
   approved.
