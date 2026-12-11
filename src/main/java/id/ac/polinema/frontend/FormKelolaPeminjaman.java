package id.ac.polinema.frontend;

import id.ac.polinema.backend.Peminjaman;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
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
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.AbstractDocument;

/**
 * Form Kelola Peminjaman dibuat sebagai JPanel agar dapat ditampilkan
 * di area konten FormUtama bersama sidebar (selaras dengan FormKelolaPengguna).
 */
public class FormKelolaPeminjaman extends JPanel {
    private static final int KOLOM_AKSI = 9;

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
        // Tanggal Mulai, Tanggal Pengambilan, Tanggal Selesai, Jumlah Unit, Status, Aksi.
        model = new DefaultTableModel(
                new String[]{
                    "No", "Nama Peminjam", "OKI Peminjam", "Barang Dipinjam",
                    "Tanggal Mulai", "Tanggal Pengambilan", "Tanggal Selesai",
                    "Jumlah Unit", "Status", "Aksi"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == KOLOM_AKSI;
            }
        };

        tabel = new JTable(model);
        tabel.setRowHeight(28);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getColumnModel().getColumn(KOLOM_AKSI).setCellRenderer(new FormPeminjaman.TombolAksiRenderer());
        tabel.getColumnModel().getColumn(KOLOM_AKSI).setCellEditor(new TombolAksiEditor());
        add(new JScrollPane(tabel), BorderLayout.CENTER);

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

        loadData();
    }

    public void refreshData() {
        loadData();
    }

    private void loadData() {
        model.setRowCount(0);
        if (idOrganisasi <= 0 || pjNim == null || pjNim.isBlank()) {
            daftarPeminjaman = new ArrayList<>();
            return;
        }

        Date tgl = null;
        if (!filterTanggal.isEmpty()) {
            tgl = FormPeminjaman.parseTanggalKetat(filterTanggal);
            if (tgl == null) {
                JOptionPane.showMessageDialog(
                        this,
                        "Format tanggal filter tidak valid! Gunakan YYYY-MM-DD (contoh: 2026-12-11).",
                        "Peringatan Tanggal",
                        JOptionPane.WARNING_MESSAGE);
                filterTanggal = "";
                return;
            }
        }

        try {
            daftarPeminjaman = Peminjaman.ambilDaftarUntukPj(
                    pjNim, idOrganisasi, filterOki, tgl, filterStatus, txtCari.getText());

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
                    p.getStatus(),
                    "Aksi"
                });
            }
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data peminjaman.", e);
        }
    }

    private void tampilkanFilter() {
        String[] daftarOki;
        try {
            daftarOki = Peminjaman.ambilDaftarOkiKecuali(idOrganisasi).toArray(new String[0]);
        } catch (SQLException e) {
            daftarOki = new String[]{"Semua"};
        }

        JComboBox<String> cmbOki = new JComboBox<>(daftarOki);
        cmbOki.setSelectedItem(filterOki);

        JTextField txtTanggal = new JTextField(filterTanggal);
        ((AbstractDocument) txtTanggal.getDocument()).setDocumentFilter(new FormPeminjaman.FilterTanggal());

        JLabel lblPeringatanTgl = new JLabel(" ");
        lblPeringatanTgl.setForeground(Color.RED);
        FormPeminjaman.pasangValidasiTanggal(txtTanggal, null, lblPeringatanTgl, true);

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

        JPanel wrapper = new JPanel(new BorderLayout(8, 8));
        wrapper.add(panelFilter, BorderLayout.CENTER);
        wrapper.add(lblPeringatanTgl, BorderLayout.SOUTH);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                wrapper,
                "Filter Kelola Peminjaman",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil == JOptionPane.OK_OPTION) {
            filterOki = cmbOki.getSelectedItem().toString();
            String rawTanggal = txtTanggal.getText().trim();
            if (!rawTanggal.isEmpty()) {
                Date parsed = FormPeminjaman.parseTanggalKetat(rawTanggal);
                filterTanggal = parsed != null ? parsed.toString() : rawTanggal;
            } else {
                filterTanggal = "";
            }
            filterStatus = cmbStatus.getSelectedItem().toString();
            loadData();
        }
    }

    private void bukaAksiBaris(int baris) {
        if (baris < 0 || baris >= daftarPeminjaman.size()) {
            return;
        }
        Peminjaman p = daftarPeminjaman.get(baris);
        List<String> opsi = new ArrayList<>();
        opsi.add("Detail");
        if ("Diajukan".equals(p.getStatus())) {
            opsi.add("Setujui");
            opsi.add("Tolak");
        } else if ("Disetujui".equals(p.getStatus())) {
            opsi.add("Catat Pengambilan");
        }

        if (opsi.size() == 1) {
            lihatDetail(p);
            return;
        }

        int pilihan = JOptionPane.showOptionDialog(
                this,
                "Pilih aksi untuk peminjaman " + p.getNamaBarang() + " (" + p.getNamaPeminjam() + "):",
                "Aksi Peminjaman",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                opsi.toArray(new String[0]),
                opsi.get(0));

        if (pilihan < 0 || pilihan >= opsi.size()) {
            return;
        }
        switch (opsi.get(pilihan)) {
            case "Detail" -> lihatDetail(p);
            case "Setujui" -> setujuiPeminjaman(p);
            case "Tolak" -> tolakPeminjaman(p);
            case "Catat Pengambilan" -> catatPengambilan(p);
        }
    }

    private void lihatDetail(Peminjaman p) {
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

    private void setujuiPeminjaman(Peminjaman p) {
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

    private void tolakPeminjaman(Peminjaman p) {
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

    private void catatPengambilan(Peminjaman p) {
        if (p == null) {
            return;
        }

        if (!"Disetujui".equals(p.getStatus())) {
            JOptionPane.showMessageDialog(this,
                    "Pengambilan hanya dapat dicatat untuk peminjaman berstatus 'Disetujui'.");
            return;
        }

        JTextField txtTanggal = new JTextField(LocalDate.now().toString());
        ((AbstractDocument) txtTanggal.getDocument()).setDocumentFilter(new FormPeminjaman.FilterTanggal());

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

        Date tanggal = FormPeminjaman.parseTanggalKetat(tglStr);
        if (tanggal == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Format tanggal pengambilan tidak valid! Gunakan YYYY-MM-DD (contoh: 2026-12-11).",
                    "Peringatan Tanggal",
                    JOptionPane.WARNING_MESSAGE);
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
        String detail = "P0001".equals(e.getSQLState()) && e.getMessage() != null
                ? e.getMessage().split("\n")[0].replace("ERROR: ", "")
                : (e.getMessage() == null ? "" : e.getMessage());
        JOptionPane.showMessageDialog(
                this,
                pesan + "\n" + detail,
                "Kesalahan",
                JOptionPane.ERROR_MESSAGE);
    }

    private class TombolAksiEditor extends DefaultCellEditor {
        private final JButton tombol = new JButton("Aksi");
        private int barisSaatIni = -1;

        TombolAksiEditor() {
            super(new JCheckBox());
            tombol.addActionListener(e -> {
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> bukaAksiBaris(barisSaatIni));
            });
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected, int row, int column) {
            barisSaatIni = row;
            tombol.setText(value == null ? "Aksi" : value.toString());
            return tombol;
        }

        @Override
        public Object getCellEditorValue() {
            return "Aksi";
        }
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
