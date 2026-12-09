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
    private final String okiPemilik;

    public record KatalogBarang(
            int idInventaris,
            String namaBarang,
            String okiPemilik,
            String namaKategori,
            int jumlahTersedia,
            int totalUnit) {
        @Override
        public String toString() {
            int tersedia = Math.max(0, jumlahTersedia);
            return namaBarang + " (" + okiPemilik + " - Tersedia: " + tersedia + "/" + totalUnit + ")";
        }
    }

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
            String namaPemroses,
            String okiPemilik) {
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
        this.okiPemilik = okiPemilik;
    }

    public static List<String> ambilDaftarOki() throws SQLException {
        return ambilDaftarOkiKecuali(null);
    }

    public static List<String> ambilDaftarOkiKecuali(Integer idOrganisasiKecuali) throws SQLException {
        List<String> daftar = new ArrayList<>();
        daftar.add("Semua");
        String sql = idOrganisasiKecuali == null
                ? "SELECT singkatan FROM organisasi ORDER BY singkatan"
                : "SELECT singkatan FROM organisasi WHERE id_organisasi <> ? ORDER BY singkatan";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (idOrganisasiKecuali != null) {
                ps.setInt(1, idOrganisasiKecuali);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(rs.getString("singkatan"));
                }
            }
        }
        return daftar;
    }

    public static List<Peminjaman> ambilDaftarUntukPj(
            int idOrganisasiPemilik, String filterStatus, String kataCari) throws SQLException {
        return ambilDaftarUntukPj(null, idOrganisasiPemilik, "Semua", null, filterStatus, kataCari);
    }

    public static List<Peminjaman> ambilDaftarUntukPj(
            int idOrganisasiPemilik,
            String filterOki,
            Date filterTanggal,
            String filterStatus,
            String kataCari) throws SQLException {
        return ambilDaftarUntukPj(null, idOrganisasiPemilik, filterOki, filterTanggal, filterStatus, kataCari);
    }

    public static List<Peminjaman> ambilDaftarUntukPj(
            String pjNim,
            int idOrganisasiPemilik,
            String filterOki,
            Date filterTanggal,
            String filterStatus,
            String kataCari) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id_peminjaman, nim_peminjam, nama_peminjam, oki_peminjam, "
                + "nama_barang, jumlah_pinjam, tanggal_pengajuan, tgl_mulai, tgl_selesai, "
                + "tanggal_pengambilan, keperluan, status::text AS status, "
                + "alasan_penolakan, nama_pemroses, oki_pemilik "
                + "FROM v_peminjaman_detail "
                + "WHERE id_organisasi_pemilik = ? "
                + "AND status::text IN ('Diajukan', 'Disetujui', 'Dipinjam', 'Ditolak') "
                + "AND (nama_barang ILIKE ? OR nama_peminjam ILIKE ? "
                + "OR nim_peminjam ILIKE ? OR oki_peminjam ILIKE ?) ");

        boolean pakaiCekPj = pjNim != null && !pjNim.isBlank();
        boolean pakaiFilterOki = filterOki != null && !filterOki.equals("Semua");
        boolean pakaiFilterTanggal = filterTanggal != null;
        boolean pakaiFilterStatus = filterStatus != null && !filterStatus.equals("Semua");

        if (pakaiCekPj) {
            sql.append("AND EXISTS (SELECT 1 FROM pengguna pj WHERE pj.nim = ? "
                    + "AND pj.id_organisasi = v_peminjaman_detail.id_organisasi_pemilik "
                    + "AND pj.role = 'Penanggung Jawab' AND pj.status_akun = true) ");
        }
        if (pakaiFilterOki) {
            sql.append("AND oki_peminjam = ? ");
        }
        if (pakaiFilterTanggal) {
            sql.append("AND tgl_mulai <= ? AND tgl_selesai >= ? ");
        }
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
            if (pakaiCekPj) {
                ps.setString(idx++, pjNim);
            }
            if (pakaiFilterOki) {
                ps.setString(idx++, filterOki);
            }
            if (pakaiFilterTanggal) {
                ps.setDate(idx++, filterTanggal);
                ps.setDate(idx++, filterTanggal);
            }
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
                            rs.getString("nama_pemroses"),
                            rs.getString("oki_pemilik")));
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

    public static List<Peminjaman> ambilDaftarUntukPeminjam(
            String nimPeminjam, String filterStatus, String kataCari) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id_peminjaman, nim_peminjam, nama_peminjam, oki_peminjam, "
                + "nama_barang, jumlah_pinjam, tanggal_pengajuan, tgl_mulai, tgl_selesai, "
                + "tanggal_pengambilan, keperluan, status::text AS status, "
                + "alasan_penolakan, nama_pemroses, oki_pemilik "
                + "FROM v_peminjaman_detail "
                + "WHERE nim_peminjam = ? "
                + "AND status::text IN ('Diajukan', 'Disetujui', 'Dipinjam', 'Ditolak') "
                + "AND (nama_barang ILIKE ? OR oki_pemilik ILIKE ? OR keperluan ILIKE ?) ");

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
            ps.setString(idx++, nimPeminjam);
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
                            rs.getString("nama_pemroses"),
                            rs.getString("oki_pemilik")));
                }
            }
        }
        return daftar;
    }

    public static List<KatalogBarang> ambilKatalogUntukPeminjam(int idOrganisasiPengguna) throws SQLException {
        String sql = "SELECT id_inventaris, nama_barang, singkatan, nama_kategori, jumlah_tersedia, total_unit "
                + "FROM v_katalog_inventaris "
                + "WHERE id_organisasi <> ? "
                + "ORDER BY singkatan, nama_barang";

        List<KatalogBarang> daftar = new ArrayList<>();
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idOrganisasiPengguna);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new KatalogBarang(
                            rs.getInt("id_inventaris"),
                            rs.getString("nama_barang"),
                            rs.getString("singkatan"),
                            rs.getString("nama_kategori"),
                            rs.getInt("jumlah_tersedia"),
                            rs.getInt("total_unit")));
                }
            }
        }
        return daftar;
    }

    public static int ajukan(
            String nimPeminjam,
            int idInventaris,
            int jumlah,
            Date tglMulai,
            Date tglSelesai,
            String keperluan) throws SQLException {
        String sql = "SELECT sp_ajukan_peminjaman(?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nimPeminjam);
            ps.setInt(2, idInventaris);
            ps.setInt(3, jumlah);
            ps.setDate(4, tglMulai);
            ps.setDate(5, tglSelesai);
            ps.setString(6, keperluan);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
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
    public String getOkiPemilik() { return okiPemilik; }
}
