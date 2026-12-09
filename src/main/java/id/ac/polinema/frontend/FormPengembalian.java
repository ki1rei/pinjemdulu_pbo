package id.ac.polinema.frontend;

import id.ac.polinema.backend.KelolaPengembalianDAO;
import id.ac.polinema.backend.KelolaPengembalianDAO.Data;
import id.ac.polinema.backend.Peminjaman;
import java.awt.BorderLayout;
import id.ac.polinema.backend.KelolaPengembalianDAO.Status;
import javax.swing.table.TableCellRenderer;
import javax.swing.JTextArea;
import java.util.function.IntConsumer;
import java.time.LocalDate;
import java.awt.event.MouseEvent;
import java.awt.event.MouseAdapter;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Form Pengembalian (Pengajuan Saya > Pengembalian), padanan FormPeminjaman
 * untuk sisi peminjam: melihat pengembalian miliknya dan mengajukan pengembalian.
 */
public class FormPengembalian extends JPanel {
    private static final int KOLOM_AKSI = 6;

    private final String nimPeminjam;
    private final String namaPeminjam;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JTextField txtCari;

    private final Filter filter = new Filter();
    private List<Data> daftar = new ArrayList<>();

    public FormPengembalian(String nimPeminjam, String namaPeminjam, int idOrganisasi, String namaOrganisasi) {
        this.nimPeminjam = nimPeminjam;
        this.namaPeminjam = namaPeminjam;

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
        panelToolbar.add(filter.buatComboStatus(this::loadData));
        panelToolbar.add(btnFilter);
        panelToolbar.add(btnRefresh);
        panelToolbar.add(btnAjukan);
        panelAtas.add(panelToolbar, BorderLayout.CENTER);
        add(panelAtas, BorderLayout.NORTH);

        model = new DefaultTableModel(
                new String[]{
                    "No", "Barang Dipinjam", "Tanggal Mulai", "Tanggal Selesai",
                    "Tanggal Kembali", "Status", "Aksi"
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
        panelBawah.add(btnDetail);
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
        btnAjukan.addActionListener(e -> ajukanPengembalian());
        btnDetail.addActionListener(e -> lihatDetail(tabel.getSelectedRow()));

        loadData();
    }

    public void refreshData() {
        loadData();
    }

    /** Selalu dari database (v_pengembalian_detail) agar isi tabel sama dengan data di web. */
    private List<Data> ambilSumber() {
        try {
            return KelolaPengembalianDAO.cariUntukPeminjam(nimPeminjam, null);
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
            boolean cocok = kata.isEmpty()
                    || (d.namaBarang() != null && d.namaBarang().toLowerCase().contains(kata));
            if (filter.lolos(d) && cocok) {
                daftar.add(d);
            }
        }

        int no = 1;
        for (Data d : daftar) {
            model.addRow(new Object[]{
                no++,
                d.namaBarang() + " (" + d.jumlahUnit() + " unit)",
                d.tanggalMulai(),
                d.tanggalSelesai(),
                tgl(d.tanggalDikembalikan()),
                d.status().label,
                "Detail"
            });
        }
    }

    private void lihatDetail(int baris) {
        if (baris < 0 || baris >= daftar.size()) {
            JOptionPane.showMessageDialog(this, "Pilih data pengembalian terlebih dahulu.");
            return;
        }
        tampilkanDetail(this, daftar.get(baris));
    }

    /** Ajukan pengembalian untuk peminjaman milik sendiri yang berstatus Dipinjam. */
    private void ajukanPengembalian() {
        List<Peminjaman> dipinjam;
        Set<Integer> sudahDiajukan = new HashSet<>();
        try {
            dipinjam = Peminjaman.ambilDaftarUntukPeminjam(nimPeminjam, "Dipinjam", "");
            // Barang yang pengembaliannya masih Menunggu tidak perlu diajukan lagi.
            for (Data d : KelolaPengembalianDAO.cariUntukPeminjam(nimPeminjam, Status.MENUNGGU)) {
                sudahDiajukan.add(d.idPeminjaman());
            }
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil daftar peminjaman yang sedang dipinjam.", e);
            return;
        }
        dipinjam.removeIf(p -> sudahDiajukan.contains(p.getIdPeminjaman()));

        if (dipinjam.isEmpty()) {
            String info = "Tidak ada barang berstatus 'Dipinjam' yang dapat diajukan pengembaliannya.";
            if (!sudahDiajukan.isEmpty()) {
                info += "\n\n" + sudahDiajukan.size()
                        + " barang sudah diajukan dan sedang Menunggu persetujuan Penanggung Jawab.";
            }
            info += "\n\nBarang baru bisa dikembalikan setelah peminjamannya disetujui dan "
                    + "dicatat 'Pengambilan' oleh Penanggung Jawab (status menjadi Dipinjam).";
            JOptionPane.showMessageDialog(this, info);
            return;
        }

        // Baris terpilih yang pengembaliannya sudah diajukan: beri tahu, jangan diam saja.
        int barisPilih = tabel.getSelectedRow();
        if (barisPilih >= 0 && barisPilih < daftar.size()
                && sudahDiajukan.contains(daftar.get(barisPilih).idPeminjaman())) {
            JOptionPane.showMessageDialog(this,
                    "Barang yang Anda pilih sudah diajukan pengembaliannya (Menunggu persetujuan PJ).\n"
                    + "Pilih barang lain pada dialog berikut.");
        }

        // Jika peminjam sudah memilih baris di tabel, pilihan awal dialog mengikuti baris itu.
        int pilihanAwal = 0;
        int barisTerpilih = tabel.getSelectedRow();
        if (barisTerpilih >= 0 && barisTerpilih < daftar.size()) {
            int idTerpilih = daftar.get(barisTerpilih).idPeminjaman();
            for (int i = 0; i < dipinjam.size(); i++) {
                if (dipinjam.get(i).getIdPeminjaman() == idTerpilih) {
                    pilihanAwal = i;
                    break;
                }
            }
        }

        JComboBox<String> cmbPeminjaman = new JComboBox<>();
        for (Peminjaman p : dipinjam) {
            cmbPeminjaman.addItem("#" + p.getIdPeminjaman() + " - " + p.getNamaBarang()
                    + " (" + p.getJumlahPinjam() + " unit) - s.d. " + p.getTglSelesai());
        }
        cmbPeminjaman.setSelectedIndex(pilihanAwal);

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Pilih peminjaman yang akan dikembalikan:"));
        form.add(cmbPeminjaman);

        int hasil = JOptionPane.showConfirmDialog(this, form, "Ajukan Pengembalian",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (hasil != JOptionPane.OK_OPTION || cmbPeminjaman.getSelectedIndex() < 0) {
            return;
        }

        Peminjaman p = dipinjam.get(cmbPeminjaman.getSelectedIndex());
        try {
            KelolaPengembalianDAO.ajukan(p.getIdPeminjaman(), nimPeminjam);
            JOptionPane.showMessageDialog(this,
                    "Pengembalian diajukan dengan status Menunggu persetujuan Penanggung Jawab.");
            loadData();
        } catch (SQLException e) {
            tampilkanError("Gagal mengajukan pengembalian.", e);
        }
    }

    private void tampilkanError(String pesan, SQLException e) {
        String detail = "P0001".equals(e.getSQLState()) && e.getMessage() != null
                ? e.getMessage().split("\n")[0].replace("ERROR: ", "")
                : (e.getMessage() == null ? "" : e.getMessage());
        JOptionPane.showMessageDialog(this, pesan + "\n" + detail, "Kesalahan", JOptionPane.ERROR_MESSAGE);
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

    public static void main(String[] args) {
        JFrame frame = new JFrame("Pengembalian Saya");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(950, 560);
        frame.setContentPane(new FormPengembalian("2441720013", "Peminjam Contoh", 2, "OKI"));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
