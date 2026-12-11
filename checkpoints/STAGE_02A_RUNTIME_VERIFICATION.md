# Stage 02A - Simulator Runtime Verification

## Verification Findings

The implementation was reviewed and corrected before runtime verification:

- Simulator state is now isolated per authenticated token/user instead of being one
  application-wide state.
- The service and all state transitions remain synchronized.
- Invalid transitions return explicit API errors.
- Disconnection and error states reject voice requests.
- Stop resets to `unavailable`; recovery restores `simulated`.
- Stale dashboard lifecycle timers are cleared on stop, disconnect, recovery,
  error, and component destruction.
- The UI retains an explicit `SOFTWARE SIMULATION` label and
  `physicalDevice=false` validation.

## Files Changed During Verification

- `server/main/manager-api/src/main/java/xiaozhi/modules/simulator/SimulatorService.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/simulator/SimulatorController.java`
- `server/main/manager-api/src/test/java/xiaozhi/modules/simulator/SimulatorServiceTest.java`
- `server/main/manager-web/src/components/SimulatorPanel.vue`

## Runtime Results

### Java

- JDK 21 was not available.
- JDK 25 was the only detected Java runtime.
- `mvn -B -Dtest=SimulatorServiceTest test` was attempted twice across Stage 02
  and Stage 02A.
- It remains blocked before tests execute:
  `com.sun.tools.javac.code.TypeTag :: UNKNOWN` from the JDK 25/Lombok toolchain.

### Management API

- The management API did not start.
- It could not compile under JDK 25.
- JDK 21 and the project-compatible Java toolchain are missing.
- MySQL and Redis containers were not running.
- The documented API port `8002` was unavailable.

### Dashboard

- The Vue dashboard development server started successfully at
  `http://localhost:8001/`.
- The dashboard root returned HTTP 200.
- The existing `/device-management` direct URL returned HTTP 404 in the
  development server; normal Vue navigation uses this route through the client
  application/router.
- The `/xiaozhi/simulator` proxy was tested and returned HTTP 500 from the
  dashboard proxy because `127.0.0.1:8002` refused the connection.
- A start request through the dashboard proxy returned the same backend
  unavailable result.

The dashboard therefore started and displayed honest backend-unavailable behavior,
but the complete simulator lifecycle could not execute through the API.

## Test Results

- Dashboard contract tests: 13 passed.
- Dashboard unit tests: 84 passed.
- Dashboard production build: passed.
- Dashboard development server: started successfully.
- Java simulator tests: blocked.
- Complete API lifecycle: blocked by management API startup.
- Browser interaction with the simulator: not claimed.

## API Requests Tested

- `GET http://127.0.0.1:8001/xiaozhi/simulator`
- `POST http://127.0.0.1:8001/xiaozhi/simulator/start`

Both correctly reached the dashboard proxy and failed because the management API
was not listening on port 8002. No fake success result was returned.

## Acceptance

**BLOCKED**

The frontend compiles and tests, but Stage 02 is not accepted until the
management API starts under JDK 21 and the complete lifecycle can be exercised
through the actual API and dashboard.

## Required Local Instructions

Install JDK 21, MySQL, and Redis or use the existing Docker Compose
configuration. Provide the required `MYSQL_PASSWORD` environment value.
Do not copy credentials into the repository.

```sh
cd server/main/manager-api
JAVA_HOME=/path/to/jdk-21 mvn spring-boot:run
```

In another terminal:

```sh
cd server/main/manager-web
npm ci
npm run serve
```

Open `http://localhost:8001/`, authenticate, navigate to Device Management,
and use the `SOFTWARE SIMULATION` panel.
