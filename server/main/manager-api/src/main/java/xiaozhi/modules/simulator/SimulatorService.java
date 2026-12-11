package xiaozhi.modules.simulator;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class SimulatorService {
    private static final String DEFAULT_SESSION = "__unassigned_simulator_session__";
    private static final String DETERMINISTIC_RESPONSE =
            "Simulated voice response: this request completed locally and did not use STT, LLM, or TTS.";

    private final Map<String, SimulatorState> states = new ConcurrentHashMap<>();

    public SimulatorService() {
        states.put(DEFAULT_SESSION, unavailableState());
    }

    public synchronized SimulatorState snapshot() {
        return snapshot(DEFAULT_SESSION);
    }

    public synchronized SimulatorState snapshot(String sessionKey) {
        return copyState(stateFor(sessionKey));
    }

    public synchronized SimulatorState start() {
        return start(DEFAULT_SESSION);
    }

    public synchronized SimulatorState start(String sessionKey) {
        SimulatorState state = stateFor(sessionKey);
        if (state.isSimulationActive()) {
            throw new IllegalStateException("Simulator is already running");
        }
        state.setSimulationActive(true);
        state.setConnectivity(SimulatorState.Connectivity.SIMULATED);
        state.setActivity(SimulatorState.Activity.IDLE);
        state.setRequestLifecycle("started");
        state.setErrorMessage(null);
        return copyState(state);
    }

    public synchronized SimulatorState stop() {
        return stop(DEFAULT_SESSION);
    }

    public synchronized SimulatorState stop(String sessionKey) {
        SimulatorState stopped = unavailableState();
        stopped.setRequestLifecycle("stopped");
        states.put(sessionKey, stopped);
        return copyState(stopped);
    }

    public synchronized SimulatorState startRequest() {
        return startRequest(DEFAULT_SESSION);
    }

    public synchronized SimulatorState startRequest(String sessionKey) {
        SimulatorState state = stateFor(sessionKey);
        requireRunning(state);
        requireIdle(state);
        if (state.getConnectivity() == SimulatorState.Connectivity.DISCONNECTED) {
            throw new IllegalStateException("Disconnected simulation cannot accept requests");
        }
        requireNotError(state);
        state.setActivity(SimulatorState.Activity.LISTENING);
        state.setRequestLifecycle("listening");
        state.setLastResponse(null);
        state.setErrorMessage(null);
        return copyState(state);
    }

    public synchronized SimulatorState setProcessing() {
        return setProcessing(DEFAULT_SESSION);
    }

    public synchronized SimulatorState setProcessing(String sessionKey) {
        SimulatorState state = stateFor(sessionKey);
        requireRunning(state);
        requireActivity(state, SimulatorState.Activity.LISTENING);
        state.setActivity(SimulatorState.Activity.PROCESSING);
        state.setRequestLifecycle("processing");
        return copyState(state);
    }

    public synchronized SimulatorState setSpeaking() {
        return setSpeaking(DEFAULT_SESSION);
    }

    public synchronized SimulatorState setSpeaking(String sessionKey) {
        SimulatorState state = stateFor(sessionKey);
        requireRunning(state);
        requireActivity(state, SimulatorState.Activity.PROCESSING);
        state.setActivity(SimulatorState.Activity.SPEAKING);
        state.setRequestLifecycle("speaking");
        state.setLastResponse(DETERMINISTIC_RESPONSE);
        return copyState(state);
    }

    public synchronized SimulatorState completePlayback() {
        return completePlayback(DEFAULT_SESSION);
    }

    public synchronized SimulatorState completePlayback(String sessionKey) {
        SimulatorState state = stateFor(sessionKey);
        requireRunning(state);
        requireActivity(state, SimulatorState.Activity.SPEAKING);
        state.setActivity(SimulatorState.Activity.LISTENING);
        state.setRequestLifecycle("completed");
        return copyState(state);
    }

    public synchronized SimulatorState loseConnection() {
        return loseConnection(DEFAULT_SESSION);
    }

    public synchronized SimulatorState loseConnection(String sessionKey) {
        SimulatorState state = stateFor(sessionKey);
        requireRunning(state);
        state.setConnectivity(SimulatorState.Connectivity.DISCONNECTED);
        state.setActivity(SimulatorState.Activity.IDLE);
        state.setRequestLifecycle("connection_lost");
        state.setErrorMessage(null);
        return copyState(state);
    }

    public synchronized SimulatorState recoverConnection() {
        return recoverConnection(DEFAULT_SESSION);
    }

    public synchronized SimulatorState recoverConnection(String sessionKey) {
        SimulatorState state = stateFor(sessionKey);
        requireRunning(state);
        if (state.getConnectivity() != SimulatorState.Connectivity.DISCONNECTED
                && state.getConnectivity() != SimulatorState.Connectivity.ERROR) {
            throw new IllegalStateException("Only disconnected or error simulations can recover");
        }
        state.setConnectivity(SimulatorState.Connectivity.SIMULATED);
        state.setActivity(SimulatorState.Activity.IDLE);
        state.setRequestLifecycle("connected");
        state.setErrorMessage(null);
        return copyState(state);
    }

    public synchronized SimulatorState simulateError() {
        return simulateError(DEFAULT_SESSION);
    }

    public synchronized SimulatorState simulateError(String sessionKey) {
        SimulatorState state = stateFor(sessionKey);
        requireRunning(state);
        state.setConnectivity(SimulatorState.Connectivity.ERROR);
        state.setActivity(SimulatorState.Activity.IDLE);
        state.setRequestLifecycle("error");
        state.setErrorMessage("Deterministic simulated service failure");
        return copyState(state);
    }

    private SimulatorState stateFor(String sessionKey) {
        return states.computeIfAbsent(normalizeSessionKey(sessionKey), ignored -> unavailableState());
    }

    private String normalizeSessionKey(String sessionKey) {
        return sessionKey == null || sessionKey.isBlank() ? DEFAULT_SESSION : sessionKey;
    }

    private SimulatorState unavailableState() {
        SimulatorState state = new SimulatorState();
        state.setSimulationActive(false);
        state.setPhysicalDevice(false);
        state.setConnectivity(SimulatorState.Connectivity.UNAVAILABLE);
        state.setActivity(SimulatorState.Activity.IDLE);
        state.setRequestLifecycle("stopped");
        state.setLastResponse(null);
        state.setErrorMessage(null);
        return state;
    }

    private SimulatorState copyState(SimulatorState state) {
        SimulatorState copy = new SimulatorState();
        copy.setSimulationActive(state.isSimulationActive());
        copy.setPhysicalDevice(false);
        copy.setConnectivity(state.getConnectivity());
        copy.setActivity(state.getActivity());
        copy.setRequestLifecycle(state.getRequestLifecycle());
        copy.setLastResponse(state.getLastResponse());
        copy.setErrorMessage(state.getErrorMessage());
        return copy;
    }

    private void requireRunning(SimulatorState state) {
        if (!state.isSimulationActive()) {
            throw new IllegalStateException("Simulator is stopped");
        }
    }

    private void requireIdle(SimulatorState state) {
        boolean completedListening =
                state.getActivity() == SimulatorState.Activity.LISTENING
                        && "completed".equals(state.getRequestLifecycle());
        if (state.getActivity() != SimulatorState.Activity.IDLE && !completedListening) {
            throw new IllegalStateException("Request cannot start while simulator activity is active");
        }
    }

    private void requireNotError(SimulatorState state) {
        if (state.getConnectivity() == SimulatorState.Connectivity.ERROR) {
            throw new IllegalStateException("Simulator is in error state");
        }
    }

    private void requireActivity(SimulatorState state, SimulatorState.Activity activity) {
        if (state.getActivity() != activity) {
            throw new IllegalStateException(
                    "Expected " + activity + " but simulator is " + state.getActivity());
        }
    }
}
