package main.java.database;

import main.java.model.Figure;
import main.java.model.Plushie;
import main.java.model.Produk;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ProdukDAO {

    private static final String SELECT_DASAR =
            "SELECT p.id, p.nama, p.harga, p.jumlah, p.jenis, f.bahan, pl.tekstur "
          + "FROM produk p "
          + "LEFT JOIN figure f ON p.id = f.id "
          + "LEFT JOIN plushie pl ON p.id = pl.id ";

    // Membuat objek Figure / Plushie dari satu baris hasil query
    private Produk buatProduk(ResultSet rs) throws SQLException {
        if ("FIGURE".equals(rs.getString("jenis"))) {
            return new Figure(rs.getInt("id"), rs.getString("nama"),
                    rs.getFloat("harga"), rs.getInt("jumlah"), rs.getString("bahan"));
        }
        return new Plushie(rs.getInt("id"), rs.getString("nama"),
                rs.getFloat("harga"), rs.getInt("jumlah"), rs.getString("tekstur"));
    }

    // READ: semua produk (Figure + Plushie)
    public List<Produk> getAll() throws SQLException {
        List<Produk> list = new ArrayList<>();
        String sql = SELECT_DASAR + "ORDER BY p.id";
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(buatProduk(rs));
            }
        }
        return list;
    }

    // READ: produk berdasarkan jenis ("FIGURE" atau "PLUSHIE")
    public List<Produk> getByJenis(String jenis) throws SQLException {
        List<Produk> list = new ArrayList<>();
        String sql = SELECT_DASAR + "WHERE p.jenis = ? ORDER BY p.id";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, jenis);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(buatProduk(rs));
                }
            }
        }
        return list;
    }

    // READ: satu produk berdasarkan id (null jika tidak ada)
    public Produk getById(int id) throws SQLException {
        String sql = SELECT_DASAR + "WHERE p.id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return buatProduk(rs);
                }
            }
        }
        return null;
    }

    // CREATE: diteruskan ke DAO subclass sesuai tipe objek, return id baru
    public int insert(Produk produk) throws SQLException {
        if (produk instanceof Figure) {
            return new FigureDAO().insert((Figure) produk);
        } else if (produk instanceof Plushie) {
            return new PlushieDAO().insert((Plushie) produk);
        }
        throw new SQLException("Jenis produk tidak dikenali.");
    }

    // UPDATE: diteruskan ke DAO subclass sesuai tipe objek
    public boolean update(Produk produk) throws SQLException {
        if (produk instanceof Figure) {
            return new FigureDAO().update((Figure) produk);
        } else if (produk instanceof Plushie) {
            return new PlushieDAO().update((Plushie) produk);
        }
        throw new SQLException("Jenis produk tidak dikenali.");
    }

    // DELETE: hapus di produk, baris figure/plushie ikut terhapus (ON DELETE CASCADE)
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM produk WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // Kurangi stok dalam transaksi yang sedang berjalan (dipakai saat checkout).
    // Return false jika stok tidak cukup.
    public boolean kurangiStok(Connection conn, int id, int qty) throws SQLException {
        String sql = "UPDATE produk SET jumlah = jumlah - ? WHERE id = ? AND jumlah >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, qty);
            ps.setInt(2, id);
            ps.setInt(3, qty);
            return ps.executeUpdate() > 0;
        }
    }

    // Kembalikan stok dalam transaksi yang sedang berjalan (dipakai saat hapus transaksi)
    public void tambahStok(Connection conn, int id, int qty) throws SQLException {
        String sql = "UPDATE produk SET jumlah = jumlah + ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, qty);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }
}