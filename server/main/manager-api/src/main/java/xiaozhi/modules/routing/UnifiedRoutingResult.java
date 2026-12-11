package xiaozhi.modules.routing;

import lombok.Data;

@Data
public class UnifiedRoutingResult {
    private String submittedRequest;
    private String selectedProvider;
    private String routeReason;
    private String status;
    private String response;
    private String errorMessage;
}
