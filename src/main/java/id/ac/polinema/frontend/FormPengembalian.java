package id.ac.polinema.frontend;

import id.ac.polinema.backend.Pengembalian;
import id.ac.polinema.backend.Pengembalian.PeminjamanAktif;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Form Pengembalian (Pengajuan Saya > Pengembalian) dibuat sebagai JPanel
 * agar dapat ditampilkan di area konten FormUtama bersama sidebar.
 */
public class FormPengembalian extends JPanel {
    private final String nimPeminjam;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JTextField txtCari;

    private String filterStatus = "Semua";
    private List<Pengembalian> daftarPengembalian = new ArrayList<>();

    public FormPengembalian(String nimPeminjam) {
        this(nimPeminjam, "", "");
    }

    public FormPengembalian(String nimPeminjam, String namaPeminjam, String namaOrganisasi) {
        this.nimPeminjam = nimPeminjam;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel panelAtas = new JPanel(new BorderLayout(8, 8));
        String infoAkun = (namaPeminjam == null || namaPeminjam.isBlank())
                ? "Pengembalian Saya (" + nimPeminjam + ")"
                : "Pengembalian Saya — " + namaPeminjam + " (" + nimPeminjam + " / " + namaOrganisasi + ")";
        panelAtas.add(new JLabel(infoAkun), BorderLayout.NORTH);

        JPanel panelToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelToolbar.add(new JLabel("Cari:"));

        txtCari = new JTextField(18);
        panelToolbar.add(txtCari);

        JButton btnCari = new JButton("Cari");
        JButton btnRefresh = new JButton("Refresh");
        JButton btnFilter = new JButton("Filter");
        JButton btnAjukan = new JButton("Ajukan Pengembalian");
        panelToolbar.add(btnCari);
        panelToolbar.add(btnRefresh);
        panelToolbar.add(btnFilter);
        panelToolbar.add(btnAjukan);
        panelAtas.add(panelToolbar, BorderLayout.CENTER);
        add(panelAtas, BorderLayout.NORTH);

        // Urutan kolom sesuai tampilan Pengembalian:
        // No, Nama Barang, OKI Pemilik, Tanggal Mulai, Tanggal Selesai,
        // Tanggal Dikembalikan, Jumlah Unit, Status.
        model = new DefaultTableModel(
                new String[]{
                    "No", "Nama Barang", "OKI Pemilik", "Tanggal Mulai",
                    "Tanggal Selesai", "Tanggal Dikembalikan", "Jumlah Unit", "Status"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabel = new JTable(model);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        JPanel panelBawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnDetail = new JButton("Detail");
        panelBawah.add(btnDetail);
        add(panelBawah, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> loadData());
        txtCari.addActionListener(e -> loadData());
        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            filterStatus = "Semua";
            loadData();
        });
        btnFilter.addActionListener(e -> tampilkanFilter());
        btnAjukan.addActionListener(e -> ajukanPengembalian());
        btnDetail.addActionListener(e -> lihatDetail());

        loadData();
    }

    public void refreshData() {
        loadData();
    }

    private void loadData() {
        model.setRowCount(0);
        try {
            daftarPengembalian = Pengembalian.ambilDaftarUntukPeminjam(
                    nimPeminjam, filterStatus, txtCari.getText());

            int no = 1;
            for (Pengembalian g : daftarPengembalian) {
                model.addRow(new Object[]{
                    no++,
                    g.getNamaBarang(),
                    g.getOkiPemilik(),
                    g.getTglMulai(),
                    g.getTglSelesai(),
                    g.getTanggalDikembalikan() != null ? g.getTanggalDikembalikan() : "-",
                    g.getJumlahPinjam(),
                    g.getStatus()
                });
            }
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data pengembalian.", e);
        }
    }

    private void tampilkanFilter() {
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{
            "Semua", "Menunggu", "Dikembalikan", "Terlambat", "Ditolak"
        });
        cmbStatus.setSelectedItem(filterStatus);

        JPanel panelFilter = new JPanel(new GridLayout(0, 2, 8, 8));
        panelFilter.add(new JLabel("Status Pengembalian"));
        panelFilter.add(cmbStatus);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                panelFilter,
                "Filter Pengembalian",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil == JOptionPane.OK_OPTION) {
            filterStatus = cmbStatus.getSelectedItem().toString();
            loadData();
        }
    }

    private void ajukanPengembalian() {
        List<PeminjamanAktif> aktif;
        try {
            aktif = Pengembalian.ambilPeminjamanBisaDikembalikan(nimPeminjam);
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil daftar barang yang sedang dipinjam.", e);
            return;
        }

        if (aktif.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada barang berstatus 'Dipinjam' yang siap diajukan pengembalian.");
            return;
        }

        JComboBox<PeminjamanAktif> cmbPinjam = new JComboBox<>(aktif.toArray(new PeminjamanAktif[0]));
        JPanel form = new JPanel(new GridLayout(0, 1, 8, 8));
        form.add(new JLabel("Pilih peminjaman yang akan dikembalikan:"));
        form.add(cmbPinjam);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                form,
                "Ajukan Pengembalian Barang",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }

        PeminjamanAktif dipilih = (PeminjamanAktif) cmbPinjam.getSelectedItem();
        if (dipilih == null) {
            return;
        }

        try {
            Pengembalian.ajukanPengembalian(dipilih.idPeminjaman(), nimPeminjam);
            JOptionPane.showMessageDialog(this, "Pengajuan pengembalian berhasil dikirim.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal mengajukan pengembalian.", e);
        }
    }

    private void lihatDetail() {
        int baris = tabel.getSelectedRow();
        if (baris == -1 || baris >= daftarPengembalian.size()) {
            JOptionPane.showMessageDialog(this, "Pilih data pengembalian terlebih dahulu.");
            return;
        }
        Pengembalian g = daftarPengembalian.get(baris);

        StringBuilder info = new StringBuilder();
        info.append("ID Pengembalian  : ")
                .append(g.getIdPengembalian() != null ? g.getIdPengembalian() : "-")
                .append("\n");
        info.append("ID Peminjaman    : ").append(g.getIdPeminjaman()).append("\n");
        info.append("Barang           : ").append(g.getNamaBarang()).append(" (")
                .append(g.getJumlahPinjam()).append(" unit)\n");
        info.append("OKI Pemilik      : ").append(g.getOkiPemilik()).append("\n");
        info.append("Tanggal Mulai    : ").append(g.getTglMulai()).append("\n");
        info.append("Tanggal Selesai  : ").append(g.getTglSelesai()).append("\n");
        info.append("Tgl Diajukan     : ")
                .append(g.getTanggalDiajukan() != null ? g.getTanggalDiajukan() : "-")
                .append("\n");
        info.append("Tgl Dikembalikan : ")
                .append(g.getTanggalDikembalikan() != null ? g.getTanggalDikembalikan() : "-")
                .append("\n");
        info.append("Status           : ").append(g.getStatus())
                .append(g.isLewatTenggat() ? " (Lewat Tenggat)" : "").append("\n");
        if (g.getKondisiKembali() != null) {
            info.append("Kondisi Kembali  : ").append(g.getKondisiKembali()).append("\n");
        }
        if (g.getSanksi() != null && !g.getSanksi().isEmpty()) {
            info.append("Sanksi           : ").append(g.getSanksi()).append("\n");
        }
        if (g.getNamaPemroses() != null) {
            info.append("Diproses Oleh    : ").append(g.getNamaPemroses()).append("\n");
        }
        if (g.getAlasanPenolakan() != null && !g.getAlasanPenolakan().isEmpty()) {
            info.append("Alasan Penolakan : ").append(g.getAlasanPenolakan()).append("\n");
        }

        JTextArea area = new JTextArea(info.toString(), 11, 38);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(area),
                "Detail Pengembalian",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void tampilkanError(String pesan, SQLException e) {
        String detail = "P0001".equals(e.getSQLState()) && e.getMessage() != null
                ? e.getMessage().split("\n")[0].replace("ERROR: ", "")
                : (e.getMessage() == null ? "" : e.getMessage());
        JOptionPane.showMessageDialog(
                this,
                pesan + "\n" + detail,
                "Kesalahan",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Pengembalian Saya");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(950, 560);
        frame.setContentPane(new FormPengembalian("2441720013"));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
