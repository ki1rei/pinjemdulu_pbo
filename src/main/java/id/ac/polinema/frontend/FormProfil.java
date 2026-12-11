package id.ac.polinema.frontend;

import id.ac.polinema.backend.Pengguna;
import id.ac.polinema.backend.PenggunaDAO;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.text.AbstractDocument;

/** Halaman profil dan pengaturan akun pengguna yang sedang masuk. */
public class FormProfil extends JPanel {
    private static final String PREFIX_WA = "+62";
    private final Pengguna pengguna;
    private final JLabel nilaiWa = new JLabel("-");
    private String noWhatsapp;

    public FormProfil(Pengguna pengguna) {
        this.pengguna = pengguna;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        JPanel isi = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 8, 7, 8);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JLabel judul = new JLabel("Profil Pengguna"); //judul profil pengguna
        judul.setFont(judul.getFont().deriveFont(22f));
        c.gridx = 0; c.gridy = 0; c.gridwidth = 3;
        isi.add(judul, c);

        tambahBagian(isi, "IDENTITAS PENGGUNA", 1, c); //bagian identitas pengguna
        tambahBaris(isi, "Nama", pengguna.getNama(), 2, c);
        tambahBaris(isi, "NIM", pengguna.getNim(), 3, c);
        tambahBaris(isi, "Organisasi", pengguna.getOrganisasi(), 4, c);
        tambahBaris(isi, "Role", pengguna.getRole(), 5, c);

        tambahBagian(isi, "INFORMASI AKUN", 6, c);

        // Kolom password dan tombol dipisah agar tidak saling menimpa.
        c.gridx = 0; c.gridy = 7; c.weightx = 0;
        isi.add(new JLabel("Password"), c);
        JTextField passwordTersamarkan = new JTextField("••••••••");
        passwordTersamarkan.setEditable(false);
        passwordTersamarkan.setFocusable(false);
        c.gridx = 1; c.weightx = 1; c.gridwidth = 1;
        isi.add(passwordTersamarkan, c);
        JButton btnUbahPassword = new JButton("Ubah Password");
        c.gridx = 2; c.weightx = 0;
        isi.add(btnUbahPassword, c);
        btnUbahPassword.addActionListener(e -> dialogUbahPassword());

        c.gridx = 0; c.gridy = 8; c.weightx = 0;
        isi.add(new JLabel("Nomor WhatsApp"), c);
        nilaiWa.setPreferredSize(new Dimension(260, 30));
        c.gridx = 1; c.weightx = 1;
        isi.add(nilaiWa, c);
        JButton btnEditWa = new JButton("Edit");
        c.gridx = 2; c.weightx = 0;
        isi.add(btnEditWa, c);
        btnEditWa.addActionListener(e -> dialogEditWhatsapp());

        add(isi, BorderLayout.NORTH);
        muatNoWhatsapp();
    }

    private void tambahBagian(JPanel panel, String teks, int baris, GridBagConstraints c) { // bagian identitas pengguna
        JLabel label = new JLabel(teks);
        label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD, 13f));
        c.gridx = 0; c.gridy = baris; c.gridwidth = 3;
        c.insets = new Insets(18, 8, 5, 8);
        panel.add(label, c);
        c.gridwidth = 1;
        c.insets = new Insets(7, 8, 7, 8);
    }

    private void tambahBaris(JPanel panel, String label, String nilai,
            int baris, GridBagConstraints c) {
        c.gridx = 0; c.gridy = baris; c.weightx = 0;
        panel.add(new JLabel(label), c);
        JTextField field = new JTextField(nilai == null || nilai.isBlank() ? "-" : nilai, 28);
        field.setEditable(false);
        field.setFocusable(false);
        c.gridx = 1; c.gridwidth = 2; c.weightx = 1;
        panel.add(field, c);
        c.gridwidth = 1;
    }

    private void muatNoWhatsapp() {
        try {
            noWhatsapp = PenggunaDAO.ambilNoWhatsapp(pengguna.getNim());
            nilaiWa.setText(noWhatsapp == null || noWhatsapp.isBlank() ? "-" : noWhatsapp);
        } catch (SQLException ex) {
            nilaiWa.setText("Gagal memuat nomor");
            FormLogin.tampilkanError(this, "Gagal memuat profil", ex);
        }
    }

    private void dialogUbahPassword() {
        JDialog dialog = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),
                "Ubah Password", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 14, 8, 14));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JPasswordField saatIni = new JPasswordField(22);
        JPasswordField baru = new JPasswordField(22);
        JPasswordField konfirmasi = new JPasswordField(22);
        tambahPasswordInput(form, "Password saat ini", saatIni, 0, c);
        tambahPasswordInput(form, "Password baru", baru, 2, c);
        tambahPasswordInput(form, "Konfirmasi password baru", konfirmasi, 4, c);

        // Satu-satunya area pesan validasi, tepat di bawah field konfirmasi.
        JLabel pesanValidasi = new JLabel(" ");
        pesanValidasi.setForeground(new java.awt.Color(210, 45, 75));
        c.gridx = 0; c.gridy = 6; c.gridwidth = 3;
        c.insets = new Insets(2, 5, 5, 5);
        form.add(pesanValidasi, c);

        JButton batal = new JButton("Batal");
        JButton kirim = new JButton("Kirim");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(batal);
        actions.add(kirim);
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);

        batal.addActionListener(e -> dialog.dispose());
        kirim.addActionListener(e -> {
            String lama = new String(saatIni.getPassword());
            String passwordBaru = new String(baru.getPassword());
            String ulang = new String(konfirmasi.getPassword());

            if (lama.isEmpty() || passwordBaru.isEmpty() || ulang.isEmpty()) { // validasi semua field wajib diisi
                pesanValidasi.setText("Semua field password wajib diisi.");
                return;
            }
            if (lama.equals(passwordBaru)) { // validasi password baru tidak boleh sama dengan password saat ini
                pesanValidasi.setText("Password baru tidak boleh sama dengan password saat ini.");
                return;
            }
            if (passwordBaru.length() < 8) { // validasi ppassword baru minimal 8 karakter
                pesanValidasi.setText("Password baru minimal 8 karakter.");
                return;
            }
            if (!passwordBaru.equals(ulang)) { // validasi konfirmasi password baru harus sesuai
                pesanValidasi.setText("Konfirmasi password baru tidak sesuai.");
                return;
            }
            
            //if (!passwordBaru.matches(".*[0-9].*")) {
            //     pesanValidasi.setText("Password harus memiliki angka.");
            //     return;
            // }
            pesanValidasi.setText(" "); // validasi meminta persetujuan sebelum mengirim perubahan ke database
            Object[] opsi = {"Kembali", "Kirim"};
            int pilihan = JOptionPane.showOptionDialog(dialog, "Ubah password?",
                    "Konfirmasi", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, opsi, opsi[0]);
            if (pilihan != 1) return;

            try { //validasi jika error
                PenggunaDAO.ubahPasswordProfil(pengguna.getNim(), lama, passwordBaru);
                JOptionPane.showMessageDialog(dialog, "Password berhasil diubah");
                dialog.dispose();
            } catch (SQLException ex) {
                FormLogin.tampilkanError(dialog, "Ubah password gagal", ex);
            }
        });

        dialog.getRootPane().setDefaultButton(kirim);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void tambahPasswordInput(JPanel panel, String label, JPasswordField field,
            int baris, GridBagConstraints c) {
        c.gridx = 0; c.gridy = baris; c.gridwidth = 3; c.weightx = 1;
        c.insets = new Insets(5, 5, 2, 5);
        panel.add(new JLabel(label), c);

        JButton toggle = new JButton("◉");
        toggle.setToolTipText("Tampilkan/sembunyikan password");
        toggle.setFocusable(false);
        char echo = field.getEchoChar();
        toggle.addActionListener(e -> {
            boolean terlihat = field.getEchoChar() != 0;
            field.setEchoChar(terlihat ? (char) 0 : echo);
            toggle.setText(terlihat ? "⊘" : "◉");
        });

        JPanel input = new JPanel(new BorderLayout(5, 0));
        input.add(field, BorderLayout.CENTER);
        input.add(toggle, BorderLayout.EAST);
        c.gridy = baris + 1; c.insets = new Insets(2, 5, 5, 5);
        panel.add(input, c);
    }

    private void dialogEditWhatsapp() {
        JDialog dialog = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),
                "Edit Nomor WhatsApp", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(15, 20, 8, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 5, 6, 5);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        form.add(new JLabel("Nomor WhatsApp"), c);

        JTextField prefix = new JTextField(PREFIX_WA);
        prefix.setEditable(false);
        prefix.setFocusable(false);
        prefix.setHorizontalAlignment(SwingConstants.CENTER);
        prefix.setPreferredSize(new Dimension(52, 30));
        JTextField nomor = new JTextField(20);
        ((AbstractDocument) nomor.getDocument()).setDocumentFilter( // validasi document filter untuk membatasi input angka
                new FormLupaPassword.FilterAngka(13));
        String nomorLama = FormLupaPassword.normalisasiNoWa(noWhatsapp);
        if (nomorLama != null) nomor.setText(nomorLama);
        JPanel inputWa = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        inputWa.add(prefix);
        inputWa.add(nomor);
        c.gridy = 1;
        form.add(inputWa, c);

        JButton batal = new JButton("Batal");
        JButton kirim = new JButton("Kirim");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(batal);
        actions.add(kirim);
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        batal.addActionListener(e -> dialog.dispose());
        kirim.addActionListener(e -> {
            String digit = FormLupaPassword.normalisasiNoWa(nomor.getText()); // validasi memastikan nomor tidak kosong
            if (digit.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Nomor WhatsApp wajib diisi");
                return;
            }
            if (digit.length() < 9 || digit.length() > 12) { //validasi panjang nomor 9-12 digit
                JOptionPane.showMessageDialog(dialog, "Nomor WhatsApp tidak valid");
                return;
            }
            String nomorLamaNormal = FormLupaPassword.normalisasiNoWa(noWhatsapp); // validasi nomor baru tidak boleh sama dengan nomor lama
            if (digit.equals(nomorLamaNormal)) {
                JOptionPane.showMessageDialog(dialog,
                        "Nomor WhatsApp baru tidak boleh sama dengan nomor saat ini");
                return;
            }

            Object[] opsi = {"Kembali", "Kirim"};
            int pilihan = JOptionPane.showOptionDialog(dialog, "Edit nomor WhatsApp?", // validasi konfirmasi sebelum perubahan nomor
                    "Konfirmasi", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, opsi, opsi[0]);
            if (pilihan != 1) return;

            String nomorBaru = PREFIX_WA + digit;
            try { //penanganan kesalahan database
                PenggunaDAO.ubahNoWhatsappProfil(pengguna.getNim(), nomorBaru);
                noWhatsapp = nomorBaru;
                nilaiWa.setText(nomorBaru);
                JOptionPane.showMessageDialog(dialog, "Nomor WhatsApp berhasil diubah");
                dialog.dispose();
            } catch (SQLException ex) {
                FormLogin.tampilkanError(dialog, "Ubah nomor WhatsApp gagal", ex);
            }
        });
        dialog.getRootPane().setDefaultButton(kirim);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
