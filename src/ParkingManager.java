import java.time.LocalDateTime;
import java.util.ArrayList;

public class ParkingManager {
    private ParkingLot parkingLot;
    private ArrayList<ParkingTicket> activeTickets;
    private int ticketCounter;

    public ParkingManager(ParkingLot parkingLot) {
        if (parkingLot == null) {
            throw new IllegalArgumentException("A parking lot is required.");
        }
        this.parkingLot = parkingLot;
        activeTickets = new ArrayList<ParkingTicket>();
        ticketCounter = 1;
    }

    // All gates share this manager. Check, allocate and issue a ticket together.
    public synchronized ParkingTicket parkVehicle(Vehicle vehicle) {
        if (vehicle == null || isBlank(vehicle.getRegistrationNumber())
                || isBlank(vehicle.getBrand()) || isBlank(vehicle.getVehicleName())) {
            return null;
        }

        String vehicleType = vehicle.getVehicleType();
        if (!"Car".equalsIgnoreCase(vehicleType) && !"Bike".equalsIgnoreCase(vehicleType)) {
            return null;
        }

        if (searchParkedVehicle(vehicle.getRegistrationNumber()) != null) {
            return null;
        }

        ParkingSlot slot = parkingLot.findAvailableSlot(vehicleType);
        if (slot == null || !slot.parkVehicle(vehicle)) {
            return null;
        }

        String ticketId = "T" + ticketCounter;
        ParkingTicket ticket = new ParkingTicket(ticketId, vehicle, slot, LocalDateTime.now());
        activeTickets.add(ticket);
        ticketCounter++;
        return ticket;
    }

    public synchronized ParkingTicket exitVehicle(String registrationNumber) {
        return exitVehicle(registrationNumber, LocalDateTime.now());
    }

    // Billing and parking must use the same exit time for this visit.
    public synchronized ParkingTicket exitVehicle(String registrationNumber, LocalDateTime exitTime) {
        if (exitTime == null) {
            return null;
        }

        int ticketIndex = findTicketIndex(registrationNumber);
        if (ticketIndex == -1) {
            return null;
        }

        ParkingTicket ticket = activeTickets.get(ticketIndex);
        if (exitTime.isBefore(ticket.getEntryTime())) {
            return null;
        }
        ticket.setExitTime(exitTime);
        ticket.getParkingSlot().removeVehicle();
        activeTickets.remove(ticketIndex);
        return ticket;
    }

    public synchronized ParkingTicket searchParkedVehicle(String registrationNumber) {
        int ticketIndex = findTicketIndex(registrationNumber);
        if (ticketIndex == -1) {
            return null;
        }
        return activeTickets.get(ticketIndex);
    }

    private int findTicketIndex(String registrationNumber) {
        if (isBlank(registrationNumber)) {
            return -1;
        }

        String searchNumber = registrationNumber.trim();
        for (int i = 0; i < activeTickets.size(); i++) {
            Vehicle vehicle = activeTickets.get(i).getVehicle();
            if (vehicle.getRegistrationNumber().trim().equalsIgnoreCase(searchNumber)) {
                return i;
            }
        }
        return -1;
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    public synchronized void displayActiveTickets() {
        if (activeTickets.isEmpty()) {
            System.out.println("No active parking tickets.");
        }
        for (int i = 0; i < activeTickets.size(); i++) {
            activeTickets.get(i).displayTicketDetails();
        }
    }

    public synchronized void displayParkingStatus() {
        parkingLot.displayParkingStatus();
    }
}
