package id.ac.polinema.backend;

import java.sql.SQLException;

public class Pengguna {
    private final String nim;
    private final String nama;
    private final String role;
    private final int idOrganisasi;
    private final String organisasi;

    private Pengguna(String nim, String nama, String role, int idOrganisasi, String organisasi) {
        this.nim = nim;
        this.nama = nama;
        this.role = role;
        this.idOrganisasi = idOrganisasi;
        this.organisasi = organisasi;
    }

    // Pengecekan NIM, password, dan status akun dilakukan oleh fn_login di database.
    // Jika gagal, fn_login melempar error sehingga method ini melempar SQLException.
    public static Pengguna login(String nim, String password) throws SQLException {
        String sql = "SELECT * FROM fn_login(?, ?)";
        try (var c = DBHelper.getConnection();
             var ps = c.prepareStatement(sql)) {
            ps.setString(1, nim);
            ps.setString(2, password);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Data pengguna tidak ditemukan");
                }
                return new Pengguna(
                        rs.getString("nim"),
                        rs.getString("nama_pengguna"),
                        rs.getString("role"),
                        rs.getInt("id_organisasi"),
                        rs.getString("nama_organisasi"));
            }
        }
    }

    // Mengajukan reset password; PJ dari organisasi yang sama yang akan memprosesnya.
    public static void ajukanLupaPassword(String nim, String noWhatsapp) throws SQLException {
        String sql = "SELECT sp_ajukan_lupa_password(?, ?)";
        try (var c = DBHelper.getConnection();
             var ps = c.prepareStatement(sql)) {
            ps.setString(1, nim);
            ps.setString(2, noWhatsapp);
            ps.executeQuery();
        }
    }

    // Status pengajuan reset password terbaru milik sebuah NIM.
    public enum StatusReset { TIDAK_ADA, MENUNGGU, DISETUJUI }

    // Memeriksa pengajuan reset password TERAKHIR dari NIM ini.
    // Status 'Dikonfirmasi' di database berarti sudah disetujui Penanggung Jawab.
    public static StatusReset cekStatusReset(String nim) throws SQLException {
        String sql = "SELECT status::text FROM v_request_password_detail "
                   + "WHERE nim = ? ORDER BY id_request_password DESC LIMIT 1";
        try (var c = DBHelper.getConnection();
             var ps = c.prepareStatement(sql)) {
            ps.setString(1, nim);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return StatusReset.TIDAK_ADA;
                }
                return "Dikonfirmasi".equals(rs.getString(1))
                        ? StatusReset.DISETUJUI
                        : StatusReset.MENUNGGU;
            }
        }
    }

    // Nilai enum role_pengguna: 'Peminjam' dan 'Penanggung Jawab'
    public boolean isPenanggungJawab() {
        return "Penanggung Jawab".equals(role);
    }

    public String getNim() { return nim; }
    public String getNama() { return nama; }
    public String getRole() { return role; }
    public int getIdOrganisasi() { return idOrganisasi; }
    public String getOrganisasi() { return organisasi; }
}
