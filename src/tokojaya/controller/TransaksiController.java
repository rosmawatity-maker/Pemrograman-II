package tokojaya.controller;

import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.text.*;
import javafx.stage.Stage;
import javafx.scene.Scene;
import tokojaya.dao.BarangDAO;
import tokojaya.dao.CustomerDAO;
import tokojaya.dao.PenjualanDAO;
import tokojaya.model.*;
import tokojaya.util.UserSession;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class TransaksiController {

    private VBox view;

    private BarangDAO    barangDAO    = new BarangDAO();
    private CustomerDAO  customerDAO  = new CustomerDAO();
    private PenjualanDAO penjualanDAO = new PenjualanDAO();

    private List<Barang>   listBarang   = new ArrayList<>();
    private List<Customer> listCustomer = new ArrayList<>();

    private ObservableList<DetailPenjualan>      keranjang       = FXCollections.observableArrayList();

    // Komponen form
    private ComboBox<String> cbCustomer, cbBarang;
    private TextField        tfHarga, tfJumlah, tfUangBayar;
    private Label            lblStok, lblGrandTotal, lblKembalian;
    private DatePicker       dpTanggal;
    private TableView<DetailPenjualan> tblKeranjang;

    public TransaksiController() {
        loadMaster();
        buildView();
    }

    private void loadMaster() {
        try {
            listBarang   = barangDAO.getAllBarang();
            listCustomer = customerDAO.getAllCustomer();
        } catch (SQLException e) {
            System.err.println("Gagal load master: " + e.getMessage());
        }
    }

    private void buildView() {
        view = new VBox(18);
        view.setPadding(new Insets(28));
        view.setStyle("-fx-background-color: #faf7f2;");

        Label title = new Label("🛒  Form Transaksi Penjualan");
        title.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:Georgia;");
        Label sub = new Label("Tambahkan beberapa produk sekaligus dalam satu transaksi");
        sub.setStyle("-fx-font-size:11px;-fx-text-fill:#8a7d75;-fx-font-family:sans-serif;");
        Separator sep = new Separator();

        // Layout utama: form kiri penuh (panel kanan dihapus)
        VBox mainArea = buildKiri();
        VBox.setVgrow(mainArea, Priority.ALWAYS);

        view.getChildren().addAll(title, sub, sep, mainArea);
    }

    // ── Panel Utama ───────────────────────────────────────────────
    private VBox buildKiri() {
        VBox panel = new VBox(8);
        VBox.setVgrow(panel, Priority.ALWAYS);

        VBox formHeader = buildFormHeader();
        formHeader.setMaxHeight(VBox.USE_PREF_SIZE);

        VBox formItem = buildFormItem();
        formItem.setMaxHeight(VBox.USE_PREF_SIZE);

        VBox keranjang = buildKeranjangPanel();
        VBox.setVgrow(keranjang, Priority.ALWAYS);

        HBox pembayaran = buildPembayaranPanel();
        HBox footer = buildFooter();

        panel.getChildren().addAll(
            formHeader,
            formItem,
            keranjang,
            pembayaran,
            footer
        );
        return panel;
    }

    // ─ Info Transaksi (customer + tanggal) ───────────────────────
    private VBox buildFormHeader() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(10, 14, 10, 14));
        box.setStyle("-fx-background-color:#fffcf8;-fx-background-radius:12;-fx-border-color:#e2d9cc;-fx-border-radius:12;");

        Label lhdr = new Label("📝 Info Transaksi");
        lhdr.setStyle("-fx-font-size:12px;-fx-font-weight:bold;-fx-text-fill:#8aab8e;-fx-font-family:sans-serif;");

        dpTanggal = new DatePicker(LocalDate.now());
        dpTanggal.setMaxWidth(Double.MAX_VALUE);

        cbCustomer = new ComboBox<>();
        cbCustomer.setPromptText("── Pilih Customer ──");
        cbCustomer.setMaxWidth(Double.MAX_VALUE);
        styleCombo(cbCustomer);
        for (Customer c : listCustomer) cbCustomer.getItems().add(c.toString());

        HBox r1 = new HBox(12);
        VBox cTgl  = fbox("📅 Tanggal *", dpTanggal);
        VBox cCust = fbox("👤 Customer *", cbCustomer);
        HBox.setHgrow(cTgl, Priority.ALWAYS); HBox.setHgrow(cCust, Priority.ALWAYS);
        r1.getChildren().addAll(cTgl, cCust);

        box.getChildren().addAll(lhdr, r1);
        return box;
    }

    // ─ Tambah Item ───────────────────────────────────────────────
    private VBox buildFormItem() {
        VBox box = new VBox(6);
        box.setPadding(new Insets(10, 14, 10, 14));
        box.setStyle("-fx-background-color:#fffcf8;-fx-background-radius:12;-fx-border-color:#e2d9cc;-fx-border-radius:12;");

        Label litem = new Label("➕ Tambah Item");
        litem.setStyle("-fx-font-size:12px;-fx-font-weight:bold;-fx-text-fill:#b8956a;-fx-font-family:sans-serif;");

        cbBarang = new ComboBox<>();
        cbBarang.setPromptText("── Pilih Barang ──");
        cbBarang.setMaxWidth(Double.MAX_VALUE);
        styleCombo(cbBarang);
        for (Barang b : listBarang) cbBarang.getItems().add(b.toString());

        tfHarga  = mkTf("Otomatis terisi"); tfHarga.setEditable(false);
        tfHarga.setStyle(tfHarga.getStyle() + "-fx-background-color:#f3ede3;");
        tfJumlah = mkTf("Jumlah...");

        lblStok = new Label("Stok: -");
        lblStok.setStyle("-fx-text-fill:#8aab8e;-fx-font-size:10px;-fx-font-family:sans-serif;-fx-font-style:italic;");

        cbBarang.setOnAction(e -> {
            int idx = cbBarang.getSelectionModel().getSelectedIndex();
            if (idx >= 0) {
                Barang b = listBarang.get(idx);
                tfHarga.setText(String.format("%,.0f", b.getHargaJual()));
                lblStok.setText("Stok tersedia: " + b.getStok() + " " + b.getSatuan());
                lblStok.setStyle(b.getStok() < 5
                    ? "-fx-text-fill:#c0392b;-fx-font-size:10px;-fx-font-weight:bold;-fx-font-family:sans-serif;"
                    : "-fx-text-fill:#8aab8e;-fx-font-size:10px;-fx-font-family:sans-serif;");
            }
        });

        VBox cBrg = new VBox(3);
        Label lBrg = new Label("📦 Pilih Barang *");
        lBrg.setStyle("-fx-text-fill:#8a7d75;-fx-font-size:10px;-fx-font-weight:bold;-fx-font-family:sans-serif;");
        cBrg.getChildren().addAll(lBrg, cbBarang, lblStok);

        HBox r2 = new HBox(10);
        VBox cHrg = fbox("💰 Harga Satuan", tfHarga);
        VBox cQty = fbox("🔢 Jumlah *", tfJumlah);
        HBox.setHgrow(cBrg, Priority.ALWAYS);
        HBox.setHgrow(cHrg, Priority.ALWAYS);
        HBox.setHgrow(cQty, Priority.ALWAYS);
        r2.getChildren().addAll(cBrg, cHrg, cQty);

        Button btnTambah = new Button("🛒  Tambah ke Keranjang");
        btnTambah.setMaxWidth(Double.MAX_VALUE);
        btnTambah.setPadding(new Insets(7));
        btnTambah.setStyle("-fx-background-color:#b8956a;-fx-text-fill:#fffcf8;-fx-font-size:12px;-fx-font-weight:bold;-fx-background-radius:8;-fx-cursor:hand;-fx-font-family:sans-serif;");
        btnTambah.setOnMouseEntered(e -> btnTambah.setStyle("-fx-background-color:#a07d52;-fx-text-fill:#fffcf8;-fx-font-size:12px;-fx-font-weight:bold;-fx-background-radius:8;-fx-cursor:hand;-fx-font-family:sans-serif;"));
        btnTambah.setOnMouseExited(e  -> btnTambah.setStyle("-fx-background-color:#b8956a;-fx-text-fill:#fffcf8;-fx-font-size:12px;-fx-font-weight:bold;-fx-background-radius:8;-fx-cursor:hand;-fx-font-family:sans-serif;"));
        btnTambah.setOnAction(e -> tambahKeKeranjang());

        box.getChildren().addAll(litem, r2, btnTambah);
        return box;
    }

    // ─ Tabel Keranjang ────────────────────────────────────────────
    private VBox buildKeranjangPanel() {
        VBox panel = new VBox(8);
        VBox.setVgrow(panel, Priority.ALWAYS);

        Label lbl = new Label("🧺 Keranjang Belanja");
        lbl.setStyle("-fx-font-size:13px;-fx-font-weight:bold;-fx-text-fill:#3d3530;-fx-font-family:sans-serif;");

        tblKeranjang = new TableView<>(keranjang);
        tblKeranjang.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblKeranjang.setFixedCellSize(38);
        tblKeranjang.setPlaceholder(new Label("Belum ada item. Pilih barang di atas →"));
        VBox.setVgrow(tblKeranjang, Priority.ALWAYS);

        TableColumn<DetailPenjualan, String>  cNama = col("Nama Barang", "namaBarang",  200);
        TableColumn<DetailPenjualan, String>  cSat  = col("Satuan",      "satuan",       70);

        TableColumn<DetailPenjualan, Double>  cHrg  = new TableColumn<>("Harga Satuan");
        cHrg.setCellValueFactory(new PropertyValueFactory<>("hargaSatuan"));
        cHrg.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : "Rp " + String.format("%,.0f", v));
                setStyle("-fx-text-fill:#5c4f47;-fx-alignment:CENTER-RIGHT;-fx-font-family:sans-serif;");
            }
        });
        cHrg.setPrefWidth(110);

        TableColumn<DetailPenjualan, Integer> cQty = col("Qty", "jumlahBeli", 55);

        TableColumn<DetailPenjualan, Double>  cSub  = new TableColumn<>("Subtotal");
        cSub.setCellValueFactory(new PropertyValueFactory<>("subtotal"));
        cSub.setCellFactory(c -> new TableCell<>() {
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? "" : "Rp " + String.format("%,.0f", v));
                setStyle("-fx-text-fill:#6d9471;-fx-font-weight:bold;-fx-alignment:CENTER-RIGHT;-fx-font-family:sans-serif;");
            }
        });
        cSub.setPrefWidth(120);

        TableColumn<DetailPenjualan, Void> cHapus = new TableColumn<>("Aksi");
        cHapus.setPrefWidth(60);
        cHapus.setCellFactory(c -> new TableCell<>() {
            final Button btn = new Button("✖");
            {
                btn.setStyle("-fx-background-color:transparent;-fx-text-fill:#c0392b;-fx-cursor:hand;-fx-font-size:14px;");
                btn.setOnAction(e -> {
                    keranjang.remove(getTableView().getItems().get(getIndex()));
                    updateGrandTotal();
                    hitungKembalian();
                });
            }
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : btn);
            }
        });

        tblKeranjang.setFixedCellSize(38);
        tblKeranjang.getColumns().addAll(cNama, cSat, cHrg, cQty, cSub, cHapus);
        VBox.setVgrow(tblKeranjang, Priority.ALWAYS);
        panel.getChildren().addAll(lbl, tblKeranjang);
        VBox.setVgrow(panel, Priority.ALWAYS);
        return panel;
    }

    // ─ Panel Pembayaran (uang bayar + kembalian) ──────────────────
    private HBox buildPembayaranPanel() {
        HBox box = new HBox(16);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(14, 18, 14, 18));
        box.setStyle("-fx-background-color:#fffcf8;-fx-background-radius:12;-fx-border-color:#e2d9cc;-fx-border-radius:12;");

        lblGrandTotal = new Label("Grand Total: Rp 0");
        lblGrandTotal.setStyle("-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:#6d9471;-fx-font-family:sans-serif;");

        tfUangBayar = mkTf("Masukkan nominal...");
        tfUangBayar.setPrefWidth(180);
        // Hitung kembalian setiap kali user mengetik
        tfUangBayar.textProperty().addListener((obs, old, val) -> hitungKembalian());

        lblKembalian = new Label("Kembalian: Rp 0");
        lblKembalian.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:#b8956a;-fx-font-family:sans-serif;");

        VBox bayarBox = fbox("💵 Uang Dibayar (Rp)", tfUangBayar);
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);

        box.getChildren().addAll(lblGrandTotal, sp, bayarBox, lblKembalian);
        return box;
    }

    // ─ Footer (bersihkan + simpan) ────────────────────────────────
    private HBox buildFooter() {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_RIGHT);

        Button btnBersih = new Button("🔄 Bersihkan");
        btnBersih.setStyle("-fx-background-color:#f3ede3;-fx-text-fill:#8a7d75;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-padding:9 16;-fx-cursor:hand;-fx-font-size:11px;-fx-font-family:sans-serif;");
        btnBersih.setOnAction(e -> bersihkan());

        Button btnSimpan = new Button("💾  SIMPAN TRANSAKSI");
        btnSimpan.setPadding(new Insets(10, 22, 10, 22));
        btnSimpan.setStyle("-fx-background-color:linear-gradient(to right,#8aab8e,#6d9471);-fx-text-fill:#fffcf8;-fx-font-size:13px;-fx-font-weight:bold;-fx-background-radius:10;-fx-cursor:hand;-fx-font-family:sans-serif;");
        btnSimpan.setOnMouseEntered(e -> btnSimpan.setStyle("-fx-background-color:linear-gradient(to right,#6d9471,#5a7d5e);-fx-text-fill:#fffcf8;-fx-font-size:13px;-fx-font-weight:bold;-fx-background-radius:10;-fx-cursor:hand;-fx-font-family:sans-serif;"));
        btnSimpan.setOnMouseExited(e  -> btnSimpan.setStyle("-fx-background-color:linear-gradient(to right,#8aab8e,#6d9471);-fx-text-fill:#fffcf8;-fx-font-size:13px;-fx-font-weight:bold;-fx-background-radius:10;-fx-cursor:hand;-fx-font-family:sans-serif;"));
        btnSimpan.setOnAction(e -> simpanTransaksi());

        row.getChildren().addAll(btnBersih, btnSimpan);
        return row;
    }

    // ── Logic ─────────────────────────────────────────────────────

    private void tambahKeKeranjang() {
        int idxBrg = cbBarang.getSelectionModel().getSelectedIndex();
        if (idxBrg < 0) { alert(Alert.AlertType.WARNING, "Pilih barang terlebih dahulu!"); return; }

        int jumlah;
        try {
            jumlah = Integer.parseInt(tfJumlah.getText().trim());
            if (jumlah <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            alert(Alert.AlertType.WARNING, "Jumlah harus berupa angka positif!");
            return;
        }

        Barang b = listBarang.get(idxBrg);

        for (DetailPenjualan item : keranjang) {
            if (item.getIdBarang().equals(b.getIdBarang())) {
                int totalBaru = item.getJumlahBeli() + jumlah;
                if (totalBaru > b.getStok()) {
                    alert(Alert.AlertType.WARNING,
                        "Total jumlah " + b.getNamaBarang() + " di keranjang (" + totalBaru +
                        ") melebihi stok (" + b.getStok() + ")!");
                    return;
                }
                item.setJumlahBeli(totalBaru);
                tblKeranjang.refresh();
                updateGrandTotal();
                hitungKembalian();
                resetItemForm();
                return;
            }
        }

        if (jumlah > b.getStok()) {
            alert(Alert.AlertType.WARNING,
                "⚠ Stok " + b.getNamaBarang() + " hanya " + b.getStok() +
                " " + b.getSatuan() + ".\nKamu meminta: " + jumlah);
            return;
        }

        keranjang.add(new DetailPenjualan(
            b.getIdBarang(), b.getNamaBarang(),
            b.getSatuan(), b.getHargaJual(), jumlah
        ));
        updateGrandTotal();
        hitungKembalian();
        resetItemForm();
    }

    private void simpanTransaksi() {
        if (cbCustomer.getSelectionModel().isEmpty()) {
            alert(Alert.AlertType.WARNING, "Pilih customer terlebih dahulu!"); return;
        }
        if (keranjang.isEmpty()) {
            alert(Alert.AlertType.WARNING, "Keranjang masih kosong!\nTambahkan barang terlebih dahulu."); return;
        }

        // Validasi uang bayar
        double uangBayar = 0;
        try {
            String raw = tfUangBayar.getText().trim().replace(",", "").replace(".", "");
            uangBayar = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            alert(Alert.AlertType.WARNING, "Masukkan nominal uang yang dibayar!"); return;
        }

        double grand = keranjang.stream().mapToDouble(DetailPenjualan::getSubtotal).sum();
        if (uangBayar < grand) {
            alert(Alert.AlertType.WARNING,
                "Uang yang dibayar kurang!\n\nTotal  : Rp " + String.format("%,.0f", grand) +
                "\nDibayar: Rp " + String.format("%,.0f", uangBayar));
            return;
        }

        int idxCust = cbCustomer.getSelectionModel().getSelectedIndex();
        Customer cust = listCustomer.get(idxCust);

        // Konfirmasi
        StringBuilder sb = new StringBuilder();
        sb.append("Customer  : ").append(cust.getNamaCustomer()).append("\n");
        sb.append("Tanggal   : ").append(dpTanggal.getValue()).append("\n\n");
        sb.append("Item yang dibeli:\n");
        for (DetailPenjualan d : keranjang) {
            sb.append(String.format("  • %s × %d = Rp %,.0f\n",
                d.getNamaBarang(), d.getJumlahBeli(), d.getSubtotal()));
        }
        sb.append(String.format("\nGrand Total : Rp %,.0f", grand));
        sb.append(String.format("\nUang Bayar  : Rp %,.0f", uangBayar));
        sb.append(String.format("\nKembalian   : Rp %,.0f", uangBayar - grand));

        Alert conf = new Alert(Alert.AlertType.CONFIRMATION, sb.toString(), ButtonType.YES, ButtonType.NO);
        conf.setTitle("Konfirmasi Transaksi");
        conf.setHeaderText("📋 Detail " + keranjang.size() + " Item");
        if (conf.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        try {
            Penjualan p = new Penjualan();
            p.setTglTransaksi(java.sql.Date.valueOf(dpTanggal.getValue()));
            p.setIdCustomer(cust.getIdCustomer());
            p.setIdUser(UserSession.getIdUser());
            p.setListDetail(new ArrayList<>(keranjang));

            String noFaktur = penjualanDAO.simpanTransaksi(p);

            // Tampilkan resi langsung setelah berhasil
            tampilkanResi(noFaktur, cust.getNamaCustomer(), dpTanggal.getValue().toString(),
                new ArrayList<>(keranjang), grand, uangBayar, uangBayar - grand);

            loadMaster();
            refreshComboBarang();
            bersihkan();

        } catch (SQLException e) {
            if (e.getMessage().startsWith("STOK_KURANG:")) {
                String[] part = e.getMessage().split(":");
                alert(Alert.AlertType.WARNING,
                    "⚠ Stok tidak cukup!\n\nBarang: " + part[1] +
                    "\nStok tersisa: " + part[2] + " unit");
            } else {
                alert(Alert.AlertType.ERROR, "Gagal menyimpan: " + e.getMessage());
            }
        }
    }

    // ── Cetak Resi (jendela baru) ─────────────────────────────────
    private void tampilkanResi(String noFaktur, String namaCustomer, String tanggal,
                               List<DetailPenjualan> items, double total,
                               double uangBayar, double kembalian) {
        Stage resiStage = new Stage();
        resiStage.setTitle("🖨 Struk / Resi - " + noFaktur);
        resiStage.setResizable(false);

        VBox root = new VBox(6);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color:white;");
        root.setPrefWidth(320);

        // Header toko
        Label toko  = new Label("TOKO BERKAH JAYA");
        toko.setStyle("-fx-font-size:16px;-fx-font-weight:bold;-fx-font-family:monospace;");
        Label alamat = new Label("Sistem Manajemen Toko v2.0");
        alamat.setStyle("-fx-font-size:10px;-fx-font-family:monospace;-fx-text-fill:#888;");
        Label garis1 = new Label("================================");
        garis1.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");

        Label lFaktur = new Label("No. Faktur : " + noFaktur);
        Label lTgl    = new Label("Tanggal    : " + tanggal);
        Label lCust   = new Label("Customer   : " + namaCustomer);
        Label lKasir  = new Label("Kasir      : " + UserSession.getNamaLengkap());
        for (Label l : new Label[]{lFaktur, lTgl, lCust, lKasir})
            l.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");

        Label garis2 = new Label("--------------------------------");
        garis2.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");

        VBox itemBox = new VBox(3);
        for (DetailPenjualan d : items) {
            Label lItem = new Label(String.format("%-18s", d.getNamaBarang()));
            lItem.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");
            Label lQty  = new Label(String.format("  %d x Rp %,.0f", d.getJumlahBeli(), d.getHargaSatuan()));
            lQty.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");
            Label lSub  = new Label(String.format("  = Rp %,.0f", d.getSubtotal()));
            lSub.setStyle("-fx-font-family:monospace;-fx-font-size:11px;-fx-text-fill:#3a7a3a;");
            itemBox.getChildren().addAll(lItem, lQty, lSub);
        }

        Label garis3 = new Label("================================");
        garis3.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");

        Label lTotal    = new Label(String.format("TOTAL      : Rp %,.0f", total));
        Label lBayar    = new Label(String.format("DIBAYAR    : Rp %,.0f", uangBayar));
        Label lKembali  = new Label(String.format("KEMBALIAN  : Rp %,.0f", kembalian));
        lTotal.setStyle("-fx-font-family:monospace;-fx-font-size:12px;-fx-font-weight:bold;");
        lBayar.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");
        lKembali.setStyle("-fx-font-family:monospace;-fx-font-size:12px;-fx-font-weight:bold;-fx-text-fill:#b8956a;");

        Label garis4 = new Label("--------------------------------");
        garis4.setStyle("-fx-font-family:monospace;-fx-font-size:11px;");
        Label terima = new Label("   Terima kasih atas kunjungan   ");
        terima.setStyle("-fx-font-family:monospace;-fx-font-size:11px;-fx-text-fill:#888;");
        Label terima2 = new Label("          anda! 😊");
        terima2.setStyle("-fx-font-family:monospace;-fx-font-size:11px;-fx-text-fill:#888;");

        Button btnTutup = new Button("✖  Tutup");
        btnTutup.setMaxWidth(Double.MAX_VALUE);
        btnTutup.setStyle("-fx-background-color:#c0392b;-fx-text-fill:white;-fx-background-radius:8;-fx-cursor:hand;-fx-padding:8;-fx-font-family:sans-serif;");
        btnTutup.setOnAction(e -> resiStage.close());

        root.getChildren().addAll(
            toko, alamat, garis1,
            lFaktur, lTgl, lCust, lKasir,
            garis2, itemBox, garis3,
            lTotal, lBayar, lKembali,
            garis4, terima, terima2,
            new Label(""), btnTutup
        );

        Scene scene = new Scene(root);
        resiStage.setScene(scene);
        resiStage.show();
    }

    // ── Helper update total & kembalian ──────────────────────────
    private void updateGrandTotal() {
        double total = keranjang.stream().mapToDouble(DetailPenjualan::getSubtotal).sum();
        lblGrandTotal.setText("Grand Total: Rp " + String.format("%,.0f", total));
    }

    private void hitungKembalian() {
        double total = keranjang.stream().mapToDouble(DetailPenjualan::getSubtotal).sum();
        try {
            String raw = tfUangBayar.getText().trim().replace(",", "").replace(".", "");
            double bayar = Double.parseDouble(raw);
            double kembalian = bayar - total;
            if (kembalian < 0) {
                lblKembalian.setText("Kembalian: KURANG Rp " + String.format("%,.0f", Math.abs(kembalian)));
                lblKembalian.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:#c0392b;-fx-font-family:sans-serif;");
            } else {
                lblKembalian.setText("Kembalian: Rp " + String.format("%,.0f", kembalian));
                lblKembalian.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:#b8956a;-fx-font-family:sans-serif;");
            }
        } catch (NumberFormatException e) {
            lblKembalian.setText("Kembalian: Rp 0");
            lblKembalian.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:#b8956a;-fx-font-family:sans-serif;");
        }
    }

    private void refreshComboBarang() {
        cbBarang.getItems().clear();
        for (Barang b : listBarang) cbBarang.getItems().add(b.toString());
    }

    private void bersihkan() {
        cbCustomer.getSelectionModel().clearSelection();
        keranjang.clear();
        updateGrandTotal();
        tfUangBayar.clear();
        hitungKembalian();
        resetItemForm();
        dpTanggal.setValue(LocalDate.now());
    }

    private void resetItemForm() {
        cbBarang.getSelectionModel().clearSelection();
        tfHarga.clear(); tfJumlah.clear();
        lblStok.setText("Stok: -");
        lblStok.setStyle("-fx-text-fill:#8aab8e;-fx-font-size:10px;-fx-font-family:sans-serif;");
    }

    // ── Helpers ───────────────────────────────────────────────────
    private TextField mkTf(String p) {
        TextField tf = new TextField(); tf.setPromptText(p);
        tf.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-prompt-text-fill:#b8a89a;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:9 11;-fx-font-size:12px;-fx-font-family:sans-serif;");
        return tf;
    }

    private VBox fbox(String label, javafx.scene.Node n) {
        VBox b = new VBox(5);
        Label l = new Label(label);
        l.setStyle("-fx-text-fill:#8a7d75;-fx-font-size:10px;-fx-font-weight:bold;-fx-font-family:sans-serif;");
        b.getChildren().addAll(l, n);
        return b;
    }

    private void styleCombo(ComboBox<?> cb) {
        cb.setStyle("-fx-background-color:#fffcf8;-fx-text-fill:#3d3530;-fx-border-color:#cfc4b4;-fx-border-radius:8;-fx-background-radius:8;-fx-padding:4 6;-fx-font-size:12px;-fx-font-family:sans-serif;");
    }

    private <S, T> TableColumn<S, T> col(String t, String p, double w) {
        TableColumn<S, T> c = new TableColumn<>(t);
        c.setCellValueFactory(new PropertyValueFactory<>(p));
        c.setPrefWidth(w);
        return c;
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.setHeaderText(null); a.showAndWait();
    }

    public VBox getView() { return view; }
}