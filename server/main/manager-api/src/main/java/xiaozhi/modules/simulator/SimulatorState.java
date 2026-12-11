package xiaozhi.modules.simulator;

import lombok.Data;

@Data
public class SimulatorState {
    public enum Connectivity {
        SIMULATED,
        CONNECTED,
        DISCONNECTED,
        UNAVAILABLE,
        ERROR
    }

    public enum Activity {
        IDLE,
        LISTENING,
        PROCESSING,
        SPEAKING
    }

    private boolean simulationActive;
    private boolean physicalDevice;
    private Connectivity connectivity;
    private Activity activity;
    private String requestLifecycle;
    private String lastResponse;
    private String errorMessage;
}
