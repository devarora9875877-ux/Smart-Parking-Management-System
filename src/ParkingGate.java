import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;

public class ParkingGate implements Callable<ParkingTicket> {
    private final ParkingManager manager;
    private final Vehicle vehicle;
    private final CyclicBarrier start;

    public ParkingGate(ParkingManager manager, Vehicle vehicle, CyclicBarrier start) {
        this.manager = manager;
        this.vehicle = vehicle;
        this.start = start;
    }

    @Override
    public ParkingTicket call() throws InterruptedException, BrokenBarrierException {
        // Wait for every gate before competing for a parking space.
        start.await();
        return manager.parkVehicle(vehicle);
    }
}
