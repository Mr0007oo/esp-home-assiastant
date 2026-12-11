package xiaozhi.modules.homeassistant;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class MockHomeAssistantProvider implements HomeAssistantProvider {
    private final Map<String, HomeAssistantEntity> entities = new LinkedHashMap<>();
    private boolean connected;
    private boolean unavailable;
    private boolean failNextService;

    public MockHomeAssistantProvider() {
        addEntity("light.mock_living_room", "MOCK Living Room Light", "light", "off",
                Map.of("brightness", 0, "friendly_name", "MOCK Living Room Light"));
        addEntity("switch.mock_fan", "MOCK Desk Fan", "switch", "off",
                Map.of("friendly_name", "MOCK Desk Fan"));
        addEntity("climate.mock_thermostat", "MOCK Thermostat", "climate", "heat",
                Map.of("current_temperature", 21, "temperature", 21,
                        "friendly_name", "MOCK Thermostat"));
    }

    private void addEntity(String entityId, String name, String domain, String state,
                           Map<String, Object> attributes) {
        HomeAssistantEntity entity = new HomeAssistantEntity();
        entity.setEntityId(entityId);
        entity.setName(name);
        entity.setDomain(domain);
        entity.setState(state);
        entity.setAttributes(new LinkedHashMap<>(attributes));
        entity.setMock(true);
        entities.put(entityId, entity);
    }

    @Override
    public synchronized boolean connect() {
        if (unavailable) {
            return false;
        }
        connected = true;
        return true;
    }

    @Override
    public synchronized void disconnect() {
        connected = false;
    }

    @Override
    public synchronized boolean isAvailable() {
        return connected && !unavailable;
    }

    public synchronized void setUnavailable(boolean unavailable) {
        this.unavailable = unavailable;
    }

    public synchronized void failNextServiceOnce() {
        failNextService = true;
    }

    @Override
    public synchronized List<HomeAssistantEntity> discoverEntities() {
        if (!isAvailable()) {
            throw new IllegalStateException("Mock Home Assistant is unavailable");
        }
        List<HomeAssistantEntity> copy = new ArrayList<>();
        for (HomeAssistantEntity entity : entities.values()) {
            copy.add(copyEntity(entity));
        }
        return copy;
    }

    @Override
    public synchronized HomeAssistantEntity getEntityState(String entityId) {
        if (!isAvailable()) {
            throw new IllegalStateException("Mock Home Assistant is unavailable");
        }
        HomeAssistantEntity entity = entities.get(entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Unknown mock entity: " + entityId);
        }
        return copyEntity(entity);
    }

    public synchronized List<String> discoverEntityIds() {
        return new ArrayList<>(entities.keySet());
    }

    @Override
    public synchronized HomeAssistantEntity callService(String domain, String service, String entityId,
                                                        Map<String, Object> serviceData) {
        if (!isAvailable()) {
            throw new IllegalStateException("Mock Home Assistant is unavailable");
        }
        if (failNextService) {
            failNextService = false;
            throw new IllegalStateException("Deterministic mock service execution failure");
        }
        HomeAssistantEntity entity = entities.get(entityId);
        if (entity == null || !domain.equals(entity.getDomain())) {
            throw new IllegalArgumentException("Unsupported mock entity or domain: " + entityId);
        }
        if ("turn_on".equals(service)) {
            entity.setState("on");
        } else if ("turn_off".equals(service)) {
            entity.setState("off");
        } else if ("set_temperature".equals(service)) {
            entity.setState("heat");
        } else {
            throw new IllegalArgumentException("Unsupported mock service: " + service);
        }
        if (serviceData != null) {
            Map<String, Object> attributes = entity.getAttributes();
            if (serviceData.containsKey("brightness")) {
                Object brightness = serviceData.get("brightness");
                attributes.put("brightness", brightness);
                attributes.put("brightness_pct",
                        Math.round(((Number) brightness).intValue() * 100.0 / 255.0));
            }
            if (serviceData.containsKey("temperature")) {
                attributes.put("temperature", serviceData.get("temperature"));
            }
        }
        return copyEntity(entity);
    }

    private HomeAssistantEntity copyEntity(HomeAssistantEntity source) {
        HomeAssistantEntity copy = new HomeAssistantEntity();
        copy.setEntityId(source.getEntityId());
        copy.setName(source.getName());
        copy.setDomain(source.getDomain());
        copy.setState(source.getState());
        copy.setAttributes(new LinkedHashMap<>(source.getAttributes()));
        copy.setMock(true);
        return copy;
    }
}
