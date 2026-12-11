import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.util.regex.Pattern;

/**
 * Form 1 (Autentikasi): halaman Masuk dan Daftar akun baru untuk Mahasiswa maupun Mitra HR.
 * Menggunakan CardLayout agar tab Masuk dan Daftar berganti di jendela yang sama.
 */
public class AuthForm extends JFrame {
    // Pola validasi format email sederhana (harus mengandung @ dan domain)
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    // Komponen pengatur perpindahan tab Masuk / Daftar
    private final CardLayout cards = new CardLayout();
    private final JPanel host = new JPanel(cards);
    private final JLabel loginTab = Theme.tab("Masuk");
    private final JLabel registerTab = Theme.tab("Daftar");

    // Field form Masuk
    private final JTextField loginEmail = new JTextField();
    private final JPasswordField loginPass = new JPasswordField();

    // Field form Daftar
    private final JTextField regName = new JTextField();
    private final JTextField regEmail = new JTextField();
    private final JPasswordField regPass = new JPasswordField();
    private final JPasswordField regConfirm = new JPasswordField();
    private final JComboBox<String> roleBox = new JComboBox<>(new String[]{"Mahasiswa", "Mitra HR"});

    /** Membangun antarmuka AuthForm (panel branding di kiri, tab Masuk/Daftar di kanan). */
    public AuthForm() {
        super("SkillBridge - Masuk");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG);

        for (JTextField f : new JTextField[]{loginEmail, loginPass, regName, regEmail, regPass, regConfirm}) {
            Theme.input(f);
        }
        Theme.combo(roleBox);

        host.setOpaque(false);
        host.add(top(buildLogin()), "login");
        host.add(top(buildRegister()), "register");

        // Tab Masuk / Daftar
        loginTab.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showTab(true);
            }
        });
        registerTab.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showTab(false);
            }
        });
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tabs.setOpaque(false);
        tabs.add(loginTab);
        tabs.add(registerTab);

        JPanel formArea = new JPanel(new BorderLayout(0, 16));
        formArea.setOpaque(false);
        formArea.add(tabs, BorderLayout.NORTH);
        formArea.add(host, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));
        right.add(formArea, BorderLayout.NORTH);

        add(buildBrandPanel(), BorderLayout.WEST);
        add(right, BorderLayout.CENTER);
        showTab(true);
    }

    // ---------- Panel kiri (gelap) ----------
    /** Membangun panel branding berwarna gelap di sisi kiri jendela. */
    private JPanel buildBrandPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.INK);
        p.setPreferredSize(new Dimension(300, 0));
        p.setBorder(BorderFactory.createEmptyBorder(56, 32, 32, 32));

        JLabel name = new JLabel("SkillBridge");
        name.setFont(Theme.BASE.deriveFont(Font.BOLD, 28f));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bar = new JPanel();
        bar.setBackground(Theme.ACCENT);
        bar.setPreferredSize(new Dimension(48, 4));
        bar.setMaximumSize(new Dimension(48, 4));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tagline = new JLabel("<html><div style='width:180px'>Lihat seberapa dekat skill-mu dengan karier "
                + "yang dituju, lengkap dengan bukti di baliknya.</div></html>");
        tagline.setForeground(Theme.BLUE_TINT);
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(name);
        p.add(Box.createVerticalStrut(12));
        p.add(bar);
        p.add(Box.createVerticalStrut(16));
        p.add(tagline);
        p.add(Box.createVerticalGlue());
        return p;
    }

    // ---------- Form Masuk ----------
    /** Membangun kartu form Masuk; menekan Enter di kolom password langsung memicu login. */
    private JPanel buildLogin() {
        JButton btn = Theme.accent("Masuk");
        btn.addActionListener(e -> doLogin());
        loginPass.addActionListener(e -> doLogin());

        JPanel card = Theme.card();
        card.add(stack(
                Theme.title("Selamat datang kembali"),
                Theme.subtitle("Masuk untuk melanjutkan ke dashboard sesuai perananmu."),
                Theme.field("Email", loginEmail),
                Theme.field("Password", loginPass),
                btn), BorderLayout.NORTH);
        return card;
    }

    // ---------- Form Daftar ----------
    /** Membangun kartu form Daftar untuk membuat akun Mahasiswa atau Mitra HR baru. */
    private JPanel buildRegister() {
        JButton btn = Theme.accent("Buat Akun");
        btn.addActionListener(e -> doRegister());
        regConfirm.addActionListener(e -> doRegister());

        JPanel card = Theme.card();
        card.add(stack(
                Theme.title("Buat akun baru"),
                Theme.subtitle("Daftar sebagai mahasiswa atau mitra HR."),
                Theme.field("Daftar sebagai", roleBox),
                Theme.field("Nama lengkap", regName),
                Theme.field("Email", regEmail),
                Theme.field("Password (min. 6 karakter)", regPass),
                Theme.field("Ulangi password", regConfirm),
                btn), BorderLayout.NORTH);
        return card;
    }

    // CardLayout menyamakan tinggi semua kartu; tempel ke atas agar kartu pendek tidak ikut melar
    private static JPanel top(JComponent card) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(card, BorderLayout.NORTH);
        return p;
    }

    // Susun komponen vertikal, melebar penuh, dengan jarak antar baris
    private static JPanel stack(JComponent... parts) {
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

    /** Mengganti tampilan antara tab Masuk (true) dan Daftar (false) serta memperbarui judul jendela. */
    private void showTab(boolean login) {
        cards.show(host, login ? "login" : "register");
        Theme.setTabActive(loginTab, login);
        Theme.setTabActive(registerTab, !login);
        setTitle(login ? "SkillBridge - Masuk" : "SkillBridge - Daftar");
    }

    // ---------- Aksi ----------
    /** Memvalidasi input login, mencocokkan hash password di database, lalu mengarahkan ke dashboard sesuai peran. */
    private void doLogin() {
        String email = loginEmail.getText().trim().toLowerCase();
        String pass = new String(loginPass.getPassword());
        // Validasi input dasar: email dan password tidak boleh kosong
        if (email.isEmpty() || pass.isEmpty()) {
            warn("Email dan password wajib diisi.");
            return;
        }

        // Cocokkan email dan hash SHA-256 password terhadap tabel users

        String sql = "SELECT id, name, role FROM users WHERE email = ? AND password_hash = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, Auth.sha256(pass));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    warn("Email atau password salah.");
                    return;
                }
                Db.userId = rs.getInt("id");
                Db.userName = rs.getString("name");
                Auth.role = rs.getString("role");
            }
        } catch (Exception ex) {
            error(ex);
            return;
        }

        // Masuk ke dashboard sesuai hak akses
        switch (Auth.role) {
            case "student" -> Nav.go(this, 2);
            case "admin" -> Nav.go(this, 7);
            case "hr" -> Nav.go(this, 8);
            default -> {
                Auth.clear();
                warn("Peran akun tidak dikenali.");
            }
        }
    }

    /** Memvalidasi input pendaftaran, menyimpan pengguna baru ke tabel users, lalu kembali ke tab Masuk. */
    private void doRegister() {
        String name = regName.getText().trim();
        String email = regEmail.getText().trim().toLowerCase();
        String pass = new String(regPass.getPassword());
        String confirm = new String(regConfirm.getPassword());
        String role = roleBox.getSelectedIndex() == 0 ? "student" : "hr";

        // Validasi input pendaftaran secara berurutan:
        // 1. Nama lengkap tidak boleh kosong
        if (name.isEmpty()) {
            warn("Nama wajib diisi.");
            return;
        }
        // 2. Format email harus sesuai pola regex (ada @ dan domain)
        if (!EMAIL.matcher(email).matches()) {
            warn("Format email tidak valid.");
            return;
        }
        // 3. Panjang password minimal 6 karakter
        if (pass.length() < 6) {
            warn("Password minimal 6 karakter.");
            return;
        }
        // 4. Password dan konfirmasi password harus sama persis
        if (!pass.equals(confirm)) {
            warn("Konfirmasi password tidak sama.");
            return;
        }

        String sql = "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, Auth.sha256(pass));
            ps.setString(4, role);
            ps.executeUpdate();
        } catch (SQLException ex) {
            // 23505 = pelanggaran UNIQUE (email sudah dipakai)
            warn("23505".equals(ex.getSQLState()) ? "Email sudah terdaftar." : ex.getMessage());
            return;
        }

        JOptionPane.showMessageDialog(this, "Akun berhasil dibuat. Silakan masuk.");
        regName.setText("");
        regPass.setText("");
        regConfirm.setText("");
        loginEmail.setText(email);
        loginPass.setText("");
        regEmail.setText("");
        showTab(true);
    }

    /** Menampilkan dialog peringatan validasi ke pengguna. */
    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Perhatian", JOptionPane.WARNING_MESSAGE);
    }

    /** Menampilkan dialog error teknis (misalnya kegagalan koneksi database). */
    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
