package xiaozhi.modules.openclaw;

import org.springframework.stereotype.Component;

@Component
public class OpenClawGatewayConfig {
    private final String gatewayUrl;

    public OpenClawGatewayConfig() {
        this.gatewayUrl = System.getenv("OPENCLAW_GATEWAY_URL");
    }

    public boolean isConfigured() {
        String token = System.getenv("OPENCLAW_GATEWAY_TOKEN");
        return gatewayUrl != null && !gatewayUrl.isBlank()
                && token != null && !token.isBlank();
    }

    public String gatewayUrlWithoutCredentials() {
        if (gatewayUrl == null) {
            return null;
        }
        return gatewayUrl.replaceAll("(?i)([?&])(token|api[_-]?key|authorization)=[^&]*", "$1$2=REDACTED");
    }
}
