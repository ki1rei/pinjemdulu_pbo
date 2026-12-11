package id.ac.polinema.frontend;

import id.ac.polinema.backend.PenggunaDAO;
import id.ac.polinema.backend.PermintaanPasswordDAO;
import id.ac.polinema.backend.PenggunaDAO.DataPengguna;
import id.ac.polinema.backend.PermintaanPasswordDAO.DataPermintaan;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;

public class FormKelolaPengguna extends JPanel {

    private final String pjNim;
    private final int idOrganisasi;
    private final String namaOrganisasi;

    // Tab List Pengguna
    private final DefaultTableModel modelPengguna;
    private final JTable tabelPengguna;
    private final JTextField txtCariPengguna;
    private final List<DataPengguna> daftarPengguna = new ArrayList<>();
    private String filterStatusPengguna = "Semua";
    private String filterRolePengguna = "Semua";

    // Tab List Request Password
    private final DefaultTableModel modelRequest;
    private final JTable tabelRequest;
    private final JTextField txtCariRequest;
    private final List<DataPermintaan> daftarRequest = new ArrayList<>();
    private String filterStatusRequest = "Semua Status";

    private static final String ROLE_PEMINJAM = "Peminjam";
    private static final String ROLE_PJ = "Penanggung Jawab";
    private static final String URL_RESET_PASSWORD =
            "https://pinjemdulu.cloud/#/reset-password?token=";

    public FormKelolaPengguna(String pjNim, int idOrganisasi) {
        this(pjNim, idOrganisasi, "");
    }

    public FormKelolaPengguna(String pjNim, int idOrganisasi, String namaOrganisasi) {
        this.pjNim = pjNim;
        this.idOrganisasi = idOrganisasi;
        this.namaOrganisasi = namaOrganisasi == null ? "" : namaOrganisasi;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 20, 20));

        JLabel lblJudul = new JLabel("Kelola Pengguna"); //JLabel Judul Halaman
        lblJudul.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        add(lblJudul, BorderLayout.NORTH);

        JTabbedPane tab = new JTabbedPane(); //JTabbedPane Tab List Pengguna Tab List Request Password

        // ---------------- TAB LIST PENGGUNA ----------------
        JPanel panelListPengguna = new JPanel(new BorderLayout(8, 8));

        JPanel panelKontrolPengguna = new JPanel(new FlowLayout(FlowLayout.LEFT)); //JPanel, Jlabel, JTextField Pencarian Nama Pengguna
        panelKontrolPengguna.add(new JLabel("Cari nama pengguna:"));
        txtCariPengguna = new JTextField(18);
        panelKontrolPengguna.add(txtCariPengguna);

        JButton btnFilterPengguna = new JButton("Filter"); //Tombol Filter JButton
        JButton btnTambahPengguna = new JButton("Tambah Pengguna"); //Tombol Filter Tambah Pengguna
        panelKontrolPengguna.add(btnFilterPengguna);
        panelKontrolPengguna.add(btnTambahPengguna);
        panelListPengguna.add(panelKontrolPengguna, BorderLayout.NORTH);

        modelPengguna = new DefaultTableModel( //tabel list pengguna jtbale jscrollpane
                new String[]{"No", "Nama", "NIM", "Status", "Role"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabelPengguna = new JTable(modelPengguna);
        tabelPengguna.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        panelListPengguna.add(new JScrollPane(tabelPengguna), BorderLayout.CENTER);

        JPanel panelAksiPengguna = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnEditPengguna = new JButton("Edit Pengguna"); //button edit pengguna
        JButton btnStatusPengguna = new JButton("Aktifkan / Nonaktifkan"); //button aktifka nontaktifkan
        panelAksiPengguna.add(btnEditPengguna);
        panelAksiPengguna.add(btnStatusPengguna);
        panelListPengguna.add(panelAksiPengguna, BorderLayout.SOUTH);

        // ---------------- TAB LIST REQUEST PASSWORD ----------------
        JPanel panelListRequest = new JPanel(new BorderLayout(8, 8));

        JPanel panelKontrolRequest = new JPanel(new FlowLayout(FlowLayout.LEFT)); // j panel jlabel jtextfield, carian nama pengguna list req password
        panelKontrolRequest.add(new JLabel("Cari nama pengguna:"));
        txtCariRequest = new JTextField(18);
        panelKontrolRequest.add(txtCariRequest);

        JButton btnFilterRequest = new JButton("Filter"); // tombol filter
        panelKontrolRequest.add(btnFilterRequest);
        panelListRequest.add(panelKontrolRequest, BorderLayout.NORTH);

        modelRequest = new DefaultTableModel( //tabel request password
                new String[]{"No", "Nama", "NIM", "Tanggal Pengajuan", "Status", "Aksi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5;
            }
        };
        tabelRequest = new JTable(modelRequest);
        tabelRequest.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tabelRequest.setRowHeight(32);
        tabelRequest.getColumnModel().getColumn(5).setPreferredWidth(245);
        tabelRequest.getColumnModel().getColumn(5).setCellRenderer(new RendererAksiRequest());
        tabelRequest.getColumnModel().getColumn(5).setCellEditor(new EditorAksiRequest());
        panelListRequest.add(new JScrollPane(tabelRequest), BorderLayout.CENTER);

        tab.addTab("List Pengguna", panelListPengguna);
        tab.addTab("List Request Password", panelListRequest);
        add(tab, BorderLayout.CENTER);

        // Aksi tab pengguna
        pasangPencarianOtomatis(txtCariPengguna, this::loadPengguna);
        btnFilterPengguna.addActionListener(e -> tampilkanFilterPengguna()); //Membuka Filter
        btnTambahPengguna.addActionListener(e -> tambahPengguna()); // Membuka Tambah Pengguna
        btnEditPengguna.addActionListener(e -> editPengguna()); // membuka edit pengguna
        btnStatusPengguna.addActionListener(e -> ubahStatusPengguna()); //mengubah status akun pengguna

        // Aksi tab request password
        pasangPencarianOtomatis(txtCariRequest, this::loadRequestPassword);
        btnFilterRequest.addActionListener(e -> tampilkanFilterRequest()); // membuka filter

        loadPengguna();
        loadRequestPassword();
    }

    public void refreshData() {
        loadPengguna();
        loadRequestPassword();
    }

    // Pencarian otomatis dengan jeda singkat agar query tidak dijalankan setiap ketukan.
    private void pasangPencarianOtomatis(JTextField field, Runnable pencarian) {
        Timer timer = new Timer(300, e -> pencarian.run());
        timer.setRepeats(false);
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void jadwalkan() { timer.restart(); }
            @Override public void insertUpdate(DocumentEvent e) { jadwalkan(); }
            @Override public void removeUpdate(DocumentEvent e) { jadwalkan(); }
            @Override public void changedUpdate(DocumentEvent e) { jadwalkan(); }
        });
    }

    // Menolak karakter selain angka langsung pada komponen input NIM.
    private void pasangFilterAngka(JTextField field) { //validasi nim hanya boleh angka
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                if (string != null && string.matches("[0-9]+")) {
                    super.insertString(fb, offset, string, attr);
                }
            }
            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text == null || text.isEmpty() || text.matches("[0-9]+")) {
                    super.replace(fb, offset, length, text, attrs);
                }
            }
        });
    }

    // ======================== DATA PENGGUNA ========================

    private void loadPengguna() {
        modelPengguna.setRowCount(0);
        daftarPengguna.clear();

        try {
            List<DataPengguna> data = PenggunaDAO.cariSemua(
                    idOrganisasi,
                    txtCariPengguna.getText(),
                    filterStatusPengguna,
                    filterRolePengguna);

            int nomor = 1;
            for (DataPengguna pengguna : data) {
                daftarPengguna.add(pengguna);
                modelPengguna.addRow(new Object[]{
                    nomor++,
                    pengguna.getNama(),
                    pengguna.getNim(),
                    pengguna.isAktif() ? "Aktif" : "Nonaktif",
                    pengguna.getRole()
                });
            }
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data pengguna.", e);
        }
    }

    private void tampilkanFilterPengguna() { 
        JComboBox<String> cmbRole = new JComboBox<>(
                new String[]{"Semua", ROLE_PEMINJAM, ROLE_PJ});
        JComboBox<String> cmbStatus = new JComboBox<>(
                new String[]{"Semua", "Aktif", "Nonaktif"});
        cmbRole.setSelectedItem(filterRolePengguna);
        cmbStatus.setSelectedItem(filterStatusPengguna);

        JPanel isi = new JPanel(new GridLayout(0, 2, 8, 8));
        isi.add(new JLabel("Role"));
        isi.add(cmbRole);
        isi.add(new JLabel("Status Akun"));
        isi.add(cmbStatus);

        JDialog dialog = new JDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                "Filter Kelola Pengguna", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.add(isi, BorderLayout.CENTER);

        JButton btnReset = new JButton("Reset");
        JButton btnTerapkan = new JButton("Terapkan");
        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panelTombol.add(btnReset);
        panelTombol.add(btnTerapkan);
        dialog.add(panelTombol, BorderLayout.SOUTH);

        // Reset hanya mengembalikan pilihan combo. Popup tetap terbuka.
        btnReset.addActionListener(e -> {
            cmbRole.setSelectedItem("Semua");
            cmbStatus.setSelectedItem("Semua");
        });

        btnTerapkan.addActionListener(e -> {
            filterRolePengguna = cmbRole.getSelectedItem().toString();
            filterStatusPengguna = cmbStatus.getSelectedItem().toString();
            loadPengguna();
            dialog.dispose();
        });

        isi.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        panelTombol.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        dialog.pack();
        dialog.setMinimumSize(new Dimension(360, dialog.getPreferredSize().height));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void tambahPengguna() {
        JTextField txtNama = new JTextField(20);
        JTextField txtNim = new JTextField(20);
        pasangFilterAngka(txtNim);
        JTextField txtWhatsapp = new JTextField(20);
        JTextField txtOrganisasi = new JTextField(namaOrganisasi, 20);
        txtOrganisasi.setEditable(false);
        JComboBox<String> cmbRole = new JComboBox<>(new String[]{ROLE_PEMINJAM, ROLE_PJ});
        cmbRole.setSelectedItem(ROLE_PEMINJAM);

        JPanel form = buatFormPengguna(
                txtNama, txtNim, txtWhatsapp, txtOrganisasi, cmbRole);
        JButton btnSimpan = new JButton("Simpan");
        JButton btnBatal = new JButton("Batal");
        JDialog dialog = buatDialogFormPengguna(
                "Tambah Pengguna", form, btnSimpan, btnBatal);

        btnSimpan.addActionListener(e -> {
            String nama = txtNama.getText().trim();
            String nim = txtNim.getText().trim();
            String whatsapp = txtWhatsapp.getText().trim();

            if (!validasiInput(dialog, nama, nim, whatsapp)) {
                return;
            }

            try {
                PenggunaDAO.tambah(
                        pjNim, nim, nama, idOrganisasi,
                        cmbRole.getSelectedItem().toString(), whatsapp);
                JOptionPane.showMessageDialog(dialog, "Pengguna berhasil ditambahkan.");
                dialog.dispose();
                loadPengguna();
            } catch (SQLException ex) {
                // Dialog tambah tetap terbuka agar pengguna dapat memperbaiki input.
                JOptionPane.showMessageDialog(
                        dialog, pesanErrorSimpanPengguna(ex),
                        "Gagal Menambah Pengguna", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.setVisible(true);
    }

    private void editPengguna() { //edit pengguna
        int baris = tabelPengguna.getSelectedRow();
        if (baris < 0) {
            JOptionPane.showMessageDialog(this, "Pilih pengguna yang akan diedit."); // validasi harus memilih pengguna sebelum edit
            return;
        }

        DataPengguna dipilih = daftarPengguna.get(tabelPengguna.convertRowIndexToModel(baris));

        JTextField txtNama = new JTextField(dipilih.getNama(), 20);
        JTextField txtNim = new JTextField(dipilih.getNim(), 20);
        pasangFilterAngka(txtNim);
        JTextField txtWhatsapp = new JTextField(
                dipilih.getNoWhatsapp() == null ? "" : dipilih.getNoWhatsapp(), 20);
        JTextField txtOrganisasi = new JTextField(namaOrganisasi, 20);
        txtOrganisasi.setEditable(false);
        JComboBox<String> cmbRole = new JComboBox<>(new String[]{ROLE_PEMINJAM, ROLE_PJ});
        cmbRole.setSelectedItem(dipilih.getRole());

        JPanel form = buatFormPengguna(
                txtNama, txtNim, txtWhatsapp, txtOrganisasi, cmbRole);
        JButton btnSimpan = new JButton("Simpan");
        JButton btnBatal = new JButton("Batal");
        JDialog dialog = buatDialogFormPengguna(
                "Edit Pengguna", form, btnSimpan, btnBatal);
        final String namaAwal = dipilih.getNama();
        final String nimAwal = dipilih.getNim();
        final String whatsappAwal = dipilih.getNoWhatsapp() == null ? "" : dipilih.getNoWhatsapp();
        final String roleAwal = dipilih.getRole();

        btnSimpan.addActionListener(e -> {
            String namaBaru = txtNama.getText().trim();
            String nimBaru = txtNim.getText().trim();
            String whatsappBaru = txtWhatsapp.getText().trim();
            String roleBaru = cmbRole.getSelectedItem().toString();

            if (namaBaru.equals(namaAwal) && nimBaru.equals(nimAwal)
                    && whatsappBaru.equals(whatsappAwal) && roleBaru.equals(roleAwal)) {
                JOptionPane.showMessageDialog(dialog,
                        "Tidak ada perubahan data pengguna.", //validasi tidak ada perubahan saat edit
                        "Tidak Ada Perubahan", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            if (!validasiInput(dialog, namaBaru, nimBaru, whatsappBaru)) {
                return;
            }

            try {
                PenggunaDAO.ubah(
                        pjNim,
                        dipilih.getNim(),
                        nimBaru,
                        namaBaru,
                        idOrganisasi,
                        roleBaru,
                        whatsappBaru);
                JOptionPane.showMessageDialog(dialog, "Data pengguna berhasil diperbarui.");
                dialog.dispose();
                loadPengguna();
            } catch (SQLException ex) {
                // Dialog edit tetap terbuka agar NIM atau data lain dapat diperbaiki.
                JOptionPane.showMessageDialog(
                        dialog, pesanErrorSimpanPengguna(ex),
                        "Gagal Mengubah Pengguna", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.setVisible(true);
    }

    private JDialog buatDialogFormPengguna(
            String judul, JPanel form, JButton btnSimpan, JButton btnBatal) {

        JDialog dialog = new JDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                judul, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout(10, 10));

        form.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));
        dialog.add(form, BorderLayout.CENTER);

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panelTombol.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        panelTombol.add(btnBatal);
        panelTombol.add(btnSimpan);
        dialog.add(panelTombol, BorderLayout.SOUTH);

        btnBatal.addActionListener(e -> dialog.dispose());

        dialog.getRootPane().setDefaultButton(btnSimpan);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        return dialog;
    }

    private void ubahStatusPengguna() { //aktifkan / nonaktifkan
        int baris = tabelPengguna.getSelectedRow();
        if (baris < 0) { // validasi harus memilih pengguna sebelum mengubah status
            JOptionPane.showMessageDialog(this, "Pilih pengguna terlebih dahulu.");
            return;
        }

        DataPengguna dipilih = daftarPengguna.get(tabelPengguna.convertRowIndexToModel(baris));
        boolean aktifBaru = !dipilih.isAktif();

        if (dipilih.getNim().equals(pjNim) && !aktifBaru) { // validasi pj tidak boleh menonaktifkan akunnya sendiri
            JOptionPane.showMessageDialog(this, "Akun sendiri tidak dapat dinonaktifkan.");
            return;
        }

        int konfirmasi = JOptionPane.showConfirmDialog( // validasi konfirmasi sebelum mengubah status
                this,
                "Yakin ingin " + (aktifBaru ? "mengaktifkan" : "menonaktifkan")
                        + " akun " + dipilih.getNama() + "?",
                "Konfirmasi Status Akun",
                JOptionPane.YES_NO_OPTION);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            PenggunaDAO.ubahStatus(pjNim, dipilih.getNim(), aktifBaru);
            loadPengguna();
        } catch (SQLException e) {
            tampilkanError("Gagal mengubah status pengguna.", e);
        }
    }

    private boolean validasiInput(Component parent, String nama, String nim, String whatsapp) {
        if (nama.isEmpty() || nim.isEmpty() || whatsapp.isEmpty()) { //validasi nama wajib diisi, nim wajib diisi, whatsapp wajib diisi
            JOptionPane.showMessageDialog(parent,
                    "Nama, NIM, dan nomor WhatsApp wajib diisi.",
                    "Validasi Data", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (!nim.matches("\\d{12}")) { //validasi nim harus tapat 12 angka
            JOptionPane.showMessageDialog(parent,
                    "NIM harus terdiri dari tepat 12 angka.",
                    "Validasi NIM", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private String pesanErrorSimpanPengguna(SQLException error) { //nim tidak boleh duplikat
        StringBuilder seluruhPesan = new StringBuilder();
        SQLException saatIni = error;
        boolean duplikat = false;

        while (saatIni != null) {
            if ("23505".equals(saatIni.getSQLState())) {
                duplikat = true;
            }
            if (saatIni.getMessage() != null) {
                seluruhPesan.append(saatIni.getMessage()).append(' ');
            }
            saatIni = saatIni.getNextException();
        }

        String pesanKecil = seluruhPesan.toString().toLowerCase();
        if (duplikat
                || pesanKecil.contains("duplicate key")
                || pesanKecil.contains("unique constraint")
                || pesanKecil.contains("sudah terdaftar")
                || pesanKecil.contains("sudah digunakan")
                || pesanKecil.contains("already exists")) {
            return "NIM sudah terdaftar. Silakan gunakan NIM lain.";
        }

        String detail = error.getMessage() == null
                ? "Terjadi kesalahan pada database." : error.getMessage();
        return "Data pengguna gagal disimpan. Periksa kembali data yang dimasukkan.\n" + detail;
    }

    private JPanel buatFormPengguna(
            JTextField txtNama, JTextField txtNim, JTextField txtWhatsapp,
            JTextField txtOrganisasi, JComboBox<String> cmbRole) {

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Nama Pengguna"));
        panel.add(txtNama);
        panel.add(new JLabel("NIM"));
        panel.add(txtNim);
        panel.add(new JLabel("Nomor WhatsApp"));
        panel.add(txtWhatsapp);
        panel.add(new JLabel("Organisasi"));
        panel.add(txtOrganisasi);
        panel.add(new JLabel("Role"));
        panel.add(cmbRole);
        return panel;
    }

    // ======================== REQUEST PASSWORD ========================

    private void loadRequestPassword() {
        modelRequest.setRowCount(0);
        daftarRequest.clear();

        try {
            List<DataPermintaan> data = PermintaanPasswordDAO.cariSemua(
                    idOrganisasi, txtCariRequest.getText(), filterStatusRequest);

            int nomor = 1;
            for (DataPermintaan request : data) {
                daftarRequest.add(request);
                modelRequest.addRow(new Object[]{
                    nomor++,
                    request.getNama(),
                    request.getNim(),
                    formatTanggal(request.getTanggalPengajuan()),
                    request.getStatus(),
                    "Detail | Setujui Perubahan Password"
                });
            }
        } catch (SQLException e) {
            tampilkanError(
                    "Gagal mengambil daftar request password. Pastikan view v_request_password_detail tersedia dan akun database memiliki akses.", e);
        }
    }

    private void tampilkanFilterRequest() { //filter tab request password
        JComboBox<String> cmbStatus = new JComboBox<>(
                new String[]{"Semua Status", "Menunggu", "Dikonfirmasi"});
        cmbStatus.setSelectedItem(filterStatusRequest);

        JPanel isi = new JPanel(new GridLayout(0, 2, 8, 8));
        isi.add(new JLabel("Status"));
        isi.add(cmbStatus);

        JDialog dialog = new JDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                "Filter Request Password", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout(10, 10));
        isi.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        dialog.add(isi, BorderLayout.CENTER);

        JButton btnReset = new JButton("Reset");
        JButton btnTerapkan = new JButton("Terapkan");
        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panelTombol.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        panelTombol.add(btnReset);
        panelTombol.add(btnTerapkan);
        dialog.add(panelTombol, BorderLayout.SOUTH);

        // Reset hanya mengatur ulang pilihan dan membiarkan popup tetap terbuka.
        btnReset.addActionListener(e -> cmbStatus.setSelectedItem("Semua Status"));

        btnTerapkan.addActionListener(e -> {
            filterStatusRequest = cmbStatus.getSelectedItem().toString();
            loadRequestPassword();
            dialog.dispose();
        });

        dialog.pack();
        dialog.setMinimumSize(new Dimension(340, dialog.getPreferredSize().height));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void tampilkanDetailRequest(int barisModel) {
        if (barisModel < 0 || barisModel >= daftarRequest.size()) { //validasi indeks baris request harus tersedia sebelum menampilkan detail atau memproses permintaan password
            return;
        }

        DataPermintaan request = daftarRequest.get(barisModel);
        String detail = "Nama Pengguna: " + request.getNama()
                + "\nNIM: " + request.getNim()
                + "\nNomor WhatsApp: " + request.getNoWhatsapp()
                + "\nTanggal Pengajuan: " + formatTanggal(request.getTanggalPengajuan())
                + "\nStatus: " + request.getStatus();

        JOptionPane.showMessageDialog(
                this, detail, "Detail Request Password", JOptionPane.INFORMATION_MESSAGE);
    }

    private void setujuiRequestPassword(int barisModel) { //validasi request yang sudah diproses tidak dapat disetujui kembali
        if (barisModel < 0 || barisModel >= daftarRequest.size()) { // validasi indeks baris request harus tersedia
            return;
        }

        DataPermintaan request = daftarRequest.get(barisModel);
        if (!"Menunggu".equalsIgnoreCase(request.getStatus())) {
            JOptionPane.showMessageDialog(this,
                    "Request ini sudah diproses.");
            return;
        }

        Object[] pilihan = {"Setujui", "Tolak"};
        int konfirmasi = JOptionPane.showOptionDialog(
                this,
                "Proses permintaan reset password untuk "
                        + request.getNama() + " (" + request.getNim() + ")?",
                "Konfirmasi Request Password",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                pilihan,
                pilihan[0]);

        if (konfirmasi == 0) {
            try {
                // Proses persetujuan di database. Tidak menampilkan dialog tautan/pesan lagi.
                PermintaanPasswordDAO.buatTautanReset(pjNim, request.getIdRequest());
                loadRequestPassword();
            } catch (SQLException e) {
                tampilkanError("Gagal menyetujui request password.", e);
            }
        } else if (konfirmasi == 1) {
            // Belum ada prosedur penolakan pada source database yang disertakan.
            // Status tidak diubah sampai prosedur database penolakan tersedia.
        }
    }

    private void tampilkanDialogTautanReset(DataPermintaan request, String url) {
        String nama = request.getNama();
        String pesan = "Halo " + nama + "! 👋\n\n"
                + "Kami menerima permintaan ubah password untuk akun PinjemDulu Anda.\n\n"
                + "Untuk melanjutkan proses ubah password, silakan klik tautan berikut:\n\n"
                + url + "\n\n"
                + "Catatan:\n"
                + "- Tautan hanya dapat digunakan satu kali untuk menyelesaikan proses ubah password.\n"
                + "- Setelah berhasil digunakan, tautan tidak dapat digunakan kembali.\n\n"
                + "Jika Anda tidak merasa mengajukan permintaan ini, silakan abaikan pesan ini.";

        JTextArea txtPesan = new JTextArea(pesan, 14, 52);
        txtPesan.setLineWrap(true);
        txtPesan.setWrapStyleWord(true);
        txtPesan.setEditable(false);
        txtPesan.setCaretPosition(0);

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(new JLabel("Tautan Ubah Password"), BorderLayout.NORTH);
        panel.add(new JScrollPane(txtPesan), BorderLayout.CENTER);

        JButton btnSalin = new JButton("Salin Pesan");
        JButton btnKonfirmasi = new JButton("Konfirmasi Pengiriman");
        JButton btnTutup = new JButton("Tutup");
        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panelTombol.add(btnTutup);
        panelTombol.add(btnSalin);
        panelTombol.add(btnKonfirmasi);
        panel.add(panelTombol, BorderLayout.SOUTH);

        JDialog dialog = new JDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                "Tautan Ubah Password", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(panel);
        dialog.setMinimumSize(new Dimension(620, 430));
        dialog.pack();
        dialog.setLocationRelativeTo(this);

        btnSalin.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(pesan), null);
            JOptionPane.showMessageDialog(dialog, "Pesan berhasil disalin.");
        });

        btnKonfirmasi.addActionListener(e -> {
            int hasil = JOptionPane.showConfirmDialog(
                    dialog,
                    "Pastikan tautan sudah dikirim melalui WhatsApp.\n"
                    + "Konfirmasi pengiriman sekarang?",
                    "Konfirmasi Pengiriman",
                    JOptionPane.YES_NO_OPTION);
            if (hasil != JOptionPane.YES_OPTION) {
                return;
            }

            try {
                PermintaanPasswordDAO.konfirmasiPengiriman(request.getIdRequest(), pjNim, pesan);
                JOptionPane.showMessageDialog(dialog,
                        "Pengiriman dikonfirmasi. Status request diperbarui.");
                dialog.dispose();
            } catch (SQLException ex) {
                tampilkanError("Gagal mengonfirmasi pengiriman.", ex);
            }
        });

        btnTutup.addActionListener(e -> dialog.dispose());
        dialog.setVisible(true);
    }

    private String formatTanggal(java.sql.Date tanggal) {
        if (tanggal == null) {
            return "-";
        }
        return new SimpleDateFormat("dd-MM-yyyy").format(tanggal);
    }

    // Renderer untuk menampilkan dua tombol di kolom Aksi.
    private class RendererAksiRequest extends JPanel implements TableCellRenderer {
        private final JButton btnDetail = new JButton("Detail"); // tombol detail
        private final JButton btnSetujui = new JButton("Setujui Perubahan Password"); // tombol setujui perubahan password

        RendererAksiRequest() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 4, 0));
            add(btnDetail);
            add(btnSetujui);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus,
                int row, int column) {
            btnSetujui.setEnabled("Menunggu".equalsIgnoreCase( //validasi tombol setujui hanya aktif untuk status menunggu
                    String.valueOf(table.getValueAt(row, 4))));
            return this;
        }
    }

    // Editor kolom Aksi menjalankan tombol sesuai baris yang dipilih.
    private class EditorAksiRequest extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        private final JButton btnDetail = new JButton("Detail");
        private final JButton btnSetujui = new JButton("Setujui Perubahan Password");
        private int barisModel = -1;

        EditorAksiRequest() {
            panel.add(btnDetail);
            panel.add(btnSetujui);

            btnDetail.addActionListener(e -> {
                int baris = barisModel;
                fireEditingStopped();
                tampilkanDetailRequest(baris);
            });

            btnSetujui.addActionListener(e -> {
                int baris = barisModel;
                fireEditingStopped();
                setujuiRequestPassword(baris);
            });
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean selected, int row, int column) {
            barisModel = table.convertRowIndexToModel(row);
            boolean menunggu = "Menunggu".equalsIgnoreCase(
                    String.valueOf(table.getValueAt(row, 4)));
            btnSetujui.setEnabled(menunggu);
            return panel; // validasi button setujui hanya aktif untuk status menunggu
        }

        @Override
        public Object getCellEditorValue() {
            return "Detail | Setujui Perubahan Password";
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
}
