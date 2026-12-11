# Stage 04 - OpenClaw Integration and Intelligent Request Routing

## Status

**ACCEPTED**

Stage 04 adds a mock OpenClaw provider and a deterministic unified router.
Existing Stage 02 simulator and Stage 03 mock Home Assistant behavior remain
functional.

## Architecture

- Home Assistant owns supported smart-home actions.
- OpenClaw owns general questions, reasoning, and research.
- `UnifiedRequestRouter` classifies requests and records provider selection.
- Failed providers are not silently bypassed or rerouted.
- No smart-home action is sent to OpenClaw.
- No general question is sent to the Home Assistant service path.

## Backend Files

OpenClaw:

- `server/main/manager-api/src/main/java/xiaozhi/modules/openclaw/OpenClawProvider.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/openclaw/MockOpenClawProvider.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/openclaw/OpenClawAdapter.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/openclaw/OpenClawController.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/openclaw/OpenClawState.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/openclaw/OpenClawRequest.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/openclaw/OpenClawResponse.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/openclaw/OpenClawGatewayConfig.java`

Routing:

- `server/main/manager-api/src/main/java/xiaozhi/modules/routing/UnifiedRequestRouter.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/routing/UnifiedRoutingController.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/routing/UnifiedRequest.java`
- `server/main/manager-api/src/main/java/xiaozhi/modules/routing/UnifiedRoutingResult.java`

Tests:

- `server/main/manager-api/src/test/java/xiaozhi/modules/openclaw/MockOpenClawProviderTest.java`
- `server/main/manager-api/src/test/java/xiaozhi/modules/openclaw/OpenClawAdapterTest.java`
- `server/main/manager-api/src/test/java/xiaozhi/modules/routing/UnifiedRequestRouterTest.java`

## Frontend Files

- `server/main/manager-web/src/apis/module/openClaw.js`
- `server/main/manager-web/src/apis/module/routing.js`
- `server/main/manager-web/src/utils/openClaw.mjs`
- `server/main/manager-web/src/components/OpenClawPanel.vue`
- `server/main/manager-web/tests/openClawContract.test.mjs`

The panel was added to the existing `/device-management` view alongside the
existing simulator and Home Assistant panels.

## API Contracts

OpenClaw base: `/xiaozhi/openclaw`

- `GET /` - mock OpenClaw state
- `POST /mock/connect` - connect mock
- `POST /disconnect` - disconnect mock
- `POST /unavailable` - enter unavailable state
- `POST /recover` - recover
- `POST /error` - arm mock service error
- `POST /timeout` - arm mock timeout
- `POST /requests` - submit mock OpenClaw request

Routing base: `/xiaozhi/routing`

- `POST /` - submit `{ "request": "..." }` and return:
  `submittedRequest`, `selectedProvider`, `routeReason`, `status`, `response`,
  and `errorMessage`.

## Routing Examples

- `turn on living room light` -> `HOME_ASSISTANT`
- `turn off supported switch` -> `HOME_ASSISTANT`
- `What is photosynthesis?` -> `OPENCLAW`
- `Explain a technical concept` -> `OPENCLAW`
- `Research a general topic` -> `OPENCLAW`
- `turn on imaginary.device` -> unsupported, no provider
- `turn on` -> clarification required

Provider failures return `provider_unavailable`, `timeout`, or `error`.
No fallback provider is used after a provider failure.

## Security

- All new REST routes remain under the existing OAuth2/Shiro protection.
- State is isolated by authenticated token/user session.
- Mock entities and responses are deterministic.
- OpenClaw state always identifies `MOCK` and `realConnection=false`.
- No gateway token is read or returned by API state.
- Future real configuration uses environment names:
  `OPENCLAW_GATEWAY_URL` and `OPENCLAW_GATEWAY_TOKEN`.
- No authorization header or credential is logged or returned.
- No arbitrary URL or tool execution is added.

## Tests

Backend:

```sh
mvn -B -Dtest=MockOpenClawProviderTest,OpenClawAdapterTest,UnifiedRequestRouterTest,MockHomeAssistantProviderTest,HomeAssistantAdapterTest,SimulatorServiceTest test
```

Result: 28 tests passed.

Frontend:

```sh
npm test
```

Result: 22 contract tests and 84 unit tests passed.

Production build:

```sh
npm run build
```

Result: passed with existing asset-size warnings.

Direct API verification passed for:

- Mock OpenClaw connection
- General request routing to OpenClaw
- Smart-home routing to Home Assistant
- Unsupported and ambiguous routing
- OpenClaw unavailable routing
- OpenClaw recovery

## Browser Verification

Chromium with Playwright verified `/device-management`:

- All three panels rendered
- Mock OpenClaw connected
- General question returned an OpenClaw mock response
- Smart-home request returned Home Assistant execution
- Unsupported request was rejected
- OpenClaw unavailable state was displayed
- Unified request showed `provider_unavailable`
- OpenClaw recovery returned a successful OpenClaw response
- Existing simulator and Home Assistant panels remained visible
- No browser console errors
- No failed browser network requests

Screenshots and results are outside Git in the Stage 04 session artifacts.

## Known Limitations

- OpenClaw is mock-only in this stage.
- No real gateway request is sent.
- No real OpenClaw credential or endpoint is configured.
- Mock responses are deterministic and clearly labeled.

## Real OpenClaw Requirements

Later real connectivity requires:

- `OPENCLAW_GATEWAY_URL`
- `OPENCLAW_GATEWAY_TOKEN`
- Gateway network reachability
- Timeout and response-contract verification
- Explicit real-mode health/auth checks

## Cleanup

- Temporary Stage 04 users/tokens are removed.
- Dashboard and management API stopped after browser verification.
- Repository build/dependency outputs removed.
- Temporary MySQL/Redis test state preserved.
- No physical hardware, firmware, flashing, or Stage 05 work was performed.
