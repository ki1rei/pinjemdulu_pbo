
package id.ac.polinema.backend;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class Inventaris {

    private int idInventaris;
    private int idOrganisasi;
    private int idKategori;
    private String namaBarang;
    private int totalUnit;
    private String kondisi;
    private String deskripsi;
    private String fotoPath;
    private int jumlahTersedia;
    private String ketersediaan;

    public Inventaris(
            int idInventaris, int idOrganisasi, int idKategori,
            String namaBarang, int totalUnit, String kondisi,
            String deskripsi, String fotoPath, int jumlahTersedia) {
        this(idInventaris, idOrganisasi, idKategori, namaBarang, totalUnit, kondisi,
                deskripsi, fotoPath, jumlahTersedia, jumlahTersedia > 0 ? "Tersedia" : "Dipinjam");
    }

    public Inventaris(
            int idInventaris, int idOrganisasi, int idKategori,
            String namaBarang, int totalUnit, String kondisi,
            String deskripsi, String fotoPath, int jumlahTersedia, String ketersediaan) {

        this.idInventaris = idInventaris;
        this.idOrganisasi = idOrganisasi;
        this.idKategori = idKategori;
        this.namaBarang = namaBarang;
        this.totalUnit = totalUnit;
        this.kondisi = kondisi;
        this.deskripsi = deskripsi;
        this.fotoPath = fotoPath;
        this.jumlahTersedia = jumlahTersedia;
        this.ketersediaan = ketersediaan;
    }

    // Mengambil data inventaris berdasarkan organisasi dan filter.
    public static List<Inventaris> getAll(
            int idOrganisasi, String cari, String kondisi,
            String ketersediaan, int idKategori) throws SQLException {

        List<Inventaris> daftar = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT id_inventaris, id_organisasi, id_kategori, " +
                "nama_barang, total_unit, kondisi::text AS kondisi, " +
                "deskripsi, foto_path, jumlah_tersedia, ketersediaan " +
                "FROM v_inventaris WHERE id_organisasi = ?"
        );

        if (cari != null && !cari.isEmpty()) {
            sql.append(" AND nama_barang ILIKE ?");
        }

        if (kondisi != null && !kondisi.equals("Semua")) {
            sql.append(" AND kondisi::text = ?");
        }

        if (ketersediaan != null && !ketersediaan.equals("Semua")) {
            sql.append(" AND ketersediaan = ?");
        }

        if (idKategori > 0) {
            sql.append(" AND id_kategori = ?");
        }

        sql.append(" ORDER BY id_inventaris DESC");

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int index = 1;

            ps.setInt(index++, idOrganisasi);

            if (cari != null && !cari.isEmpty()) {
                ps.setString(index++, "%" + cari + "%");
            }

            if (kondisi != null && !kondisi.equals("Semua")) {
                ps.setString(index++, kondisi);
            }

            if (ketersediaan != null && !ketersediaan.equals("Semua")) {
                ps.setString(index++, ketersediaan);
            }

            if (idKategori > 0) {
                ps.setInt(index++, idKategori);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new Inventaris(
                            rs.getInt("id_inventaris"),
                            rs.getInt("id_organisasi"),
                            rs.getInt("id_kategori"),
                            rs.getString("nama_barang"),
                            rs.getInt("total_unit"),
                            rs.getString("kondisi"),
                            rs.getString("deskripsi"),
                            rs.getString("foto_path"),
                            rs.getInt("jumlah_tersedia"),
                            rs.getString("ketersediaan")
                    ));
                }
            }
        }

        return daftar;
    }

    // Mengecek apakah nama barang sudah digunakan oleh barang aktif lain pada organisasi yang sama.
    public static boolean sudahAdaNamaBarang(
            int idOrganisasi, String namaBarang, int kecualiIdInventaris) throws SQLException {

        if (namaBarang == null || namaBarang.isBlank()) {
            return false;
        }

        String sql =
                "SELECT EXISTS (" +
                "SELECT 1 FROM inventaris " +
                "WHERE id_organisasi = ? " +
                "AND LOWER(btrim(nama_barang)) = LOWER(btrim(?)) " +
                "AND deleted_at IS NULL " +
                "AND id_inventaris <> ?" +
                ")";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idOrganisasi);
            ps.setString(2, namaBarang.trim());
            ps.setInt(3, kecualiIdInventaris);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    // Menambahkan barang inventaris.
    public static boolean tambah(Inventaris data) throws SQLException {
        String namaBersih = data.namaBarang == null ? "" : data.namaBarang.trim();
        if (sudahAdaNamaBarang(data.idOrganisasi, namaBersih, 0)) {
            throw new SQLException(
                    "Nama barang \"" + namaBersih + "\" sudah terdaftar di organisasi ini.",
                    "23505");
        }

        String sql =
                "INSERT INTO inventaris " +
                "(id_organisasi, id_kategori, nama_barang, total_unit, " +
                "kondisi, deskripsi, foto_path) " +
                "VALUES (?, ?, ?, ?, ?::kondisi_barang, ?, ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, data.idOrganisasi);
            ps.setInt(2, data.idKategori);
            ps.setString(3, namaBersih);
            ps.setInt(4, data.totalUnit);
            ps.setString(5, data.kondisi);
            ps.setString(6, data.deskripsi);
            ps.setString(7, data.fotoPath);

            return ps.executeUpdate() > 0;
        }
    }

    // Mengubah data barang inventaris.
    public static boolean ubah(Inventaris data) throws SQLException {
        String namaBersih = data.namaBarang == null ? "" : data.namaBarang.trim();
        if (sudahAdaNamaBarang(data.idOrganisasi, namaBersih, data.idInventaris)) {
            throw new SQLException(
                    "Nama barang \"" + namaBersih + "\" sudah terdaftar di organisasi ini.",
                    "23505");
        }

        String sql =
                "UPDATE inventaris SET id_kategori = ?, nama_barang = ?, " +
                "total_unit = ?, kondisi = ?::kondisi_barang, " +
                "deskripsi = ?, foto_path = ? " +
                "WHERE id_inventaris = ? AND id_organisasi = ? " +
                "AND deleted_at IS NULL";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, data.idKategori);
            ps.setString(2, namaBersih);
            ps.setInt(3, data.totalUnit);
            ps.setString(4, data.kondisi);
            ps.setString(5, data.deskripsi);
            ps.setString(6, data.fotoPath);
            ps.setInt(7, data.idInventaris);
            ps.setInt(8, data.idOrganisasi);

            return ps.executeUpdate() > 0;
        }
    }

    // Menghapus barang melalui stored procedure database.
    public static boolean hapus(
            int idInventaris, String nimPJ) throws SQLException {

        String sql = "SELECT sp_hapus_inventaris(?, ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idInventaris);
            ps.setString(2, nimPJ);

            ps.execute();
            return true;
        }
    }

    public int getIdInventaris() {
        return idInventaris;
    }

    public int getIdOrganisasi() {
        return idOrganisasi;
    }

    public int getIdKategori() {
        return idKategori;
    }

    public String getNamaBarang() {
        return namaBarang;
    }

    public int getTotalUnit() {
        return totalUnit;
    }

    public String getKondisi() {
        return kondisi;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public String getFotoPath() {
        return fotoPath;
    }

    public int getJumlahTersedia() {
        return jumlahTersedia;
    }

    public String getKetersediaan() {
        return ketersediaan;
    }
}
