package xiaozhi.modules.homeassistant;

import java.util.List;
import java.util.Map;

public interface HomeAssistantProvider {
    boolean connect();

    void disconnect();

    boolean isAvailable();

    List<HomeAssistantEntity> discoverEntities();

    HomeAssistantEntity getEntityState(String entityId);

    HomeAssistantEntity callService(String domain, String service, String entityId,
                                   Map<String, Object> serviceData);
}
