import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;

public class VehicleRegistry {
    private final VehicleRepository vehicleRepository = new VehicleRepository();
    private final CustomerRepository customerRepository = new CustomerRepository();

    public boolean registerVehicle(Vehicle vehicle) {
        if (vehicle == null
                || isBlank(vehicle.getRegistrationNumber())
                || isBlank(vehicle.getBrand())
                || isBlank(vehicle.getVehicleName())) {
            return false;
        }

        String type = vehicle.getVehicleType();
        if (!"Car".equalsIgnoreCase(type) && !"Bike".equalsIgnoreCase(type)) {
            System.out.println("Unsupported vehicle type: " + type);
            return false;
        }

        try {
            return vehicleRepository.insert(vehicle);
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("That registration number is already registered.");
            return false;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public boolean registerCustomer(Customer customer) {
        if (customer == null
                || customer.getVehicle() == null
                || isBlank(customer.getVehicle().getRegistrationNumber())
                || isBlank(customer.getName())
                || isBlank(customer.getPhoneNumber())) {
            return false;
        }

        try {
            return customerRepository.insert(customer);
        } catch (SQLException e) {
            throw new IllegalStateException("Database error while registering the customer.", e);
        }
    }

    public Vehicle searchVehicle(String registrationNumber) {
        if (isBlank(registrationNumber)) {
            return null;
        }

        try {
            return vehicleRepository.findByRegistrationNumber(registrationNumber);
        } catch (SQLException e) {
            throw new IllegalStateException("Database error while searching for a vehicle.", e);
        }
    }

    public boolean removeVehicle(String registrationNumber) {
        if (isBlank(registrationNumber)) {
            System.out.println("Enter a registration number.");
            return false;
        }

        try {
            if (!vehicleRepository.delete(registrationNumber)) {
                System.out.println("Vehicle not found.");
                return false;
            }
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            // MySQL reports the name of the foreign key that blocked the delete.
            String reason = e.getMessage();
            if (reason != null && reason.contains("fk_parking_ticket_vehicle")) {
                System.out.println("Cannot remove this vehicle because it has saved parking history.");
            } else if (reason != null && reason.contains("fk_customer_vehicle")) {
                System.out.println("Cannot remove this vehicle because a customer is linked to it.");
            } else {
                System.out.println("Cannot remove this vehicle because other records refer to it.");
            }
            return false;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public void displayAllVehicles() {
        try {
            List<Vehicle> vehicles = vehicleRepository.findAll();
            if (vehicles.isEmpty()) {
                System.out.println("No vehicles registered.");
            }
            for (Vehicle vehicle : vehicles) {
                vehicle.displayDetails();
                System.out.println("--------------------");
            }
        } catch (SQLException | IllegalStateException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    public void displayAllCustomers() {
        try {
            List<Customer> customers = customerRepository.findAll();
            if (customers.isEmpty()) {
                System.out.println("No customers registered.");
            }
            for (Customer customer : customers) {
                customer.displayCustomerDetails();
                System.out.println("--------------------");
            }
        } catch (SQLException | IllegalStateException e) {
            throw new IllegalStateException("Database error while listing customers.", e);
        }
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
