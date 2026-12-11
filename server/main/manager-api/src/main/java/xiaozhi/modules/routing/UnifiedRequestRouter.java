package xiaozhi.modules.routing;

import java.util.Locale;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import xiaozhi.modules.homeassistant.HomeAssistantAdapter;
import xiaozhi.modules.homeassistant.HomeAssistantState;
import xiaozhi.modules.openclaw.OpenClawAdapter;
import xiaozhi.modules.openclaw.OpenClawState;

@Service
@RequiredArgsConstructor
public class UnifiedRequestRouter {
    private final HomeAssistantAdapter homeAssistantAdapter;
    private final OpenClawAdapter openClawAdapter;

    public UnifiedRoutingResult route(String sessionKey, String request) {
        String text = request == null ? "" : request.trim();
        UnifiedRoutingResult result = new UnifiedRoutingResult();
        result.setSubmittedRequest(text);

        if (text.isBlank()) {
            result.setSelectedProvider("NONE");
            result.setRouteReason("A request is required.");
            result.setStatus("clarification_required");
            result.setResponse("Please enter a request.");
            return result;
        }

        String normalized = text.toLowerCase(Locale.ROOT);
        if (isGeneralQuestion(normalized)) {
            return routeOpenClaw(sessionKey, text, result);
        }

        SmartHomeMatch smartHome = classifySmartHome(normalized);
        if (smartHome.status.equals("supported")) {
            HomeAssistantState state = homeAssistantAdapter.snapshot(sessionKey);
            if (state.getConnectionStatus() != HomeAssistantState.ConnectionStatus.CONNECTED) {
                result.setSelectedProvider("HOME_ASSISTANT");
                result.setRouteReason("Supported smart-home request, but Home Assistant mock is unavailable.");
                result.setStatus("provider_unavailable");
                result.setErrorMessage("Home Assistant mock is unavailable");
                return result;
            }
            HomeAssistantState executed = homeAssistantAdapter.processIntent(sessionKey, text);
            var intent = executed.getLastIntent();
            result.setSelectedProvider("HOME_ASSISTANT");
            result.setRouteReason("Supported smart-home action routed to Home Assistant.");
            result.setStatus(intent == null ? "error" : intent.getStatus());
            result.setResponse(intent == null ? null : intent.getMessage());
            if ("error".equals(result.getStatus()) || "rejected".equals(result.getStatus())) {
                result.setErrorMessage(intent == null ? executed.getErrorMessage() : intent.getMessage());
            }
            return result;
        }

        if (smartHome.status.equals("ambiguous")) {
            result.setSelectedProvider("NONE");
            result.setRouteReason("Smart-home request is ambiguous or lacks a supported action.");
            result.setStatus("clarification_required");
            result.setResponse("Please specify a supported action and entity.");
            return result;
        }

        if (smartHome.status.equals("unsupported")) {
            result.setSelectedProvider("NONE");
            result.setRouteReason("Smart-home request references an unsupported entity or action.");
            result.setStatus("unsupported");
            result.setResponse("Unsupported smart-home request. No action was executed.");
            return result;
        }

        return routeOpenClaw(sessionKey, text, result);
    }

    private UnifiedRoutingResult routeOpenClaw(String sessionKey, String text,
                                               UnifiedRoutingResult result) {
        OpenClawState openClaw = openClawAdapter.snapshot(sessionKey);
        if (!openClawAdapter.isAvailable(sessionKey)) {
            result.setSelectedProvider("OPENCLAW");
            result.setRouteReason("General request requires OpenClaw, but OpenClaw mock is unavailable.");
            result.setStatus("provider_unavailable");
            result.setErrorMessage("OpenClaw mock is unavailable");
            return result;
        }
        OpenClawState executed = openClawAdapter.submitRequest(sessionKey, text);
        result.setSelectedProvider("OPENCLAW");
        result.setRouteReason("General or research request routed to OpenClaw.");
        if ("MOCK_OPENCLAW_TIMEOUT".equals(executed.getErrorMessage())) {
            result.setStatus("timeout");
            result.setErrorMessage("Mock OpenClaw request timed out");
        } else if (executed.getErrorMessage() != null) {
            result.setStatus("error");
            result.setErrorMessage(executed.getErrorMessage());
        } else {
            result.setStatus(executed.getResponse() == null
                    ? "clarification_required" : "executed");
            result.setResponse(executed.getResponse());
        }
        return result;
    }

    private boolean isGeneralQuestion(String normalized) {
        return normalized.contains("photosynthesis")
                || normalized.contains("what is")
                || normalized.contains("why ")
                || normalized.contains("explain")
                || normalized.contains("research")
                || normalized.contains("summarize")
                || normalized.contains("calculate")
                || normalized.contains("tell me")
                || normalized.contains("how ");
    }

    private SmartHomeMatch classifySmartHome(String text) {
        boolean actionPresent = containsAction(text);
        boolean deviceRelated = text.contains("light")
                || text.contains("living room")
                || text.contains("switch")
                || text.contains("fan")
                || text.contains("thermostat")
                || text.contains("climate");
        if (!deviceRelated) {
            if (actionPresent) {
                if (text.contains(".") || text.contains("imaginary")
                        || text.contains("device") || text.contains("garage")) {
                    return new SmartHomeMatch("unsupported");
                }
                return new SmartHomeMatch("ambiguous");
            }
            return new SmartHomeMatch("general");
        }
        boolean supportedEntity = text.contains("light.mock_living_room")
                || text.contains("living room light")
                || text.contains("switch.mock_fan")
                || text.contains("supported switch")
                || text.contains("desk fan")
                || text.contains("climate.mock_thermostat")
                || text.contains("thermostat");
        if (!actionPresent) {
            return new SmartHomeMatch("ambiguous");
        }
        if (!supportedEntity) {
            return new SmartHomeMatch("unsupported");
        }
        return new SmartHomeMatch("supported");
    }

    private boolean containsAction(String text) {
        return text.contains("turn on")
                || text.contains("turn off")
                || text.contains("switch on")
                || text.contains("switch off")
                || text.contains("set temperature")
                || text.contains("close")
                || text.contains("open");
    }

    private record SmartHomeMatch(String status) {}
}
