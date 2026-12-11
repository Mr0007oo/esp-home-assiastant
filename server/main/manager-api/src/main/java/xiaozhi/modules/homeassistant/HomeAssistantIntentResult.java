package xiaozhi.modules.homeassistant;

import lombok.Data;

@Data
public class HomeAssistantIntentResult {
    private String intent;
    private String status;
    private String entityId;
    private String action;
    private String message;
    private HomeAssistantEntity entity;
}
