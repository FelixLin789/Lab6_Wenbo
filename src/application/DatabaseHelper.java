package application;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseHelper {

    private static final String DB_URL =
            "jdbc:mysql://127.0.0.1:3306/lotto_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "070809";

    public static int saveLottoResult(int minNumber, int maxNumber, int quantity, String generatedNumbers)
            throws SQLException {

        String sql = "INSERT INTO lotto_results (minimum_number, maximum_number, quantity, generated_numbers) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, minNumber);
            stmt.setInt(2, maxNumber);
            stmt.setInt(3, quantity);
            stmt.setString(4, generatedNumbers);

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new SQLException("Insert failed: no rows affected.");
            }

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            return -1;
        }
    }
}