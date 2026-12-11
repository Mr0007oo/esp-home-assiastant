package xiaozhi.modules.homeassistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HomeAssistantAdapterTest {
    @Test
    void connectDiscoverAndRetrieveEntity() {
        HomeAssistantAdapter adapter = adapter();
        HomeAssistantState state = adapter.connectMock("session-a");
        assertEquals(HomeAssistantState.Mode.MOCK, state.getMode());
        assertEquals(HomeAssistantState.ConnectionStatus.CONNECTED, state.getConnectionStatus());
        assertFalse(state.isRealConnection());
        assertEquals(3, adapter.discoverEntities("session-a").size());
        assertEquals("off",
                adapter.getEntityState("session-a", "light.mock_living_room").getState());
    }

    @Test
    void supportedIntentExecutesNativeMockService() {
        HomeAssistantAdapter adapter = adapter();
        adapter.connectMock("session-a");
        HomeAssistantState state =
                adapter.processIntent("session-a", "turn on light.mock_living_room");
        assertEquals("executed", state.getLastIntent().getStatus());
        assertEquals("turn_on", state.getLastIntent().getAction());
        assertEquals("on", state.getLastIntent().getEntity().getState());
    }

    @Test
    void unsupportedAndGeneralRequestsAreRejectedSafely() {
        HomeAssistantAdapter adapter = adapter();
        adapter.connectMock("session-a");

        HomeAssistantState unsupported =
                adapter.processIntent("session-a", "turn on imaginary.research_device");
        assertEquals("unsupported", unsupported.getLastIntent().getStatus());

        HomeAssistantState general =
                adapter.processIntent("session-a", "explain quantum computing");
        assertEquals("unsupported", general.getLastIntent().getStatus());
    }

    @Test
    void unavailableAndDisconnectedRejectExecution() {
        HomeAssistantAdapter adapter = adapter();
        adapter.connectMock("session-a");
        adapter.unavailable("session-a");
        assertThrows(IllegalStateException.class,
                () -> adapter.processIntent("session-a", "turn on light.mock_living_room"));

        adapter.recover("session-a");
        adapter.disconnect("session-a");
        assertThrows(IllegalStateException.class,
                () -> adapter.processIntent("session-a", "turn on light.mock_living_room"));
    }

    @Test
    void serviceErrorAndRecovery() {
        HomeAssistantAdapter adapter = adapter();
        adapter.connectMock("session-a");
        adapter.simulateError("session-a");
        assertEquals(HomeAssistantState.ConnectionStatus.ERROR,
                adapter.snapshot("session-a").getConnectionStatus());

        HomeAssistantState recovered = adapter.recoverAfterError("session-a");
        assertEquals(HomeAssistantState.ConnectionStatus.CONNECTED,
                recovered.getConnectionStatus());

        HomeAssistantState failedIntent =
                adapter.processIntent("session-a", "turn off switch.mock_fan");
        assertEquals("error", failedIntent.getLastIntent().getStatus());

        adapter.recoverAfterError("session-a");
        HomeAssistantState recoveredIntent =
                adapter.processIntent("session-a", "turn off switch.mock_fan");
        assertEquals("executed", recoveredIntent.getLastIntent().getStatus());
        assertEquals("off",
                adapter.getEntityState("session-a", "switch.mock_fan").getState());
    }

    @Test
    void sessionsRemainIsolated() {
        HomeAssistantAdapter adapter = adapter();
        adapter.connectMock("session-a");
        adapter.processIntent("session-a", "turn on light.mock_living_room");

        HomeAssistantState sessionBBefore = adapter.snapshot("session-b");
        assertFalse(sessionBBefore.isRealConnection());
        assertEquals(HomeAssistantState.ConnectionStatus.UNAVAILABLE,
                sessionBBefore.getConnectionStatus());
        assertTrue(sessionBBefore.getEntities().isEmpty());

        adapter.connectMock("session-b");
        assertEquals("off",
                adapter.getEntityState("session-b", "light.mock_living_room").getState());
    }

    private HomeAssistantAdapter adapter() {
        return new HomeAssistantAdapter(new MockHomeAssistantProvider());
    }
}
