public class ParkingSlot {
    private String slotId;
    private String slotType;
    private Vehicle parkedVehicle;

    public ParkingSlot(String slotId, String slotType) {
        if (slotId == null || slotId.trim().isEmpty()) {
            throw new IllegalArgumentException("Slot ID is required.");
        }
        if ("Car".equalsIgnoreCase(slotType)) {
            this.slotType = "Car";
        } else if ("Bike".equalsIgnoreCase(slotType)) {
            this.slotType = "Bike";
        } else {
            throw new IllegalArgumentException("Slot type must be Car or Bike.");
        }
        this.slotId = slotId.trim();
        this.parkedVehicle = null;
    }

    public String getSlotId() {
        return slotId;
    }

    public String getSlotType() {
        return slotType;
    }

    public synchronized boolean isAvailable() {
        return parkedVehicle == null;
    }

    public synchronized Vehicle getParkedVehicle() {
        return parkedVehicle;
    }

    public synchronized boolean parkVehicle(Vehicle vehicle) {
        if (vehicle == null || !isAvailable()) {
            return false;
        }
        if (!slotType.equalsIgnoreCase(vehicle.getVehicleType())) {
            return false;
        }

        parkedVehicle = vehicle;
        return true;
    }

    public synchronized void removeVehicle() {
        parkedVehicle = null;
    }

    public synchronized void displaySlotDetails() {
        if (isAvailable()) {
            System.out.println(slotId + " (" + slotType + ") - Available");
        } else {
            System.out.println(slotId + " (" + slotType + ") - Occupied by "
                    + parkedVehicle.getRegistrationNumber());
        }
    }
}
