package xiaozhi.modules.openclaw;

import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class OpenClawAdapter {
    private static final String DEFAULT_SESSION = "__unassigned_openclaw_session__";
    private final ConcurrentHashMap<String, OpenClawState> states = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, MockOpenClawProvider> providers = new ConcurrentHashMap<>();

    public synchronized OpenClawState snapshot(String sessionKey) {
        return copyState(stateFor(sessionKey));
    }

    public synchronized boolean isAvailable(String sessionKey) {
        return providerFor(sessionKey).isAvailable();
    }

    public synchronized OpenClawState connectMock(String sessionKey) {
        OpenClawState state = stateFor(sessionKey);
        MockOpenClawProvider provider = providerFor(sessionKey);
        if (!provider.connect()) {
            state.setConnectionStatus(OpenClawState.Status.UNAVAILABLE);
            state.setErrorMessage("Mock OpenClaw is unavailable");
            return copyState(state);
        }
        state.setMode(OpenClawState.Mode.MOCK);
        state.setConnectionStatus(OpenClawState.Status.CONNECTED);
        state.setRealConnection(false);
        state.setErrorMessage(null);
        return copyState(state);
    }

    public synchronized OpenClawState disconnect(String sessionKey) {
        OpenClawState state = stateFor(sessionKey);
        providerFor(sessionKey).disconnect();
        state.setConnectionStatus(OpenClawState.Status.DISCONNECTED);
        state.setErrorMessage(null);
        return copyState(state);
    }

    public synchronized OpenClawState unavailable(String sessionKey) {
        OpenClawState state = stateFor(sessionKey);
        MockOpenClawProvider provider = providerFor(sessionKey);
        provider.setUnavailable(true);
        provider.disconnect();
        state.setConnectionStatus(OpenClawState.Status.UNAVAILABLE);
        state.setErrorMessage("Mock OpenClaw is unavailable");
        return copyState(state);
    }

    public synchronized OpenClawState recover(String sessionKey) {
        OpenClawState state = stateFor(sessionKey);
        MockOpenClawProvider provider = providerFor(sessionKey);
        provider.setUnavailable(false);
        if (!provider.connect()) {
            state.setConnectionStatus(OpenClawState.Status.UNAVAILABLE);
            state.setErrorMessage("Mock OpenClaw could not recover");
            return copyState(state);
        }
        state.setMode(OpenClawState.Mode.MOCK);
        state.setConnectionStatus(OpenClawState.Status.CONNECTED);
        state.setRealConnection(false);
        state.setErrorMessage(null);
        return copyState(state);
    }

    public synchronized OpenClawState simulateError(String sessionKey) {
        OpenClawState state = stateFor(sessionKey);
        providerFor(sessionKey).failNextRequestOnce();
        state.setConnectionStatus(OpenClawState.Status.ERROR);
        state.setErrorMessage("Deterministic mock OpenClaw service error is armed");
        return copyState(state);
    }

    public synchronized OpenClawState simulateTimeout(String sessionKey) {
        OpenClawState state = stateFor(sessionKey);
        providerFor(sessionKey).timeoutNextRequestOnce();
        state.setConnectionStatus(OpenClawState.Status.ERROR);
        state.setErrorMessage("Deterministic mock OpenClaw timeout is armed");
        return copyState(state);
    }

    public synchronized OpenClawState submitRequest(String sessionKey, String request) {
        OpenClawState state = stateFor(sessionKey);
        MockOpenClawProvider provider = providerFor(sessionKey);
        state.setSubmittedRequest(request == null ? "" : request.trim());
        state.setResponse(null);

        if (!provider.isAvailable()) {
            state.setConnectionStatus(OpenClawState.Status.UNAVAILABLE);
            state.setErrorMessage("Mock OpenClaw is unavailable");
            return copyState(state);
        }
        try {
            OpenClawResponse response = provider.submitRequest(request);
            state.setConnectionStatus(OpenClawState.Status.CONNECTED);
            state.setErrorMessage(null);
            state.setResponse(response.getResponse());
        } catch (RuntimeException exception) {
            state.setConnectionStatus(OpenClawState.Status.ERROR);
            state.setErrorMessage(exception.getMessage());
        }
        return copyState(state);
    }

    private OpenClawState stateFor(String sessionKey) {
        String key = sessionKey == null || sessionKey.isBlank() ? DEFAULT_SESSION : sessionKey;
        return states.computeIfAbsent(key, ignored -> initialState());
    }

    private MockOpenClawProvider providerFor(String sessionKey) {
        String key = sessionKey == null || sessionKey.isBlank() ? DEFAULT_SESSION : sessionKey;
        return providers.computeIfAbsent(key, ignored -> new MockOpenClawProvider());
    }

    private OpenClawState initialState() {
        OpenClawState state = new OpenClawState();
        state.setMode(OpenClawState.Mode.MOCK);
        state.setConnectionStatus(OpenClawState.Status.UNAVAILABLE);
        state.setRealConnection(false);
        state.setErrorMessage("Mock OpenClaw has not been connected");
        state.setSubmittedRequest(null);
        state.setResponse(null);
        return state;
    }

    private OpenClawState copyState(OpenClawState source) {
        OpenClawState copy = new OpenClawState();
        copy.setMode(source.getMode());
        copy.setConnectionStatus(source.getConnectionStatus());
        copy.setRealConnection(source.isRealConnection());
        copy.setErrorMessage(source.getErrorMessage());
        copy.setSubmittedRequest(source.getSubmittedRequest());
        copy.setResponse(source.getResponse());
        return copy;
    }
}
