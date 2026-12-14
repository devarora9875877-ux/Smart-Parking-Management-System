public class Admin {

    private int adminId;
    private String username;

    public Admin(int adminId, String username) {
        this.adminId = adminId;
        this.username = username;
    }

    public void displayAdminDetails() {
        System.out.println("Admin ID: " + adminId);
        System.out.println("Username: " + username);
    }

    public void registerVehicle(VehicleRegistry registry, Vehicle vehicle) {
        if (registry.registerVehicle(vehicle)) {
            System.out.println("Vehicle registered successfully.");
        } else {
            System.out.println(
                    "Vehicle registration failed. Check the details or registration number.");
        }
    }

    public void registerCustomer(VehicleRegistry registry, Customer customer) {
        try {
            if (registry.registerCustomer(customer)) {
                System.out.println("Customer registered successfully.");
            } else {
                System.out.println("Customer registration failed. Check the details.");
            }
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + " Please try again later.");
        }
    }

    public void displayVehicles(VehicleRegistry registry) {
        registry.displayAllVehicles();
    }

    public void displayCustomers(VehicleRegistry registry) {
        try {
            registry.displayAllCustomers();
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + " Please try again later.");
        }
    }

    public void searchVehicle(VehicleRegistry registry, String registrationNumber) {
        Vehicle vehicle;
        try {
            vehicle = registry.searchVehicle(registrationNumber);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + " Please try again later.");
            return;
        }

        if (vehicle != null) {
            vehicle.displayDetails();
        } else {
            System.out.println("Vehicle not found.");
        }
    }

    public void removeVehicle(VehicleRegistry registry, String registrationNumber) {
        if (registry.removeVehicle(registrationNumber)) {
            System.out.println("Vehicle removed successfully.");
        } else {
            System.out.println(
                    "Vehicle was not removed. It may not exist or may be linked to a customer.");
        }
    }
}
