import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomerRepository {
    public boolean insert(Customer customer) throws SQLException {
        String sql = "INSERT INTO customers "
                + "(customer_id, name, phone_number, registration_number) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {

            statement.setInt(1, customer.getCustomerId());
            statement.setString(2, customer.getName().trim());
            statement.setString(3, customer.getPhoneNumber().trim());
            statement.setString(
                    4, customer.getVehicle().getRegistrationNumber().trim());

            return statement.executeUpdate() == 1;
        }
    }

    public List<Customer> findAll() throws SQLException {
        String sql = "SELECT c.customer_id, c.name, c.phone_number, "
                + "v.registration_number, v.brand, v.vehicle_name, v.vehicle_type "
                + "FROM customers c "
                + "JOIN vehicles v "
                + "ON c.registration_number = v.registration_number";

        List<Customer> customers = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                customers.add(new Customer(
                        result.getInt("customer_id"),
                        result.getString("name"),
                        result.getString("phone_number"),
                        VehicleRepository.readVehicle(result)));
            }
        }
        return customers;
    }
}
