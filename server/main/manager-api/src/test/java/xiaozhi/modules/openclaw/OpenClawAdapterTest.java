package xiaozhi.modules.openclaw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OpenClawAdapterTest {
    @Test
    void connectSubmitDisconnectAndRecover() {
        OpenClawAdapter adapter = new OpenClawAdapter();
        OpenClawState state = adapter.connectMock("session-a");
        assertEquals(OpenClawState.Status.CONNECTED, state.getConnectionStatus());
        assertFalse(state.isRealConnection());

        state = adapter.submitRequest("session-a", "What is photosynthesis?");
        assertTrue(state.getResponse().contains("MOCK"));

        state = adapter.disconnect("session-a");
        assertEquals(OpenClawState.Status.DISCONNECTED, state.getConnectionStatus());

        state = adapter.recover("session-a");
        assertEquals(OpenClawState.Status.CONNECTED, state.getConnectionStatus());
    }

    @Test
    void unavailableErrorTimeoutAndRecovery() {
        OpenClawAdapter adapter = new OpenClawAdapter();
        adapter.connectMock("session-a");

        OpenClawState unavailable = adapter.unavailable("session-a");
        assertEquals(OpenClawState.Status.UNAVAILABLE, unavailable.getConnectionStatus());
        assertEquals("Mock OpenClaw is unavailable",
                adapter.submitRequest("session-a", "test").getErrorMessage());

        adapter.recover("session-a");
        OpenClawState timeout = adapter.simulateTimeout("session-a");
        assertEquals(OpenClawState.Status.ERROR, timeout.getConnectionStatus());
        OpenClawState timed = adapter.submitRequest("session-a", "test");
        assertEquals("MOCK_OPENCLAW_TIMEOUT", timed.getErrorMessage());

        adapter.recover("session-a");
        adapter.simulateError("session-a");
        OpenClawState failed = adapter.submitRequest("session-a", "test");
        assertTrue(failed.getErrorMessage().contains("service error"));
    }

    @Test
    void sessionsRemainIsolated() {
        OpenClawAdapter adapter = new OpenClawAdapter();
        adapter.connectMock("session-a");
        adapter.submitRequest("session-a", "session a question");

        OpenClawState sessionB = adapter.snapshot("session-b");
        assertEquals(OpenClawState.Status.UNAVAILABLE, sessionB.getConnectionStatus());
        assertFalse(sessionB.isRealConnection());
    }
}
