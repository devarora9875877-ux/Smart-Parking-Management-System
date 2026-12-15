import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {
    public static Connection getConnection() throws SQLException {
        // Each teammate keeps a private db.properties in the project folder.
        Properties settings = new Properties();
        try (FileReader file = new FileReader("db.properties")) {
            settings.load(file);
        } catch (IOException | IllegalArgumentException e) {
            throw new SQLException("Cannot read db.properties. Copy db.properties.example "
                    + "to db.properties in the project folder and enter your MySQL login.", e);
        }

        String url = settings.getProperty("url", "jdbc:mysql://localhost:3306/smart_parking");
        String username = settings.getProperty("username");
        String password = settings.getProperty("password");
        if (url.isBlank() || username == null || username.isBlank() || password == null) {
            throw new SQLException("Check url, username and password in db.properties.");
        }

        return DriverManager.getConnection(url.trim(), username.trim(), password);
    }
}
