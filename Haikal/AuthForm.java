import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.regex.Pattern;

public class AuthForm extends JFrame {

    // ===== Konstanta =====
    private static final int NAME_MAX = 100;
    private static final int EMAIL_MAX = 150;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    // ===== Komponen Navigasi Tab =====
    private final CardLayout cards = new CardLayout();
    private final JPanel host = new JPanel(cards);
    private final JLabel loginTab = Theme.tab("Masuk");
    private final JLabel registerTab = Theme.tab("Daftar");

    // ===== Komponen Form Masuk =====
    private final JTextField loginEmail = new JTextField();
    private final JLabel loginEmailFeedback = Theme.validationLabel();
    private final JPasswordField loginPass = new JPasswordField();
    private final JLabel loginPassFeedback = Theme.validationLabel();

    // ===== Komponen Form Daftar =====
    private final JTextField regName = new JTextField();
    private final JLabel regNameFeedback = Theme.validationLabel();
    private final JTextField regEmail = new JTextField();
    private final JLabel regEmailFeedback = Theme.validationLabel();
    private final JPasswordField regPass = new JPasswordField();
    private final JLabel regPassFeedback = Theme.validationLabel();
    private final JPasswordField regConfirm = new JPasswordField();
    private final JLabel regConfirmFeedback = Theme.validationLabel();
    private final JComboBox<String> roleBox = new JComboBox<>(new String[]{"Mahasiswa", "Mitra HR"});

    private final Set<JTextComponent> touchedInputs = Collections.newSetFromMap(new IdentityHashMap<>());

    // ===== Constructor =====
    public AuthForm() {
        super("SkillBridge - Masuk");
        initWindow();
        setupInputs();
        bindEvents();
        buildLayout();
        showTab(true);
    }

    // ===== 1. Setup Window & Komponen =====
    private void initWindow() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG);
    }

    private void setupInputs() {
        for (JTextField field : new JTextField[]{loginEmail, loginPass, regName, regEmail, regPass, regConfirm}) {
            Theme.input(field);
        }
        Theme.combo(roleBox);
    }

    private void bindEvents() {
        watchInput(loginEmail, () -> updateEmailFeedback(loginEmail, loginEmailFeedback));
        watchInput(loginPass, this::updateLoginPasswordFeedback);

        watchInput(regName, this::updateNameFeedback);
        watchInput(regEmail, () -> updateEmailFeedback(regEmail, regEmailFeedback));
        watchInput(regPass, () -> {
            updateRegisterPasswordFeedback();
            updateConfirmFeedback();
        });
        watchInput(regConfirm, this::updateConfirmFeedback);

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
    }

    // ===== 2. Layout UI =====
    private void buildLayout() {
        host.setOpaque(false);
        host.add(buildLogin(), "login");
        host.add(buildRegister(), "register");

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
    }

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

        JLabel tagline = new JLabel("<html><div style='width:210px'>Lihat seberapa dekat skill-mu dengan karier "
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

    private JPanel buildLogin() {
        JButton btn = Theme.accent("Masuk");
        btn.addActionListener(e -> doLogin());
        loginPass.addActionListener(e -> doLogin());

        JPanel card = Theme.card();
        card.add(stack(
                Theme.title("Selamat datang kembali"),
                Theme.subtitle("Masuk untuk melanjutkan ke dashboard sesuai perananmu."),
                Theme.field("Email", loginEmail, loginEmailFeedback),
                Theme.field("Password", passwordInput(loginPass), loginPassFeedback),
                btn), BorderLayout.NORTH);
        return card;
    }

    private JPanel buildRegister() {
        JButton btn = Theme.accent("Buat Akun");
        btn.addActionListener(e -> doRegister());
        regConfirm.addActionListener(e -> doRegister());

        JButton cancelBtn = Theme.ghost("Batal");
        cancelBtn.addActionListener(e -> cancelRegister());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelBtn);
        buttons.add(btn);

        JPanel card = Theme.card();
        card.add(stack(
                Theme.title("Buat akun baru"),
                Theme.subtitle("Daftar sebagai mahasiswa atau mitra HR."),
                Theme.field("Daftar sebagai", roleBox),
                Theme.field("Nama lengkap", regName, regNameFeedback),
                Theme.field("Email", regEmail, regEmailFeedback),
                Theme.field("Password (min. 6 karakter)", passwordInput(regPass), regPassFeedback),
                Theme.field("Ulangi password", passwordInput(regConfirm), regConfirmFeedback),
                buttons), BorderLayout.NORTH);
        return card;
    }

    private JComponent passwordInput(JPasswordField field) {
        JPanel input = new JPanel(new BorderLayout(8, 0));
        input.setBackground(Theme.SURFACE);
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 8, 0, 4)));
        field.setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 2));
        input.add(field, BorderLayout.CENTER);

        char echoChar = field.getEchoChar();
        JButton toggle = new JButton("Lihat");
        toggle.setFont(Theme.BOLD);
        toggle.setForeground(Theme.PRIMARY);
        toggle.setContentAreaFilled(false);
        toggle.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        toggle.setFocusable(false);
        toggle.addActionListener(e -> {
            boolean showPassword = field.getEchoChar() != 0;
            field.setEchoChar(showPassword ? (char) 0 : echoChar);
            toggle.setText(showPassword ? "Sembunyikan" : "Lihat");
        });
        input.add(toggle, BorderLayout.EAST);
        return input;
    }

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

    private void showTab(boolean login) {
        cards.show(host, login ? "login" : "register");
        Theme.setTabActive(loginTab, login);
        Theme.setTabActive(registerTab, !login);
        setTitle(login ? "SkillBridge - Masuk" : "SkillBridge - Daftar");
    }

    // ===== 3. Validasi & Feedback =====
    private void updateEmailFeedback(JTextField field, JLabel feedback) {
        String email = field.getText().trim();
        String message = "";
        if (touchedInputs.contains(field)) {
            if (email.isEmpty()) {
                message = "Email wajib diisi.";
            } else if (!EMAIL.matcher(email).matches()) {
                message = "Format email tidak valid.";
            } else if (email.length() > EMAIL_MAX) {
                message = "Email maksimal " + EMAIL_MAX + " karakter.";
            }
        }
        feedback.setText(message.isEmpty() ? " " : message);
    }

    private void updateLoginPasswordFeedback() {
        String message = touchedInputs.contains(loginPass) && loginPass.getPassword().length == 0
                ? "Password wajib diisi."
                : "";
        loginPassFeedback.setText(message.isEmpty() ? " " : message);
    }

    private void updateNameFeedback() {
        String name = regName.getText().trim();
        String message = "";
        if (touchedInputs.contains(regName)) {
            if (name.isEmpty()) {
                message = "Nama wajib diisi.";
            } else if (name.length() > NAME_MAX) {
                message = "Nama maksimal " + NAME_MAX + " karakter.";
            }
        }
        regNameFeedback.setText(message.isEmpty() ? " " : message);
    }

    private void updateRegisterPasswordFeedback() {
        String password = new String(regPass.getPassword());
        String message = "";
        if (touchedInputs.contains(regPass)) {
            if (password.isEmpty()) {
                message = "Password wajib diisi.";
            } else if (password.length() < 6) {
                message = "Password minimal 6 karakter.";
            }
        }
        regPassFeedback.setText(message.isEmpty() ? " " : message);
    }

    private void updateConfirmFeedback() {
        String password = new String(regPass.getPassword());
        String confirm = new String(regConfirm.getPassword());
        String message = "";
        if (touchedInputs.contains(regConfirm)) {
            if (confirm.isEmpty()) {
                message = "Konfirmasi password wajib diisi.";
            } else if (!password.equals(confirm)) {
                message = "Konfirmasi password tidak sama.";
            }
        }
        regConfirmFeedback.setText(message.isEmpty() ? " " : message);
    }

    private boolean isEmailValid(String email) {
        return !email.isEmpty() && EMAIL.matcher(email).matches() && email.length() <= EMAIL_MAX;
    }

    private boolean validateLogin(String email, String pass) {
        touch(loginEmail, loginPass);
        updateEmailFeedback(loginEmail, loginEmailFeedback);
        updateLoginPasswordFeedback();

        if (!isEmailValid(email)) {
            loginEmail.requestFocusInWindow();
            return false;
        }
        if (pass.isEmpty()) {
            loginPass.requestFocusInWindow();
            return false;
        }
        return true;
    }

    private boolean validateRegister(String name, String email, String pass, String confirm) {
        touch(regName, regEmail, regPass, regConfirm);
        updateNameFeedback();
        updateEmailFeedback(regEmail, regEmailFeedback);
        updateRegisterPasswordFeedback();
        updateConfirmFeedback();

        boolean valid = !name.isEmpty()
                && name.length() <= NAME_MAX
                && isEmailValid(email)
                && pass.length() >= 6
                && !confirm.isEmpty()
                && pass.equals(confirm);

        if (!valid) {
            focusFirstInvalidRegisterField(name, email, pass, confirm);
        }
        return valid;
    }

    private void focusFirstInvalidRegisterField(String name, String email, String password, String confirm) {
        if (name.isEmpty() || name.length() > NAME_MAX) {
            regName.requestFocusInWindow();
        } else if (!isEmailValid(email)) {
            regEmail.requestFocusInWindow();
        } else if (password.length() < 6) {
            regPass.requestFocusInWindow();
        } else if (confirm.isEmpty() || !password.equals(confirm)) {
            regConfirm.requestFocusInWindow();
        }
    }

    // ===== 4. Aksi & Database =====
    private void doLogin() {
        String email = loginEmail.getText().trim().toLowerCase();
        String pass = new String(loginPass.getPassword());

        if (!validateLogin(email, pass)) {
            return;
        }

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

        if ("student".equals(Auth.role)) {
            Nav.go(this, 1);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Login berhasil sebagai Mitra HR.\nDashboard HR belum tersedia di versi GUI ini.");
            Auth.clear();
            loginPass.setText("");
        }
    }

    private void doRegister() {
        String name = regName.getText().trim();
        String email = regEmail.getText().trim().toLowerCase();
        String pass = new String(regPass.getPassword());
        String confirm = new String(regConfirm.getPassword());
        String role = roleBox.getSelectedIndex() == 0 ? "student" : "hr";

        if (!validateRegister(name, email, pass, confirm)) {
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
            if ("23505".equals(ex.getSQLState())) {
                regEmailFeedback.setText("Email sudah terdaftar.");
                regEmail.requestFocusInWindow();
            } else {
                error(ex);
            }
            return;
        }

        JOptionPane.showMessageDialog(this, "Akun berhasil dibuat. Silakan masuk.");
        clearRegisterForm();
        loginEmail.setText(email);
        loginPass.setText("");
        touchedInputs.remove(loginEmail);
        touchedInputs.remove(loginPass);
        updateEmailFeedback(loginEmail, loginEmailFeedback);
        updateLoginPasswordFeedback();
        showTab(true);
    }

    private void cancelRegister() {
        clearRegisterForm();
        showTab(true);
    }

    private void clearRegisterForm() {
        regName.setText("");
        regEmail.setText("");
        regPass.setText("");
        regConfirm.setText("");
        roleBox.setSelectedIndex(0);
        touchedInputs.remove(regName);
        touchedInputs.remove(regEmail);
        touchedInputs.remove(regPass);
        touchedInputs.remove(regConfirm);
        updateNameFeedback();
        updateEmailFeedback(regEmail, regEmailFeedback);
        updateRegisterPasswordFeedback();
        updateConfirmFeedback();
    }

    // ===== 5. Helper =====
    private void watchInput(JTextComponent input, Runnable update) {
        DocumentListener listener = new DocumentListener() {
            private void changed() {
                touchedInputs.add(input);
                update.run();
            }

            public void insertUpdate(DocumentEvent e) { changed(); }
            public void removeUpdate(DocumentEvent e) { changed(); }
            public void changedUpdate(DocumentEvent e) { changed(); }
        };
        input.getDocument().addDocumentListener(listener);
        input.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                touchedInputs.add(input);
                update.run();
            }
        });
    }

    private void touch(JTextComponent... inputs) {
        Collections.addAll(touchedInputs, inputs);
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Perhatian", JOptionPane.WARNING_MESSAGE);
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}