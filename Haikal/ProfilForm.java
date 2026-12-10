import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.text.ParseException;
import java.awt.*;
import java.sql.*;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.regex.Pattern;

public class ProfilForm extends JFrame {
    private static final int CAMPUS_MAX = 150;
    private static final int MAJOR_MAX = 100;
    private static final int CITY_MAX = 100;
    private static final int BIO_MAX = 300;
    private static final Pattern PHONE = Pattern.compile("^[0-9]{8,20}$");

    private final JTextField campusField = new JTextField();
    private final JLabel campusFeedback = Theme.validationLabel();
    private final JTextField majorField = new JTextField();
    private final JLabel majorFeedback = Theme.validationLabel();
    private final JSpinner semesterSpin = new JSpinner(new SpinnerNumberModel(1, 1, 9, 1));
    private final JLabel semesterFeedback = Theme.validationLabel();
    private final JTextField cityField = new JTextField();
    private final JLabel cityFeedback = Theme.validationLabel();
    private final JTextField phoneField = new JTextField();
    private final JTextArea phoneFeedback = new JTextArea(2, 1);
    private final JTextArea bioArea = new JTextArea(4, 30);
    private final JLabel bioCount = Theme.subtitle("0/" + BIO_MAX);
    private final JLabel bioFeedback = Theme.validationLabel();
    private final Set<JTextComponent> touchedInputs = Collections.newSetFromMap(new IdentityHashMap<>());

    public ProfilForm() {
        super("SkillBridge - Edit Profil");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 700);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        for (JTextField f : new JTextField[]{campusField, majorField, cityField, phoneField}) Theme.input(f);
        restrictPhoneToDigits();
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
        semesterFeedback.setPreferredSize(new Dimension(1, 30));
        semesterFeedback.setMinimumSize(new Dimension(0, 30));
        semesterFeedback.setVerticalAlignment(SwingConstants.TOP);
        cityFeedback.setPreferredSize(new Dimension(1, 30));
        cityFeedback.setMinimumSize(new Dimension(0, 30));
        cityFeedback.setVerticalAlignment(SwingConstants.TOP);
        semesterSpin.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        semesterSpin.setPreferredSize(new Dimension(80, 32));
        JFormattedTextField semesterText = ((JSpinner.DefaultEditor) semesterSpin.getEditor()).getTextField();
        semesterText.setFocusLostBehavior(JFormattedTextField.PERSIST);
        watchInput(campusField, this::updateCampusFeedback);
        watchInput(majorField, this::updateMajorFeedback);
        watchInput(cityField, this::updateCityFeedback);
        watchInput(semesterText, this::updateSemesterFeedback);
        watchInput(phoneField, this::updatePhoneFeedback);
        semesterSpin.addChangeListener(e -> {
            touchedInputs.add(semesterText);
            updateSemesterFeedback();
        });

        bioArea.setLineWrap(true);
        bioArea.setWrapStyleWord(true);
        bioArea.setBackground(Theme.SURFACE);
        bioArea.setForeground(Theme.INK);
        bioArea.setCaretColor(Theme.INK);
        bioArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        bioArea.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() {
                touchedInputs.add(bioArea);
                updateCount();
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
        });
        bioArea.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                touchedInputs.add(bioArea);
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
        bioPanel.add(bioFeedback, BorderLayout.SOUTH);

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

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        addRow(grid, academicRow, 0, 16);
        addRow(grid, contactRow, 1, 16);
        addRow(grid, bioPanel, 2, 0);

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

    private static void addRow(JPanel p, JComponent c, int y, int bottomGap) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = y;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, bottomGap, 0);
        p.add(c, g);
    }

    private void updateCount() {
        int n = bioArea.getText().length();
        bioCount.setText(n + "/" + BIO_MAX);
        bioCount.setForeground(n > BIO_MAX ? Theme.ACCENT_DARK : Theme.MUTED);
        String message = n > BIO_MAX ? "Bio maksimal " + BIO_MAX + " karakter." : "";
        bioFeedback.setText(message.isEmpty() ? " " : message);
    }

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
                ? "Nomor HP harus 8-20 digit."
                : "";
        phoneFeedback.setText(message);
    }

    private void updateSemesterFeedback() {
        String text = ((JSpinner.DefaultEditor) semesterSpin.getEditor()).getTextField().getText().trim();
        String message = "";
        if (touchedInputs.contains(((JSpinner.DefaultEditor) semesterSpin.getEditor()).getTextField())) {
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

    private boolean isSemesterInputValid() {
        String text = ((JSpinner.DefaultEditor) semesterSpin.getEditor()).getTextField().getText().trim();
        try {
            int semester = Integer.parseInt(text);
            return semester >= 1 && semester <= 9;
        } catch (NumberFormatException ex) {
            return false;
        }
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
                    if (!rs.wasNull()) {
                        semesterSpin.setValue(Math.min(Math.max(sem, 1), 9));
                        if (sem > 9) {
                            semesterFeedback.setText("Semester tersimpan melebihi batas 9; ditampilkan sebagai 9.");
                        }
                    }
                    cityField.setText(nz(rs.getString(4)));
                    phoneField.setText(digitsOnly(nz(rs.getString(5))));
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
        String city = cityField.getText().trim();
        String phone = phoneField.getText().trim();
        String bio = bioArea.getText();

        touch(campusField, majorField, cityField, ((JSpinner.DefaultEditor) semesterSpin.getEditor()).getTextField(),
                phoneField, bioArea);
        updateCampusFeedback();
        updateMajorFeedback();
        updateCityFeedback();
        updatePhoneFeedback();
        updateSemesterFeedback();
        updateCount();
        boolean valid = !campus.isEmpty() && !major.isEmpty()
                && campus.length() <= CAMPUS_MAX && major.length() <= MAJOR_MAX && city.length() <= CITY_MAX
                && (phone.isEmpty() || PHONE.matcher(phone).matches())
                && isSemesterInputValid() && bio.length() <= BIO_MAX;
        if (!valid) {
            focusFirstInvalidField(campus, major, city, phone, bio);
            return;
        }

        try {
            semesterSpin.commitEdit();
        } catch (ParseException ex) {
            semesterFeedback.setText("Masukkan semester antara 1 dan 9.");
            ((JSpinner.DefaultEditor) semesterSpin.getEditor()).getTextField().requestFocusInWindow();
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
            ps.setString(5, blankToNull(city));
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

    private void restrictPhoneToDigits() {
        ((AbstractDocument) phoneField.getDocument()).setDocumentFilter(new DocumentFilter() {
            private boolean isDigits(String text) {
                return text == null || text.matches("[0-9]*");
            }

            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attributes)
                    throws BadLocationException {
                if (isDigits(text)) {
                    super.insertString(fb, offset, text, attributes);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attributes)
                    throws BadLocationException {
                if (isDigits(text)) {
                    super.replace(fb, offset, length, text, attributes);
                }
            }
        });
    }

    private static String digitsOnly(String value) {
        return value.replaceAll("[^0-9]", "");
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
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

    private void focusFirstInvalidField(String campus, String major, String city, String phone, String bio) {
        if (campus.isEmpty()) {
            campusField.requestFocusInWindow();
        } else if (major.isEmpty()) {
            majorField.requestFocusInWindow();
        } else if (campus.length() > CAMPUS_MAX) {
            campusField.requestFocusInWindow();
        } else if (major.length() > MAJOR_MAX) {
            majorField.requestFocusInWindow();
        } else if (city.length() > CITY_MAX) {
            cityField.requestFocusInWindow();
        } else if (!phone.isEmpty() && !PHONE.matcher(phone).matches()) {
            phoneField.requestFocusInWindow();
        } else if (!isSemesterInputValid()) {
            ((JSpinner.DefaultEditor) semesterSpin.getEditor()).getTextField().requestFocusInWindow();
        } else if (bio.length() > BIO_MAX) {
            bioArea.requestFocusInWindow();
        }
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}