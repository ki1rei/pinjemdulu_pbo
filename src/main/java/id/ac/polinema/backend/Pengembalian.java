package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Model dan akses data untuk fitur Pengembalian (sisi Peminjam).
 * Menggunakan view v_pengembalian_detail, v_peminjaman_detail, serta
 * stored procedure sp_ajukan_pengembalian pada database PostgreSQL.
 */
public class Pengembalian {
    private final Integer idPengembalian;
    private final int idPeminjaman;
    private final String namaBarang;
    private final String okiPemilik;
    private final int jumlahPinjam;
    private final Date tglMulai;
    private final Date tglSelesai;
    private final Date tanggalDiajukan;
    private final Date tanggalDikembalikan;
    private final String status;
    private final boolean lewatTenggat;
    private final String kondisiKembali;
    private final String sanksi;
    private final String alasanPenolakan;
    private final String namaPemroses;

    public record PeminjamanAktif(
            int idPeminjaman,
            String namaBarang,
            String okiPemilik,
            int jumlahPinjam,
            Date tglSelesai) {
        @Override
        public String toString() {
            return namaBarang + " (" + okiPemilik + ", " + jumlahPinjam + " unit, selesai " + tglSelesai + ")";
        }
    }

    private Pengembalian(
            Integer idPengembalian,
            int idPeminjaman,
            String namaBarang,
            String okiPemilik,
            int jumlahPinjam,
            Date tglMulai,
            Date tglSelesai,
            Date tanggalDiajukan,
            Date tanggalDikembalikan,
            String status,
            boolean lewatTenggat,
            String kondisiKembali,
            String sanksi,
            String alasanPenolakan,
            String namaPemroses) {
        this.idPengembalian = idPengembalian;
        this.idPeminjaman = idPeminjaman;
        this.namaBarang = namaBarang;
        this.okiPemilik = okiPemilik;
        this.jumlahPinjam = jumlahPinjam;
        this.tglMulai = tglMulai;
        this.tglSelesai = tglSelesai;
        this.tanggalDiajukan = tanggalDiajukan;
        this.tanggalDikembalikan = tanggalDikembalikan;
        this.status = status;
        this.lewatTenggat = lewatTenggat;
        this.kondisiKembali = kondisiKembali;
        this.sanksi = sanksi;
        this.alasanPenolakan = alasanPenolakan;
        this.namaPemroses = namaPemroses;
    }

    public static List<Pengembalian> ambilDaftarUntukPeminjam(
            String nimPeminjam, String filterStatus, String kataCari) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id_pengembalian, id_peminjaman, nama_barang, oki_pemilik, "
                + "jumlah_pinjam, tgl_mulai, tgl_selesai, tanggal_diajukan, "
                + "tanggal_dikembalikan, status, lewat_tenggat, "
                + "kondisi_kembali::text AS kondisi_kembali, sanksi, "
                + "alasan_penolakan, nama_pemroses "
                + "FROM v_pengembalian_detail "
                + "WHERE nim_peminjam = ? "
                + "AND (nama_barang ILIKE ? OR oki_pemilik ILIKE ? OR keperluan ILIKE ?) ");

        boolean pakaiFilterStatus = filterStatus != null && !filterStatus.equals("Semua");
        if (pakaiFilterStatus) {
            sql.append("AND status = ? ");
        }
        sql.append("ORDER BY COALESCE(tanggal_diajukan, tgl_selesai) DESC, id_peminjaman DESC");

        List<Pengembalian> daftar = new ArrayList<>();
        String polaCari = "%" + (kataCari == null ? "" : kataCari.trim()) + "%";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            ps.setString(idx++, nimPeminjam);
            ps.setString(idx++, polaCari);
            ps.setString(idx++, polaCari);
            ps.setString(idx++, polaCari);
            if (pakaiFilterStatus) {
                ps.setString(idx++, filterStatus);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Integer idKembali = rs.getObject("id_pengembalian") != null
                            ? rs.getInt("id_pengembalian") : null;
                    daftar.add(new Pengembalian(
                            idKembali,
                            rs.getInt("id_peminjaman"),
                            rs.getString("nama_barang"),
                            rs.getString("oki_pemilik"),
                            rs.getInt("jumlah_pinjam"),
                            rs.getDate("tgl_mulai"),
                            rs.getDate("tgl_selesai"),
                            rs.getDate("tanggal_diajukan"),
                            rs.getDate("tanggal_dikembalikan"),
                            rs.getString("status"),
                            rs.getBoolean("lewat_tenggat"),
                            rs.getString("kondisi_kembali"),
                            rs.getString("sanksi"),
                            rs.getString("alasan_penolakan"),
                            rs.getString("nama_pemroses")));
                }
            }
        }
        return daftar;
    }

    public static List<PeminjamanAktif> ambilPeminjamanBisaDikembalikan(String nimPeminjam) throws SQLException {
        String sql = "SELECT id_peminjaman, nama_barang, oki_pemilik, jumlah_pinjam, tgl_selesai "
                + "FROM v_peminjaman_detail "
                + "WHERE nim_peminjam = ? AND status::text = 'Dipinjam' "
                + "ORDER BY tgl_selesai ASC, id_peminjaman DESC";

        List<PeminjamanAktif> daftar = new ArrayList<>();
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nimPeminjam);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new PeminjamanAktif(
                            rs.getInt("id_peminjaman"),
                            rs.getString("nama_barang"),
                            rs.getString("oki_pemilik"),
                            rs.getInt("jumlah_pinjam"),
                            rs.getDate("tgl_selesai")));
                }
            }
        }
        return daftar;
    }

    public static int ajukanPengembalian(int idPeminjaman, String nimPeminjam) throws SQLException {
        String sql = "SELECT sp_ajukan_pengembalian(?, ?)";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPeminjaman);
            ps.setString(2, nimPeminjam);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    public Integer getIdPengembalian() { return idPengembalian; }
    public int getIdPeminjaman() { return idPeminjaman; }
    public String getNamaBarang() { return namaBarang; }
    public String getOkiPemilik() { return okiPemilik; }
    public int getJumlahPinjam() { return jumlahPinjam; }
    public Date getTglMulai() { return tglMulai; }
    public Date getTglSelesai() { return tglSelesai; }
    public Date getTanggalDiajukan() { return tanggalDiajukan; }
    public Date getTanggalDikembalikan() { return tanggalDikembalikan; }
    public String getStatus() { return status; }
    public boolean isLewatTenggat() { return lewatTenggat; }
    public String getKondisiKembali() { return kondisiKembali; }
    public String getSanksi() { return sanksi; }
    public String getAlasanPenolakan() { return alasanPenolakan; }
    public String getNamaPemroses() { return namaPemroses; }
}
