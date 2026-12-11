import test from 'node:test';
import assert from 'node:assert/strict';
import {
  formatProviderError,
  isMockOpenClawState,
  normalizeApiResponse,
} from '../src/utils/openClaw.mjs';

test('OpenClaw state is mock and never real', () => {
  assert.equal(isMockOpenClawState({
    mode: 'MOCK',
    realConnection: false,
  }), true);
  assert.equal(isMockOpenClawState({
    mode: 'REAL',
    realConnection: true,
  }), false);
});

test('OpenClaw wrapped API state is normalized', () => {
  const state = normalizeApiResponse({
    data: {
      code: 0,
      data: {
        mode: 'MOCK',
        realConnection: false,
        connectionStatus: 'CONNECTED',
        response: 'MOCK: answer',
      },
    },
  });
  assert.equal(state.connectionStatus, 'CONNECTED');
  assert.equal(state.response, 'MOCK: answer');
});

test('unavailable and timeout errors remain visible', () => {
  assert.equal(formatProviderError({
    data: { msg: 'Mock OpenClaw is unavailable' },
  }), 'Mock OpenClaw is unavailable');
  assert.equal(formatProviderError({
    msg: 'Mock OpenClaw request timed out',
  }), 'Mock OpenClaw request timed out');
});

test('routing result shape preserves provider selection', () => {
  const result = normalizeApiResponse({
    data: {
      code: 0,
      data: {
        selectedProvider: 'HOME_ASSISTANT',
        status: 'executed',
        response: 'Mock service executed',
      },
    },
  });
  assert.equal(result.selectedProvider, 'HOME_ASSISTANT');
  assert.equal(result.status, 'executed');
});
