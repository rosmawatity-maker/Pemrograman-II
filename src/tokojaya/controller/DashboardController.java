package tokojaya.controller;

import javafx.animation.*;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import tokojaya.MainApp;
import tokojaya.util.UserSession;

/**
 * Dashboard utama — sidebar ditampilkan sesuai level user.
 *
 * Admin    → semua menu tersedia
 * Petugas  → menu Barang, Customer, User disembunyikan (grayed-out + locked)
 */
public class DashboardController {

    private MainApp    app;
    private BorderPane view;
    private StackPane  contentArea;
    private Button     activeMenuBtn;

    public DashboardController(MainApp app) {
        this.app = app;
        buildView();
    }

    private void buildView() {
        view = new BorderPane();
        view.setStyle("-fx-background-color: #faf7f2;");

        contentArea = new StackPane();
        contentArea.setStyle("-fx-background-color: #faf7f2;");

        VBox mainArea = new VBox();
        mainArea.getChildren().addAll(buildHeader(), contentArea);
        VBox.setVgrow(contentArea, Priority.ALWAYS);

        view.setLeft(buildSidebar());
        view.setCenter(mainArea);

        showHome();
    }

    // ── Header ───────────────────────────────────────────────────
    private HBox buildHeader() {
        HBox h = new HBox();
        h.setAlignment(Pos.CENTER_LEFT);
        h.setPadding(new Insets(11, 20, 11, 20));
        h.setStyle("-fx-background-color: #fffcf8; -fx-border-color: #e2d9cc; -fx-border-width: 0 0 1 0;");

        String tanggal = java.time.LocalDate.now()
            .format(java.time.format.DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy"));
        Label lblTgl = new Label("📅  " + tanggal);
        lblTgl.setStyle("-fx-text-fill: #8a7d75; -fx-font-size: 11px; -fx-font-family: sans-serif;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        // Badge level user
        String level  = UserSession.getLevel();
        String badgeBg   = UserSession.isAdmin() ? "#d4e5d6" : "#f3ede3";
        String badgeText = UserSession.isAdmin() ? "#3a5c3d" : "#8a7d75";
        Label lblBadge = new Label(level);
        lblBadge.setStyle("-fx-background-color:" + badgeBg + ";-fx-text-fill:" + badgeText +
            ";-fx-font-size:10px;-fx-font-weight:bold;-fx-font-family:sans-serif;" +
            "-fx-padding:3 10;-fx-background-radius:20;");

        Label lblUser = new Label("👤  " + UserSession.getNamaLengkap());
        lblUser.setStyle("-fx-text-fill: #3d3530; -fx-font-size: 12px; -fx-font-family: sans-serif; -fx-font-weight: bold;");

        Button btnOut = new Button("Keluar");
        btnOut.setStyle("-fx-background-color:transparent;-fx-text-fill:#b8956a;-fx-border-color:#b8956a;-fx-border-radius:6;-fx-padding:4 12;-fx-cursor:hand;-fx-font-size:11px;-fx-font-family:sans-serif;");
        btnOut.setOnAction(e -> { UserSession.logout(); app.showLoginView(); });

        h.getChildren().addAll(lblTgl, sp, lblBadge, new Label("  "), lblUser, new Label("  "), btnOut);
        return h;
    }

    // ── Sidebar ──────────────────────────────────────────────────
    private VBox buildSidebar() {
        VBox sb = new VBox(0);
        sb.setPrefWidth(215);
        sb.setStyle("-fx-background-color: #fffcf8; -fx-border-color: #e2d9cc; -fx-border-width: 0 1 0 0;");

        // Logo
        VBox logo = new VBox(4);
        logo.setAlignment(Pos.CENTER);
        logo.setPadding(new Insets(22, 15, 18, 15));
        logo.setStyle("-fx-border-color: #e2d9cc; -fx-border-width: 0 0 1 0;");
        Label ic = new Label("🏪"); ic.setStyle("-fx-font-size: 34px;");
        Label nm = new Label("BERKAH JAYA");
        nm.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #3d3530; -fx-font-family: Georgia;");
        Label sub = new Label("Manajemen Toko");
        sub.setStyle("-fx-font-size: 10px; -fx-text-fill: #8aab8e; -fx-font-style: italic;");
        logo.getChildren().addAll(ic, nm, sub);

        // Menu container
        VBox menu = new VBox(2);
        menu.setPadding(new Insets(14, 10, 10, 10));

        // ─ Section: SEMUA USER ────────────────────────────────────
        menu.getChildren().add(sectionLabel("UMUM"));

        Button btnHome   = menuBtn("🏠  Beranda");
        Button btnTrx    = menuBtn("🛒  Transaksi");
        Button btnLapor  = menuBtn("📊  Laporan");
        btnHome.setOnAction(e  -> { setActive(btnHome);  showHome(); });
        btnTrx.setOnAction(e   -> { setActive(btnTrx);   showTransaksi(); });
        btnLapor.setOnAction(e -> { setActive(btnLapor); showLaporan(); });
        menu.getChildren().addAll(btnHome, btnTrx, btnLapor);

        // ─ Section: ADMIN ONLY ────────────────────────────────────
        menu.getChildren().add(sectionLabel("ADMIN ONLY"));

        Button btnBarang   = menuBtn("📦  Data Barang");
        Button btnCustomer = menuBtn("👥  Data Customer");
        Button btnUser     = menuBtn("🔑  Manajemen User");

        if (UserSession.canManageBarang()) {
            btnBarang.setOnAction(e   -> { setActive(btnBarang);   showBarang(); });
            btnCustomer.setOnAction(e -> { setActive(btnCustomer); showCustomer(); });
            btnUser.setOnAction(e     -> { setActive(btnUser);     showUser(); });
        } else {
            // Petugas: tampilkan tombol tapi dikunci dan berwarna abu
            lockBtn(btnBarang);
            lockBtn(btnCustomer);
            lockBtn(btnUser);
        }

        menu.getChildren().addAll(btnBarang, btnCustomer, btnUser);

        // Spacer + versi
        Region sp = new Region(); VBox.setVgrow(sp, Priority.ALWAYS);
        Label ver = new Label("v2.0.0 • Pemrograman 2");
        ver.setStyle("-fx-text-fill: #cfc4b4; -fx-font-size: 9px; -fx-padding: 10; -fx-font-family: sans-serif;");

        sb.getChildren().addAll(logo, menu, sp, ver);

        setActive(btnHome);
        return sb;
    }

    // ── Halaman ──────────────────────────────────────────────────

    private void showHome()       { switchContent(new HomeController().getView()); }
    private void showBarang()     { switchContent(new BarangController().getView()); }
    private void showCustomer()   { switchContent(new CustomerController().getView()); }
    private void showTransaksi()  { switchContent(new TransaksiController().getView()); }
    private void showLaporan()    { switchContent(new LaporanController().getView()); }
    private void showUser()       { switchContent(new UserController().getView()); }

    private void switchContent(Node node) {
        contentArea.getChildren().setAll(node);
        FadeTransition ft = new FadeTransition(Duration.millis(200), node);
        ft.setFromValue(0); ft.setToValue(1); ft.play();
    }

    // ── UI Helpers ────────────────────────────────────────────────

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill:#cfc4b4;-fx-font-size:9px;-fx-font-weight:bold;-fx-padding:12 8 4 8;-fx-font-family:sans-serif;");
        return l;
    }

    private Button menuBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setPadding(new Insets(10, 14, 10, 14));
        applyMenuStyle(b, false);
        b.setOnMouseEntered(e -> { if (b != activeMenuBtn) applyMenuStyle(b, true); });
        b.setOnMouseExited(e  -> { if (b != activeMenuBtn) applyMenuStyle(b, false); });
        return b;
    }

    /** Kunci tombol untuk Petugas — tampilkan ikon gembok */
    private void lockBtn(Button b) {
        String txt = b.getText();
        b.setText(txt + "  🔒");
        b.setStyle("-fx-background-color:transparent;-fx-text-fill:#cfc4b4;" +
                   "-fx-font-size:12px;-fx-background-radius:8;-fx-cursor:default;" +
                   "-fx-max-width:infinity;-fx-alignment:CENTER-LEFT;-fx-padding:10 14;-fx-font-family:sans-serif;");
        b.setDisable(false);  // tampak tapi tidak fungsional (cursor default)
        // Klik → tampilkan pesan akses ditolak
        b.setOnAction(e -> {
            Alert a = new Alert(Alert.AlertType.WARNING,
                "Fitur ini hanya dapat diakses oleh Admin.\n\nHubungi Admin untuk mendapatkan akses.",
                ButtonType.OK);
            a.setTitle("Akses Ditolak");
            a.setHeaderText("🔒  Tidak Punya Izin");
            a.showAndWait();
        });
    }

    private void applyMenuStyle(Button b, boolean hover) {
        String bg  = hover ? "rgba(138,171,142,0.12)" : "transparent";
        String clr = hover ? "#6d9471" : "#8a7d75";
        b.setStyle("-fx-background-color:" + bg + ";-fx-text-fill:" + clr +
                   ";-fx-font-size:12px;-fx-background-radius:8;-fx-cursor:hand;" +
                   "-fx-max-width:infinity;-fx-alignment:CENTER-LEFT;-fx-padding:10 14;-fx-font-family:sans-serif;");
    }

    private void setActive(Button b) {
        if (activeMenuBtn != null) applyMenuStyle(activeMenuBtn, false);
        activeMenuBtn = b;
        b.setStyle("-fx-background-color:linear-gradient(to right,rgba(138,171,142,0.18),transparent);" +
                   "-fx-text-fill:#6d9471;-fx-font-size:12px;-fx-font-weight:bold;" +
                   "-fx-background-radius:0 8 8 0;-fx-border-color:#8aab8e transparent transparent transparent;" +
                   "-fx-border-width:0 0 0 3;-fx-cursor:hand;" +
                   "-fx-max-width:infinity;-fx-alignment:CENTER-LEFT;-fx-padding:10 14;-fx-font-family:sans-serif;");
    }

    public BorderPane getView() { return view; }
}