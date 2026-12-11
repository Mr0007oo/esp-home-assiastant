# Stage 02D - Temporary Local Database and Redis Runtime

## Dependencies

- MySQL image: `mysql:latest` from the existing upstream Compose definition
- Redis image: `redis:8.0`
- MySQL bound only to `127.0.0.1:3306`
- Redis bound only to `127.0.0.1:6379`
- Database: `xiaozhi_esp32_server`
- Temporary credentials and test tokens: stored outside Git in
  `/home/codespace/.copilot/session-state/c4ad415f-c1ca-418c-8601-cbe6c4800d21/stage02d`

## Container Health

- `stage02d-mysql`: healthy
- `stage02d-redis`: healthy
- Database schema verification: present
- Redis ping: `PONG`

The temporary Compose file is outside the repository:
`/home/codespace/.copilot/session-state/c4ad415f-c1ca-418c-8601-cbe6c4800d21/stage02d/compose.yml`.

## Liquibase

Liquibase applied the existing 114-file migration chain successfully.
The API log reported `Update command completed successfully`, followed by
release of the change-log lock.

## Management API

- JDK: Temurin 21.0.13.1
- Port: `8002`
- Context path: `/xiaozhi`
- Startup: passed
- Tomcat status: started
- Admin application startup: passed

The OTA health route responded and reported only the expected missing
`server.websocket` configuration. It did not indicate a database or Redis failure.

## Authentication

All simulator endpoints require the existing Bearer token/OAuth filter.
Two temporary database users and bearer tokens were created only in the temporary
MySQL test data. No passwords or tokens were written to the repository or report.

Unauthenticated simulator requests correctly returned HTTP 200 with result code
401 and `未授权`.

## Simulator API Lifecycle

Both direct API calls and calls through the dashboard proxy passed:

- start: `simulated`, `idle`
- voice request: `listening`
- processing: `processing`
- speaking: deterministic simulated response
- playback complete: `listening`, lifecycle `completed`
- disconnect: `disconnected`
- disconnected request: rejected
- recovery: `simulated`
- recovered request: accepted
- error: `error` with deterministic message
- stop: `unavailable`, `idle`
- `physicalDevice=false` in every response

Two authenticated sessions were tested. Starting or stopping one session did not
change the other session's simulator state.

## Dashboard Runtime

- Development dashboard started at `http://localhost:8001/`.
- The dashboard root responded HTTP 200.
- The dashboard `/xiaozhi` proxy reached the running management API.
- Authenticated proxy calls exercised the complete simulator lifecycle.
- Unauthenticated proxy calls returned the existing 401 response.
- No browser automation executable was available, so visual interaction was not
  automated.

## Test Results

- Java `SimulatorServiceTest`: 5 passed.
- Dashboard contract tests: 13 passed.
- Dashboard unit tests: 84 passed.
- Dashboard production build: passed.
- Existing application asset-size warnings remain unchanged.

## Acceptance Status

Stage 02 runtime readiness is now sufficiently verified for continuation.
The complete lifecycle passed through both the management API and dashboard proxy.
Visual browser automation remains unautomated because no browser executable is
installed in this environment.

## Stop and Reuse

Stop application processes with normal process termination:

```sh
cd /workspaces/esp-home-assiastant/server/main/manager-api
# stop the previously started mvn spring-boot:run process

cd /workspaces/esp-home-assiastant/server/main/manager-web
# stop the previously started npm run serve process
```

Stop the temporary dependencies while preserving their data:

```sh
cd /home/codespace/.copilot/session-state/c4ad415f-c1ca-418c-8601-cbe6c4800d21/stage02d
docker compose -f compose.yml stop
```

Restart preserved dependencies:

```sh
cd /home/codespace/.copilot/session-state/c4ad415f-c1ca-418c-8601-cbe6c4800d21/stage02d
docker compose -f compose.yml start
```

Remove temporary data and containers:

```sh
cd /home/codespace/.copilot/session-state/c4ad415f-c1ca-418c-8601-cbe6c4800d21/stage02d
docker compose -f compose.yml down
rm -rf mysql-data
rm -f mysql-password test-tokens compose.yml
```
