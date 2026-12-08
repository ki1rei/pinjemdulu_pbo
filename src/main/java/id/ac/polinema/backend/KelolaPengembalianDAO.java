package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class KelolaPengembalianDAO {

    public enum Status {
        DIPINJAM("Dipinjam"),
        MENUNGGU("Menunggu"),
        DIKEMBALIKAN("Dikembalikan"),
        TERLAMBAT("Terlambat"),
        DITOLAK("Ditolak");

        public final String label;

        Status(String label) {
            this.label = label;
        }
    }

    public record Data(Integer idPengembalian, int idPeminjaman, String nimPeminjam, String namaPeminjam,
                       String namaBarang, LocalDate tanggalMulai, LocalDate tanggalSelesai,
                       LocalDate tanggalDiajukan, LocalDate tanggalDikembalikan, int jumlahUnit,
                       Status status, String kondisiKembali, String sanksi,
                       String alasanPenolakan, String namaPemroses) {
    }

    private static final String SQL_DASAR =
            "SELECT id_pengembalian, id_peminjaman, nim_peminjam, nama_peminjam, nama_barang, "
          + "       tgl_mulai, tgl_selesai, tanggal_diajukan, tanggal_dikembalikan, jumlah_pinjam, "
          + "       status, kondisi_kembali::text AS kondisi_kembali, sanksi, alasan_penolakan, nama_pemroses "
          + "FROM v_pengembalian_detail ";

    private static final String URUTAN =
            "ORDER BY COALESCE(tanggal_diajukan, tgl_selesai) DESC, id_peminjaman DESC";

    /**
     * Barang yang sedang dipinjam (status peminjaman 'Dipinjam'). Dipakai agar barang yang
     * sudah diambil peminjam otomatis muncul di halaman pengembalian walau belum diajukan.
     */
    private static final String SQL_SEDANG_DIPINJAM =
            "SELECT id_peminjaman, nim_peminjam, nama_peminjam, nama_barang, "
          + "       tgl_mulai, tgl_selesai, jumlah_pinjam "
          + "FROM v_peminjaman_detail "
          + "WHERE status::text = 'Dipinjam' ";

    /** Semua pengembalian barang milik organisasi PJ (untuk Kelola Pengembalian). */
    public static List<Data> cariSemua(int idOrganisasi, Status filter) throws SQLException {
        return gabung(
                SQL_DASAR + "WHERE id_organisasi_pemilik = ? " + URUTAN,
                SQL_SEDANG_DIPINJAM + "AND id_organisasi_pemilik = ?",
                ps -> ps.setInt(1, idOrganisasi), filter);
    }

    /** Pengembalian milik satu peminjam (untuk halaman Pengembalian). */
    public static List<Data> cariUntukPeminjam(String nimPeminjam, Status filter) throws SQLException {
        return gabung(
                SQL_DASAR + "WHERE nim_peminjam = ? " + URUTAN,
                SQL_SEDANG_DIPINJAM + "AND nim_peminjam = ?",
                ps -> ps.setString(1, nimPeminjam), filter);
    }

    /**
     * Menggabungkan data pengembalian dengan peminjaman yang masih berstatus Dipinjam
     * dan belum punya data pengembalian sama sekali (belum diajukan peminjam).
     */
    private static List<Data> gabung(String sqlPengembalian, String sqlDipinjam,
                                     Pengisi pengisi, Status filter) throws SQLException {
        List<Data> semua = ambil(sqlPengembalian, pengisi, null);

        Set<Integer> sudahAda = new HashSet<>();
        for (Data d : semua) {
            sudahAda.add(d.idPeminjaman());
        }
        semua.addAll(ambilBelumDiajukan(sqlDipinjam, pengisi, sudahAda));

        List<Data> hasil = new ArrayList<>();
        for (Data d : semua) {
            if (filter == null || d.status() == filter) {
                hasil.add(d);
            }
        }
        hasil.sort(Comparator
                .comparing((Data d) -> d.tanggalDiajukan() != null ? d.tanggalDiajukan() : d.tanggalSelesai(),
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Data::idPeminjaman, Comparator.reverseOrder()));
        return hasil;
    }

    private static List<Data> ambilBelumDiajukan(String sql, Pengisi pengisi,
                                                 Set<Integer> sudahAda) throws SQLException {
        List<Data> hasil = new ArrayList<>();
        LocalDate hariIni = LocalDate.now();
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            pengisi.isi(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idPeminjaman = rs.getInt("id_peminjaman");
                    if (sudahAda.contains(idPeminjaman)) {
                        continue;
                    }
                    LocalDate selesai = tanggal(rs.getDate("tgl_selesai"));
                    Status st = selesai != null && selesai.isBefore(hariIni)
                            ? Status.TERLAMBAT : Status.DIPINJAM;
                    hasil.add(new Data(
                            null,
                            idPeminjaman,
                            rs.getString("nim_peminjam"),
                            rs.getString("nama_peminjam"),
                            rs.getString("nama_barang"),
                            tanggal(rs.getDate("tgl_mulai")),
                            selesai,
                            null,
                            null,
                            rs.getInt("jumlah_pinjam"),
                            st,
                            null,
                            null,
                            null,
                            null));
                }
            }
        }
        return hasil;
    }

    private interface Pengisi {
        void isi(PreparedStatement ps) throws SQLException;
    }

    private static List<Data> ambil(String sql, Pengisi pengisi, Status filter) throws SQLException {
        List<Data> hasil = new ArrayList<>();
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            pengisi.isi(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Status st = ke(rs.getString("status"));
                    if (st == null || (filter != null && st != filter)) {
                        continue;
                    }
                    hasil.add(new Data(
                            (Integer) rs.getObject("id_pengembalian"),
                            rs.getInt("id_peminjaman"),
                            rs.getString("nim_peminjam"),
                            rs.getString("nama_peminjam"),
                            rs.getString("nama_barang"),
                            tanggal(rs.getDate("tgl_mulai")),
                            tanggal(rs.getDate("tgl_selesai")),
                            tanggal(rs.getDate("tanggal_diajukan")),
                            tanggal(rs.getDate("tanggal_dikembalikan")),
                            rs.getInt("jumlah_pinjam"),
                            st,
                            rs.getString("kondisi_kembali"),
                            rs.getString("sanksi"),
                            rs.getString("alasan_penolakan"),
                            rs.getString("nama_pemroses")));
                }
            }
        }
        return hasil;
    }

    public static int ajukan(int idPeminjaman, String nimPeminjam) throws SQLException {
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT sp_ajukan_pengembalian(?, ?)")) {
            ps.setInt(1, idPeminjaman);
            ps.setString(2, nimPeminjam);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    public static void setujui(int idPengembalian, String pjNim, int jumlah, Date tanggal,
                               String kondisi, String fotoPath, String sanksi) throws SQLException {
        String sql = "SELECT sp_setujui_pengembalian(?, ?, ?, ?, CAST(? AS kondisi_barang), ?, ?)";
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idPengembalian);
            ps.setString(2, pjNim);
            ps.setInt(3, jumlah);
            ps.setDate(4, tanggal);
            ps.setString(5, kondisi);
            ps.setString(6, fotoPath);
            ps.setString(7, sanksi);
            ps.execute();
        }
    }

    public static void tolak(int idPengembalian, String pjNim, String alasan) throws SQLException {
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT sp_tolak_pengembalian(?, ?, ?)")) {
            ps.setInt(1, idPengembalian);
            ps.setString(2, pjNim);
            ps.setString(3, alasan);
            ps.execute();
        }
    }

    private static Status ke(String label) {
        for (Status s : Status.values()) {
            if (s.label.equalsIgnoreCase(label)) {
                return s;
            }
        }
        return null;
    }

    private static LocalDate tanggal(Date d) {
        return d == null ? null : d.toLocalDate();
    }
}
