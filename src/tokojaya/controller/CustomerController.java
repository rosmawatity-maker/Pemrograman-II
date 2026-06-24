package tokojaya.controller;

import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import tokojaya.dao.CustomerDAO;
import tokojaya.model.Customer;

import java.sql.SQLException;

public class CustomerController {

    private VBox view;
    private TableView<Customer> table;
    private ObservableList<Customer> data = FXCollections.observableArrayList();
    private FilteredList<Customer> filteredData;
    private CustomerDAO dao = new CustomerDAO();
    private TextField tfId, tfNama, tfAlamat, tfTelepon;

    public CustomerController() { buildView(); loadData(); }

    private void buildView() {
        view = new VBox(18);
        view.setPadding(new Insets(28));
        view.setStyle("-fx-background-color:#faf7f2;");

        Label title = new Label("👥  Data Customer");
        title.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:Georgia;");
        Label sub = new Label("Kelola data pelanggan tetap toko");
        sub.setStyle("-fx-font-size:11px;-fx-text-fill:#8a7d75;-fx-font-family:sans-serif;");
        Separator sep = new Separator();

        view.getChildren().addAll(title, sub, sep, buildForm(), buildTable());
        VBox.setVgrow(view, Priority.ALWAYS);
    }

    private VBox buildForm() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(18));
        panel.setStyle("-fx-background-color:#fffcf8;-fx-background-radius:12;-fx-border-color:#e2d9cc;-fx-border-radius:12;");

        Label hdr = new Label("➕ Tambah / Edit Customer");
        hdr.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#8aab8e;-fx-font-family:sans-serif;");

        // tfId dibuat read-only — ID di-generate otomatis
        tfId      = mkTf("(otomatis)");
        tfId.setEditable(false);
        tfId.setStyle("-fx-background-color:#f0ece6;-fx-text-fill:#8a7d75;-fx-prompt-text-fill:#b8a89a;"
                + "-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;"
                + "-fx-padding:9 11;-fx-font-family:sans-serif;-fx-cursor:default;");

        tfNama    = mkTf("Nama lengkap");
        tfAlamat  = mkTf("Alamat lengkap");
        tfTelepon = mkTf("08xx...");

        HBox row1 = new HBox(12);
        VBox c1 = fbox("ID Customer (otomatis)", tfId);
        VBox c2 = fbox("Nama Customer *", tfNama);
        HBox.setHgrow(c1, Priority.ALWAYS); HBox.setHgrow(c2, Priority.ALWAYS);
        row1.getChildren().addAll(c1, c2);

        HBox row2 = new HBox(12);
        VBox c3 = fbox("Alamat", tfAlamat);
        VBox c4 = fbox("No. Telepon", tfTelepon);
        HBox.setHgrow(c3, Priority.ALWAYS); HBox.setHgrow(c4, Priority.ALWAYS);
        row2.getChildren().addAll(c3, c4);

        Button btnSimpan = mkBtn("💾  Simpan",    "#8aab8e", "#6d9471");
        Button btnUpdate = mkBtn("✏️  Update",    "#b8956a", "#a07d52");
        Button btnHapus  = mkBtn("🗑  Hapus",     "#c0a090", "#a07060");
        Button btnBersih = mkBtn("🔄  Bersihkan", "#cfc4b4", "#b8a89a");
        btnSimpan.setOnAction(e -> tambah());
        btnUpdate.setOnAction(e -> update());
        btnHapus.setOnAction(e  -> hapus());
        btnBersih.setOnAction(e -> bersihkan());

        panel.getChildren().addAll(hdr, row1, row2, new HBox(10, btnSimpan, btnUpdate, btnHapus, btnBersih));
        return panel;
    }

    private VBox buildTable() {
        VBox panel = new VBox(8);
        Label lbl = new Label("📋 Daftar Customer");
        lbl.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:sans-serif;");

        // ── Search bar (Dari file pertama) ───────────────────────
        TextField tfSearch = new TextField();
        tfSearch.setPromptText("🔍  Cari nama, ID, alamat, atau telepon...");
        tfSearch.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;" +
                          "-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;" +
                          "-fx-padding:8 12;-fx-font-family:sans-serif;-fx-font-size:12px;");

        // Bungkus 'data' asli ke dalam FilteredList
        filteredData = new FilteredList<>(data, c -> true);
        tfSearch.textProperty().addListener((obs, old, kw) -> {
            filteredData.setPredicate(c -> {
                if (kw == null || kw.isBlank()) return true;
                String k = kw.toLowerCase();
                return c.getNamaCustomer().toLowerCase().contains(k)
                    || c.getIdCustomer().toLowerCase().contains(k)
                    || (c.getAlamat()  != null && c.getAlamat().toLowerCase().contains(k))
                    || (c.getTelepon() != null && c.getTelepon().contains(k));
            });
        });

        // Bungkus FilteredList ke dalam SortedList agar fungsi sorting kolom tabel tidak rusak
        SortedList<Customer> sortedData = new SortedList<>(filteredData);

        table = new TableView<>(sortedData);
        sortedData.comparatorProperty().bind(table.comparatorProperty());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Belum ada data customer."));

        TableColumn<Customer, String> cId   = centerCol("ID Customer",   "idCustomer",   Pos.CENTER);
        TableColumn<Customer, String> cNama = centerCol("Nama Customer", "namaCustomer", Pos.CENTER);
        TableColumn<Customer, String> cAlmt = centerCol("Alamat",        "alamat",       Pos.CENTER);
        TableColumn<Customer, String> cTelp = centerCol("No. Telepon",   "telepon",      Pos.CENTER);
        table.getColumns().addAll(cId, cNama, cAlmt, cTelp);

        table.getSelectionModel().selectedItemProperty().addListener((o, old, sel) -> {
            if (sel != null) {
                tfId.setText(sel.getIdCustomer());   // Tampilkan ID lama saat edit
                tfNama.setText(sel.getNamaCustomer());
                tfAlamat.setText(sel.getAlamat());
                tfTelepon.setText(sel.getTelepon());
            }
        });

        panel.getChildren().addAll(lbl, tfSearch, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return panel;
    }

    private TableColumn<Customer, String> centerCol(String title, String prop, Pos align) {
        TableColumn<Customer, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : v);
                setAlignment(align);
                setStyle("-fx-alignment:CENTER;-fx-font-family:sans-serif;-fx-text-fill:#3d3530;");
            }
        });
        return col;
    }

    // ── CRUD (Menggunakan logika ID otomatis yang aman dari file kedua) ────
    private void tambah() {
        String nama = tfNama.getText().trim();
        if (nama.isEmpty()) { alert(Alert.AlertType.WARNING, "Nama Customer wajib diisi!"); return; }
        try {
            // Memakai nama method generateId() atau generateIdCustomer() sesuai DAO terbarumu
            String newId = dao.generateIdCustomer(); 
            Customer c = new Customer(newId, nama, tfAlamat.getText().trim(), tfTelepon.getText().trim());
            dao.tambahCustomer(c);
            alert(Alert.AlertType.INFORMATION, "Customer berhasil ditambahkan!\nID: " + newId);
            loadData();
            bersihkan();
        } catch (SQLException e) { alert(Alert.AlertType.ERROR, "Gagal: " + e.getMessage()); }
    }

    private void update() {
        if (table.getSelectionModel().getSelectedItem() == null) { alert(Alert.AlertType.WARNING, "Pilih customer!"); return; }
        Customer c = fromForm(); if (c == null) return;
        try { dao.updateCustomer(c); alert(Alert.AlertType.INFORMATION, "Data berhasil diupdate!"); loadData(); bersihkan(); }
        catch (SQLException e) { alert(Alert.AlertType.ERROR, "Gagal: " + e.getMessage()); }
    }

    private void hapus() {
        Customer sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) { alert(Alert.AlertType.WARNING, "Pilih customer!"); return; }
        Alert cf = new Alert(Alert.AlertType.CONFIRMATION, "Hapus " + sel.getNamaCustomer() + "?", ButtonType.YES, ButtonType.NO);
        if (cf.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            try { dao.deleteCustomer(sel.getIdCustomer()); loadData(); bersihkan(); }
            catch (SQLException e) { alert(Alert.AlertType.ERROR, "Gagal: " + e.getMessage()); }
        }
    }

    private void loadData() {
        try {
            data.clear();
            data.addAll(dao.getAllCustomer());
            // Siapkan ID berikutnya di field (untuk preview) setelah data berhasil di-load
            tfId.setText(dao.generateIdCustomer());
        } catch (SQLException e) { alert(Alert.AlertType.ERROR, "Gagal load: " + e.getMessage()); }
    }

    private Customer fromForm() {
        String id = tfId.getText().trim(), nama = tfNama.getText().trim();
        if (id.isEmpty() || nama.isEmpty()) { alert(Alert.AlertType.WARNING, "Data tidak lengkap!"); return null; }
        return new Customer(id, nama, tfAlamat.getText().trim(), tfTelepon.getText().trim());
    }

    private void bersihkan() {
        tfNama.clear(); tfAlamat.clear(); tfTelepon.clear();
        table.getSelectionModel().clearSelection();
        // Tampilkan ID berikutnya setelah dibersihkan
        try { tfId.setText(dao.generateIdCustomer()); }
        catch (SQLException e) { tfId.setText("CST001"); }
    }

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