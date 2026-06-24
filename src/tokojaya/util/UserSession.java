package tokojaya.util;

/**
 * Menyimpan data user yang sedang login (Session).
 * Kelas ini static sehingga bisa diakses dari mana saja
 * tanpa perlu passing object terus-menerus.
 *
 * PERBEDAAN ROLE:
 * ┌──────────────────────────────┬───────┬──────────┐
 * │ Fitur                        │ Admin │ Petugas  │
 * ├──────────────────────────────┼───────┼──────────┤
 * │ Beranda / Dashboard          │  ✅   │   ✅     │
 * │ Transaksi Penjualan          │  ✅   │   ✅     │
 * │ Laporan (lihat saja)         │  ✅   │   ✅     │
 * ├──────────────────────────────┼───────┼──────────┤
 * │ Manajemen Data Barang (CRUD) │  ✅   │   ❌     │
 * │ Manajemen Data Customer      │  ✅   │   ❌     │
 * │ Manajemen User               │  ✅   │   ❌     │
 * └──────────────────────────────┴───────┴──────────┘
 *
 * Logika: Petugas adalah kasir — tugasnya hanya melayani
 * transaksi dan melihat laporan. CRUD data master hanya
 * boleh dilakukan Admin agar data tidak sembarangan diubah.
 */
public class UserSession {
    private static int    idUser;
    private static String namaLengkap;
    private static String level;        // "Admin" atau "Petugas"

    /** Dipanggil saat login berhasil */
    public static void login(int id, String nama, String lvl) {
        idUser      = id;
        namaLengkap = nama;
        level       = lvl;
    }

    /** Dipanggil saat logout */
    public static void logout() {
        idUser      = 0;
        namaLengkap = null;
        level       = null;
    }

    public static int    getIdUser()      { return idUser; }
    public static String getNamaLengkap() { return namaLengkap; }
    public static String getLevel()       { return level; }

    /** Cek apakah user yang login adalah Admin */
    public static boolean isAdmin() {
        return "Admin".equalsIgnoreCase(level);
    }

    /** Cek apakah user yang login adalah Petugas */
    public static boolean isPetugas() {
        return "Petugas".equalsIgnoreCase(level);
    }

    /**
     * Apakah boleh akses Data Barang?
     * Hanya Admin.
     */
    public static boolean canManageBarang() {
        return isAdmin();
    }

    /**
     * Apakah boleh akses Data Customer?
     * Hanya Admin.
     */
    public static boolean canManageCustomer() {
        return isAdmin();
    }

    /**
     * Apakah boleh akses Manajemen User?
     * Hanya Admin.
     */
    public static boolean canManageUser() {
        return isAdmin();
    }

    /**
     * Apakah boleh melakukan Transaksi?
     * Admin dan Petugas sama-sama boleh.
     */
    public static boolean canTransaksi() {
        return true;
    }

    /**
     * Apakah boleh melihat Laporan?
     * Admin dan Petugas sama-sama boleh.
     */
    public static boolean canViewLaporan() {
        return true;
    }
}