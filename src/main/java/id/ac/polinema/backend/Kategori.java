package id.ac.polinema.backend;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Kategori {

    public static class InfoKategori {
        private int idKategori;
        private String namaKategori;
        private int totalBarang;
        private boolean dipakai;

        public InfoKategori(int idKategori, String namaKategori, int totalBarang, boolean dipakai) {
            this.idKategori = idKategori;
            this.namaKategori = namaKategori;
            this.totalBarang = totalBarang;
            this.dipakai = dipakai;
        }

        public int getIdKategori() {
            return idKategori;
        }

        public void setIdKategori(int idKategori) {
            this.idKategori = idKategori;
        }

        public String getNamaKategori() {
            return namaKategori;
        }

        public void setNamaKategori(String namaKategori) {
            this.namaKategori = namaKategori;
        }

        public int getTotalBarang() {
            return totalBarang;
        }

        public void setTotalBarang(int totalBarang) {
            this.totalBarang = totalBarang;
        }

        public boolean isDipakai() {
            return dipakai;
        }

        public void setDipakai(boolean dipakai) {
            this.dipakai = dipakai;
        }
    }

    // Mengambil seluruh kategori dari database. (dropdown)
    public static Map<String, Integer> getAll() throws SQLException {
        Map<String, Integer> daftar = new LinkedHashMap<>();

        String sql =
                "SELECT id_kategori, nama_kategori " +
                "FROM kategori " +
                "WHERE deleted_at IS NULL " +
                "ORDER BY nama_kategori"; // secara urut abjad

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.put(
                        rs.getString("nama_kategori"),
                        rs.getInt("id_kategori")
                );
            }
        }

        return daftar;
    }

    // Mengambil daftar kategori beserta jumlah barang pada organisasi dan status pemakaian global. 
    //Kategori + Jumlah Barang
    public static List<InfoKategori> getAllDenganTotal(int idOrganisasi) throws SQLException {
        List<InfoKategori> daftar = new ArrayList<>();

        String sql =
                "SELECT k.id_kategori, k.nama_kategori, " +
                "COUNT(i.id_inventaris) FILTER (WHERE i.id_organisasi = ? AND i.deleted_at IS NULL) AS total_barang, " +
                "COUNT(i.id_inventaris) FILTER (WHERE i.deleted_at IS NULL) AS total_dipakai " +
                "FROM kategori k " +
                "LEFT JOIN inventaris i ON i.id_kategori = k.id_kategori " +
                "WHERE k.deleted_at IS NULL " +
                "GROUP BY k.id_kategori, k.nama_kategori " +
                "ORDER BY k.nama_kategori";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idOrganisasi);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new InfoKategori(
                            rs.getInt("id_kategori"),
                            rs.getString("nama_kategori"),
                            rs.getInt("total_barang"),
                            rs.getInt("total_dipakai") > 0
                    ));
                }
            }
        }

        return daftar;
    }

    // Menambahkan kategori baru ke database.
    public static boolean tambah(String namaKategori) throws SQLException {
        String sql =
                "INSERT INTO kategori (nama_kategori) VALUES (?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, namaKategori.trim());

            return ps.executeUpdate() > 0;
        }
    }

    // Mengubah nama kategori aktif.
    public static boolean ubah(int idKategori, String namaKategori) throws SQLException {
        String sql = "UPDATE kategori SET nama_kategori = ? WHERE id_kategori = ? AND deleted_at IS NULL";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, namaKategori.trim());
            ps.setInt(2, idKategori);

            return ps.executeUpdate() > 0;
        }
    }

    // Mengecek apakah kategori masih dipakai oleh barang inventaris yang aktif.
    public static boolean masihDipakai(int idKategori) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM inventaris WHERE id_kategori = ? AND deleted_at IS NULL)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idKategori);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    // Melakukan soft delete kategori melalui stored procedure jika tidak dipakai barang aktif.
    public static boolean hapus(int idKategori) throws SQLException {
        if (masihDipakai(idKategori)) {
            throw new SQLException(
                    "Kategori tidak dapat dihapus karena masih digunakan oleh barang inventaris.",
                    "P0001");
        }

        String sql = "SELECT sp_hapus_kategori(?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idKategori);
            ps.execute();
            return true;
        }
    }
}
