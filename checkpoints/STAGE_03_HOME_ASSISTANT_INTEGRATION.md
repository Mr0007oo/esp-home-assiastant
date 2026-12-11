# Stage 03 - Simulated Home Assistant Integration

## Status

**ACCEPTED**

The existing ESP32 software simulator is integrated with a mock Home Assistant
adapter through the existing management API and `/device-management` Vue route.
The mock is explicitly labeled and never reports real Home Assistant or physical
device connectivity.

## Architecture and Boundary

The integration is placed in the management API:

- Simulator lifecycle remains in `modules/simulator`
- Home Assistant provider logic is in `modules/homeassistant`
- `HomeAssistantAdapter` owns per-session mock state and intent routing
- `MockHomeAssistantProvider` exposes deterministic mock entities and service calls
- `HomeAssistantController` exposes authenticated REST API routes
- `HomeAssistantPanel.vue` renders status and intent controls on the existing
  `/device-management` page

The existing Xiaozhi Python Home Assistant plugin uses native `hass_get_state`
and `hass_set_state` service concepts. Stage 03 mirrors that service boundary
without changing physical firmware or adding OpenClaw.

## Files Added

- `server/main/manager-api/src/main/java/xiaozhi/modules/homeassistant/HomeAssistantEntity.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/homeassistant/HomeAssistantIntentResult.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/homeassistant/HomeAssistantState.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/homeassistant/HomeAssistantProvider.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/homeassistant/MockHomeAssistantProvider.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/homeassistant/HomeAssistantAdapter.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/homeassistant/HomeAssistantController.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/homeassistant/HomeAssistantIntentRequest.java`
- `server/main/manager-api/src/test/java/xiaozhi/modules/homeassistant/MockHomeAssistantProviderTest.java`
- `server/main/manager-api/src/test/java/xiaozhi/modules/homeassistant/HomeAssistantAdapterTest.java`
- `server/main/manager-web/src/apis/module/homeAssistant.js`
- `server/main/manager-web/src/utils/homeAssistant.mjs`
- `server/main/manager-web/src/components/HomeAssistantPanel.vue`
- `server/main/manager-web/tests/homeAssistantContract.test.mjs`

## Files Modified

- `server/main/manager-web/src/apis/api.js`
- `server/main/manager-web/src/views/DeviceManagement.vue`

## API Contracts

Base path: `/xiaozhi/homeassistant`

- `GET /` - session Home Assistant state
- `POST /mock/connect` - connect mock mode
- `POST /disconnect` - disconnect mock
- `POST /unavailable` - enter unavailable state
- `POST /recover` - recover mock mode
- `POST /error` - arm a deterministic service failure
- `POST /error/recover` - recover after a service failure
- `GET /entities` - discover mock entities
- `GET /entities/{entityId}` - retrieve mock entity state
- `POST /intents` - submit a smart-home intent

All authenticated simulator/Home Assistant routes remain protected by the existing
OAuth2/Shiro filter. No credentials or authorization headers are exposed to
frontend state or result objects.

## Mock Data

The mock provider exposes only explicitly named mock entities:

- `light.mock_living_room`
- `switch.mock_fan`
- `climate.mock_thermostat`

Supported examples:

- `turn on light.mock_living_room`
- `turn off light.mock_living_room`
- `turn on switch.mock_fan`
- `turn off switch.mock_fan`
- `set temperature 22`

The mock service result updates only mock provider state. It does not connect
to or change a real Home Assistant installation.

Unsupported or ambiguous requests are returned with
`status=unsupported` or `clarification_required`. General questions and
complex reasoning are explicitly reserved for Stage 04/OpenClaw.

## Security and Isolation

- Mock mode always sets `realConnection=false`.
- The frontend rejects state that is not explicitly mock mode.
- Mock entities and provider state are created per authenticated session key.
- Existing OAuth/Bearer authentication remains required.
- Home Assistant credentials are not added to source, browser state, logs,
  screenshots, or checkpoint files.
- Mock service failures are deterministic and explicit.

## Testing

Java focused tests:

```sh
mvn -B -Dtest=MockHomeAssistantProviderTest,HomeAssistantAdapterTest,SimulatorServiceTest test
```

Result: 16 tests passed.

Frontend tests:

```sh
npm test
```

Result: 18 contract tests and 84 unit tests passed.

Production frontend build:

```sh
npm run build
```

Result: passed with existing asset-size warnings.

Direct API verification passed for:

- authentication enforcement
- mock connect
- entity discovery
- supported intent execution
- unsupported intent rejection
- unavailable state
- recovery
- service-error state and recovery
- session isolation

## Browser Verification

Tool: Chromium with Playwright.

Verified in `/device-management`:

- Mock panel rendered
- Mock entities displayed
- Mock mode and `Real connection: No` displayed
- Mock connect worked
- Supported intent executed
- Unsupported/general intent was rejected with a future OpenClaw message
- Unavailable state hid entity/service availability
- Submit control was disabled while unavailable
- Recovery restored connected mock state
- Service error and recovery states rendered
- No browser console errors
- No failed browser requests

Browser evidence is outside Git in the Stage 03 session artifacts.

## Real Home Assistant Requirements

A later real integration would require:

- A real Home Assistant base URL
- A real long-lived access token supplied through secret/environment configuration
- Network access to Home Assistant
- A configured real entity allowlist
- Safe native intent-to-service mapping
- A real connection health check
- Explicit real-connect verification

No real credentials or real entity configuration were used in Stage 03.

## Cleanup and Limitations

- Temporary browser and API authentication was removed.
- Dashboard and management API processes were stopped.
- Repository build output and dependencies were cleaned.
- Temporary MySQL/Redis containers and useful test state remain available.
- No firmware, GPIO, hardware, flashing, Home Assistant live instance,
  OpenClaw, or paid service was used.
