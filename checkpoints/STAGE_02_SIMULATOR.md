# Stage 02 - Simulated ESP32 and Dashboard Integration

## Implementation

The simulator is isolated inside the existing management API. It is not registered
as a physical device, firmware connection, OTA device, or real Xiaozhi session.

### Backend

- State model: `server/main/manager-api/src/main/java/xiaozhi/modules/simulator/SimulatorState.java`
- Transition service: `server/main/manager-api/src/main/java/xiaozhi/modules/simulator/SimulatorService.java`
- REST controller: `server/main/manager-api/src/main/java/xiaozhi/modules/simulator/SimulatorController.java`
- Unit tests: `server/main/manager-api/src/test/java/xiaozhi/modules/simulator/SimulatorServiceTest.java`

The API context is `/xiaozhi`.

| Method | Route | Purpose |
|---|---|---|
| GET | `/xiaozhi/simulator` | Read simulator state |
| POST | `/xiaozhi/simulator/start` | Start software simulation |
| POST | `/xiaozhi/simulator/stop` | Stop simulation |
| POST | `/xiaozhi/simulator/request` | Begin listening |
| POST | `/xiaozhi/simulator/processing` | Transition to processing |
| POST | `/xiaozhi/simulator/speaking` | Transition to speaking with deterministic text |
| POST | `/xiaozhi/simulator/playback-complete` | Return to listening after playback |
| POST | `/xiaozhi/simulator/disconnect` | Simulate connection loss |
| POST | `/xiaozhi/simulator/recover` | Recover to the simulated state |
| POST | `/xiaozhi/simulator/error` | Enter error state |

All responses include `simulationActive`, `physicalDevice`, `connectivity`,
`activity`, `requestLifecycle`, `lastResponse`, and `errorMessage`.
Every response sets `physicalDevice` to `false`.

### Dashboard

- Existing route: `/device-management`
- Page: `server/main/manager-web/src/views/DeviceManagement.vue`
- Simulator panel: `server/main/manager-web/src/components/SimulatorPanel.vue`
- API client: `server/main/manager-web/src/apis/module/simulator.js`
- State labels: `server/main/manager-web/src/utils/simulator.mjs`
- Frontend contract test: `server/main/manager-web/tests/simulatorContract.test.mjs`

The panel is visually marked `SOFTWARE SIMULATION` and is separate from real
device rows. It supports start/stop, a timed listening-processing-speaking
cycle, connection loss, recovery, and error simulation.

## State Enforcement

- A request cannot begin while listening, processing, or speaking.
- Processing requires listening.
- Speaking requires processing.
- Playback completion requires speaking.
- Listening resumes only after playback completion.
- Disconnected and error states reject new requests.
- Recovery returns to `simulated` and `idle`.
- Stop returns to `unavailable` and `idle`.

## Validation

- Dashboard contract tests: 13 passed.
- Existing dashboard unit tests: 84 passed.
- Production dashboard build: passed.
- The build emitted existing asset-size and service-worker warnings.
- Java simulator tests were not executable with the available JDK 25:
  Maven/Lombok fails while compiling with `com.sun.tools.javac.code.TypeTag :: UNKNOWN`.
  A JDK 21 environment is required for the project toolchain.
- No dashboard service was started.
- No backend service was started.
- No physical hardware or firmware was contacted or flashed.

## Run Locally

The existing repository services and MySQL/Redis dependencies are required.
For the management API:

```sh
cd server/main/manager-api
mvn spring-boot:run
```

For the management dashboard:

```sh
cd server/main/manager-web
npm ci
npm run serve
```

Open the existing dashboard and navigate to `/device-management`.
Start the simulator from the `SOFTWARE SIMULATION` panel.

## Remaining Blockers

- Java tests require JDK 21.
- The management API and dashboard require the existing runtime database,
  Redis, authentication, and API configuration for a live local run.
- Full Java and live-service validation were not claimed in this milestone.
