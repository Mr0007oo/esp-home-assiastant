package xiaozhi.modules.homeassistant;

import java.util.Map;

import lombok.Data;

@Data
public class HomeAssistantEntity {
    private String entityId;
    private String name;
    private String domain;
    private String state;
    private Map<String, Object> attributes;
    private boolean mock;
}
