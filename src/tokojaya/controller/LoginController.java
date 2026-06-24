package tokojaya.controller;

import javafx.animation.*;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.util.Duration;
import tokojaya.MainApp;
import tokojaya.util.DatabaseConnection;
import tokojaya.util.UserSession;

import java.sql.*;

public class LoginController {

    private MainApp app;
    private VBox view;

    public LoginController(MainApp app) {
        this.app = app;
        buildView();
    }

    private void buildView() {
        StackPane root = new StackPane();
        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #f3ede3, #fffcf8, #eee8de);");

        // Dekorasi lingkaran latar
        for (int i = 0; i < 4; i++) {
            Circle c = new Circle(60 + i * 35);
            c.setFill(Color.web("#8aab8e", 0.05 + i * 0.02));
            c.setTranslateX(-250 + i * 160);
            c.setTranslateY(-180 + i * 90);
            root.getChildren().add(c);
            ScaleTransition st = new ScaleTransition(Duration.seconds(4 + i), c);
            st.setFromX(1); st.setToX(1.25);
            st.setFromY(1); st.setToY(1.25);
            st.setAutoReverse(true);
            st.setCycleCount(Animation.INDEFINITE);
            st.play();
        }

        VBox card = new VBox(18);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(48, 56, 48, 56));
        card.setMaxWidth(400);
        card.setStyle("""
            -fx-background-color: rgba(255,252,248,0.96);
            -fx-background-radius: 20;
            -fx-border-color: #e2d9cc;
            -fx-border-radius: 20;
            -fx-border-width: 1;
            -fx-effect: dropshadow(gaussian, rgba(138,171,142,0.18), 28, 0, 0, 8);
            """);

        Label icon = new Label("🏪");
        icon.setStyle("-fx-font-size: 48px;");

        Label title = new Label("BERKAH JAYA");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #3d3530; -fx-font-family: Georgia; -fx-letter-spacing: 2;");

        Label subtitle = new Label("Sistem Manajemen Toko");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #8aab8e; -fx-font-style: italic;");

        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #e2d9cc;");

        Label lblStatus = new Label("");
        lblStatus.setStyle("-fx-text-fill: #b8956a; -fx-font-size: 11px; -fx-font-family: sans-serif;");

        TextField tfUser = mkField("Username...");
        PasswordField tfPass = mkPass("Password...");

        // Label role hint
        Label hintRole = new Label("💡  admin / petugas1");
        hintRole.setStyle("-fx-text-fill: #b8a89a; -fx-font-size: 10px; -fx-font-family: sans-serif;");

        Button btnLogin = new Button("MASUK");
        btnLogin.setMaxWidth(Double.MAX_VALUE);
        btnLogin.setStyle("""
            -fx-background-color: linear-gradient(to right, #8aab8e, #6d9471);
            -fx-text-fill: #fffcf8;
            -fx-font-size: 13px;
            -fx-font-weight: bold;
            -fx-font-family: sans-serif;
            -fx-padding: 13 0;
            -fx-background-radius: 10;
            -fx-cursor: hand;
            """);
        btnLogin.setOnMouseEntered(e -> btnLogin.setStyle("""
            -fx-background-color: linear-gradient(to right, #6d9471, #5a7d5e);
            -fx-text-fill: #fffcf8; -fx-font-size: 13px; -fx-font-weight: bold;
            -fx-font-family: sans-serif; -fx-padding: 13 0; -fx-background-radius: 10; -fx-cursor: hand;
            -fx-effect: dropshadow(gaussian, rgba(138,171,142,0.4), 12, 0, 0, 3);
            """));
        btnLogin.setOnMouseExited(e -> btnLogin.setStyle("""
            -fx-background-color: linear-gradient(to right, #8aab8e, #6d9471);
            -fx-text-fill: #fffcf8; -fx-font-size: 13px; -fx-font-weight: bold;
            -fx-font-family: sans-serif; -fx-padding: 13 0; -fx-background-radius: 10; -fx-cursor: hand;
            """));

        btnLogin.setOnAction(e -> doLogin(tfUser, tfPass, lblStatus, card));
        tfPass.setOnAction(e -> btnLogin.fire());

        card.getChildren().addAll(icon, title, subtitle, sep,
            mkLabel("Username"), tfUser,
            mkLabel("Password"), tfPass,
            hintRole, lblStatus, btnLogin);

        card.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(700), card);
        ft.setFromValue(0); ft.setToValue(1); ft.play();

        root.getChildren().add(card);
        view = new VBox(root);
        VBox.setVgrow(root, Priority.ALWAYS);
    }

    private void doLogin(TextField tfUser, PasswordField tfPass,
                         Label lblStatus, VBox card) {
        String user = tfUser.getText().trim();
        String pass = tfPass.getText().trim();
        if (user.isEmpty() || pass.isEmpty()) {
            lblStatus.setText("⚠  Username dan password wajib diisi!");
            return;
        }
        try {
            String sql = "SELECT id_user, nama_lengkap, level FROM tb_user " +
                         "WHERE username=? AND password=?";
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, user); ps.setString(2, pass);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                // Simpan ke session
                UserSession.login(
                    rs.getInt("id_user"),
                    rs.getString("nama_lengkap"),
                    rs.getString("level")
                );
                app.showDashboard();
            } else {
                lblStatus.setText("❌  Username atau password salah!");
                shake(card);
            }
        } catch (SQLException ex) {
            lblStatus.setText("❌  Gagal konek database: " + ex.getMessage());
        }
    }

    private void shake(VBox n) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(70), n);
        tt.setFromX(-10); tt.setToX(10);
        tt.setCycleCount(4); tt.setAutoReverse(true); tt.play();
    }

    private TextField mkField(String p) {
        TextField tf = new TextField(); tf.setPromptText(p);
        tf.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:10 12;-fx-font-size:13px;-fx-font-family:sans-serif;");
        return tf;
    }
    private PasswordField mkPass(String p) {
        PasswordField pf = new PasswordField(); pf.setPromptText(p);
        pf.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:10 12;-fx-font-size:13px;-fx-font-family:sans-serif;");
        return pf;
    }
    private Label mkLabel(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-text-fill:#8a7d75;-fx-font-size:11px;-fx-font-weight:bold;-fx-font-family:sans-serif;");
        return l;
    }

    public VBox getView() { return view; }
}