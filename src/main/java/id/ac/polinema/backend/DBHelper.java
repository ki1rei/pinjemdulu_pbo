package id.ac.polinema.backend;

import java.sql.*;

public class DBHelper {

    private static final String URL =
        "jdbc:postgresql://aws-1-ap-southeast-1.pooler.supabase.com:5432/postgres?sslmode=require";

    private static final String USER =
        "postgres.ubvtokbytiqfzdedbqbx";

    private static final String PASS = "langitbirujadijingga";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    private static void isiParameter(
        PreparedStatement ps, Object... params
    ) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    public static int insertQueryGetId(String sql, Object... params) {
        try (var c = getConnection();
             var ps = c.prepareStatement(
                 sql, Statement.RETURN_GENERATED_KEYS
             )) {

            isiParameter(ps, params);
            ps.executeUpdate();

            try (var rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        }
    }

    public static boolean executeQuery(String sql, Object... params) {
        try (var c = getConnection();
             var ps = c.prepareStatement(sql)) {

            isiParameter(ps, params);
            ps.executeUpdate();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
