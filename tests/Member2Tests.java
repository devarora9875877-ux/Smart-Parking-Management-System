import java.time.LocalDateTime;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Member2Tests {
    public static void main(String[] args) throws Exception {
        checkInvalidInputs();
        ParkingLot lot = new ParkingLot("Test lot");
        lot.addFloor(new ParkingFloor(1));
        check(!lot.addFloor(new ParkingFloor(1)), "duplicate floor");
        ParkingManager manager = new ParkingManager(lot);
        check(manager.parkVehicle(null) == null, "missing vehicle");

        ParkingTicket first = manager.parkVehicle(new Car("PB01", "Toyota", "Fortuner"));
        check(first != null && first.getParkingSlot().getSlotId().equals("F1-01"), "first car");
        check(manager.parkVehicle(new Car(" pb01 ", "Toyota", "Fortuner")) == null, "duplicate");
        check(manager.exitVehicle("UNKNOWN") == null, "unknown exit");
        check(manager.exitVehicle("PB01", null) == null, "missing exit time");
        check(manager.exitVehicle("PB01", first.getEntryTime().minusSeconds(1)) == null,
                "exit before entry");
        check(manager.searchParkedVehicle("PB01") == first && first.getExitTime() == null,
                "invalid exit keeps the ticket active");

        manager.parkVehicle(new Car("PB02", "Tata", "Punch"));
        competeForLastCarSlot(manager);
        check(lot.getOccupiedSlots() == 3, "three occupied car slots");
        check(manager.parkVehicle(new Car("PB05", "Tata", "Nexon")) == null, "only bikes fit");
        for (int i = 1; i <= 3; i++) {
            check(manager.parkVehicle(new Bike("BIKE" + i, "Honda", "Shine")) != null, "bike entry");
        }
        check(lot.getAvailableSlots() == 0, "full lot");
        check(manager.parkVehicle(new Bike("BIKE4", "Honda", "Shine")) == null, "full lot rejection");

        LocalDateTime billedExit = first.getEntryTime().plusHours(1).plusSeconds(1);
        check(manager.exitVehicle("pb01", billedExit) == first, "completed ticket");
        check(billedExit.equals(first.getExitTime()), "preserve the billing timestamp");
        check(Billing.calculateBillableHours(first.getEntryTime(), first.getExitTime()) == 2,
                "bill the second started hour");
        check(manager.exitVehicle("PB01") == null, "reject repeated exit");
        ParkingTicket next = manager.parkVehicle(new Car("PB05", "Tata", "Nexon"));
        check(next != null && next.getParkingSlot() == first.getParkingSlot(), "reuse released space");
        check(!next.getTicketId().equals(first.getTicketId()), "fresh ticket on reuse");
        check(first.getVehicle().getRegistrationNumber().equals("PB01"), "original vehicle retained");

        lot.addFloor(new ParkingFloor(2));
        ParkingTicket upstairs = manager.parkVehicle(new Car("PB01", "Toyota", "Fortuner"));
        check(upstairs != null && upstairs.getParkingSlot().getSlotId().equals("F2-01"),
                "returning car goes to the next floor");
        check(lot.getOccupiedSlots() == 7 && lot.getAvailableSlots() == 5, "two-floor counts");
        System.out.println("PASS: parking, concurrent allocation, timed exit and slot reuse.");
    }

    private static void checkInvalidInputs() {
        try {
            new ParkingFloor(0);
            throw new AssertionError("Accepted floor zero");
        } catch (IllegalArgumentException expected) {
            // Floor numbers start at one.
        }
        try {
            new ParkingSlot("F1-01", "Truck");
            throw new AssertionError("Accepted a truck slot");
        } catch (IllegalArgumentException expected) {
            // Only car and bike slots are supported.
        }
        ParkingSlot slot = new ParkingSlot("F1-04", "Bike");
        check(!slot.parkVehicle(null), "null vehicle in slot");
        check(!slot.parkVehicle(new Car("PB01", "Tata", "Punch")), "car in bike slot");
        Bike bike = new Bike("PB02", "Honda", "Shine");
        check(slot.parkVehicle(bike), "bike in bike slot");
        check(!slot.parkVehicle(new Bike("PB03", "Honda", "Shine")), "occupied slot");
        check(slot.getParkedVehicle() == bike, "keep the original bike");
    }

    private static void competeForLastCarSlot(ParkingManager manager) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);
        try {
            Future<ParkingTicket> gate1 = pool.submit(
                    new ParkingGate(manager, new Car("PB03", "Tata", "Punch"), start));
            Future<ParkingTicket> gate2 = pool.submit(
                    new ParkingGate(manager, new Car("PB04", "Honda", "City"), start));
            ParkingTicket first = gate1.get();
            ParkingTicket second = gate2.get();
            check((first == null) != (second == null), "exactly one gate gets the last car slot");
        } finally {
            pool.shutdownNow();
        }
    }

    private static void check(boolean passed, String name) {
        if (!passed) {
            throw new AssertionError("Failed: " + name);
        }
    }
}
