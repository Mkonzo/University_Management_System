
import service.DatabaseConnection;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ConnectionTest {
    public static void main(String[] args) {
        DatabaseConnection db = new DatabaseConnection();
        try {
            Connection conn = db.getConnection();
            System.out.println("Connected to MySQL!");

            // List every table in your database
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SHOW TABLES")) {
                while (rs.next()) {
                    System.out.println("Table: " + rs.getString(1));
                }
            }
        } catch (SQLException e) {
            System.err.println("Database problem: " + e.getMessage());
        } finally {
            db.disconnect();
        }
    }
}