package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PenggunaDAO {

    public static class DataPengguna {
        private String nama;
        private String nim;
        private boolean aktif;
        private String role;
        private String noWhatsapp;

        public DataPengguna(String nama, String nim, boolean aktif, String role, String noWhatsapp) {
            this.nama = nama;
            this.nim = nim;
            this.aktif = aktif;
            this.role = role;
            this.noWhatsapp = noWhatsapp;
        }

        public String getNama() { return nama; }
        public void setNama(String nama) { this.nama = nama; }

        public String getNim() { return nim; }
        public void setNim(String nim) { this.nim = nim; }

        public boolean isAktif() { return aktif; }
        public void setAktif(boolean aktif) { this.aktif = aktif; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public String getNoWhatsapp() { return noWhatsapp; }
        public void setNoWhatsapp(String noWhatsapp) { this.noWhatsapp = noWhatsapp; }
    }

    public static List<DataPengguna> cariSemua(
            int idOrganisasi, String nama, String status, String role) throws SQLException {

        List<DataPengguna> daftar = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT nama_pengguna, nim, status_akun, "
                + "role::text AS role, no_whatsapp "
                + "FROM v_pengguna "
                + "WHERE id_organisasi = ? AND nama_pengguna ILIKE ? ");

        if (!"Semua".equals(status)) {
            sql.append("AND status_akun = ? ");
        }
        if (!"Semua".equals(role)) {
            sql.append("AND role::text = ? ");
        }
        sql.append("ORDER BY nama_pengguna, nim");

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int index = 1;
            ps.setInt(index++, idOrganisasi);
            ps.setString(index++, "%" + (nama == null ? "" : nama.trim()) + "%");

            if (!"Semua".equals(status)) {
                ps.setBoolean(index++, "Aktif".equals(status));
            }
            if (!"Semua".equals(role)) {
                ps.setString(index++, role);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new DataPengguna(
                            rs.getString("nama_pengguna"),
                            rs.getString("nim"),
                            rs.getBoolean("status_akun"),
                            rs.getString("role"),
                            rs.getString("no_whatsapp")));
                }
            }
        }

        return daftar;
    }

    public static void tambah(
            String pjNim, String nim, String nama, int idOrganisasi,
            String role, String noWhatsapp) throws SQLException {

        String sql = "SELECT sp_tambah_pengguna(?, ?, ?, ?, CAST(? AS role_pengguna), ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pjNim);
            ps.setString(2, nim);
            ps.setString(3, nama);
            ps.setInt(4, idOrganisasi);
            ps.setString(5, role);
            ps.setString(6, noWhatsapp);
            ps.execute();
        }
    }

    public static void ubah(
            String pjNim, String nimLama, String nimBaru, String nama,
            int idOrganisasi, String role, String noWhatsapp) throws SQLException {

        String sql = "SELECT sp_ubah_pengguna(?, ?, ?, ?, ?, CAST(? AS role_pengguna), ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pjNim);
            ps.setString(2, nimLama);
            ps.setString(3, nimBaru);
            ps.setString(4, nama);
            ps.setInt(5, idOrganisasi);
            ps.setString(6, role);
            ps.setString(7, noWhatsapp);
            ps.execute();
        }
    }

    public static void ubahStatus(String pjNim, String nim, boolean aktif) throws SQLException {
        String sql = "SELECT sp_set_status_akun(?, ?, ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pjNim);
            ps.setString(2, nim);
            ps.setBoolean(3, aktif);
            ps.execute();
        }
    }

    /** Membaca nomor WhatsApp dari kolom pengguna.no_whatsapp. */
    public static String ambilNoWhatsapp(String nim) throws SQLException {
        String sql = "SELECT no_whatsapp FROM public.pengguna WHERE nim = ?";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nim);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("no_whatsapp") : null;
            }
        }
    }

    /**
     * Memanggil fungsi database resmi. Password disimpan sebagai password_hash
     * bcrypt oleh sp_ubah_password, bukan pada kolom password.
     */
    public static void ubahPasswordProfil(
            String nim, String passwordSaatIni, String passwordBaru) throws SQLException {
        String sql = "SELECT public.sp_ubah_password(?, ?, ?)";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nim);
            ps.setString(2, passwordSaatIni);
            ps.setString(3, passwordBaru);
            ps.execute();
        }
    }

    /** Memperbarui nomor WhatsApp milik akun yang sedang login. */
    public static void ubahNoWhatsappProfil(String nim, String noWhatsapp) throws SQLException {
        String sql = "UPDATE public.pengguna SET no_whatsapp = ? WHERE nim = ?";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, noWhatsapp);
            ps.setString(2, nim);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Data pengguna tidak ditemukan atau tidak dapat diperbarui.");
            }
        }
    }
}
