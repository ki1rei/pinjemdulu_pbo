package id.ac.polinema.frontend;

import id.ac.polinema.backend.Pengguna;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;

public class FormLogin {
    public static void main(String[] args) {
        JFrame frame = new JFrame("Login PinjemDulu");
        frame.setSize(400, 478);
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
        // NIM hanya boleh angka (juga saat paste), maksimal 20 karakter
        ((AbstractDocument) txtNim.getDocument()).setDocumentFilter(new FormLupaPassword.FilterAngka(20));
        txtNim.setBounds(40, 111, 305, 28);
        frame.add(txtNim);

        // Teks status pengajuan reset password (di bawah NIM, kosong secara default)
        JLabel lblStatusReset = new JLabel("");
        lblStatusReset.setFont(lblStatusReset.getFont().deriveFont(11f));
        lblStatusReset.setBounds(40, 141, 305, 16);
        frame.add(lblStatusReset);

        // NIM selesai diketik (kolom kehilangan fokus) -> cek status pengajuan
        txtNim.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                periksaStatusReset(txtNim, lblStatusReset);
            }
        });
        // NIM diubah -> hapus teks status lama agar tidak salah tampil
        txtNim.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { lblStatusReset.setText(""); }
            @Override public void removeUpdate(DocumentEvent e) { lblStatusReset.setText(""); }
            @Override public void changedUpdate(DocumentEvent e) { lblStatusReset.setText(""); }
        });

        // Input Password + Tombol Show
        JLabel lblPassword = new JLabel("Password");
        lblPassword.setBounds(40, 166, 100, 20);
        frame.add(lblPassword);

        JPasswordField txtPassword = new JPasswordField();
        txtPassword.setBounds(40, 189, 220, 28);
        frame.add(txtPassword);

        JButton btnShow = new JButton("Show");
        btnShow.setBounds(268, 189, 77, 28);
        frame.add(btnShow);

        // Tombol Lupa Password
        JButton btnLupaPassword = new JButton("Lupa Password?");
        btnLupaPassword.setBounds(195, 226, 150, 26);
        frame.add(btnLupaPassword);

        // Input Captcha + Tombol Refresh
        JLabel lblCaptcha = new JLabel("Captcha");
        lblCaptcha.setBounds(40, 262, 100, 20);
        frame.add(lblCaptcha);

        JTextField txtKodeCaptcha = new JTextField(buatCaptcha());
        txtKodeCaptcha.setEditable(false);
        txtKodeCaptcha.setHorizontalAlignment(JTextField.CENTER);
        txtKodeCaptcha.setBounds(40, 285, 220, 28);
        frame.add(txtKodeCaptcha);

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.setBounds(268, 285, 77, 28);
        frame.add(btnRefresh);

        JTextField txtInputCaptcha = new JTextField();
        txtInputCaptcha.setBounds(40, 321, 305, 28);
        frame.add(txtInputCaptcha);

        // Tombol Masuk
        JButton btnMasuk = new JButton("Masuk");
        btnMasuk.setBounds(40, 368, 305, 32);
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
                // Login berhasil: buka form utama, bukan menampilkan popup sambutan.
                Pengguna user = Pengguna.login(nim, password);
                FormUtama formUtama = new FormUtama(user);
                formUtama.setVisible(true);
                frame.dispose();
            } catch (SQLException ex) {
                tampilkanError(frame, "Login gagal", ex);
                btnRefresh.doClick();
            }
        });

        btnLupaPassword.addActionListener(e -> {
            new FormLupaPassword(frame, txtNim.getText().trim()).setVisible(true);
            // dialog ditutup -> segarkan status (pengajuan baru langsung tampil merah)
            periksaStatusReset(txtNim, lblStatusReset);
        });

        frame.getRootPane().setDefaultButton(btnMasuk);
        frame.setVisible(true);
    }

    // Memeriksa status pengajuan reset password di background agar form tidak macet.
    private static void periksaStatusReset(JTextField txtNim, JLabel lblStatus) {
        String nim = txtNim.getText().trim();
        if (nim.isEmpty()) {
            lblStatus.setText("");
            return;
        }
        new SwingWorker<Pengguna.StatusReset, Void>() {
            @Override
            protected Pengguna.StatusReset doInBackground() throws Exception {
                return Pengguna.cekStatusReset(nim);
            }

            @Override
            protected void done() {
                // abaikan hasil lama kalau NIM sudah diganti saat query berjalan
                if (!nim.equals(txtNim.getText().trim())) {
                    return;
                }
                try {
                    tampilkanStatusReset(lblStatus, get());
                } catch (Exception ex) {
                    // gagal cek -> tidak menampilkan apa pun, login tetap normal
                    lblStatus.setText("");
                }
            }
        }.execute();
    }

    private static void tampilkanStatusReset(JLabel lbl, Pengguna.StatusReset status) {
        switch (status) {
            case DISETUJUI -> {
                lbl.setForeground(new Color(0, 128, 0));
                lbl.setText("Password sudah direset menyesuaikan NIM");
            }
            case MENUNGGU -> {
                lbl.setForeground(new Color(200, 0, 0));
                lbl.setText("Pengajuan reset password belum disetujui");
            }
            default -> lbl.setText("");
        }
    }

    static void tampilkanError(Component frame, String judul, SQLException ex) {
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