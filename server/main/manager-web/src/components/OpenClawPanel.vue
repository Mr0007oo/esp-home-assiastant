<template>
  <el-card class="openclaw-panel" shadow="never">
    <div slot="header" class="openclaw-header">
      <div>
        <el-tag type="warning">MOCK OPENCLAW</el-tag>
        <strong>OpenClaw Mock Integration</strong>
      </div>
      <el-button v-if="state.connectionStatus !== 'CONNECTED'" type="primary" size="small" @click="connectMock">
        Connect mock OpenClaw
      </el-button>
      <el-button v-else type="danger" size="small" @click="disconnect">
        Disconnect
      </el-button>
    </div>

    <div v-if="apiError" class="provider-error">{{ apiError }}</div>
    <el-row :gutter="16">
      <el-col :xs="24" :sm="8">
        <div class="provider-field"><span>Provider</span><strong>OpenClaw</strong></div>
      </el-col>
      <el-col :xs="24" :sm="8">
        <div class="provider-field"><span>Status</span>
          <el-tag :type="statusTag">{{ state.connectionStatus || 'UNAVAILABLE' }}</el-tag>
        </div>
      </el-col>
      <el-col :xs="24" :sm="8">
        <div class="provider-field"><span>Mode</span>
          <el-tag type="warning">{{ mockLabel }}</el-tag>
        </div>
      </el-col>
    </el-row>
    <p v-if="state.errorMessage" class="provider-error">{{ state.errorMessage }}</p>

    <div class="provider-content">
      <div class="provider-request">
        <strong>Unified request test</strong>
        <el-input v-model="unifiedRequest" placeholder="Enter a supported, general, or unsupported request" />
        <el-button type="success" size="small" :disabled="!unifiedRequest.trim()" @click="submitUnified">
          Submit unified request
        </el-button>
        <div v-if="routingResult" class="provider-result">
          <strong>{{ routingResult.selectedProvider }}</strong>
          <p>{{ routingResult.routeReason }}</p>
          <p>Status: {{ routingResult.status }}</p>
          <p v-if="routingResult.response">{{ routingResult.response }}</p>
          <p v-if="routingResult.errorMessage" class="provider-error">{{ routingResult.errorMessage }}</p>
        </div>
      </div>
      <div class="provider-request">
        <strong>Direct OpenClaw mock request</strong>
        <el-input v-model="openClawRequest" placeholder="Example: What is photosynthesis?" />
        <el-button type="success" size="small" :disabled="state.connectionStatus !== 'CONNECTED'"
                   @click="submitOpenClaw">
          Submit to OpenClaw
        </el-button>
        <div v-if="state.response" class="provider-result">
          <strong>Response</strong>
          <p>{{ state.response }}</p>
        </div>
      </div>
    </div>

    <div class="provider-actions">
      <el-button size="small" :disabled="state.connectionStatus !== 'CONNECTED'" @click="unavailable">
        Simulate unavailable
      </el-button>
      <el-button size="small" @click="simulateError">
        Simulate error
      </el-button>
      <el-button size="small" @click="simulateTimeout">
        Simulate timeout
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
  formatProviderError,
  isMockOpenClawState,
  normalizeApiResponse,
} from '@/utils/openClaw.mjs';

const initialState = {
  mode: 'MOCK',
  connectionStatus: 'UNAVAILABLE',
  realConnection: false,
  errorMessage: 'Mock OpenClaw has not been connected',
  submittedRequest: null,
  response: null,
};

export default {
  name: 'OpenClawPanel',
  data() {
    return {
      state: { ...initialState },
      routingResult: null,
      unifiedRequest: 'What is photosynthesis?',
      openClawRequest: 'What is photosynthesis?',
      apiError: '',
    };
  },
  computed: {
    mockLabel() {
      return isMockOpenClawState(this.state) ? 'Mock data - not real OpenClaw' : 'Not real';
    },
    statusTag() {
      if (this.state.connectionStatus === 'ERROR') return 'danger';
      if (this.state.connectionStatus === 'DISCONNECTED') return 'warning';
      if (this.state.connectionStatus === 'CONNECTED') return 'success';
      return 'info';
    },
  },
  mounted() { this.refresh(); },
  methods: {
    accept(response) {
      const state = normalizeApiResponse(response);
      if (!isMockOpenClawState(state)) throw new Error('OpenClaw state was not identified as mock');
      this.state = state;
      this.apiError = '';
    },
    fail(error) { this.apiError = formatProviderError(error); },
    refresh() {
      Api.openClaw.getState(
        response => { try { this.accept(response); } catch (error) { this.fail(error); } },
        error => this.fail(error));
    },
    connectMock() {
      Api.openClaw.connectMock(
        response => { try { this.accept(response); } catch (error) { this.fail(error); } },
        error => this.fail(error));
    },
    disconnect() {
      Api.openClaw.disconnect(
        response => { try { this.accept(response); } catch (error) { this.fail(error); } },
        error => this.fail(error));
    },
    unavailable() {
      Api.openClaw.unavailable(
        response => { try { this.accept(response); } catch (error) { this.fail(error); } },
        error => this.fail(error));
    },
    recover() {
      Api.openClaw.recover(
        response => { try { this.accept(response); } catch (error) { this.fail(error); } },
        error => this.fail(error));
    },
    simulateError() {
      Api.openClaw.error(
        response => { try { this.accept(response); } catch (error) { this.fail(error); } },
        error => this.fail(error));
    },
    simulateTimeout() {
      Api.openClaw.timeout(
        response => { try { this.accept(response); } catch (error) { this.fail(error); } },
        error => this.fail(error));
    },
    submitOpenClaw() {
      Api.openClaw.submitRequest(
        this.openClawRequest,
        response => { try { this.accept(response); } catch (error) { this.fail(error); } },
        error => this.fail(error));
    },
    submitUnified() {
      Api.routing.submitRequest(
        this.unifiedRequest,
        response => {
          try {
            const body = normalizeApiResponse(response);
            this.routingResult = body;
            this.apiError = '';
          } catch (error) { this.fail(error); }
        },
        error => this.fail(error));
    },
  },
};
</script>

<style scoped>
.openclaw-panel { margin-bottom: 16px; border: 2px dashed #9b59b6; background: #faf5ff; }
.openclaw-header, .provider-actions, .provider-field { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.openclaw-header strong { margin-left: 8px; }
.provider-actions { justify-content: flex-start; flex-wrap: wrap; margin-top: 16px; }
.provider-field { min-height: 64px; flex-direction: column; align-items: flex-start; justify-content: center; padding: 8px 12px; background: #fff; border-radius: 4px; }
.provider-content { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 16px; }
.provider-request, .provider-result { padding: 12px; background: #fff; border-radius: 4px; }
.provider-request .el-input { margin: 12px 0; }
.provider-result { margin-top: 12px; }
.provider-error { color: #f56c6c; margin: 8px 0; }
@media (max-width: 800px) { .provider-content { grid-template-columns: 1fr; } }
</style>
