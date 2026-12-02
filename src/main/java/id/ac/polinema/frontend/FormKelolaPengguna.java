package id.ac.polinema.frontend;

import id.ac.polinema.backend.DBHelper;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class FormKelolaPengguna extends JPanel {
    private final String pjNim;
    private final int idOrganisasi;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JTextField txtCari;

    private String filterStatus = "Semua";
    private String filterRole = "Semua";

    public FormKelolaPengguna(String pjNim, int idOrganisasi) {
        this.pjNim = pjNim;
        this.idOrganisasi = idOrganisasi;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel panelAtas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelAtas.add(new JLabel("Kelola Pengguna"));
        panelAtas.add(new JLabel("Cari nama:"));

        txtCari = new JTextField(18);
        panelAtas.add(txtCari);

        JButton btnCari = new JButton("Cari");
        JButton btnRefresh = new JButton("Refresh");
        JButton btnFilter = new JButton("Filter");
        JButton btnTambah = new JButton("Tambah Pengguna");
        panelAtas.add(btnCari);
        panelAtas.add(btnRefresh);
        panelAtas.add(btnFilter);
        panelAtas.add(btnTambah);
        add(panelAtas, BorderLayout.NORTH);

        // Urutan kolom: No, Nama, NIM, Status, Role.
        model = new DefaultTableModel(
                new String[]{"No", "Nama", "NIM", "Status", "Role"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabel = new JTable(model);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        JPanel panelBawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnUbah = new JButton("Ubah Pengguna");
        JButton btnStatus = new JButton("Aktifkan / Nonaktifkan");
        panelBawah.add(btnUbah);
        panelBawah.add(btnStatus);
        add(panelBawah, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> loadData());
        txtCari.addActionListener(e -> loadData());
        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            filterStatus = "Semua";
            filterRole = "Semua";
            loadData();
        });
        btnFilter.addActionListener(e -> tampilkanFilter());
        btnTambah.addActionListener(e -> tambahPengguna());
        btnUbah.addActionListener(e -> ubahPengguna());
        btnStatus.addActionListener(e -> ubahStatus());

        loadData();
    }

    private void loadData() {
        model.setRowCount(0);

        StringBuilder sql = new StringBuilder(
                "SELECT nama_pengguna, nim, status_akun, role::text AS role "
                + "FROM v_pengguna WHERE id_organisasi = ? "
                + "AND nama_pengguna ILIKE ? ");

        if (!filterStatus.equals("Semua")) {
            sql.append("AND status_akun = ? ");
        }
        if (!filterRole.equals("Semua")) {
            sql.append("AND role::text = ? ");
        }
        sql.append("ORDER BY nama_pengguna, nim");

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int nomorParameter = 1;
            ps.setInt(nomorParameter++, idOrganisasi);
            ps.setString(nomorParameter++, "%" + txtCari.getText().trim() + "%");

            if (!filterStatus.equals("Semua")) {
                ps.setBoolean(nomorParameter++, filterStatus.equals("Aktif"));
            }
            if (!filterRole.equals("Semua")) {
                ps.setString(nomorParameter++, filterRole);
            }

            try (ResultSet rs = ps.executeQuery()) {
                int no = 1;
                while (rs.next()) {
                    model.addRow(new Object[]{
                        no++,
                        rs.getString("nama_pengguna"),
                        rs.getString("nim"),
                        rs.getBoolean("status_akun") ? "Aktif" : "Nonaktif",
                        rs.getString("role")
                    });
                }
            }
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data pengguna.", e);
        }
    }

    private void tampilkanFilter() {
        JComboBox<String> cmbStatus = new JComboBox<>(
                new String[]{"Semua", "Aktif", "Nonaktif"});
        JComboBox<String> cmbRole = new JComboBox<>(
                new String[]{"Semua", "Peminjam", "Penanggung Jawab"});

        cmbStatus.setSelectedItem(filterStatus);
        cmbRole.setSelectedItem(filterRole);

        JPanel panelFilter = new JPanel(new GridLayout(0, 2, 8, 8));
        panelFilter.add(new JLabel("Status Akun"));
        panelFilter.add(cmbStatus);
        panelFilter.add(new JLabel("Role Pengguna"));
        panelFilter.add(cmbRole);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                panelFilter,
                "Filter Kelola Pengguna",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil == JOptionPane.OK_OPTION) {
            filterStatus = cmbStatus.getSelectedItem().toString();
            filterRole = cmbRole.getSelectedItem().toString();
            loadData();
        }
    }

    private void tambahPengguna() {
        JTextField txtNama = new JTextField();
        JTextField txtNim = new JTextField();
        JPanel form = buatForm(txtNama, txtNim);

        int hasil = JOptionPane.showConfirmDialog(
                this, form, "Tambah Pengguna",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }

        String nama = txtNama.getText().trim();
        String nim = txtNim.getText().trim();

        if (nama.isEmpty() || nim.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Nama pengguna dan NIM wajib diisi.");
            return;
        }

        String sql = "SELECT sp_tambah_pengguna(?, ?, ?, ?, CAST(? AS role_pengguna), ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, pjNim);
            ps.setString(2, nim);
            ps.setString(3, nama);
            ps.setInt(4, idOrganisasi);
            ps.setString(5, "Peminjam");
            ps.setNull(6, Types.VARCHAR);
            ps.execute();

            JOptionPane.showMessageDialog(this, "Pengguna berhasil ditambahkan.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal menambahkan pengguna.", e);
        }
    }

    private void ubahPengguna() {
        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(this,
                    "Pilih pengguna terlebih dahulu.");
            return;
        }

        String namaLama = model.getValueAt(baris, 1).toString();
        String nimLama = model.getValueAt(baris, 2).toString();
        String roleLama = model.getValueAt(baris, 4).toString();

        JTextField txtNama = new JTextField(namaLama);
        JTextField txtNim = new JTextField(nimLama);
        JPanel form = buatForm(txtNama, txtNim);

        int hasil = JOptionPane.showConfirmDialog(
                this, form, "Ubah Pengguna",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }

        String namaBaru = txtNama.getText().trim();
        String nimBaru = txtNim.getText().trim();

        if (namaBaru.isEmpty() || nimBaru.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Nama pengguna dan NIM wajib diisi.");
            return;
        }

        String sql = "SELECT sp_ubah_pengguna(?, ?, ?, ?, ?, "
                + "CAST(? AS role_pengguna), ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, pjNim);
            ps.setString(2, nimLama);
            ps.setString(3, nimBaru);
            ps.setString(4, namaBaru);
            ps.setInt(5, idOrganisasi);
            ps.setString(6, roleLama);
            ps.setNull(7, Types.VARCHAR);
            ps.execute();

            JOptionPane.showMessageDialog(this,
                    "Data pengguna berhasil diubah.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal mengubah pengguna.", e);
        }
    }

    private void ubahStatus() {
        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(this,
                    "Pilih pengguna terlebih dahulu.");
            return;
        }

        String nama = model.getValueAt(baris, 1).toString();
        String nim = model.getValueAt(baris, 2).toString();
        String status = model.getValueAt(baris, 3).toString();
        boolean aktifBaru = status.equals("Nonaktif");

        if (nim.equals(pjNim) && !aktifBaru) {
            JOptionPane.showMessageDialog(this,
                    "Akun sendiri tidak dapat dinonaktifkan.");
            return;
        }

        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Yakin ingin " + (aktifBaru ? "mengaktifkan" : "menonaktifkan")
                        + " akun " + nama + "?",
                "Konfirmasi",
                JOptionPane.YES_NO_OPTION);

        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "SELECT sp_set_status_akun(?, ?, ?)";

        try (Connection conn = DBHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, pjNim);
            ps.setString(2, nim);
            ps.setBoolean(3, aktifBaru);
            ps.execute();
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal mengubah status pengguna.", e);
        }
    }

    private JPanel buatForm(JTextField txtNama, JTextField txtNim) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Nama Pengguna"));
        panel.add(txtNama);
        panel.add(new JLabel("NIM"));
        panel.add(txtNim);
        return panel;
    }

    private void tampilkanError(String pesan, SQLException e) {
        String detail = e.getMessage() == null ? "" : e.getMessage();
        JOptionPane.showMessageDialog(
                this,
                pesan + "\n" + detail,
                "Kesalahan",
                JOptionPane.ERROR_MESSAGE);
    }
}
