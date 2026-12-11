# Stage 02E - Dashboard Browser Acceptance

## Browser Tool

- Browser: Chromium 140
- Automation: Playwright 1.55.0
- Playwright package and browser runtime were installed outside the repository.
- Dashboard URL: `http://localhost:8001/#/device-management`
- Temporary authentication: database-backed bearer token created outside Git
  and removed after testing.

## UI Results

All interactions passed:

1. Dashboard loaded on `/device-management`.
2. `SOFTWARE SIMULATION` label and `ESP32 Voice Simulator` panel rendered.
3. `Unavailable`/`Idle` state was shown before start.
4. Start changed connectivity to `Simulated` and activity to `Idle`.
5. Voice request displayed `Listening`.
6. The timed request displayed `Processing`, then `Speaking`.
7. Playback completion returned activity to `Listening` with lifecycle
   `completed`.
8. Connection-loss control displayed `Disconnected` and `Idle`.
9. A request while disconnected was rejected with:
   `Simulator action rejected: Disconnected simulation cannot accept requests`.
10. Recovery returned connectivity to `Simulated`.
11. A recovered request returned to `Listening`.
12. Error control displayed connectivity `Error` and the deterministic service
    error message.
13. Stop returned the panel to `Unavailable`, `Idle`, and `stopped`.
14. Every state identified `physicalDevice=false`.

No console errors or failed network requests were recorded during the final run.

## Frontend Fixes

The browser test found and the implementation fixed two integration issues:

- The existing Fly request wrapper returns `{ data: { code, data } }`; the
  panel now unwraps and validates that response shape.
- Nested API rejection objects now expose the backend `msg` text in the panel.

No unrelated dashboard pages or production dependencies were changed.

## Files Changed

- `server/main/manager-web/src/utils/simulator.mjs`
- `server/main/manager-web/src/components/SimulatorPanel.vue`
- `server/main/manager-web/tests/simulatorContract.test.mjs`
- `checkpoints/STAGE_02E_BROWSER_ACCEPTANCE.md`

## Test Evidence

Temporary artifacts outside Git:

- `.../stage02e/artifacts/device-management.png`
- `.../stage02e/artifacts/device-management-final.png`
- `.../stage02e/artifacts/results.json`

The final UI screenshot shows a stopped simulator clearly marked as
`SOFTWARE SIMULATION`.

## Test Counts

- Playwright browser lifecycle: passed
- Frontend contract tests: 15 passed
- Frontend unit tests: 84 passed
- Production dashboard build: passed
- Java simulator tests: previously passed 5/5
- Console errors: none
- Failed browser requests: none

## Cleanup

- Dashboard stopped.
- Management API stopped.
- Temporary database users and bearer tokens removed.
- Temporary auth token file removed.
- Repository node modules, dashboard dist output, and Maven target output removed.
- MySQL and Redis remain running on loopback ports for useful test state.

## Acceptance

**ACCEPTED**

Stage 02 is accepted based on a real Chromium browser session plus the running
management API, MySQL, Redis, deterministic lifecycle, session isolation,
disconnected rejection, recovery, error display, and stop behavior.
