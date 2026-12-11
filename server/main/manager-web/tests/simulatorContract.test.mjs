import test from 'node:test';
import assert from 'node:assert/strict';
import {
  formatSimulatorActivity,
  formatSimulatorConnectivity,
  isSimulatorState,
  normalizeSimulatorApiResponse,
  formatSimulatorApiError,
} from '../src/utils/simulator.mjs';

test('simulator connectivity labels are explicit and distinct', () => {
  assert.equal(formatSimulatorConnectivity('simulated'), 'Simulated');
  assert.equal(formatSimulatorConnectivity('disconnected'), 'Disconnected');
  assert.equal(formatSimulatorConnectivity('error'), 'Error');
  assert.equal(formatSimulatorConnectivity(undefined), 'Unavailable');
});

test('simulator activity labels cover the half-duplex lifecycle', () => {
  assert.equal(formatSimulatorActivity('idle'), 'Idle');
  assert.equal(formatSimulatorActivity('listening'), 'Listening');
  assert.equal(formatSimulatorActivity('processing'), 'Processing');
  assert.equal(formatSimulatorActivity('speaking'), 'Speaking');
});

test('API state is rejected unless it is explicitly non-physical', () => {
  assert.equal(isSimulatorState({ physicalDevice: false }), true);
  assert.equal(isSimulatorState({ physicalDevice: true }), false);
  assert.equal(isSimulatorState(null), false);
});

test('Fly-style wrapped API responses are normalized correctly', () => {
  const state = normalizeSimulatorApiResponse({
    data: {
      code: 0,
      msg: 'success',
      data: {
        simulationActive: true,
        physicalDevice: false,
        connectivity: 'simulated',
        activity: 'idle',
        requestLifecycle: 'started',
      },
    },
  });
  assert.equal(state.physicalDevice, false);
  assert.equal(state.connectivity, 'simulated');
});

test('nested API errors expose the backend rejection text', () => {
  assert.equal(
    formatSimulatorApiError({
      data: { code: 500, msg: 'Disconnected simulation cannot accept requests' },
    }),
    'Disconnected simulation cannot accept requests',
  );
});
