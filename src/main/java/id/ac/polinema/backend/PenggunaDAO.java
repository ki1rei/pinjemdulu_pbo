package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Akses database untuk halaman Kelola Pengguna.
 *
 * View v_pengguna perlu menyediakan kolom:
 * nama_pengguna, nim, status_akun, role, no_whatsapp, dan id_organisasi.
 */
public class PenggunaDAO {

    public record DataPengguna(
            String nama,
            String nim,
            boolean aktif,
            String role,
            String noWhatsapp) {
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
}
