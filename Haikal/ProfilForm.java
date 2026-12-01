import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.sql.*;
import java.util.regex.Pattern;

public class ProfilForm extends JFrame {
    private static final int BIO_MAX = 300;
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\-\\s()]{8,20}$");

    private final JTextField campusField = new JTextField();
    private final JTextField majorField = new JTextField();
    private final JSpinner semesterSpin = new JSpinner(new SpinnerNumberModel(1, 1, 14, 1));
    private final JTextField cityField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextArea bioArea = new JTextArea(4, 30);
    private final JLabel bioCount = Theme.subtitle("0/" + BIO_MAX);

    public ProfilForm() {
        super("SkillBridge - Edit Profil");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 700);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        for (JTextField f : new JTextField[]{campusField, majorField, cityField, phoneField}) Theme.input(f);
        semesterSpin.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        semesterSpin.setPreferredSize(new Dimension(80, 32));

        bioArea.setLineWrap(true);
        bioArea.setWrapStyleWord(true);
        bioArea.setBackground(Theme.SURFACE);
        bioArea.setForeground(Theme.INK);
        bioArea.setCaretColor(Theme.INK);
        bioArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        bioArea.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                updateCount();
            }

            public void removeUpdate(DocumentEvent e) {
                updateCount();
            }

            public void changedUpdate(DocumentEvent e) {
                updateCount();
            }
        });

        // ----- Judul + banner -----
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel tag = Theme.tag("Mahasiswa");
        JLabel title = Theme.title("Edit Profil");
        JLabel sub = Theme.subtitle("Biodata akademik, domisili, kontak, dan bio singkatmu.");
        JPanel banner = Theme.banner("Lengkapi biodata agar profilmu mudah dipahami saat dilihat HR.");
        for (JComponent c : new JComponent[]{tag, title, sub, banner}) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);
        header.add(Box.createVerticalStrut(12));
        header.add(banner);

        // ----- Kartu isian (grid 6 kolom) -----
        JPanel bioHead = new JPanel(new BorderLayout());
        bioHead.setOpaque(false);
        bioHead.add(Theme.tag("Bio singkat"), BorderLayout.WEST);
        bioHead.add(bioCount, BorderLayout.EAST);
        JPanel bioPanel = new JPanel(new BorderLayout(0, 6));
        bioPanel.setOpaque(false);
        bioPanel.add(bioHead, BorderLayout.NORTH);
        bioPanel.add(Theme.scroll(bioArea, Theme.SURFACE), BorderLayout.CENTER);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        place(grid, Theme.field("Kampus", campusField), 0, 0, 3);
        place(grid, Theme.field("Program studi", majorField), 3, 0, 3);
        place(grid, Theme.field("Semester", semesterSpin), 0, 1, 1);
        place(grid, Theme.field("Domisili", cityField), 1, 1, 2);
        place(grid, Theme.field("Kontak (No. HP)", phoneField), 3, 1, 3);
        place(grid, bioPanel, 0, 2, 6);

        JPanel card = Theme.card();
        card.add(grid, BorderLayout.NORTH);

        // ----- Tombol -----
        JButton saveBtn = Theme.accent("Simpan Profil");
        saveBtn.addActionListener(e -> save());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(saveBtn);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        body.add(header, BorderLayout.NORTH);
        body.add(card, BorderLayout.CENTER);
        body.add(buttons, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(Theme.topBar(this, 1), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        load();
    }

    private static void place(JPanel p, JComponent c, int x, int y, int w) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x;
        g.gridy = y;
        g.gridwidth = w;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, x == 0 ? 0 : 12, 12, 0);
        p.add(c, g);
    }

    private void updateCount() {
        int n = bioArea.getText().length();
        bioCount.setText(n + "/" + BIO_MAX);
        bioCount.setForeground(n > BIO_MAX ? Theme.ACCENT_DARK : Theme.MUTED);
    }

    private void load() {
        String sql = "SELECT campus, major, semester, city, phone, bio FROM student_profiles WHERE user_id = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    campusField.setText(nz(rs.getString(1)));
                    majorField.setText(nz(rs.getString(2)));
                    int sem = rs.getInt(3);
                    if (!rs.wasNull()) semesterSpin.setValue(sem);
                    cityField.setText(nz(rs.getString(4)));
                    phoneField.setText(nz(rs.getString(5)));
                    bioArea.setText(nz(rs.getString(6)));
                }
            }
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void save() {
        String campus = campusField.getText().trim();
        String major = majorField.getText().trim();
        String phone = phoneField.getText().trim();
        String bio = bioArea.getText().trim();

        if (campus.isEmpty() || major.isEmpty()) {
            warn("Kampus dan program studi wajib diisi.");
            return;
        }
        if (!phone.isEmpty() && !PHONE.matcher(phone).matches()) {
            warn("Format kontak tidak valid (8-20 karakter: angka, spasi, +, -, atau tanda kurung).");
            return;
        }
        if (bio.length() > BIO_MAX) {
            warn("Bio maksimal " + BIO_MAX + " karakter (sekarang " + bio.length() + ").");
            return;
        }

        String sql = "INSERT INTO student_profiles (user_id, campus, major, semester, city, phone, bio) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT (user_id) DO UPDATE SET campus = EXCLUDED.campus, major = EXCLUDED.major, "
                + "semester = EXCLUDED.semester, city = EXCLUDED.city, phone = EXCLUDED.phone, bio = EXCLUDED.bio";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            ps.setString(2, campus);
            ps.setString(3, major);
            ps.setInt(4, (Integer) semesterSpin.getValue());
            ps.setString(5, blankToNull(cityField.getText()));
            ps.setString(6, blankToNull(phone));
            ps.setString(7, blankToNull(bio));
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Profil disimpan.");
        } catch (Exception ex) {
            error(ex);
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Perhatian", JOptionPane.WARNING_MESSAGE);
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}