package xiaozhi.modules.openclaw;

import org.springframework.stereotype.Component;

@Component
public class MockOpenClawProvider implements OpenClawProvider {
    private boolean connected;
    private boolean unavailable;
    private boolean failNextRequest;
    private boolean timeoutNextRequest;

    public synchronized void setUnavailable(boolean unavailable) {
        this.unavailable = unavailable;
    }

    public synchronized void failNextRequestOnce() {
        this.failNextRequest = true;
    }

    public synchronized void timeoutNextRequestOnce() {
        this.timeoutNextRequest = true;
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

    @Override
    public synchronized OpenClawResponse submitRequest(String request) {
        if (!isAvailable()) {
            throw new IllegalStateException("Mock OpenClaw is unavailable");
        }
        if (timeoutNextRequest) {
            timeoutNextRequest = false;
            throw new RuntimeException("MOCK_OPENCLAW_TIMEOUT");
        }
        if (failNextRequest) {
            failNextRequest = false;
            throw new IllegalStateException("Deterministic mock OpenClaw service error");
        }

        String normalized = request == null ? "" : request.trim();
        OpenClawResponse response = new OpenClawResponse();
        response.setStatus("executed");
        if (normalized.toLowerCase().contains("photosynthesis")) {
            response.setResponse("MOCK: Photosynthesis is the process by which plants convert light energy into chemical energy.");
        } else if (normalized.toLowerCase().contains("research")) {
            response.setResponse("MOCK: A deterministic research summary is available for this test request. No external search was performed.");
        } else if (normalized.isBlank()) {
            response.setStatus("clarification_required");
            response.setResponse("Please enter a general question.");
        } else {
            response.setResponse("MOCK: " + normalized);
        }
        return response;
    }
}
