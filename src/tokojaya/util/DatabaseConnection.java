package tokojaya.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Kelas untuk mengelola koneksi ke database MySQL
 * Menggunakan Singleton Pattern agar hanya ada 1 koneksi
 */
public class DatabaseConnection {

    // ============================================================
    //  KONFIGURASI DATABASE - SESUAIKAN DENGAN SETTINGAN KAMU!
    // ============================================================
    private static final String HOST     = "localhost";
    private static final String PORT     = "3306";
    private static final String DATABASE = "db_tokojaya";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "";  // kosong jika tidak ada password di XAMPP
    // ============================================================

    private static final String URL =
        "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE +
        "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta";

    private static Connection connection = null;

    // Konstruktor private agar tidak bisa di-instansiasi langsung
    private DatabaseConnection() {}

    /**
     * Mendapatkan koneksi ke database (Singleton)
     */
    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, USERNAME, PASSWORD);
                System.out.println("✅ Koneksi database berhasil!");
            } catch (ClassNotFoundException e) {
                throw new SQLException("Driver MySQL tidak ditemukan. Pastikan mysql-connector-j sudah ditambahkan ke project!", e);
            }
        }
        return connection;
    }

    /**
     * Menutup koneksi database
     */
    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                System.out.println("🔒 Koneksi database ditutup.");
            } catch (SQLException e) {
                System.err.println("Error menutup koneksi: " + e.getMessage());
            }
        }
    }
}