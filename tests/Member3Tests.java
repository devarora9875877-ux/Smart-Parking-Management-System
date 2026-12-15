import java.time.LocalDateTime;
import java.util.UUID;
import java.sql.SQLException;

public class Member3Tests {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        testInputValidator();
        testBillableHourBoundaries();
        testRateCalculator();
        testBillingValidation();
        testPaymentValidation();

        if (args.length > 0 && "--test-db-failure".equals(args[0])) {
            testDatabaseFailureKeepsPaymentPending();
        }

        System.out.println("Member 3 tests passed: " + passed);
    }

    private static void testInputValidator() {
        InputValidator validator = new InputValidator();
        check(!validator.isValidVehicleNumber(null), "null vehicle number is invalid");
        check(!validator.isValidVehicleType(null), "null vehicle type is invalid");
        check(!validator.isValidPaymentMethod(null), "null payment method is invalid");
        check(!validator.isValidHours(0), "zero hours are invalid");
        check(!validator.isValidHours(-1), "negative hours are invalid");
        check(!validator.isValidAmount(0), "zero amount is invalid");
        check(!validator.isValidAmount(-10), "negative amount is invalid");
        check(!validator.isValidAmount(Double.NaN), "NaN amount is invalid");
        check(validator.isValidPaymentMethod(" upi "), "UPI is accepted case-insensitively");
        check(validator.isValidPaymentMethod("Cash"), "Cash is accepted");
        check(validator.isValidPaymentMethod("Card"), "Card is accepted");
    }

    private static void testBillableHourBoundaries() throws ParkingException {
        LocalDateTime entry = LocalDateTime.of(2026, 1, 1, 10, 0);

        check(Billing.calculateBillableHours(entry, entry.plusMinutes(30)) == 1,
                "a stay under one hour is billed as one hour");
        check(Billing.calculateBillableHours(entry, entry.plusHours(1)) == 1,
                "exactly one hour is billed as one hour");
        check(Billing.calculateBillableHours(entry, entry.plusHours(1).plusSeconds(1)) == 2,
                "a stay just over one hour is billed as two hours");
        check(Billing.calculateBillableHours(entry, entry.plusHours(2)) == 2,
                "exactly two hours is billed as two hours");
    }

    private static void testRateCalculator() throws Exception {
        RateCalculator calculator = new RateCalculator();
        check(calculator.calculateRate("Car", 1) == 100.0, "car rate is Rs. 100 per hour");
        check(calculator.calculateRate("Bike", 2) == 100.0, "bike rate is Rs. 50 per hour");

        expectParkingException(() -> calculator.calculateRate("Truck", 1),
                "unsupported vehicle type is rejected");
        expectParkingException(() -> calculator.calculateRate("Car", 0),
                "zero billing hours are rejected");
        expectParkingException(() -> calculator.calculateRate("Car", -1),
                "negative billing hours are rejected");
        expectParkingException(() -> calculator.calculateRate(null, 1),
                "null vehicle type is rejected");
    }

    private static void testBillingValidation() throws Exception {
        expectParkingException(() -> new Billing("PB01AB1234", 0),
                "Billing rejects nonpositive hours");
        expectParkingException(() -> new Billing("   ", 1),
                "Billing rejects an empty vehicle number");

        Billing bill = new Billing("PB01AB1234", 2);
        bill.generateBill("Car");
        check(bill.getTotalAmount() == 200.0, "two-hour car bill is Rs. 200");

        Billing invalidTypeBill = new Billing("PB01AB1234", 1);
        expectParkingException(() -> invalidTypeBill.generateBill("Truck"),
                "Billing rejects unsupported vehicle type");
    }

    private static void testPaymentValidation() throws Exception {
        Payment valid = new Payment(100, "UPI");
        valid.validate();
        check("Pending".equals(valid.getPaymentStatus()),
                "validating payment does not mark it successful before database save");
        expectParkingException(() -> valid.makePayment(),
                "payment cannot be confirmed before the database save");
        check("Pending".equals(valid.getPaymentStatus()),
                "payment stays pending when confirmation is attempted before persistence");

        expectParkingException(() -> new Payment(0, "Cash").makePayment(),
                "zero payment amount is rejected");
        expectParkingException(() -> new Payment(-1, "Card").makePayment(),
                "negative payment amount is rejected");
        expectParkingException(() -> new Payment(10, "Cheque").makePayment(),
                "unsupported payment method is rejected");
        expectParkingException(() -> new Payment(10, null).makePayment(),
                "null payment method is rejected");

    }


    private static void testDatabaseFailureKeepsPaymentPending() throws Exception {
        String fakeRegistration = "M3" + UUID.randomUUID().toString().replace("-", "").substring(0, 30);
        Vehicle fakeVehicle = new Car(fakeRegistration, "Test", "Test Vehicle");
        ParkingLot lot = new ParkingLot("Test Lot");
        lot.addFloor(new ParkingFloor(1));
        ParkingManager manager = new ParkingManager(lot);
        ParkingTicket ticket = manager.parkVehicle(fakeVehicle);
        check(ticket != null, "test vehicle is active before database failure");
        Payment payment = new Payment(100, "Cash");

        try {
            new PaymentRepository().savePayment(ticket, LocalDateTime.now(), 1, payment);
        } catch (SQLException expectedDatabaseFailure) {
            check("Pending".equals(payment.getPaymentStatus()),
                    "database failure leaves payment pending");
            check(manager.searchParkedVehicle(fakeRegistration) == ticket,
                    "database failure leaves the vehicle parked");
            check(ticket.getExitTime() == null,
                    "database failure does not complete the ticket");
            System.out.println("Expected database failure observed: "
                    + expectedDatabaseFailure.getMessage());
            return;
        }

        throw new AssertionError("Expected the database save to fail for a vehicle "
                + "that is not registered in the vehicles table.");
    }

    private static void expectParkingException(ThrowingAction action, String message)
            throws Exception {
        try {
            action.run();
            throw new AssertionError("Test failed: " + message + " (no exception thrown)");
        } catch (ParkingException expected) {
            passed++;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Test failed: " + message);
        }
        passed++;
    }

    private interface ThrowingAction {
        void run() throws Exception;
    }
}
