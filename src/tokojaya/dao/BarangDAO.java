package tokojaya.dao;

import tokojaya.model.Barang;
import tokojaya.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object untuk tabel tb_barang
 * Semua operasi database barang ada di sini
 */
public class BarangDAO {

    // ─── GENERATE ID OTOMATIS ────────────────────────────────────
    public String generateIdBarang() throws SQLException {
        String sql = "SELECT id_barang FROM tb_barang WHERE id_barang LIKE 'BRG%' ORDER BY id_barang DESC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                String lastId = rs.getString("id_barang"); // e.g. "BRG009"
                try {
                    int num = Integer.parseInt(lastId.substring(3)); // 9
                    return String.format("BRG%03d", num + 1);        // "BRG010"
                } catch (NumberFormatException e) {
                    // fallback: count all rows
                }
            }
        }
        // Hitung semua barang sebagai fallback
        String sqlCount = "SELECT COUNT(*) FROM tb_barang";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sqlCount)) {
            if (rs.next()) return String.format("BRG%03d", rs.getInt(1) + 1);
        }
        return "BRG001";
    }

    // ─── CREATE ─────────────────────────────────────────────────
    public boolean tambahBarang(Barang b) throws SQLException {
        String sql = "INSERT INTO tb_barang (id_barang, id_kategori, nama_barang, satuan, harga_jual, stok) VALUES (?,?,?,?,?,?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, b.getIdBarang());
            ps.setInt(2, b.getIdKategori());
            ps.setString(3, b.getNamaBarang());
            ps.setString(4, b.getSatuan());
            ps.setDouble(5, b.getHargaJual());
            ps.setInt(6, b.getStok());

            return ps.executeUpdate() > 0;
        }
    }

    // ─── READ ALL ────────────────────────────────────────────────
    public List<Barang> getAllBarang() throws SQLException {
        List<Barang> list = new ArrayList<>();
        String sql = "SELECT b.*, k.nama_kategori FROM tb_barang b " +
                     "LEFT JOIN tb_kategori k ON b.id_kategori = k.id_kategori " +
                     "ORDER BY b.id_barang";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                Barang b = new Barang();
                b.setIdBarang(rs.getString("id_barang"));
                b.setIdKategori(rs.getInt("id_kategori"));
                b.setNamaBarang(rs.getString("nama_barang"));
                b.setSatuan(rs.getString("satuan"));
                b.setHargaJual(rs.getDouble("harga_jual"));
                b.setStok(rs.getInt("stok"));
                list.add(b);
            }
        }
        return list;
    }

    // ─── READ BY ID ──────────────────────────────────────────────
    public Barang getBarangById(String idBarang) throws SQLException {
        String sql = "SELECT * FROM tb_barang WHERE id_barang = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idBarang);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Barang b = new Barang();
                    b.setIdBarang(rs.getString("id_barang"));
                    b.setIdKategori(rs.getInt("id_kategori"));
                    b.setNamaBarang(rs.getString("nama_barang"));
                    b.setSatuan(rs.getString("satuan"));
                    b.setHargaJual(rs.getDouble("harga_jual"));
                    b.setStok(rs.getInt("stok"));
                    return b;
                }
            }
        }
        return null;
    }

    // ─── UPDATE ──────────────────────────────────────────────────
    public boolean updateBarang(Barang b) throws SQLException {
        String sql = "UPDATE tb_barang SET id_kategori=?, nama_barang=?, satuan=?, harga_jual=?, stok=? WHERE id_barang=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, b.getIdKategori());
            ps.setString(2, b.getNamaBarang());
            ps.setString(3, b.getSatuan());
            ps.setDouble(4, b.getHargaJual());
            ps.setInt(5, b.getStok());
            ps.setString(6, b.getIdBarang());

            return ps.executeUpdate() > 0;
        }
    }

    // ─── DELETE ──────────────────────────────────────────────────
    public boolean deleteBarang(String idBarang) throws SQLException {
        String sql = "DELETE FROM tb_barang WHERE id_barang = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idBarang);
            return ps.executeUpdate() > 0;
        }
    }

    // ─── KURANGI STOK (dipanggil saat transaksi) ─────────────────
    public boolean kurangiStok(String idBarang, int jumlah, Connection conn) throws SQLException {
        String sql = "UPDATE tb_barang SET stok = stok - ? WHERE id_barang = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, jumlah);
            ps.setString(2, idBarang);
            return ps.executeUpdate() > 0;
        }
    }
}