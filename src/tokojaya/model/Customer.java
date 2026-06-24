package tokojaya.model;

public class Customer {
    private String idCustomer;
    private String namaCustomer;
    private String alamat;
    private String telepon;

    public Customer() {}

    public Customer(String idCustomer, String namaCustomer, String alamat, String telepon) {
        this.idCustomer   = idCustomer;
        this.namaCustomer = namaCustomer;
        this.alamat       = alamat;
        this.telepon      = telepon;
    }

    public String getIdCustomer()           { return idCustomer; }
    public void setIdCustomer(String v)     { this.idCustomer = v; }

    public String getNamaCustomer()         { return namaCustomer; }
    public void setNamaCustomer(String v)   { this.namaCustomer = v; }

    public String getAlamat()               { return alamat; }
    public void setAlamat(String v)         { this.alamat = v; }

    public String getTelepon()              { return telepon; }
    public void setTelepon(String v)        { this.telepon = v; }

    @Override
    public String toString() {
        return idCustomer + " - " + namaCustomer;
    }
}