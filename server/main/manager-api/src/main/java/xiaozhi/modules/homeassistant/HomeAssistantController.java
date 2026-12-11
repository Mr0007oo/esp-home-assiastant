package xiaozhi.modules.homeassistant;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import xiaozhi.common.utils.Result;
import xiaozhi.modules.security.user.SecurityUser;

@Tag(name = "Home Assistant Mock Integration")
@RestController
@RequestMapping("/homeassistant")
@RequiredArgsConstructor
public class HomeAssistantController {
    private final HomeAssistantAdapter adapter;

    @GetMapping
    public Result<HomeAssistantState> getState() {
        return new Result<HomeAssistantState>().ok(adapter.snapshot(sessionKey()));
    }

    @PostMapping("/mock/connect")
    public Result<HomeAssistantState> connectMock() {
        return new Result<HomeAssistantState>().ok(adapter.connectMock(sessionKey()));
    }

    @PostMapping("/disconnect")
    public Result<HomeAssistantState> disconnect() {
        return new Result<HomeAssistantState>().ok(adapter.disconnect(sessionKey()));
    }

    @PostMapping("/unavailable")
    public Result<HomeAssistantState> unavailable() {
        return new Result<HomeAssistantState>().ok(adapter.unavailable(sessionKey()));
    }

    @PostMapping("/recover")
    public Result<HomeAssistantState> recover() {
        return new Result<HomeAssistantState>().ok(adapter.recover(sessionKey()));
    }

    @PostMapping("/error")
    public Result<HomeAssistantState> error() {
        return new Result<HomeAssistantState>().ok(adapter.simulateError(sessionKey()));
    }

    @PostMapping("/error/recover")
    public Result<HomeAssistantState> recoverError() {
        return new Result<HomeAssistantState>().ok(adapter.recoverAfterError(sessionKey()));
    }

    @GetMapping("/entities")
    public Result<List<HomeAssistantEntity>> entities() {
        return performList(() -> adapter.discoverEntities(sessionKey()));
    }

    @GetMapping("/entities/{entityId}")
    public Result<HomeAssistantEntity> entity(@PathVariable String entityId) {
        try {
            return new Result<HomeAssistantEntity>()
                    .ok(adapter.getEntityState(sessionKey(), entityId));
        } catch (Exception exception) {
            return new Result<HomeAssistantEntity>().error(
                    "Home Assistant mock entity lookup rejected: " + exception.getMessage());
        }
    }

    @PostMapping("/intents")
    public Result<HomeAssistantState> intent(@RequestBody HomeAssistantIntentRequest request) {
        try {
            HomeAssistantState state = adapter.processIntent(
                    sessionKey(),
                    request == null ? null : request.getIntent());
            return new Result<HomeAssistantState>().ok(state);
        } catch (Exception exception) {
            return new Result<HomeAssistantState>().error(
                    "Home Assistant intent rejected: " + exception.getMessage());
        }
    }

    private Result<List<HomeAssistantEntity>> performList(
            java.util.concurrent.Callable<List<HomeAssistantEntity>> action) {
        try {
            return new Result<List<HomeAssistantEntity>>().ok(action.call());
        } catch (Exception exception) {
            return new Result<List<HomeAssistantEntity>>().error(
                    "Home Assistant mock unavailable: " + exception.getMessage());
        }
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
