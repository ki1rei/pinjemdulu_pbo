package id.ac.polinema.backend;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Backend halaman Pengembalian (Pengajuan Saya > Pengembalian).
 * Memakai skema 01_skema_final.sql: view v_pengembalian_detail dan fungsi sp_ajukan_pengembalian.
 * Tidak mengubah DBHelper; koneksi diambil lewat DBHelper.getConnection().
 *
 * Catatan: status 'Terlambat' tidak disimpan di tabel, melainkan dihitung otomatis oleh view
 * (peminjaman 'Dipinjam' yang tgl_selesai-nya sudah lewat).
 */
public class PengembalianDAO {

    /** true = pakai data contoh (tanpa database), berguna untuk melihat tampilan saja. */
    public static final boolean PAKAI_DATA_CONTOH = false;

    public enum Status {
        MENUNGGU("Menunggu"),
        DIKEMBALIKAN("Dikembalikan"),
        TERLAMBAT("Terlambat"),
        DITOLAK("Ditolak");

        /** Sama persis dengan nilai kolom status di v_pengembalian_detail. */
        public final String label;

        Status(String label) {
            this.label = label;
        }
    }

    /** idPengembalian bernilai null untuk baris 'Terlambat' (belum pernah diajukan). */
    public record Pengembalian(Integer idPengembalian, int idPeminjaman, String namaBarang,
                               LocalDate tanggalMulai, LocalDate tanggalSelesai,
                               LocalDate tanggalDiajukan, LocalDate tanggalDikembalikan,
                               int jumlahUnit, Status status, String kondisiKembali,
                               String sanksi, String alasanPenolakan, String namaPemroses) {
    }

    private static final String SQL_BY_STATUS =
            "SELECT id_pengembalian, id_peminjaman, nama_barang, tgl_mulai, tgl_selesai, "
          + "       tanggal_diajukan, tanggal_dikembalikan, jumlah_pinjam, kondisi_kembali, "
          + "       sanksi, alasan_penolakan, nama_pemroses "
          + "FROM v_pengembalian_detail "
          + "WHERE nim_peminjam = ? AND status = ? "
          + "ORDER BY COALESCE(tanggal_diajukan, tgl_selesai) DESC, id_peminjaman DESC";

    /** Daftar pengembalian milik satu peminjam (NIM) berdasarkan tab/status. */
    public static List<Pengembalian> cariByStatus(String nim, Status status) throws SQLException {
        if (PAKAI_DATA_CONTOH) {
            return dataContoh().stream().filter(p -> p.status() == status).toList();
        }

        List<Pengembalian> hasil = new ArrayList<>();
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_BY_STATUS)) {

            ps.setString(1, nim);
            ps.setString(2, status.label);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new Pengembalian(
                            (Integer) rs.getObject("id_pengembalian"),
                            rs.getInt("id_peminjaman"),
                            rs.getString("nama_barang"),
                            tanggal(rs.getDate("tgl_mulai")),
                            tanggal(rs.getDate("tgl_selesai")),
                            tanggal(rs.getDate("tanggal_diajukan")),
                            tanggal(rs.getDate("tanggal_dikembalikan")),
                            rs.getInt("jumlah_pinjam"),
                            status,
                            rs.getString("kondisi_kembali"),
                            rs.getString("sanksi"),
                            rs.getString("alasan_penolakan"),
                            rs.getString("nama_pemroses")));
                }
            }
        }
        return hasil;
    }

    /**
     * Ajukan pengembalian (untuk peminjaman Terlambat) atau ajukan kembali (setelah Ditolak).
     * Memanggil sp_ajukan_pengembalian; semua validasi dilakukan di database.
     *
     * @return id_pengembalian
     * @throws SQLException pesan dari database, mis. "Peminjaman tidak berstatus Dipinjam"
     */
    public static int ajukanPengembalian(int idPeminjaman, String nim) throws SQLException {
        if (PAKAI_DATA_CONTOH) {
            throw new SQLException("Mode data contoh aktif: pengajuan tidak dikirim ke database");
        }
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT sp_ajukan_pengembalian(?, ?)")) {
            ps.setInt(1, idPeminjaman);
            ps.setString(2, nim);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private static LocalDate tanggal(Date d) {
        return d == null ? null : d.toLocalDate();
    }

    private static List<Pengembalian> dataContoh() {
        return List.of(
                new Pengembalian(1, 11, "Proyektor Epson", LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 27),
                        LocalDate.of(2026, 11, 27), null, 1, Status.MENUNGGU, null, null, null, null),
                new Pengembalian(2, 12, "Kamera DSLR", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 15),
                        LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 15), 1, Status.DIKEMBALIKAN, "Baik", null, null, "Andi Wijaya"),
                new Pengembalian(null, 13, "Kabel HDMI", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 8),
                        null, null, 3, Status.TERLAMBAT, null, null, null, null),
                new Pengembalian(3, 14, "Tripod", LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 10),
                        LocalDate.of(2026, 11, 10), null, 1, Status.DITOLAK, null, null, "Jumlah unit yang dikembalikan kurang", "Andi Wijaya"));
    }
}
