package tokojaya.dao;

import tokojaya.model.Customer;
import tokojaya.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    // ── Generate ID otomatis ──────────────────────────────────────
    public String generateIdCustomer() throws SQLException {
        String sql = "SELECT id_customer FROM tb_customer WHERE id_customer LIKE 'CST%' ORDER BY id_customer DESC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                String lastId = rs.getString("id_customer");
                try {
                    int num = Integer.parseInt(lastId.substring(3));
                    return String.format("CST%03d", num + 1);
                } catch (NumberFormatException ignored) {}
            }
        }
        String sqlCount = "SELECT COUNT(*) FROM tb_customer";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sqlCount)) {
            if (rs.next()) return String.format("CST%03d", rs.getInt(1) + 1);
        }
        return "CST001";
    }

    // ── Tambah Data Customer ──────────────────────────────────────
    public boolean tambahCustomer(Customer c) throws SQLException {
        String sql = "INSERT INTO tb_customer (id_customer, nama_customer, alamat, telepon) VALUES (?,?,?,?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getIdCustomer());
            ps.setString(2, c.getNamaCustomer());
            ps.setString(3, c.getAlamat());
            ps.setString(4, c.getTelepon());
            return ps.executeUpdate() > 0;
        }
    }

    // ── Ambil Semua Data Customer ─────────────────────────────────
    public List<Customer> getAllCustomer() throws SQLException {
        List<Customer> list = new ArrayList<>();
        String sql = "SELECT * FROM tb_customer ORDER BY id_customer";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Customer(
                    rs.getString("id_customer"),
                    rs.getString("nama_customer"),
                    rs.getString("alamat"),
                    rs.getString("telepon")
                ));
            }
        }
        return list;
    }

    // ── Ambil Customer Berdasarkan ID ─────────────────────────────
    public Customer getCustomerById(String id) throws SQLException {
        String sql = "SELECT * FROM tb_customer WHERE id_customer = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new Customer(
                    rs.getString("id_customer"), rs.getString("nama_customer"),
                    rs.getString("alamat"),      rs.getString("telepon"));
            }
        }
        return null;
    }

    // ── Fitur Search Customer (Berdasarkan Nama) ──────────────────
    public List<Customer> searchCustomer(String keyword) throws SQLException {
        List<Customer> list = new ArrayList<>();
        String sql = "SELECT * FROM tb_customer WHERE nama_customer LIKE ? ORDER BY id_customer";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Customer(
                        rs.getString("id_customer"),
                        rs.getString("nama_customer"),
                        rs.getString("alamat"),
                        rs.getString("telepon")
                    ));
                }
            }
        }
        return list;
    }

    // ── Update Data Customer ──────────────────────────────────────
    public boolean updateCustomer(Customer c) throws SQLException {
        String sql = "UPDATE tb_customer SET nama_customer=?, alamat=?, telepon=? WHERE id_customer=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getNamaCustomer());
            ps.setString(2, c.getAlamat());
            ps.setString(3, c.getTelepon());
            ps.setString(4, c.getIdCustomer());
            return ps.executeUpdate() > 0;
        }
    }

    // ── Hapus Data Customer ───────────────────────────────────────
    public boolean deleteCustomer(String id) throws SQLException {
        String sql = "DELETE FROM tb_customer WHERE id_customer = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}