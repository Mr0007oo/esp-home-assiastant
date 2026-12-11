package xiaozhi.modules.homeassistant;

import java.util.List;

import lombok.Data;

@Data
public class HomeAssistantState {
    public enum Mode {
        MOCK,
        REAL
    }

    public enum ConnectionStatus {
        AVAILABLE,
        CONNECTED,
        DISCONNECTED,
        UNAVAILABLE,
        ERROR
    }

    private Mode mode;
    private ConnectionStatus connectionStatus;
    private boolean realConnection;
    private String errorMessage;
    private List<HomeAssistantEntity> entities;
    private HomeAssistantIntentResult lastIntent;
}
