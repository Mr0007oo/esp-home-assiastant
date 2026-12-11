# Stage 01B - Xiaozhi Application Foundation

## Upstream Source

- Project: Xiaozhi ESP32
- Repository: https://github.com/78/xiaozhi-esp32
- Imported commit: `c2b74ab904fb51523f62ff3268f2f90f8482bc72`
- Imported branch/ref: `main`
- Import purpose: application and firmware foundation

The repository currently imports the upstream source tree while retaining this
project's existing `README.md` and `checkpoints/STAGE_01_HARDWARE_REQUIREMENTS.md`.

## Imported Structure

The firmware import was subsequently relocated for clear separation:

- `firmware/main/` - Xiaozhi application, audio, protocol, board, display, and MCP source
- `firmware/partitions/` - partition tables
- `firmware/scripts/` - firmware build and release tooling
- `firmware/docs/` - upstream protocol and integration documentation
- `firmware/docker/` - upstream firmware-builder tooling
- `firmware/CMakeLists.txt` - ESP-IDF project definition
- `firmware/sdkconfig.defaults*` - target-specific SDK defaults
- `firmware/LICENSE` - upstream MIT license

## Scope and Safety

No private Wi-Fi credentials, API keys, OTA passwords, tokens, or personal
configuration were imported. No `.env` or credential file was present in the
imported upstream checkout. The existing hardware requirements remain the
source of truth: no physical GPIO, I2S, or ESPHome configuration has been
selected, and no flashing or hardware testing has been performed.

No upstream README was copied over the project README. Existing project
documentation is preserved.

## Validation Results

- Current branch: `main`
- Working tree was on `main` and initially contained only the existing
  untracked Stage 1 checkpoint.
- Upstream exact HEAD resolved to
  `c2b74ab904fb51523f62ff3268f2f90f8482bc72`.
- Python syntax compilation of `scripts/` and `docker/`: passed.
- `scripts/build.py --help`: passed.
- `scripts/build.py --list-boards --json`: passed and listed 197 board entries.
- ESP-IDF build was not run because `IDF_PATH` and `idf.py` are not initialized
  in the current environment.
- Ninja is not installed in the current environment.
