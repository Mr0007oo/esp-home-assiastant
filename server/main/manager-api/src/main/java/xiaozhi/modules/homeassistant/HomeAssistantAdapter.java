package xiaozhi.modules.homeassistant;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class HomeAssistantAdapter {
    private static final String DEFAULT_SESSION = "__unassigned_home_assistant_session__";

    private final MockHomeAssistantProvider mockProvider;
    private final ConcurrentHashMap<String, HomeAssistantState> states = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, MockHomeAssistantProvider> providers =
            new ConcurrentHashMap<>();

    public synchronized HomeAssistantState snapshot(String sessionKey) {
        HomeAssistantState state = stateFor(sessionKey);
        return copyState(state);
    }

    public synchronized HomeAssistantState connectMock(String sessionKey) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        if (!mockProvider.connect()) {
            state.setConnectionStatus(HomeAssistantState.ConnectionStatus.UNAVAILABLE);
            state.setErrorMessage("Mock Home Assistant is unavailable");
            state.setEntities(List.of());
            return copyState(state);
        }
        state.setMode(HomeAssistantState.Mode.MOCK);
        state.setConnectionStatus(HomeAssistantState.ConnectionStatus.CONNECTED);
        state.setRealConnection(false);
        state.setErrorMessage(null);
        state.setEntities(mockProvider.discoverEntities());
        return copyState(state);
    }

    public synchronized HomeAssistantState disconnect(String sessionKey) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        mockProvider.disconnect();
        state.setConnectionStatus(HomeAssistantState.ConnectionStatus.DISCONNECTED);
        state.setErrorMessage(null);
        state.setEntities(List.of());
        return copyState(state);
    }

    public synchronized HomeAssistantState unavailable(String sessionKey) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        mockProvider.setUnavailable(true);
        mockProvider.disconnect();
        state.setConnectionStatus(HomeAssistantState.ConnectionStatus.UNAVAILABLE);
        state.setErrorMessage("Home Assistant mock is unavailable");
        state.setEntities(List.of());
        return copyState(state);
    }

    public synchronized HomeAssistantState recover(String sessionKey) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        mockProvider.setUnavailable(false);
        if (!mockProvider.connect()) {
            state.setConnectionStatus(HomeAssistantState.ConnectionStatus.UNAVAILABLE);
            state.setErrorMessage("Home Assistant mock could not recover");
            return copyState(state);
        }
        state.setMode(HomeAssistantState.Mode.MOCK);
        state.setConnectionStatus(HomeAssistantState.ConnectionStatus.CONNECTED);
        state.setRealConnection(false);
        state.setErrorMessage(null);
        state.setEntities(mockProvider.discoverEntities());
        return copyState(state);
    }

    public synchronized HomeAssistantState simulateError(String sessionKey) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        mockProvider.failNextServiceOnce();
        state.setConnectionStatus(HomeAssistantState.ConnectionStatus.ERROR);
        state.setErrorMessage("Deterministic mock service failure is armed");
        return copyState(state);
    }

    public synchronized HomeAssistantState recoverAfterError(String sessionKey) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        mockProvider.setUnavailable(false);
        mockProvider.disconnect();
        if (mockProvider.connect()) {
            state.setMode(HomeAssistantState.Mode.MOCK);
            state.setConnectionStatus(HomeAssistantState.ConnectionStatus.CONNECTED);
            state.setRealConnection(false);
            state.setErrorMessage(null);
            state.setEntities(mockProvider.discoverEntities());
        }
        return copyState(state);
    }

    public synchronized List<HomeAssistantEntity> discoverEntities(String sessionKey) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        requireAvailable(state, mockProvider);
        List<HomeAssistantEntity> entities = mockProvider.discoverEntities();
        state.setEntities(entities);
        return entities;
    }

    public synchronized HomeAssistantEntity getEntityState(String sessionKey, String entityId) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        requireAvailable(state, mockProvider);
        return mockProvider.getEntityState(entityId);
    }

    public synchronized HomeAssistantState processIntent(String sessionKey, String intentText) {
        HomeAssistantState state = stateFor(sessionKey);
        MockHomeAssistantProvider mockProvider = providerFor(sessionKey);
        requireAvailable(state, mockProvider);

        String normalized = intentText == null ? "" : intentText.trim().toLowerCase(Locale.ROOT);
        HomeAssistantIntentResult result = new HomeAssistantIntentResult();
        result.setIntent(intentText == null ? "" : intentText.trim());

        if (normalized.isBlank()) {
            result.setStatus("clarification_required");
            result.setMessage("Please specify a mock smart-home action and entity.");
            state.setLastIntent(result);
            return copyState(state);
        }

        if (isGeneralQuestion(normalized)) {
            result.setStatus("unsupported");
            result.setMessage("General questions and complex reasoning are reserved for a future OpenClaw integration.");
            state.setLastIntent(result);
            return copyState(state);
        }

        IntentCommand command = parseCommand(normalized, mockProvider);
        if (command == null) {
            result.setStatus("unsupported");
            result.setMessage("Unsupported or ambiguous smart-home request. Try: turn on light.mock_living_room");
            state.setLastIntent(result);
            return copyState(state);
        }

        result.setEntityId(command.entityId);
        result.setAction(command.action);
        try {
            HomeAssistantEntity entity = mockProvider.callService(
                    command.domain, command.service, command.entityId, command.serviceData);
            result.setStatus("executed");
            result.setMessage("Mock Home Assistant native service executed successfully.");
            result.setEntity(entity);
        } catch (IllegalStateException exception) {
            state.setConnectionStatus(HomeAssistantState.ConnectionStatus.ERROR);
            state.setErrorMessage(exception.getMessage());
            result.setStatus("error");
            result.setMessage(exception.getMessage());
        } catch (IllegalArgumentException exception) {
            result.setStatus("rejected");
            result.setMessage(exception.getMessage());
        }
        state.setLastIntent(result);
        state.setEntities(mockProvider.isAvailable()
                ? mockProvider.discoverEntities()
                : List.of());
        return copyState(state);
    }

    private boolean isGeneralQuestion(String text) {
        return text.contains("why ") || text.contains("what is ")
                || text.contains("explain") || text.contains("research")
                || text.contains("summarize") || text.contains("calculate");
    }

    private IntentCommand parseCommand(String text, MockHomeAssistantProvider mockProvider) {
        String entityId = null;
        for (String candidate : mockProvider.discoverEntityIds()) {
            if (text.contains(candidate)) {
                entityId = candidate;
                break;
            }
        }
        if (entityId == null) {
            if (text.contains("living room") && text.contains("light")) {
                entityId = "light.mock_living_room";
            } else if (text.contains("fan")) {
                entityId = "switch.mock_fan";
            } else if (text.contains("thermostat")) {
                entityId = "climate.mock_thermostat";
            }
        }
        if (entityId == null) {
            return null;
        }
        String domain = entityId.substring(0, entityId.indexOf('.'));
        if (text.contains("turn off") || text.contains("switch off") || text.contains("close")) {
            return new IntentCommand(entityId, domain, "turn_off", "turn_off", Map.of());
        }
        if (text.contains("turn on") || text.contains("switch on") || text.contains("open")) {
            if (domain.equals("light") && text.contains("brightness")) {
                Integer percent = parsePercent(text);
                if (percent != null) {
                    int brightness = Math.round(percent * 255.0f / 100.0f);
                    return new IntentCommand(entityId, domain, "turn_on",
                            "turn_on", Map.of("brightness", brightness));
                }
            }
            return new IntentCommand(entityId, domain, "turn_on", "turn_on", Map.of());
        }
        if (domain.equals("climate") && (text.contains("temperature") || text.contains("set")) ) {
            Integer temperature = parseTemperature(text);
            if (temperature != null) {
                return new IntentCommand(entityId, domain, "set_temperature",
                        "set_temperature", Map.of("temperature", temperature));
            }
        }
        return null;
    }

    private Integer parsePercent(String text) {
        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile("(\\d{1,3})\\s*(?:percent|%)").matcher(text);
        if (matcher.find()) {
            int value = Integer.parseInt(matcher.group(1));
            return value >= 0 && value <= 100 ? value : null;
        }
        return null;
    }

    private Integer parseTemperature(String text) {
        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile("(\\d{1,2})\\s*(?:degrees|°c|c)").matcher(text);
        if (!matcher.find()) {
            matcher = java.util.regex.Pattern.compile("to\\s+(\\d{1,2})").matcher(text);
        }
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return null;
    }

    private void requireAvailable(HomeAssistantState state, MockHomeAssistantProvider mockProvider) {
        if (state.getConnectionStatus() == HomeAssistantState.ConnectionStatus.UNAVAILABLE
                || state.getConnectionStatus() == HomeAssistantState.ConnectionStatus.DISCONNECTED
                || state.getConnectionStatus() == HomeAssistantState.ConnectionStatus.ERROR
                || !mockProvider.isAvailable()) {
            throw new IllegalStateException("Home Assistant mock is unavailable");
        }
    }

    private HomeAssistantState stateFor(String sessionKey) {
        String key = sessionKey == null || sessionKey.isBlank() ? DEFAULT_SESSION : sessionKey;
        return states.computeIfAbsent(key, ignored -> initialState());
    }

    private MockHomeAssistantProvider providerFor(String sessionKey) {
        String key = sessionKey == null || sessionKey.isBlank() ? DEFAULT_SESSION : sessionKey;
        return providers.computeIfAbsent(key, ignored -> new MockHomeAssistantProvider());
    }

    private HomeAssistantState initialState() {
        HomeAssistantState state = new HomeAssistantState();
        state.setMode(HomeAssistantState.Mode.MOCK);
        state.setConnectionStatus(HomeAssistantState.ConnectionStatus.UNAVAILABLE);
        state.setRealConnection(false);
        state.setErrorMessage("Mock Home Assistant has not been connected");
        state.setEntities(List.of());
        state.setLastIntent(null);
        return state;
    }

    private HomeAssistantState copyState(HomeAssistantState state) {
        HomeAssistantState copy = new HomeAssistantState();
        copy.setMode(state.getMode());
        copy.setConnectionStatus(state.getConnectionStatus());
        copy.setRealConnection(state.isRealConnection());
        copy.setErrorMessage(state.getErrorMessage());
        copy.setEntities(state.getEntities() == null ? List.of() : List.copyOf(state.getEntities()));
        copy.setLastIntent(state.getLastIntent());
        return copy;
    }

    private record IntentCommand(String entityId, String domain, String action,
                                 String service, Map<String, Object> serviceData) {}
}
