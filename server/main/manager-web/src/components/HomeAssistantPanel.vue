<template>
  <el-card class="ha-panel" shadow="never">
    <div slot="header" class="ha-header">
      <div>
        <el-tag type="warning">MOCK HOME ASSISTANT</el-tag>
        <strong>Smart-Home Mock Integration</strong>
      </div>
      <el-button v-if="state.connectionStatus !== 'CONNECTED'"
                 type="primary" size="small" @click="connectMock">
        Connect mock
      </el-button>
      <el-button v-else type="danger" size="small" @click="disconnect">
        Disconnect mock
      </el-button>
    </div>

    <div v-if="apiError" class="ha-error">{{ apiError }}</div>
    <el-row :gutter="16">
      <el-col :xs="24" :sm="12" :md="8">
        <div class="ha-field"><span>Connection</span>
          <el-tag :type="connectionTag">{{ state.connectionStatus || 'UNAVAILABLE' }}</el-tag>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <div class="ha-field"><span>Mode</span>
          <el-tag type="warning">{{ mockLabel }}</el-tag>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <div class="ha-field"><span>Real connection</span>
          <strong>{{ state.realConnection ? 'Yes' : 'No' }}</strong>
        </div>
      </el-col>
    </el-row>
    <p v-if="state.errorMessage" class="ha-error">{{ state.errorMessage }}</p>

    <div class="ha-content">
      <div class="ha-entities">
        <strong>Mock entities</strong>
        <el-table v-if="state.entities && state.entities.length" :data="state.entities" size="small">
          <el-table-column prop="entityId" label="Entity ID" />
          <el-table-column prop="name" label="Mock name" />
          <el-table-column prop="state" label="State" />
        </el-table>
        <p v-else>No mock entities available.</p>
      </div>
      <div class="ha-intent">
        <strong>Simulated smart-home intent</strong>
        <el-input v-model="intent" placeholder="Example: turn on light.mock_living_room" />
        <el-button type="success" size="small" :disabled="!canSubmitIntent" @click="submitIntent">
          Submit intent
        </el-button>
        <div v-if="state.lastIntent" class="ha-result">
          <strong>{{ state.lastIntent.status }}</strong>
          <p>{{ state.lastIntent.message }}</p>
          <p v-if="state.lastIntent.entity">
            {{ state.lastIntent.entity.entityId }}: {{ state.lastIntent.entity.state }}
          </p>
        </div>
      </div>
    </div>

    <div class="ha-actions">
      <el-button size="small" :disabled="state.connectionStatus !== 'CONNECTED'" @click="unavailable">
        Simulate unavailable
      </el-button>
      <el-button size="small" @click="simulateError">
        Simulate service error
      </el-button>
      <el-button type="primary" size="small" @click="recover">
        Recover
      </el-button>
    </div>
  </el-card>
</template>

<script>
import Api from '@/apis/api';
import {
  formatHomeAssistantApiError,
  isMockHomeAssistantState,
  normalizeHomeAssistantApiResponse,
} from '@/utils/homeAssistant.mjs';

const initialState = {
  mode: 'MOCK',
  connectionStatus: 'UNAVAILABLE',
  realConnection: false,
  errorMessage: 'Mock Home Assistant has not been connected',
  entities: [],
  lastIntent: null,
};

export default {
  name: 'HomeAssistantPanel',
  data() {
    return { state: { ...initialState }, intent: 'turn on light.mock_living_room', apiError: '' };
  },
  computed: {
    mockLabel() {
      return isMockHomeAssistantState(this.state) ? 'Mock data - not real Home Assistant' : 'Not real';
    },
    connectionTag() {
      if (this.state.connectionStatus === 'ERROR') return 'danger';
      if (this.state.connectionStatus === 'DISCONNECTED') return 'warning';
      if (this.state.connectionStatus === 'CONNECTED') return 'success';
      return 'info';
    },
    canSubmitIntent() {
      return this.state.connectionStatus === 'CONNECTED';
    },
  },
  mounted() { this.refresh(); },
  methods: {
    acceptResponse(response) {
      const state = normalizeHomeAssistantApiResponse(response);
      if (!isMockHomeAssistantState(state)) {
        throw new Error('The Home Assistant result was not identified as mock mode');
      }
      this.state = state;
      this.apiError = '';
      return state;
    },
    fail(error) { this.apiError = formatHomeAssistantApiError(error); },
    refresh() { Api.homeAssistant.getState(
      response => { try { this.acceptResponse(response); } catch (error) { this.fail(error); } },
      error => this.fail(error)); },
    connectMock() { Api.homeAssistant.connectMock(
      response => { try { this.acceptResponse(response); } catch (error) { this.fail(error); } },
      error => this.fail(error)); },
    disconnect() { Api.homeAssistant.disconnect(
      response => { try { this.acceptResponse(response); } catch (error) { this.fail(error); } },
      error => this.fail(error)); },
    unavailable() { Api.homeAssistant.unavailable(
      response => { try { this.acceptResponse(response); } catch (error) { this.fail(error); } },
      error => this.fail(error)); },
    recover() { Api.homeAssistant.recover(
      response => { try { this.acceptResponse(response); } catch (error) { this.fail(error); } },
      error => this.fail(error)); },
    simulateError() { Api.homeAssistant.error(
      response => { try { this.acceptResponse(response); } catch (error) { this.fail(error); } },
      error => this.fail(error)); },
    submitIntent() { Api.homeAssistant.submitIntent(
      this.intent,
      response => { try { this.acceptResponse(response); } catch (error) { this.fail(error); } },
      error => this.fail(error)); },
  },
};
</script>

<style scoped>
.ha-panel { margin-bottom: 16px; border: 2px dashed #409eff; background: #f3f8ff; }
.ha-header, .ha-actions, .ha-field { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.ha-header strong { margin-left: 8px; }
.ha-actions { justify-content: flex-start; flex-wrap: wrap; margin-top: 16px; }
.ha-field { min-height: 64px; flex-direction: column; align-items: flex-start; justify-content: center; padding: 8px 12px; background: #fff; border-radius: 4px; }
.ha-content { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 16px; }
.ha-entities, .ha-intent, .ha-result { padding: 12px; background: #fff; border-radius: 4px; }
.ha-intent .el-input { margin: 12px 0; }
.ha-result { margin-top: 12px; }
.ha-error { color: #f56c6c; margin: 8px 0; }
@media (max-width: 800px) { .ha-content { grid-template-columns: 1fr; } }
</style>
