package xiaozhi.modules.simulator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SimulatorServiceTest {
    @Test
    void completeLifecycleReturnsToListening() {
        SimulatorService simulator = new SimulatorService();

        SimulatorState state = simulator.start();
        assertTrue(state.isSimulationActive());
        assertFalse(state.isPhysicalDevice());
        assertEquals(SimulatorState.Connectivity.SIMULATED, state.getConnectivity());

        state = simulator.startRequest();
        assertEquals(SimulatorState.Activity.LISTENING, state.getActivity());

        state = simulator.setProcessing();
        assertEquals(SimulatorState.Activity.PROCESSING, state.getActivity());

        state = simulator.setSpeaking();
        assertEquals(SimulatorState.Activity.SPEAKING, state.getActivity());
        assertTrue(state.getLastResponse().contains("did not use"));

        state = simulator.completePlayback();
        assertEquals(SimulatorState.Activity.LISTENING, state.getActivity());
        assertEquals("completed", state.getRequestLifecycle());

        simulator.startRequest();
    }

    @Test
    void invalidOverlappingTransitionIsRejected() {
        SimulatorService simulator = new SimulatorService();
        simulator.start();
        simulator.startRequest();

        assertThrows(IllegalStateException.class, simulator::setSpeaking);
        assertThrows(IllegalStateException.class, simulator::completePlayback);
        assertThrows(IllegalStateException.class, simulator::startRequest);
    }

    @Test
    void disconnectedAndErrorStatesDoNotAcceptRequests() {
        SimulatorService simulator = new SimulatorService();
        simulator.start();

        simulator.loseConnection();
        assertEquals(SimulatorState.Connectivity.DISCONNECTED, simulator.snapshot().getConnectivity());
        assertThrows(IllegalStateException.class, simulator::startRequest);

        SimulatorState recovered = simulator.recoverConnection();
        assertEquals(SimulatorState.Connectivity.SIMULATED, recovered.getConnectivity());
        assertEquals(SimulatorState.Activity.IDLE, recovered.getActivity());

        SimulatorState error = simulator.simulateError();
        assertEquals(SimulatorState.Connectivity.ERROR, error.getConnectivity());
        assertEquals("Deterministic simulated service failure", error.getErrorMessage());
        assertThrows(IllegalStateException.class, simulator::startRequest);
    }

    @Test
    void stopAndRestartAreExplicit() {
        SimulatorService simulator = new SimulatorService();
        simulator.start();
        SimulatorState stopped = simulator.stop();
        assertFalse(stopped.isSimulationActive());
        assertEquals(SimulatorState.Connectivity.UNAVAILABLE, stopped.getConnectivity());
        assertThrows(IllegalStateException.class, simulator::startRequest);

        SimulatorState restarted = simulator.start();
        assertTrue(restarted.isSimulationActive());
        assertFalse(restarted.isPhysicalDevice());
    }

    @Test
    void simulatorSessionsRemainIsolated() {
        SimulatorService simulator = new SimulatorService();

        simulator.start("user-a");
        SimulatorState stateA = simulator.startRequest("user-a");
        assertEquals(SimulatorState.Activity.LISTENING, stateA.getActivity());

        SimulatorState stateB = simulator.snapshot("user-b");
        assertFalse(stateB.isSimulationActive());
        assertEquals(SimulatorState.Connectivity.UNAVAILABLE, stateB.getConnectivity());
    }
}
