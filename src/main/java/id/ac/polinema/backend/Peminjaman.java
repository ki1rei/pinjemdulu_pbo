package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class Peminjaman {
    private final int idPeminjaman;
    private final String nimPeminjam;
    private final String namaPeminjam;
    private final String okiPeminjam;
    private final String namaBarang;
    private final int jumlahPinjam;
    private final Date tanggalPengajuan;
    private final Date tglMulai;
    private final Date tglSelesai;
    private final Date tanggalPengambilan;
    private final String keperluan;
    private final String status;
    private final String alasanPenolakan;
    private final String namaPemroses;

    private Peminjaman(
            int idPeminjaman,
            String nimPeminjam,
            String namaPeminjam,
            String okiPeminjam,
            String namaBarang,
            int jumlahPinjam,
            Date tanggalPengajuan,
            Date tglMulai,
            Date tglSelesai,
            Date tanggalPengambilan,
            String keperluan,
            String status,
            String alasanPenolakan,
            String namaPemroses) {
        this.idPeminjaman = idPeminjaman;
        this.nimPeminjam = nimPeminjam;
        this.namaPeminjam = namaPeminjam;
        this.okiPeminjam = okiPeminjam;
        this.namaBarang = namaBarang;
        this.jumlahPinjam = jumlahPinjam;
        this.tanggalPengajuan = tanggalPengajuan;
        this.tglMulai = tglMulai;
        this.tglSelesai = tglSelesai;
        this.tanggalPengambilan = tanggalPengambilan;
        this.keperluan = keperluan;
        this.status = status;
        this.alasanPenolakan = alasanPenolakan;
        this.namaPemroses = namaPemroses;
    }

    public static List<Peminjaman> ambilDaftarUntukPj(
            int idOrganisasiPemilik, String filterStatus, String kataCari) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id_peminjaman, nim_peminjam, nama_peminjam, oki_peminjam, "
                + "nama_barang, jumlah_pinjam, tanggal_pengajuan, tgl_mulai, tgl_selesai, "
                + "tanggal_pengambilan, keperluan, status::text AS status, "
                + "alasan_penolakan, nama_pemroses "
                + "FROM v_peminjaman_detail "
                + "WHERE id_organisasi_pemilik = ? "
                + "AND (nama_barang ILIKE ? OR nama_peminjam ILIKE ? "
                + "OR nim_peminjam ILIKE ? OR oki_peminjam ILIKE ?) ");

        boolean pakaiFilterStatus = filterStatus != null && !filterStatus.equals("Semua");
        if (pakaiFilterStatus) {
            sql.append("AND status::text = ? ");
        }
        sql.append("ORDER BY created_at DESC, id_peminjaman DESC");

        List<Peminjaman> daftar = new ArrayList<>();
        String polaCari = "%" + (kataCari == null ? "" : kataCari.trim()) + "%";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            ps.setInt(idx++, idOrganisasiPemilik);
            ps.setString(idx++, polaCari);
            ps.setString(idx++, polaCari);
            ps.setString(idx++, polaCari);
            ps.setString(idx++, polaCari);
            if (pakaiFilterStatus) {
                ps.setString(idx++, filterStatus);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new Peminjaman(
                            rs.getInt("id_peminjaman"),
                            rs.getString("nim_peminjam"),
                            rs.getString("nama_peminjam"),
                            rs.getString("oki_peminjam"),
                            rs.getString("nama_barang"),
                            rs.getInt("jumlah_pinjam"),
                            rs.getDate("tanggal_pengajuan"),
                            rs.getDate("tgl_mulai"),
                            rs.getDate("tgl_selesai"),
                            rs.getDate("tanggal_pengambilan"),
                            rs.getString("keperluan"),
                            rs.getString("status"),
                            rs.getString("alasan_penolakan"),
                            rs.getString("nama_pemroses")));
                }
            }
        }
        return daftar;
    }

    public static void setujui(int idPeminjaman, String pjNim) throws SQLException {
        String sql = "SELECT sp_proses_peminjaman(?, ?, 'Setujui', NULL)";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPeminjaman);
            ps.setString(2, pjNim);
            ps.execute();
        }
    }

    public static void tolak(int idPeminjaman, String pjNim, String alasan) throws SQLException {
        String sql = "SELECT sp_proses_peminjaman(?, ?, 'Tolak', ?)";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPeminjaman);
            ps.setString(2, pjNim);
            ps.setString(3, alasan);
            ps.execute();
        }
    }

    public static void catatPengambilan(
            int idPeminjaman, String pjNim, Date tanggalPengambilan, String fotoPath) throws SQLException {
        String sql = "SELECT sp_pengambilan_barang(?, ?, ?, ?)";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPeminjaman);
            ps.setString(2, pjNim);
            ps.setDate(3, tanggalPengambilan);
            ps.setString(4, fotoPath);
            ps.execute();
        }
    }

    public int getIdPeminjaman() { return idPeminjaman; }
    public String getNimPeminjam() { return nimPeminjam; }
    public String getNamaPeminjam() { return namaPeminjam; }
    public String getOkiPeminjam() { return okiPeminjam; }
    public String getNamaBarang() { return namaBarang; }
    public int getJumlahPinjam() { return jumlahPinjam; }
    public Date getTanggalPengajuan() { return tanggalPengajuan; }
    public Date getTglMulai() { return tglMulai; }
    public Date getTglSelesai() { return tglSelesai; }
    public Date getTanggalPengambilan() { return tanggalPengambilan; }
    public String getKeperluan() { return keperluan; }
    public String getStatus() { return status; }
    public String getAlasanPenolakan() { return alasanPenolakan; }
    public String getNamaPemroses() { return namaPemroses; }
}
