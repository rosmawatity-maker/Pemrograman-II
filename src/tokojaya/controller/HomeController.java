package tokojaya.controller;

import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;
import tokojaya.dao.*;
import tokojaya.util.DatabaseConnection;

import java.sql.*;

public class HomeController {

    private VBox view;

    public HomeController() {
        buildView();
    }

    private void buildView() {
        view = new VBox(25);
        view.setPadding(new Insets(30));
        // Mengubah latar belakang utama menjadi Soft Cream
        view.setStyle("-fx-background-color: #faf7f2;");

        // Judul halaman dengan warna teks gelap yang elegan
        Label title = new Label("Dashboard");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #3d3530; -fx-font-family: Georgia;");
        Label sub = new Label("Selamat datang di Sistem Manajemen Toko Berkah Jaya");
        sub.setStyle("-fx-font-size: 13px; -fx-text-fill: #706860;");

        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #e4ded5;");

        // Kartu statistik
        HBox statsRow = new HBox(15);
        statsRow.setFillHeight(true);

        statsRow.getChildren().addAll(
            createStatCard("📦", "Total Barang",   getCount("SELECT COUNT(*) FROM tb_barang"),       "#2e7d32"), // Menggunakan warna hijau sage/gelap agar kontras
            createStatCard("👥", "Total Customer", getCount("SELECT COUNT(*) FROM tb_customer"),      "#1b5e20"),
            createStatCard("🛒", "Total Transaksi",getCount("SELECT COUNT(*) FROM tb_penjualan"),     "#c62828"),
            createStatCard("💰", "Total Pendapatan","Rp " + getTotalPendapatan(),                    "#b76e00")
        );

        // Info tips / Panduan Cepat dengan box putih bersih
        VBox tipBox = new VBox(10);
        tipBox.setPadding(new Insets(20));
        tipBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 12; -fx-border-color: #e4ded5; -fx-border-radius: 12;");
        Label tipTitle = new Label("💡 Panduan Cepat");
        tipTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #c62828;");

        String[] tips = {
            "📦  Kelola data barang di menu 'Data Barang' — tambah, edit, hapus produk",
            "👥  Daftarkan pelanggan di menu 'Data Customer' sebelum bertransaksi",
            "🛒  Buat transaksi penjualan di menu 'Transaksi' — stok otomatis berkurang",
            "📊  Lihat riwayat semua penjualan di menu 'Laporan'"
        };

        tipBox.getChildren().add(tipTitle);
        for (String tip : tips) {
            Label lbl = new Label(tip);
            lbl.setStyle("-fx-text-fill: #5a524b; -fx-font-size: 13px; -fx-padding: 2 0;");
            tipBox.getChildren().add(lbl);
        }

        view.getChildren().addAll(title, sub, sep, statsRow, tipBox);
    }

    private VBox createStatCard(String icon, String label, String value, String color) {
        VBox card = new VBox(8);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(20));
        card.setPrefWidth(200);
        // Mengubah card stat menjadi putih bersih dengan border bawah berwarna cerah
        card.setStyle(String.format("""
            -fx-background-color: #ffffff;
            -fx-background-radius: 12;
            -fx-border-color: %s;
            -fx-border-width: 0 0 4 0;
            -fx-border-radius: 12;
            -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.05), 5, 0, 0, 2);
            """, color));

        Label iconLabel  = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 28px;");
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
        Label nameLabel  = new Label(label);
        nameLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #706860;");

        card.getChildren().addAll(iconLabel, valueLabel, nameLabel);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private String getCount(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return String.valueOf(rs.getInt(1));
        } catch (SQLException e) {
            return "ERR";
        }
        return "0";
    }

    private String getTotalPendapatan() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(SUM(total_bayar),0) FROM tb_penjualan")) {
            if (rs.next()) {
                double total = rs.getDouble(1);
                return String.format("%,.0f", total);
            }
        } catch (SQLException e) {
            return "0";
        }
        return "0";
    }

    public VBox getView() { return view; }
}