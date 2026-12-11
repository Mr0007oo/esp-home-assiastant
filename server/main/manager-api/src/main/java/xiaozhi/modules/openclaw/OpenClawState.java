package xiaozhi.modules.openclaw;

import lombok.Data;

@Data
public class OpenClawState {
    public enum Mode { MOCK, REAL }
    public enum Status { AVAILABLE, CONNECTED, DISCONNECTED, UNAVAILABLE, ERROR }

    private Mode mode;
    private Status connectionStatus;
    private boolean realConnection;
    private String errorMessage;
    private String submittedRequest;
    private String response;
}
