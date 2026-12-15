import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Scanner;

public class Main {

    private static Integer readInteger(Scanner sc, String errorMessage) {
        try {
            return Integer.parseInt(sc.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println(errorMessage);
            return null;
        }
    }

    public static void main(String[] args) {

        VehicleRegistry registry = new VehicleRegistry();
        Admin admin = new Admin(1, "ParkingAdmin");

        // Both menus share the same lot and active tickets for the whole session.
        ParkingLot parkingLot = new ParkingLot("Smart Parking Lot");
        parkingLot.addFloor(new ParkingFloor(1));
        parkingLot.addFloor(new ParkingFloor(2));
        ParkingManager parkingManager = new ParkingManager(parkingLot);
        ParkingHistory history = new ParkingHistory();

        Scanner sc = new Scanner(System.in);

        String menuError = "Invalid menu choice. Enter a valid number.";
        Integer choice;

        while (true) {

            System.out.println("\n===== ADMIN MENU =====");
            System.out.println("1. Register Vehicle");
            System.out.println("2. Register Customer");
            System.out.println("3. Display Vehicles");
            System.out.println("4. Display Customers");
            System.out.println("5. Search Vehicle");
            System.out.println("6. Remove Vehicle");
            System.out.println("7. Continue to Parking Module");
            System.out.println("8. Exit Application");
            System.out.print("Enter Choice: ");

            if (!sc.hasNextLine()) return;
            choice = readInteger(sc, menuError);
            if (choice == null) continue;

            switch (choice) {

                case 1:

                    System.out.print("Enter Vehicle Type (Car/Bike): ");
                    String type = sc.nextLine();

                    System.out.print("Enter Registration Number: ");
                    String regNo = sc.nextLine();

                    System.out.print("Enter Brand: ");
                    String brand = sc.nextLine();

                    System.out.print("Enter Vehicle Name: ");
                    String vehicleName = sc.nextLine();

                    Vehicle vehicle;

                    if (type.equalsIgnoreCase("Car")) {
                        vehicle = new Car(regNo, brand, vehicleName);
                    } else if (type.equalsIgnoreCase("Bike")) {
                        vehicle = new Bike(regNo, brand, vehicleName);
                    } else {
                        System.out.println("Invalid Vehicle Type.");
                        break;
                    }

                    admin.registerVehicle(registry, vehicle);
                    break;

                case 2:

                    System.out.print("Enter Customer ID: ");
                    if (!sc.hasNextLine()) return;
                    Integer id = readInteger(sc, "Invalid customer ID. Enter a whole number.");
                    if (id == null) break;

                    System.out.print("Enter Customer Name: ");
                    String name = sc.nextLine();

                    System.out.print("Enter Phone Number: ");
                    String phone = sc.nextLine();

                    System.out.print("Enter Registered Vehicle Number: ");
                    String vehicleNo = sc.nextLine();

                    Vehicle customerVehicle;
                    try {
                        customerVehicle = registry.searchVehicle(vehicleNo);
                    } catch (IllegalStateException e) {
                        System.out.println(e.getMessage() + " Please try again later.");
                        break;
                    }

                    if (customerVehicle == null) {
                        System.out.println("Vehicle not found. Register vehicle first.");
                    } else {

                        Customer customer = new Customer(id, name, phone, customerVehicle);

                        admin.registerCustomer(registry, customer);
                    }

                    break;

                case 3:

                    admin.displayVehicles(registry);

                    break;

                case 4:

                    admin.displayCustomers(registry);

                    break;

                case 5:

                    System.out.print("Enter Registration Number: ");
                    String search = sc.nextLine();

                    admin.searchVehicle(registry, search);

                    break;

                case 6:

                    System.out.print("Enter Registration Number: ");
                    String remove = sc.nextLine();

                    if (parkingManager.searchParkedVehicle(remove) != null) {
                        System.out.println("Cannot remove a parked vehicle. Complete its exit first.");
                    } else {
                        admin.removeVehicle(registry, remove);
                    }

                    break;

                case 7:

                    showParkingMenu(sc, registry, parkingManager, history);
                    break;

                case 8:
                    System.out.println("Exiting application.");
                    sc.close();
                    return;

                default:

                    System.out.println("Invalid Choice.");

            }

        }
    }

    private static void showParkingMenu(Scanner sc, VehicleRegistry registry,
                                        ParkingManager parkingManager, ParkingHistory history) {
        String menuError = "Invalid menu choice. Enter a valid number.";
        Integer parkingChoice;

        while (true) {

            System.out.println("\n===== PARKING MENU =====");
            System.out.println("1. Park Vehicle");
            System.out.println("2. Search Parked Vehicle");
            System.out.println("3. Exit Vehicle");
            System.out.println("4. Display Active Tickets");
            System.out.println("5. Display Parking Status");
            System.out.println("6. Display Parking History");
            System.out.println("7. Display Total Revenue");
            System.out.println("8. Filter History by Vehicle Type");
            System.out.println("9. Back");
            System.out.print("Enter Choice: ");

            if (!sc.hasNextLine()) return;
            parkingChoice = readInteger(sc, menuError);
            if (parkingChoice == null) continue;

            switch (parkingChoice) {

                case 1:

                    System.out.print("Enter Vehicle Registration Number: ");
                    String parkNo = sc.nextLine();

                    Vehicle vehicle;
                    try {
                        vehicle = registry.searchVehicle(parkNo);
                    } catch (IllegalStateException e) {
                        System.out.println(e.getMessage() + " Please try again later.");
                        break;
                    }

                    if (vehicle == null) {

                        System.out.println("Vehicle not registered.");

                    } else {

                        ParkingTicket ticket = parkingManager.parkVehicle(vehicle);

                        if (ticket != null) {

                            System.out.println("Vehicle parked successfully.");

                            ticket.displayTicketDetails();

                        } else {

                            System.out.println("Parking Failed.");

                        }

                    }

                    break;

                case 2:

                    System.out.print("Enter Registration Number: ");
                    String searchNo = sc.nextLine();

                    ParkingTicket foundTicket = parkingManager.searchParkedVehicle(searchNo);

                    if (foundTicket != null) {

                        foundTicket.displayTicketDetails();

                    } else {

                        System.out.println("Vehicle not parked.");

                    }

                    break;

                case 3:

                    System.out.print("Enter Registration Number: ");
                    String exitNo = sc.nextLine();
                    ParkingTicket activeTicket = parkingManager.searchParkedVehicle(exitNo);

                    if (activeTicket == null) {
                        System.out.println("Vehicle not parked.");
                        break;
                    }

                    try {
                        InputValidator validator = new InputValidator();
                        String vehicleNumber = activeTicket.getVehicle().getRegistrationNumber();
                        String vehicleType = activeTicket.getVehicle().getVehicleType();
                        LocalDateTime exitTime = LocalDateTime.now();

                        if (!validator.isValidVehicleNumber(vehicleNumber)) {
                            throw new ParkingException("Invalid vehicle number. Please check the registered vehicle.");
                        }
                        if (!validator.isValidVehicleType(vehicleType)) {
                            throw new ParkingException("Invalid vehicle type. Only Car and Bike are supported.");
                        }

                        int hours = Billing.calculateBillableHours(
                                activeTicket.getEntryTime(), exitTime);
                        Billing bill = new Billing(vehicleNumber, hours);
                        bill.generateBill(vehicleType);

                        System.out.print("Enter Payment Method (UPI/Cash/Card): ");
                        String method = sc.nextLine();
                        Payment payment = new Payment(bill.getTotalAmount(), method);
                        payment.validate();

                        // Save ticket, payment, and history together before confirming payment or exit.
                        PaymentRepository paymentRepository = new PaymentRepository();
                        paymentRepository.savePayment(activeTicket, exitTime, hours, payment);

                        payment.makePayment();
                        payment.displayPayment();

                        ParkingTicket completedTicket = parkingManager.exitVehicle(exitNo, exitTime);
                        if (completedTicket != null) {
                            System.out.println("Vehicle exit completed and history saved.");
                            completedTicket.displayTicketDetails();
                        }
                    }
                    catch (ParkingException e) {
                        System.out.println("Operation failed: " + e.getMessage());
                        System.out.println("Payment was not confirmed. The vehicle remains parked.");
                    }
                    catch (SQLException e) {
                        System.out.println("Database error: " + e.getMessage());
                        System.out.println("Payment was not confirmed and no history was saved.");
                        System.out.println("The vehicle remains parked. Please try again after fixing the database.");
                    }

                    break;

                case 4:

                    parkingManager.displayActiveTickets();

                    break;

                case 5:

                    parkingManager.displayParkingStatus();

                    break;

                case 6:

                    try {
                        history.displayHistory();
                    } catch (SQLException e) {
                        System.out.println("Could not load parking history: " + e.getMessage());
                    }
                    break;

                case 7:

                    try {
                        history.displayTotalRevenue();
                    } catch (SQLException e) {
                        System.out.println("Could not load revenue report: " + e.getMessage());
                    }
                    break;

                case 8:

                    System.out.print("Enter Vehicle Type (Car/Bike): ");
                    String historyType = sc.nextLine();
                    try {
                        history.displayHistoryByVehicleType(historyType);
                    } catch (ParkingException e) {
                        System.out.println("Invalid filter: " + e.getMessage());
                    } catch (SQLException e) {
                        System.out.println("Could not load filtered history: " + e.getMessage());
                    }
                    break;

                case 9:

                    System.out.println("Returning to the admin menu.");
                    return;

                default:

                    System.out.println("Invalid Choice.");

            }

        }
    }
}
