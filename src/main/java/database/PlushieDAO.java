package main.java.database;

import main.java.model.Plushie;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PlushieDAO {

    // READ (JOIN produk + plushie)
    public List<Plushie> getAll() throws SQLException {
        List<Plushie> list = new ArrayList<>();
        String sql = "SELECT p.id, p.nama, p.harga, p.jumlah, f.tekstur "
                   + "FROM produk p JOIN plushie f ON p.id = f.id "
                   + "ORDER BY p.id";
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Plushie(rs.getInt("id"), rs.getString("nama"),
                        rs.getFloat("harga"), rs.getInt("jumlah"), rs.getString("tekstur")));
            }
        }
        return list;
    }

    // CREATE (insert ke produk lalu plushie dalam satu transaksi), return id baru
    public int insert(Plushie f) throws SQLException {
        String sqlProduk = "INSERT INTO produk (nama, harga, jumlah, jenis) VALUES (?, ?, ?, 'PLUSHIE')";
        String sqlPlushie = "INSERT INTO plushie (id, tekstur) VALUES (?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int newId;
                try (PreparedStatement ps = conn.prepareStatement(sqlProduk, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, f.getNama());
                    ps.setFloat(2, f.getHarga());
                    ps.setInt(3, f.getJumlah());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mendapatkan id produk.");
                        }
                        newId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(sqlPlushie)) {
                    ps.setInt(1, newId);
                    ps.setString(2, f.getTekstur());
                    ps.executeUpdate();
                }
                conn.commit();
                return newId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // UPDATE
    public boolean update(Plushie f) throws SQLException {
        String sqlProduk = "UPDATE produk SET nama = ?, harga = ?, jumlah = ? WHERE id = ?";
        String sqlPlushie = "UPDATE plushie SET tekstur = ? WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int rows;
                try (PreparedStatement ps = conn.prepareStatement(sqlProduk)) {
                    ps.setString(1, f.getNama());
                    ps.setFloat(2, f.getHarga());
                    ps.setInt(3, f.getJumlah());
                    ps.setInt(4, f.getId());
                    rows = ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(sqlPlushie)) {
                    ps.setString(1, f.getTekstur());
                    ps.setInt(2, f.getId());
                    ps.executeUpdate();
                }
                conn.commit();
                return rows > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // DELETE (hapus di produk, baris plushie ikut terhapus karena ON DELETE CASCADE)
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM produk WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
