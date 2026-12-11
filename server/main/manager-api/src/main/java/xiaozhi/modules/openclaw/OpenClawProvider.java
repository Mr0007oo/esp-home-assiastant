package xiaozhi.modules.openclaw;

public interface OpenClawProvider {
    boolean connect();
    void disconnect();
    boolean isAvailable();
    OpenClawResponse submitRequest(String request);
}
