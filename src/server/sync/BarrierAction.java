package server.sync;

@FunctionalInterface
public interface BarrierAction {
    int run(CustomTeamBarrier barrier);
}
