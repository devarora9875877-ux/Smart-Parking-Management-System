public class InputValidator {

    public boolean isValidVehicleNumber(String vehicleNumber) {
        return vehicleNumber != null && !vehicleNumber.trim().isEmpty();
    }

    public boolean isValidHours(int hours) {
        return hours > 0;
    }

    public boolean isValidVehicleType(String vehicleType) {
        if (vehicleType == null) {
            return false;
        }

        String type = vehicleType.trim();
        return "Car".equalsIgnoreCase(type) || "Bike".equalsIgnoreCase(type);
    }

    public boolean isValidPaymentMethod(String paymentMethod) {
        if (paymentMethod == null) {
            return false;
        }

        String method = paymentMethod.trim();
        return "UPI".equalsIgnoreCase(method)
                || "Cash".equalsIgnoreCase(method)
                || "Card".equalsIgnoreCase(method);
    }

    public boolean isValidAmount(double amount) {
        return Double.isFinite(amount) && amount > 0;
    }
}
