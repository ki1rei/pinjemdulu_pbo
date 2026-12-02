package id.ac.polinema.frontend;

import id.ac.polinema.backend.PengembalianDAO;
import id.ac.polinema.backend.PengembalianDAO.Pengembalian;
import id.ac.polinema.backend.PengembalianDAO.Status;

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
import java.awt.geom.Path2D;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Halaman "Pengembalian" (Pengajuan Saya > Pengembalian) PinjemDulu.
 * Swing murni, tidak perlu dependency tambahan.
 * Jalankan main() di bawah untuk mencoba.
 */
public class PengembalianFrame extends JFrame {

    private static final Color NAVY = new Color(0x13294B);
    private static final Color BLUE = new Color(0x1E4F9C);
    private static final Color SOFT = new Color(0xDBE8FB);
    private static final Color BG = new Color(0xFAFAFA);
    private static final Color LINE = new Color(0xE8EBF0);
    private static final Color MUTED = new Color(0x8A94A6);
    private static final Color TEXT = new Color(0x1F2937);

    private static final int PER_HALAMAN = 10;
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.of("id", "ID"));
    private static final String[] KOLOM = {"No", "Nama Barang", "Tanggal Mulai", "Tanggal Selesai",
            "Tanggal Dikembalikan", "Jumlah Unit", "Status", "Aksi"};
    private static final String FONT = pilihFont();

    private Status status = Status.MENUNGGU;
    private List<Pengembalian> semua = new ArrayList<>();
    private List<Pengembalian> tampil = new ArrayList<>();
    private String kata = "";
    private int halaman = 1;

    private final Map<Status, Pill> tabTombol = new EnumMap<>(Status.class);
    private final JLabel lblJudul = new JLabel();
    private final JLabel lblInfo = new JLabel();
    private final JPanel pager = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
    private final DefaultTableModel model = new DefaultTableModel(KOLOM, 0);
    private JTable tabel;
    /**
     * NIM peminjam yang datanya ditampilkan (tanpa login).
     * Ganti dengan NIM peminjam yang ada di database.
     */
    private static final String NIM_PEMINJAM = "NIM_UJI_COBA";
    private static final String NAMA_PEMINJAM = "Peminjam";

    public PengembalianFrame() {
        super("Pengembalian - PinjemDulu");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1365, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        add(buatSidebar(), BorderLayout.WEST);
        add(buatKonten(), BorderLayout.CENTER);
        pilihTab(Status.MENUNGGU);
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
        p.add(penuh(menu("\u2022  Pengembalian", true, true)));
        p.add(penuh(menu("Pengajuan PJ", false, false)));
        p.add(penuh(menu("Tata Tertib", false, false)));
        p.add(Box.createVerticalGlue());

        JPanel user = new JPanel(new BorderLayout(12, 0));
        user.setOpaque(false);
        user.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(14, 4, 0, 4)));
        user.add(new Avatar(NAMA_PEMINJAM.substring(0, 1).toUpperCase()), BorderLayout.WEST);
        JPanel info = new JPanel(new GridLayout(2, 1));
        info.setOpaque(false);
        JLabel u1 = new JLabel(NAMA_PEMINJAM);
        u1.setFont(font(Font.BOLD, 14));
        JLabel u2 = new JLabel(NIM_PEMINJAM);
        u2.setFont(font(Font.PLAIN, 13));
        u2.setForeground(new Color(0x6B7280));
        info.add(u1);
        info.add(u2);
        user.add(info, BorderLayout.CENTER);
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

        JLabel top = new JLabel("Pengajuan Saya");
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
        JLabel h1 = new JLabel("Pengembalian");
        h1.setFont(font(Font.BOLD, 26));
        h1.setForeground(NAVY);
        JLabel ket = new JLabel("Pantau status pengembalian dan riwayat pengembalian barangmu.");
        ket.setFont(font(Font.PLAIN, 11));
        ket.setForeground(MUTED);
        ket.setBorder(new EmptyBorder(2, 0, 14, 0));
        atas.add(kiri(h1));
        atas.add(kiri(ket));

        Rounded tabs = new Rounded(Color.WHITE, 12, null);
        tabs.setLayout(new FlowLayout(FlowLayout.LEFT, 2, 4));
        for (Status s : Status.values()) {
            Pill t = new Pill(s.label, 20);
            t.setFont(font(Font.PLAIN, 11));
            t.setForeground(TEXT);
            t.setBorder(new EmptyBorder(8, 12, 8, 12));
            t.addActionListener(e -> pilihTab(s));
            tabTombol.put(s, t);
            tabs.add(t);
        }
        JPanel tabsWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabsWrap.setOpaque(false);
        tabsWrap.add(tabs);
        atas.add(kiri(tabsWrap));
        isi.add(atas, BorderLayout.NORTH);

        Rounded card = new Rounded(Color.WHITE, 14, null);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(0, 0, 18, 0));
        lblJudul.setFont(font(Font.BOLD, 15));
        lblJudul.setForeground(TEXT);
        head.add(lblJudul, BorderLayout.WEST);
        head.add(buatPencarian(), BorderLayout.EAST);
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

        HintField cari = new HintField("Cari barang inventaris");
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
                setForeground(c == 7 ? BLUE : TEXT);
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(0xF3F4F6)), new EmptyBorder(0, 10, 0, 10)));
                return this;
            }
        };
        TableCellRenderer statusRenderer = new StatusRenderer();
        int[] lebar = {40, 150, 125, 130, 175, 105, 100, 130};
        for (int i = 0; i < KOLOM.length; i++) {
            var col = tabel.getColumnModel().getColumn(i);
            col.setCellRenderer(i == 6 ? statusRenderer : teksRenderer);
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
                if (r >= 0 && c == 7 && r < tampil.size()) aksi(tampil.get(r));
            }
        });

        JScrollPane sp = new JScrollPane(tabel);
        sp.setBorder(null);
        sp.setColumnHeaderView(tabel.getTableHeader());
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    // ================= LOGIKA =================
    private void pilihTab(Status s) {
        status = s;
        halaman = 1;
        tabTombol.forEach((k, b) -> b.setWarna(k == s ? SOFT : null, null));
        muatData();
    }

    private void muatData() {
        final Status diminta = status;
        lblInfo.setText("Memuat data...");
        new SwingWorker<List<Pengembalian>, Void>() {
            @Override
            protected List<Pengembalian> doInBackground() throws Exception {
                return PengembalianDAO.cariByStatus(NIM_PEMINJAM, diminta);
            }

            @Override
            protected void done() {
                if (diminta != status) return; // tab sudah berpindah
                try {
                    semua = get();
                } catch (Exception e) {
                    semua = new ArrayList<>();
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(PengembalianFrame.this,
                            "Gagal memuat data pengembalian:\n" + pesanError(e), "Error", JOptionPane.ERROR_MESSAGE);
                }
                refresh();
            }
        }.execute();
    }

    private void refresh() {
        lblJudul.setText("List Barang " + status.label);
        String k = kata.trim().toLowerCase();
        List<Pengembalian> hasil = semua.stream().filter(p -> p.namaBarang().toLowerCase().contains(k)).toList();

        int total = hasil.size();
        int totalHalaman = Math.max(1, (int) Math.ceil(total / (double) PER_HALAMAN));
        halaman = Math.min(Math.max(halaman, 1), totalHalaman);
        int awal = (halaman - 1) * PER_HALAMAN;
        int akhir = Math.min(awal + PER_HALAMAN, total);

        tampil = new ArrayList<>(hasil.subList(awal, akhir));
        model.setRowCount(0);
        int no = awal;
        for (Pengembalian p : tampil) {
            model.addRow(new Object[]{++no, p.namaBarang(), tgl(p.tanggalMulai()), tgl(p.tanggalSelesai()),
                    tgl(p.tanggalDikembalikan()), p.jumlahUnit(), p.status(), aksiTeks(p.status())});
        }
        lblInfo.setText("Menampilkan " + (total == 0 ? 0 : awal + 1) + "-" + akhir + " dari " + total + " pengajuan");
        buatPager(totalHalaman);
    }

    private static String tgl(java.time.LocalDate d) {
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

    private static String aksiTeks(Status s) {
        return switch (s) {
            case TERLAMBAT -> "Ajukan";
            case DITOLAK -> "Ajukan Kembali";
            default -> "Detail";
        };
    }

    private void aksi(Pengembalian p) {
        if (p.status() == Status.TERLAMBAT || p.status() == Status.DITOLAK) ajukan(p);
        else tampilkanDetail(p);
    }

    /** Terlambat -> ajukan pengembalian baru; Ditolak -> ajukan kembali (sp_ajukan_pengembalian). */
    private void ajukan(Pengembalian p) {
        String pesan = "Ajukan pengembalian untuk \"" + p.namaBarang() + "\" (" + p.jumlahUnit() + " unit)?";
        if (p.status() == Status.DITOLAK && p.alasanPenolakan() != null) {
            pesan = "Pengembalian sebelumnya ditolak:\n" + p.alasanPenolakan() + "\n\n" + pesan;
        }
        if (JOptionPane.showConfirmDialog(this, pesan, "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                return PengembalianDAO.ajukanPengembalian(p.idPeminjaman(), NIM_PEMINJAM);
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(PengembalianFrame.this,
                            "Pengembalian berhasil diajukan dan menunggu konfirmasi Penanggung Jawab.");
                    pilihTab(Status.MENUNGGU);
                } catch (Exception e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(PengembalianFrame.this,
                            "Gagal mengajukan pengembalian:\n" + pesanError(e), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void tampilkanDetail(Pengembalian p) {
        StringBuilder sb = new StringBuilder();
        sb.append("Nama Barang: ").append(p.namaBarang());
        sb.append("\nJumlah Unit: ").append(p.jumlahUnit());
        sb.append("\nTanggal Mulai: ").append(tgl(p.tanggalMulai()));
        sb.append("\nTanggal Selesai: ").append(tgl(p.tanggalSelesai()));
        sb.append("\nTanggal Diajukan: ").append(tgl(p.tanggalDiajukan()));
        sb.append("\nTanggal Dikembalikan: ").append(tgl(p.tanggalDikembalikan()));
        sb.append("\nStatus: ").append(p.status().label);
        if (p.kondisiKembali() != null) sb.append("\nKondisi Saat Kembali: ").append(p.kondisiKembali());
        if (p.sanksi() != null) sb.append("\nSanksi: ").append(p.sanksi());
        if (p.namaPemroses() != null) sb.append("\nDiproses Oleh: ").append(p.namaPemroses());
        JOptionPane.showMessageDialog(this, sb.toString(), "Detail Pengembalian", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Ambil baris pertama pesan error database tanpa awalan "ERROR:". */
    static String pesanError(Throwable e) {
        Throwable t = e.getCause() != null ? e.getCause() : e;
        String m = String.valueOf(t.getMessage()).split("\n")[0];
        return m.replaceFirst("^ERROR:\\s*", "");
    }

    // ================= KOMPONEN BANTU =================
    private static String pilihFont() {
        Set<String> ada = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Poppins", "Segoe UI", "Inter"}) if (ada.contains(f)) return f;
        return Font.SANS_SERIF;
    }

    static Font font(int style, int size) {
        return new Font(FONT, style, size);
    }

    static JComponent penuh(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    static JComponent kiri(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static Graphics2D halus(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    static void gambarKosong(Graphics2D g0, int w, int h) {
        Graphics2D g = halus(g0);
        int cx = w / 2, cy = h / 2 - 20;
        g.setColor(new Color(0xB8BDC6));
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawOval(cx - 20, cy - 20, 40, 40);
        g.drawLine(cx + 16, cy + 16, cx + 30, cy + 30);
        g.fillOval(cx - 9, cy - 6, 4, 4);
        g.fillOval(cx + 5, cy - 6, 4, 4);
        g.setColor(new Color(0x4B5563));
        g.setFont(font(Font.PLAIN, 13));
        String s = "Belum ada data untuk ditampilkan";
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, cy + 70);
        g.dispose();
    }

    /** Panel dengan sudut membulat. */
    static class Rounded extends JPanel {
        private final Color warna, garis;
        private final int arc;

        Rounded(Color warna, int arc, Color garis) {
            this.warna = warna;
            this.arc = arc;
            this.garis = garis;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            g2.setColor(warna);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            if (garis != null) {
                g2.setColor(garis);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Tombol datar dengan sudut membulat (dipakai untuk menu, tab, dan pagination). */
    static class Pill extends JButton {
        private Color warna, garis;
        private final int arc;

        Pill(String teks, int arc) {
            super(teks);
            this.arc = arc;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setWarna(Color warna, Color garis) {
            this.warna = warna;
            this.garis = garis;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            if (warna != null) {
                g2.setColor(warna);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            if (garis != null) {
                g2.setColor(garis);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Kolom status berbentuk badge berwarna (digambar langsung di dalam sel). */
    static class StatusRenderer extends DefaultTableCellRenderer {
        private Color bg = SOFT;
        private Color fg = BLUE;
        private String teks = "";

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            super.getTableCellRendererComponent(t, "", sel, false, r, c);
            Status s = (Status) v;
            teks = s.label;
            switch (s) {
                case TERLAMBAT, DITOLAK -> { bg = new Color(0xFDE8E8); fg = new Color(0xC0392B); }
                case DIKEMBALIKAN -> { bg = new Color(0xDFF5E6); fg = new Color(0x1D7A3E); }
                default -> { bg = SOFT; fg = BLUE; }
            }
            setOpaque(true);
            setBackground(sel ? new Color(0xF3F6FC) : Color.WHITE);
            setBorder(new MatteBorder(0, 0, 1, 0, new Color(0xF3F4F6)));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = halus(g);
            g2.setFont(font(Font.PLAIN, 10));
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(teks) + 20;
            int h = fm.getHeight() + 6;
            int x = 10;
            int y = (getHeight() - h) / 2;
            g2.setColor(bg);
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.setColor(fg);
            g2.drawString(teks, x + 10, y + (h + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    static class HintField extends JTextField {
        private final String hint;

        HintField(String hint) {
            this.hint = hint;
            setBorder(null);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = halus(g);
                g2.setColor(MUTED);
                g2.setFont(getFont());
                g2.drawString(hint, getInsets().left, (getHeight() + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2);
                g2.dispose();
            }
        }
    }

    static class Lupa extends JComponent {
        Lupa() {
            setPreferredSize(new Dimension(16, 16));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            g2.setColor(MUTED);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int y = (getHeight() - 16) / 2;
            g2.drawOval(1, y + 1, 9, 9);
            g2.drawLine(10, y + 10, 14, y + 14);
            g2.dispose();
        }
    }

    static class Logo extends JComponent {
        Logo() {
            setPreferredSize(new Dimension(34, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            g2.setColor(BLUE);
            g2.fillRoundRect(0, 0, 33, 33, 10, 10);
            Path2D star = new Path2D.Double();
            for (int i = 0; i < 8; i++) {
                double ang = Math.toRadians(-90 + 45 * i);
                double r = i % 2 == 0 ? 10 : 3.5;
                double x = 17 + r * Math.cos(ang), y = 17 + r * Math.sin(ang);
                if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
            }
            star.closePath();
            g2.setColor(Color.WHITE);
            g2.fill(star);
            g2.dispose();
        }
    }

    static class Avatar extends JComponent {
        private final String teks;

        Avatar(String teks) {
            this.teks = teks;
            setPreferredSize(new Dimension(34, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = halus(g);
            g2.setColor(new Color(0x3B6FE0));
            g2.fillOval(0, 0, 33, 33);
            g2.setColor(Color.WHITE);
            g2.setFont(font(Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(teks, (34 - fm.stringWidth(teks)) / 2, (34 + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    // ================= MAIN =================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PengembalianFrame().setVisible(true));
    }
}
