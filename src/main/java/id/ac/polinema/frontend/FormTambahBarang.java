package id.ac.polinema.frontend;

import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/**
 * Form Tambah Barang dibuat sebagai JPanel agar dapat ditampilkan
 * di area konten FormUtama bersama sidebar.
 */
public class FormTambahBarang extends JPanel {

    public FormTambahBarang() {
        this("-");
    }

    public FormTambahBarang(String namaOrganisasi) {
        setPreferredSize(new Dimension(900, 620));
        setMinimumSize(new Dimension(900, 620));
        setLayout(null);

        JLabel lblJudul = new JLabel("Tambah Barang");
        lblJudul.setBounds(30, 15, 300, 30);
        add(lblJudul);

        JLabel lblSub = new JLabel("Isi detail informasi barang inventaris yang akan ditambahkan ke sistem");
        lblSub.setBounds(30, 45, 600, 25);
        add(lblSub);

        JLabel lblOrg = new JLabel("Organisasi Pengelola");
        lblOrg.setBounds(30, 90, 200, 25);
        add(lblOrg);
        JTextField txtOrg = new JTextField(namaOrganisasi);
        txtOrg.setEditable(false);
        txtOrg.setBounds(30, 115, 400, 30);
        add(txtOrg);

        JLabel lblNama = new JLabel("Nama Barang *");
        lblNama.setBounds(30, 155, 200, 25);
        add(lblNama);
        JTextField txtNama = new JTextField();
        txtNama.setBounds(30, 180, 400, 30);
        add(txtNama);

        JLabel lblJumlah = new JLabel("Jumlah Unit *");
        lblJumlah.setBounds(30, 220, 200, 25);
        add(lblJumlah);
        JTextField txtJumlah = new JTextField("1");
        txtJumlah.setBounds(30, 245, 400, 30);
        add(txtJumlah);

        JLabel lblKategori = new JLabel("Kategori *");
        lblKategori.setBounds(30, 285, 200, 25);
        add(lblKategori);
        JComboBox<String> cbKategori = new JComboBox<>(new String[]{"Elektronik", "Bendera"});
        cbKategori.setBounds(30, 310, 400, 30);
        add(cbKategori);

        JLabel lblKondisi = new JLabel("Kondisi *");
        lblKondisi.setBounds(30, 350, 200, 25);
        add(lblKondisi);
        JRadioButton rbBaik = new JRadioButton("Baik", true);
        rbBaik.setBounds(30, 375, 80, 25);
        add(rbBaik);
        JRadioButton rbRusak = new JRadioButton("Rusak");
        rbRusak.setBounds(120, 375, 80, 25);
        add(rbRusak);
        ButtonGroup grup = new ButtonGroup();
        grup.add(rbBaik);
        grup.add(rbRusak);

        JLabel lblDeskripsi = new JLabel("Deskripsi");
        lblDeskripsi.setBounds(30, 410, 200, 25);
        add(lblDeskripsi);
        JTextArea txtDeskripsi = new JTextArea();
        JScrollPane spDeskripsi = new JScrollPane(txtDeskripsi);
        spDeskripsi.setBounds(30, 435, 400, 80);
        add(spDeskripsi);

        JLabel lblFoto = new JLabel("Foto Barang");
        lblFoto.setBounds(480, 90, 200, 25);
        add(lblFoto);
        JPanel areaFoto = new JPanel();
        areaFoto.setBorder(BorderFactory.createLineBorder(java.awt.Color.GRAY));
        areaFoto.setBounds(480, 115, 380, 200);
        add(areaFoto);
        JLabel lblUpload = new JLabel("Seret file ke sini, atau Pilih File");
        areaFoto.add(lblUpload);

        JButton btnBatal = new JButton("Batal");
        btnBatal.setBounds(620, 535, 100, 30);
        add(btnBatal);
        JButton btnTambah = new JButton("Tambah Barang");
        btnTambah.setBounds(730, 535, 130, 30);
        add(btnTambah);
    }

    // Untuk pengujian tampilan form secara mandiri.
    public static void main(String[] args) {
        JFrame frame = new JFrame("Tambah Barang");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(new FormTambahBarang());
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
