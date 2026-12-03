package id.ac.polinema.frontend;

import id.ac.polinema.backend.Pengguna;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Dialog Lupa Password: NIM dan nomor WhatsApp diisi sekaligus.
 * Data dikirim ke backend lewat Pengguna.ajukanLupaPassword(), lalu muncul
 * di halaman Penanggung Jawab (v_request_password_detail).
 */
public class FormLupaPassword extends JDialog {

    private static final String PREFIX_WA = "+62";
    private static final int MAKS_NIM = 20;          // sesuai varchar(20) di tabel
    private static final int MAKS_INPUT_WA = 13;     // toleransi bila user mengetik 0 / 62 di depan
    private static final int MIN_DIGIT_WA = 9;       // digit setelah +62
    private static final int MAKS_DIGIT_WA = 12;

    private final JTextField txtNim = new JTextField();
    private final JTextField txtWa = new JTextField();

    public FormLupaPassword(JFrame parent, String nimAwal) {
        super(parent, "Lupa Password", true);
        setSize(400, 330);
        setLocationRelativeTo(parent);
        setResizable(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(null);

        JLabel lblJudul = new JLabel("LUPA PASSWORD");
        lblJudul.setBounds(40, 25, 305, 25);
        add(lblJudul);

        JLabel lblInfo = new JLabel("Masukkan NIM dan nomor WhatsApp yang terdaftar");
        lblInfo.setBounds(40, 48, 320, 20);
        add(lblInfo);

        // NIM: hanya angka
        JLabel lblNim = new JLabel("NIM");
        lblNim.setBounds(40, 88, 100, 20);
        add(lblNim);

        ((AbstractDocument) txtNim.getDocument()).setDocumentFilter(new FilterAngka(MAKS_NIM));
        txtNim.setText(nimAwal == null ? "" : nimAwal);
        txtNim.setBounds(40, 111, 305, 28);
        add(txtNim);

        // WhatsApp: +62 sudah terisi, user hanya mengetik sisanya (angka)
        JLabel lblWa = new JLabel("Nomor WhatsApp");
        lblWa.setBounds(40, 148, 150, 20);
        add(lblWa);

        JTextField txtPrefix = new JTextField(PREFIX_WA);
        txtPrefix.setEditable(false);
        txtPrefix.setFocusable(false);
        txtPrefix.setHorizontalAlignment(JTextField.CENTER);
        txtPrefix.setBounds(40, 171, 50, 28);
        add(txtPrefix);

        ((AbstractDocument) txtWa.getDocument()).setDocumentFilter(new FilterAngka(MAKS_INPUT_WA));
        txtWa.setBounds(96, 171, 249, 28);
        add(txtWa);

        JLabel lblCatatan = new JLabel("Cukup isi angka setelah +62, tanpa 0 di depan");
        lblCatatan.setEnabled(false);
        lblCatatan.setBounds(40, 203, 305, 20);
        add(lblCatatan);

        JButton btnBatal = new JButton("Batal");
        btnBatal.setBounds(40, 245, 145, 32);
        add(btnBatal);

        JButton btnKirim = new JButton("Kirim");
        btnKirim.setBounds(200, 245, 145, 32);
        add(btnKirim);

        btnBatal.addActionListener(e -> dispose());
        btnKirim.addActionListener(e -> kirim());
        getRootPane().setDefaultButton(btnKirim);
    }

    private void kirim() {
        String nim = txtNim.getText().trim();
        String digitWa = normalisasiNoWa(txtWa.getText());

        String galat = validasi(nim, digitWa);
        if (galat != null) {
            JOptionPane.showMessageDialog(this, galat, "Data belum lengkap",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // Data dikirim ke backend; database memeriksa NIM dan nomor WhatsApp-nya.
            Pengguna.ajukanLupaPassword(nim, PREFIX_WA + digitWa);
            JOptionPane.showMessageDialog(this,
                    "Permintaan terkirim. Tunggu konfirmasi Penanggung Jawab.");
            dispose();
        } catch (SQLException ex) {
            // Dialog tetap terbuka supaya user bisa memperbaiki isiannya
            FormLogin.tampilkanError(this, "Pengajuan gagal", ex);
        }
    }

    /** Ambil angkanya saja, buang 62 / 0 di depan karena +62 sudah diisi sistem. */
    static String normalisasiNoWa(String input) {
        String angka = input == null ? "" : input.replaceAll("\\D", "");
        if (angka.startsWith("62")) {
            angka = angka.substring(2);
        }
        return angka.replaceFirst("^0+", "");
    }

    /** Mengembalikan pesan kesalahan, atau null kalau isiannya valid. */
    static String validasi(String nim, String digitWa) {
        if (nim.isEmpty()) {
            return "NIM wajib diisi";
        }
        if (digitWa.isEmpty()) {
            return "Nomor WhatsApp wajib diisi";
        }
        if (digitWa.length() < MIN_DIGIT_WA || digitWa.length() > MAKS_DIGIT_WA) {
            return "Nomor WhatsApp tidak valid";
        }
        return null;
    }

    /** Hanya menerima angka (juga saat paste) dan membatasi panjang. */
    static class FilterAngka extends DocumentFilter {
        private final int maks;

        FilterAngka(int maks) {
            this.maks = maks;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
                throws BadLocationException {
            replace(fb, offset, 0, text, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            String angka = text == null ? "" : text.replaceAll("\\D", "");
            int sisa = maks - (fb.getDocument().getLength() - length);
            if (angka.length() > sisa) {
                angka = angka.substring(0, Math.max(sisa, 0));
            }
            super.replace(fb, offset, length, angka, attrs);
        }
    }
}
