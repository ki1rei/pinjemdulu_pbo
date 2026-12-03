package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Akses database untuk daftar permintaan ubah password.
 *
 * Mengikuti objek database pada BE/database/01_skema_final.sql:
 * - view v_request_password_detail
 * - function sp_proses_request_password(integer, varchar)
 * - function sp_konfirmasi_request_password(integer, varchar, text)
 */
public class PermintaanPasswordDAO {

    public record DataPermintaan(
            int idRequest,
            String nama,
            String nim,
            String noWhatsapp,
            Date tanggalPengajuan,
            String status) {
    }

    public static List<DataPermintaan> cariSemua(
            int idOrganisasi, String nama, String status) throws SQLException {

        List<DataPermintaan> daftar = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT id_request_password, nama_pengguna, nim, no_whatsapp, "
                + "tanggal_request, status::text AS status "
                + "FROM v_request_password_detail "
                + "WHERE id_organisasi_pemohon = ? AND nama_pengguna ILIKE ? ");

        if (!"Semua Status".equals(status)) {
            sql.append("AND status::text = ? ");
        }
        sql.append("ORDER BY tanggal_request DESC, id_request_password DESC");

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int index = 1;
            ps.setInt(index++, idOrganisasi);
            ps.setString(index++, "%" + (nama == null ? "" : nama.trim()) + "%");

            if (!"Semua Status".equals(status)) {
                ps.setString(index, status);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new DataPermintaan(
                            rs.getInt("id_request_password"),
                            rs.getString("nama_pengguna"),
                            rs.getString("nim"),
                            rs.getString("no_whatsapp"),
                            rs.getDate("tanggal_request"),
                            rs.getString("status")));
                }
            }
        }

        return daftar;
    }

    /**
     * Memproses request dan menghasilkan token reset yang dikenali oleh web.
     * Function database juga mengubah status request menjadi Dikonfirmasi.
     */
    public static String buatTautanReset(String pjNim, int idRequest) throws SQLException {
        String sql = "SELECT sp_proses_request_password(?, ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            // Urutan parameter sesuai function: (p_id_request, p_pj_nim).
            ps.setInt(1, idRequest);
            ps.setString(2, pjNim);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Database tidak mengembalikan token reset password.");
                }
                String token = rs.getString(1);
                if (token == null || token.isBlank()) {
                    throw new SQLException("Token reset password kosong.");
                }
                return token;
            }
        }
    }

    /**
     * Menyimpan pesan WhatsApp yang telah dikirim oleh PJ.
     * Function database: sp_konfirmasi_request_password(id, pj_nim, pesan).
     */
    public static void konfirmasiPengiriman(
            int idRequest, String pjNim, String pesan) throws SQLException {
        String sql = "SELECT sp_konfirmasi_request_password(?, ?, ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRequest);
            ps.setString(2, pjNim);
            ps.setString(3, pesan);
            ps.execute();
        }
    }
}
