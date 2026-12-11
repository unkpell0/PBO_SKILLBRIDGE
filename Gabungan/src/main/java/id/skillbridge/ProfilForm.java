package id.skillbridge;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.ParseException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

public class ProfilForm extends JFrame {

    // ===== Konstanta =====
    private static final int CAMPUS_MAX = 150;
    private static final int MAJOR_MAX = 100;
    private static final int CITY_MAX = 100;
    private static final int BIO_MAX = 300;
    private static final Pattern PHONE = Pattern.compile("^(?:\\+628|08)[0-9]{8,11}$");

    // ===== Komponen Form =====
    private final JTextField campusField = new JTextField();
    private final JLabel campusFeedback = Theme.validationLabel();

    private final JTextField majorField = new JTextField();
    private final JLabel majorFeedback = Theme.validationLabel();

    private final JSpinner semesterSpin = new JSpinner(new SpinnerNumberModel(1, 1, 9, 1));
    private final JFormattedTextField semesterField = ((JSpinner.DefaultEditor) semesterSpin.getEditor())
            .getTextField();
    private final JLabel semesterFeedback = Theme.validationLabel();

    private final JTextField cityField = new JTextField();
    private final JLabel cityFeedback = Theme.validationLabel();

    private final JTextField phoneField = new JTextField();
    private final JTextArea phoneFeedback = new JTextArea(2, 1);

    private final JTextArea bioArea = new JTextArea(4, 30);
    private final JLabel bioCount = Theme.subtitle("0/" + BIO_MAX);
    private final JLabel bioFeedback = Theme.validationLabel();
    private final JCheckBox publicBox = new JCheckBox("Tampilkan profil saya ke HR (publik)");

    private final Set<JTextComponent> touchedInputs = Collections.newSetFromMap(new IdentityHashMap<>());

    // ===== Constructor =====
    public ProfilForm() {
        super("SkillBridge - Edit Profil");
        initWindow();
        setupInputs();
        bindEvents();
        buildLayout();
        load();
    }

    // ===== 1. Setup Window & Komponen =====
    private void initWindow() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 700);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);
    }

    private void setupInputs() {
        for (JTextField field : new JTextField[] { campusField, majorField, cityField, phoneField }) {
            Theme.input(field);
        }
        restrictPhoneInput();

        phoneFeedback.setEditable(false);
        phoneFeedback.setFocusable(false);
        phoneFeedback.setLineWrap(true);
        phoneFeedback.setWrapStyleWord(true);
        phoneFeedback.setOpaque(false);
        phoneFeedback.setForeground(Theme.ACCENT_DARK);
        phoneFeedback.setFont(Theme.BASE.deriveFont(11f));
        phoneFeedback.setBorder(BorderFactory.createEmptyBorder());
        phoneFeedback.setPreferredSize(new Dimension(1, 30));
        phoneFeedback.setMinimumSize(new Dimension(0, 30));

        for (JLabel feedback : new JLabel[] { semesterFeedback, cityFeedback }) {
            feedback.setPreferredSize(new Dimension(1, 30));
            feedback.setMinimumSize(new Dimension(0, 30));
            feedback.setVerticalAlignment(SwingConstants.TOP);
        }

        semesterSpin.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        semesterSpin.setPreferredSize(new Dimension(80, 32));
        semesterField.setFocusLostBehavior(JFormattedTextField.PERSIST);

        bioArea.setLineWrap(true);
        bioArea.setWrapStyleWord(true);
        bioArea.setBackground(Theme.SURFACE);
        bioArea.setForeground(Theme.INK);
        bioArea.setCaretColor(Theme.INK);
        bioArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
    }

    private void bindEvents() {
        watchInput(campusField, this::updateCampusFeedback);
        watchInput(majorField, this::updateMajorFeedback);
        watchInput(cityField, this::updateCityFeedback);
        watchInput(semesterField, this::updateSemesterFeedback);
        watchInput(phoneField, this::updatePhoneFeedback);
        watchInput(bioArea, this::updateCount);

        semesterSpin.addChangeListener(e -> {
            touchedInputs.add(semesterField);
            updateSemesterFeedback();
        });
    }

    // ===== 2. Layout UI =====
    private void buildLayout() {
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        body.add(buildHeader(), BorderLayout.NORTH);
        body.add(buildFormCard(), BorderLayout.CENTER);
        body.add(buildButtons(), BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(Theme.topBar(this, 2), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel tag = Theme.tag("Mahasiswa");
        JLabel title = Theme.title("Edit Profil");
        JLabel sub = Theme.subtitle("Biodata akademik, domisili, kontak, dan bio singkatmu.");
        JPanel banner = Theme.banner("Lengkapi biodata agar profilmu mudah dipahami saat dilihat HR.");

        for (JComponent c : new JComponent[] { tag, title, sub, banner }) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);
        header.add(Box.createVerticalStrut(12));
        header.add(banner);
        return header;
    }

    private JPanel buildFormCard() {
        JPanel academicRow = new JPanel(new GridLayout(1, 2, 18, 0));
        academicRow.setOpaque(false);
        academicRow.add(Theme.field("Kampus", campusField, campusFeedback));
        academicRow.add(Theme.field("Program studi", majorField, majorFeedback));

        JPanel semesterInput = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        semesterInput.setOpaque(false);
        semesterInput.add(semesterSpin);

        JPanel contactRow = new JPanel(new GridLayout(1, 3, 18, 0));
        contactRow.setOpaque(false);
        contactRow.add(Theme.field("Semester", semesterInput, semesterFeedback));
        contactRow.add(Theme.field("Domisili", cityField, cityFeedback));
        contactRow.add(Theme.field("Kontak (No. HP)", phoneField, phoneFeedback));

        JPanel bioHead = new JPanel(new BorderLayout());
        bioHead.setOpaque(false);
        bioHead.add(Theme.tag("Bio singkat"), BorderLayout.WEST);
        bioHead.add(bioCount, BorderLayout.EAST);

        JPanel bioPanel = new JPanel(new BorderLayout(0, 6));
        bioPanel.setOpaque(false);
        bioPanel.add(bioHead, BorderLayout.NORTH);
        bioPanel.add(Theme.scroll(bioArea, Theme.SURFACE), BorderLayout.CENTER);
        bioPanel.add(bioFeedback, BorderLayout.SOUTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        addRow(grid, academicRow, 0, 16);
        addRow(grid, contactRow, 1, 16);
        addRow(grid, bioPanel, 2, 0);

        JPanel card = Theme.card();
        card.add(grid, BorderLayout.NORTH);
        return card;
    }

    private JPanel buildButtons() {
        publicBox.setOpaque(false);
        publicBox.setForeground(Theme.INK);
        publicBox.setFont(Theme.BASE);
        publicBox.setFocusPainted(false);

        JButton saveBtn = Theme.accent("Simpan Profil");
        saveBtn.addActionListener(e -> save());

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        buttons.add(publicBox, BorderLayout.WEST);
        buttons.add(saveBtn, BorderLayout.EAST);
        return buttons;
    }

    private static void addRow(JPanel panel, JComponent component, int y, int bottomGap) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = y;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, bottomGap, 0);
        panel.add(component, g);
    }

    // ===== 3. Validasi & Feedback =====
    private void updateCampusFeedback() {
        String campus = campusField.getText().trim();
        String message = "";
        if (touchedInputs.contains(campusField)) {
            if (campus.isEmpty()) {
                message = "Kampus wajib diisi.";
            } else if (campus.length() > CAMPUS_MAX) {
                message = "Kampus maksimal " + CAMPUS_MAX + " karakter.";
            }
        }
        campusFeedback.setText(message.isEmpty() ? " " : message);
    }

    private void updateMajorFeedback() {
        String major = majorField.getText().trim();
        String message = "";
        if (touchedInputs.contains(majorField)) {
            if (major.isEmpty()) {
                message = "Program studi wajib diisi.";
            } else if (major.length() > MAJOR_MAX) {
                message = "Program studi maksimal " + MAJOR_MAX + " karakter.";
            }
        }
        majorFeedback.setText(message.isEmpty() ? " " : message);
    }

    private void updateCityFeedback() {
        String city = cityField.getText().trim();
        String message = touchedInputs.contains(cityField) && city.length() > CITY_MAX
                ? "Domisili maksimal " + CITY_MAX + " karakter."
                : "";
        cityFeedback.setText(message.isEmpty() ? " " : message);
    }

    private void updatePhoneFeedback() {
        String phone = phoneField.getText().trim();
        String message = touchedInputs.contains(phoneField) && !phone.isEmpty() && !PHONE.matcher(phone).matches()
                ? "Nomor HP harus diawali +628 atau 08 (10-13 digit)."
                : "";
        phoneFeedback.setText(message);
    }

    private void updateSemesterFeedback() {
        String text = semesterField.getText().trim();
        String message = "";
        if (touchedInputs.contains(semesterField)) {
            try {
                int semester = Integer.parseInt(text);
                if (semester < 1 || semester > 9) {
                    message = "Semester harus antara 1 dan 9.";
                }
            } catch (NumberFormatException ex) {
                message = "Masukkan semester antara 1 dan 9.";
            }
        }
        semesterFeedback.setText(message.isEmpty() ? " " : message);
    }

    private void updateCount() {
        int n = bioArea.getText().length();
        bioCount.setText(n + "/" + BIO_MAX);
        bioCount.setForeground(n > BIO_MAX ? Theme.ACCENT_DARK : Theme.MUTED);
        String message = n > BIO_MAX ? "Bio maksimal " + BIO_MAX + " karakter." : "";
        bioFeedback.setText(message.isEmpty() ? " " : message);
    }

    private boolean isSemesterInputValid() {
        try {
            int semester = Integer.parseInt(semesterField.getText().trim());
            return semester >= 1 && semester <= 9;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private boolean validateForm(String campus, String major, String city, String phone, String bio) {
        touch(campusField, majorField, cityField, semesterField, phoneField, bioArea);
        updateCampusFeedback();
        updateMajorFeedback();
        updateCityFeedback();
        updatePhoneFeedback();
        updateSemesterFeedback();
        updateCount();

        boolean valid = !campus.isEmpty()
                && !major.isEmpty()
                && campus.length() <= CAMPUS_MAX
                && major.length() <= MAJOR_MAX
                && city.length() <= CITY_MAX
                && (phone.isEmpty() || PHONE.matcher(phone).matches())
                && isSemesterInputValid()
                && bio.length() <= BIO_MAX;

        if (!valid) {
            focusFirstInvalidField(campus, major, city, phone, bio);
        }
        return valid;
    }

    private void focusFirstInvalidField(String campus, String major, String city, String phone, String bio) {
        if (campus.isEmpty() || campus.length() > CAMPUS_MAX) {
            campusField.requestFocusInWindow();
        } else if (major.isEmpty() || major.length() > MAJOR_MAX) {
            majorField.requestFocusInWindow();
        } else if (city.length() > CITY_MAX) {
            cityField.requestFocusInWindow();
        } else if (!phone.isEmpty() && !PHONE.matcher(phone).matches()) {
            phoneField.requestFocusInWindow();
        } else if (!isSemesterInputValid()) {
            semesterField.requestFocusInWindow();
        } else if (bio.length() > BIO_MAX) {
            bioArea.requestFocusInWindow();
        }
    }

    // ===== 4. Database =====
    private void load() {
        String sql = "SELECT campus, major, semester, city, phone, bio, is_public FROM student_profiles WHERE user_id = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    campusField.setText(nz(rs.getString(1)));
                    majorField.setText(nz(rs.getString(2)));

                    int sem = rs.getInt(3);
                    if (!rs.wasNull()) {
                        semesterSpin.setValue(Math.min(Math.max(sem, 1), 9));
                        if (sem > 9) {
                            semesterFeedback.setText("Semester tersimpan melebihi batas 9; ditampilkan sebagai 9.");
                        }
                    }

                    cityField.setText(nz(rs.getString(4)));
                    phoneField.setText(sanitizePhone(nz(rs.getString(5))));
                    bioArea.setText(nz(rs.getString(6)));
                    publicBox.setSelected(rs.getBoolean(7));
                }
            }
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void save() {
        String campus = campusField.getText().trim();
        String major = majorField.getText().trim();
        String city = cityField.getText().trim();
        String phone = phoneField.getText().trim();
        String bio = bioArea.getText();

        if (!validateForm(campus, major, city, phone, bio)) {
            return;
        }

        try {
            semesterSpin.commitEdit();
        } catch (ParseException ex) {
            semesterFeedback.setText("Masukkan semester antara 1 dan 9.");
            semesterField.requestFocusInWindow();
            return;
        }

        String sql = "INSERT INTO student_profiles (user_id, campus, major, semester, city, phone, bio, is_public) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT (user_id) DO UPDATE SET campus = EXCLUDED.campus, major = EXCLUDED.major, "
                + "semester = EXCLUDED.semester, city = EXCLUDED.city, phone = EXCLUDED.phone, "
                + "bio = EXCLUDED.bio, is_public = EXCLUDED.is_public";

        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            ps.setString(2, campus);
            ps.setString(3, major);
            ps.setInt(4, (Integer) semesterSpin.getValue());
            ps.setString(5, blankToNull(city));
            ps.setString(6, blankToNull(phone));
            ps.setString(7, blankToNull(bio));
            ps.setBoolean(8, publicBox.isSelected());
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Profil disimpan.");
        } catch (Exception ex) {
            error(ex);
        }
    }

    // ===== 5. Helper =====
    private void restrictPhoneInput() {
        ((AbstractDocument) phoneField.getDocument()).setDocumentFilter(new DocumentFilter() {
            private boolean isValidPhoneInput(FilterBypass fb, int offset, int length, String text)
                    throws BadLocationException {
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                StringBuilder next = new StringBuilder(current);
                next.replace(offset, offset + length, text == null ? "" : text);
                return next.toString().matches("^\\+?[0-9]*$");
            }

            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attributes)
                    throws BadLocationException {
                if (isValidPhoneInput(fb, offset, 0, text)) {
                    super.insertString(fb, offset, text, attributes);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attributes)
                    throws BadLocationException {
                if (isValidPhoneInput(fb, offset, length, text)) {
                    super.replace(fb, offset, length, text, attributes);
                }
            }
        });
    }

    private void watchInput(JTextComponent input, Runnable update) {
        DocumentListener listener = new DocumentListener() {
            private void changed() {
                touchedInputs.add(input);
                update.run();
            }

            public void insertUpdate(DocumentEvent e) {
                changed();
            }

            public void removeUpdate(DocumentEvent e) {
                changed();
            }

            public void changedUpdate(DocumentEvent e) {
                changed();
            }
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

    private static String sanitizePhone(String value) {
        String cleaned = value.replaceAll("[^0-9+]", "");
        if (cleaned.startsWith("+")) {
            return "+" + cleaned.substring(1).replace("+", "");
        }
        return cleaned.replace("+", "");
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}