package tokojaya.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import tokojaya.dao.BarangDAO;
import tokojaya.model.Barang;
import tokojaya.util.DatabaseConnection;

import java.sql.*;
import java.util.Optional;

public class BarangController {

    private VBox view;
    private TableView<Barang> table;
    private ObservableList<Barang> data         = FXCollections.observableArrayList();
    private FilteredList<Barang>   filteredData;
    private BarangDAO dao = new BarangDAO();

    private TextField    tfId, tfNama, tfSatuan, tfHarga, tfStok;
    private ComboBox<String> cbKategori;
    private int[] kategoriIds = {};

    public BarangController() { buildView(); loadData(); }

    private void buildView() {
        view = new VBox(18);
        view.setPadding(new Insets(28));
        view.setStyle("-fx-background-color:#faf7f2;");

        Label title = new Label("📦  Data Barang");
        title.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:Georgia;");
        Label sub = new Label("Kelola data produk / inventori toko");
        sub.setStyle("-fx-font-size:11px;-fx-text-fill:#8a7d75;-fx-font-family:sans-serif;");
        Separator sep = new Separator();

        view.getChildren().addAll(title, sub, sep, buildForm(), buildTable());
        VBox.setVgrow(view, Priority.ALWAYS);
    }

    // ── Form Panel ────────────────────────────────────────────────
    private VBox buildForm() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(18));
        panel.setStyle("-fx-background-color:#fffcf8;-fx-background-radius:12;-fx-border-color:#e2d9cc;-fx-border-radius:12;");

        Label hdr = new Label("➕ Tambah / Edit Barang");
        hdr.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#8aab8e;-fx-font-family:sans-serif;");

        tfId     = mkTf("Otomatis...");
        tfId.setEditable(false);
        tfId.setStyle(tfId.getStyle() + "-fx-background-color:#f0f0eb;-fx-text-fill:#8a7d75;");
        generateAndSetId();
        tfNama   = mkTf("Nama barang");
        tfSatuan = mkTf("Buah / Karung / dll");
        tfHarga  = mkTf("Angka saja, cth: 75000");
        tfStok   = mkTf("Jumlah stok awal");

        cbKategori = new ComboBox<>();
        cbKategori.setPromptText("Pilih Kategori...");
        cbKategori.setMaxWidth(Double.MAX_VALUE);
        cbKategori.setStyle("-fx-background-color:#fffcf8;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-font-family:sans-serif;");
        loadKategori();

        HBox row1 = new HBox(12);
        VBox c1 = fbox("ID Barang (otomatis)", tfId);
        VBox c2 = fbox("Nama Barang *", tfNama);
        VBox c3 = fbox("Kategori *", cbKategori);
        HBox.setHgrow(c1, Priority.ALWAYS); HBox.setHgrow(c2, Priority.ALWAYS); HBox.setHgrow(c3, Priority.ALWAYS);
        row1.getChildren().addAll(c1, c2, c3);

        HBox row2 = new HBox(12);
        VBox c4 = fbox("Satuan", tfSatuan);
        VBox c5 = fbox("Harga Jual (Rp) *", tfHarga);
        VBox c6 = fbox("Stok *", tfStok);
        HBox.setHgrow(c4, Priority.ALWAYS); HBox.setHgrow(c5, Priority.ALWAYS); HBox.setHgrow(c6, Priority.ALWAYS);
        row2.getChildren().addAll(c4, c5, c6);

        Button btnSimpan = mkBtn("💾  Simpan",    "#8aab8e", "#6d9471");
        Button btnUpdate = mkBtn("✏️  Update",    "#b8956a", "#a07d52");
        Button btnHapus  = mkBtn("🗑  Hapus",     "#c0a090", "#a07060");
        Button btnBersih = mkBtn("🔄  Bersihkan", "#cfc4b4", "#b8a89a");
        btnSimpan.setOnAction(e -> tambah());
        btnUpdate.setOnAction(e -> update());
        btnHapus.setOnAction(e  -> hapus());
        btnBersih.setOnAction(e -> bersihkan());

        HBox btnRow = new HBox(10, btnSimpan, btnUpdate, btnHapus, btnBersih);
        panel.getChildren().addAll(hdr, row1, row2, btnRow);
        return panel;
    }

    // ── Table Panel ───────────────────────────────────────────────
    private VBox buildTable() {
        VBox panel = new VBox(8);
        Label lbl = new Label("📋 Daftar Barang");
        lbl.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:sans-serif;");

        // ── Search bar ───────────────────────────────────────────
        TextField tfSearch = new TextField();
        tfSearch.setPromptText("🔍  Cari nama barang, ID, atau satuan...");
        tfSearch.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;" +
                          "-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;" +
                          "-fx-padding:8 12;-fx-font-family:sans-serif;-fx-font-size:12px;");

        filteredData = new FilteredList<>(data, b -> true);
        tfSearch.textProperty().addListener((obs, old, keyword) -> {
            filteredData.setPredicate(b -> {
                if (keyword == null || keyword.isBlank()) return true;
                String kw = keyword.toLowerCase();
                return b.getNamaBarang().toLowerCase().contains(kw)
                    || b.getIdBarang().toLowerCase().contains(kw)
                    || (b.getSatuan() != null && b.getSatuan().toLowerCase().contains(kw));
            });
        });

        SortedList<Barang> sortedData = new SortedList<>(filteredData);

        table = new TableView<>(sortedData);
        sortedData.comparatorProperty().bind(table.comparatorProperty());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Belum ada data barang."));

        // ── Semua kolom rata tengah ──────────────────────────────
        TableColumn<Barang, String> cId   = strCol("ID Barang",   "idBarang",   Pos.CENTER);
        TableColumn<Barang, String> cNama = strCol("Nama Barang", "namaBarang", Pos.CENTER);
        TableColumn<Barang, String> cSat  = strCol("Satuan",      "satuan",     Pos.CENTER);

        // Harga — rata tengah, warna hijau
        TableColumn<Barang, Double> cHrg = new TableColumn<>("Harga Jual");
        cHrg.setCellValueFactory(new PropertyValueFactory<>("hargaJual"));
        cHrg.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(""); return; }
                setText("Rp " + String.format("%,.0f", v));
                setAlignment(Pos.CENTER);
                setStyle("-fx-text-fill:#6d9471;-fx-font-weight:bold;-fx-alignment:CENTER;-fx-font-family:sans-serif;");
            }
        });

        // Stok — rata tengah, merah kalau < 10
        TableColumn<Barang, Integer> cStok = new TableColumn<>("Stok");
        cStok.setCellValueFactory(new PropertyValueFactory<>("stok"));
        cStok.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(Integer v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(""); return; }
                setText(String.valueOf(v));
                setAlignment(Pos.CENTER);
                setStyle(v < 10
                    ? "-fx-text-fill:#c0392b;-fx-font-weight:bold;-fx-alignment:CENTER;-fx-font-family:sans-serif;"
                    : "-fx-text-fill:#4a90a4;-fx-alignment:CENTER;-fx-font-family:sans-serif;");
            }
        });

        table.getColumns().addAll(cId, cNama, cSat, cHrg, cStok);

        // Klik baris → isi form (ID tetap read-only, hanya untuk referensi)
        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            if (sel != null) {
                tfId.setText(sel.getIdBarang());
                tfId.setStyle("-fx-background-color:#f0f0eb;-fx-text-fill:#8a7d75;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:9 11;-fx-font-family:sans-serif;");
                tfNama.setText(sel.getNamaBarang());
                tfSatuan.setText(sel.getSatuan());
                tfHarga.setText(String.valueOf(sel.getHargaJual()));
                tfStok.setText(String.valueOf(sel.getStok()));
            }
        });

        panel.getChildren().addAll(lbl, tfSearch, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return panel;
    }

    // ── Kolom teks rata tengah helper ─────────────────────────────
    private TableColumn<Barang, String> strCol(String title, String prop, Pos align) {
        TableColumn<Barang, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : v);
                setAlignment(align);
                setStyle("-fx-alignment:" + alignName(align) + ";-fx-font-family:sans-serif;-fx-text-fill:#3d3530;");
            }
        });
        return col;
    }

    private String alignName(Pos p) {
        return switch (p) {
            case CENTER -> "CENTER";
            case CENTER_RIGHT -> "CENTER-RIGHT";
            case CENTER_LEFT  -> "CENTER-LEFT";
            default -> "CENTER";
        };
    }

    // ── CRUD ──────────────────────────────────────────────────────
    private void tambah() {
        Barang b = fromForm(); if (b == null) return;
        try { dao.tambahBarang(b); alert(Alert.AlertType.INFORMATION, "Barang berhasil ditambahkan!"); loadData(); bersihkan(); }
        catch (SQLException e) { alert(Alert.AlertType.ERROR, "Gagal: " + e.getMessage()); }
    }
    private void update() {
        if (table.getSelectionModel().getSelectedItem() == null) { alert(Alert.AlertType.WARNING, "Pilih barang yang ingin diupdate!"); return; }
        Barang b = fromForm(); if (b == null) return;
        try { dao.updateBarang(b); alert(Alert.AlertType.INFORMATION, "Data berhasil diupdate!"); loadData(); bersihkan(); }
        catch (SQLException e) { alert(Alert.AlertType.ERROR, "Gagal: " + e.getMessage()); }
    }
    private void hapus() {
        Barang sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) { alert(Alert.AlertType.WARNING, "Pilih barang yang ingin dihapus!"); return; }
        Alert cf = new Alert(Alert.AlertType.CONFIRMATION, "Hapus barang: " + sel.getNamaBarang() + "?", ButtonType.YES, ButtonType.NO);
        if (cf.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            try { dao.deleteBarang(sel.getIdBarang()); loadData(); bersihkan(); }
            catch (SQLException e) { alert(Alert.AlertType.ERROR, "Gagal: " + e.getMessage()); }
        }
    }
    private void loadData() {
        try { data.clear(); data.addAll(dao.getAllBarang()); }
        catch (SQLException e) { alert(Alert.AlertType.ERROR, "Gagal load: " + e.getMessage()); }
    }
    private void loadKategori() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id_kategori, nama_kategori FROM tb_kategori")) {
            java.util.List<String> names = new java.util.ArrayList<>();
            java.util.List<Integer> ids  = new java.util.ArrayList<>();
            while (rs.next()) { ids.add(rs.getInt(1)); names.add(rs.getInt(1) + " - " + rs.getString(2)); }
            kategoriIds = ids.stream().mapToInt(Integer::intValue).toArray();
            cbKategori.setItems(FXCollections.observableArrayList(names));
        } catch (SQLException e) { System.err.println(e.getMessage()); }
    }
    private Barang fromForm() {
        String id = tfId.getText().trim(), nama = tfNama.getText().trim();
        if (nama.isEmpty()) { alert(Alert.AlertType.WARNING, "Nama barang wajib diisi!"); return null; }
        double harga; int stok;
        try { harga = Double.parseDouble(tfHarga.getText().trim()); } catch (NumberFormatException e) { alert(Alert.AlertType.WARNING, "Harga harus angka!"); return null; }
        try { stok  = Integer.parseInt(tfStok.getText().trim());   } catch (NumberFormatException e) { alert(Alert.AlertType.WARNING, "Stok harus angka bulat!"); return null; }
        int katId = 1;
        int si = cbKategori.getSelectionModel().getSelectedIndex();
        if (si >= 0 && si < kategoriIds.length) katId = kategoriIds[si];
        return new Barang(id, katId, nama, tfSatuan.getText().trim(), harga, stok);
    }
    private void bersihkan() {
        tfNama.clear(); tfSatuan.clear(); tfHarga.clear(); tfStok.clear();
        cbKategori.getSelectionModel().clearSelection();
        table.getSelectionModel().clearSelection();
        generateAndSetId();
    }

    private void generateAndSetId() {
        try {
            tfId.setText(dao.generateIdBarang());
        } catch (java.sql.SQLException e) {
            tfId.setText("BRG001");
        }
    }

    // ── Helpers ───────────────────────────────────────────────────
    private TextField mkTf(String p) {
        TextField tf = new TextField(); tf.setPromptText(p);
        tf.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:9 11;-fx-font-family:sans-serif;");
        return tf;
    }
    private VBox fbox(String label, javafx.scene.Node n) {
        VBox b = new VBox(5); Label l = new Label(label);
        l.setStyle("-fx-text-fill:#8a7d75;-fx-font-size:10px;-fx-font-weight:bold;-fx-font-family:sans-serif;");
        b.getChildren().addAll(l, n); return b;
    }
    private Button mkBtn(String t, String bg, String bgh) {
        Button b = new Button(t); b.setPadding(new Insets(9, 16, 9, 16));
        b.setStyle("-fx-background-color:"+bg+";-fx-text-fill:#fffcf8;-fx-background-radius:8;-fx-cursor:hand;-fx-font-size:12px;-fx-font-family:sans-serif;");
        b.setOnMouseEntered(e->b.setStyle("-fx-background-color:"+bgh+";-fx-text-fill:#fffcf8;-fx-background-radius:8;-fx-cursor:hand;-fx-font-size:12px;-fx-font-family:sans-serif;"));
        b.setOnMouseExited(e ->b.setStyle("-fx-background-color:"+bg+";-fx-text-fill:#fffcf8;-fx-background-radius:8;-fx-cursor:hand;-fx-font-size:12px;-fx-font-family:sans-serif;"));
        return b;
    }
    private void alert(Alert.AlertType t, String m) { new Alert(t, m, ButtonType.OK).showAndWait(); }

    public VBox getView() { return view; }
}