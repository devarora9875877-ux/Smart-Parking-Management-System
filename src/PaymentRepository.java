import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class PaymentRepository {

    private final HistoryRepository historyRepository = new HistoryRepository();

    // Saves the completed ticket, payment, and history row as one database transaction.
    public void savePayment(ParkingTicket ticket, LocalDateTime exitTime,
                            int parkingHours, Payment payment)
            throws SQLException, ParkingException {

        if (ticket == null || ticket.getVehicle() == null
                || ticket.getParkingSlot() == null || ticket.getEntryTime() == null
                || exitTime == null) {
            throw new ParkingException("A completed parking ticket is required for payment.");
        }
        InputValidator validator = new InputValidator();
        if (!validator.isValidVehicleNumber(ticket.getVehicle().getRegistrationNumber())) {
            throw new ParkingException("Vehicle number cannot be empty.");
        }
        if (!validator.isValidVehicleType(ticket.getVehicle().getVehicleType())) {
            throw new ParkingException("Unsupported vehicle type. Only Car and Bike are allowed.");
        }
        if (!validator.isValidHours(parkingHours)) {
            throw new ParkingException("Parking hours must be greater than zero.");
        }
        if (exitTime.isBefore(ticket.getEntryTime())) {
            throw new ParkingException("Exit time cannot be before entry time.");
        }
        if (payment == null) {
            throw new ParkingException("Payment details are missing.");
        }
        payment.validate();

        String ticketSql = "INSERT INTO parking_tickets "
                + "(ticket_reference, registration_number, vehicle_type, slot_id, "
                + "entry_time, exit_time, parking_hours, total_amount) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String paymentSql = "INSERT INTO payments "
                + "(ticket_id, amount, payment_method, payment_status) "
                + "VALUES (?, ?, ?, 'SUCCESSFUL')";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                long savedTicketId;
                try (PreparedStatement statement = connection.prepareStatement(
                        ticketSql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, ticket.getTicketId());
                    statement.setString(2, ticket.getVehicle().getRegistrationNumber());
                    statement.setString(3, ticket.getVehicle().getVehicleType());
                    statement.setString(4, ticket.getParkingSlot().getSlotId());
                    statement.setTimestamp(5, Timestamp.valueOf(ticket.getEntryTime()));
                    statement.setTimestamp(6, Timestamp.valueOf(exitTime));
                    statement.setInt(7, parkingHours);
                    statement.setDouble(8, payment.getAmount());
                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("The database did not return a parking ticket ID.");
                        }
                        savedTicketId = keys.getLong(1);
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(paymentSql)) {
                    statement.setLong(1, savedTicketId);
                    statement.setDouble(2, payment.getAmount());
                    statement.setString(3, payment.getPaymentMethod());
                    statement.executeUpdate();
                }

                historyRepository.insertHistory(connection, savedTicketId);
                connection.commit();
                payment.markSavedToDatabase();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }
    }
}
