import java.time.Duration;
import java.time.LocalDateTime;

public class Billing {

    private final String vehicleNumber;
    private final int parkingHours;
    private double totalAmount;

    public Billing(String vehicleNumber, int parkingHours) throws ParkingException {
        InputValidator validator = new InputValidator();

        if (!validator.isValidVehicleNumber(vehicleNumber)) {
            throw new ParkingException("Vehicle number cannot be empty.");
        }
        if (!validator.isValidHours(parkingHours)) {
            throw new ParkingException("Parking hours must be greater than zero.");
        }

        this.vehicleNumber = vehicleNumber.trim();
        this.parkingHours = parkingHours;
    }

    // Every started hour is charged as a full hour. A very short stay costs one hour.
    public static int calculateBillableHours(LocalDateTime entryTime,
                                             LocalDateTime exitTime) throws ParkingException {
        if (entryTime == null || exitTime == null || exitTime.isBefore(entryTime)) {
            throw new ParkingException("Invalid parking entry or exit time.");
        }

        Duration duration = Duration.between(entryTime, exitTime);
        long seconds = duration.getSeconds();
        if (duration.getNano() > 0) {
            seconds++;
        }

        long hours = Math.max(1L, (seconds + 3599L) / 3600L);
        if (hours > Integer.MAX_VALUE) {
            throw new ParkingException("Parking duration is too large to calculate.");
        }
        return (int) hours;
    }

    public void generateBill(String vehicleType) throws ParkingException {
        RateCalculator calculator = new RateCalculator();
        totalAmount = calculator.calculateRate(vehicleType, parkingHours);

        System.out.println("----- PARKING BILL -----");
        System.out.println("Vehicle Number: " + vehicleNumber);
        System.out.println("Parking Hours: " + parkingHours);
        System.out.printf("Total Amount: Rs. %.2f%n", totalAmount);
    }

    public double getTotalAmount() {
        return totalAmount;
    }
}
