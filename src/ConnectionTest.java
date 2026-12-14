import java.sql.*;

public class ConnectionTest {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/smart_parking";
        String username = "YOUR_USERNAME";
        String password = "YOUR_PASSWORD";

        try {
            Connection conn = DatabaseConnection.getConnection();
            System.out.println("Connection Established...");
            conn.close();
        } catch (SQLException e) {
            System.out.println("ERROR: " + e.getMessage());
        }
    }
}