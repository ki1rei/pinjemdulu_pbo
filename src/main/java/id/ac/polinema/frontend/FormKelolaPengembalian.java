package id.ac.polinema.frontend;

import id.ac.polinema.backend.KelolaPengembalianDAO;
import id.ac.polinema.backend.KelolaPengembalianDAO.Data;
import id.ac.polinema.backend.KelolaPengembalianDAO.Status;
import java.awt.BorderLayout;
import javax.swing.table.TableCellRenderer;
import javax.swing.JTextArea;
import java.util.function.IntConsumer;
import java.awt.event.MouseEvent;
import java.awt.event.MouseAdapter;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Kelola Pengembalian (khusus Penanggung Jawab). Kolom tabel mengikuti versi web:
 * No, Nama Peminjam, Barang Dipinjam, Tanggal Mulai, Tanggal Selesai, Tanggal Kembali, Status, Aksi.
 */
public class FormKelolaPengembalian extends JPanel {
    private static final int KOLOM_AKSI = 7;

    private final String pjNim;
    private final int idOrganisasi;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JTextField txtCari;

    private final Filter filter = new Filter();
    private List<Data> daftar = new ArrayList<>();

    public FormKelolaPengembalian(String pjNim, int idOrganisasi) {
        this.pjNim = pjNim;
        this.idOrganisasi = idOrganisasi;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel panelAtas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelAtas.add(new JLabel("Kelola Pengembalian"));
        panelAtas.add(new JLabel("Cari:"));

        txtCari = new JTextField(18);
        panelAtas.add(txtCari);

        JButton btnCari = new JButton("Cari");
        JButton btnRefresh = new JButton("Refresh");
        JButton btnFilter = new JButton("Filter");
        panelAtas.add(btnCari);
        panelAtas.add(filter.buatComboStatus(this::loadData));
        panelAtas.add(btnFilter);
        panelAtas.add(btnRefresh);
        add(panelAtas, BorderLayout.NORTH);

        model = new DefaultTableModel(
                new String[]{
                    "No", "Nama Peminjam", "Barang Dipinjam", "Tanggal Mulai",
                    "Tanggal Selesai", "Tanggal Kembali", "Status", "Aksi"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabel = new JTable(model);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setRowHeight(26);
        pasangKolomAksi(tabel, KOLOM_AKSI, baris -> lihatDetail(baris));
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        JPanel panelBawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnDetail = new JButton("Detail");
        JButton btnSetujui = new JButton("Setujui");
        JButton btnTolak = new JButton("Tolak");
        JButton btnCatat = new JButton("Catat Pengembalian");
        panelBawah.add(btnDetail);
        panelBawah.add(btnSetujui);
        panelBawah.add(btnTolak);
        panelBawah.add(btnCatat);
        add(panelBawah, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> loadData());
        txtCari.addActionListener(e -> loadData());
        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            filter.reset();
            loadData();
        });
        btnFilter.addActionListener(e -> {
            if (filter.tampilkanDialog(this)) {
                loadData();
            }
        });
        btnDetail.addActionListener(e -> lihatDetail(tabel.getSelectedRow()));
        btnSetujui.addActionListener(e -> setujui());
        btnTolak.addActionListener(e -> tolak());
        btnCatat.addActionListener(e -> catatPengembalian());

        loadData();
    }

    /** Dipanggil FormUtama setiap halaman dibuka kembali agar data selalu terbaru. */
    public void refreshData() {
        loadData();
    }

    /** Selalu dari database (v_pengembalian_detail) agar isi tabel sama dengan data di web. */
    private List<Data> ambilSumber() {
        try {
            return KelolaPengembalianDAO.cariSemua(idOrganisasi, null);
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data pengembalian.", e);
            return new ArrayList<>();
        }
    }

    private void loadData() {
        model.setRowCount(0);
        String kata = txtCari.getText() == null ? "" : txtCari.getText().trim().toLowerCase();
        daftar = new ArrayList<>();
        for (Data d : ambilSumber()) {
            if (filter.lolos(d) && (kata.isEmpty() || cocok(d, kata))) {
                daftar.add(d);
            }
        }

        int no = 1;
        for (Data d : daftar) {
            model.addRow(new Object[]{
                no++,
                d.namaPeminjam(),
                d.namaBarang() + " (" + d.jumlahUnit() + " unit)",
                d.tanggalMulai(),
                d.tanggalSelesai(),
                tgl(d.tanggalDikembalikan()),
                d.status().label,
                "Detail"
            });
        }
    }

    private boolean cocok(Data d, String kata) {
        return (d.namaBarang() != null && d.namaBarang().toLowerCase().contains(kata))
                || (d.namaPeminjam() != null && d.namaPeminjam().toLowerCase().contains(kata))
                || (d.nimPeminjam() != null && d.nimPeminjam().toLowerCase().contains(kata));
    }

    private void lihatDetail(int baris) {
        if (baris < 0 || baris >= daftar.size()) {
            JOptionPane.showMessageDialog(this, "Pilih data pengembalian terlebih dahulu.");
            return;
        }
        tampilkanDetail(this, daftar.get(baris));
    }

    /** Pilih baris berstatus Menunggu; null (dengan pesan) jika belum dipilih / sudah diproses. */
    private Data pilihanMenunggu() {
        int baris = tabel.getSelectedRow();
        if (baris < 0 || baris >= daftar.size()) {
            JOptionPane.showMessageDialog(this, "Pilih data pengembalian terlebih dahulu.");
            return null;
        }
        Data d = daftar.get(baris);
        if (d.idPengembalian() == null) {
            JOptionPane.showMessageDialog(this,
                    "Peminjam belum mengajukan pengembalian untuk barang ini.\n"
                    + "Jika barang sudah kembali, gunakan tombol 'Catat Pengembalian'.");
            return null;
        }
        if (d.status() != Status.MENUNGGU) {
            JOptionPane.showMessageDialog(this,
                    "Hanya pengembalian berstatus 'Menunggu' yang dapat diproses.");
            return null;
        }
        return d;
    }

    private void setujui() {
        Data d = pilihanMenunggu();
        if (d == null) {
            return;
        }
        JTextField txtTanggal = new JTextField(LocalDate.now().toString());
        JComboBox<String> cmbKondisi = new JComboBox<>(new String[]{"Baik", "Rusak"});
        JTextField txtSanksi = new JTextField();
        JTextField txtFoto = new JTextField();

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Barang"));
        form.add(new JLabel(d.namaBarang() + " (" + d.jumlahUnit() + " unit)"));
        form.add(new JLabel("Tanggal Kembali (YYYY-MM-DD)"));
        form.add(txtTanggal);
        form.add(new JLabel("Kondisi Barang"));
        form.add(cmbKondisi);
        form.add(new JLabel("Sanksi (opsional)"));
        form.add(txtSanksi);
        form.add(new JLabel("Path foto kondisi (opsional)"));
        form.add(txtFoto);

        while (true) {
            int hasil = JOptionPane.showConfirmDialog(this, form, "Setujui Pengembalian",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (hasil != JOptionPane.OK_OPTION) {
                return;
            }
            LocalDate tgl;
            try {
                tgl = LocalDate.parse(txtTanggal.getText().trim());
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this, "Format tanggal harus YYYY-MM-DD.");
                continue;
            }
            try {
                String foto = txtFoto.getText().isBlank() ? null : txtFoto.getText().trim();
                KelolaPengembalianDAO.setujui(d.idPengembalian(), pjNim, d.jumlahUnit(),
                        java.sql.Date.valueOf(tgl), (String) cmbKondisi.getSelectedItem(),
                        foto, txtSanksi.getText());
                JOptionPane.showMessageDialog(this, "Pengembalian disetujui (status: Dikembalikan).");
                loadData();
            } catch (SQLException e) {
                tampilkanError("Gagal menyetujui pengembalian.", e);
            }
            return;
        }
    }

    /**
     * Catat Pengembalian (padanan "Catat Pengambilan" di Kelola Peminjaman): PJ mencatat
     * barang yang benar-benar sudah kembali. Berlaku untuk baris berstatus Menunggu
     * (diajukan peminjam), Dipinjam maupun Terlambat (belum diajukan, PJ mencatat langsung).
     */
    private void catatPengembalian() {
        int baris = tabel.getSelectedRow();
        if (baris < 0 || baris >= daftar.size()) {
            JOptionPane.showMessageDialog(this, "Pilih data pengembalian terlebih dahulu.");
            return;
        }
        Data d = daftar.get(baris);
        if (d.status() != Status.MENUNGGU && d.status() != Status.TERLAMBAT
                && d.status() != Status.DIPINJAM) {
            JOptionPane.showMessageDialog(this,
                    "Pengembalian hanya dapat dicatat untuk status 'Dipinjam', 'Menunggu' atau 'Terlambat'.");
            return;
        }

        JTextField txtTanggal = new JTextField(LocalDate.now().toString());
        JComboBox<String> cmbKondisi = new JComboBox<>(new String[]{"Baik", "Rusak"});
        JTextField txtSanksi = new JTextField();
        JTextField txtFoto = new JTextField(20);
        JButton btnPilihFoto = new JButton("Pilih...");
        btnPilihFoto.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar (JPG/PNG)", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                java.io.File file = chooser.getSelectedFile();
                if (file.length() > 2L * 1024 * 1024) {
                    JOptionPane.showMessageDialog(this, "Ukuran foto maksimal 2 MB.");
                    return;
                }
                txtFoto.setText(file.getAbsolutePath());
            }
        });
        JPanel panelFoto = new JPanel(new BorderLayout(4, 0));
        panelFoto.add(txtFoto, BorderLayout.CENTER);
        panelFoto.add(btnPilihFoto, BorderLayout.EAST);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Barang"));
        form.add(new JLabel(d.namaBarang() + " (" + d.jumlahUnit() + " unit)"));
        form.add(new JLabel("Peminjam"));
        form.add(new JLabel(d.namaPeminjam() + " (" + d.nimPeminjam() + ")"));
        form.add(new JLabel("Tanggal Pengembalian (YYYY-MM-DD)"));
        form.add(txtTanggal);
        form.add(new JLabel("Kondisi Barang"));
        form.add(cmbKondisi);
        form.add(new JLabel("Path / Foto Kondisi (opsional)"));
        form.add(panelFoto);
        form.add(new JLabel("Sanksi (opsional)"));
        form.add(txtSanksi);

        while (true) {
            int hasil = JOptionPane.showConfirmDialog(this, form, "Catat Pengembalian Barang",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (hasil != JOptionPane.OK_OPTION) {
                return;
            }
            LocalDate tgl;
            try {
                tgl = LocalDate.parse(txtTanggal.getText().trim());
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this, "Format tanggal harus YYYY-MM-DD.");
                continue;
            }
            if (tgl.isBefore(d.tanggalMulai())) {
                JOptionPane.showMessageDialog(this,
                        "Tanggal pengembalian tidak boleh sebelum tanggal mulai (" + d.tanggalMulai() + ").");
                continue;
            }
            if (tgl.isAfter(LocalDate.now())) {
                JOptionPane.showMessageDialog(this, "Tanggal pengembalian tidak boleh di masa depan.");
                continue;
            }
            try {
                Integer idPengembalian = d.idPengembalian();
                if (idPengembalian == null) {
                    int baru = KelolaPengembalianDAO.ajukan(d.idPeminjaman(), d.nimPeminjam());
                    idPengembalian = baru > 0 ? baru : cariIdPengembalian(d.idPeminjaman());
                    if (idPengembalian == null) {
                        throw new SQLException("Data pengembalian baru tidak ditemukan.");
                    }
                }
                String foto = txtFoto.getText().isBlank() ? null : txtFoto.getText().trim();
                KelolaPengembalianDAO.setujui(idPengembalian, pjNim, d.jumlahUnit(),
                        java.sql.Date.valueOf(tgl), (String) cmbKondisi.getSelectedItem(),
                        foto, txtSanksi.getText());
                JOptionPane.showMessageDialog(this,
                        "Pengembalian dicatat. Status menjadi Dikembalikan.");
                loadData();
            } catch (SQLException e) {
                tampilkanError("Gagal mencatat pengembalian barang.", e);
            }
            return;
        }
    }

    /** Cadangan bila prosedur ajukan tidak mengembalikan id: cari baris pengembalian dari id peminjaman. */
    private Integer cariIdPengembalian(int idPeminjaman) throws SQLException {
        for (Data x : KelolaPengembalianDAO.cariSemua(idOrganisasi, null)) {
            if (x.idPeminjaman() == idPeminjaman && x.idPengembalian() != null) {
                return x.idPengembalian();
            }
        }
        return null;
    }

    private void tolak() {
        Data d = pilihanMenunggu();
        if (d == null) {
            return;
        }
        String alasan = JOptionPane.showInputDialog(this, "Alasan penolakan:", "Tolak Pengembalian",
                JOptionPane.PLAIN_MESSAGE);
        if (alasan == null) {
            return;
        }
        if (alasan.isBlank()) {
            JOptionPane.showMessageDialog(this, "Alasan penolakan wajib diisi.");
            return;
        }
        try {
            KelolaPengembalianDAO.tolak(d.idPengembalian(), pjNim, alasan.trim());
            JOptionPane.showMessageDialog(this, "Pengembalian ditolak.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal menolak pengembalian.", e);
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

    // ===== Komponen tampilan (tanggal, kolom aksi, detail, filter) =====

    private static String tgl(LocalDate d) {
        return d == null ? "-" : d.toString();
    }

    /** Kolom "Aksi": tampil sebagai tombol "Detail" dan membuka detail saat diklik. */
    private static void pasangKolomAksi(JTable tabel, int kolom, IntConsumer saatKlik) {
        TableCellRenderer renderer = (t, v, selected, focus, row, col) -> new JButton("Detail");
        tabel.getColumnModel().getColumn(kolom).setCellRenderer(renderer);
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int baris = tabel.rowAtPoint(e.getPoint());
                int col = tabel.columnAtPoint(e.getPoint());
                if (baris >= 0 && col == kolom) {
                    saatKlik.accept(baris);
                }
            }
        });
    }

    private static void tampilkanDetail(Component parent, Data d) {
        StringBuilder info = new StringBuilder();
        info.append("ID Peminjaman   : ").append(d.idPeminjaman()).append("\n");
        info.append("Barang          : ").append(d.namaBarang()).append(" (")
                .append(d.jumlahUnit()).append(" unit)\n");
        info.append("Peminjam        : ").append(d.namaPeminjam())
                .append(" (").append(d.nimPeminjam()).append(")\n");
        info.append("Rentang Pinjam  : ").append(d.tanggalMulai())
                .append(" s.d. ").append(d.tanggalSelesai()).append("\n");
        info.append("Tgl Diajukan    : ").append(tgl(d.tanggalDiajukan())).append("\n");
        info.append("Tgl Dikembalikan: ").append(tgl(d.tanggalDikembalikan())).append("\n");
        info.append("Status          : ").append(d.status().label).append("\n");
        if (d.kondisiKembali() != null) {
            info.append("Kondisi Kembali : ").append(d.kondisiKembali()).append("\n");
        }
        if (d.sanksi() != null && !d.sanksi().isEmpty()) {
            info.append("Sanksi          : ").append(d.sanksi()).append("\n");
        }
        if (d.namaPemroses() != null) {
            info.append("Diproses Oleh   : ").append(d.namaPemroses()).append("\n");
        }
        if (d.alasanPenolakan() != null && !d.alasanPenolakan().isEmpty()) {
            info.append("Alasan Tolak    : ").append(d.alasanPenolakan()).append("\n");
        }

        JTextArea area = new JTextArea(info.toString(), 11, 40);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(parent, new JScrollPane(area),
                "Detail Pengembalian", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Filter: status + rentang Tanggal Mulai (opsional). Diterapkan di sisi aplikasi. */
    private static final class Filter {
        Status status = null;      // null = semua status
        LocalDate dari = null;     // null = tanpa batas
        LocalDate sampai = null;

        private JComboBox<String> comboStatus;
        private boolean sedangSinkron;

        void reset() {
            status = null;
            dari = null;
            sampai = null;
            selaraskanCombo();
        }

        /** Combo filter cepat untuk status di toolbar; memanggil muat saat pilihan berubah. */
        JComboBox<String> buatComboStatus(Runnable muat) {
            String[] pilihan = new String[Status.values().length + 1];
            pilihan[0] = "Semua Status";
            for (int i = 0; i < Status.values().length; i++) {
                pilihan[i + 1] = Status.values()[i].label;
            }
            comboStatus = new JComboBox<>(pilihan);
            comboStatus.addActionListener(e -> {
                if (sedangSinkron) {
                    return;
                }
                int idx = comboStatus.getSelectedIndex();
                status = idx <= 0 ? null : Status.values()[idx - 1];
                muat.run();
            });
            return comboStatus;
        }

        private void selaraskanCombo() {
            if (comboStatus == null) {
                return;
            }
            sedangSinkron = true;
            comboStatus.setSelectedIndex(status == null ? 0 : status.ordinal() + 1);
            sedangSinkron = false;
        }

        boolean lolos(Data d) {
            if (status != null && d.status() != status) {
                return false;
            }
            if (dari != null && d.tanggalMulai().isBefore(dari)) {
                return false;
            }
            return sampai == null || !d.tanggalMulai().isAfter(sampai);
        }

        /** Menampilkan dialog filter. Mengembalikan true jika filter diubah (OK ditekan). */
        boolean tampilkanDialog(Component parent) {
            String[] pilihan = new String[Status.values().length + 1];
            pilihan[0] = "Semua";
            for (int i = 0; i < Status.values().length; i++) {
                pilihan[i + 1] = Status.values()[i].label;
            }
            JComboBox<String> cmbStatus = new JComboBox<>(pilihan);
            cmbStatus.setSelectedItem(status == null ? "Semua" : status.label);
            JTextField txtDari = new JTextField(dari == null ? "" : dari.toString());
            JTextField txtSampai = new JTextField(sampai == null ? "" : sampai.toString());

            JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
            form.add(new JLabel("Status Pengembalian"));
            form.add(cmbStatus);
            form.add(new JLabel("Tgl Mulai dari (YYYY-MM-DD)"));
            form.add(txtDari);
            form.add(new JLabel("Tgl Mulai sampai (YYYY-MM-DD)"));
            form.add(txtSampai);
            JPanel wrapper = new JPanel(new BorderLayout(0, 6));
            wrapper.add(form, BorderLayout.CENTER);
            wrapper.add(new JLabel("Kosongkan tanggal jika tidak ingin dibatasi."), BorderLayout.SOUTH);

            while (true) {
                int hasil = JOptionPane.showConfirmDialog(parent, wrapper, "Filter Pengembalian",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (hasil != JOptionPane.OK_OPTION) {
                    return false;
                }
                LocalDate d1;
                LocalDate d2;
                try {
                    d1 = txtDari.getText().isBlank() ? null : LocalDate.parse(txtDari.getText().trim());
                    d2 = txtSampai.getText().isBlank() ? null : LocalDate.parse(txtSampai.getText().trim());
                } catch (java.time.format.DateTimeParseException ex) {
                    JOptionPane.showMessageDialog(parent, "Format tanggal harus YYYY-MM-DD.");
                    continue;
                }
                if (d1 != null && d2 != null && d1.isAfter(d2)) {
                    JOptionPane.showMessageDialog(parent, "Tanggal 'dari' tidak boleh setelah 'sampai'.");
                    continue;
                }
                status = null;
                for (Status s : Status.values()) {
                    if (s.label.equals(cmbStatus.getSelectedItem())) {
                        status = s;
                    }
                }
                dari = d1;
                sampai = d2;
                selaraskanCombo();
                return true;
            }
        }
    }

    // Untuk pengujian form secara mandiri tanpa mengubah FormUtama.
    // Pemakaian: FormKelolaPengembalian [nimPJ] [idOrganisasi]  (default: 2441720001 dan 1)
    public static void main(String[] args) {
        String nim = args.length > 0 ? args[0] : "2441720001";
        int idOrganisasi = args.length > 1 ? Integer.parseInt(args[1]) : 1;
        JFrame frame = new JFrame("Kelola Pengembalian");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(950, 560);
        frame.setContentPane(new FormKelolaPengembalian(nim, idOrganisasi));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
