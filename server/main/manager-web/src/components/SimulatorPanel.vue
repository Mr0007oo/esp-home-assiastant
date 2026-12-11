<template>
  <el-card class="simulator-panel" shadow="never">
    <div slot="header" class="simulator-header">
      <div>
        <el-tag type="warning">SOFTWARE SIMULATION</el-tag>
        <strong>ESP32 Voice Simulator</strong>
      </div>
      <el-button v-if="!state.simulationActive" type="primary" size="small" @click="start">
        Start simulation
      </el-button>
      <el-button v-else type="danger" size="small" @click="stop">
        Stop simulation
      </el-button>
    </div>

    <div v-if="apiError" class="simulator-error">
      {{ apiError }}
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :sm="12" :md="8">
        <div class="simulator-field">
          <span>Device connectivity</span>
          <el-tag :type="connectivityTag">{{ connectivityLabel }}</el-tag>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <div class="simulator-field">
          <span>Assistant activity</span>
          <el-tag :type="activityTag">{{ activityLabel }}</el-tag>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <div class="simulator-field">
          <span>Request lifecycle</span>
          <strong>{{ state.requestLifecycle || 'stopped' }}</strong>
        </div>
      </el-col>
    </el-row>

    <div class="simulator-response">
      <strong>Last simulated response</strong>
      <p>{{ state.lastResponse || 'No response yet. This is not real STT, LLM, or TTS output.' }}</p>
      <p v-if="state.errorMessage" class="simulator-error">
        {{ state.errorMessage }}
      </p>
    </div>

    <div class="simulator-actions">
      <el-button
        type="success"
        size="small"
        :disabled="!state.simulationActive || requestRunning"
        @click="runRequest"
      >
        Trigger simulated voice request
      </el-button>
      <el-button size="small" :disabled="!state.simulationActive" @click="disconnect">
        Simulate connection loss
      </el-button>
      <el-button size="small" :disabled="!state.simulationActive" @click="recover">
        Recover connection
      </el-button>
      <el-button type="warning" size="small" :disabled="!state.simulationActive" @click="simulateError">
        Simulate service error
      </el-button>
    </div>
  </el-card>
</template>

<script>
import Api from '@/apis/api';
import {
  formatSimulatorActivity,
  formatSimulatorConnectivity,
  formatSimulatorApiError,
  normalizeSimulatorApiResponse,
} from '@/utils/simulator.mjs';

const initialState = {
  simulationActive: false,
  physicalDevice: false,
  connectivity: 'unavailable',
  activity: 'idle',
  requestLifecycle: 'stopped',
  lastResponse: null,
  errorMessage: null,
};

export default {
  name: 'SimulatorPanel',
  data() {
    return {
      state: { ...initialState },
      apiError: '',
      requestRunning: false,
      lifecycleTimers: [],
    };
  },
  computed: {
    connectivityLabel() {
      return formatSimulatorConnectivity(this.state.connectivity);
    },
    activityLabel() {
      return formatSimulatorActivity(this.state.activity);
    },
    connectivityTag() {
      if (this.state.connectivity === 'error') return 'danger';
      if (this.state.connectivity === 'disconnected') return 'warning';
      if (this.state.connectivity === 'simulated') return 'success';
      return 'info';
    },
    activityTag() {
      if (this.state.activity === 'speaking') return 'danger';
      if (this.state.activity === 'processing') return 'warning';
      if (this.state.activity === 'listening') return 'success';
      return 'info';
    },
  },
  mounted() {
    this.refresh();
  },
  beforeDestroy() {
    this.clearLifecycleTimers();
    this.requestRunning = false;
  },
  methods: {
    clearLifecycleTimers() {
      this.lifecycleTimers.forEach((timer) => window.clearTimeout(timer));
      this.lifecycleTimers = [];
    },
    scheduleLifecycle(callback, delay) {
      const timer = window.setTimeout(() => {
        this.lifecycleTimers = this.lifecycleTimers.filter((item) => item !== timer);
        callback();
      }, delay);
      this.lifecycleTimers.push(timer);
    },
    acceptResponse(response) {
      const state = normalizeSimulatorApiResponse(response);
      this.state = state;
      this.apiError = '';
      return state;
    },
    fail(error) {
      this.apiError = formatSimulatorApiError(error);
    },
    refresh() {
      Api.simulator.getState(
        (response) => {
          try { this.acceptResponse(response); } catch (error) { this.fail(error); }
        },
        (error) => this.fail(error),
      );
    },
    start() {
      Api.simulator.start(
        (response) => {
          try { this.acceptResponse(response); } catch (error) { this.fail(error); }
        },
        (error) => this.fail(error),
      );
    },
    stop() {
      this.clearLifecycleTimers();
      this.requestRunning = false;
      Api.simulator.stop(
        (response) => {
          try { this.acceptResponse(response); } catch (error) { this.fail(error); }
        },
        (error) => this.fail(error),
      );
    },
    disconnect() {
      this.clearLifecycleTimers();
      this.requestRunning = false;
      Api.simulator.disconnect(
        (response) => {
          try { this.acceptResponse(response); } catch (error) { this.fail(error); }
        },
        (error) => this.fail(error),
      );
    },
    recover() {
      this.clearLifecycleTimers();
      this.requestRunning = false;
      Api.simulator.recover(
        (response) => {
          try { this.acceptResponse(response); } catch (error) { this.fail(error); }
        },
        (error) => this.fail(error),
      );
    },
    simulateError() {
      this.clearLifecycleTimers();
      this.requestRunning = false;
      Api.simulator.error(
        (response) => {
          try { this.acceptResponse(response); } catch (error) { this.fail(error); }
        },
        (error) => this.fail(error),
      );
    },
    runRequest() {
      this.requestRunning = true;
      Api.simulator.startRequest(
        (response) => {
          try {
            this.acceptResponse(response);
            this.scheduleLifecycle(() => this.processing(), 500);
          } catch (error) {
            this.requestRunning = false;
            this.fail(error);
          }
        },
        (error) => {
          this.requestRunning = false;
          this.fail(error);
        },
      );
    },
    processing() {
      Api.simulator.processing(
        (response) => {
          try {
            this.acceptResponse(response);
            this.scheduleLifecycle(() => this.speaking(), 500);
          } catch (error) {
            this.requestRunning = false;
            this.fail(error);
          }
        },
        (error) => {
          this.requestRunning = false;
          this.fail(error);
        },
      );
    },
    speaking() {
      Api.simulator.speaking(
        (response) => {
          try {
            this.acceptResponse(response);
            this.scheduleLifecycle(() => this.completePlayback(), 700);
          } catch (error) {
            this.requestRunning = false;
            this.fail(error);
          }
        },
        (error) => {
          this.requestRunning = false;
          this.fail(error);
        },
      );
    },
    completePlayback() {
      Api.simulator.playbackComplete(
        (response) => {
          this.requestRunning = false;
          try { this.acceptResponse(response); } catch (error) { this.fail(error); }
        },
        (error) => {
          this.requestRunning = false;
          this.fail(error);
        },
      );
    },
  },
};
</script>

<style scoped>
.simulator-panel {
  margin-bottom: 16px;
  border: 2px dashed #e6a23c;
  background: #fffaf2;
}
.simulator-header,
.simulator-actions,
.simulator-field {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.simulator-header strong {
  margin-left: 8px;
}
.simulator-actions {
  justify-content: flex-start;
  flex-wrap: wrap;
  margin-top: 16px;
}
.simulator-field {
  min-height: 64px;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  padding: 8px 12px;
  background: #fff;
  border-radius: 4px;
}
.simulator-response {
  margin-top: 16px;
  padding: 12px;
  background: #fff;
  border-radius: 4px;
}
.simulator-error {
  color: #f56c6c;
  margin: 8px 0;
}
</style>
