package xiaozhi.modules.routing;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import xiaozhi.common.utils.Result;
import xiaozhi.modules.security.user.SecurityUser;

@Tag(name = "Unified Assistant Routing")
@RestController
@RequestMapping("/routing")
@RequiredArgsConstructor
public class UnifiedRoutingController {
    private final UnifiedRequestRouter router;

    @PostMapping
    public Result<UnifiedRoutingResult> route(@RequestBody UnifiedRequest request) {
        UnifiedRoutingResult result = router.route(
                sessionKey(), request == null ? null : request.getRequest());
        return new Result<UnifiedRoutingResult>().ok(result);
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
