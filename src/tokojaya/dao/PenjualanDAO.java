package tokojaya.dao;

import tokojaya.model.DetailPenjualan;
import tokojaya.model.Penjualan;
import tokojaya.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO untuk transaksi penjualan multi-item.
 */
public class PenjualanDAO {

    private BarangDAO barangDAO = new BarangDAO();

    // ── Generate nomor faktur otomatis ───────────────────────────
    public String generateNoFaktur(Connection conn) throws SQLException {
        String today = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
        String prefix = "TRX-" + today + "-";

        String sql = "SELECT no_faktur FROM tb_penjualan WHERE no_faktur LIKE ? ORDER BY no_faktur DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String last = rs.getString("no_faktur");
                int seq = Integer.parseInt(last.substring(last.lastIndexOf('-') + 1));
                return prefix + String.format("%04d", seq + 1);
            }
        }
        return prefix + "0001";
    }

    // ── Simpan transaksi baru ────────────────────────────────────
    public String simpanTransaksi(Penjualan p) throws SQLException {
        if (p.getListDetail() == null || p.getListDetail().isEmpty()) {
            throw new SQLException("Tidak ada item dalam transaksi!");
        }

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            String noFaktur = generateNoFaktur(conn);

            String sqlHeader = "INSERT INTO tb_penjualan (no_faktur, tgl_transaksi, id_customer, total_bayar, id_user) VALUES (?,?,?,0,?)";
            int idJual;
            try (PreparedStatement ps = conn.prepareStatement(sqlHeader, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, noFaktur);
                ps.setDate(2, new java.sql.Date(p.getTglTransaksi().getTime()));
                ps.setString(3, p.getIdCustomer());
                ps.setInt(4, p.getIdUser());
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                keys.next();
                idJual = keys.getInt(1);
            }

            double grandTotal = 0;
            for (DetailPenjualan item : p.getListDetail()) {
                String sqlCek = "SELECT stok, nama_barang FROM tb_barang WHERE id_barang = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(sqlCek)) {
                    ps.setString(1, item.getIdBarang());
                    ResultSet rs = ps.executeQuery();
                    if (!rs.next()) throw new SQLException("Barang tidak ditemukan!");

                    int stokDb = rs.getInt("stok");
                    if (stokDb < item.getJumlahBeli()) {
                        throw new SQLException("STOK_KURANG:" + rs.getString("nama_barang") + ":" + stokDb);
                    }
                }

                double subtotal = item.getHargaSatuan() * item.getJumlahBeli();
                String sqlDetail = "INSERT INTO tb_detail_penjualan (id_jual, id_barang, harga_satuan, jumlah_beli, subtotal) VALUES (?,?,?,?,?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlDetail)) {
                    ps.setInt(1, idJual);
                    ps.setString(2, item.getIdBarang());
                    ps.setDouble(3, item.getHargaSatuan());
                    ps.setInt(4, item.getJumlahBeli());
                    ps.setDouble(5, subtotal);
                    ps.executeUpdate();
                }

                barangDAO.kurangiStok(item.getIdBarang(), item.getJumlahBeli(), conn);
                grandTotal += subtotal;
            }

            try (PreparedStatement ps = conn.prepareStatement("UPDATE tb_penjualan SET total_bayar = ? WHERE id_jual = ?")) {
                ps.setDouble(1, grandTotal);
                ps.setInt(2, idJual);
                ps.executeUpdate();
            }

            conn.commit();
            return noFaktur;

        } catch (SQLException e) {
            if (conn != null) conn.rollback();
            throw e;
        } finally {
            if (conn != null) conn.setAutoCommit(true);
        }
    }

    // ── Batalkan transaksi (kembalikan stok) ─────────────────────
    public void batalTransaksi(int idJual) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // Ambil semua detail dulu sebelum dihapus, untuk kembalikan stok
            List<DetailPenjualan> details = getDetailByIdJual(idJual);

            // Kembalikan stok setiap barang
            for (DetailPenjualan d : details) {
                String sqlRestoreStok = "UPDATE tb_barang SET stok = stok + ? WHERE id_barang = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlRestoreStok)) {
                    ps.setInt(1, d.getJumlahBeli());
                    ps.setString(2, d.getIdBarang());
                    ps.executeUpdate();
                }
            }

            // Hapus detail (cascade), lalu header
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM tb_penjualan WHERE id_jual = ?")) {
                ps.setInt(1, idJual);
                ps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            if (conn != null) conn.rollback();
            throw e;
        } finally {
            if (conn != null) conn.setAutoCommit(true);
        }
    }

    // ── Ambil semua transaksi (Laporan) ──────────────────────────
    public List<Penjualan> getAllPenjualan() throws SQLException {
        List<Penjualan> list = new ArrayList<>();
        String sql = """
            SELECT p.id_jual, p.no_faktur, p.tgl_transaksi,
                   c.nama_customer, p.total_bayar,
                   u.nama_lengkap AS nama_user, p.id_customer,
                   GROUP_CONCAT(CONCAT(b.nama_barang, ' (', d.jumlah_beli, ')') SEPARATOR '\\n') AS detail_barang,
                   SUM(d.jumlah_beli) AS total_qty
            FROM tb_penjualan p
            LEFT JOIN tb_customer c ON p.id_customer = c.id_customer
            LEFT JOIN tb_user     u ON p.id_user     = u.id_user
            INNER JOIN tb_detail_penjualan d ON p.id_jual = d.id_jual
            INNER JOIN tb_barang b ON d.id_barang = b.id_barang
            GROUP BY p.id_jual, p.no_faktur, p.tgl_transaksi, c.nama_customer, p.total_bayar, u.nama_lengkap, p.id_customer
            ORDER BY p.id_jual DESC
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Penjualan p = new Penjualan();
                p.setIdJual(rs.getInt("id_jual"));
                p.setNoFaktur(rs.getString("no_faktur"));
                p.setTglTransaksi(rs.getDate("tgl_transaksi"));
                p.setNamaCustomer(rs.getString("nama_customer"));
                p.setTotalBayar(rs.getDouble("total_bayar"));
                p.setNamaUser(rs.getString("nama_user"));
                p.setIdCustomer(rs.getString("id_customer"));
                p.setNamaBarang(rs.getString("detail_barang"));
                p.setJumlahBeli(rs.getInt("total_qty"));
                list.add(p);
            }
        }
        return list;
    }

    // ── Ambil transaksi hari ini saja ────────────────────────────
    public List<Penjualan> getPenjualanHariIni() throws SQLException {
        List<Penjualan> list = new ArrayList<>();
        String sql = """
            SELECT p.id_jual, p.no_faktur, p.tgl_transaksi,
                   c.nama_customer, p.total_bayar,
                   u.nama_lengkap AS nama_user, p.id_customer,
                   GROUP_CONCAT(CONCAT(b.nama_barang, ' (', d.jumlah_beli, ')') SEPARATOR '\\n') AS detail_barang,
                   SUM(d.jumlah_beli) AS total_qty
            FROM tb_penjualan p
            LEFT JOIN tb_customer c ON p.id_customer = c.id_customer
            LEFT JOIN tb_user     u ON p.id_user     = u.id_user
            INNER JOIN tb_detail_penjualan d ON p.id_jual = d.id_jual
            INNER JOIN tb_barang b ON d.id_barang = b.id_barang
            WHERE DATE(p.tgl_transaksi) = CURDATE()
            GROUP BY p.id_jual, p.no_faktur, p.tgl_transaksi, c.nama_customer, p.total_bayar, u.nama_lengkap, p.id_customer
            ORDER BY p.id_jual DESC
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Penjualan p = new Penjualan();
                p.setIdJual(rs.getInt("id_jual"));
                p.setNoFaktur(rs.getString("no_faktur"));
                p.setTglTransaksi(rs.getDate("tgl_transaksi"));
                p.setNamaCustomer(rs.getString("nama_customer"));
                p.setTotalBayar(rs.getDouble("total_bayar"));
                p.setNamaUser(rs.getString("nama_user"));
                p.setIdCustomer(rs.getString("id_customer"));
                p.setNamaBarang(rs.getString("detail_barang"));
                p.setJumlahBeli(rs.getInt("total_qty"));
                list.add(p);
            }
        }
        return list;
    }

    // ── Ambil detail item per ID ─────────────────────────────────
    public List<DetailPenjualan> getDetailByIdJual(int idJual) throws SQLException {
        List<DetailPenjualan> list = new ArrayList<>();
        String sql = """
            SELECT d.*, b.nama_barang, b.satuan FROM tb_detail_penjualan d
            JOIN tb_barang b ON d.id_barang = b.id_barang WHERE d.id_jual = ? ORDER BY d.id_detail
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idJual);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                DetailPenjualan d = new DetailPenjualan();
                d.setIdDetail(rs.getInt("id_detail"));
                d.setIdJual(idJual);
                d.setIdBarang(rs.getString("id_barang"));
                d.setNamaBarang(rs.getString("nama_barang"));
                d.setSatuan(rs.getString("satuan"));
                d.setHargaSatuan(rs.getDouble("harga_satuan"));
                d.setJumlahBeli(rs.getInt("jumlah_beli"));
                d.setSubtotal(rs.getDouble("subtotal"));
                list.add(d);
            }
        }
        return list;
    }
}