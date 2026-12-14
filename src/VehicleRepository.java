import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class VehicleRepository {
    public boolean insert(Vehicle vehicle) throws SQLException {
        String sql = "INSERT INTO vehicles "
                + "(registration_number, brand, vehicle_name, vehicle_type) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {

            statement.setString(1, vehicle.getRegistrationNumber().trim());
            statement.setString(2, vehicle.getBrand().trim());
            statement.setString(3, vehicle.getVehicleName().trim());
            statement.setString(4, vehicle.getVehicleType());

            return statement.executeUpdate() == 1;
        }
    }

    public Vehicle findByRegistrationNumber(String registrationNumber) throws SQLException {
        String sql = "SELECT registration_number, brand, vehicle_name, vehicle_type "
                + "FROM vehicles WHERE registration_number = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {

            statement.setString(1, registrationNumber.trim());

            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readVehicle(result) : null;
            }
        }
    }

    public List<Vehicle> findAll() throws SQLException {
        String sql = "SELECT registration_number, brand, vehicle_name, vehicle_type FROM vehicles";
        List<Vehicle> vehicles = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                vehicles.add(readVehicle(result));
            }
        }
        return vehicles;
    }

    public boolean delete(String registrationNumber) throws SQLException {
        String sql = "DELETE FROM vehicles WHERE registration_number = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {

            statement.setString(1, registrationNumber.trim());
            return statement.executeUpdate() > 0;
        }
    }

    static Vehicle readVehicle(ResultSet result) throws SQLException {
        String type = result.getString("vehicle_type");
        String number = result.getString("registration_number");
        String brand = result.getString("brand");
        String name = result.getString("vehicle_name");

        if ("Car".equalsIgnoreCase(type)) {
            return new Car(number, brand, name);
        }

        if ("Bike".equalsIgnoreCase(type)) {
            return new Bike(number, brand, name);
        }

        throw new IllegalStateException(
                "Unsupported vehicle type '" + type + "' for registration " + number + ".");
    }
}
