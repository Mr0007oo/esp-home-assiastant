package xiaozhi.modules.openclaw;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import xiaozhi.common.utils.Result;
import xiaozhi.modules.security.user.SecurityUser;

@Tag(name = "OpenClaw Mock Integration")
@RestController
@RequestMapping("/openclaw")
@RequiredArgsConstructor
public class OpenClawController {
    private final OpenClawAdapter adapter;

    @GetMapping
    public Result<OpenClawState> getState() {
        return new Result<OpenClawState>().ok(adapter.snapshot(sessionKey()));
    }

    @PostMapping("/mock/connect")
    public Result<OpenClawState> connectMock() {
        return new Result<OpenClawState>().ok(adapter.connectMock(sessionKey()));
    }

    @PostMapping("/disconnect")
    public Result<OpenClawState> disconnect() {
        return new Result<OpenClawState>().ok(adapter.disconnect(sessionKey()));
    }

    @PostMapping("/unavailable")
    public Result<OpenClawState> unavailable() {
        return new Result<OpenClawState>().ok(adapter.unavailable(sessionKey()));
    }

    @PostMapping("/recover")
    public Result<OpenClawState> recover() {
        return new Result<OpenClawState>().ok(adapter.recover(sessionKey()));
    }

    @PostMapping("/error")
    public Result<OpenClawState> error() {
        return new Result<OpenClawState>().ok(adapter.simulateError(sessionKey()));
    }

    @PostMapping("/timeout")
    public Result<OpenClawState> timeout() {
        return new Result<OpenClawState>().ok(adapter.simulateTimeout(sessionKey()));
    }

    @PostMapping("/requests")
    public Result<OpenClawState> submitRequest(@RequestBody OpenClawRequest request) {
        return new Result<OpenClawState>().ok(adapter.submitRequest(
                sessionKey(), request == null ? null : request.getRequest()));
    }

    private String sessionKey() {
        String token = SecurityUser.getToken();
        if (token != null && !token.isBlank()) {
            return "token:" + token;
        }
        Long userId = SecurityUser.getUserId();
        return userId == null || userId == 0L ? "unassigned" : "user:" + userId;
    }
}
