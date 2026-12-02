package id.ac.polinema.frontend;

import id.ac.polinema.backend.KelolaPengembalianDAO;
import id.ac.polinema.backend.KelolaPengembalianDAO.Data;
import id.ac.polinema.backend.PengembalianDAO.Status;
import id.ac.polinema.frontend.PengembalianFrame.Avatar;
import id.ac.polinema.frontend.PengembalianFrame.HintField;
import id.ac.polinema.frontend.PengembalianFrame.Logo;
import id.ac.polinema.frontend.PengembalianFrame.Lupa;
import id.ac.polinema.frontend.PengembalianFrame.Pill;
import id.ac.polinema.frontend.PengembalianFrame.Rounded;
import id.ac.polinema.frontend.PengembalianFrame.StatusRenderer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static id.ac.polinema.frontend.PengembalianFrame.font;
import static id.ac.polinema.frontend.PengembalianFrame.gambarKosong;
import static id.ac.polinema.frontend.PengembalianFrame.kiri;
import static id.ac.polinema.frontend.PengembalianFrame.penuh;
import static id.ac.polinema.frontend.PengembalianFrame.pesanError;

/**
 * Halaman "Kelola Pengembalian" (Pengelolaan > Kelola Pengembalian) untuk Penanggung Jawab.
 * Tampilannya mengikuti halaman Kelola Peminjaman: daftar pengembalian semua peminjam
 * dengan pencarian nama peminjam dan filter status.
 * Jalankan main() di bawah untuk mencoba.
 */
public class KelolaPengembalianFrame extends JFrame {

    private static final Color NAVY = new Color(0x13294B);
    private static final Color BLUE = new Color(0x1E4F9C);
    private static final Color BG = new Color(0xFAFAFA);
    private static final Color LINE = new Color(0xE8EBF0);
    private static final Color MUTED = new Color(0x8A94A6);
    private static final Color TEXT = new Color(0x1F2937);

    private static final int PER_HALAMAN = 10;
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.of("id", "ID"));
    private static final String[] KOLOM = {"No", "Nama Peminjam", "Barang Dipinjam", "Tanggal Mulai",
            "Tanggal Selesai", "Tanggal Dikembalikan", "Jumlah Unit", "Status", "Aksi"};
    private static final int KOL_STATUS = 7;
    private static final int KOL_AKSI = 8;

    private Status filter = null; // null = semua status
    private List<Data> semua = new ArrayList<>();
    private List<Data> tampil = new ArrayList<>();
    private String kata = "";
    private int halaman = 1;

    private final JLabel lblInfo = new JLabel();
    private final JPanel pager = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
    private final DefaultTableModel model = new DefaultTableModel(KOLOM, 0);
    private JTable tabel;

    public KelolaPengembalianFrame() {
        super("Kelola Pengembalian - PinjemDulu");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1365, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        add(buatSidebar(), BorderLayout.WEST);
        add(buatKonten(), BorderLayout.CENTER);
        muatData();
    }

    // ================= SIDEBAR =================
    private JComponent buatSidebar() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 0, 1, LINE), new EmptyBorder(14, 14, 14, 14)));
        p.setPreferredSize(new Dimension(280, 0));

        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(4, 4, 18, 4));
        brand.add(new Logo(), BorderLayout.WEST);
        JPanel teks = new JPanel(new GridLayout(2, 1));
        teks.setOpaque(false);
        JLabel nama = new JLabel("PinjemDulu");
        nama.setFont(font(Font.BOLD, 22));
        nama.setForeground(NAVY);
        JLabel sub = new JLabel("INVENTARIS OKI KAMPUS");
        sub.setFont(font(Font.BOLD, 8));
        sub.setForeground(MUTED);
        teks.add(nama);
        teks.add(sub);
        brand.add(teks, BorderLayout.CENTER);
        p.add(penuh(brand));

        p.add(penuh(menu("Dashboard", false, false)));
        p.add(penuh(menu("Inventaris", false, false)));
        p.add(penuh(menu("Pengajuan Saya", false, false)));
        p.add(penuh(menu("\u2022  Peminjaman", false, true)));
        p.add(penuh(menu("\u2022  Pengembalian", false, true)));
        p.add(penuh(menu("Pengelolaan", false, false)));
        p.add(penuh(menu("\u2022  Kelola Inventaris", false, true)));
        p.add(penuh(menu("\u2022  Kelola Peminjaman", false, true)));
        p.add(penuh(menu("\u2022  Kelola Pengembalian", true, true)));
        p.add(penuh(menu("\u2022  List Pengajuan PJ", false, true)));
        p.add(penuh(menu("\u2022  Kelola Pengguna", false, true)));
        p.add(penuh(menu("Pengajuan PJ", false, false)));
        p.add(penuh(menu("Tata Tertib", false, false)));
        p.add(Box.createVerticalGlue());

        JPanel user = new JPanel(new BorderLayout(12, 0));
        user.setOpaque(false);
        user.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(14, 4, 0, 4)));
        user.add(new Avatar("PJ"), BorderLayout.WEST);
        JPanel info = new JPanel(new GridLayout(2, 1));
        info.setOpaque(false);
        JLabel u1 = new JLabel("Penanggung Jawab");
        u1.setFont(font(Font.BOLD, 14));
        JLabel u2 = new JLabel("PJ Inventaris");
        u2.setFont(font(Font.PLAIN, 13));
        u2.setForeground(new Color(0x6B7280));
        info.add(u1);
        info.add(u2);
        user.add(info, BorderLayout.CENTER);
        Pill keluar = new Pill("Keluar", 12);
        keluar.setFont(font(Font.PLAIN, 11));
        keluar.setForeground(new Color(0xE5484D));
        keluar.addActionListener(e -> dispose());
        user.add(keluar, BorderLayout.EAST);
        p.add(penuh(user));
        return p;
    }

    private Pill menu(String teks, boolean aktif, boolean sub) {
        Pill b = new Pill(teks, 16);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(font(aktif ? Font.BOLD : Font.PLAIN, sub ? 14 : 15));
        b.setForeground(aktif ? Color.BLACK : new Color(sub ? 0x374151 : 0x6B7280));
        b.setBorder(new EmptyBorder(sub ? 8 : 10, sub ? 22 : 14, sub ? 8 : 10, 14));
        if (aktif) b.setWarna(new Color(0xF1F2F4), null);
        b.addActionListener(e -> {
            if (!aktif) JOptionPane.showMessageDialog(this, "Halaman \"" + teks.replace("\u2022", "").trim()
                    + "\" dikerjakan oleh anggota tim lain.");
        });
        return b;
    }

    // ================= KONTEN =================
    private JComponent buatKonten() {
        JPanel kanan = new JPanel(new BorderLayout());
        kanan.setBackground(BG);

        JLabel top = new JLabel("Kelola Pengembalian");
        top.setOpaque(true);
        top.setBackground(Color.WHITE);
        top.setFont(font(Font.BOLD, 18));
        top.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(18, 26, 18, 26)));
        kanan.add(top, BorderLayout.NORTH);

        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setBackground(BG);
        isi.setBorder(new EmptyBorder(36, 42, 30, 42));

        JPanel atas = new JPanel();
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setOpaque(false);
        JLabel h1 = new JLabel("Kelola Pengembalian");
        h1.setFont(font(Font.BOLD, 26));
        h1.setForeground(NAVY);
        JLabel ket = new JLabel("Pantau dan kelola pengajuan pengembalian barang dari peminjam.");
        ket.setFont(font(Font.PLAIN, 11));
        ket.setForeground(MUTED);
        ket.setBorder(new EmptyBorder(2, 0, 14, 0));
        atas.add(kiri(h1));
        atas.add(kiri(ket));
        isi.add(atas, BorderLayout.NORTH);

        Rounded card = new Rounded(Color.WHITE, 14, null);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(0, 0, 18, 0));
        JLabel judul = new JLabel("List Peminjam");
        judul.setFont(font(Font.BOLD, 15));
        judul.setForeground(TEXT);
        head.add(judul, BorderLayout.WEST);

        JPanel kananHead = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        kananHead.setOpaque(false);
        kananHead.add(buatPencarian());
        kananHead.add(buatFilter());
        head.add(kananHead, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        card.add(buatTabel(), BorderLayout.CENTER);

        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        foot.setBorder(new EmptyBorder(14, 0, 0, 0));
        lblInfo.setFont(font(Font.PLAIN, 10));
        lblInfo.setForeground(MUTED);
        pager.setOpaque(false);
        foot.add(lblInfo, BorderLayout.WEST);
        foot.add(pager, BorderLayout.EAST);
        card.add(foot, BorderLayout.SOUTH);

        isi.add(card, BorderLayout.CENTER);
        kanan.add(isi, BorderLayout.CENTER);
        return kanan;
    }

    private JComponent buatPencarian() {
        Rounded box = new Rounded(Color.WHITE, 34, new Color(0xDFE3EA));
        box.setLayout(new BorderLayout(8, 0));
        box.setBorder(new EmptyBorder(0, 14, 0, 12));
        box.setPreferredSize(new Dimension(260, 34));
        box.add(new Lupa(), BorderLayout.WEST);

        HintField cari = new HintField("Cari nama peminjam");
        cari.setFont(font(Font.PLAIN, 12));
        cari.getDocument().addDocumentListener(new DocumentListener() {
            private void ubah() {
                kata = cari.getText();
                halaman = 1;
                refresh();
            }

            public void insertUpdate(DocumentEvent e) { ubah(); }
            public void removeUpdate(DocumentEvent e) { ubah(); }
            public void changedUpdate(DocumentEvent e) { ubah(); }
        });
        box.add(cari, BorderLayout.CENTER);
        return box;
    }

    /** Tombol filter (ikon corong) -> menu pilihan status. */
    private JComponent buatFilter() {
        Pill b = new Pill("\u25BD", 34);
        b.setPreferredSize(new Dimension(34, 34));
        b.setFont(font(Font.PLAIN, 14));
        b.setForeground(TEXT);
        b.setBorder(new EmptyBorder(0, 0, 0, 0));
        b.setWarna(Color.WHITE, new Color(0xDFE3EA));
        b.setToolTipText("Filter status");
        b.addActionListener(e -> {
            JPopupMenu m = new JPopupMenu();
            m.add(itemFilter("Semua Status", null));
            for (Status s : Status.values()) m.add(itemFilter(s.label, s));
            m.show(b, 0, b.getHeight());
        });
        return b;
    }

    private JMenuItem itemFilter(String teks, Status s) {
        JCheckBoxMenuItem it = new JCheckBoxMenuItem(teks, filter == s);
        it.setFont(font(Font.PLAIN, 12));
        it.addActionListener(e -> {
            filter = s;
            halaman = 1;
            muatData();
        });
        return it;
    }

    private JComponent buatTabel() {
        tabel = new JTable(model) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) gambarKosong((Graphics2D) g, getWidth(), getHeight());
            }
        };
        tabel.setRowHeight(42);
        tabel.setShowGrid(false);
        tabel.setIntercellSpacing(new Dimension(0, 0));
        tabel.setFillsViewportHeight(true);
        tabel.setBackground(Color.WHITE);
        tabel.setSelectionBackground(new Color(0xF3F6FC));
        tabel.setSelectionForeground(TEXT);
        tabel.setFocusable(false);

        TableCellRenderer teksRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, false, r, c);
                setFont(font(Font.PLAIN, 12));
                setForeground(c == KOL_AKSI ? BLUE : TEXT);
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(0xF3F4F6)), new EmptyBorder(0, 10, 0, 10)));
                return this;
            }
        };
        TableCellRenderer statusRenderer = new StatusRenderer();
        int[] lebar = {40, 150, 150, 120, 120, 150, 90, 100, 90};
        for (int i = 0; i < KOLOM.length; i++) {
            var col = tabel.getColumnModel().getColumn(i);
            col.setCellRenderer(i == KOL_STATUS ? statusRenderer : teksRenderer);
            col.setPreferredWidth(lebar[i]);
        }

        JTableHeader h = tabel.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 42));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setOpaque(true);
                setBackground(Color.WHITE);
                setForeground(new Color(0x97A3B8));
                setFont(font(Font.BOLD, 11));
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(0, 10, 0, 10)));
                return this;
            }
        });

        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = tabel.rowAtPoint(e.getPoint());
                int c = tabel.columnAtPoint(e.getPoint());
                if (r >= 0 && c == KOL_AKSI && r < tampil.size()) tampilkanDetail(tampil.get(r));
            }
        });

        JScrollPane sp = new JScrollPane(tabel);
        sp.setBorder(null);
        sp.setColumnHeaderView(tabel.getTableHeader());
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    // ================= LOGIKA =================
    private void muatData() {
        final Status diminta = filter;
        lblInfo.setText("Memuat data...");
        new SwingWorker<List<Data>, Void>() {
            @Override
            protected List<Data> doInBackground() throws Exception {
                return KelolaPengembalianDAO.cariSemua(diminta);
            }

            @Override
            protected void done() {
                if (diminta != filter) return; // filter sudah berganti
                try {
                    semua = get();
                } catch (Exception e) {
                    semua = new ArrayList<>();
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(KelolaPengembalianFrame.this,
                            "Gagal memuat data pengembalian:\n" + pesanError(e), "Error", JOptionPane.ERROR_MESSAGE);
                }
                refresh();
            }
        }.execute();
    }

    private void refresh() {
        String k = kata.trim().toLowerCase();
        List<Data> hasil = semua.stream()
                .filter(d -> d.namaPeminjam() != null && d.namaPeminjam().toLowerCase().contains(k)).toList();

        int total = hasil.size();
        int totalHalaman = Math.max(1, (int) Math.ceil(total / (double) PER_HALAMAN));
        halaman = Math.min(Math.max(halaman, 1), totalHalaman);
        int awal = (halaman - 1) * PER_HALAMAN;
        int akhir = Math.min(awal + PER_HALAMAN, total);

        tampil = new ArrayList<>(hasil.subList(awal, akhir));
        model.setRowCount(0);
        int no = awal;
        for (Data d : tampil) {
            model.addRow(new Object[]{++no, d.namaPeminjam(), d.namaBarang(), tgl(d.tanggalMulai()),
                    tgl(d.tanggalSelesai()), tgl(d.tanggalDikembalikan()), d.jumlahUnit(), d.status(), "Detail"});
        }
        lblInfo.setText("Menampilkan " + (total == 0 ? 0 : awal + 1) + "-" + akhir + " dari " + total + " pengajuan");
        buatPager(totalHalaman);
    }

    private static String tgl(LocalDate d) {
        return d == null ? "-" : FMT.format(d);
    }

    private void buatPager(int totalHalaman) {
        pager.removeAll();
        pager.add(tombolHalaman("\u2039", false, halaman - 1, halaman > 1));
        int akhir = Math.min(totalHalaman, Math.max(1, halaman - 3) + 6);
        int awal = Math.max(1, akhir - 6);
        for (int n = awal; n <= akhir; n++) pager.add(tombolHalaman(String.valueOf(n), n == halaman, n, true));
        pager.add(tombolHalaman("\u203A", false, halaman + 1, halaman < totalHalaman));
        pager.revalidate();
        pager.repaint();
    }

    private Pill tombolHalaman(String teks, boolean aktif, int tujuan, boolean aktifTombol) {
        Pill b = new Pill(teks, 30);
        b.setPreferredSize(new Dimension(30, 30));
        b.setFont(font(aktif ? Font.BOLD : Font.PLAIN, 12));
        b.setBorder(new EmptyBorder(0, 0, 0, 0));
        if (aktif) {
            b.setWarna(NAVY, null);
            b.setForeground(Color.WHITE);
        } else {
            b.setWarna(null, LINE);
            b.setForeground(aktifTombol ? TEXT : new Color(0xC4C9D2));
        }
        b.setEnabled(aktifTombol);
        b.addActionListener(e -> {
            halaman = tujuan;
            refresh();
        });
        return b;
    }

    private void tampilkanDetail(Data d) {
        StringBuilder sb = new StringBuilder();
        sb.append("Nama Peminjam: ").append(d.namaPeminjam());
        sb.append("\nNIM: ").append(d.nimPeminjam());
        sb.append("\nBarang Dipinjam: ").append(d.namaBarang());
        sb.append("\nJumlah Unit: ").append(d.jumlahUnit());
        sb.append("\nTanggal Mulai: ").append(tgl(d.tanggalMulai()));
        sb.append("\nTanggal Selesai: ").append(tgl(d.tanggalSelesai()));
        sb.append("\nTanggal Diajukan: ").append(tgl(d.tanggalDiajukan()));
        sb.append("\nTanggal Dikembalikan: ").append(tgl(d.tanggalDikembalikan()));
        sb.append("\nStatus: ").append(d.status().label);
        if (d.kondisiKembali() != null) sb.append("\nKondisi Saat Kembali: ").append(d.kondisiKembali());
        if (d.sanksi() != null) sb.append("\nSanksi: ").append(d.sanksi());
        if (d.alasanPenolakan() != null) sb.append("\nAlasan Penolakan: ").append(d.alasanPenolakan());
        if (d.namaPemroses() != null) sb.append("\nDiproses Oleh: ").append(d.namaPemroses());
        JOptionPane.showMessageDialog(this, sb.toString(), "Detail Pengembalian", JOptionPane.INFORMATION_MESSAGE);
    }

    // ================= MAIN =================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new KelolaPengembalianFrame().setVisible(true));
    }
}
