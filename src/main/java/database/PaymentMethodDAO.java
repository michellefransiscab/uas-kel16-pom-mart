package main.java.database;

import main.java.model.PaymentMethod;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PaymentMethodDAO {

    // READ
    public List<PaymentMethod> getAll() throws SQLException {
        List<PaymentMethod> list = new ArrayList<>();
        String sql = "SELECT id_metode, nama_metode FROM payment_method ORDER BY id_metode";
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new PaymentMethod(rs.getInt("id_metode"), rs.getString("nama_metode")));
            }
        }
        return list;
    }

    // CREATE (mengembalikan id hasil auto increment)
    public int insert(PaymentMethod pm) throws SQLException {
        String sql = "INSERT INTO payment_method (nama_metode) VALUES (?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, pm.getNamaMetode());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1;
    }

    // UPDATE
    public boolean update(PaymentMethod pm) throws SQLException {
        String sql = "UPDATE payment_method SET nama_metode = ? WHERE id_metode = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pm.getNamaMetode());
            ps.setInt(2, pm.getIdMetode());
            return ps.executeUpdate() > 0;
        }
    }

    // DELETE
    public boolean delete(int idMetode) throws SQLException {
        String sql = "DELETE FROM payment_method WHERE id_metode = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMetode);
            return ps.executeUpdate() > 0;
        }
    }
}
