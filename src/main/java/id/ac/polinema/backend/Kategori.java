
package id.ac.polinema.backend;

import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class Kategori {

    // Mengambil seluruh kategori dari database.
    public static Map<String, Integer> getAll() throws SQLException {
        Map<String, Integer> daftar = new LinkedHashMap<>();

        String sql =
                "SELECT id_kategori, nama_kategori " +
                "FROM kategori ORDER BY nama_kategori";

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
}
