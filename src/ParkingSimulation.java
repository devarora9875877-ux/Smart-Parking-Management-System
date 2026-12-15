import java.util.ArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ParkingSimulation {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        Vehicle[] vehicles;
        try {
            vehicles = loadVehicles(args);
        } catch (IllegalStateException e) {
            System.err.println("Registry lookup failed. Check DatabaseConnection and run ConnectionTest.");
            return;
        }
        if (vehicles == null) {
            return;
        }

        ParkingLot lot = new ParkingLot("Gate demo");
        lot.addFloor(new ParkingFloor(1));
        ParkingManager manager = new ParkingManager(lot);

        // Gates 1 and 2 request the same registration at the same time.
        Vehicle[] requests = {vehicles[0], vehicles[0], vehicles[1], vehicles[2]};
        CyclicBarrier start = new CyclicBarrier(requests.length);
        ExecutorService pool = Executors.newFixedThreadPool(requests.length);
        ArrayList<Future<ParkingTicket>> results = new ArrayList<>();
        try {
            for (int i = 0; i < requests.length; i++) {
                results.add(pool.submit(new ParkingGate(manager, requests[i], start)));
            }
            checkResults(requests, results, manager, lot);
        } finally {
            pool.shutdownNow();
        }
    }

    private static Vehicle[] loadVehicles(String[] args) {
        if (args.length == 0) {
            return new Vehicle[] {
                new Car("PB01AB1234", "Toyota", "Fortuner"),
                new Car("PB02AB1234", "Tata", "Punch"),
                new Bike("PB03AB1234", "Honda", "Shine")
            };
        }
        if (args.length != 3) {
            System.err.println("Supply three distinct registered plates, or none for the offline demo.");
            return null;
        }

        // Finish all registry lookups before starting the gate threads.
        VehicleRegistry registry = new VehicleRegistry();
        Vehicle[] vehicles = new Vehicle[args.length];
        for (int i = 0; i < args.length; i++) {
            vehicles[i] = registry.searchVehicle(args[i]);
            if (vehicles[i] == null) {
                System.err.println("Vehicle not registered: " + args[i]);
                return null;
            }
            for (int j = 0; j < i; j++) {
                if (vehicles[j].getRegistrationNumber().trim()
                        .equalsIgnoreCase(vehicles[i].getRegistrationNumber().trim())) {
                    System.err.println("Supply three distinct registered plates.");
                    return null;
                }
            }
        }
        return vehicles;
    }

    private static void checkResults(Vehicle[] requests, ArrayList<Future<ParkingTicket>> results,
                                     ParkingManager manager, ParkingLot lot)
            throws InterruptedException, ExecutionException {
        ArrayList<String> slotIds = new ArrayList<>();
        ArrayList<String> ticketIds = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            ParkingTicket ticket = results.get(i).get();
            String plate = requests[i].getRegistrationNumber();
            String gate = "Gate " + (i + 1) + " | " + plate + " | ";
            if (ticket == null) {
                if (i >= 2) {
                    throw new IllegalStateException("Unexpected rejection for " + plate);
                }
                System.out.println(gate + "rejected");
                continue;
            }

            ParkingSlot slot = ticket.getParkingSlot();
            if (slotIds.contains(slot.getSlotId()) || ticketIds.contains(ticket.getTicketId())
                    || ticket.getVehicle() != requests[i]
                    || slot.getParkedVehicle() != requests[i]
                    || manager.searchParkedVehicle(plate) != ticket) {
                throw new IllegalStateException("Duplicate or mismatched booking at " + gate);
            }
            slotIds.add(slot.getSlotId());
            ticketIds.add(ticket.getTicketId());
            System.out.println(gate + ticket.getTicketId() + " | " + slot.getSlotId());
        }

        if (ticketIds.size() != 3 || lot.getOccupiedSlots() != 3) {
            throw new IllegalStateException("Expected three active tickets and three occupied slots.");
        }
        System.out.println("PASS: 4 requests, 3 unique tickets, 3 occupied slots, 1 duplicate rejected.");
    }
}
