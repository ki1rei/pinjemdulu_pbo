package id.ac.polinema.frontend;

import id.ac.polinema.backend.Peminjaman;
import id.ac.polinema.backend.Peminjaman.KatalogBarang;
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
 * Form Peminjaman (Pengajuan Saya > Peminjaman) dibuat sebagai JPanel
 * agar dapat ditampilkan di area konten FormUtama bersama sidebar.
 */
public class FormPeminjaman extends JPanel {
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
        // Tanggal Mulai, Tanggal Selesai, Jumlah Unit, Status.
        model = new DefaultTableModel(
                new String[]{
                    "No", "Nama Barang", "OKI Pemilik", "Tanggal Diajukan",
                    "Tanggal Mulai", "Tanggal Selesai", "Jumlah Unit", "Status"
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
        btnAjukan.addActionListener(e -> ajukanPeminjaman());
        btnDetail.addActionListener(e -> lihatDetail());

        loadData();
    }

    public void refreshData() {
        loadData();
    }

    private void loadData() {
        model.setRowCount(0);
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
                    p.getStatus()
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
        JTextField txtMulai = new JTextField(LocalDate.now().plusDays(2).toString());
        JTextField txtSelesai = new JTextField(LocalDate.now().plusDays(3).toString());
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
        panelKeperluan.add(new JLabel("Keperluan Peminjaman"), BorderLayout.NORTH);
        panelKeperluan.add(new JScrollPane(txtKeperluan), BorderLayout.CENTER);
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

        Date tglMulai;
        Date tglSelesai;
        try {
            tglMulai = Date.valueOf(txtMulai.getText().trim());
            tglSelesai = Date.valueOf(txtSelesai.getText().trim());
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Format tanggal harus YYYY-MM-DD.");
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

    private void lihatDetail() {
        int baris = tabel.getSelectedRow();
        if (baris == -1 || baris >= daftarPeminjaman.size()) {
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

    public static void main(String[] args) {
        JFrame frame = new JFrame("Peminjaman Saya");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(950, 560);
        frame.setContentPane(new FormPeminjaman("2441720013", 2));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
