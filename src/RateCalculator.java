public class RateCalculator {

    private static final double CAR_RATE_PER_HOUR = 100.0;
    private static final double BIKE_RATE_PER_HOUR = 50.0;

    public double calculateRate(String vehicleType, int hours) throws ParkingException {
        InputValidator validator = new InputValidator();

        if (!validator.isValidVehicleType(vehicleType)) {
            throw new ParkingException("Unsupported vehicle type. Only Car and Bike are allowed.");
        }

        if (!validator.isValidHours(hours)) {
            throw new ParkingException("Parking hours must be greater than zero.");
        }

        if ("Car".equalsIgnoreCase(vehicleType.trim())) {
            return CAR_RATE_PER_HOUR * hours;
        }

        return BIKE_RATE_PER_HOUR * hours;
    }
}
