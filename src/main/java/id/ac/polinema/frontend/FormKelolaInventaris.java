package id.ac.polinema.frontend;

import id.ac.polinema.backend.Inventaris;
import id.ac.polinema.backend.Kategori;
import id.ac.polinema.backend.Kategori.InfoKategori;
import id.ac.polinema.backend.SupabaseStorage;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;

public class FormKelolaInventaris extends JPanel {

    private static final long BATAS_UKURAN_FOTO = 2L * 1024L * 1024L;
    private static final int BARIS_PER_HALAMAN = 8;
    private static final String PLACEHOLDER_KATEGORI = "Pilih kategori";
    private static final HttpClient HTTP_CLIENT_GAMBAR = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    // Palet warna sesuai desain web PinjemDulu
    private static final Color BG_HALAMAN = new Color(0xF8, 0xFA, 0xFC);
    private static final Color BG_KARTU = Color.WHITE;
    private static final Color BORDER_KARTU = new Color(0xE2, 0xE8, 0xF0);
    private static final Color GARIS_PEMISAH = new Color(0xF1, 0xF5, 0xF9);
    private static final Color WARNA_PRIMER = new Color(0x0F, 0x29, 0x4A);
    private static final Color WARNA_PRIMER_HOVER = new Color(0x1E, 0x3A, 0x5F);
    private static final Color TEKS_UTAMA = new Color(0x0F, 0x17, 0x2A);
    private static final Color TEKS_SEKUNDER = new Color(0x64, 0x74, 0x8B);
    private static final Color TEKS_HEADER_TABEL = new Color(0x94, 0xA3, 0xB8);

    private static final Color TAB_AKTIF_BG = new Color(0xDB, 0xEA, 0xFE);
    private static final Color TAB_AKTIF_FG = new Color(0x1E, 0x3A, 0x8A);

    private static final Color BADGE_BIRU_BG = new Color(0xDB, 0xEA, 0xFE);
    private static final Color BADGE_BIRU_FG = new Color(0x1D, 0x4E, 0xD8);
    private static final Color BADGE_HIJAU_BG = new Color(0xDC, 0xFC, 0xE7);
    private static final Color BADGE_HIJAU_FG = new Color(0x15, 0x80, 0x3D);
    private static final Color BADGE_ORANYE_BG = new Color(0xFF, 0xED, 0xD5);
    private static final Color BADGE_ORANYE_FG = new Color(0xC2, 0x41, 0x0C);
    private static final Color BADGE_MERAH_BG = new Color(0xFE, 0xE2, 0xE2);
    private static final Color BADGE_MERAH_FG = new Color(0xB9, 0x1C, 0x1C);
    private static final Color IKON_DISABLED = new Color(0xCB, 0xD5, 0xE1);

    private final int idOrganisasi;
    private final String namaOrganisasi;
    private final String nimPJ;

    private Font fontJudul;
    private Font fontSubjudul;
    private Font fontHeadingKartu;
    private Font fontReguler;
    private Font fontTebal;
    private Font fontKecil;

    // State filter & pagination inventaris
    private String filterKategori = "Semua";
    private String filterKondisi = "Semua";
    private String filterStatus = "Semua";
    private int halamanSaatIni = 1;
    private List<Inventaris> semuaInventaris = new ArrayList<>();
    private List<Inventaris> inventarisHalamanIni = new ArrayList<>();
    private Map<String, Integer> daftarKategori = new LinkedHashMap<>();

    // Komponen tab & kartu
    private JLabel lblSubjudul;
    private TombolBulat btnTabInventaris;
    private TombolBulat btnTabKategori;
    private CardLayout cardKonten;
    private JPanel panelKontenTab;

    // Komponen tab Inventaris
    private PlaceholderTextField txtCari;
    private TombolBulat btnFilter;
    private JTable tabelInventaris;
    private InventarisTableModel modelInventaris;
    private JPanel panelPagination;
    private JLabel lblInfoKosong;

    // State & komponen tab Kategori
    private int halamanKategoriSaatIni = 1;
    private List<InfoKategori> semuaInfoKategori = new ArrayList<>();
    private List<InfoKategori> kategoriFiltered = new ArrayList<>();
    private List<InfoKategori> kategoriHalamanIni = new ArrayList<>();
    private PlaceholderTextField txtCariKategori;
    private JTable tabelKategori;
    private KategoriTableModel modelKategori;
    private JPanel panelPaginationKategori;
    private JLabel lblInfoKosongKategori;

    public FormKelolaInventaris(int idOrganisasi, String namaOrganisasi, String nimPJ) {
        this.idOrganisasi = idOrganisasi;
        this.namaOrganisasi = namaOrganisasi;
        this.nimPJ = nimPJ;

        inisialisasiFont();
        setLayout(new BorderLayout());
        setBackground(BG_HALAMAN);
        setBorder(new EmptyBorder(24, 28, 16, 28));

        buatTampilan();
        muatKategori();
        loadData();
    }

    private void inisialisasiFont() {
        muatFontDariResource("/fonts/Poppins-Regular.ttf");
        muatFontDariResource("/fonts/Poppins-Medium.ttf");
        muatFontDariResource("/fonts/Poppins-SemiBold.ttf");
        muatFontDariResource("/fonts/Poppins-Bold.ttf");

        String namaFont = pilihNamaFont();
        fontJudul = new Font(namaFont, Font.BOLD, 22);
        fontSubjudul = new Font(namaFont, Font.PLAIN, 13);
        fontHeadingKartu = new Font(namaFont, Font.BOLD, 15);
        fontReguler = new Font(namaFont, Font.PLAIN, 13);
        fontTebal = new Font(namaFont, Font.BOLD, 13);
        fontKecil = new Font(namaFont, Font.PLAIN, 11);
    }

    private void muatFontDariResource(String path) {
        try (InputStream is = FormKelolaInventaris.class.getResourceAsStream(path)) {
            if (is != null) {
                Font f = Font.createFont(Font.TRUETYPE_FONT, is);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            }
        } catch (Exception ignored) {
        }
    }

    private String pilihNamaFont() {
        String[] tersedia = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String nama : tersedia) {
            if ("Poppins".equalsIgnoreCase(nama)) {
                return nama;
            }
        }
        for (String nama : tersedia) {
            if ("Segoe UI".equalsIgnoreCase(nama)) {
                return nama;
            }
        }
        return new JLabel().getFont().getFamily();
    }

    private void buatTampilan() {
        JPanel kontainerUtama = new JPanel(new BorderLayout(0, 18));
        kontainerUtama.setOpaque(false);

        // 1. Header halaman + Tab switcher (Inventaris | Kategori)
        JPanel bagianAtas = new JPanel();
        bagianAtas.setOpaque(false);
        bagianAtas.setLayout(new BoxLayout(bagianAtas, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel("Kelola Inventaris");
        lblJudul.setFont(fontJudul);
        lblJudul.setForeground(TEKS_UTAMA);
        lblJudul.setAlignmentX(Component.LEFT_ALIGNMENT);

        String subteks = (namaOrganisasi != null && !namaOrganisasi.isBlank())
                ? "Kelola Inventaris OKI Anda — " + namaOrganisasi
                : "Kelola Inventaris OKI Anda.";
        lblSubjudul = new JLabel(subteks);
        lblSubjudul.setFont(fontSubjudul);
        lblSubjudul.setForeground(TEKS_SEKUNDER);
        lblSubjudul.setAlignmentX(Component.LEFT_ALIGNMENT);

        bagianAtas.add(lblJudul);
        bagianAtas.add(Box.createVerticalStrut(4));
        bagianAtas.add(lblSubjudul);
        bagianAtas.add(Box.createVerticalStrut(16));

        PanelBulat pembungkusTab = new PanelBulat(14, BG_KARTU, BORDER_KARTU);
        pembungkusTab.setLayout(new FlowLayout(FlowLayout.LEFT, 4, 4));
        pembungkusTab.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnTabInventaris = new TombolBulat("Inventaris", 10, TAB_AKTIF_BG, TAB_AKTIF_FG, TAB_AKTIF_BG, null);
        btnTabInventaris.setFont(fontTebal);
        btnTabInventaris.setMargin(new Insets(7, 16, 7, 16));

        btnTabKategori = new TombolBulat("Kategori", 10, BG_KARTU, TEKS_SEKUNDER, GARIS_PEMISAH, null);
        btnTabKategori.setFont(fontReguler);
        btnTabKategori.setMargin(new Insets(7, 16, 7, 16));

        btnTabInventaris.addActionListener(e -> pindahTab(true));
        btnTabKategori.addActionListener(e -> pindahTab(false));

        pembungkusTab.add(btnTabInventaris);
        pembungkusTab.add(btnTabKategori);
        pembungkusTab.setMaximumSize(pembungkusTab.getPreferredSize());

        bagianAtas.add(pembungkusTab);
        kontainerUtama.add(bagianAtas, BorderLayout.NORTH);

        // 2. Konten Tab (CardLayout)
        cardKonten = new CardLayout();
        panelKontenTab = new JPanel(cardKonten);
        panelKontenTab.setOpaque(false);
        panelKontenTab.add(buatKartuInventaris(), "inventaris");
        panelKontenTab.add(buatKartuKategori(), "kategori");
        kontainerUtama.add(panelKontenTab, BorderLayout.CENTER);

        // 3. Footer halaman
        JLabel lblFooter = new JLabel("© 2026. PinjemDulu - All Rights Reserved.", SwingConstants.CENTER);
        lblFooter.setFont(fontKecil);
        lblFooter.setForeground(TEKS_HEADER_TABEL);
        lblFooter.setBorder(new EmptyBorder(8, 0, 0, 0));
        kontainerUtama.add(lblFooter, BorderLayout.SOUTH);

        add(kontainerUtama, BorderLayout.CENTER);
    }

    private void pindahTab(boolean keInventaris) {
        if (keInventaris) {
            btnTabInventaris.setWarna(TAB_AKTIF_BG, TAB_AKTIF_FG, TAB_AKTIF_BG);
            btnTabInventaris.setFont(fontTebal);
            btnTabKategori.setWarna(BG_KARTU, TEKS_SEKUNDER, GARIS_PEMISAH);
            btnTabKategori.setFont(fontReguler);
            lblSubjudul.setText((namaOrganisasi != null && !namaOrganisasi.isBlank())
                    ? "Kelola Inventaris OKI Anda — " + namaOrganisasi
                    : "Kelola Inventaris OKI Anda.");
            cardKonten.show(panelKontenTab, "inventaris");
        } else {
            btnTabKategori.setWarna(TAB_AKTIF_BG, TAB_AKTIF_FG, TAB_AKTIF_BG);
            btnTabKategori.setFont(fontTebal);
            btnTabInventaris.setWarna(BG_KARTU, TEKS_SEKUNDER, GARIS_PEMISAH);
            btnTabInventaris.setFont(fontReguler);
            lblSubjudul.setText("Kelola Kategori Inventaris OKI Anda.");
            muatKategori();
            cardKonten.show(panelKontenTab, "kategori");
        }
    }

    private JPanel buatKartuInventaris() {
        PanelBulat kartu = new PanelBulat(16, BG_KARTU, BORDER_KARTU);
        kartu.setLayout(new BorderLayout(0, 14));
        kartu.setBorder(new EmptyBorder(20, 24, 18, 24));

        // Header kartu: Judul kiri, Toolbar kanan
        JPanel headerKartu = new JPanel(new BorderLayout(12, 8));
        headerKartu.setOpaque(false);

        JLabel lblJudulKartu = new JLabel("List Barang Inventaris");
        lblJudulKartu.setFont(fontHeadingKartu);
        lblJudulKartu.setForeground(TEKS_UTAMA);
        headerKartu.add(lblJudulKartu, BorderLayout.WEST);

        JPanel toolbarKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbarKanan.setOpaque(false);

        // Search box bulat
        PanelBulat kotakCari = new PanelBulat(18, BG_KARTU, BORDER_KARTU);
        kotakCari.setLayout(new BorderLayout(6, 0));
        kotakCari.setBorder(new EmptyBorder(5, 12, 5, 12));

        JButton btnIkonCari = new JButton(new IkonVektor(IkonVektor.Jenis.CARI, 15, TEKS_SEKUNDER));
        btnIkonCari.setBorderPainted(false);
        btnIkonCari.setContentAreaFilled(false);
        btnIkonCari.setFocusPainted(false);
        btnIkonCari.setMargin(new Insets(0, 0, 0, 0));
        btnIkonCari.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnIkonCari.setToolTipText("Cari barang");

        txtCari = new PlaceholderTextField("Cari barang inventaris", 15);
        txtCari.setFont(fontReguler);
        txtCari.setForeground(TEKS_UTAMA);
        txtCari.setBorder(null);
        txtCari.setOpaque(false);

        ActionListener aksiCari = e -> {
            halamanSaatIni = 1;
            loadData();
        };
        txtCari.addActionListener(aksiCari);
        btnIkonCari.addActionListener(aksiCari);

        kotakCari.add(btnIkonCari, BorderLayout.WEST);
        kotakCari.add(txtCari, BorderLayout.CENTER);

        // Tombol filter
        btnFilter = new TombolBulat("", 18, BG_KARTU, TEKS_UTAMA, GARIS_PEMISAH, BORDER_KARTU);
        btnFilter.setIcon(new IkonVektor(IkonVektor.Jenis.FILTER, 15, TEKS_SEKUNDER));
        btnFilter.setPreferredSize(new Dimension(36, 36));
        btnFilter.setToolTipText("Filter Barang Inventaris");
        btnFilter.addActionListener(e -> tampilkanModalFilter());

        // Tombol + Tambah Inventaris
        TombolBulat btnTambah = new TombolBulat("Tambah Inventaris", 18, WARNA_PRIMER, Color.WHITE,
                WARNA_PRIMER_HOVER, null);
        btnTambah.setIcon(new IkonVektor(IkonVektor.Jenis.TAMBAH, 14, Color.WHITE));
        btnTambah.setIconTextGap(8);
        btnTambah.setFont(fontTebal);
        btnTambah.setMargin(new Insets(8, 16, 8, 18));
        btnTambah.addActionListener(e -> tambahBarang());

        toolbarKanan.add(kotakCari);
        toolbarKanan.add(btnFilter);
        toolbarKanan.add(btnTambah);
        headerKartu.add(toolbarKanan, BorderLayout.EAST);

        kartu.add(headerKartu, BorderLayout.NORTH);

        // Tabel Inventaris
        modelInventaris = new InventarisTableModel();
        tabelInventaris = new JTable(modelInventaris);
        konfigurasiTabel(tabelInventaris);

        tabelInventaris.getColumnModel().getColumn(0).setPreferredWidth(44);
        tabelInventaris.getColumnModel().getColumn(0).setMaxWidth(56);
        tabelInventaris.getColumnModel().getColumn(1).setPreferredWidth(195);
        tabelInventaris.getColumnModel().getColumn(2).setPreferredWidth(115);
        tabelInventaris.getColumnModel().getColumn(3).setPreferredWidth(90);
        tabelInventaris.getColumnModel().getColumn(4).setPreferredWidth(90);
        tabelInventaris.getColumnModel().getColumn(5).setPreferredWidth(100);
        tabelInventaris.getColumnModel().getColumn(6).setPreferredWidth(110);
        tabelInventaris.getColumnModel().getColumn(6).setMinWidth(105);

        DefaultTableCellRenderer tengahRenderer = buatCellRenderer(SwingConstants.CENTER, TEKS_SEKUNDER);
        DefaultTableCellRenderer kiriRenderer = buatCellRenderer(SwingConstants.LEFT, TEKS_UTAMA);
        tabelInventaris.getColumnModel().getColumn(0).setCellRenderer(tengahRenderer);
        tabelInventaris.getColumnModel().getColumn(1).setCellRenderer(kiriRenderer);
        tabelInventaris.getColumnModel().getColumn(2).setCellRenderer(new BadgeCellRenderer(true));
        tabelInventaris.getColumnModel().getColumn(3).setCellRenderer(tengahRenderer);
        tabelInventaris.getColumnModel().getColumn(4).setCellRenderer(new BadgeCellRenderer(false));
        tabelInventaris.getColumnModel().getColumn(5).setCellRenderer(new BadgeCellRenderer(false));

        AksiCellEditorRenderer aksiRenderer = new AksiCellEditorRenderer();
        tabelInventaris.getColumnModel().getColumn(6).setCellRenderer(aksiRenderer);
        tabelInventaris.getColumnModel().getColumn(6).setCellEditor(new AksiCellEditorRenderer());

        // Double click baris untuk membuka detail
        tabelInventaris.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabelInventaris.getSelectedRow() != -1) {
                    int col = tabelInventaris.columnAtPoint(e.getPoint());
                    if (col != 6) {
                        detailBarang(inventarisHalamanIni.get(tabelInventaris.getSelectedRow()));
                    }
                }
            }
        });

        JScrollPane scrollTabel = new JScrollPane(tabelInventaris);
        scrollTabel.setBorder(BorderFactory.createEmptyBorder());
        scrollTabel.getViewport().setBackground(BG_KARTU);
        scrollTabel.setBackground(BG_KARTU);

        lblInfoKosong = new JLabel("Belum ada data inventaris yang sesuai.", SwingConstants.CENTER);
        lblInfoKosong.setFont(fontReguler);
        lblInfoKosong.setForeground(TEKS_SEKUNDER);
        lblInfoKosong.setBorder(new EmptyBorder(16, 0, 16, 0));
        lblInfoKosong.setVisible(false);

        JPanel panelTengah = new JPanel(new BorderLayout());
        panelTengah.setOpaque(false);
        panelTengah.add(scrollTabel, BorderLayout.CENTER);
        panelTengah.add(lblInfoKosong, BorderLayout.SOUTH);

        kartu.add(panelTengah, BorderLayout.CENTER);

        // Pagination footer
        panelPagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        panelPagination.setOpaque(false);
        kartu.add(panelPagination, BorderLayout.SOUTH);

        return kartu;
    }

    private JPanel buatKartuKategori() {
        PanelBulat kartu = new PanelBulat(16, BG_KARTU, BORDER_KARTU);
        kartu.setLayout(new BorderLayout(0, 14));
        kartu.setBorder(new EmptyBorder(20, 24, 18, 24));

        JPanel headerKartu = new JPanel(new BorderLayout(12, 8));
        headerKartu.setOpaque(false);

        JLabel lblJudulKartu = new JLabel("List Kategori");
        lblJudulKartu.setFont(fontHeadingKartu);
        lblJudulKartu.setForeground(TEKS_UTAMA);
        headerKartu.add(lblJudulKartu, BorderLayout.WEST);

        JPanel toolbarKanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbarKanan.setOpaque(false);

        PanelBulat kotakCari = new PanelBulat(18, BG_KARTU, BORDER_KARTU);
        kotakCari.setLayout(new BorderLayout(6, 0));
        kotakCari.setBorder(new EmptyBorder(5, 12, 5, 12));

        JButton btnIkonCariKat = new JButton(new IkonVektor(IkonVektor.Jenis.CARI, 15, TEKS_SEKUNDER));
        btnIkonCariKat.setBorderPainted(false);
        btnIkonCariKat.setContentAreaFilled(false);
        btnIkonCariKat.setFocusPainted(false);
        btnIkonCariKat.setMargin(new Insets(0, 0, 0, 0));
        btnIkonCariKat.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        txtCariKategori = new PlaceholderTextField("Cari kategori", 16);
        txtCariKategori.setFont(fontReguler);
        txtCariKategori.setForeground(TEKS_UTAMA);
        txtCariKategori.setBorder(null);
        txtCariKategori.setOpaque(false);

        ActionListener aksiCariKat = e -> {
            halamanKategoriSaatIni = 1;
            muatTabelKategori();
        };
        txtCariKategori.addActionListener(aksiCariKat);
        btnIkonCariKat.addActionListener(aksiCariKat);

        kotakCari.add(btnIkonCariKat, BorderLayout.WEST);
        kotakCari.add(txtCariKategori, BorderLayout.CENTER);

        TombolBulat btnTambahKat = new TombolBulat("Tambah Kategori", 18, WARNA_PRIMER, Color.WHITE,
                WARNA_PRIMER_HOVER, null);
        btnTambahKat.setIcon(new IkonVektor(IkonVektor.Jenis.TAMBAH, 14, Color.WHITE));
        btnTambahKat.setIconTextGap(8);
        btnTambahKat.setFont(fontTebal);
        btnTambahKat.setMargin(new Insets(8, 16, 8, 18));
        btnTambahKat.addActionListener(e -> tampilkanModalKategori(null, null, this));

        toolbarKanan.add(kotakCari);
        toolbarKanan.add(btnTambahKat);
        headerKartu.add(toolbarKanan, BorderLayout.EAST);
        kartu.add(headerKartu, BorderLayout.NORTH);

        modelKategori = new KategoriTableModel();
        tabelKategori = new JTable(modelKategori);
        konfigurasiTabel(tabelKategori);
        tabelKategori.getColumnModel().getColumn(0).setPreferredWidth(60);
        tabelKategori.getColumnModel().getColumn(0).setMaxWidth(80);
        tabelKategori.getColumnModel().getColumn(1).setPreferredWidth(280);
        tabelKategori.getColumnModel().getColumn(2).setPreferredWidth(200);
        tabelKategori.getColumnModel().getColumn(3).setPreferredWidth(100);
        tabelKategori.getColumnModel().getColumn(3).setMinWidth(90);

        tabelKategori.getColumnModel().getColumn(0).setCellRenderer(buatCellRenderer(SwingConstants.CENTER, TEKS_SEKUNDER));
        tabelKategori.getColumnModel().getColumn(1).setCellRenderer(buatCellRenderer(SwingConstants.LEFT, TEKS_UTAMA));
        tabelKategori.getColumnModel().getColumn(2).setCellRenderer(buatCellRenderer(SwingConstants.CENTER, TEKS_SEKUNDER));

        AksiKategoriCellEditorRenderer aksiKat = new AksiKategoriCellEditorRenderer();
        tabelKategori.getColumnModel().getColumn(3).setCellRenderer(aksiKat);
        tabelKategori.getColumnModel().getColumn(3).setCellEditor(new AksiKategoriCellEditorRenderer());

        JScrollPane scroll = new JScrollPane(tabelKategori);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BG_KARTU);
        scroll.setBackground(BG_KARTU);

        lblInfoKosongKategori = new JLabel("Belum ada kategori yang sesuai.", SwingConstants.CENTER);
        lblInfoKosongKategori.setFont(fontReguler);
        lblInfoKosongKategori.setForeground(TEKS_SEKUNDER);
        lblInfoKosongKategori.setBorder(new EmptyBorder(16, 0, 16, 0));
        lblInfoKosongKategori.setVisible(false);

        JPanel panelTengah = new JPanel(new BorderLayout());
        panelTengah.setOpaque(false);
        panelTengah.add(scroll, BorderLayout.CENTER);
        panelTengah.add(lblInfoKosongKategori, BorderLayout.SOUTH);
        kartu.add(panelTengah, BorderLayout.CENTER);

        panelPaginationKategori = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        panelPaginationKategori.setOpaque(false);
        kartu.add(panelPaginationKategori, BorderLayout.SOUTH);

        return kartu;
    }

    private void konfigurasiTabel(JTable tabel) {
        tabel.setRowHeight(48);
        tabel.setShowVerticalLines(false);
        tabel.setShowHorizontalLines(true);
        tabel.setGridColor(GARIS_PEMISAH);
        tabel.setIntercellSpacing(new Dimension(0, 1));
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setSelectionBackground(new Color(0xF8, 0xFA, 0xFC));
        tabel.setSelectionForeground(TEKS_UTAMA);
        tabel.setBackground(BG_KARTU);
        tabel.setFont(fontReguler);
        tabel.setFillsViewportHeight(true);

        JTableHeader header = tabel.getTableHeader();
        header.setBackground(BG_KARTU);
        header.setForeground(TEKS_HEADER_TABEL);
        header.setFont(fontTebal);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 42));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_KARTU));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, column);
                lbl.setBackground(BG_KARTU);
                lbl.setForeground(TEKS_HEADER_TABEL);
                lbl.setFont(fontTebal);
                lbl.setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_KARTU),
                        new EmptyBorder(0, 12, 0, 12)));
                return lbl;
            }
        });
    }

    private DefaultTableCellRenderer buatCellRenderer(int alignment, Color warnaTeks) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                lbl.setHorizontalAlignment(alignment);
                lbl.setForeground(warnaTeks);
                lbl.setFont(fontReguler);
                lbl.setBackground(isSelected ? new Color(0xF8, 0xFA, 0xFC) : BG_KARTU);
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
                return lbl;
            }
        };
    }

    private void muatKategori() {
        try {
            semuaInfoKategori = Kategori.getAllDenganTotal(idOrganisasi);
            daftarKategori = new LinkedHashMap<>();
            for (InfoKategori kat : semuaInfoKategori) {
                daftarKategori.put(kat.getNamaKategori(), kat.getIdKategori());
            }
            muatTabelKategori();
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data kategori.", e);
        }
    }

    private void muatTabelKategori() {
        if (modelKategori == null) {
            return;
        }
        String cari = txtCariKategori == null ? "" : txtCariKategori.getText().trim().toLowerCase();
        kategoriFiltered = new ArrayList<>();
        for (InfoKategori kat : semuaInfoKategori) {
            if (cari.isEmpty() || kat.getNamaKategori().toLowerCase().contains(cari)) {
                kategoriFiltered.add(kat);
            }
        }
        perbaruiHalamanKategori();
    }

    private void perbaruiHalamanKategori() {
        int totalData = kategoriFiltered.size();
        int totalHalaman = Math.max(1, (int) Math.ceil((double) totalData / BARIS_PER_HALAMAN));
        if (halamanKategoriSaatIni > totalHalaman) {
            halamanKategoriSaatIni = totalHalaman;
        }
        if (halamanKategoriSaatIni < 1) {
            halamanKategoriSaatIni = 1;
        }

        int awal = (halamanKategoriSaatIni - 1) * BARIS_PER_HALAMAN;
        int akhir = Math.min(awal + BARIS_PER_HALAMAN, totalData);

        kategoriHalamanIni = new ArrayList<>();
        for (int i = awal; i < akhir; i++) {
            kategoriHalamanIni.add(kategoriFiltered.get(i));
        }

        modelKategori.setData(kategoriHalamanIni, awal + 1);
        if (lblInfoKosongKategori != null) {
            lblInfoKosongKategori.setVisible(totalData == 0);
        }
        perbaruiPaginationKategori(totalHalaman);
    }

    private void perbaruiPaginationKategori(int totalHalaman) {
        if (panelPaginationKategori == null) {
            return;
        }
        panelPaginationKategori.removeAll();

        TombolBulat btnPrev = buatTombolHalaman("<", false, halamanKategoriSaatIni > 1);
        btnPrev.addActionListener(e -> {
            if (halamanKategoriSaatIni > 1) {
                halamanKategoriSaatIni--;
                perbaruiHalamanKategori();
            }
        });
        panelPaginationKategori.add(btnPrev);

        for (int i = 1; i <= totalHalaman; i++) {
            final int halaman = i;
            TombolBulat btnHal = buatTombolHalaman(String.valueOf(i), i == halamanKategoriSaatIni, true);
            btnHal.addActionListener(e -> {
                halamanKategoriSaatIni = halaman;
                perbaruiHalamanKategori();
            });
            panelPaginationKategori.add(btnHal);
        }

        TombolBulat btnNext = buatTombolHalaman(">", false, halamanKategoriSaatIni < totalHalaman);
        btnNext.addActionListener(e -> {
            if (halamanKategoriSaatIni < totalHalaman) {
                halamanKategoriSaatIni++;
                perbaruiHalamanKategori();
            }
        });
        panelPaginationKategori.add(btnNext);

        panelPaginationKategori.revalidate();
        panelPaginationKategori.repaint();
    }

    // Dipanggil FormUtama setiap halaman dibuka kembali agar data selalu terbaru.
    public void refreshData() {
        loadData();
    }

    private void loadData() {
        try {
            int idKategori = filterKategori.equals("Semua") ? 0 : daftarKategori.getOrDefault(filterKategori, 0);
            String cari = txtCari == null ? "" : txtCari.getText().trim();
            semuaInventaris = Inventaris.getAll(idOrganisasi, cari, filterKondisi, filterStatus, idKategori);
            perbaruiHalaman();
            perbaruiIndikatorFilter();
        } catch (SQLException e) {
            tampilkanError("Gagal mengambil data inventaris.", e);
        }
    }

    private void perbaruiHalaman() {
        int totalData = semuaInventaris.size();
        int totalHalaman = Math.max(1, (int) Math.ceil((double) totalData / BARIS_PER_HALAMAN));
        if (halamanSaatIni > totalHalaman) {
            halamanSaatIni = totalHalaman;
        }
        if (halamanSaatIni < 1) {
            halamanSaatIni = 1;
        }

        int awal = (halamanSaatIni - 1) * BARIS_PER_HALAMAN;
        int akhir = Math.min(awal + BARIS_PER_HALAMAN, totalData);

        inventarisHalamanIni = new ArrayList<>();
        for (int i = awal; i < akhir; i++) {
            inventarisHalamanIni.add(semuaInventaris.get(i));
        }

        modelInventaris.setData(inventarisHalamanIni, awal + 1);
        lblInfoKosong.setVisible(totalData == 0);
        perbaruiPagination(totalHalaman);
    }

    private void perbaruiPagination(int totalHalaman) {
        panelPagination.removeAll();

        TombolBulat btnPrev = buatTombolHalaman("<", false, halamanSaatIni > 1);
        btnPrev.addActionListener(e -> {
            if (halamanSaatIni > 1) {
                halamanSaatIni--;
                perbaruiHalaman();
            }
        });
        panelPagination.add(btnPrev);

        for (int i = 1; i <= totalHalaman; i++) {
            final int halaman = i;
            TombolBulat btnHal = buatTombolHalaman(String.valueOf(i), i == halamanSaatIni, true);
            btnHal.addActionListener(e -> {
                halamanSaatIni = halaman;
                perbaruiHalaman();
            });
            panelPagination.add(btnHal);
        }

        TombolBulat btnNext = buatTombolHalaman(">", false, halamanSaatIni < totalHalaman);
        btnNext.addActionListener(e -> {
            if (halamanSaatIni < totalHalaman) {
                halamanSaatIni++;
                perbaruiHalaman();
            }
        });
        panelPagination.add(btnNext);

        panelPagination.revalidate();
        panelPagination.repaint();
    }

    private TombolBulat buatTombolHalaman(String teks, boolean aktif, boolean enabled) {
        Color bg = aktif ? WARNA_PRIMER : BG_KARTU;
        Color fg = aktif ? Color.WHITE : (enabled ? TEKS_SEKUNDER : BORDER_KARTU);
        Color hover = aktif ? WARNA_PRIMER_HOVER : GARIS_PEMISAH;
        TombolBulat btn = new TombolBulat(teks, 16, bg, fg, hover, aktif ? null : BORDER_KARTU);
        btn.setFont(aktif ? fontTebal : fontReguler);
        btn.setPreferredSize(new Dimension(34, 34));
        btn.setEnabled(enabled);
        return btn;
    }

    private void perbaruiIndikatorFilter() {
        boolean adaFilter = !filterKategori.equals("Semua")
                || !filterKondisi.equals("Semua")
                || !filterStatus.equals("Semua");
        if (adaFilter) {
            btnFilter.setWarna(TAB_AKTIF_BG, TAB_AKTIF_FG, TAB_AKTIF_BG, TAB_AKTIF_FG);
            btnFilter.setIcon(new IkonVektor(IkonVektor.Jenis.FILTER, 15, TAB_AKTIF_FG));
        } else {
            btnFilter.setWarna(BG_KARTU, TEKS_UTAMA, GARIS_PEMISAH, BORDER_KARTU);
            btnFilter.setIcon(new IkonVektor(IkonVektor.Jenis.FILTER, 15, TEKS_SEKUNDER));
        }
    }

    private String namaKategori(int idKategori) {
        for (Map.Entry<String, Integer> entry : daftarKategori.entrySet()) {
            if (entry.getValue() == idKategori) {
                return entry.getKey();
            }
        }
        return "-";
    }

    // ==================== MODAL FILTER BARANG ====================

    private void tampilkanModalFilter() {
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = buatModalDasar(pemilik, "Filter Barang Inventaris");

        JPanel body = new JPanel();
        body.setBackground(BG_KARTU);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel lblKat = new JLabel("Kategori");
        lblKat.setFont(fontTebal);
        lblKat.setForeground(TEKS_UTAMA);
        lblKat.setAlignmentX(Component.LEFT_ALIGNMENT);

        JComboBox<String> cmbKategoriFilter = new JComboBox<>();
        cmbKategoriFilter.addItem("Pilih kategori");
        for (String kat : daftarKategori.keySet()) {
            cmbKategoriFilter.addItem(kat);
        }
        if (!filterKategori.equals("Semua")) {
            cmbKategoriFilter.setSelectedItem(filterKategori);
        }
        cmbKategoriFilter.setFont(fontReguler);
        cmbKategoriFilter.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cmbKategoriFilter.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(lblKat);
        body.add(Box.createVerticalStrut(8));
        body.add(cmbKategoriFilter);
        body.add(Box.createVerticalStrut(18));

        // Kondisi radio
        JLabel lblKondisi = new JLabel("Kondisi");
        lblKondisi.setFont(fontTebal);
        lblKondisi.setForeground(TEKS_UTAMA);
        lblKondisi.setAlignmentX(Component.LEFT_ALIGNMENT);

        ButtonGroup grupKondisi = new ButtonGroup();
        JRadioButton rbKondisiSemua = buatRadioFilter("Semua", filterKondisi.equals("Semua"), grupKondisi);
        JRadioButton rbBaik = buatRadioFilter("Baik", filterKondisi.equals("Baik"), grupKondisi);
        JRadioButton rbRusak = buatRadioFilter("Rusak", filterKondisi.equals("Rusak"), grupKondisi);

        body.add(lblKondisi);
        body.add(Box.createVerticalStrut(6));
        body.add(rbKondisiSemua);
        body.add(rbBaik);
        body.add(rbRusak);
        body.add(Box.createVerticalStrut(16));

        // Status radio
        JLabel lblStatus = new JLabel("Status");
        lblStatus.setFont(fontTebal);
        lblStatus.setForeground(TEKS_UTAMA);
        lblStatus.setAlignmentX(Component.LEFT_ALIGNMENT);

        ButtonGroup grupStatus = new ButtonGroup();
        JRadioButton rbStatusSemua = buatRadioFilter("Semua", filterStatus.equals("Semua"), grupStatus);
        JRadioButton rbTersedia = buatRadioFilter("Tersedia", filterStatus.equals("Tersedia"), grupStatus);
        JRadioButton rbDipinjam = buatRadioFilter("Dipinjam", filterStatus.equals("Dipinjam"), grupStatus);

        body.add(lblStatus);
        body.add(Box.createVerticalStrut(6));
        body.add(rbStatusSemua);
        body.add(rbTersedia);
        body.add(rbDipinjam);

        // Footer tombol
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(BG_KARTU);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_KARTU));

        TombolBulat btnReset = new TombolBulat("Reset", 10, BG_KARTU, TEKS_UTAMA, GARIS_PEMISAH, BORDER_KARTU);
        btnReset.setFont(fontTebal);
        btnReset.setMargin(new Insets(8, 16, 8, 16));

        TombolBulat btnTerapkan = new TombolBulat("Terapkan", 10, WARNA_PRIMER, Color.WHITE, WARNA_PRIMER_HOVER, null);
        btnTerapkan.setFont(fontTebal);
        btnTerapkan.setMargin(new Insets(8, 20, 8, 20));

        btnReset.addActionListener(e -> {
            filterKategori = "Semua";
            filterKondisi = "Semua";
            filterStatus = "Semua";
            halamanSaatIni = 1;
            dialog.dispose();
            loadData();
        });

        btnTerapkan.addActionListener(e -> {
            Object katDipilih = cmbKategoriFilter.getSelectedItem();
            filterKategori = (katDipilih == null || katDipilih.toString().equals("Pilih kategori"))
                    ? "Semua"
                    : katDipilih.toString();
            filterKondisi = rbBaik.isSelected() ? "Baik" : (rbRusak.isSelected() ? "Rusak" : "Semua");
            filterStatus = rbTersedia.isSelected() ? "Tersedia" : (rbDipinjam.isSelected() ? "Dipinjam" : "Semua");
            halamanSaatIni = 1;
            dialog.dispose();
            loadData();
        });

        footer.add(btnReset);
        footer.add(btnTerapkan);

        dialog.add(body, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(380, dialog.getPreferredSize().height));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JRadioButton buatRadioFilter(String teks, boolean dipilih, ButtonGroup grup) {
        JRadioButton rb = new JRadioButton(teks, dipilih);
        rb.setFont(fontReguler);
        rb.setForeground(TEKS_UTAMA);
        rb.setBackground(BG_KARTU);
        rb.setAlignmentX(Component.LEFT_ALIGNMENT);
        rb.setBorder(new EmptyBorder(3, 0, 3, 0));
        grup.add(rb);
        return rb;
    }

    // ==================== MODAL DETAIL INVENTARIS ====================

    private void detailBarang(Inventaris barang) {
        if (barang == null) {
            return;
        }
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = buatModalDasar(pemilik, "Detail Inventaris");

        JPanel body = new ScrollablePanel();
        body.setBackground(BG_KARTU);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(8, 22, 16, 22));

        JLabel lblNama = new JLabel("<html><b>" + escapeHtml(barang.getNamaBarang()) + "</b></html>");
        lblNama.setFont(fontTebal);
        lblNama.setForeground(TEKS_UTAMA);
        body.add(buatBarisDetail("Nama Barang", lblNama, true));

        BadgeLabel badgeKategori = new BadgeLabel(namaKategori(barang.getIdKategori()), BADGE_BIRU_BG, BADGE_BIRU_FG);
        body.add(buatBarisDetail("Kategori", pembungkusKiri(badgeKategori), true));

        JLabel lblJumlah = new JLabel(barang.getTotalUnit() + " unit (tersedia " + barang.getJumlahTersedia() + ")");
        lblJumlah.setFont(fontReguler);
        lblJumlah.setForeground(TEKS_UTAMA);
        body.add(buatBarisDetail("Jumlah", lblJumlah, true));

        boolean kondisiBaik = "Baik".equalsIgnoreCase(barang.getKondisi());
        BadgeLabel badgeKondisi = new BadgeLabel(
                barang.getKondisi(),
                kondisiBaik ? BADGE_HIJAU_BG : BADGE_MERAH_BG,
                kondisiBaik ? BADGE_HIJAU_FG : BADGE_MERAH_FG);
        body.add(buatBarisDetail("Kondisi", pembungkusKiri(badgeKondisi), true));

        String statusTeks = (barang.getKetersediaan() != null && !barang.getKetersediaan().isBlank())
                ? barang.getKetersediaan()
                : (barang.getJumlahTersedia() > 0 ? "Tersedia" : "Dipinjam");
        boolean tersedia = "Tersedia".equalsIgnoreCase(statusTeks);
        BadgeLabel badgeStatus = new BadgeLabel(
                statusTeks,
                tersedia ? BADGE_HIJAU_BG : BADGE_ORANYE_BG,
                tersedia ? BADGE_HIJAU_FG : BADGE_ORANYE_FG);
        body.add(buatBarisDetail("Status", pembungkusKiri(badgeStatus), true));

        // Deskripsi
        String teksDeskripsi = (barang.getDeskripsi() == null || barang.getDeskripsi().isBlank())
                ? "-"
                : barang.getDeskripsi();
        JTextArea areaDeskripsi = new JTextArea(teksDeskripsi);
        areaDeskripsi.setFont(fontReguler);
        areaDeskripsi.setForeground(TEKS_UTAMA);
        areaDeskripsi.setBackground(BG_KARTU);
        areaDeskripsi.setEditable(false);
        areaDeskripsi.setLineWrap(true);
        areaDeskripsi.setWrapStyleWord(true);
        areaDeskripsi.setBorder(new EmptyBorder(8, 10, 8, 10));

        PanelBulat kotakDeskripsi = new PanelBulat(10, BG_KARTU, BORDER_KARTU);
        kotakDeskripsi.setLayout(new BorderLayout());
        kotakDeskripsi.add(areaDeskripsi, BorderLayout.CENTER);
        body.add(buatBarisDetail("Deskripsi", kotakDeskripsi, true));

        // Foto Barang
        boolean adaFoto = barang.getFotoPath() != null && !barang.getFotoPath().isBlank();
        JLabel gambar = new JLabel(adaFoto ? "Memuat..." : "Tidak ada foto", SwingConstants.CENTER);
        gambar.setFont(fontReguler);
        gambar.setForeground(TEKS_SEKUNDER);
        gambar.setPreferredSize(new Dimension(210, 170));
        if (adaFoto) {
            new SwingWorker<ImageIcon, Void>() {
                @Override
                protected ImageIcon doInBackground() {
                    return buatIkonFotoProporsional(barang.getFotoPath(), 200, 160);
                }

                @Override
                protected void done() {
                    if (!dialog.isDisplayable()) {
                        return;
                    }
                    try {
                        ImageIcon icon = get();
                        if (icon != null) {
                            gambar.setIcon(icon);
                            gambar.setText("");
                        } else {
                            gambar.setIcon(null);
                            gambar.setText("Foto gagal dimuat");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        gambar.setIcon(null);
                        gambar.setText("Foto gagal dimuat");
                    } catch (ExecutionException e) {
                        gambar.setIcon(null);
                        gambar.setText("Foto gagal dimuat");
                    }
                }
            }.execute();
        }

        PanelBulat kotakFoto = new PanelBulat(10, BG_HALAMAN, BORDER_KARTU);
        kotakFoto.setLayout(new BorderLayout());
        kotakFoto.setBorder(new EmptyBorder(8, 8, 8, 8));
        kotakFoto.add(gambar, BorderLayout.CENTER);
        body.add(buatBarisDetail("Foto Barang", pembungkusKiri(kotakFoto), false));

        JScrollPane scrollBody = new JScrollPane(body);
        scrollBody.setBorder(BorderFactory.createEmptyBorder());
        scrollBody.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollBody.getVerticalScrollBar().setUnitIncrement(14);
        scrollBody.getViewport().setBackground(BG_KARTU);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 12));
        footer.setBackground(BG_KARTU);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_KARTU));

        TombolBulat btnTutup = new TombolBulat("Tutup", 10, WARNA_PRIMER, Color.WHITE, WARNA_PRIMER_HOVER, null);
        btnTutup.setFont(fontTebal);
        btnTutup.setMargin(new Insets(8, 20, 8, 20));
        btnTutup.addActionListener(e -> dialog.dispose());
        footer.add(btnTutup);

        dialog.add(scrollBody, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.pack();
        int tinggiMaks = Math.min(640, Toolkit.getDefaultToolkit().getScreenSize().height - 80);
        int lebarTarget = Math.max(540, Math.min(620, dialog.getPreferredSize().width + 30));
        int tinggiTarget = Math.min(tinggiMaks, dialog.getPreferredSize().height + 20);
        dialog.setSize(lebarTarget, tinggiTarget);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel buatBarisDetail(String label, Component isi, boolean adaGarisBawah) {
        JPanel baris = new JPanel(new BorderLayout(16, 0));
        baris.setBackground(BG_KARTU);
        baris.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, adaGarisBawah ? 1 : 0, 0, GARIS_PEMISAH),
                new EmptyBorder(12, 0, 12, 0)));

        JLabel lbl = new JLabel(label);
        lbl.setFont(fontReguler);
        lbl.setForeground(TEKS_SEKUNDER);
        lbl.setVerticalAlignment(SwingConstants.TOP);
        lbl.setPreferredSize(new Dimension(120, lbl.getPreferredSize().height));

        baris.add(lbl, BorderLayout.WEST);
        baris.add(isi, BorderLayout.CENTER);
        return baris;
    }

    private JPanel pembungkusKiri(Component c) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        p.add(c);
        return p;
    }

    // ==================== MODAL TAMBAH / UBAH BARANG ====================

    private void tambahBarang() {
        tampilkanForm(null);
    }

    private void ubahBarang(Inventaris barang) {
        if (barang != null) {
            tampilkanForm(barang);
        }
    }

    private void tampilkanModalKategori(InfoKategori kategoriEdit, JComboBox<String> cmbKategoriForm,
            Component parent) {
        boolean modeEdit = kategoriEdit != null;
        Window pemilik = (parent instanceof Window) ? (Window) parent : SwingUtilities.getWindowAncestor(this);
        JDialog dialog = buatModalDasar(pemilik, modeEdit ? "Edit Kategori" : "Tambah Kategori");

        JPanel body = new JPanel();
        body.setBackground(BG_KARTU);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(18, 22, 16, 22));

        JPanel barisLabel = new JPanel(new BorderLayout());
        barisLabel.setBackground(BG_KARTU);
        barisLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblNama = new JLabel("Nama Kategori");
        lblNama.setFont(fontTebal);
        lblNama.setForeground(TEKS_UTAMA);

        String teksAwal = modeEdit ? kategoriEdit.getNamaKategori() : "";
        JLabel lblCounter = new JLabel(teksAwal.length() + "/30");
        lblCounter.setFont(fontKecil);
        lblCounter.setForeground(TEKS_SEKUNDER);

        barisLabel.add(lblNama, BorderLayout.WEST);
        barisLabel.add(lblCounter, BorderLayout.EAST);

        JTextField txtNamaKategori = new JTextField(teksAwal, 24);
        txtNamaKategori.setFont(fontReguler);
        txtNamaKategori.setForeground(TEKS_UTAMA);
        txtNamaKategori.setBorder(null);
        txtNamaKategori.setOpaque(false);

        PanelBulat kotakInput = new PanelBulat(12, BG_KARTU, WARNA_PRIMER);
        kotakInput.setLayout(new BorderLayout());
        kotakInput.setBorder(new EmptyBorder(10, 14, 10, 14));
        kotakInput.setAlignmentX(Component.LEFT_ALIGNMENT);
        kotakInput.add(txtNamaKategori, BorderLayout.CENTER);

        txtNamaKategori.getDocument().addDocumentListener(new DocumentListener() {
            private void perbarui() {
                int panjang = txtNamaKategori.getText().length();
                lblCounter.setText(panjang + "/30");
                lblCounter.setForeground(panjang > 30 ? BADGE_MERAH_FG : TEKS_SEKUNDER);
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                perbarui();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                perbarui();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                perbarui();
            }
        });

        body.add(barisLabel);
        body.add(Box.createVerticalStrut(8));
        body.add(kotakInput);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        footer.setBackground(BG_KARTU);
        footer.setBorder(new EmptyBorder(0, 12, 6, 12));

        TombolBulat btnBatal = new TombolBulat("Batal", 10, BG_KARTU, TEKS_UTAMA, GARIS_PEMISAH, BORDER_KARTU);
        btnBatal.setFont(fontTebal);
        btnBatal.setMargin(new Insets(8, 18, 8, 18));

        TombolBulat btnSimpanKat = new TombolBulat(modeEdit ? "Edit" : "Tambah", 10, WARNA_PRIMER, Color.WHITE,
                WARNA_PRIMER_HOVER, null);
        btnSimpanKat.setFont(fontTebal);
        btnSimpanKat.setMargin(new Insets(8, 22, 8, 22));

        btnBatal.addActionListener(e -> dialog.dispose());
        btnSimpanKat.addActionListener(e -> {
            String nama = txtNamaKategori.getText().trim();
            if (nama.isEmpty()) {
                tampilkanPeringatan(dialog, "Nama kategori wajib diisi.");
                txtNamaKategori.requestFocusInWindow();
                return;
            }
            if (nama.length() > 30) {
                tampilkanPeringatan(dialog, "Nama kategori maksimal 30 karakter.");
                txtNamaKategori.requestFocusInWindow();
                return;
            }
            try {
                boolean berhasil = modeEdit
                        ? Kategori.ubah(kategoriEdit.getIdKategori(), nama)
                        : Kategori.tambah(nama);
                if (berhasil) {
                    muatKategori();
                    loadData();
                    if (cmbKategoriForm != null) {
                        isiOpsiKategoriForm(cmbKategoriForm, nama);
                    }
                    JOptionPane.showMessageDialog(dialog,
                            modeEdit ? "Kategori berhasil diubah." : "Kategori berhasil ditambahkan.",
                            "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                    dialog.dispose();
                } else {
                    tampilkanPeringatan(dialog, "Kategori gagal disimpan.");
                }
            } catch (SQLException ex) {
                tampilkanError("Gagal menyimpan kategori. Pastikan nama kategori belum digunakan.", ex);
            }
        });

        footer.add(btnBatal);
        footer.add(btnSimpanKat);

        dialog.add(body, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(btnSimpanKat);
        dialog.pack();
        dialog.setSize(Math.max(430, dialog.getPreferredSize().width + 20), dialog.getPreferredSize().height + 10);
        dialog.setLocationRelativeTo(parent != null ? parent : this);
        dialog.setVisible(true);
    }

    private void hapusKategori(InfoKategori kat) {
        if (kat == null) {
            return;
        }
        if (kat.isDipakai() || kat.getTotalBarang() > 0) {
            JOptionPane.showMessageDialog(this,
                    "Kategori tidak dapat dihapus karena masih digunakan oleh barang inventaris.",
                    "Tidak Dapat Dihapus", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus kategori " + kat.getNamaKategori() + "?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (Kategori.hapus(kat.getIdKategori())) {
                JOptionPane.showMessageDialog(this, "Kategori berhasil dihapus.");
                muatKategori();
                loadData();
            } else {
                JOptionPane.showMessageDialog(this, "Kategori tidak ditemukan.");
            }
        } catch (SQLException e) {
            tampilkanError("Kategori gagal dihapus.", e);
        }
    }

    //Form memakai JDialog terpisah agar pesan validasi dapat ditutup tanpa menutup form
    private void tampilkanForm(Inventaris barang) {
        boolean modeUbah = barang != null;
        Window pemilik = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = buatModalDasar(pemilik, modeUbah ? "Ubah Inventaris" : "Tambah Inventaris");

        JTextField txtNama = new JTextField(modeUbah ? barang.getNamaBarang() : "", 22);
        txtNama.setFont(fontReguler);
        JTextField txtJumlah = new JTextField(modeUbah ? String.valueOf(barang.getTotalUnit()) : "1", 22);
        txtJumlah.setFont(fontReguler);
        pasangValidasiAngka(txtJumlah);

        JComboBox<String> cmbKategoriForm = new JComboBox<>();
        cmbKategoriForm.setFont(fontReguler);
        isiOpsiKategoriForm(cmbKategoriForm, modeUbah ? namaKategori(barang.getIdKategori()) : null);
        TombolBulat btnTambahKategori = new TombolBulat("+ Kategori", 8, TAB_AKTIF_BG, TAB_AKTIF_FG,
                BADGE_BIRU_BG, null);
        btnTambahKategori.setFont(fontTebal);
        btnTambahKategori.setMargin(new Insets(6, 12, 6, 12));
        btnTambahKategori.addActionListener(e -> tampilkanModalKategori(null, cmbKategoriForm, dialog));

        JPanel panelKategori = new JPanel(new BorderLayout(8, 0));
        panelKategori.setOpaque(false);
        panelKategori.add(cmbKategoriForm, BorderLayout.CENTER);
        panelKategori.add(btnTambahKategori, BorderLayout.EAST);

        JComboBox<String> cmbKondisiForm = new JComboBox<>(new String[] { "Baik", "Rusak" });
        cmbKondisiForm.setFont(fontReguler);
        if (modeUbah) {
            cmbKondisiForm.setSelectedItem(barang.getKondisi());
        }

        JTextArea txtDeskripsi = new JTextArea(
                modeUbah && barang.getDeskripsi() != null ? barang.getDeskripsi() : "", 4, 22);
        txtDeskripsi.setFont(fontReguler);
        txtDeskripsi.setLineWrap(true);
        txtDeskripsi.setWrapStyleWord(true);

        JLabel lblFoto = new JLabel("Belum ada gambar", SwingConstants.CENTER);
        lblFoto.setFont(fontKecil);
        lblFoto.setForeground(TEKS_SEKUNDER);
        lblFoto.setPreferredSize(new Dimension(150, 110));
        lblFoto.setBorder(BorderFactory.createLineBorder(BORDER_KARTU));

        JLabel lblNamaFoto = new JLabel(
                modeUbah && barang.getFotoPath() != null && !barang.getFotoPath().isBlank()
                        ? ekstrakNamaFile(barang.getFotoPath())
                        : "Tidak ada gambar dipilih");
        lblNamaFoto.setFont(fontKecil);
        lblNamaFoto.setForeground(TEKS_SEKUNDER);

        final File[] fileFotoDipilih = new File[1];
        final boolean[] fotoDihapus = { false };
        TombolBulat btnPilihFoto = new TombolBulat("Pilih Gambar", 8, BG_KARTU, TEKS_UTAMA, GARIS_PEMISAH, BORDER_KARTU);
        btnPilihFoto.setFont(fontReguler);
        btnPilihFoto.setMargin(new Insets(6, 12, 6, 12));

        TombolBulat btnHapusFoto = new TombolBulat("Hapus Pilihan", 8, BG_KARTU, BADGE_MERAH_FG, BADGE_MERAH_BG,
                BORDER_KARTU);
        btnHapusFoto.setFont(fontReguler);
        btnHapusFoto.setMargin(new Insets(6, 12, 6, 12));

        if (modeUbah && barang.getFotoPath() != null && !barang.getFotoPath().isBlank()) {
            lblFoto.setText("Memuat...");
            new SwingWorker<ImageIcon, Void>() {
                @Override
                protected ImageIcon doInBackground() {
                    return buatIkonFotoProporsional(barang.getFotoPath(), 150, 110);
                }

                @Override
                protected void done() {
                    if (!dialog.isDisplayable() || fileFotoDipilih[0] != null || fotoDihapus[0]) {
                        return;
                    }
                    try {
                        ImageIcon iconAwal = get();
                        if (iconAwal != null) {
                            lblFoto.setIcon(iconAwal);
                            lblFoto.setText("");
                        } else {
                            lblFoto.setIcon(null);
                            lblFoto.setText("Gagal memuat");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        lblFoto.setIcon(null);
                        lblFoto.setText("Gagal memuat");
                    } catch (ExecutionException e) {
                        lblFoto.setIcon(null);
                        lblFoto.setText("Gagal memuat");
                    }
                }
            }.execute();
        }

        btnPilihFoto.addActionListener(e -> {
            FileDialog chooser = new FileDialog(dialog, "Pilih Gambar Inventaris", FileDialog.LOAD);
            chooser.setFile("*.jpg;*.jpeg;*.png");
            chooser.setFilenameFilter((dir, name) -> {
                String lower = name.toLowerCase();
                return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png");
            });
            chooser.setVisible(true);

            if (chooser.getFile() != null) {
                File file = new File(chooser.getDirectory(), chooser.getFile());
                String ekstensi = ekstensiFile(file.getName());
                if (!ekstensi.equals("jpg") && !ekstensi.equals("jpeg") && !ekstensi.equals("png")) {
                    JOptionPane.showMessageDialog(dialog, "Format gambar harus JPG, JPEG, atau PNG.",
                            "Format Tidak Didukung", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (file.length() > BATAS_UKURAN_FOTO) {
                    JOptionPane.showMessageDialog(dialog, "Ukuran gambar maksimal 2 MB.", "Ukuran Terlalu Besar",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
                ImageIcon preview = buatIkonFotoProporsional(file.getAbsolutePath(), 150, 110);
                if (preview == null) {
                    JOptionPane.showMessageDialog(dialog, "File gambar tidak dapat dibaca.", "Gambar Tidak Valid",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
                fileFotoDipilih[0] = file;
                fotoDihapus[0] = false;
                lblFoto.setIcon(preview);
                lblFoto.setText("");
                lblNamaFoto.setText(file.getName());
            }
        });

        btnHapusFoto.addActionListener(e -> {
            fileFotoDipilih[0] = null;
            fotoDihapus[0] = true;
            lblFoto.setIcon(null);
            lblFoto.setText("Belum ada gambar");
            lblNamaFoto.setText("Tidak ada gambar dipilih");
        });

        JPanel panelFoto = new JPanel(new BorderLayout(10, 5));
        panelFoto.setOpaque(false);
        panelFoto.add(lblFoto, BorderLayout.WEST);

        JPanel aksiFoto = new JPanel();
        aksiFoto.setOpaque(false);
        aksiFoto.setLayout(new BoxLayout(aksiFoto, BoxLayout.Y_AXIS));
        JPanel barisTombolFoto = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        barisTombolFoto.setOpaque(false);
        barisTombolFoto.setAlignmentX(Component.LEFT_ALIGNMENT);
        barisTombolFoto.add(btnPilihFoto);
        barisTombolFoto.add(btnHapusFoto);
        lblNamaFoto.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblNamaFoto.setBorder(new EmptyBorder(6, 0, 0, 0));
        aksiFoto.add(barisTombolFoto);
        aksiFoto.add(lblNamaFoto);
        panelFoto.add(aksiFoto, BorderLayout.CENTER);

        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBackground(BG_KARTU);
        panelForm.setBorder(new EmptyBorder(16, 22, 10, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 6, 7, 6);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;

        tambahBarisForm(panelForm, gbc, "Nama Barang", txtNama);
        tambahBarisForm(panelForm, gbc, "Kategori", panelKategori);
        tambahBarisForm(panelForm, gbc, "Jumlah Unit", txtJumlah);
        tambahBarisForm(panelForm, gbc, "Kondisi", cmbKondisiForm);
        tambahBarisForm(panelForm, gbc, "Deskripsi", new JScrollPane(txtDeskripsi));
        tambahBarisForm(panelForm, gbc, "Gambar", panelFoto);

        JLabel infoFoto = new JLabel("Format JPG/JPEG/PNG • Maksimal 2 MB");
        infoFoto.setFont(fontKecil);
        infoFoto.setForeground(TEKS_SEKUNDER);

        JPanel panelInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 22, 4));
        panelInfo.setBackground(BG_KARTU);
        panelInfo.add(infoFoto);

        JPanel bodyWrapper = new JPanel(new BorderLayout());
        bodyWrapper.setBackground(BG_KARTU);
        bodyWrapper.add(panelForm, BorderLayout.CENTER);
        bodyWrapper.add(panelInfo, BorderLayout.SOUTH);

        JScrollPane scrollBody = new JScrollPane(bodyWrapper);
        scrollBody.setBorder(BorderFactory.createEmptyBorder());
        scrollBody.getVerticalScrollBar().setUnitIncrement(14);
        scrollBody.getViewport().setBackground(BG_KARTU);

        TombolBulat btnBatal = new TombolBulat("Batal", 10, BG_KARTU, TEKS_UTAMA, GARIS_PEMISAH, BORDER_KARTU);
        btnBatal.setFont(fontTebal);
        btnBatal.setMargin(new Insets(8, 18, 8, 18));

        TombolBulat btnSimpan = new TombolBulat("Simpan", 10, WARNA_PRIMER, Color.WHITE, WARNA_PRIMER_HOVER, null);
        btnSimpan.setFont(fontTebal);
        btnSimpan.setMargin(new Insets(8, 22, 8, 22));

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        panelTombol.setBackground(BG_KARTU);
        panelTombol.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_KARTU));
        panelTombol.add(btnBatal);
        panelTombol.add(btnSimpan);

        dialog.add(scrollBody, BorderLayout.CENTER);
        dialog.add(panelTombol, BorderLayout.SOUTH);

        btnBatal.addActionListener(e -> dialog.dispose());
        btnSimpan.addActionListener(e -> {
            String nama = txtNama.getText().trim();
            String jumlahText = txtJumlah.getText().trim();
            String deskripsi = txtDeskripsi.getText().trim();

            if (nama.isEmpty() || nama.length() > 100) {
                tampilkanPeringatan(dialog, "Nama barang wajib diisi dan maksimal 100 karakter.");
                txtNama.requestFocusInWindow();
                return;
            }
            if (deskripsi.isEmpty() || deskripsi.length() > 1000) {
                tampilkanPeringatan(dialog, "Deskripsi barang wajib diisi dan maksimal 1.000 karakter.");
                txtDeskripsi.requestFocusInWindow();
                return;
            }
            if (daftarKategori.isEmpty()) {
                tampilkanPeringatan(dialog, "Kategori belum tersedia. Tambahkan kategori terlebih dahulu.");
                return;
            }
            Object kategoriDipilih = cmbKategoriForm.getSelectedItem();
            if (kategoriDipilih == null || cmbKategoriForm.getSelectedIndex() <= 0
                    || PLACEHOLDER_KATEGORI.equals(kategoriDipilih.toString())) {
                tampilkanPeringatan(dialog, "Kategori barang wajib dipilih.");
                cmbKategoriForm.requestFocusInWindow();
                return;
            }
            if (!jumlahText.matches("[0-9]{1,3}")) {
                tampilkanPeringatan(dialog, "Jumlah unit harus berupa angka antara 1 sampai 999.");
                txtJumlah.requestFocusInWindow();
                return;
            }
            int jumlah = Integer.parseInt(jumlahText);
            if (jumlah < 1 || jumlah > 999) {
                tampilkanPeringatan(dialog, "Jumlah unit harus antara 1 sampai 999.");
                txtJumlah.requestFocusInWindow();
                return;
            }

            boolean belumAdaFoto = fileFotoDipilih[0] == null
                    && (!modeUbah || barang.getFotoPath() == null || barang.getFotoPath().isBlank()
                            || fotoDihapus[0]);
            if (belumAdaFoto) {
                tampilkanPeringatan(dialog, "Gambar barang wajib dipilih.");
                return;
            }

            String kategoriTerpilih = cmbKategoriForm.getSelectedItem().toString();
            Integer idKategori = daftarKategori.get(kategoriTerpilih);
            if (idKategori == null) {
                tampilkanPeringatan(dialog, "Kategori tidak ditemukan.");
                return;
            }

            String kondisiTerpilih = cmbKondisiForm.getSelectedItem().toString();
            File fileBaru = fileFotoDipilih[0];
            boolean hapusFotoLama = modeUbah && fotoDihapus[0];
            String fotoPathLama = modeUbah ? barang.getFotoPath() : null;

            btnSimpan.setEnabled(false);
            btnSimpan.setText("Memuat...");
            btnBatal.setEnabled(false);
            btnPilihFoto.setEnabled(false);
            btnHapusFoto.setEnabled(false);
            dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            dialog.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

            new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    int idKecuali = modeUbah ? barang.getIdInventaris() : 0;
                    if (Inventaris.sudahAdaNamaBarang(idOrganisasi, nama, idKecuali)) {
                        throw new SQLException(
                                "Nama barang \"" + nama + "\" sudah ada. Gunakan nama yang lain.",
                                "23505");
                    }

                    String fotoPath = fotoPathLama;
                    if (fileBaru != null) {
                        fotoPath = SupabaseStorage.upload(fileBaru);
                    } else if (hapusFotoLama) {
                        fotoPath = null;
                    }

                    Inventaris data = new Inventaris(
                            modeUbah ? barang.getIdInventaris() : 0,
                            idOrganisasi,
                            idKategori,
                            nama,
                            jumlah,
                            kondisiTerpilih,
                            deskripsi,
                            fotoPath,
                            0);

                    return modeUbah ? Inventaris.ubah(data) : Inventaris.tambah(data);
                }

                @Override
                protected void done() {
                    dialog.setCursor(Cursor.getDefaultCursor());
                    dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                    btnSimpan.setEnabled(true);
                    btnSimpan.setText("Simpan");
                    btnBatal.setEnabled(true);
                    btnPilihFoto.setEnabled(true);
                    btnHapusFoto.setEnabled(true);

                    try {
                        boolean berhasil = get();
                        if (berhasil) {
                            JOptionPane.showMessageDialog(dialog,
                                    modeUbah ? "Data barang berhasil diubah." : "Barang berhasil ditambahkan.",
                                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                            dialog.dispose();
                            loadData();
                        } else {
                            tampilkanPeringatan(dialog, "Data barang gagal disimpan.");
                        }
                    } catch (ExecutionException ex) {
                        Throwable cause = ex.getCause();
                        if (cause instanceof SQLException sqlEx) {
                            if ("23505".equals(sqlEx.getSQLState())) {
                                JOptionPane.showMessageDialog(dialog,
                                        "Nama barang \"" + nama + "\" sudah ada. Gunakan nama yang lain.",
                                        "Data Duplikat", JOptionPane.WARNING_MESSAGE);
                                txtNama.requestFocusInWindow();
                            } else {
                                tampilkanError("Gagal menyimpan data barang.", sqlEx);
                            }
                        } else if (cause instanceof IOException ioEx) {
                            JOptionPane.showMessageDialog(dialog,
                                    "Gambar gagal diunggah: " + ioEx.getMessage(),
                                    "Gagal Unggah Gambar", JOptionPane.ERROR_MESSAGE);
                        } else {
                            String detail = (cause != null && cause.getMessage() != null)
                                    ? cause.getMessage()
                                    : "Terjadi kesalahan yang tidak diketahui.";
                            JOptionPane.showMessageDialog(dialog,
                                    "Gagal menyimpan data barang: " + detail,
                                    "Error", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }
            }.execute();
        });

        dialog.getRootPane().setDefaultButton(btnSimpan);
        dialog.pack();
        int tinggiMaks = Math.min(620, Toolkit.getDefaultToolkit().getScreenSize().height - 80);
        dialog.setSize(Math.max(660, dialog.getPreferredSize().width + 24),
                Math.min(tinggiMaks, dialog.getPreferredSize().height + 20));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void isiOpsiKategoriForm(JComboBox<String> combo, String pilihanTerpilih) {
        combo.removeAllItems();
        combo.addItem(PLACEHOLDER_KATEGORI);
        for (String kategori : daftarKategori.keySet()) {
            combo.addItem(kategori);
        }
        if (pilihanTerpilih != null && daftarKategori.containsKey(pilihanTerpilih)) {
            combo.setSelectedItem(pilihanTerpilih);
        } else {
            combo.setSelectedIndex(0);
        }
    }

    private JDialog buatModalDasar(Window pemilik, String judul) {
        JDialog dialog = new JDialog(pemilik, judul, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(BG_KARTU);
        return dialog;
    }

    private void tambahBarisForm(JPanel panel, GridBagConstraints gbc, String label, Component input) {
        gbc.gridx = 0;
        gbc.weightx = 0;
        gbc.gridy++;
        JLabel lbl = new JLabel(label);
        lbl.setFont(fontTebal);
        lbl.setForeground(TEKS_UTAMA);
        lbl.setBorder(new EmptyBorder(6, 0, 0, 12));
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(input, gbc);
    }

    //KeyListener membatasi tombol yang diketik; validasi submit tetap menjadi pengaman tambahan
    private void pasangValidasiAngka(JTextField field) {
        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char karakter = e.getKeyChar();
                if (Character.isISOControl(karakter)) {
                    return;
                }
                if (!Character.isDigit(karakter)) {
                    e.consume();
                    return;
                }
                if (field.getText().length() >= 3 && field.getSelectedText() == null) {
                    e.consume();
                }
            }
        });
    }

    private void tampilkanPeringatan(Component parent, String pesan) {
        JOptionPane.showMessageDialog(parent, pesan, "Validasi Form", JOptionPane.WARNING_MESSAGE);
    }

    private boolean adalahUrlHttp(String lokasi) {
        if (lokasi == null) {
            return false;
        }
        String lower = lokasi.trim().toLowerCase();
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    private String ekstrakNamaFile(String lokasi) {
        if (lokasi == null || lokasi.isBlank()) {
            return "";
        }
        String bersih = lokasi.trim();
        if (adalahUrlHttp(bersih)) {
            try {
                String pathUrl = URI.create(bersih).getPath();
                if (pathUrl != null && !pathUrl.isBlank()) {
                    int idx = pathUrl.lastIndexOf('/');
                    return idx >= 0 ? pathUrl.substring(idx + 1) : pathUrl;
                }
            } catch (IllegalArgumentException ignored) {
            }
            int idx = bersih.lastIndexOf('/');
            return idx >= 0 ? bersih.substring(idx + 1) : bersih;
        }
        try {
            Path nama = Paths.get(bersih).getFileName();
            return nama != null ? nama.toString() : bersih;
        } catch (Exception e) {
            int idx = Math.max(bersih.lastIndexOf('/'), bersih.lastIndexOf('\\'));
            return idx >= 0 ? bersih.substring(idx + 1) : bersih;
        }
    }

    private String ekstensiFile(String namaFile) {
        int titik = namaFile.lastIndexOf('.');
        return titik < 0 ? "" : namaFile.substring(titik + 1).toLowerCase();
    }

    private ImageIcon buatIkonFotoProporsional(String lokasi, int maksLebar, int maksTinggi) {
        if (lokasi == null || lokasi.isBlank()) {
            return null;
        }
        try {
            byte[] data;
            if (adalahUrlHttp(lokasi)) {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(lokasi.trim()))
                        .timeout(Duration.ofSeconds(20))
                        .GET()
                        .build();
                HttpResponse<byte[]> response = HTTP_CLIENT_GAMBAR.send(
                        request, HttpResponse.BodyHandlers.ofByteArray());
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    return null;
                }
                data = response.body();
            } else {
                Path path = Paths.get(lokasi);
                if (!Files.exists(path)) {
                    return null;
                }
                data = Files.readAllBytes(path);
            }
            return buatIkonDariBytes(data, maksLebar, maksTinggi);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private ImageIcon buatIkonDariBytes(byte[] data, int maksLebar, int maksTinggi) throws IOException {
        if (data == null || data.length == 0) {
            return null;
        }
        Image sumber = ImageIO.read(new ByteArrayInputStream(data));
        int lebarAsli;
        int tinggiAsli;
        if (sumber != null) {
            lebarAsli = sumber.getWidth(null);
            tinggiAsli = sumber.getHeight(null);
        } else {
            ImageIcon fallback = new ImageIcon(data);
            sumber = fallback.getImage();
            lebarAsli = fallback.getIconWidth();
            tinggiAsli = fallback.getIconHeight();
        }
        if (lebarAsli <= 0 || tinggiAsli <= 0) {
            return null;
        }
        double skala = Math.min((double) maksLebar / lebarAsli, (double) maksTinggi / tinggiAsli);
        int lebarBaru = Math.max(1, (int) Math.round(lebarAsli * skala));
        int tinggiBaru = Math.max(1, (int) Math.round(tinggiAsli * skala));
        Image gambar = sumber.getScaledInstance(lebarBaru, tinggiBaru, Image.SCALE_SMOOTH);
        return new ImageIcon(gambar);
    }

    private void hapusBarang(Inventaris barang) {
        if (barang == null) {
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus barang " + barang.getNamaBarang() + "?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (Inventaris.hapus(barang.getIdInventaris(), nimPJ)) {
                JOptionPane.showMessageDialog(this, "Barang berhasil dihapus.");
                loadData();
            } else {
                JOptionPane.showMessageDialog(this, "Barang tidak ditemukan atau sudah dihapus.");
            }
        } catch (SQLException e) {
            tampilkanError("Barang gagal dihapus.", e);
        }
    }

    private void tampilkanError(String pesan, SQLException e) {
        String sqlState = e.getSQLState();
        String raw = e.getMessage() == null ? "" : e.getMessage();

        if ("P0001".equals(sqlState)) {
            String bersih = raw.split("\n")[0].replace("ERROR: ", "").trim();
            JOptionPane.showMessageDialog(this, bersih, "Tidak Dapat Diproses", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if ("23503".equals(sqlState)) {
            JOptionPane.showMessageDialog(this,
                    "Data tidak dapat dihapus karena masih terhubung dengan data lain di database.",
                    "Tidak Dapat Dihapus", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if ("23505".equals(sqlState)) {
            JOptionPane.showMessageDialog(this,
                    "Data dengan nama tersebut sudah ada. Gunakan nama yang lain.",
                    "Data Duplikat", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String detail = raw.split("\n")[0].replace("ERROR: ", "").trim();
        JOptionPane.showMessageDialog(this, pesan + (detail.isEmpty() ? "" : "\n" + detail),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    private static String escapeHtml(String teks) {
        if (teks == null) {
            return "";
        }
        return teks.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ==================== TABLE MODELS & RENDERERS ====================

    private class InventarisTableModel extends AbstractTableModel {
        private final String[] kolom = {
                "No", "Nama Barang", "Kategori", "Jumlah Unit", "Kondisi", "Status", "Aksi"
        };
        private List<Inventaris> data = new ArrayList<>();
        private int nomorAwal = 1;

        public void setData(List<Inventaris> data, int nomorAwal) {
            this.data = data;
            this.nomorAwal = nomorAwal;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return data.size();
        }

        @Override
        public int getColumnCount() {
            return kolom.length;
        }

        @Override
        public String getColumnName(int column) {
            return kolom[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 6;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Inventaris b = data.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return nomorAwal + rowIndex;
                case 1:
                    return b.getNamaBarang();
                case 2:
                    return namaKategori(b.getIdKategori());
                case 3:
                    return b.getTotalUnit();
                case 4:
                    return b.getKondisi();
                case 5:
                    return (b.getKetersediaan() != null && !b.getKetersediaan().isBlank())
                            ? b.getKetersediaan()
                            : (b.getJumlahTersedia() > 0 ? "Tersedia" : "Dipinjam");
                case 6:
                    return b;
                default:
                    return "";
            }
        }
    }

    private static class KategoriTableModel extends AbstractTableModel {
        private final String[] kolom = { "No", "Nama Kategori", "Total Barang Per Kategori", "Aksi" };
        private List<InfoKategori> data = new ArrayList<>();
        private int nomorAwal = 1;

        public void setData(List<InfoKategori> data, int nomorAwal) {
            this.data = data;
            this.nomorAwal = nomorAwal;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return data.size();
        }

        @Override
        public int getColumnCount() {
            return kolom.length;
        }

        @Override
        public String getColumnName(int column) {
            return kolom[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 3;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            InfoKategori k = data.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return nomorAwal + rowIndex;
                case 1:
                    return k.getNamaKategori();
                case 2:
                    return k.getTotalBarang();
                case 3:
                    return k;
                default:
                    return "";
            }
        }
    }

    private class AksiKategoriCellEditorRenderer extends AbstractCellEditor
            implements TableCellRenderer, TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 8));
        private final JButton btnEdit = buatTombolAksi(IkonVektor.Jenis.EDIT, TEKS_SEKUNDER, "Edit kategori");
        private final JButton btnHapus = buatTombolAksi(IkonVektor.Jenis.HAPUS, BADGE_MERAH_FG, "Hapus kategori");
        private InfoKategori kategoriSaatIni;

        AksiKategoriCellEditorRenderer() {
            panel.setOpaque(true);
            panel.add(btnEdit);
            panel.add(btnHapus);

            btnEdit.addActionListener(e -> {
                InfoKategori target = kategoriSaatIni;
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> tampilkanModalKategori(target, null, FormKelolaInventaris.this));
            });

            btnHapus.addActionListener(e -> {
                InfoKategori target = kategoriSaatIni;
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> hapusKategori(target));
            });
        }

        private JButton buatTombolAksi(IkonVektor.Jenis jenis, Color warna, String tooltip) {
            JButton btn = new JButton(new IkonVektor(jenis, 15, warna));
            btn.setBorderPainted(false);
            btn.setContentAreaFilled(false);
            btn.setFocusPainted(false);
            btn.setPreferredSize(new Dimension(28, 28));
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setToolTipText(tooltip);
            return btn;
        }

        private void terapkanStatusHapus(InfoKategori kat) {
            boolean bisaHapus = kat != null && !kat.isDipakai() && kat.getTotalBarang() == 0;
            btnHapus.setEnabled(bisaHapus);
            btnHapus.setIcon(new IkonVektor(IkonVektor.Jenis.HAPUS, 15, bisaHapus ? BADGE_MERAH_FG : IKON_DISABLED));
            btnHapus.setCursor(Cursor.getPredefinedCursor(bisaHapus ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            if (bisaHapus) {
                btnHapus.setToolTipText("Hapus kategori");
            } else if (kat != null && kat.getTotalBarang() == 0 && kat.isDipakai()) {
                btnHapus.setToolTipText("Kategori masih digunakan oleh inventaris organisasi lain");
            } else {
                btnHapus.setToolTipText("Kategori tidak dapat dihapus karena masih digunakan oleh inventaris");
            }
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            InfoKategori kat = (value instanceof InfoKategori) ? (InfoKategori) value : null;
            terapkanStatusHapus(kat);
            panel.setBackground(isSelected ? new Color(0xF8, 0xFA, 0xFC) : BG_KARTU);
            return panel;
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                int row, int column) {
            kategoriSaatIni = (value instanceof InfoKategori) ? (InfoKategori) value : null;
            terapkanStatusHapus(kategoriSaatIni);
            panel.setBackground(new Color(0xF8, 0xFA, 0xFC));
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return kategoriSaatIni;
        }
    }

    private class BadgeCellRenderer implements TableCellRenderer {
        private final boolean selaluBiru;

        BadgeCellRenderer(boolean selaluBiru) {
            this.selaluBiru = selaluBiru;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            String teks = value == null ? "-" : value.toString();
            Color bg = BADGE_BIRU_BG;
            Color fg = BADGE_BIRU_FG;

            if (!selaluBiru) {
                if ("Baik".equalsIgnoreCase(teks) || "Tersedia".equalsIgnoreCase(teks)) {
                    bg = BADGE_HIJAU_BG;
                    fg = BADGE_HIJAU_FG;
                } else if ("Rusak".equalsIgnoreCase(teks)) {
                    bg = BADGE_MERAH_BG;
                    fg = BADGE_MERAH_FG;
                } else if ("Dipinjam".equalsIgnoreCase(teks)) {
                    bg = BADGE_ORANYE_BG;
                    fg = BADGE_ORANYE_FG;
                }
            }

            JPanel sel = new JPanel(new GridBagLayout());
            sel.setBackground(isSelected ? new Color(0xF8, 0xFA, 0xFC) : BG_KARTU);
            sel.add(new BadgeLabel(teks, bg, fg));
            return sel;
        }
    }

    private class AksiCellEditorRenderer extends AbstractCellEditor implements TableCellRenderer, TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 8));
        private final JButton btnEdit = buatTombolAksi(IkonVektor.Jenis.EDIT, TEKS_SEKUNDER, "Ubah barang");
        private final JButton btnDetail = buatTombolAksi(IkonVektor.Jenis.INFO, TEKS_SEKUNDER, "Detail barang");
        private final JButton btnHapus = buatTombolAksi(IkonVektor.Jenis.HAPUS, BADGE_MERAH_FG, "Hapus barang");
        private Inventaris barangSaatIni;

        AksiCellEditorRenderer() {
            panel.setOpaque(true);
            panel.add(btnEdit);
            panel.add(btnDetail);
            panel.add(btnHapus);

            btnEdit.addActionListener(e -> {
                Inventaris target = barangSaatIni;
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> ubahBarang(target));
            });
            btnDetail.addActionListener(e -> {
                Inventaris target = barangSaatIni;
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> detailBarang(target));
            });
            btnHapus.addActionListener(e -> {
                Inventaris target = barangSaatIni;
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> hapusBarang(target));
            });
        }

        private JButton buatTombolAksi(IkonVektor.Jenis jenis, Color warna, String tooltip) {
            JButton btn = new JButton(new IkonVektor(jenis, 15, warna));
            btn.setBorderPainted(false);
            btn.setContentAreaFilled(false);
            btn.setFocusPainted(false);
            btn.setPreferredSize(new Dimension(28, 28));
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setToolTipText(tooltip);
            return btn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            panel.setBackground(isSelected ? new Color(0xF8, 0xFA, 0xFC) : BG_KARTU);
            return panel;
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                int row, int column) {
            barangSaatIni = (value instanceof Inventaris) ? (Inventaris) value : null;
            panel.setBackground(new Color(0xF8, 0xFA, 0xFC));
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return barangSaatIni;
        }
    }

    // ==================== KOMPONEN UI CUSTOM ====================

    private static class ScrollablePanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static class PanelBulat extends JPanel {
        private final int radius;
        private final Color warnaBg;
        private final Color warnaBorder;

        PanelBulat(int radius, Color warnaBg, Color warnaBorder) {
            this.radius = radius;
            this.warnaBg = warnaBg;
            this.warnaBorder = warnaBorder;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape bentuk = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, radius, radius);
            if (warnaBg != null) {
                g2.setColor(warnaBg);
                g2.fill(bentuk);
            }
            if (warnaBorder != null) {
                g2.setColor(warnaBorder);
                g2.draw(bentuk);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class TombolBulat extends JButton {
        private final int radius;
        private Color warnaBg;
        private Color warnaFg;
        private Color warnaHover;
        private Color warnaBorder;
        private boolean sedangHover = false;

        TombolBulat(String teks, int radius, Color warnaBg, Color warnaFg, Color warnaHover, Color warnaBorder) {
            super(teks);
            this.radius = radius;
            this.warnaBg = warnaBg;
            this.warnaFg = warnaFg;
            this.warnaHover = warnaHover;
            this.warnaBorder = warnaBorder;

            setForeground(warnaFg);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        sedangHover = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    sedangHover = false;
                    repaint();
                }
            });
        }

        void setWarna(Color bg, Color fg, Color hover) {
            setWarna(bg, fg, hover, this.warnaBorder);
        }

        void setWarna(Color bg, Color fg, Color hover, Color border) {
            this.warnaBg = bg;
            this.warnaFg = fg;
            this.warnaHover = hover;
            this.warnaBorder = border;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape bentuk = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, radius, radius);
            Color latar = (sedangHover && warnaHover != null) ? warnaHover : warnaBg;
            if (latar != null) {
                if (!isEnabled()) {
                    latar = new Color(latar.getRed(), latar.getGreen(), latar.getBlue(), 130);
                }
                g2.setColor(latar);
                g2.fill(bentuk);
            }
            if (warnaBorder != null) {
                g2.setColor(warnaBorder);
                g2.draw(bentuk);
            }
            g2.dispose();
            setForeground(warnaFg);
            super.paintComponent(g);
        }
    }

    private class BadgeLabel extends JLabel {
        private final Color warnaBg;

        BadgeLabel(String teks, Color warnaBg, Color warnaFg) {
            super(teks, SwingConstants.CENTER);
            this.warnaBg = warnaBg;
            setForeground(warnaFg);
            setFont(new Font(fontReguler.getFamily(), Font.BOLD, 11));
            setBorder(new EmptyBorder(4, 12, 4, 12));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(warnaBg);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class PlaceholderTextField extends JTextField {
        private final String placeholder;

        PlaceholderTextField(String placeholder, int columns) {
            super(columns);
            this.placeholder = placeholder;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(TEKS_HEADER_TABEL);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(placeholder, getInsets().left, y);
                g2.dispose();
            }
        }
    }

    private static class IkonVektor implements Icon {
        enum Jenis {
            CARI, FILTER, TAMBAH, EDIT, INFO, HAPUS, TUTUP
        }

        private final Jenis jenis;
        private final int ukuran;
        private final Color warna;

        IkonVektor(Jenis jenis, int ukuran, Color warna) {
            this.jenis = jenis;
            this.ukuran = ukuran;
            this.warna = warna;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(warna);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.translate(x, y);

            double u = ukuran;
            switch (jenis) {
                case CARI:
                    g2.draw(new Ellipse2D.Double(1.5, 1.5, u * 0.62, u * 0.62));
                    g2.draw(new Line2D.Double(u * 0.68, u * 0.68, u - 1.5, u - 1.5));
                    break;
                case FILTER:
                    Path2D corong = new Path2D.Double();
                    corong.moveTo(1.5, 2.5);
                    corong.lineTo(u - 1.5, 2.5);
                    corong.lineTo(u * 0.62, u * 0.54);
                    corong.lineTo(u * 0.62, u - 2.0);
                    corong.lineTo(u * 0.38, u * 0.84);
                    corong.lineTo(u * 0.38, u * 0.54);
                    corong.closePath();
                    g2.draw(corong);
                    break;
                case TAMBAH:
                    g2.draw(new Line2D.Double(u / 2, 2, u / 2, u - 2));
                    g2.draw(new Line2D.Double(2, u / 2, u - 2, u / 2));
                    break;
                case EDIT:
                    Path2D pensil = new Path2D.Double();
                    pensil.moveTo(2, u - 2);
                    pensil.lineTo(3, u - 6);
                    pensil.lineTo(u - 5, 2);
                    pensil.lineTo(u - 2, 5);
                    pensil.lineTo(6, u - 3);
                    pensil.closePath();
                    g2.draw(pensil);
                    break;
                case INFO:
                    g2.draw(new Ellipse2D.Double(1.5, 1.5, u - 3, u - 3));
                    g2.draw(new Line2D.Double(u / 2, u * 0.45, u / 2, u * 0.74));
                    g2.fill(new Ellipse2D.Double(u / 2 - 1, u * 0.25, 2, 2));
                    break;
                case HAPUS:
                    g2.draw(new Line2D.Double(2.5, 4, u - 2.5, 4));
                    g2.draw(new Line2D.Double(u * 0.36, 2, u * 0.64, 2));
                    Path2D tong = new Path2D.Double();
                    tong.moveTo(4, 4);
                    tong.lineTo(5, u - 2);
                    tong.lineTo(u - 5, u - 2);
                    tong.lineTo(u - 4, 4);
                    g2.draw(tong);
                    g2.draw(new Line2D.Double(u * 0.42, 6.5, u * 0.42, u - 4.5));
                    g2.draw(new Line2D.Double(u * 0.58, 6.5, u * 0.58, u - 4.5));
                    break;
                case TUTUP:
                    g2.draw(new Line2D.Double(2.5, 2.5, u - 2.5, u - 2.5));
                    g2.draw(new Line2D.Double(u - 2.5, 2.5, 2.5, u - 2.5));
                    break;
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return ukuran;
        }

        @Override
        public int getIconHeight() {
            return ukuran;
        }
    }

    // Untuk pengujian form secara mandiri tanpa mengubah FormUtama.
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Kelola Inventaris");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setSize(1080, 680);
            frame.setContentPane(new JScrollPane(
                    new FormKelolaInventaris(1, "Organisasi Contoh", "2441720001")));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
