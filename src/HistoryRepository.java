import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class HistoryRepository {

    // Called by PaymentRepository with the same connection and transaction.
    void insertHistory(Connection connection, long ticketId) throws SQLException {
        String sql = "INSERT INTO parking_history (ticket_id) VALUES (?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ticketId);
            statement.executeUpdate();
        }
    }

    public List<String> getAllHistory() throws SQLException {
        return getHistory(null);
    }

    public List<String> getHistoryByVehicleType(String vehicleType)
            throws SQLException, ParkingException {
        if (!new InputValidator().isValidVehicleType(vehicleType)) {
            throw new ParkingException("Choose a valid vehicle type: Car or Bike.");
        }
        return getHistory(vehicleType.trim());
    }

    private List<String> getHistory(String vehicleType) throws SQLException {
        List<String> records = new ArrayList<>();
        String sql = "SELECT pt.ticket_reference, v.registration_number, v.vehicle_type, "
                + "pt.parking_hours, pt.total_amount, p.payment_method, p.payment_status, "
                + "pt.entry_time, pt.exit_time "
                + "FROM parking_history ph "
                + "JOIN parking_tickets pt ON ph.ticket_id = pt.id "
                + "JOIN vehicles v ON pt.registration_number = v.registration_number "
                + "JOIN payments p ON p.ticket_id = pt.id";

        if (vehicleType != null) {
            sql += " WHERE v.vehicle_type = ?";
        }
        sql += " ORDER BY pt.id DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (vehicleType != null) {
                statement.setString(1, vehicleType);
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String record = "Ticket: " + result.getString("ticket_reference")
                            + ", Vehicle: " + result.getString("registration_number")
                            + ", Type: " + result.getString("vehicle_type")
                            + ", Hours: " + result.getInt("parking_hours")
                            + ", Amount: Rs. " + String.format("%.2f", result.getDouble("total_amount"))
                            + ", Payment: " + result.getString("payment_method")
                            + " (" + result.getString("payment_status") + ")"
                            + ", Entry: " + result.getTimestamp("entry_time")
                            + ", Exit: " + result.getTimestamp("exit_time");
                    records.add(record);
                }
            }
        }
        return records;
    }

    public double getTotalRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total_revenue "
                + "FROM payments WHERE payment_status = 'SUCCESSFUL'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getDouble("total_revenue");
        }
    }
}
