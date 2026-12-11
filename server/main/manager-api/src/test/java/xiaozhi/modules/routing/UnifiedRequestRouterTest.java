package xiaozhi.modules.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import xiaozhi.modules.homeassistant.HomeAssistantAdapter;
import xiaozhi.modules.homeassistant.MockHomeAssistantProvider;
import xiaozhi.modules.openclaw.OpenClawAdapter;

class UnifiedRequestRouterTest {
    @Test
    void routesSupportedSmartHomeToHomeAssistant() {
        TestServices services = services();
        services.homeAssistant.connectMock("session-a");

        UnifiedRoutingResult result =
                services.router.route("session-a", "turn on living room light");

        assertEquals("HOME_ASSISTANT", result.getSelectedProvider());
        assertEquals("executed", result.getStatus());
    }

    @Test
    void routesGeneralAndResearchToOpenClaw() {
        TestServices services = services();
        services.openClaw.connectMock("session-a");

        UnifiedRoutingResult general =
                services.router.route("session-a", "Explain photosynthesis");
        assertEquals("OPENCLAW", general.getSelectedProvider());
        assertEquals("executed", general.getStatus());

        UnifiedRoutingResult research =
                services.router.route("session-a", "Research a general topic");
        assertEquals("OPENCLAW", research.getSelectedProvider());
    }

    @Test
    void rejectsUnsupportedAndAmbiguousRequests() {
        TestServices services = services();

        UnifiedRoutingResult unsupported =
                services.router.route("session-a", "turn on imaginary.device");
        assertEquals("NONE", unsupported.getSelectedProvider());
        assertEquals("unsupported", unsupported.getStatus());

        UnifiedRoutingResult ambiguous =
                services.router.route("session-a", "turn on");
        assertEquals("NONE", ambiguous.getSelectedProvider());
        assertEquals("clarification_required", ambiguous.getStatus());
    }

    @Test
    void providerUnavailableProducesNoFallback() {
        TestServices services = services();

        UnifiedRoutingResult smartHome =
                services.router.route("session-a", "turn on living room light");
        assertEquals("provider_unavailable", smartHome.getStatus());

        UnifiedRoutingResult general =
                services.router.route("session-a", "What is photosynthesis?");
        assertEquals("provider_unavailable", general.getStatus());
    }

    @Test
    void openClawTimeoutPropagates() {
        TestServices services = services();
        services.openClaw.connectMock("session-a");
        services.openClaw.simulateTimeout("session-a");

        UnifiedRoutingResult result =
                services.router.route("session-a", "What is photosynthesis?");

        assertEquals("OPENCLAW", result.getSelectedProvider());
        assertEquals("timeout", result.getStatus());
    }

    private TestServices services() {
        HomeAssistantAdapter homeAssistant =
                new HomeAssistantAdapter(new MockHomeAssistantProvider());
        OpenClawAdapter openClaw = new OpenClawAdapter();
        UnifiedRequestRouter router =
                new UnifiedRequestRouter(homeAssistant, openClaw);
        return new TestServices(router, homeAssistant, openClaw);
    }

    private record TestServices(UnifiedRequestRouter router,
                                HomeAssistantAdapter homeAssistant,
                                OpenClawAdapter openClaw) {}
}
