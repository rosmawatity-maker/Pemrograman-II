package tokojaya.controller;

import javafx.collections.*;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import tokojaya.util.DatabaseConnection;

import java.sql.*;

public class UserController {

    private VBox view;
    private TableView<UserRow> table;
    private ObservableList<UserRow> data = FXCollections.observableArrayList();
    private FilteredList<UserRow> filteredData;
    private TextField tfUsername, tfNama;
    private PasswordField tfPass;
    private ComboBox<String> cbLevel;

    public UserController() { buildView(); loadData(); }

    private void buildView() {
        view = new VBox(18);
        view.setPadding(new Insets(28));
        view.setStyle("-fx-background-color:#faf7f2;");

        Label title = new Label("🔑  Manajemen User");
        title.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:Georgia;");
        Label sub = new Label("Kelola akun admin dan petugas kasir  •  Hanya dapat diakses Admin");
        sub.setStyle("-fx-font-size:11px;-fx-text-fill:#8a7d75;-fx-font-family:sans-serif;");

        Label badge = new Label("🔒 ADMIN ONLY");
        badge.setStyle("-fx-background-color:#d4e5d6;-fx-text-fill:#3a5c3d;-fx-padding:3 12;-fx-background-radius:20;-fx-font-size:10px;-fx-font-weight:bold;-fx-font-family:sans-serif;");
        HBox titleRow = new HBox(12, title, badge);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Separator sep = new Separator();

        view.getChildren().addAll(titleRow, sub, sep, buildForm(), buildTable());
        VBox.setVgrow(view, Priority.ALWAYS);
    }

    private VBox buildForm() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(18));
        panel.setStyle("-fx-background-color:#fffcf8;-fx-background-radius:12;-fx-border-color:#e2d9cc;-fx-border-radius:12;");

        Label hdr = new Label("➕ Tambah User Baru");
        hdr.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#8aab8e;-fx-font-family:sans-serif;");

        // Info bahwa ID otomatis dari file kedua
        Label infoId = new Label("ℹ️  ID User di-generate otomatis oleh sistem");
        infoId.setStyle("-fx-font-size:10px;-fx-text-fill:#8a7d75;-fx-font-family:sans-serif;"
                + "-fx-background-color:#f0ece6;-fx-padding:6 10;-fx-background-radius:6;");

        tfUsername = mkTf("Username unik");
        tfNama     = mkTf("Nama lengkap");
        tfPass     = new PasswordField(); 
        tfPass.setPromptText("Password...");
        tfPass.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:9 11;-fx-font-family:sans-serif;");

        cbLevel = new ComboBox<>(FXCollections.observableArrayList("Admin","Petugas"));
        cbLevel.setValue("Petugas");
        cbLevel.setMaxWidth(Double.MAX_VALUE);
        cbLevel.setStyle("-fx-background-color:#fffcf8;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-font-family:sans-serif;");

        HBox row = new HBox(12);
        VBox c1 = fbox("Username *", tfUsername);
        VBox c2 = fbox("Nama Lengkap *", tfNama);
        VBox c3 = fbox("Password *", tfPass);
        VBox c4 = fbox("Level", cbLevel);
        HBox.setHgrow(c1, Priority.ALWAYS); HBox.setHgrow(c2, Priority.ALWAYS);
        HBox.setHgrow(c3, Priority.ALWAYS); HBox.setHgrow(c4, Priority.ALWAYS);
        row.getChildren().addAll(c1, c2, c3, c4);

        Button btnSimpan = mkBtn("💾  Simpan User",           "#8aab8e", "#6d9471");
        Button btnHapus  = mkBtn("🗑  Hapus User Terpilih",   "#b8956a", "#a07d52");
        Button btnBersih = mkBtn("🔄  Bersihkan",             "#cfc4b4", "#b8a89a");
        btnSimpan.setOnAction(e -> tambah());
        btnHapus.setOnAction(e  -> hapus());
        btnBersih.setOnAction(e -> bersihkan());

        panel.getChildren().addAll(hdr, infoId, row, new HBox(10, btnSimpan, btnHapus, btnBersih));
        return panel;
    }

    private VBox buildTable() {
        VBox panel = new VBox(8);
        Label lbl = new Label("📋 Daftar User");
        lbl.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:sans-serif;");

        // ── Search bar dinamis dimasukkan ke sini ───────────────────
        TextField tfSearch = new TextField();
        tfSearch.setPromptText("🔍  Cari username atau nama...");
        tfSearch.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;" +
                          "-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;" +
                          "-fx-padding:8 12;-fx-font-family:sans-serif;-fx-font-size:12px;");

        filteredData = new FilteredList<>(data, u -> true);
        tfSearch.textProperty().addListener((obs, old, kw) -> {
            filteredData.setPredicate(u -> {
                if (kw == null || kw.isBlank()) return true;
                String k = kw.toLowerCase();
                return u.getUsername().toLowerCase().contains(k)
                    || u.getNamaLengkap().toLowerCase().contains(k)
                    || u.getLevel().toLowerCase().contains(k);
            });
        });

        SortedList<UserRow> sortedData = new SortedList<>(filteredData);

        table = new TableView<>(sortedData);
        sortedData.comparatorProperty().bind(table.comparatorProperty());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Belum ada user."));

        // Kolom ID — otomatis dari database, Bergaya Italic info
        TableColumn<UserRow, Integer> cId = new TableColumn<>("ID (Auto)");
        cId.setCellValueFactory(new PropertyValueFactory<>("id"));
        cId.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(Integer v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : String.valueOf(v));
                setAlignment(Pos.CENTER);
                setStyle("-fx-alignment:CENTER;-fx-font-family:sans-serif;-fx-text-fill:#8a7d75;-fx-font-style:italic;");
            }
        });

        TableColumn<UserRow, String> cUser = centerColUser("Username",     "username");
        TableColumn<UserRow, String> cNama = centerColUser("Nama Lengkap", "namaLengkap");

        TableColumn<UserRow, String> cLvl = new TableColumn<>("Level");
        cLvl.setCellValueFactory(new PropertyValueFactory<>("level"));
        cLvl.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(""); setStyle(""); return; }
                setText(v);
                setAlignment(Pos.CENTER);
                setStyle("Admin".equals(v)
                    ? "-fx-text-fill:#3a5c3d;-fx-font-weight:bold;-fx-alignment:CENTER;-fx-font-family:sans-serif;"
                    : "-fx-text-fill:#8a7d75;-fx-alignment:CENTER;-fx-font-family:sans-serif;");
            }
        });

        table.getColumns().addAll(cId, cUser, cNama, cLvl);
        panel.getChildren().addAll(lbl, tfSearch, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return panel;
    }

    private TableColumn<UserRow, String> centerColUser(String title, String prop) {
        TableColumn<UserRow, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : v);
                setAlignment(Pos.CENTER);
                setStyle("-fx-alignment:CENTER;-fx-font-family:sans-serif;-fx-text-fill:#3d3530;");
            }
        });
        return col;
    }

    private void tambah() {
        String u = tfUsername.getText().trim(), n = tfNama.getText().trim(), p = tfPass.getText().trim();
        if (u.isEmpty() || n.isEmpty() || p.isEmpty()) { alert("Semua field wajib diisi!"); return; }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "INSERT INTO tb_user (username,password,nama_lengkap,level) VALUES (?,?,?,?)")) {
            ps.setString(1, u); ps.setString(2, p); ps.setString(3, n); ps.setString(4, cbLevel.getValue());
            ps.executeUpdate();
            alert("User berhasil ditambahkan!\nID ditentukan otomatis oleh sistem.");
            bersihkan();
            loadData();
        } catch (SQLException e) { alert("Gagal: " + e.getMessage()); }
    }

    private void hapus() {
        UserRow sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) { alert("Pilih user yang akan dihapus!"); return; }
        if (sel.getUsername().equals("admin")) { alert("Akun admin utama tidak dapat dihapus!"); return; }
        Alert cf = new Alert(Alert.AlertType.CONFIRMATION, "Hapus user: " + sel.getUsername() + "?", ButtonType.YES, ButtonType.NO);
        if (cf.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM tb_user WHERE id_user=?")) {
                ps.setInt(1, sel.getId()); ps.executeUpdate(); loadData();
            } catch (SQLException e) { alert("Gagal: " + e.getMessage()); }
        }
    }

    private void bersihkan() {
        tfUsername.clear(); tfNama.clear(); tfPass.clear();
        cbLevel.setValue("Petugas");
        table.getSelectionModel().clearSelection();
    }

    private void loadData() {
        data.clear();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM tb_user ORDER BY id_user")) {
            while (rs.next())
                data.add(new UserRow(rs.getInt("id_user"), rs.getString("username"),
                    rs.getString("nama_lengkap"), rs.getString("level")));
        } catch (SQLException e) { System.err.println(e.getMessage()); }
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
    private void alert(String m) { new Alert(Alert.AlertType.WARNING, m, ButtonType.OK).showAndWait(); }

    public VBox getView() { return view; }

    public static class UserRow {
        private int id; private String username, namaLengkap, level;
        public UserRow(int id, String u, String n, String l) { this.id=id; username=u; namaLengkap=n; level=l; }
        public int    getId()          { return id; }
        public String getUsername()    { return username; }
        public String getNamaLengkap() { return namaLengkap; }
        public String getLevel()       { return level; }
    }
}