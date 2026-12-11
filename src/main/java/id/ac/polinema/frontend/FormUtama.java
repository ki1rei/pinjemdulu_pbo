package id.ac.polinema.frontend;

import id.ac.polinema.backend.Pengguna;

import java.awt.BorderLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public class FormUtama extends JFrame {
    private final Pengguna pengguna;
    private final JPanel panelKonten;
    private final CardLayout cardLayout;

    private FormPeminjaman formPeminjaman;
    private FormPengembalian formPengembalian;
    private FormKelolaPengguna formKelolaPengguna;
    private FormKelolaInventaris formKelolaInventaris;
    private FormKelolaPeminjaman formKelolaPeminjaman;
    private FormKelolaPengembalian formKelolaPengembalian;
    private FormProfil formProfil;

    private static final String HALAMAN_DASHBOARD = "dashboard";
    private static final String HALAMAN_PROFIL = "profil";
    private static final String HALAMAN_PEMINJAMAN = "peminjaman";
    private static final String HALAMAN_PENGEMBALIAN = "pengembalian";
    private static final String HALAMAN_KELOLA_PENGGUNA = "kelolaPengguna";
    private static final String HALAMAN_KELOLA_INVENTARIS = "kelolaInventaris";
    private static final String HALAMAN_KELOLA_PEMINJAMAN = "kelolaPeminjaman";
    private static final String HALAMAN_KELOLA_PENGEMBALIAN = "kelolaPengembalian";

    public FormUtama(Pengguna pengguna) {
        this.pengguna = pengguna;

        setTitle("PinjemDulu");
        setSize(1200, 700);
        setMinimumSize(new Dimension(1050, 650));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Sidebar statis: semua menu form yang sudah tersedia ditampilkan.
        JPanel sidebar = new JPanel(); // sidebar jpanel boxlayout
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 15, 20, 15));

        JLabel lblJudul = new JLabel("PINJEMDULU");
        lblJudul.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(lblJudul);
        sidebar.add(Box.createVerticalStrut(25));

        JButton btnDashboard = buatTombolMenu("Dashboard"); //button
        JButton btnProfil = buatTombolMenu("Profile");
        JButton btnPeminjaman = buatTombolMenu("Peminjaman");
        JButton btnPengembalian = buatTombolMenu("Pengembalian");
        JButton btnKelolaPengguna = buatTombolMenu("Kelola Pengguna");
        JButton btnKelolaInventaris = buatTombolMenu("Kelola Inventaris");
        JButton btnKelolaPeminjaman = buatTombolMenu("Kelola Peminjaman");
        JButton btnKelolaPengembalian = buatTombolMenu("Kelola Pengembalian");
        JButton btnKeluar = buatTombolMenu("Keluar");

        sidebar.add(btnDashboard);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnProfil);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnPeminjaman);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnPengembalian);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnKelolaPengguna);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnKelolaInventaris);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnKelolaPeminjaman);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnKelolaPengembalian);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(btnKeluar);

        // Area konten menggunakan CardLayout agar form berganti di jendela yang sama.
        cardLayout = new CardLayout(); //area konten
        panelKonten = new JPanel(cardLayout);
        panelKonten.add(buatPanelDashboard(), HALAMAN_DASHBOARD);

        btnDashboard.addActionListener(e -> cardLayout.show(panelKonten, HALAMAN_DASHBOARD));
        btnProfil.addActionListener(e -> bukaProfil());
        btnPeminjaman.addActionListener(e -> bukaPeminjaman());
        btnPengembalian.addActionListener(e -> bukaPengembalian());
        btnKelolaPengguna.addActionListener(e -> bukaKelolaPengguna());
        btnKelolaInventaris.addActionListener(e -> bukaKelolaInventaris());
        btnKelolaPeminjaman.addActionListener(e -> bukaKelolaPeminjaman());
        btnKelolaPengembalian.addActionListener(e -> bukaKelolaPengembalian());
        btnKeluar.addActionListener(e -> keluarAplikasi());

        add(sidebar, BorderLayout.WEST); // area konten
        add(panelKonten, BorderLayout.CENTER);

        cardLayout.show(panelKonten, HALAMAN_DASHBOARD);
    }

    private JButton buatTombolMenu(String teks) {
        JButton tombol = new JButton(teks);
        tombol.setAlignmentX(Component.LEFT_ALIGNMENT);
        tombol.setHorizontalAlignment(JButton.LEFT);
        tombol.setPreferredSize(new Dimension(200, 36));
        tombol.setMaximumSize(new Dimension(200, 36));
        return tombol;
    }

    private JPanel buatPanelDashboard() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));

        JLabel lblJudul = new JLabel("Dashboard");
        JLabel lblSelamatDatang = new JLabel("Selamat datang, " + pengguna.getNama());
        JLabel lblNim = new JLabel("NIM: " + pengguna.getNim());
        JLabel lblRole = new JLabel("Role: " + pengguna.getRole());
        JLabel lblOrganisasi = new JLabel("Organisasi: " + pengguna.getOrganisasi());

        panel.add(lblJudul);
        panel.add(Box.createVerticalStrut(20));
        panel.add(lblSelamatDatang);
        panel.add(Box.createVerticalStrut(8));
        panel.add(lblNim);
        panel.add(Box.createVerticalStrut(8));
        panel.add(lblRole);
        panel.add(Box.createVerticalStrut(8));
        panel.add(lblOrganisasi);

        return panel;
    }

    private void bukaProfil() {
        if (!halamanSudahAda(HALAMAN_PROFIL)) {
            formProfil = new FormProfil(pengguna);
            formProfil.setName(HALAMAN_PROFIL);
            panelKonten.add(formProfil, HALAMAN_PROFIL);
        }
        cardLayout.show(panelKonten, HALAMAN_PROFIL);
    }

    private void bukaKelolaPengguna() {
        if (!pengguna.isPenanggungJawab()) {
            tampilkanPeringatanAkses();
            return;
        }

        if (!halamanSudahAda(HALAMAN_KELOLA_PENGGUNA)) {
            formKelolaPengguna = new FormKelolaPengguna(
                    pengguna.getNim(),
                    pengguna.getIdOrganisasi(),
                    pengguna.getOrganisasi());
            formKelolaPengguna.setName(HALAMAN_KELOLA_PENGGUNA);
            panelKonten.add(formKelolaPengguna, HALAMAN_KELOLA_PENGGUNA);
        } else if (formKelolaPengguna != null) {
            formKelolaPengguna.refreshData();
        }

        cardLayout.show(panelKonten, HALAMAN_KELOLA_PENGGUNA);
    }

    private void bukaKelolaInventaris() {
        if (!pengguna.isPenanggungJawab()) {
            tampilkanPeringatanAkses();
            return;
        }

        if (!halamanSudahAda(HALAMAN_KELOLA_INVENTARIS)) {
            formKelolaInventaris = new FormKelolaInventaris(
                    pengguna.getIdOrganisasi(),
                    pengguna.getOrganisasi(),
                    pengguna.getNim());

            formKelolaInventaris.setName(HALAMAN_KELOLA_INVENTARIS);

            JScrollPane scrollPane = new JScrollPane(formKelolaInventaris);
            scrollPane.setName(HALAMAN_KELOLA_INVENTARIS);

            panelKonten.add(scrollPane, HALAMAN_KELOLA_INVENTARIS);
        } else if (formKelolaInventaris != null) {
            formKelolaInventaris.refreshData();
        }

        cardLayout.show(panelKonten, HALAMAN_KELOLA_INVENTARIS);
    }

    private void bukaPeminjaman() {
        if (!halamanSudahAda(HALAMAN_PEMINJAMAN)) {
            formPeminjaman = new FormPeminjaman(
                    pengguna.getNim(),
                    pengguna.getNama(),
                    pengguna.getIdOrganisasi(),
                    pengguna.getOrganisasi());
            formPeminjaman.setName(HALAMAN_PEMINJAMAN);
            panelKonten.add(formPeminjaman, HALAMAN_PEMINJAMAN);
        } else if (formPeminjaman != null) {
            formPeminjaman.refreshData();
        }

        cardLayout.show(panelKonten, HALAMAN_PEMINJAMAN);
    }

    private void bukaPengembalian() {
        if (!halamanSudahAda(HALAMAN_PENGEMBALIAN)) {
            formPengembalian = new FormPengembalian(
                    pengguna.getNim(),
                    pengguna.getNama(),
                    pengguna.getIdOrganisasi(),
                    pengguna.getOrganisasi());
            formPengembalian.setName(HALAMAN_PENGEMBALIAN);
            panelKonten.add(formPengembalian, HALAMAN_PENGEMBALIAN);
        } else if (formPengembalian != null) {
            formPengembalian.refreshData();
        }

        cardLayout.show(panelKonten, HALAMAN_PENGEMBALIAN);
    }

    private void bukaKelolaPeminjaman() {
        if (!pengguna.isPenanggungJawab()) {
            tampilkanPeringatanAkses();
            return;
        }

        if (!halamanSudahAda(HALAMAN_KELOLA_PEMINJAMAN)) {
            formKelolaPeminjaman = new FormKelolaPeminjaman(
                    pengguna.getNim(), pengguna.getIdOrganisasi());
            formKelolaPeminjaman.setName(HALAMAN_KELOLA_PEMINJAMAN);
            panelKonten.add(formKelolaPeminjaman, HALAMAN_KELOLA_PEMINJAMAN);
        } else if (formKelolaPeminjaman != null) {
            formKelolaPeminjaman.refreshData();
        }

        cardLayout.show(panelKonten, HALAMAN_KELOLA_PEMINJAMAN);
    }

    private void bukaKelolaPengembalian() {
        if (!pengguna.isPenanggungJawab()) {
            tampilkanPeringatanAkses();
            return;
        }

        if (!halamanSudahAda(HALAMAN_KELOLA_PENGEMBALIAN)) {
            formKelolaPengembalian = new FormKelolaPengembalian(
                    pengguna.getNim(), pengguna.getIdOrganisasi());
            formKelolaPengembalian.setName(HALAMAN_KELOLA_PENGEMBALIAN);
            panelKonten.add(formKelolaPengembalian, HALAMAN_KELOLA_PENGEMBALIAN);
        } else if (formKelolaPengembalian != null) {
            formKelolaPengembalian.refreshData();
        }

        cardLayout.show(panelKonten, HALAMAN_KELOLA_PENGEMBALIAN);
    }

    private boolean halamanSudahAda(String namaHalaman) { //validasi halaman sudah pernah dibuat
        for (Component component : panelKonten.getComponents()) {
            if (namaHalaman.equals(component.getName())) {
                return true;
            }
        }
        return false;
    }

    private void tampilkanPeringatanAkses() { //validasi pesan ditolak
        JOptionPane.showMessageDialog(
                this,
                "Menu ini hanya dapat diakses oleh Penanggung Jawab.",
                "Akses Ditolak",
                JOptionPane.WARNING_MESSAGE);
    }

    private void keluarAplikasi() { //validasi konfirmasi sebelum keluar aplikasi
        int jawaban = JOptionPane.showConfirmDialog(
                this,
                "Yakin ingin keluar dari aplikasi?",
                "Konfirmasi",
                JOptionPane.YES_NO_OPTION);

        if (jawaban == JOptionPane.YES_OPTION) {
            dispose();
            FormLogin.main(new String[0]);
        }
    }
}
