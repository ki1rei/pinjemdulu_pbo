
package id.ac.polinema.frontend;

import id.ac.polinema.backend.DBHelper;
import java.sql.Connection;
import java.sql.SQLException;

public class TestKoneksi {
    public static void main(String[] args) {
        try (Connection conn = DBHelper.getConnection()) {
            System.out.println("Koneksi ke Supabase berhasil!");
            System.out.println("Database: " + conn.getCatalog());
        } catch (SQLException e) {
            System.out.println("Koneksi ke Supabase gagal!");
            e.printStackTrace();
        }
    }
}
