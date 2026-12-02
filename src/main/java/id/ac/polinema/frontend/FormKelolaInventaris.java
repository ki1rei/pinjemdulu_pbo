
package id.ac.polinema.frontend;

import id.ac.polinema.backend.Inventaris;
import id.ac.polinema.backend.Kategori;

import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class FormKelolaInventaris extends JPanel {

    private final int idOrganisasi;
    private final String namaOrganisasi;
    private final String nimPJ;

    private JTextField txtCari;
    private JComboBox<String> cmbKategori;
    private JComboBox<String> cmbKondisi;
    private JComboBox<String> cmbKetersediaan;
    private JTable tabel;
    private DefaultTableModel model;

    private Map<String, Integer> daftarKategori =
            new java.util.LinkedHashMap<>();

    public FormKelolaInventaris(
            int idOrganisasi, String namaOrganisasi, String nimPJ) {

        this.idOrganisasi = idOrganisasi;
        this.namaOrganisasi = namaOrganisasi;
        this.nimPJ = nimPJ;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        buatTampilan();
        muatKategori();
        loadData();
    }

    // Membuat tampilan utama inventaris.
    private void buatTampilan() {
        JPanel panelAtas = new JPanel(new BorderLayout(10, 10));

        JPanel panelJudul = new JPanel(new GridLayout(2, 1));
        panelJudul.add(new JLabel("Kelola Inventaris"));
        panelJudul.add(new JLabel("Organisasi: " + namaOrganisasi));

        JButton btnTambah = new JButton("Tambah Barang");
        btnTambah.addActionListener(e -> tambahBarang());

        panelAtas.add(panelJudul, BorderLayout.WEST);
        panelAtas.add(btnTambah, BorderLayout.EAST);

        JPanel panelFilter = new JPanel(
                new FlowLayout(FlowLayout.LEFT));

        txtCari = new JTextField(18);

        JButton btnCari = new JButton("Cari");
        JButton btnReset = new JButton("Reset");

        cmbKategori = new JComboBox<>();
        cmbKondisi = new JComboBox<>(
                new String[]{"Semua", "Baik", "Rusak"});

        cmbKetersediaan = new JComboBox<>(
                new String[]{"Semua", "Tersedia", "Dipinjam"});

        panelFilter.add(new JLabel("Cari:"));
        panelFilter.add(txtCari);
        panelFilter.add(new JLabel("Kategori:"));
        panelFilter.add(cmbKategori);
        panelFilter.add(new JLabel("Kondisi:"));
        panelFilter.add(cmbKondisi);
        panelFilter.add(new JLabel("Ketersediaan:"));
        panelFilter.add(cmbKetersediaan);
        panelFilter.add(btnCari);
        panelFilter.add(btnReset);

        JPanel bagianAtas = new JPanel(
                new BorderLayout(5, 10));

        bagianAtas.add(panelAtas, BorderLayout.NORTH);
        bagianAtas.add(panelFilter, BorderLayout.SOUTH);

        model = new DefaultTableModel(
                new String[]{
                    "ID", "Nama Barang", "Kategori",
                    "Jumlah Unit", "Tersedia", "Kondisi"
                }, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabel = new JTable(model);
        tabel.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        JPanel panelBawah = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        JButton btnDetail = new JButton("Detail");
        JButton btnUbah = new JButton("Ubah");
        JButton btnHapus = new JButton("Hapus");

        panelBawah.add(btnDetail);
        panelBawah.add(btnUbah);
        panelBawah.add(btnHapus);

        add(bagianAtas, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);
        add(panelBawah, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> loadData());
        txtCari.addActionListener(e -> loadData());

        cmbKategori.addActionListener(e -> loadData());
        cmbKondisi.addActionListener(e -> loadData());
        cmbKetersediaan.addActionListener(e -> loadData());

        btnReset.addActionListener(e -> {
            txtCari.setText("");
            cmbKategori.setSelectedIndex(0);
            cmbKondisi.setSelectedIndex(0);
            cmbKetersediaan.setSelectedIndex(0);
            loadData();
        });

        btnDetail.addActionListener(e -> detailBarang());
        btnUbah.addActionListener(e -> ubahBarang());
        btnHapus.addActionListener(e -> hapusBarang());
    }

    // Mengambil kategori dari database dan mengisi filter.
    private void muatKategori() {
        try {
            daftarKategori = Kategori.getAll();

            cmbKategori.removeAllItems();
            cmbKategori.addItem("Semua");

            for (String nama : daftarKategori.keySet()) {
                cmbKategori.addItem(nama);
            }

            System.out.println(
                    "Jumlah kategori: " + daftarKategori.size());

            System.out.println(
                    "Daftar kategori: " + daftarKategori);

        } catch (SQLException e) {
            tampilkanError(
                    "Gagal mengambil data kategori.", e);
        }
    }

    // Mengambil dan menampilkan data inventaris.
    private void loadData() {
        model.setRowCount(0);

        try {
            String kategori = cmbKategori.getSelectedItem() == null
                    ? "Semua"
                    : cmbKategori.getSelectedItem().toString();

            String kondisi = cmbKondisi.getSelectedItem() == null
                    ? "Semua"
                    : cmbKondisi.getSelectedItem().toString();

            String ketersediaan =
                    cmbKetersediaan.getSelectedItem() == null
                    ? "Semua"
                    : cmbKetersediaan.getSelectedItem().toString();

            int idKategori = kategori.equals("Semua")
                    ? 0
                    : daftarKategori.getOrDefault(kategori, 0);

            List<Inventaris> daftar = Inventaris.getAll(
                    idOrganisasi,
                    txtCari.getText().trim(),
                    kondisi,
                    ketersediaan,
                    idKategori);

            for (Inventaris barang : daftar) {
                model.addRow(new Object[]{
                    barang.getIdInventaris(),
                    barang.getNamaBarang(),
                    namaKategori(barang.getIdKategori()),
                    barang.getTotalUnit(),
                    barang.getJumlahTersedia(),
                    barang.getKondisi()
                });
            }

        } catch (SQLException e) {
            tampilkanError(
                    "Gagal mengambil data inventaris.", e);
        }
    }

    // Mencari nama kategori berdasarkan ID.
    private String namaKategori(int idKategori) {
        for (Map.Entry<String, Integer> entry
                : daftarKategori.entrySet()) {

            if (entry.getValue() == idKategori) {
                return entry.getKey();
            }
        }

        return "-";
    }

    // Menampilkan form tambah barang.
    private void tambahBarang() {
        tampilkanForm(null);
    }

    // Menampilkan form ubah barang.
    private void ubahBarang() {
        Inventaris barang = barangTerpilih();

        if (barang == null) {
            return;
        }

        tampilkanForm(barang);
    }

    // Menambahkan kategori baru melalui aplikasi.
    private void tambahKategoriBaru(
            JComboBox<String> cmbKategoriForm) {

        String nama = JOptionPane.showInputDialog(
                this,
                "Masukkan nama kategori baru:",
                "Tambah Kategori",
                JOptionPane.PLAIN_MESSAGE);

        if (nama == null) {
            return;
        }

        nama = nama.trim();

        if (nama.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this, "Nama kategori wajib diisi.");
            return;
        }

        if (nama.length() > 30) {
            JOptionPane.showMessageDialog(
                    this, "Nama kategori maksimal 30 karakter.");
            return;
        }

        try {
            boolean berhasil = Kategori.tambah(nama);

            if (berhasil) {
                // Memperbarui daftar kategori dari database.
                muatKategori();

                // Memperbarui dropdown pada form barang.
                cmbKategoriForm.removeAllItems();

                for (String kategori : daftarKategori.keySet()) {
                    cmbKategoriForm.addItem(kategori);
                }

                cmbKategoriForm.setSelectedItem(nama);

                JOptionPane.showMessageDialog(
                        this,
                        "Kategori berhasil ditambahkan.");

            }

        } catch (SQLException e) {
            tampilkanError(
                    "Gagal menambahkan kategori. " +
                    "Pastikan nama kategori belum digunakan.", e);
        }
    }

    // Menampilkan form tambah atau ubah barang.
    private void tampilkanForm(Inventaris barang) {
        boolean modeUbah = barang != null;

        JTextField txtNama = new JTextField(
                modeUbah ? barang.getNamaBarang() : "");

        JTextField txtJumlah = new JTextField(
                modeUbah
                ? String.valueOf(barang.getTotalUnit())
                : "1");

        JComboBox<String> cmbKategoriForm =
                new JComboBox<>(
                        daftarKategori.keySet().toArray(
                                new String[0]));

        if (modeUbah) {
            cmbKategoriForm.setSelectedItem(
                    namaKategori(barang.getIdKategori()));
        }

        JButton btnTambahKategori =
                new JButton("+ Tambah Kategori");

        btnTambahKategori.addActionListener(
                e -> tambahKategoriBaru(cmbKategoriForm));

        JPanel panelKategori = new JPanel(
                new BorderLayout(5, 0));

        panelKategori.add(
                cmbKategoriForm, BorderLayout.CENTER);

        panelKategori.add(
                btnTambahKategori, BorderLayout.EAST);

        JComboBox<String> cmbKondisiForm =
                new JComboBox<>(
                        new String[]{"Baik", "Rusak"});

        if (modeUbah) {
            cmbKondisiForm.setSelectedItem(
                    barang.getKondisi());
        }

        JTextArea txtDeskripsi = new JTextArea(
                modeUbah && barang.getDeskripsi() != null
                ? barang.getDeskripsi()
                : "",
                4, 25);

        txtDeskripsi.setLineWrap(true);
        txtDeskripsi.setWrapStyleWord(true);

        JPanel panel = new JPanel(
                new GridLayout(0, 2, 8, 8));

        panel.add(new JLabel("Nama Barang"));
        panel.add(txtNama);

        panel.add(new JLabel("Kategori"));
        panel.add(panelKategori);

        panel.add(new JLabel("Jumlah Unit"));
        panel.add(txtJumlah);

        panel.add(new JLabel("Kondisi"));
        panel.add(cmbKondisiForm);

        panel.add(new JLabel("Deskripsi"));
        panel.add(new JScrollPane(txtDeskripsi));

        int hasil = JOptionPane.showConfirmDialog(
                this,
                panel,
                modeUbah ? "Ubah Barang" : "Tambah Barang",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (hasil != JOptionPane.OK_OPTION) {
            return;
        }

        String nama = txtNama.getText().trim();
        String jumlahText = txtJumlah.getText().trim();
        String deskripsi = txtDeskripsi.getText().trim();

        if (nama.isEmpty() || nama.length() > 100) {
            JOptionPane.showMessageDialog(
                    this,
                    "Nama barang wajib diisi dan maksimal 100 karakter.");
            return;
        }

        if (deskripsi.length() > 1000) {
            JOptionPane.showMessageDialog(
                    this, "Deskripsi maksimal 1.000 karakter.");
            return;
        }

        if (cmbKategoriForm.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Kategori belum tersedia. Tambahkan kategori terlebih dahulu.");
            return;
        }

        int jumlah;

        try {
            jumlah = Integer.parseInt(jumlahText);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(
                    this, "Jumlah unit harus berupa angka.");
            return;
        }

        if (jumlah < 1 || jumlah > 999) {
            JOptionPane.showMessageDialog(
                    this, "Jumlah unit harus antara 1 sampai 999.");
            return;
        }

        String namaKategoriTerpilih =
                cmbKategoriForm.getSelectedItem().toString();

        Integer idKategori =
                daftarKategori.get(namaKategoriTerpilih);

        if (idKategori == null) {
            JOptionPane.showMessageDialog(
                    this, "Kategori tidak ditemukan.");
            return;
        }

        String kondisi =
                cmbKondisiForm.getSelectedItem().toString();

        String fotoPath =
                modeUbah ? barang.getFotoPath() : null;

        Inventaris data = new Inventaris(
                modeUbah ? barang.getIdInventaris() : 0,
                idOrganisasi,
                idKategori,
                nama,
                jumlah,
                kondisi,
                deskripsi,
                fotoPath,
                0
        );

        try {
            boolean berhasil = modeUbah
                    ? Inventaris.ubah(data)
                    : Inventaris.tambah(data);

            if (berhasil) {
                JOptionPane.showMessageDialog(
                        this,
                        modeUbah
                        ? "Data barang berhasil diubah."
                        : "Barang berhasil ditambahkan.");

                loadData();

            } else {
                JOptionPane.showMessageDialog(
                        this, "Data barang gagal disimpan.");
            }

        } catch (SQLException e) {
            tampilkanError(
                    "Gagal menyimpan data barang.", e);
        }
    }

    // Menampilkan detail barang yang dipilih.
    private void detailBarang() {
        Inventaris barang = barangTerpilih();

        if (barang == null) {
            return;
        }

        String detail =
                "Nama Barang: " + barang.getNamaBarang()
                + "\nKategori: " + namaKategori(
                        barang.getIdKategori())
                + "\nJumlah Unit: " + barang.getTotalUnit()
                + "\nJumlah Tersedia: "
                + barang.getJumlahTersedia()
                + "\nKondisi: " + barang.getKondisi()
                + "\nDeskripsi: "
                + (barang.getDeskripsi() == null
                        ? "-"
                        : barang.getDeskripsi());

        JOptionPane.showMessageDialog(
                this,
                detail,
                "Detail Barang",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // Menghapus barang yang dipilih.
    private void hapusBarang() {
        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(
                    this, "Pilih barang yang ingin dihapus.");
            return;
        }

        int id = Integer.parseInt(
                model.getValueAt(baris, 0).toString());

        String nama =
                model.getValueAt(baris, 1).toString();

        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Yakin ingin menghapus barang " + nama + "?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION);

        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (Inventaris.hapus(id, nimPJ)) {
                JOptionPane.showMessageDialog(
                        this, "Barang berhasil dihapus.");

                loadData();

            } else {
                JOptionPane.showMessageDialog(
                        this,
                        "Barang tidak ditemukan atau sudah dihapus.");
            }

        } catch (SQLException e) {
            tampilkanError("Barang gagal dihapus.", e);
        }
    }

    // Mengambil data barang yang dipilih pada tabel.
    private Inventaris barangTerpilih() {
        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(
                    this, "Pilih barang terlebih dahulu.");
            return null;
        }

        int id = Integer.parseInt(
                model.getValueAt(baris, 0).toString());

        try {
            List<Inventaris> daftar = Inventaris.getAll(
                    idOrganisasi, "", "Semua", "Semua", 0);

            for (Inventaris barang : daftar) {
                if (barang.getIdInventaris() == id) {
                    return barang;
                }
            }

        } catch (SQLException e) {
            tampilkanError(
                    "Gagal mengambil detail barang.", e);
        }

        return null;
    }

    // Menampilkan pesan kesalahan database.
    private void tampilkanError(
            String pesan, SQLException e) {

        JOptionPane.showMessageDialog(
                this,
                pesan + "\n" + e.getMessage(),
                "Kesalahan",
                JOptionPane.ERROR_MESSAGE);
    }
}
