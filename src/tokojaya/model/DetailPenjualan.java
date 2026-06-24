package tokojaya.model;

/**
 * Model untuk tb_detail_penjualan
 * Merepresentasikan SATU item dalam sebuah transaksi
 */
public class DetailPenjualan {
    private int    idDetail;
    private int    idJual;
    private String idBarang;
    private String namaBarang;   // join dari tb_barang (untuk tampil di tabel)
    private String satuan;       // join dari tb_barang
    private double hargaSatuan;
    private int    jumlahBeli;
    private double subtotal;

    public DetailPenjualan() {}

    public DetailPenjualan(String idBarang, String namaBarang,
                           String satuan, double hargaSatuan, int jumlahBeli) {
        this.idBarang    = idBarang;
        this.namaBarang  = namaBarang;
        this.satuan      = satuan;
        this.hargaSatuan = hargaSatuan;
        this.jumlahBeli  = jumlahBeli;
        this.subtotal    = hargaSatuan * jumlahBeli;
    }

    public int    getIdDetail()             { return idDetail; }
    public void   setIdDetail(int v)        { this.idDetail = v; }

    public int    getIdJual()               { return idJual; }
    public void   setIdJual(int v)          { this.idJual = v; }

    public String getIdBarang()             { return idBarang; }
    public void   setIdBarang(String v)     { this.idBarang = v; }

    public String getNamaBarang()           { return namaBarang; }
    public void   setNamaBarang(String v)   { this.namaBarang = v; }

    public String getSatuan()               { return satuan; }
    public void   setSatuan(String v)       { this.satuan = v; }

    public double getHargaSatuan()          { return hargaSatuan; }
    public void   setHargaSatuan(double v)  { this.hargaSatuan = v; recalcSubtotal(); }

    public int    getJumlahBeli()           { return jumlahBeli; }
    public void   setJumlahBeli(int v)      { this.jumlahBeli = v; recalcSubtotal(); }

    public double getSubtotal()             { return subtotal; }
    public void   setSubtotal(double v)     { this.subtotal = v; }

    private void  recalcSubtotal()          { this.subtotal = this.hargaSatuan * this.jumlahBeli; }
}