import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;

/** Satu tempat untuk semua warna dan gaya, supaya form tidak menulis warna sendiri. */
public final class Theme {
    private Theme() {
    }

    // ---------- Palet ----------
    public static final Color PRIMARY = new Color(0x1E3A8A);      // tombol utama, menu aktif, chip
    public static final Color ACCENT = new Color(0xFF1377);       // CTA
    public static final Color ACCENT_DARK = new Color(0xB90050);  // label kecil uppercase
    public static final Color INK = new Color(0x00002B);          // judul, bar gelap
    public static final Color MUTED = new Color(0x626278);        // deskripsi, subjudul
    public static final Color BG = new Color(0xFAFAFA);           // latar halaman
    public static final Color SURFACE = Color.WHITE;              // kartu, tabel
    public static final Color BLUE_TINT = new Color(0xEEF2FF);    // banner info, menu aktif
    public static final Color PINK_TINT = new Color(0xFFF0F6);    // kartu aksen
    public static final Color BORDER = new Color(0xE3E8F1);       // garis kartu & tabel
    public static final Color TABLE_HEADER = new Color(0xF2F2F2); // header tabel

    public static final Font BASE = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font BOLD = BASE.deriveFont(Font.BOLD);

    /** Panggil sekali di Main sebelum membuat form. */
    public static void install() {
        // Look and feel lintas-platform: warna kustom dihormati (Windows L&F mengabaikannya)
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        for (Object key : Collections.list(UIManager.getDefaults().keys())) {
            if (key.toString().endsWith(".font")) UIManager.put(key, new FontUIResource(BASE));
        }
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("List.selectionBackground", BLUE_TINT);
        UIManager.put("List.selectionForeground", INK);
        UIManager.put("ComboBox.selectionBackground", BLUE_TINT);
        UIManager.put("ComboBox.selectionForeground", INK);
    }

    // ---------- Teks ----------
    /** Label kategori kecil huruf kapital berwarna aksen gelap. */
    public static JLabel tag(String text) {
        JLabel l = new JLabel(text.toUpperCase());
        l.setFont(BASE.deriveFont(Font.BOLD, 11f));
        l.setForeground(ACCENT_DARK);
        return l;
    }

    /** Judul utama halaman/kartu berukuran besar dan tebal. */
    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(BASE.deriveFont(Font.BOLD, 22f));
        l.setForeground(INK);
        return l;
    }

    /** Subjudul atau teks penjelasan berwarna abu-abu redup. */
    public static JLabel subtitle(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(MUTED);
        return l;
    }

    // ---------- Kontainer ----------
    /** Membuat panel kartu putih dengan garis tepi tipis dan padding seragam. */
    public static JPanel card() {
        return card(SURFACE);
    }

    /** Membuat panel kartu dengan warna latar kustom. */
    public static JPanel card(Color bg) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(bg);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        return p;
    }

    /** Banner informasi berwarna biru lembut untuk petunjuk singkat di atas form. */
    public static JPanel banner(String text) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BLUE_TINT);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JLabel l = new JLabel(text);
        l.setForeground(PRIMARY);
        p.add(l);
        return p;
    }

    /** Membungkus komponen dengan JScrollPane bergaris tepi standar dan latar viewport tertentu. */
    public static JScrollPane scroll(Component c, Color viewportBg) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(BorderFactory.createLineBorder(BORDER));
        s.getViewport().setBackground(viewportBg);
        return s;
    }

    /** Bar gelap di atas: merek, menu sesuai peran (klik untuk pindah), nama pengguna, dan Keluar. */
    public static JPanel topBar(JFrame owner, int activeStep) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(INK);
        bar.setBorder(BorderFactory.createEmptyBorder(10, 24, 10, 24));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel brand = new JLabel("SkillBridge");
        brand.setFont(BASE.deriveFont(Font.BOLD, 16f));
        brand.setForeground(Color.WHITE);
        left.add(brand);
        left.add(Box.createHorizontalStrut(16));
        // Menu mengikuti peran; angka = argumen Nav.go (nomor form dari dosen)
        String[] names;
        int[] steps;
        if ("admin".equals(Auth.role)) {
            names = new String[]{"Master Data"};
            steps = new int[]{7};
        } else if ("hr".equals(Auth.role)) {
            names = new String[]{"Rekrutmen"};
            steps = new int[]{8};
        } else {
            names = new String[]{"Profil", "Target Karier", "Unggah CV", "Keahlian", "Bukti"};
            steps = new int[]{2, 3, 4, 5, 6};
        }
        for (int i = 0; i < names.length; i++) {
            final int step = steps[i];
            JLabel c = chip(names[i], step == activeStep);
            if (step != activeStep) {
                c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                c.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        Nav.go(owner, step);
                    }
                });
            }
            left.add(c);
        }

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        JLabel user = new JLabel(Db.userName == null ? "" : Db.userName);
        user.setForeground(SURFACE);
        JLabel logout = new JLabel("Keluar");
        logout.setFont(BOLD);
        logout.setForeground(BLUE_TINT);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Nav.logout(owner);
            }
        });
        right.add(user);
        right.add(logout);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    /** Item menu navigasi di topBar; ditandai latar biru lembut jika sedang aktif. */
    private static JLabel chip(String text, boolean active) {
        JLabel l = new JLabel(text);
        l.setFont(active ? BOLD : BASE);
        l.setOpaque(active);
        l.setBackground(BLUE_TINT);
        l.setForeground(active ? PRIMARY : SURFACE);
        l.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        return l;
    }

    // ---------- Input, label bidang, dan tab ----------
    /** Menerapkan gaya standar (latar, warna teks, kursor, dan padding) pada komponen input teks. */
    public static void input(javax.swing.text.JTextComponent c) {
        c.setBackground(SURFACE);
        c.setForeground(INK);
        c.setCaretColor(INK);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    }

    /** Label kecil uppercase di atas sebuah input. */
    public static JPanel field(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(tag(label), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    /** Membuat tombol tab yang dapat diklik; status aktif diatur melalui {@link #setTabActive}. */
    public static JLabel tab(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setOpaque(true);
        l.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setTabActive(l, false);
        return l;
    }

    /** Mengubah tampilan tab antara keadaan aktif (sorotan biru) dan tidak aktif. */
    public static void setTabActive(JLabel l, boolean active) {
        l.setBackground(active ? BLUE_TINT : BG);
        l.setForeground(active ? PRIMARY : MUTED);
        l.setFont(active ? BOLD : BASE);
    }

    /** Susun komponen vertikal, melebar penuh, dengan jarak antar baris. */
    public static JPanel stack(JComponent... parts) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        for (JComponent c : parts) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
            p.add(c);
            p.add(Box.createVerticalStrut(12));
        }
        return p;
    }

    // ---------- Tombol ----------
    /** Tombol aksi utama berwarna biru primer. */
    public static JButton primary(String text) {
        return new RoundedButton(text, PRIMARY, PRIMARY.darker(), Color.WHITE, false);
    }

    /** Tombol CTA (Call-to-Action) berwarna aksen merah muda. */
    public static JButton accent(String text) {
        return new RoundedButton(text, ACCENT, ACCENT_DARK, Color.WHITE, false);
    }

    /** Tombol sekunder bergaris tepi tipis tanpa isi warna mencolok. */
    public static JButton ghost(String text) {
        return new RoundedButton(text, SURFACE, BLUE_TINT, INK, true);
    }

    // ---------- Pilihan (chip) ----------
    /** Pilihan bergaya kartu untuk mengganti radio button. Pakai dengan ButtonGroup. */
    public static JToggleButton choice(String text) {
        return new ChoiceToggle(text);
    }

    /** Tombol toggle kustom berbentuk kartu membulat sebagai pengganti JRadioButton standar. */
    private static class ChoiceToggle extends JToggleButton {
        private boolean over;

        ChoiceToggle(String text) {
            super(text);
            setFont(BASE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    over = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    over = false;
                    repaint();
                }
            });
        }

        @Override
        public Color getForeground() {
            if (!isEnabled()) return MUTED;
            return isSelected() ? Color.WHITE : INK;
        }

        @Override
        public void setSelected(boolean b) {
            super.setSelected(b);
            setFont(b ? BOLD : BASE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1, h = getHeight() - 1;
            Color fill = !isEnabled() ? BG
                    : isSelected() ? PRIMARY
                    : over ? BLUE_TINT : SURFACE;
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w, h, 10, 10);
            if (!isSelected()) {
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, w, h, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Tombol JButton kustom dengan sudut membulat (rounded) dan efek hover. */
    private static class RoundedButton extends JButton {
        private final Color base, hover;
        private final boolean outlined;
        private boolean over;

        RoundedButton(String text, Color base, Color hover, Color fg, boolean outlined) {
            super(text);
            this.base = base;
            this.hover = hover;
            this.outlined = outlined;
            setForeground(fg);
            setFont(BOLD);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    over = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    over = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(over ? hover : base);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            if (outlined) {
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ---------- Input & tabel ----------
    /** Menerapkan gaya standar pada JComboBox. */
    public static void combo(JComboBox<?> c) {
        c.setBackground(SURFACE);
        c.setForeground(INK);
        c.setPreferredSize(new Dimension(220, 32));
    }

    /** Mengatur gaya JTable: tinggi baris, garis horizontal, padding sel, dan tampilan header. */
    public static void table(JTable t) {
        t.setRowHeight(30);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(BORDER);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setBackground(SURFACE);
        t.setForeground(INK);
        t.setSelectionBackground(BLUE_TINT);
        t.setSelectionForeground(INK);
        t.setFillsViewportHeight(true);

        // sel biasa: beri padding kiri-kanan
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tb, v, sel, false, r, c);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        });

        // header: abu muda, teks tebal, garis bawah
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 34));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tb, v, false, false, r, c);
                setBackground(TABLE_HEADER);
                setForeground(INK);
                setFont(BOLD);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                        BorderFactory.createEmptyBorder(0, 8, 0, 8)));
                return this;
            }
        });
    }
}
