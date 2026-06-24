package tokojaya;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import tokojaya.controller.DashboardController;
import tokojaya.controller.LoginController;

public class MainApp extends Application {

    private Stage      primaryStage;
    private BorderPane rootLayout;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        primaryStage.setTitle("🏪 Toko Berkah Jaya — Sistem Manajemen");
        primaryStage.setMinWidth(1100);
        primaryStage.setMinHeight(700);

        rootLayout = new BorderPane();
        rootLayout.setStyle("-fx-background-color: #faf7f2;");

        showLoginView();
        primaryStage.show();
    }

    public void showLoginView() {
        rootLayout.setCenter(new LoginController(this).getView());
        Scene scene = new Scene(rootLayout, 1100, 700);
        scene.getStylesheets().add(getClass().getResource("/tokojaya/style.css").toExternalForm());
        primaryStage.setScene(scene);
    }

    /** Dipanggil setelah login berhasil — UserSession sudah terisi */
    public void showDashboard() {
        rootLayout.setCenter(new DashboardController(this).getView());
    }

    public Stage getPrimaryStage() { return primaryStage; }

    public static void main(String[] args) { launch(args); }
}