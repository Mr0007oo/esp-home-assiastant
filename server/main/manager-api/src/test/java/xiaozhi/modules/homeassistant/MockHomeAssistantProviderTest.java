package xiaozhi.modules.homeassistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

class MockHomeAssistantProviderTest {
    @Test
    void mockConnectionAndDiscovery() {
        MockHomeAssistantProvider provider = new MockHomeAssistantProvider();
        assertTrue(provider.connect());
        assertEquals(3, provider.discoverEntities().size());
        assertTrue(provider.getEntityState("light.mock_living_room").isMock());
    }

    @Test
    void unavailableStateRejectsDiscoveryAndState() {
        MockHomeAssistantProvider provider = new MockHomeAssistantProvider();
        provider.setUnavailable(true);
        assertFalse(provider.connect());
        assertThrows(IllegalStateException.class, provider::discoverEntities);
    }

    @Test
    void supportedServiceExecutionUpdatesMockEntity() {
        MockHomeAssistantProvider provider = new MockHomeAssistantProvider();
        provider.connect();
        HomeAssistantEntity entity = provider.callService(
                "light", "turn_on", "light.mock_living_room",
                Map.of("brightness", 128));
        assertEquals("on", entity.getState());
        assertEquals(128, entity.getAttributes().get("brightness"));
    }

    @Test
    void unsupportedEntityAndServiceAreRejected() {
        MockHomeAssistantProvider provider = new MockHomeAssistantProvider();
        provider.connect();
        assertThrows(IllegalArgumentException.class,
                () -> provider.callService("switch", "turn_on", "light.mock_living_room", Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> provider.callService("light", "set_color", "light.mock_living_room", Map.of()));
    }

    @Test
    void serviceFailureAndRecovery() {
        MockHomeAssistantProvider provider = new MockHomeAssistantProvider();
        provider.connect();
        provider.failNextServiceOnce();
        assertThrows(IllegalStateException.class,
                () -> provider.callService("light", "turn_on", "light.mock_living_room", Map.of()));

        HomeAssistantEntity entity = provider.callService(
                "light", "turn_on", "light.mock_living_room", Map.of());
        assertEquals("on", entity.getState());
    }
}
