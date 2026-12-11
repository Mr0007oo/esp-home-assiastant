package xiaozhi.modules.simulator;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import xiaozhi.common.utils.Result;
import xiaozhi.modules.security.user.SecurityUser;

@Tag(name = "Development Device Simulator")
@RestController
@RequestMapping("/simulator")
@RequiredArgsConstructor
public class SimulatorController {
    private final SimulatorService simulatorService;

    @GetMapping
    @Operation(summary = "读取模拟设备状态")
    public Result<SimulatorState> getState() {
        return new Result<SimulatorState>().ok(simulatorService.snapshot(sessionKey()));
    }

    @PostMapping("/start")
    public Result<SimulatorState> start() {
        return perform(() -> simulatorService.start(sessionKey()));
    }

    @PostMapping("/stop")
    public Result<SimulatorState> stop() {
        return new Result<SimulatorState>().ok(simulatorService.stop(sessionKey()));
    }

    @PostMapping("/request")
    public Result<SimulatorState> startRequest() {
        return perform(() -> simulatorService.startRequest(sessionKey()));
    }

    @PostMapping("/processing")
    public Result<SimulatorState> processing() {
        return perform(() -> simulatorService.setProcessing(sessionKey()));
    }

    @PostMapping("/speaking")
    public Result<SimulatorState> speaking() {
        return perform(() -> simulatorService.setSpeaking(sessionKey()));
    }

    @PostMapping("/playback-complete")
    public Result<SimulatorState> playbackComplete() {
        return perform(() -> simulatorService.completePlayback(sessionKey()));
    }

    @PostMapping("/disconnect")
    public Result<SimulatorState> disconnect() {
        return perform(() -> simulatorService.loseConnection(sessionKey()));
    }

    @PostMapping("/recover")
    public Result<SimulatorState> recover() {
        return perform(() -> simulatorService.recoverConnection(sessionKey()));
    }

    @PostMapping("/error")
    public Result<SimulatorState> error() {
        return perform(() -> simulatorService.simulateError(sessionKey()));
    }

    private Result<SimulatorState> perform(java.util.concurrent.Callable<SimulatorState> action) {
        try {
            return new Result<SimulatorState>().ok(action.call());
        } catch (Exception exception) {
            return new Result<SimulatorState>().error("Simulator action rejected: " + exception.getMessage());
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
