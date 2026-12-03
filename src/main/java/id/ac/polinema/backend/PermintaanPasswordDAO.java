package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Backend untuk daftar permintaan ubah password.
 *
 * Integrasi ini menggunakan kontrak database yang dijelaskan pada
 * database/README_REQUEST_PASSWORD.md karena definisi tabel/fungsi reset
 * password tidak disertakan pada project yang diterima.
 */
public class PermintaanPasswordDAO {

    public record DataPermintaan(
            long idRequest,
            String nama,
            String nim,
            String noWhatsapp,
            Timestamp tanggalPengajuan,
            String status) {
    }

    public static List<DataPermintaan> cariSemua(
            int idOrganisasi, String nama, String status) throws SQLException {

        List<DataPermintaan> daftar = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT id_request, nama_pengguna, nim, no_whatsapp, "
                + "tanggal_pengajuan, status::text AS status "
                + "FROM v_request_lupa_password "
                + "WHERE id_organisasi = ? AND nama_pengguna ILIKE ? ");

        if (!"Semua Status".equals(status)) {
            sql.append("AND status::text = ? ");
        }
        sql.append("ORDER BY tanggal_pengajuan DESC, id_request DESC");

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
                            rs.getLong("id_request"),
                            rs.getString("nama_pengguna"),
                            rs.getString("nim"),
                            rs.getString("no_whatsapp"),
                            rs.getTimestamp("tanggal_pengajuan"),
                            rs.getString("status")));
                }
            }
        }

        return daftar;
    }

    /** Membuat token reset yang diterima oleh halaman reset-password web. */
    public static String buatTautanReset(String pjNim, long idRequest) throws SQLException {
        String sql = "SELECT sp_buat_tautan_ubah_password(?, ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pjNim);
            ps.setLong(2, idRequest);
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

    /** Mengubah status menjadi Dikonfirmasi setelah PJ mengirim pesan WhatsApp. */
    public static void konfirmasiPengiriman(String pjNim, long idRequest) throws SQLException {
        String sql = "SELECT sp_konfirmasi_pengiriman_lupa_password(?, ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pjNim);
            ps.setLong(2, idRequest);
            ps.execute();
        }
    }
}
