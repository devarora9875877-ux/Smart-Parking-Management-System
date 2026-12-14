import java.sql.SQLException;
import java.util.List;

public class ParkingHistory {

    private final HistoryRepository repository;

    public ParkingHistory() {
        repository = new HistoryRepository();
    }

    public void displayHistory() throws SQLException {
        displayRecords(repository.getAllHistory());
    }

    public void displayHistoryByVehicleType(String vehicleType)
            throws SQLException, ParkingException {
        displayRecords(repository.getHistoryByVehicleType(vehicleType));
    }

    public void displayTotalRevenue() throws SQLException {
        System.out.printf("Total simulated revenue: Rs. %.2f%n", repository.getTotalRevenue());
    }

    private void displayRecords(List<String> records) {
        System.out.println("----- PARKING HISTORY -----");
        if (records.isEmpty()) {
            System.out.println("No parking records found.");
            return;
        }

        for (String record : records) {
            System.out.println(record);
        }
    }
}
