package id.ac.polinema.frontend;

import id.ac.polinema.backend.Peminjaman;
import id.ac.polinema.backend.Peminjaman.KatalogBarang;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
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
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Form Peminjaman (Pengajuan Saya > Peminjaman) dibuat sebagai JPanel
 * agar dapat ditampilkan di area konten FormUtama bersama sidebar.
 */
public class FormPeminjaman extends JPanel {
    private static final int KOLOM_AKSI = 8;

    private final String nimPeminjam;
    private final int idOrganisasi;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JTextField txtCari;

    private String filterStatus = "Semua";
    private List<Peminjaman> daftarPeminjaman = new ArrayList<>();

    public FormPeminjaman(String nimPeminjam, int idOrganisasi) {
        this(nimPeminjam, "", idOrganisasi, "");
    }

    public FormPeminjaman(String nimPeminjam, String namaPeminjam, int idOrganisasi, String namaOrganisasi) {
        this.nimPeminjam = nimPeminjam;
        this.idOrganisasi = idOrganisasi;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel panelAtas = new JPanel(new BorderLayout(8, 8));
        String infoAkun = (namaPeminjam == null || namaPeminjam.isBlank())
                ? "Peminjaman Saya (" + nimPeminjam + ")"
                : "Peminjaman Saya — " + namaPeminjam + " (" + nimPeminjam + " / " + namaOrganisasi + ")";
        panelAtas.add(new JLabel(infoAkun), BorderLayout.NORTH);

        JPanel panelToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelToolbar.add(new JLabel("Cari:"));

        txtCari = new JTextField(18);
        panelToolbar.add(txtCari);

        JButton btnCari = new JButton("Cari");
        JButton btnRefresh = new JButton("Refresh");
        JButton btnFilter = new JButton("Filter");
        JButton btnAjukan = new JButton("Ajukan Peminjaman");
        panelToolbar.add(btnCari);
        panelToolbar.add(btnRefresh);
        panelToolbar.add(btnFilter);
        panelToolbar.add(btnAjukan);
        panelAtas.add(panelToolbar, BorderLayout.CENTER);
        add(panelAtas, BorderLayout.NORTH);

        // Urutan kolom: No, Nama Barang, OKI Pemilik, Tanggal Diajukan,
        // Tanggal Mulai, Tanggal Selesai, Jumlah Unit, Status, Aksi.
        model = new DefaultTableModel(
                new String[]{
                    "No", "Nama Barang", "OKI Pemilik", "Tanggal Diajukan",
                    "Tanggal Mulai", "Tanggal Selesai", "Jumlah Unit", "Status", "Aksi"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == KOLOM_AKSI;
            }
        };

        tabel = new JTable(model);
        tabel.setRowHeight(28);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getColumnModel().getColumn(KOLOM_AKSI).setCellRenderer(new TombolAksiRenderer());
        tabel.getColumnModel().getColumn(KOLOM_AKSI).setCellEditor(new TombolDetailEditor());
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        btnCari.addActionListener(e -> loadData());
        txtCari.addActionListener(e -> loadData());
        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            filterStatus = "Semua";
            loadData();
        });
        btnFilter.addActionListener(e -> tampilkanFilter());
        btnAjukan.addActionListener(e -> ajukanPeminjaman());

        loadData();
    }

    public void refreshData() {
        loadData();
    }

    private void loadData() {
        model.setRowCount(0);
        if (nimPeminjam == null || nimPeminjam.isBlank()) {
            daftarPeminjaman = new ArrayList<>();
            return;
        }
        try {
            daftarPeminjaman = Peminjaman.ambilDaftarUntukPeminjam(
                    nimPeminjam, filterStatus, txtCari.getText());

            int no = 1;
            for (Peminjaman p : daftarPeminjaman) {
                model.addRow(new Object[]{
                    no++,
                    p.getNamaBarang(),
                    p.getOkiPemilik(),
                    p.getTanggalPengajuan(),
                    p.getTglMulai(),
                    p.getTglSelesai(),
                    p.getJumlahPinjam(),
                    p.getStatus(),
                    "Detail"
                });
            }
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data peminjaman.", e);
        }
    }

    private void tampilkanFilter() {
        JComboBox<String> cmbStatus = new JComboBox<>(new String[]{
            "Semua", "Diajukan", "Disetujui", "Dipinjam", "Ditolak"
        });
        cmbStatus.setSelectedItem(filterStatus);

        JPanel panelFilter = new JPanel(new GridLayout(0, 2, 8, 8));
        panelFilter.add(new JLabel("Status Peminjaman"));
        panelFilter.add(cmbStatus);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                panelFilter,
                "Filter Peminjaman",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil == JOptionPane.OK_OPTION) {
            filterStatus = cmbStatus.getSelectedItem().toString();
            loadData();
        }
    }

    private void ajukanPeminjaman() {
        List<KatalogBarang> katalog;
        try {
            katalog = Peminjaman.ambilKatalogUntukPeminjam(idOrganisasi);
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil katalog barang.", e);
            return;
        }

        if (katalog.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada barang dari OKI lain yang tersedia untuk dipinjam.");
            return;
        }

        JComboBox<KatalogBarang> cmbBarang = new JComboBox<>(katalog.toArray(new KatalogBarang[0]));
        JTextField txtJumlah = new JTextField("1");
        ((AbstractDocument) txtJumlah.getDocument()).setDocumentFilter(new FormLupaPassword.FilterAngka(3));

        JTextField txtMulai = new JTextField(LocalDate.now().plusDays(2).toString());
        ((AbstractDocument) txtMulai.getDocument()).setDocumentFilter(new FilterTanggal());

        JTextField txtSelesai = new JTextField(LocalDate.now().plusDays(3).toString());
        ((AbstractDocument) txtSelesai.getDocument()).setDocumentFilter(new FilterTanggal());

        JLabel lblPeringatanTgl = new JLabel(" ");
        lblPeringatanTgl.setForeground(Color.RED);
        pasangValidasiTanggal(txtMulai, txtSelesai, lblPeringatanTgl);

        JTextArea txtKeperluan = new JTextArea(3, 24);
        txtKeperluan.setLineWrap(true);
        txtKeperluan.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Pilih Barang (OKI Lain)"));
        form.add(cmbBarang);
        form.add(new JLabel("Jumlah Pinjam"));
        form.add(txtJumlah);
        form.add(new JLabel("Tanggal Mulai (YYYY-MM-DD)"));
        form.add(txtMulai);
        form.add(new JLabel("Tanggal Selesai (YYYY-MM-DD)"));
        form.add(txtSelesai);

        JPanel wrapper = new JPanel(new BorderLayout(8, 8));
        wrapper.add(form, BorderLayout.NORTH);
        JPanel panelKeperluan = new JPanel(new BorderLayout(4, 4));
        panelKeperluan.add(lblPeringatanTgl, BorderLayout.NORTH);
        JPanel panelIsiKeperluan = new JPanel(new BorderLayout(4, 4));
        panelIsiKeperluan.add(new JLabel("Keperluan Peminjaman"), BorderLayout.NORTH);
        panelIsiKeperluan.add(new JScrollPane(txtKeperluan), BorderLayout.CENTER);
        panelKeperluan.add(panelIsiKeperluan, BorderLayout.CENTER);
        wrapper.add(panelKeperluan, BorderLayout.CENTER);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                wrapper,
                "Ajukan Peminjaman Barang",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }

        KatalogBarang barang = (KatalogBarang) cmbBarang.getSelectedItem();
        if (barang == null) {
            return;
        }

        int jumlah;
        try {
            jumlah = Integer.parseInt(txtJumlah.getText().trim());
            if (jumlah <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Jumlah pinjam harus berupa angka lebih dari 0.");
            return;
        }

        Date tglMulai = parseTanggalKetat(txtMulai.getText());
        Date tglSelesai = parseTanggalKetat(txtSelesai.getText());
        if (tglMulai == null || tglSelesai == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Format tanggal tidak valid! Gunakan format YYYY-MM-DD (contoh: 2026-12-11).",
                    "Peringatan Tanggal",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        String keperluan = txtKeperluan.getText().trim();
        if (keperluan.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Keperluan peminjaman wajib diisi.");
            return;
        }

        try {
            Peminjaman.ajukan(nimPeminjam, barang.idInventaris(), jumlah, tglMulai, tglSelesai, keperluan);
            JOptionPane.showMessageDialog(this, "Pengajuan peminjaman berhasil dikirim.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal mengajukan peminjaman.", e);
        }
    }

    private void lihatDetailBaris(int baris) {
        if (baris < 0 || baris >= daftarPeminjaman.size()) {
            JOptionPane.showMessageDialog(this, "Pilih data peminjaman terlebih dahulu.");
            return;
        }
        Peminjaman p = daftarPeminjaman.get(baris);

        StringBuilder info = new StringBuilder();
        info.append("ID Peminjaman : ").append(p.getIdPeminjaman()).append("\n");
        info.append("Barang        : ").append(p.getNamaBarang()).append(" (")
                .append(p.getJumlahPinjam()).append(" unit)\n");
        info.append("OKI Pemilik   : ").append(p.getOkiPemilik()).append("\n");
        info.append("Tgl Pengajuan : ").append(p.getTanggalPengajuan()).append("\n");
        info.append("Rentang Pinjam: ").append(p.getTglMulai())
                .append(" s.d. ").append(p.getTglSelesai()).append("\n");
        info.append("Keperluan     : ").append(p.getKeperluan()).append("\n");
        info.append("Status        : ").append(p.getStatus()).append("\n");
        if (p.getTanggalPengambilan() != null) {
            info.append("Tgl Pengambilan: ").append(p.getTanggalPengambilan()).append("\n");
        }
        if (p.getNamaPemroses() != null) {
            info.append("Diproses Oleh : ").append(p.getNamaPemroses()).append("\n");
        }
        if (p.getAlasanPenolakan() != null && !p.getAlasanPenolakan().isEmpty()) {
            info.append("Alasan Tolak  : ").append(p.getAlasanPenolakan()).append("\n");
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

    private static final DateTimeFormatter FORMAT_TANGGAL =
            DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT);

    /** Mem-parsing tanggal YYYY-M-D atau YYYY-MM-DD (mis. 2026-12-1 otomatis jadi 2026-12-01). */
    static Date parseTanggalKetat(String teks) {
        if (teks == null) {
            return null;
        }
        String bersih = teks.trim();
        if (!bersih.matches("\\d{4}-\\d{1,2}-\\d{1,2}")) {
            return null;
        }
        try {
            return Date.valueOf(LocalDate.parse(bersih, FORMAT_TANGGAL));
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    /** Menampilkan peringatan langsung di label jika format tanggal salah, dan merapikan 1 jadi 01 saat keluar fokus. */
    static void pasangValidasiTanggal(JTextField f1, JTextField f2, JLabel lblPeringatan) {
        pasangValidasiTanggal(f1, f2, lblPeringatan, false);
    }

    static void pasangValidasiTanggal(
            JTextField f1, JTextField f2, JLabel lblPeringatan, boolean bolehKosong) {
        DocumentListener dl = new DocumentListener() {
            private boolean fieldValid(JTextField f) {
                String teks = f.getText().trim();
                return (bolehKosong && teks.isEmpty()) || parseTanggalKetat(teks) != null;
            }

            private void cek() {
                boolean valid1 = fieldValid(f1);
                boolean valid2 = f2 == null || fieldValid(f2);
                if (!valid1 || !valid2) {
                    lblPeringatan.setText("Format tanggal harus YYYY-MM-DD (contoh: 2026-12-11)");
                } else {
                    lblPeringatan.setText(" ");
                }
            }
            @Override public void insertUpdate(DocumentEvent e) { cek(); }
            @Override public void removeUpdate(DocumentEvent e) { cek(); }
            @Override public void changedUpdate(DocumentEvent e) { cek(); }
        };
        java.awt.event.FocusAdapter rapikanSaatKeluar = new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (e.getSource() instanceof JTextField tf) {
                    Date d = parseTanggalKetat(tf.getText());
                    if (d != null) {
                        tf.setText(d.toString());
                    }
                }
            }
        };
        f1.getDocument().addDocumentListener(dl);
        f1.addFocusListener(rapikanSaatKeluar);
        if (f2 != null) {
            f2.getDocument().addDocumentListener(dl);
            f2.addFocusListener(rapikanSaatKeluar);
        }
    }

    /** Hanya menerima angka dan tanda hubung '-' untuk format tanggal YYYY-MM-DD. */
    static class FilterTanggal extends DocumentFilter {
        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
                throws BadLocationException {
            replace(fb, offset, 0, text, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            String bersih = text == null ? "" : text.replaceAll("[^0-9-]", "");
            int sisa = 10 - (fb.getDocument().getLength() - length);
            if (bersih.length() > sisa) {
                bersih = bersih.substring(0, Math.max(sisa, 0));
            }
            super.replace(fb, offset, length, bersih, attrs);
        }
    }

    static class TombolAksiRenderer extends JButton implements TableCellRenderer {
        TombolAksiRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            setText(value == null ? "Detail" : value.toString());
            return this;
        }
    }

    private class TombolDetailEditor extends DefaultCellEditor {
        private final JButton tombol = new JButton("Detail");
        private int barisSaatIni = -1;

        TombolDetailEditor() {
            super(new JCheckBox());
            tombol.addActionListener(e -> {
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> lihatDetailBaris(barisSaatIni));
            });
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected, int row, int column) {
            barisSaatIni = row;
            tombol.setText(value == null ? "Detail" : value.toString());
            return tombol;
        }

        @Override
        public Object getCellEditorValue() {
            return "Detail";
        }
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Peminjaman Saya");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(950, 560);
        frame.setContentPane(new FormPeminjaman("2441720013", 2));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
