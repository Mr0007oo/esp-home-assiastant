# Stage 01C - Xiaozhi Firmware and Server Foundations

## Repository State

The repository remains on `main`. The firmware and server applications are
kept in separate roots:

- `firmware/` - ESP32 firmware from `78/xiaozhi-esp32`
- `server/` - server and management dashboard from `xinnan-tech/xiaozhi-esp32-server`
- `checkpoints/` - project decisions and implementation records
- `README.md` - project overview, preserved from the existing repository

## Firmware Foundation

- Repository: https://github.com/78/xiaozhi-esp32
- Imported commit: `c2b74ab904fb51523f62ff3268f2f90f8482bc72`
- License: MIT
- License file: `firmware/LICENSE`
- Main build file: `firmware/CMakeLists.txt`
- ESP-IDF source entry: `firmware/main/main.cc`
- Board definitions: `firmware/main/boards/`
- Build tooling: `firmware/scripts/build.py`
- Tests: `firmware/scripts/tests/`

The firmware import contains source, board definitions, assets, partitions,
build scripts, and documentation. It does not include generated build outputs,
managed components, or Python caches.

## Server Foundation

- Repository: https://github.com/xinnan-tech/xiaozhi-esp32-server
- Imported commit: `f7374a34765c994c5532e5b4141bb34117f19967`
- License: MIT
- License file: `server/LICENSE`

### Voice Backend

- Location: `server/main/xiaozhi-server/`
- Entry point: `server/main/xiaozhi-server/app.py`
- HTTP/WebSocket implementation: `server/main/xiaozhi-server/core/http_server.py`
  and `server/main/xiaozhi-server/core/websocket_server.py`
- Configuration template: `server/main/xiaozhi-server/config.yaml`
- Python dependencies: `server/main/xiaozhi-server/requirements.txt`
- Python test configuration: `server/main/xiaozhi-server/pyproject.toml`
- Test command: `cd server/main/xiaozhi-server && python -m pytest -x -q`

The voice backend exposes OTA/HTTP and WebSocket paths and contains ASR, LLM,
TTS, MCP tool, memory, and plugin/provider integration.

### Management Dashboard

- Location: `server/main/manager-web/`
- Entry point: `server/main/manager-web/src/main.js`
- Vue root component: `server/main/manager-web/src/App.vue`
- Router: `server/main/manager-web/src/router/`
- Dependencies: `server/main/manager-web/package.json`
- Test command: `cd server/main/manager-web && npm ci --no-audit --no-fund && npm test`

### Management API

- Location: `server/main/manager-api/`
- Entry point: `server/main/manager-api/src/main/java/xiaozhi/AdminApplication.java`
- Maven definition: `server/main/manager-api/pom.xml`
- Spring context: `server/main/manager-api/src/main/resources/application.yml`
- Development context: `server/main/manager-api/src/main/resources/application-dev.yml`
- Test command: `cd server/main/manager-api && mvn -B test`

The API uses controllers under
`server/main/manager-api/src/main/java/xiaozhi/modules/`.
Device management is implemented by `DeviceController`; OTA activation and
version checks are implemented by `OTAController`.

## Existing API and Device Patterns

The management API context path is `/xiaozhi`.

Key existing routes include:

- `/xiaozhi/device/register` - generate a registration captcha for a MAC address
- `/xiaozhi/device/bind/{agentId}/{deviceCode}` - bind a registered device
- `/xiaozhi/device/bind/{agentId}` - list or check bound-device data
- `/xiaozhi/device/unbind` - remove a device binding
- `/xiaozhi/device/update/{id}` - update device information
- `/xiaozhi/device/manual-add` - manually add a device
- `/xiaozhi/device/tools/list/{deviceId}` - list device MCP tools
- `/xiaozhi/device/tools/call/{deviceId}` - call a device MCP tool
- `/xiaozhi/ota/` - OTA version and activation checks
- `/xiaozhi/doc.html` - Knife4j/SpringDoc API documentation

The server already provides device registration, activation, binding,
unbinding, update, address-book, online-state, OTA, and MCP tool management.
It also provides WebSocket, HTTP OTA, MQTT gateway, and UDP gateway patterns.
These existing capabilities must be reused rather than duplicated.

## Credential and Artifact Safety

No upstream `.git` directory was imported. Upstream runtime credential files
and generated environment variants were excluded. The imported configuration
redacts the upstream example QWeather key and development database credentials
with `CHANGEME` or environment-variable placeholders.

No real credentials, personal configuration, local database password,
API key, token, or private key was knowingly imported. Generated
`node_modules`, Maven `target`, Python caches, and build caches are excluded.

## Validation Results

- Current branch: `main`
- Firmware Python source compilation: passed
- Firmware build-script help: passed
- Firmware board listing: passed; 197 board variants listed
- Management-web contract tests: 10 passed
- Management-web unit tests: 84 passed
- Management-web combined result: 94 tests passed
- Python server source compilation: passed, with upstream return-in-finally
  and invalid-escape syntax warnings
- Python pytest setup: first attempt lacked `pytest`; after installing
  pytest/pytest-asyncio, collection stopped because `loguru` is not installed
- Java management API test attempt: blocked by the available JDK 25 and
  upstream/JDK 21-compatible Lombok toolchain mismatch
- ESP-IDF firmware build: not run; ESP-IDF is not initialized
- Dashboard started/running: not tested or claimed
- Backend started/running: not tested or claimed
- Physical hardware: not flashed or tested

The Python and Java attempts were each limited to focused environment retries.
The server runtime dependencies were not fully installed, and no service was
started. The Vue dashboard dependencies were installed and tested, then removed
with generated caches.

## Exact Next Milestone

Integrate a first server-controlled simulated-device or firmware adapter only
after the existing server conventions are selected for implementation.
The next code milestone is to map the existing device registration and OTA
activation APIs to the project simulator contract, preserving the device
lifecycle and half-duplex states defined in
`checkpoints/STAGE_01_HARDWARE_REQUIREMENTS.md`.

No duplicate frontend or backend should be created.
