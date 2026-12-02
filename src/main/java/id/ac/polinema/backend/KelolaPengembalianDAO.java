package id.ac.polinema.backend;

import id.ac.polinema.backend.PengembalianDAO.Status;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Backend halaman Kelola Pengembalian (Pengelolaan > Kelola Pengembalian, untuk Penanggung Jawab).
 * Mengambil pengembalian SEMUA peminjam dari view v_pengembalian_detail.
 */
public class KelolaPengembalianDAO {

    /** Satu baris pengembalian beserta nama peminjamnya. */
    public record Data(Integer idPengembalian, int idPeminjaman, String nimPeminjam, String namaPeminjam,
                       String namaBarang, LocalDate tanggalMulai, LocalDate tanggalSelesai,
                       LocalDate tanggalDiajukan, LocalDate tanggalDikembalikan, int jumlahUnit,
                       Status status, String kondisiKembali, String sanksi,
                       String alasanPenolakan, String namaPemroses) {
    }

    private static final String SQL =
            "SELECT * FROM v_pengembalian_detail "
          + "ORDER BY COALESCE(tanggal_diajukan, tgl_selesai) DESC, id_peminjaman DESC";

    /** @return semua pengembalian; status null berarti semua status. */
    public static List<Data> cariSemua(Status filter) throws SQLException {
        List<Data> hasil = new ArrayList<>();
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL);
             ResultSet rs = ps.executeQuery()) {

            // Nama kolom peminjam di view bisa berbeda-beda, jadi dicek dulu; jika tidak ada pakai NIM.
            Set<String> kolom = new HashSet<>();
            ResultSetMetaData md = rs.getMetaData();
            for (int i = 1; i <= md.getColumnCount(); i++) kolom.add(md.getColumnLabel(i).toLowerCase());
            String kolomNama = null;
            for (String k : new String[]{"nama_peminjam", "nama_pengguna", "nama_lengkap", "nama"}) {
                if (kolom.contains(k)) { kolomNama = k; break; }
            }

            while (rs.next()) {
                Status st = ke(rs.getString("status"));
                if (st == null || (filter != null && st != filter)) continue;
                String nim = rs.getString("nim_peminjam");
                String nama = kolomNama == null ? nim : rs.getString(kolomNama);
                hasil.add(new Data(
                        (Integer) rs.getObject("id_pengembalian"),
                        rs.getInt("id_peminjaman"),
                        nim,
                        nama == null ? nim : nama,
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
        return hasil;
    }

    private static Status ke(String label) {
        for (Status s : Status.values()) if (s.label.equalsIgnoreCase(label)) return s;
        return null;
    }

    private static LocalDate tanggal(Date d) {
        return d == null ? null : d.toLocalDate();
    }
}
