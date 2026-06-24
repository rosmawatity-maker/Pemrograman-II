package tokojaya.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.print.*;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import tokojaya.dao.PenjualanDAO;
import tokojaya.model.DetailPenjualan;
import tokojaya.model.Penjualan;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class LaporanController {

    private VBox view;
    private TableView<Penjualan> table;
    private ObservableList<Penjualan> data     = FXCollections.observableArrayList();
    private javafx.collections.transformation.FilteredList<Penjualan> filteredData;
    private PenjualanDAO dao = new PenjualanDAO();

    private Label  lblTotal, lblJumlahTrx;
    private Button btnHariIni, btnSemua;
    private boolean modeHariIni = false;

    public LaporanController() { buildView(); loadSemua(); }

    private void buildView() {
        view = new VBox(16);
        view.setPadding(new Insets(28));
        view.setStyle("-fx-background-color:#faf7f2;");

        Label title = new Label("📊  Laporan Penjualan");
        title.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:Georgia;");
        Label sub = new Label("Riwayat seluruh transaksi penjualan toko");
        sub.setStyle("-fx-font-size:11px;-fx-text-fill:#8a7d75;-fx-font-family:sans-serif;");
        Separator sep = new Separator();

        // ── Toolbar ──────────────────────────────────────────────
        HBox toolbar = new HBox(10);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        btnHariIni = mkBtn("📅  Hari Ini", "#b8956a", "#a07d52");
        btnSemua   = mkBtn("📋  Semua Data", "#8aab8e", "#6d9471");
        Button btnRefresh = mkBtn("🔄  Refresh", "#cfc4b4", "#b8a89a");
        Button btnCetakPdf = mkBtn("🖨  Cetak PDF", "#4a90a4", "#357a8a");

        btnHariIni.setOnAction(e  -> { modeHariIni = true;  loadHariIni(); updateToolbarStyle(); });
        btnSemua.setOnAction(e    -> { modeHariIni = false; loadSemua();   updateToolbarStyle(); });
        btnRefresh.setOnAction(e  -> { if (modeHariIni) loadHariIni(); else loadSemua(); });
        btnCetakPdf.setOnAction(e -> cetakPdf());

        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        toolbar.getChildren().addAll(btnHariIni, btnSemua, btnRefresh, sp, btnCetakPdf);

        // ── Search bar ────────────────────────────────────────────
        TextField tfSearch = new TextField();
        tfSearch.setPromptText("🔍  Cari no. faktur, customer, atau kasir...");
        tfSearch.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;" +
                          "-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;" +
                          "-fx-padding:8 12;-fx-font-family:sans-serif;-fx-font-size:12px;");

        filteredData = new javafx.collections.transformation.FilteredList<>(data, p -> true);
        tfSearch.textProperty().addListener((obs, old, kw) -> {
            filteredData.setPredicate(p -> {
                if (kw == null || kw.isBlank()) return true;
                String k = kw.toLowerCase();
                return (p.getNoFaktur()     != null && p.getNoFaktur().toLowerCase().contains(k))
                    || (p.getNamaCustomer() != null && p.getNamaCustomer().toLowerCase().contains(k))
                    || (p.getNamaUser()     != null && p.getNamaUser().toLowerCase().contains(k))
                    || (p.getTglTransaksi() != null && p.getTglTransaksi().toString().contains(k));
            });
        });

        javafx.collections.transformation.SortedList<Penjualan> sortedData =
            new javafx.collections.transformation.SortedList<>(filteredData);

        // ── Tabel ringkas ─────────────────────────────────────────
        table = new TableView<>(sortedData);
        sortedData.comparatorProperty().bind(table.comparatorProperty());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Belum ada transaksi."));

        TableColumn<Penjualan, String> cFak = centerCol("No. Faktur", "noFaktur", 170);

        TableColumn<Penjualan, String> cTgl = new TableColumn<>("Tanggal");
        cTgl.setPrefWidth(110);
        cTgl.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getTglTransaksi() == null ? "-" : d.getValue().getTglTransaksi().toString()));
        cTgl.setCellFactory(c -> centerCell());

        TableColumn<Penjualan, String> cCust  = centerCol("Customer",    "namaCustomer", 150);
        TableColumn<Penjualan, String> cKasir = centerCol("Kasir",       "namaUser",     120);

        // Kolom jumlah item (ringkas)
        TableColumn<Penjualan, String> cQty = new TableColumn<>("Jml Item");
        cQty.setPrefWidth(80);
        cQty.setCellValueFactory(d -> new SimpleStringProperty(
            String.valueOf(d.getValue().getJumlahBeli())));
        cQty.setCellFactory(c -> centerCell());

        // Kolom total
        TableColumn<Penjualan, String> cTot = new TableColumn<>("Total");
        cTot.setPrefWidth(140);
        cTot.setCellValueFactory(d ->
            new SimpleStringProperty("Rp " + String.format("%,.0f", d.getValue().getTotalBayar())));
        cTot.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : v);
                setAlignment(Pos.CENTER_RIGHT);
                setStyle("-fx-alignment:CENTER-RIGHT;-fx-text-fill:#6d9471;-fx-font-weight:bold;-fx-font-family:sans-serif;");
            }
        });

        // Kolom Aksi: Detail + Cetak Resi + Batalkan
        TableColumn<Penjualan, Void> cAksi = new TableColumn<>("Aksi");
        cAksi.setPrefWidth(230);
        cAksi.setCellFactory(c -> new TableCell<>() {
            final Button btnDetail = new Button("🔍 Detail");
            final Button btnCetak  = new Button("🖨 Resi");
            final Button btnBatal  = new Button("❌ Batal");
            final HBox   hb        = new HBox(6, btnDetail, btnCetak, btnBatal);
            {
                hb.setAlignment(Pos.CENTER);
                btnDetail.setStyle("-fx-background-color:#4a90a4;-fx-text-fill:white;-fx-background-radius:6;" +
                                   "-fx-cursor:hand;-fx-font-size:11px;-fx-padding:4 9;-fx-font-family:sans-serif;");
                btnCetak.setStyle("-fx-background-color:#8aab8e;-fx-text-fill:white;-fx-background-radius:6;" +
                                  "-fx-cursor:hand;-fx-font-size:11px;-fx-padding:4 9;-fx-font-family:sans-serif;");
                btnBatal.setStyle("-fx-background-color:#c0392b;-fx-text-fill:white;-fx-background-radius:6;" +
                                  "-fx-cursor:hand;-fx-font-size:11px;-fx-padding:4 9;-fx-font-family:sans-serif;");

                btnDetail.setOnAction(e -> tampilkanDetail(getTableView().getItems().get(getIndex())));
                btnCetak.setOnAction(e  -> cetakResi(getTableView().getItems().get(getIndex())));
                btnBatal.setOnAction(e  -> batalkanTransaksi(getTableView().getItems().get(getIndex())));
            }
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : hb);
                setAlignment(Pos.CENTER);
            }
        });

        table.getColumns().addAll(cFak, cTgl, cCust, cQty, cTot, cKasir, cAksi);

        // ── Summary bawah ─────────────────────────────────────────
        HBox summary = new HBox(20);
        summary.setPadding(new Insets(13, 20, 13, 20));
        summary.setAlignment(Pos.CENTER_LEFT);
        summary.setStyle("-fx-background-color:#fffcf8;-fx-background-radius:10;-fx-border-color:#e2d9cc;-fx-border-radius:10;");

        lblTotal = new Label("Total Pendapatan: Rp 0");
        lblTotal.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:#6d9471;-fx-font-family:sans-serif;");
        lblJumlahTrx = new Label("0 Transaksi");
        lblJumlahTrx.setStyle("-fx-font-size:12px;-fx-text-fill:#8a7d75;-fx-font-family:sans-serif;");

        summary.getChildren().addAll(lblTotal, new Label(" | "), lblJumlahTrx);

        view.getChildren().addAll(title, sub, sep, toolbar, tfSearch, table, summary);
        updateToolbarStyle();
    }

    // ── Toolbar style aktif/tidak aktif ──────────────────────────
    private void updateToolbarStyle() {
        String aktif   = "-fx-background-color:#3d3530;-fx-text-fill:#fffcf8;-fx-background-radius:8;-fx-cursor:hand;-fx-padding:8 18;-fx-font-size:12px;-fx-font-family:sans-serif;";
        String nonAktif_gold  = "-fx-background-color:#b8956a;-fx-text-fill:#fffcf8;-fx-background-radius:8;-fx-cursor:hand;-fx-padding:8 18;-fx-font-size:12px;-fx-font-family:sans-serif;";
        String nonAktif_green = "-fx-background-color:#8aab8e;-fx-text-fill:#fffcf8;-fx-background-radius:8;-fx-cursor:hand;-fx-padding:8 18;-fx-font-size:12px;-fx-font-family:sans-serif;";
        btnHariIni.setStyle(modeHariIni  ? aktif : nonAktif_gold);
        btnSemua.setStyle(!modeHariIni   ? aktif : nonAktif_green);
    }

    // ── Load Data ─────────────────────────────────────────────────
    private void loadSemua() {
        try {
            List<Penjualan> list = dao.getAllPenjualan();
            data.setAll(list);
            updateSummary(list);
        } catch (SQLException e) {
            showErr(e);
        }
    }

    private void loadHariIni() {
        try {
            List<Penjualan> list = dao.getPenjualanHariIni();
            data.setAll(list);
            updateSummary(list);
        } catch (SQLException e) {
            showErr(e);
        }
    }

    private void updateSummary(List<Penjualan> list) {
        double total = list.stream().mapToDouble(Penjualan::getTotalBayar).sum();
        lblTotal.setText("Total Pendapatan: Rp " + String.format("%,.0f", total));
        lblJumlahTrx.setText(list.size() + " Transaksi" + (modeHariIni ? "  (Hari Ini)" : "  (Semua)"));
        // Update summary ikut filter aktif
        filteredData.addListener((javafx.collections.ListChangeListener<Penjualan>) c -> {
            double ft = filteredData.stream().mapToDouble(Penjualan::getTotalBayar).sum();
            lblTotal.setText("Total Pendapatan: Rp " + String.format("%,.0f", ft));
            lblJumlahTrx.setText(filteredData.size() + " Transaksi" + (modeHariIni ? "  (Hari Ini)" : "  (Semua)"));
        });
    }

    // ── Popup Detail Transaksi ────────────────────────────────────
    private void tampilkanDetail(Penjualan p) {
        Stage stage = new Stage();
        stage.setTitle("Detail Transaksi — " + p.getNoFaktur());
        stage.setMinWidth(420);

        VBox root = new VBox(12);
        root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color:#faf7f2;");

        Label lJudul = new Label("📄 Detail Transaksi");
        lJudul.setStyle("-fx-font-size:16px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:Georgia;");

        // Info header
        VBox info = new VBox(5);
        info.setPadding(new Insets(12));
        info.setStyle("-fx-background-color:#fffcf8;-fx-background-radius:10;-fx-border-color:#e2d9cc;-fx-border-radius:10;");
        info.getChildren().addAll(
            infoRow("No. Faktur", p.getNoFaktur()),
            infoRow("Tanggal",    p.getTglTransaksi() != null ? p.getTglTransaksi().toString() : "-"),
            infoRow("Customer",   p.getNamaCustomer()),
            infoRow("Kasir",      p.getNamaUser())
        );

        // Tabel item
        TableView<DetailPenjualan> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setPrefHeight(200);

        TableColumn<DetailPenjualan, String> cNama = new TableColumn<>("Nama Barang");
        cNama.setCellValueFactory(new PropertyValueFactory<>("namaBarang"));

        TableColumn<DetailPenjualan, Integer> cQty = new TableColumn<>("Qty");
        cQty.setCellValueFactory(new PropertyValueFactory<>("jumlahBeli"));
        cQty.setPrefWidth(55);

        TableColumn<DetailPenjualan, String> cHrg = new TableColumn<>("Harga Satuan");
        cHrg.setCellValueFactory(d ->
            new SimpleStringProperty("Rp " + String.format("%,.0f", d.getValue().getHargaSatuan())));
        cHrg.setPrefWidth(120);

        TableColumn<DetailPenjualan, String> cSub = new TableColumn<>("Subtotal");
        cSub.setCellValueFactory(d ->
            new SimpleStringProperty("Rp " + String.format("%,.0f", d.getValue().getSubtotal())));
        cSub.setPrefWidth(120);
        cSub.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : v);
                setStyle("-fx-text-fill:#6d9471;-fx-font-weight:bold;-fx-alignment:CENTER-RIGHT;");
            }
        });

        tbl.getColumns().addAll(cNama, cQty, cHrg, cSub);

        try {
            List<DetailPenjualan> details = dao.getDetailByIdJual(p.getIdJual());
            tbl.setItems(FXCollections.observableArrayList(details));
        } catch (SQLException e) {
            showErr(e);
        }

        // Total
        HBox totalRow = new HBox();
        totalRow.setAlignment(Pos.CENTER_RIGHT);
        totalRow.setPadding(new Insets(8, 4, 4, 4));
        Label lTotal = new Label("TOTAL  :  Rp " + String.format("%,.0f", p.getTotalBayar()));
        lTotal.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:#6d9471;-fx-font-family:sans-serif;");
        totalRow.getChildren().add(lTotal);

        Button btnTutup = new Button("✖  Tutup");
        btnTutup.setStyle("-fx-background-color:#c0a090;-fx-text-fill:white;-fx-background-radius:8;" +
                          "-fx-cursor:hand;-fx-padding:8 20;-fx-font-family:sans-serif;");
        btnTutup.setMaxWidth(Double.MAX_VALUE);
        btnTutup.setOnAction(e -> stage.close());

        root.getChildren().addAll(lJudul, info, tbl, totalRow, btnTutup);
        stage.setScene(new Scene(root, 450, 460));
        stage.show();
    }

    private HBox infoRow(String label, String value) {
        HBox row = new HBox(8);
        Label lbl = new Label(label + " :");
        lbl.setMinWidth(90);
        lbl.setStyle("-fx-text-fill:#8a7d75;-fx-font-size:11px;-fx-font-family:sans-serif;");
        Label val = new Label(value != null ? value : "-");
        val.setStyle("-fx-text-fill:#3d3530;-fx-font-size:11px;-fx-font-weight:bold;-fx-font-family:sans-serif;");
        row.getChildren().addAll(lbl, val);
        return row;
    }

    // ── Cetak Resi / Struk (jendela terpisah) ─────────────────────
    private void cetakResi(Penjualan p) {
        try {
            List<DetailPenjualan> details = dao.getDetailByIdJual(p.getIdJual());

            Stage resiStage = new Stage();
            resiStage.setTitle("🖨 Struk / Resi — " + p.getNoFaktur());
            resiStage.setResizable(false);

            VBox root = new VBox(6);
            root.setPadding(new Insets(24));
            root.setStyle("-fx-background-color:white;");
            root.setPrefWidth(320);

            Label lToko   = new Label("TOKO BERKAH JAYA");
            lToko.setStyle("-fx-font-size:16px;-fx-font-weight:bold;-fx-font-family:monospace;");
            Label lSub    = new Label("Sistem Manajemen Toko v2.0");
            lSub.setStyle("-fx-font-size:10px;-fx-font-family:monospace;-fx-text-fill:#888;");
            Label garis1  = new Label("================================");
            garis1.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");

            Label lFaktur = new Label("No. Faktur : " + p.getNoFaktur());
            Label lTgl    = new Label("Tanggal    : " + (p.getTglTransaksi() != null ? p.getTglTransaksi().toString() : "-"));
            Label lCust   = new Label("Customer   : " + (p.getNamaCustomer() != null ? p.getNamaCustomer() : "-"));
            Label lKasir  = new Label("Kasir      : " + (p.getNamaUser() != null ? p.getNamaUser() : "-"));
            for (Label l : new Label[]{lFaktur, lTgl, lCust, lKasir})
                l.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");

            Label garis2 = new Label("--------------------------------");
            garis2.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");

            VBox itemBox = new VBox(3);
            for (DetailPenjualan d : details) {
                Label lItem = new Label(d.getNamaBarang());
                lItem.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");
                Label lQty  = new Label(String.format("  %d x Rp %,.0f", d.getJumlahBeli(), d.getHargaSatuan()));
                lQty.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");
                Label lSubT = new Label(String.format("  = Rp %,.0f", d.getSubtotal()));
                lSubT.setStyle("-fx-font-family:monospace;-fx-font-size:11px;-fx-text-fill:#3a7a3a;");
                itemBox.getChildren().addAll(lItem, lQty, lSubT);
            }

            Label garis3 = new Label("================================");
            garis3.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");
            Label lTotal = new Label(String.format("TOTAL      : Rp %,.0f", p.getTotalBayar()));
            lTotal.setStyle("-fx-font-family:monospace;-fx-font-size:12px;-fx-font-weight:bold;");

            Label garis4  = new Label("--------------------------------");
            garis4.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");
            Label terima  = new Label("   Terima kasih atas kunjungan   ");
            terima.setStyle("-fx-font-family:monospace;-fx-font-size:11px;-fx-text-fill:#888;");
            Label terima2 = new Label("          anda! 😊");
            terima2.setStyle("-fx-font-family:monospace;-fx-font-size:11px;-fx-text-fill:#888;");

            Button btnTutup = new Button("✖  Tutup");
            btnTutup.setMaxWidth(Double.MAX_VALUE);
            btnTutup.setStyle("-fx-background-color:#c0392b;-fx-text-fill:white;-fx-background-radius:8;" +
                              "-fx-cursor:hand;-fx-padding:8;-fx-font-family:sans-serif;");
            btnTutup.setOnAction(e -> resiStage.close());

            root.getChildren().addAll(
                lToko, lSub, garis1,
                lFaktur, lTgl, lCust, lKasir,
                garis2, itemBox, garis3, lTotal,
                garis4, terima, terima2,
                new Label(""), btnTutup
            );

            resiStage.setScene(new Scene(root));
            resiStage.show();

        } catch (SQLException e) {
            showErr(e);
        }
    }

    // ── Batalkan Transaksi ─────────────────────────────────────────
    private void batalkanTransaksi(Penjualan p) {
        Alert cf = new Alert(Alert.AlertType.CONFIRMATION,
            "Batalkan transaksi " + p.getNoFaktur() + "?\n\nStok barang yang terjual akan dikembalikan secara otomatis.",
            ButtonType.YES, ButtonType.NO);
        cf.setTitle("Konfirmasi Pembatalan");
        cf.setHeaderText("❌ Batalkan Transaksi");
        if (cf.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        try {
            dao.batalTransaksi(p.getIdJual());
            new Alert(Alert.AlertType.INFORMATION,
                "✅ Transaksi " + p.getNoFaktur() + " berhasil dibatalkan.\nStok barang telah dikembalikan.",
                ButtonType.OK).showAndWait();
            if (modeHariIni) loadHariIni(); else loadSemua();
        } catch (SQLException e) {
            showErr(e);
        }
    }

    // ── Cetak PDF via PrinterJob ──────────────────────────────────
    private void cetakPdf() {
        // Buat konten yang akan dicetak
        VBox printNode = buildPrintNode();

        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            new Alert(Alert.AlertType.ERROR, "Tidak ada printer yang tersedia.\nPastikan ada printer (atau PDF printer) yang terpasang.", ButtonType.OK).showAndWait();
            return;
        }

        // Tampilkan dialog printer (user bisa pilih 'Save as PDF' di sini)
        boolean proceed = job.showPrintDialog(view.getScene().getWindow());
        if (!proceed) return;

        PageLayout pageLayout = job.getJobSettings().getPageLayout();
        double pageW = pageLayout.getPrintableWidth();
        double pageH = pageLayout.getPrintableHeight();

        // Scale agar muat di halaman
        double scaleX = pageW  / printNode.getBoundsInParent().getWidth();
        double scaleY = pageH  / printNode.getBoundsInParent().getHeight();
        double scale  = Math.min(scaleX, scaleY);
        if (scale < 1.0) {
            printNode.getTransforms().add(new Scale(scale, scale));
        }

        boolean printed = job.printPage(printNode);
        if (printed) {
            job.endJob();
            new Alert(Alert.AlertType.INFORMATION, "✅ Laporan berhasil dikirim ke printer!", ButtonType.OK).showAndWait();
        } else {
            new Alert(Alert.AlertType.ERROR, "Gagal mencetak.", ButtonType.OK).showAndWait();
        }
    }

    private VBox buildPrintNode() {
        String judulMode = modeHariIni
            ? "Laporan Penjualan — Hari Ini (" + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ")"
            : "Laporan Penjualan — Semua Data";

        VBox root = new VBox(8);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color:white;");
        root.setPrefWidth(700);

        Label lToko = new Label("TOKO BERKAH JAYA");
        lToko.setStyle("-fx-font-size:18px;-fx-font-weight:bold;-fx-font-family:sans-serif;");
        Label lJudul = new Label(judulMode);
        lJudul.setStyle("-fx-font-size:13px;-fx-text-fill:#555;-fx-font-family:sans-serif;");
        Label lDicetak = new Label("Dicetak: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy")));
        lDicetak.setStyle("-fx-font-size:11px;-fx-text-fill:#888;-fx-font-family:sans-serif;");
        Separator sep = new Separator();

        // Tabel print
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(4);
        String[] headers = {"No. Faktur", "Tanggal", "Customer", "Jml Item", "Total", "Kasir"};
        for (int i = 0; i < headers.length; i++) {
            Label h = new Label(headers[i]);
            h.setStyle("-fx-font-weight:bold;-fx-font-size:11px;-fx-padding:4 6;-fx-font-family:sans-serif;-fx-border-color:transparent transparent #aaa transparent;-fx-border-width:0 0 1 0;");
            grid.add(h, i, 0);
        }

        List<Penjualan> list = new java.util.ArrayList<>(filteredData);
        for (int r = 0; r < list.size(); r++) {
            Penjualan p = list.get(r);
            String bg = r % 2 == 0 ? "-fx-background-color:#f9f9f9;" : "";
            String[] vals = {
                p.getNoFaktur(),
                p.getTglTransaksi() != null ? p.getTglTransaksi().toString() : "-",
                p.getNamaCustomer() != null ? p.getNamaCustomer() : "-",
                String.valueOf(p.getJumlahBeli()),
                "Rp " + String.format("%,.0f", p.getTotalBayar()),
                p.getNamaUser() != null ? p.getNamaUser() : "-"
            };
            for (int c = 0; c < vals.length; c++) {
                Label cell = new Label(vals[c]);
                cell.setStyle("-fx-font-size:10px;-fx-padding:3 6;-fx-font-family:sans-serif;" + bg);
                grid.add(cell, c, r + 1);
            }
        }

        double total = list.stream().mapToDouble(Penjualan::getTotalBayar).sum();
        Separator sep2 = new Separator();
        Label lTotal = new Label("Total Pendapatan: Rp " + String.format("%,.0f", total) + "   |   " + list.size() + " Transaksi");
        lTotal.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#3a7a3a;-fx-font-family:sans-serif;");

        root.getChildren().addAll(lToko, lJudul, lDicetak, sep, grid, sep2, lTotal);
        return root;
    }

    // ── Helpers ───────────────────────────────────────────────────
    private TableColumn<Penjualan, String> centerCol(String title, String prop, double w) {
        TableColumn<Penjualan, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setPrefWidth(w);
        col.setCellFactory(c -> centerCell());
        return col;
    }

    private TableCell<Penjualan, String> centerCell() {
        return new TableCell<>() {
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : v);
                setAlignment(Pos.CENTER);
                setStyle("-fx-alignment:CENTER;-fx-font-family:sans-serif;-fx-text-fill:#3d3530;");
            }
        };
    }

    private Button mkBtn(String t, String bg, String bgh) {
        Button b = new Button(t);
        b.setStyle("-fx-background-color:" + bg + ";-fx-text-fill:#fffcf8;-fx-background-radius:8;" +
                   "-fx-cursor:hand;-fx-padding:8 18;-fx-font-size:12px;-fx-font-family:sans-serif;");
        b.setOnMouseEntered(e -> b.setStyle("-fx-background-color:" + bgh + ";-fx-text-fill:#fffcf8;-fx-background-radius:8;" +
                                            "-fx-cursor:hand;-fx-padding:8 18;-fx-font-size:12px;-fx-font-family:sans-serif;"));
        b.setOnMouseExited(e  -> b.setStyle("-fx-background-color:" + bg  + ";-fx-text-fill:#fffcf8;-fx-background-radius:8;" +
                                            "-fx-cursor:hand;-fx-padding:8 18;-fx-font-size:12px;-fx-font-family:sans-serif;"));
        return b;
    }

    private void showErr(SQLException e) {
        new Alert(Alert.AlertType.ERROR, "Gagal memuat data: " + e.getMessage(), ButtonType.OK).showAndWait();
    }

    public VBox getView() { return view; }
}