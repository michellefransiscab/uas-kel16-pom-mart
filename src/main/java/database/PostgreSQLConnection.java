package main.java.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class PostgreSQLConnection {
    private static final String URL      = "jdbc:postgresql://localhost:5432/pom_mart";
    private static final String USER     = "michelle";
    private static final String PASSWORD = "2447";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
