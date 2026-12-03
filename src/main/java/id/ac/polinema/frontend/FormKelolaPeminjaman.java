package id.ac.polinema.frontend;

import id.ac.polinema.backend.Peminjaman;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Form Kelola Peminjaman dibuat sebagai JPanel agar dapat ditampilkan
 * di area konten FormUtama bersama sidebar (selaras dengan FormKelolaPengguna).
 */
public class FormKelolaPeminjaman extends JPanel {
    private final String pjNim;
    private final int idOrganisasi;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JTextField txtCari;

    private String filterOki = "Semua";
    private String filterTanggal = "";
    private String filterStatus = "Semua";
    private List<Peminjaman> daftarPeminjaman = new ArrayList<>();

    public FormKelolaPeminjaman(String pjNim, int idOrganisasi) {
        this.pjNim = pjNim;
        this.idOrganisasi = idOrganisasi;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel panelAtas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelAtas.add(new JLabel("Kelola Peminjaman"));
        panelAtas.add(new JLabel("Cari nama peminjam:"));

        txtCari = new JTextField(18);
        panelAtas.add(txtCari);

        JButton btnCari = new JButton("Cari");
        JButton btnRefresh = new JButton("Refresh");
        JButton btnFilter = new JButton("Filter");
        panelAtas.add(btnCari);
        panelAtas.add(btnRefresh);
        panelAtas.add(btnFilter);
        add(panelAtas, BorderLayout.NORTH);

        // Urutan kolom: No, Nama Peminjam, OKI Peminjam, Barang Dipinjam,
        // Tanggal Mulai, Tanggal Pengambilan, Tanggal Selesai, Jumlah Unit, Status.
        model = new DefaultTableModel(
                new String[]{
                    "No", "Nama Peminjam", "OKI Peminjam", "Barang Dipinjam",
                    "Tanggal Mulai", "Tanggal Pengambilan", "Tanggal Selesai",
                    "Jumlah Unit", "Status"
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
        JButton btnSetujui = new JButton("Setujui");
        JButton btnTolak = new JButton("Tolak");
        JButton btnPengambilan = new JButton("Catat Pengambilan");
        panelBawah.add(btnDetail);
        panelBawah.add(btnSetujui);
        panelBawah.add(btnTolak);
        panelBawah.add(btnPengambilan);
        add(panelBawah, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> loadData());
        txtCari.addActionListener(e -> loadData());
        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            filterOki = "Semua";
            filterTanggal = "";
            filterStatus = "Semua";
            loadData();
        });
        btnFilter.addActionListener(e -> tampilkanFilter());
        btnDetail.addActionListener(e -> lihatDetail());
        btnSetujui.addActionListener(e -> setujuiPeminjaman());
        btnTolak.addActionListener(e -> tolakPeminjaman());
        btnPengambilan.addActionListener(e -> catatPengambilan());

        loadData();
    }

    public void refreshData() {
        loadData();
    }

    private void loadData() {
        model.setRowCount(0);
        Date tgl = null;
        if (!filterTanggal.isEmpty()) {
            try {
                tgl = Date.valueOf(filterTanggal);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Format tanggal filter harus YYYY-MM-DD.");
                filterTanggal = "";
                return;
            }
        }

        try {
            daftarPeminjaman = Peminjaman.ambilDaftarUntukPj(
                    idOrganisasi, filterOki, tgl, filterStatus, txtCari.getText());

            int no = 1;
            for (Peminjaman p : daftarPeminjaman) {
                model.addRow(new Object[]{
                    no++,
                    p.getNamaPeminjam(),
                    p.getOkiPeminjam(),
                    p.getNamaBarang(),
                    p.getTglMulai(),
                    p.getTanggalPengambilan() != null ? p.getTanggalPengambilan() : "-",
                    p.getTglSelesai(),
                    p.getJumlahPinjam(),
                    p.getStatus()
                });
            }
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data peminjaman.", e);
        }
    }

    private void tampilkanFilter() {
        String[] daftarOki;
        try {
            daftarOki = Peminjaman.ambilDaftarOki().toArray(new String[0]);
        } catch (SQLException e) {
            daftarOki = new String[]{"Semua"};
        }

        JComboBox<String> cmbOki = new JComboBox<>(daftarOki);
        cmbOki.setSelectedItem(filterOki);

        JTextField txtTanggal = new JTextField(filterTanggal);

        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{
            "Semua", "Diajukan", "Disetujui", "Dipinjam", "Ditolak"
        });
        cmbStatus.setSelectedItem(filterStatus);

        JPanel panelFilter = new JPanel(new GridLayout(0, 2, 8, 8));
        panelFilter.add(new JLabel("OKI Peminjam"));
        panelFilter.add(cmbOki);
        panelFilter.add(new JLabel("Tanggal Peminjaman (YYYY-MM-DD)"));
        panelFilter.add(txtTanggal);
        panelFilter.add(new JLabel("Status"));
        panelFilter.add(cmbStatus);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                panelFilter,
                "Filter Kelola Peminjaman",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil == JOptionPane.OK_OPTION) {
            filterOki = cmbOki.getSelectedItem().toString();
            filterTanggal = txtTanggal.getText().trim();
            filterStatus = cmbStatus.getSelectedItem().toString();
            loadData();
        }
    }

    private Peminjaman ambilBarisTerpilih() {
        int baris = tabel.getSelectedRow();
        if (baris == -1 || baris >= daftarPeminjaman.size()) {
            JOptionPane.showMessageDialog(this, "Pilih data peminjaman terlebih dahulu.");
            return null;
        }
        return daftarPeminjaman.get(baris);
    }

    private void lihatDetail() {
        Peminjaman p = ambilBarisTerpilih();
        if (p == null) {
            return;
        }

        StringBuilder info = new StringBuilder();
        info.append("ID Peminjaman  : ").append(p.getIdPeminjaman()).append("\n");
        info.append("Peminjam       : ").append(p.getNamaPeminjam())
                .append(" (").append(p.getNimPeminjam()).append(" - ")
                .append(p.getOkiPeminjam()).append(")\n");
        info.append("Barang Dipinjam: ").append(p.getNamaBarang()).append(" (")
                .append(p.getJumlahPinjam()).append(" unit)\n");
        info.append("Tgl Pengajuan  : ").append(p.getTanggalPengajuan()).append("\n");
        info.append("Tanggal Mulai  : ").append(p.getTglMulai()).append("\n");
        info.append("Tanggal Selesai: ").append(p.getTglSelesai()).append("\n");
        info.append("Tgl Pengambilan: ")
                .append(p.getTanggalPengambilan() != null ? p.getTanggalPengambilan() : "-")
                .append("\n");
        info.append("Keperluan      : ").append(p.getKeperluan()).append("\n");
        info.append("Status         : ").append(p.getStatus()).append("\n");
        if (p.getNamaPemroses() != null) {
            info.append("Diproses Oleh  : ").append(p.getNamaPemroses()).append("\n");
        }
        if (p.getAlasanPenolakan() != null && !p.getAlasanPenolakan().isEmpty()) {
            info.append("Alasan Tolak   : ").append(p.getAlasanPenolakan()).append("\n");
        }

        JTextArea area = new JTextArea(info.toString(), 11, 38);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(area),
                "Detail Peminjaman",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void setujuiPeminjaman() {
        Peminjaman p = ambilBarisTerpilih();
        if (p == null) {
            return;
        }

        if (!"Diajukan".equals(p.getStatus())) {
            JOptionPane.showMessageDialog(this,
                    "Hanya pengajuan berstatus 'Diajukan' yang dapat disetujui.");
            return;
        }

        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Setujui peminjaman " + p.getNamaBarang() + " oleh " + p.getNamaPeminjam() + "?",
                "Konfirmasi Persetujuan",
                JOptionPane.YES_NO_OPTION);

        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            Peminjaman.setujui(p.getIdPeminjaman(), pjNim);
            JOptionPane.showMessageDialog(this, "Pengajuan peminjaman disetujui.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal menyetujui peminjaman.", e);
        }
    }

    private void tolakPeminjaman() {
        Peminjaman p = ambilBarisTerpilih();
        if (p == null) {
            return;
        }

        if (!"Diajukan".equals(p.getStatus())) {
            JOptionPane.showMessageDialog(this,
                    "Hanya pengajuan berstatus 'Diajukan' yang dapat ditolak.");
            return;
        }

        JTextArea txtAlasan = new JTextArea(4, 28);
        txtAlasan.setLineWrap(true);
        txtAlasan.setWrapStyleWord(true);

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JLabel("Alasan penolakan untuk " + p.getNamaPeminjam() + ":"), BorderLayout.NORTH);
        panel.add(new JScrollPane(txtAlasan), BorderLayout.CENTER);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Tolak Peminjaman",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }

        String alasan = txtAlasan.getText().trim();
        if (alasan.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Alasan penolakan wajib diisi.");
            return;
        }

        try {
            Peminjaman.tolak(p.getIdPeminjaman(), pjNim, alasan);
            JOptionPane.showMessageDialog(this, "Pengajuan peminjaman ditolak.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal menolak peminjaman.", e);
        }
    }

    private void catatPengambilan() {
        Peminjaman p = ambilBarisTerpilih();
        if (p == null) {
            return;
        }

        if (!"Disetujui".equals(p.getStatus())) {
            JOptionPane.showMessageDialog(this,
                    "Pengambilan hanya dapat dicatat untuk peminjaman berstatus 'Disetujui'.");
            return;
        }

        JTextField txtTanggal = new JTextField(LocalDate.now().toString());
        JTextField txtFoto = new JTextField(20);
        JButton btnPilihFoto = new JButton("Pilih...");
        btnPilihFoto.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar (JPG/PNG)", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                txtFoto.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        JPanel panelFoto = new JPanel(new BorderLayout(4, 0));
        panelFoto.add(txtFoto, BorderLayout.CENTER);
        panelFoto.add(btnPilihFoto, BorderLayout.EAST);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Tanggal Pengambilan (YYYY-MM-DD)"));
        form.add(txtTanggal);
        form.add(new JLabel("Path / Foto Pengambilan"));
        form.add(panelFoto);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                form,
                "Catat Pengambilan Barang",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }

        String tglStr = txtTanggal.getText().trim();
        String fotoPath = txtFoto.getText().trim();
        if (tglStr.isEmpty() || fotoPath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tanggal dan foto pengambilan wajib diisi.");
            return;
        }

        Date tanggal;
        try {
            tanggal = Date.valueOf(tglStr);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Format tanggal harus YYYY-MM-DD.");
            return;
        }

        try {
            Peminjaman.catatPengambilan(p.getIdPeminjaman(), pjNim, tanggal, fotoPath);
            JOptionPane.showMessageDialog(this,
                    "Pengambilan barang dicatat. Status menjadi Dipinjam.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal mencatat pengambilan barang.", e);
        }
    }

    private void tampilkanError(String pesan, SQLException e) {
        String detail = e.getMessage() == null ? "" : e.getMessage();
        JOptionPane.showMessageDialog(
                this,
                pesan + "\n" + detail,
                "Kesalahan",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Kelola Peminjaman");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(950, 560);
        frame.setContentPane(new FormKelolaPeminjaman("2441720001", 1));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
