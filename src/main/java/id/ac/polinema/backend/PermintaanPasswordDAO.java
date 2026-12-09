package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PermintaanPasswordDAO {

    public static class DataPermintaan {
        private int idRequest;
        private String nama;
        private String nim;
        private String noWhatsapp;
        private Date tanggalPengajuan;
        private String status;

        public DataPermintaan(int idRequest, String nama, String nim, String noWhatsapp,
                              Date tanggalPengajuan, String status) {
            this.idRequest = idRequest;
            this.nama = nama;
            this.nim = nim;
            this.noWhatsapp = noWhatsapp;
            this.tanggalPengajuan = tanggalPengajuan;
            this.status = status;
        }

        public int getIdRequest() { return idRequest; }
        public void setIdRequest(int idRequest) { this.idRequest = idRequest; }

        public String getNama() { return nama; }
        public void setNama(String nama) { this.nama = nama; }

        public String getNim() { return nim; }
        public void setNim(String nim) { this.nim = nim; }

        public String getNoWhatsapp() { return noWhatsapp; }
        public void setNoWhatsapp(String noWhatsapp) { this.noWhatsapp = noWhatsapp; }

        public Date getTanggalPengajuan() { return tanggalPengajuan; }
        public void setTanggalPengajuan(Date tanggalPengajuan) { this.tanggalPengajuan = tanggalPengajuan; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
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
