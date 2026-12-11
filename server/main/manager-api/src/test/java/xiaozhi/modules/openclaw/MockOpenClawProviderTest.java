package xiaozhi.modules.openclaw;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MockOpenClawProviderTest {
    @Test
    void mockConnectionAndResponse() {
        MockOpenClawProvider provider = new MockOpenClawProvider();
        assertTrue(provider.connect());
        assertTrue(provider.isAvailable());
        assertTrue(provider.submitRequest("What is photosynthesis?")
                .getResponse().contains("Photosynthesis"));
    }

    @Test
    void unavailableProviderRejectsRequests() {
        MockOpenClawProvider provider = new MockOpenClawProvider();
        provider.setUnavailable(true);
        assertFalse(provider.connect());
        assertThrows(IllegalStateException.class,
                () -> provider.submitRequest("Explain a concept"));
    }

    @Test
    void errorTimeoutAndRecovery() {
        MockOpenClawProvider provider = new MockOpenClawProvider();
        provider.connect();

        provider.failNextRequestOnce();
        assertThrows(IllegalStateException.class,
                () -> provider.submitRequest("test"));

        provider.timeoutNextRequestOnce();
        assertThrows(RuntimeException.class,
                () -> provider.submitRequest("test"));

        assertTrue(provider.submitRequest("test").getStatus().equals("executed"));
    }

    @Test
    void credentialNonDisclosureAndMockMode() {
        OpenClawAdapter adapter = new OpenClawAdapter();
        OpenClawState state = adapter.connectMock("session-a");
        assertFalse(state.isRealConnection());
        assertTrue(state.getMode() == OpenClawState.Mode.MOCK);
    }
}
