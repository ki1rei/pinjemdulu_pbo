package id.ac.polinema.frontend;

import id.ac.polinema.backend.KelolaPengembalianDAO;
import id.ac.polinema.backend.KelolaPengembalianDAO.Data;
import id.ac.polinema.backend.Peminjaman;
import id.ac.polinema.backend.KelolaPengembalianDAO.Status;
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
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

public class FormKelolaPengembalian extends JPanel {
    private final String pjNim;
    private final int idOrganisasi;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JTextField txtCari;

    private Status filterStatus = null; // null = semua status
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
        JButton btnTambah = new JButton("Tambah Data");
        panelAtas.add(btnCari);
        panelAtas.add(btnRefresh);
        panelAtas.add(btnFilter);
        panelAtas.add(btnTambah);
        add(panelAtas, BorderLayout.NORTH);

        model = new DefaultTableModel(
                new String[]{
                    "No", "Nama Barang", "Peminjam", "NIM", "Jumlah",
                    "Tgl Mulai", "Tgl Selesai", "Tgl Dikembalikan", "Status"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabel = new JTable(model);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        JPanel panelBawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnDetail = new JButton("Detail");
        JButton btnDikembalikan = new JButton("Dikembalikan");
        JButton btnTolak = new JButton("Tolak");
        panelBawah.add(btnDetail);
        panelBawah.add(btnDikembalikan);
        panelBawah.add(btnTolak);
        add(panelBawah, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> loadData());
        txtCari.addActionListener(e -> loadData());
        btnRefresh.addActionListener(e -> {
            txtCari.setText("");
            filterStatus = null;
            loadData();
        });
        btnFilter.addActionListener(e -> tampilkanFilter());
        btnTambah.addActionListener(e -> tambahData());
        btnDetail.addActionListener(e -> lihatDetail());
        btnDikembalikan.addActionListener(e -> catatDikembalikan());
        btnTolak.addActionListener(e -> tolakPengembalian());

        loadData();
    }

    /** Dipanggil FormUtama setiap halaman dibuka kembali agar data selalu terbaru. */
    public void refreshData() {
        loadData();
    }

    private void loadData() {
        model.setRowCount(0);
        try {
            String kata = txtCari.getText() == null ? "" : txtCari.getText().trim().toLowerCase();
            daftar = new ArrayList<>();
            for (Data d : KelolaPengembalianDAO.cariSemua(idOrganisasi, filterStatus)) {
                if (kata.isEmpty() || cocok(d, kata)) {
                    daftar.add(d);
                }
            }

            int no = 1;
            for (Data d : daftar) {
                model.addRow(new Object[]{
                    no++,
                    d.namaBarang(),
                    d.namaPeminjam(),
                    d.nimPeminjam(),
                    d.jumlahUnit(),
                    d.tanggalMulai(),
                    d.tanggalSelesai(),
                    d.tanggalDikembalikan() == null ? "-" : d.tanggalDikembalikan(),
                    d.status().label
                });
            }
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data pengembalian.", e);
        }
    }

    private boolean cocok(Data d, String kata) {
        return (d.namaBarang() != null && d.namaBarang().toLowerCase().contains(kata))
                || (d.namaPeminjam() != null && d.namaPeminjam().toLowerCase().contains(kata))
                || (d.nimPeminjam() != null && d.nimPeminjam().toLowerCase().contains(kata));
    }

    private void tampilkanFilter() {
        String[] pilihan = new String[Status.values().length + 1];
        pilihan[0] = "Semua";
        for (int i = 0; i < Status.values().length; i++) {
            pilihan[i + 1] = Status.values()[i].label;
        }
        JComboBox<String> cmbStatus = new JComboBox<>(pilihan);
        cmbStatus.setSelectedItem(filterStatus == null ? "Semua" : filterStatus.label);

        JPanel panelFilter = new JPanel(new GridLayout(0, 2, 8, 8));
        panelFilter.add(new JLabel("Status Pengembalian"));
        panelFilter.add(cmbStatus);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                panelFilter,
                "Filter Kelola Pengembalian",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil == JOptionPane.OK_OPTION) {
            filterStatus = null;
            for (Status s : Status.values()) {
                if (s.label.equals(cmbStatus.getSelectedItem())) {
                    filterStatus = s;
                }
            }
            loadData();
        }
    }

    private Data ambilBarisTerpilih() {
        int baris = tabel.getSelectedRow();
        if (baris == -1 || baris >= daftar.size()) {
            JOptionPane.showMessageDialog(this, "Pilih data pengembalian terlebih dahulu.");
            return null;
        }
        return daftar.get(baris);
    }

    /** Tambah data: ajukan pengembalian untuk peminjaman yang masih berstatus Dipinjam. */
    private void tambahData() {
        List<Peminjaman> dipinjam;
        try {
            dipinjam = Peminjaman.ambilDaftarUntukPj(idOrganisasi, "Dipinjam", "");
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil daftar peminjaman yang sedang dipinjam.", e);
            return;
        }

        if (dipinjam.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada peminjaman berstatus 'Dipinjam' yang dapat dicatat pengembaliannya.");
            return;
        }

        JComboBox<String> cmbPeminjaman = new JComboBox<>();
        for (Peminjaman p : dipinjam) {
            cmbPeminjaman.addItem("#" + p.getIdPeminjaman() + " - " + p.getNamaBarang()
                    + " (" + p.getJumlahPinjam() + " unit) - " + p.getNamaPeminjam()
                    + " - s.d. " + p.getTglSelesai());
        }

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Pilih peminjaman yang dikembalikan:"));
        form.add(cmbPeminjaman);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                form,
                "Tambah Data Pengembalian",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION || cmbPeminjaman.getSelectedIndex() < 0) {
            return;
        }

        Peminjaman p = dipinjam.get(cmbPeminjaman.getSelectedIndex());
        try {
            KelolaPengembalianDAO.ajukan(p.getIdPeminjaman(), p.getNimPeminjam());
            JOptionPane.showMessageDialog(this,
                    "Data pengembalian ditambahkan dengan status Menunggu.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal menambah data pengembalian.", e);
        }
    }

    private void lihatDetail() {
        Data d = ambilBarisTerpilih();
        if (d == null) {
            return;
        }

        StringBuilder info = new StringBuilder();
        info.append("ID Peminjaman  : ").append(d.idPeminjaman()).append("\n");
        info.append("Barang         : ").append(d.namaBarang()).append(" (")
                .append(d.jumlahUnit()).append(" unit)\n");
        info.append("Peminjam       : ").append(d.namaPeminjam())
                .append(" (").append(d.nimPeminjam()).append(")\n");
        info.append("Rentang Pinjam : ").append(d.tanggalMulai())
                .append(" s.d. ").append(d.tanggalSelesai()).append("\n");
        info.append("Tgl Diajukan   : ").append(d.tanggalDiajukan() == null ? "-" : d.tanggalDiajukan()).append("\n");
        info.append("Tgl Dikembalikan: ").append(d.tanggalDikembalikan() == null ? "-" : d.tanggalDikembalikan()).append("\n");
        info.append("Status         : ").append(d.status().label).append("\n");
        if (d.kondisiKembali() != null) {
            info.append("Kondisi Kembali: ").append(d.kondisiKembali()).append("\n");
        }
        if (d.sanksi() != null && !d.sanksi().isEmpty()) {
            info.append("Sanksi         : ").append(d.sanksi()).append("\n");
        }
        if (d.namaPemroses() != null) {
            info.append("Diproses Oleh  : ").append(d.namaPemroses()).append("\n");
        }
        if (d.alasanPenolakan() != null && !d.alasanPenolakan().isEmpty()) {
            info.append("Alasan Tolak   : ").append(d.alasanPenolakan()).append("\n");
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

    /** Dikembalikan: PJ menyetujui pengembalian (Menunggu; Terlambat/Ditolak diajukan dulu secara otomatis). */
    private void catatDikembalikan() {
        Data d = ambilBarisTerpilih();
        if (d == null) {
            return;
        }

        if (d.status() == Status.DIKEMBALIKAN) {
            JOptionPane.showMessageDialog(this,
                    "Barang ini sudah tercatat dikembalikan.");
            return;
        }

        JComboBox<String> cmbKondisi = new JComboBox<>(new String[]{"Baik", "Rusak"});
        JTextField txtTanggal = new JTextField(LocalDate.now().toString());
        JTextField txtSanksi = new JTextField(20);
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
        form.add(new JLabel("Barang"));
        form.add(new JLabel(d.namaBarang()));
        form.add(new JLabel("Peminjam"));
        form.add(new JLabel(d.namaPeminjam()));
        form.add(new JLabel("Jumlah Dikembalikan"));
        form.add(new JLabel(d.jumlahUnit() + " unit (sesuai jumlah dipinjam)"));
        form.add(new JLabel("Tanggal Dikembalikan (YYYY-MM-DD)"));
        form.add(txtTanggal);
        form.add(new JLabel("Kondisi Saat Kembali"));
        form.add(cmbKondisi);
        form.add(new JLabel("Foto Kondisi (opsional)"));
        form.add(panelFoto);
        form.add(new JLabel("Sanksi (opsional)"));
        form.add(txtSanksi);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                form,
                "Catat Barang Dikembalikan",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }

        Date tanggal;
        try {
            tanggal = Date.valueOf(txtTanggal.getText().trim());
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Format tanggal harus YYYY-MM-DD.");
            return;
        }

        String foto = txtFoto.getText().trim();
        String sanksi = txtSanksi.getText().trim();
        try {
            int idPengembalian = idPengembalianDari(d);
            KelolaPengembalianDAO.setujui(idPengembalian, pjNim, d.jumlahUnit(), tanggal,
                    cmbKondisi.getSelectedItem().toString(),
                    foto.isEmpty() ? null : foto, sanksi.isEmpty() ? null : sanksi);
            JOptionPane.showMessageDialog(this, "Barang dicatat sudah dikembalikan.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal mencatat pengembalian barang.", e);
        }
    }

    private void tolakPengembalian() {
        Data d = ambilBarisTerpilih();
        if (d == null) {
            return;
        }

        if (d.status() != Status.MENUNGGU) {
            JOptionPane.showMessageDialog(this,
                    "Hanya pengembalian berstatus 'Menunggu' yang dapat ditolak.");
            return;
        }

        JTextArea txtAlasan = new JTextArea(4, 28);
        txtAlasan.setLineWrap(true);
        txtAlasan.setWrapStyleWord(true);

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JLabel("Alasan penolakan untuk " + d.namaPeminjam() + ":"), BorderLayout.NORTH);
        panel.add(new JScrollPane(txtAlasan), BorderLayout.CENTER);

        int hasil = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Tolak Pengembalian",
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
            KelolaPengembalianDAO.tolak(d.idPengembalian(), pjNim, alasan);
            JOptionPane.showMessageDialog(this, "Pengembalian ditolak.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal menolak pengembalian.", e);
        }
    }

    /** Baris 'Terlambat' belum punya id_pengembalian dan 'Ditolak' harus diajukan ulang (sp_ajukan_pengembalian). */
    private int idPengembalianDari(Data d) throws SQLException {
        if (d.idPengembalian() != null && d.status() == Status.MENUNGGU) {
            return d.idPengembalian();
        }
        return KelolaPengembalianDAO.ajukan(d.idPeminjaman(), d.nimPeminjam());
    }

    private void tampilkanError(String pesan, SQLException e) {
        String detail = e.getMessage() == null ? "" : e.getMessage();
        JOptionPane.showMessageDialog(
                this,
                pesan + "\n" + detail,
                "Kesalahan",
                JOptionPane.ERROR_MESSAGE);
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
