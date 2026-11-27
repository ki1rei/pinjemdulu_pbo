package id.ac.polinema.frontend;

import id.ac.polinema.backend.Pengguna;
import java.sql.SQLException;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class FormLogin {
    public static void main(String[] args) {
        JFrame frame = new JFrame("Login PinjemDulu");
        frame.setSize(400, 460);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        frame.setLayout(null);

        // Header Judul
        JLabel lblJudul = new JLabel("PINJEMDULU");
        lblJudul.setBounds(40, 25, 305, 25);
        frame.add(lblJudul);

        JLabel lblSubjudul = new JLabel("Layanan Inventaris dan Peminjaman OKI");
        lblSubjudul.setBounds(40, 48, 305, 20);
        frame.add(lblSubjudul);

        // Input NIM
        JLabel lblNim = new JLabel("NIM");
        lblNim.setBounds(40, 88, 100, 20);
        frame.add(lblNim);

        JTextField txtNim = new JTextField();
        txtNim.setBounds(40, 111, 305, 28);
        frame.add(txtNim);

        // Input Password + Tombol Show
        JLabel lblPassword = new JLabel("Password");
        lblPassword.setBounds(40, 148, 100, 20);
        frame.add(lblPassword);

        JPasswordField txtPassword = new JPasswordField();
        txtPassword.setBounds(40, 171, 220, 28);
        frame.add(txtPassword);

        JButton btnShow = new JButton("Show");
        btnShow.setBounds(268, 171, 77, 28);
        frame.add(btnShow);

        // Tombol Lupa Password
        JButton btnLupaPassword = new JButton("Lupa Password?");
        btnLupaPassword.setBounds(195, 208, 150, 26);
        frame.add(btnLupaPassword);

        // Input Captcha + Tombol Refresh
        JLabel lblCaptcha = new JLabel("Captcha");
        lblCaptcha.setBounds(40, 244, 100, 20);
        frame.add(lblCaptcha);

        JTextField txtKodeCaptcha = new JTextField(buatCaptcha());
        txtKodeCaptcha.setEditable(false);
        txtKodeCaptcha.setHorizontalAlignment(JTextField.CENTER);
        txtKodeCaptcha.setBounds(40, 267, 220, 28);
        frame.add(txtKodeCaptcha);

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.setBounds(268, 267, 77, 28);
        frame.add(btnRefresh);

        JTextField txtInputCaptcha = new JTextField();
        txtInputCaptcha.setBounds(40, 303, 305, 28);
        frame.add(txtInputCaptcha);

        // Tombol Masuk
        JButton btnMasuk = new JButton("Masuk");
        btnMasuk.setBounds(40, 350, 305, 32);
        frame.add(btnMasuk);

        // ===== Aksi tombol =====
        char karakterSembunyi = txtPassword.getEchoChar();
        btnShow.addActionListener(e -> {
            boolean tersembunyi = txtPassword.getEchoChar() != 0;
            txtPassword.setEchoChar(tersembunyi ? (char) 0 : karakterSembunyi);
            btnShow.setText(tersembunyi ? "Hide" : "Show");
        });

        btnRefresh.addActionListener(e -> {
            txtKodeCaptcha.setText(buatCaptcha());
            txtInputCaptcha.setText("");
        });

        btnMasuk.addActionListener(e -> {
            String nim = txtNim.getText().trim();
            String password = new String(txtPassword.getPassword());

            if (nim.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "NIM dan password wajib diisi");
                return;
            }
            if (!txtInputCaptcha.getText().trim().equals(txtKodeCaptcha.getText())) {
                JOptionPane.showMessageDialog(frame, "Captcha salah");
                btnRefresh.doClick();
                return;
            }

            try {
                // Di sinilah frontend memanggil backend
                Pengguna user = Pengguna.login(nim, password);
                String halaman = user.isPenanggungJawab()
                        ? "Dashboard Penanggung Jawab"
                        : "Dashboard Peminjam";
                JOptionPane.showMessageDialog(frame,
                        "Selamat datang, " + user.getNama()
                        + "\nOrganisasi: " + user.getOrganisasi()
                        + "\nHalaman: " + halaman);
                // TODO: ganti dialog ini dengan membuka form dashboard
            } catch (SQLException ex) {
                tampilkanError(frame, "Login gagal", ex);
                btnRefresh.doClick();
            }
        });

        btnLupaPassword.addActionListener(e -> {
            String nim = JOptionPane.showInputDialog(frame, "Masukkan NIM", txtNim.getText().trim());
            if (nim == null || nim.isBlank()) return;
            String noWa = JOptionPane.showInputDialog(frame, "Masukkan nomor WhatsApp terdaftar");
            if (noWa == null || noWa.isBlank()) return;

            try {
                Pengguna.ajukanLupaPassword(nim.trim(), noWa.trim());
                JOptionPane.showMessageDialog(frame,
                        "Permintaan terkirim. Tunggu konfirmasi Penanggung Jawab.");
            } catch (SQLException ex) {
                tampilkanError(frame, "Pengajuan gagal", ex);
            }
        });

        frame.getRootPane().setDefaultButton(btnMasuk);
        frame.setVisible(true);
    }

    private static void tampilkanError(JFrame frame, String judul, SQLException ex) {
        // P0001 = pesan dari RAISE EXCEPTION di function database
        String pesan = "P0001".equals(ex.getSQLState())
                ? ex.getMessage().split("\n")[0].replace("ERROR: ", "")
                : "Terjadi kesalahan database: " + ex.getMessage();
        JOptionPane.showMessageDialog(frame, pesan, judul, JOptionPane.ERROR_MESSAGE);
    }

    private static String buatCaptcha() {
        String huruf = "abcdefghjkmnpqrstuvwxyz23456789";
        Random acak = new Random();
        StringBuilder kode = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            kode.append(huruf.charAt(acak.nextInt(huruf.length())));
        }
        return kode.toString();
    }
}