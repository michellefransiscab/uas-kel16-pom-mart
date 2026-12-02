package main.java.database;

import main.java.model.Figure;
import main.java.model.Member;
import main.java.model.PaymentMethod;
import main.java.model.Penjualan;
import main.java.model.Plushie;
import main.java.model.Produk;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PenjualanDAO {

    private static final DateTimeFormatter FORMAT_WAKTU =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // READ: semua penjualan (header + member + payment + detail produk)
    public List<Penjualan> getAll() throws SQLException {
        List<Penjualan> list = new ArrayList<>();
        String sql = "SELECT p.nomor_struk, p.nama_toko, p.alamat_toko, p.npwp, p.waktu, "
                   + "       p.subtotal, p.diskon, p.ppn, p.total, p.points_earned, p.shopping_bag, "
                   + "       p.listproduk, p.jumlah_produk, p.harga_satuan, "
                   + "       pm.id_metode, pm.nama_metode, m.id_member, m.poin "
                   + "FROM penjualan p "
                   + "JOIN payment_method pm ON p.id_metode = pm.id_metode "
                   + "LEFT JOIN member m ON p.id_member = m.id_member "
                   + "ORDER BY p.waktu DESC";
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                PaymentMethod pm = new PaymentMethod(rs.getInt("id_metode"), rs.getString("nama_metode"));

                Member member = null;
                String idMember = rs.getString("id_member");
                if (idMember != null) {
                    member = new Member(idMember, rs.getInt("poin"));
                }

                Timestamp ts = rs.getTimestamp("waktu");
                String waktu = ts.toLocalDateTime().format(FORMAT_WAKTU);

                Penjualan pj = new Penjualan(
                        rs.getString("nomor_struk"), waktu,
                        rs.getString("nama_toko"), rs.getString("alamat_toko"), rs.getString("npwp"),
                        rs.getFloat("subtotal"), rs.getFloat("diskon"), rs.getFloat("ppn"),
                        rs.getFloat("total"), rs.getInt("points_earned"),
                        rs.getBoolean("shopping_bag"), pm, member);
                list.add(pj);

                // baca array produk dari kolom penjualan
                Integer[] ids   = bacaArray(rs.getArray("listproduk"), Integer.class);
                Integer[] qty   = bacaArray(rs.getArray("jumlah_produk"), Integer.class);
                Float[]   harga = bacaArray(rs.getArray("harga_satuan"), Float.class);
                isiProduk(conn, pj, ids, qty, harga);
            }
        }
        return list;
    }

    // Mengubah java.sql.Array menjadi array Java bertipe tertentu (aman untuk null)
    private <T> T[] bacaArray(Array sqlArray, Class<T> tipe) throws SQLException {
        if (sqlArray == null) {
            @SuppressWarnings("unchecked")
            T[] kosong = (T[]) java.lang.reflect.Array.newInstance(tipe, 0);
            return kosong;
        }
        Object[] raw = (Object[]) sqlArray.getArray();
        @SuppressWarnings("unchecked")
        T[] hasil = (T[]) java.lang.reflect.Array.newInstance(tipe, raw.length);
        for (int i = 0; i < raw.length; i++) {
            Object o = raw[i];
            if (o instanceof Number) {
                Number n = (Number) o;
                if (tipe == Integer.class) {
                    hasil[i] = tipe.cast(n.intValue());
                } else if (tipe == Float.class) {
                    hasil[i] = tipe.cast(n.floatValue());
                }
            }
        }
        return hasil;
    }

    // Mengisi listProduk milik Penjualan berdasarkan array id, qty, dan harga
    private void isiProduk(Connection conn, Penjualan pj,
                           Integer[] ids, Integer[] qty, Float[] harga) throws SQLException {
        if (ids.length == 0) return;

        String sql = "SELECT p.id, p.nama, p.jenis, f.bahan, pl.tekstur "
                   + "FROM produk p "
                   + "LEFT JOIN figure f ON p.id = f.id "
                   + "LEFT JOIN plushie pl ON p.id = pl.id "
                   + "WHERE p.id = ANY(?)";

        Map<Integer, String[]> info = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setArray(1, conn.createArrayOf("int4", ids));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    info.put(rs.getInt("id"), new String[]{
                            rs.getString("nama"), rs.getString("jenis"),
                            rs.getString("bahan"), rs.getString("tekstur")});
                }
            }
        }

        // urutan array dipertahankan sesuai urutan saat transaksi
        for (int i = 0; i < ids.length; i++) {
            String[] d = info.get(ids[i]);
            if (d == null) continue; // produk sudah dihapus dari master
            Produk produk;
            if ("FIGURE".equals(d[1])) {
                produk = new Figure(ids[i], d[0], harga[i], qty[i], d[2]);
            } else {
                produk = new Plushie(ids[i], d[0], harga[i], qty[i], d[3]);
            }
            pj.addProduk(produk);
        }
    }

    // CREATE: simpan transaksi, kurangi stok, tambah poin member
    //         (semua dalam 1 transaksi database; gagal -> rollback)
    public void insert(Penjualan pj) throws SQLException {
        String sqlHeader = "INSERT INTO penjualan (nomor_struk, nama_toko, alamat_toko, npwp, waktu, "
                         + "subtotal, diskon, ppn, total, points_earned, shopping_bag, id_metode, id_member, "
                         + "listproduk, jumlah_produk, harga_satuan) "
                         + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String sqlStok = "UPDATE produk SET jumlah = jumlah - ? WHERE id = ? AND jumlah >= ?";
        String sqlPoin = "UPDATE member SET poin = poin + ? WHERE id_member = ?";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sqlHeader)) {
                    ps.setString(1, pj.getNomorStruk());
                    ps.setString(2, pj.getNamaToko());
                    ps.setString(3, pj.getAlamatToko());
                    ps.setString(4, pj.getNpwp());
                    ps.setTimestamp(5, Timestamp.valueOf(
                            java.time.LocalDateTime.parse(pj.getTimestamp(), FORMAT_WAKTU)));
                    ps.setFloat(6, pj.getSubtotal());
                    ps.setFloat(7, pj.getDiskon());
                    ps.setFloat(8, pj.getPpn());
                    ps.setFloat(9, pj.getTotal());
                    ps.setInt(10, pj.getPointsEarned());
                    ps.setBoolean(11, pj.getShoppingBag());
                    ps.setInt(12, pj.getPaymentMethod().getIdMetode());
                    if (pj.getMember() != null) {
                        ps.setString(13, pj.getMember().getIdMember());
                    } else {
                        ps.setNull(13, java.sql.Types.VARCHAR);
                    }

                    // susun array produk (urutan ketiga array sama)
                    int n = pj.getListProduk().size();
                    Integer[] ids   = new Integer[n];
                    Integer[] qty   = new Integer[n];
                    Float[]   harga = new Float[n];
                    for (int i = 0; i < n; i++) {
                        Produk pr = pj.getListProduk().get(i);
                        ids[i]   = pr.getId();
                        qty[i]   = pr.getJumlah();
                        harga[i] = pr.getHarga();
                    }
                    ps.setArray(14, conn.createArrayOf("int4", ids));
                    ps.setArray(15, conn.createArrayOf("int4", qty));
                    ps.setArray(16, conn.createArrayOf("float4", harga));

                    ps.executeUpdate();
                }

                for (Produk produk : pj.getListProduk()) {
                    // kurangi stok; jika stok tidak cukup -> 0 baris terubah -> batalkan semua
                    try (PreparedStatement ps = conn.prepareStatement(sqlStok)) {
                        ps.setInt(1, produk.getJumlah());
                        ps.setInt(2, produk.getId());
                        ps.setInt(3, produk.getJumlah());
                        if (ps.executeUpdate() == 0) {
                            throw new SQLException("Stok tidak mencukupi untuk: " + produk.getNama());
                        }
                    }
                }

                if (pj.getMember() != null && pj.getPointsEarned() > 0) {
                    try (PreparedStatement ps = conn.prepareStatement(sqlPoin)) {
                        ps.setInt(1, pj.getPointsEarned());
                        ps.setString(2, pj.getMember().getIdMember());
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // UPDATE: ubah metode pembayaran sebuah transaksi
    public boolean updatePaymentMethod(String nomorStruk, int idMetode) throws SQLException {
        String sql = "UPDATE penjualan SET id_metode = ? WHERE nomor_struk = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMetode);
            ps.setString(2, nomorStruk);
            return ps.executeUpdate() > 0;
        }
    }

    // DELETE: batalkan transaksi -> stok dikembalikan, poin member ditarik kembali
    public boolean delete(Penjualan pj) throws SQLException {
        String sqlStok   = "UPDATE produk SET jumlah = jumlah + ? WHERE id = ?";
        String sqlPoin   = "UPDATE member SET poin = GREATEST(poin - ?, 0) WHERE id_member = ?";
        String sqlDelete = "DELETE FROM penjualan WHERE nomor_struk = ?"; // array produk ikut terhapus bersama barisnya

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (Produk produk : pj.getListProduk()) {
                    try (PreparedStatement ps = conn.prepareStatement(sqlStok)) {
                        ps.setInt(1, produk.getJumlah());
                        ps.setInt(2, produk.getId());
                        ps.executeUpdate();
                    }
                }
                if (pj.getMember() != null && pj.getPointsEarned() > 0) {
                    try (PreparedStatement ps = conn.prepareStatement(sqlPoin)) {
                        ps.setInt(1, pj.getPointsEarned());
                        ps.setString(2, pj.getMember().getIdMember());
                        ps.executeUpdate();
                    }
                }
                int rows;
                try (PreparedStatement ps = conn.prepareStatement(sqlDelete)) {
                    ps.setString(1, pj.getNomorStruk());
                    rows = ps.executeUpdate();
                }
                conn.commit();
                return rows > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}