public class Payment {

    private final double amount;
    private final String paymentMethod;
    private String paymentStatus;
    private boolean savedToDatabase;

    public Payment(double amount, String paymentMethod) {
        this.amount = amount;
        this.paymentMethod = paymentMethod == null ? null : paymentMethod.trim();
        this.paymentStatus = "Pending";
        this.savedToDatabase = false;
    }

    public void validate() throws ParkingException {
        InputValidator validator = new InputValidator();

        if (!validator.isValidAmount(amount)) {
            throw new ParkingException("Payment amount must be a positive number.");
        }
        if (!validator.isValidPaymentMethod(paymentMethod)) {
            throw new ParkingException("Unsupported payment method. Use UPI, Cash, or Card.");
        }
    }

    // PaymentRepository calls this only after the database transaction commits.
    void markSavedToDatabase() {
        savedToDatabase = true;
    }

    public void makePayment() throws ParkingException {
        validate();
        if (!savedToDatabase) {
            throw new ParkingException("Payment cannot be confirmed before its database record is saved.");
        }
        paymentStatus = "Successful";

        System.out.println("Payment simulation successful. No real money was transferred.");
        System.out.printf("Amount Paid: Rs. %.2f%n", amount);
        System.out.println("Payment Method: " + paymentMethod);
    }

    public void displayPayment() {
        System.out.printf("Payment Amount: Rs. %.2f%n", amount);
        System.out.println("Payment Method: " + paymentMethod);
        System.out.println("Payment Status: " + paymentStatus);
        System.out.println("Note: This project simulates payment; it does not transfer real money.");
    }

    public double getAmount() {
        return amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }
}
