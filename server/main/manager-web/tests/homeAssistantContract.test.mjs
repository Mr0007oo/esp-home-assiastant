import test from 'node:test';
import assert from 'node:assert/strict';
import {
  formatHomeAssistantApiError,
  isMockHomeAssistantState,
  normalizeHomeAssistantApiResponse,
} from '../src/utils/homeAssistant.mjs';

test('mock Home Assistant state is never identified as real', () => {
  assert.equal(isMockHomeAssistantState({
    mode: 'MOCK',
    realConnection: false,
  }), true);
  assert.equal(isMockHomeAssistantState({
    mode: 'REAL',
    realConnection: true,
  }), false);
});

test('mock entity state response is normalized', () => {
  const state = normalizeHomeAssistantApiResponse({
    data: {
      code: 0,
      data: {
        mode: 'MOCK',
        realConnection: false,
        connectionStatus: 'CONNECTED',
        entities: [],
      },
    },
  });
  assert.equal(state.connectionStatus, 'CONNECTED');
  assert.equal(state.realConnection, false);
});

test('Home Assistant API errors remain visible', () => {
  assert.equal(formatHomeAssistantApiError({
    data: { msg: 'Mock Home Assistant is unavailable' },
  }), 'Mock Home Assistant is unavailable');
});
