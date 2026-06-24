package tokojaya.model;

import java.util.Date;
import java.util.List;

/**
 * Model untuk tb_penjualan — header/nota transaksi
 * Berisi list DetailPenjualan sebagai item-itemnya
 */
public class Penjualan {
    private int                  idJual;
    private String               noFaktur;
    private Date                 tglTransaksi;
    private String               idCustomer;
    private String               namaCustomer;    // join dari tb_customer
    private double               totalBayar;
    private int                  idUser;
    private String               namaUser;        // join dari tb_user
    private List<DetailPenjualan> listDetail;     // item-item dalam transaksi
    
    // Properti tambahan untuk keperluan binding data ke TableView Laporan
    private String               namaBarang;      // Untuk menampung gabungan nama produk (GROUP_CONCAT)
    private int                  jumlahBeli;      // Untuk menampung total kuantitas barang (SUM)

    public Penjualan() {}

    public int    getIdJual()                          { return idJual; }
    public void   setIdJual(int v)                     { this.idJual = v; }

    public String getNoFaktur()                        { return noFaktur; }
    public void   setNoFaktur(String v)                { this.noFaktur = v; }

    public Date   getTglTransaksi()                    { return tglTransaksi; }
    public void   setTglTransaksi(Date v)              { this.tglTransaksi = v; }

    public String getIdCustomer()                      { return idCustomer; }
    public void   setIdCustomer(String v)              { this.idCustomer = v; }

    public String getNamaCustomer()                    { return namaCustomer; }
    public void   setNamaCustomer(String v)            { this.namaCustomer = v; }

    public double getTotalBayar()                      { return totalBayar; }
    public void   setTotalBayar(double v)              { this.totalBayar = v; }

    public int    getIdUser()                          { return idUser; }
    public void   setIdUser(int v)                     { this.idUser = v; }

    public String getNamaUser()                        { return namaUser; }
    public void   setNamaUser(String v)                { this.namaUser = v; }

    public List<DetailPenjualan> getListDetail()       { return listDetail; }
    public void setListDetail(List<DetailPenjualan> v) { this.listDetail = v; }

    // ── Getter & Setter Tambahan (Wajib ada untuk TableView Laporan) ──
    public String getNamaBarang()                      { return namaBarang; }
    public void   setNamaBarang(String v)              { this.namaBarang = v; }

    public int    getJumlahBeli()                      { return jumlahBeli; }
    public void   setJumlahBeli(int v)                 { this.jumlahBeli = v; }
}