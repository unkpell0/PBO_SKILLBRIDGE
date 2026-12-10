import java.awt.*;
import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Form 8 (HR): kirim Shortlist, undangan wawancara, atau penawaran kerja ke kandidat berprofil publik. */
public class RecruitmentForm extends JFrame {
    private static final int NOTE_MAX = 500;
    private static final Pattern URL = Pattern.compile("^https?://\\S+$");
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"));

    // ----- Kandidat -----
    // kolom: id (disembunyikan), Nama, Kampus, Program studi, Skill (jumlah terkonfirmasi)
    private final DefaultTableModel candModel = new DefaultTableModel(
            new Object[]{"id", "Nama", "Kampus", "Program studi", "Skill"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable candTable = new JTable(candModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(candModel);
    private final JTextField filterField = new JTextField();
    private final JTextArea detailArea = new JTextArea(4, 30);

    // ----- Keputusan -----
    private final JRadioButton shortlistRadio = new JRadioButton("Shortlist", true);
    private final JRadioButton interviewRadio = new JRadioButton("Wawancara");
    private final JRadioButton offerRadio = new JRadioButton("Penawaran kerja");
    private final CardLayout detailCards = new CardLayout();
    private final JPanel detailHost = new JPanel(detailCards);
    private final JSpinner dateSpin;
    private final JComboBox<String> modeBox = new JComboBox<>(new String[]{"Online", "Offline"});
    private final JTextField placeField = new JTextField();
    private final JTextField jobField = new JTextField();
    private final JTextArea noteArea = new JTextArea(3, 30);

    // ----- Riwayat -----
    private final DefaultTableModel histModel = new DefaultTableModel(new Object[]{"Waktu", "Jenis", "Detail"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable histTable = new JTable(histModel);

    public RecruitmentForm() {
        super("SkillBridge - Keputusan & Undangan Rekrutmen");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1040, 780);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        // Jadwal awal: besok pukul 10.00
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 10);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        dateSpin = new JSpinner(new SpinnerDateModel(cal.getTime(), null, null, Calendar.MINUTE));
        dateSpin.setEditor(new JSpinner.DateEditor(dateSpin, "dd MMM yyyy HH:mm"));
        dateSpin.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        Theme.table(candTable);
        candTable.removeColumn(candTable.getColumn("id"));
        candTable.getColumn("Skill").setMaxWidth(60);
        candTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        candTable.setRowSorter(sorter);
        Theme.table(histTable);
        histTable.getColumn("Waktu").setPreferredWidth(115);
        histTable.getColumn("Jenis").setPreferredWidth(135);
        histTable.getColumn("Detail").setPreferredWidth(240);
        Theme.input(filterField);
        Theme.input(placeField);
        Theme.input(jobField);
        Theme.combo(modeBox);

        // ----- Judul -----
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel tag = Theme.tag("HR Recruiter");
        JLabel title = Theme.title("Keputusan & Undangan Rekrutmen");
        JLabel sub = Theme.subtitle("Kirim status shortlist, jadwal wawancara, atau penawaran kerja ke kandidat. "
                + "Kamu hanya melihat profil yang dijadikan publik oleh pemiliknya.");
        for (JComponent c : new JComponent[]{tag, title, sub}) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        // ----- Kartu kiri: kandidat -----
        filterField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        candTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadDetail();
                loadHistory();
            }
        });

        detailArea.setEditable(false);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setBackground(Theme.BLUE_TINT);
        detailArea.setForeground(Theme.INK);
        detailArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane detailScroll = Theme.scroll(detailArea, Theme.BLUE_TINT);
        detailScroll.setPreferredSize(new Dimension(0, 110));

        JPanel search = new JPanel(new BorderLayout(0, 6));
        search.setOpaque(false);
        search.add(Theme.tag("Kandidat dengan profil publik"), BorderLayout.NORTH);
        search.add(filterField, BorderLayout.CENTER);

        JPanel left = Theme.card();
        left.add(search, BorderLayout.NORTH);
        left.add(Theme.scroll(candTable, Theme.SURFACE), BorderLayout.CENTER);
        left.add(detailScroll, BorderLayout.SOUTH);

        // ----- Kartu kanan: form keputusan + riwayat -----
        for (JRadioButton r : new JRadioButton[]{shortlistRadio, interviewRadio, offerRadio}) {
            r.setOpaque(false);
            r.setForeground(Theme.INK);
            r.setFont(Theme.BASE);
            r.setFocusPainted(false);
        }
        ButtonGroup group = new ButtonGroup();
        group.add(shortlistRadio);
        group.add(interviewRadio);
        group.add(offerRadio);
        shortlistRadio.addActionListener(e -> detailCards.show(detailHost, "shortlist"));
        interviewRadio.addActionListener(e -> detailCards.show(detailHost, "interview"));
        offerRadio.addActionListener(e -> detailCards.show(detailHost, "offer"));

        JPanel radios = new JPanel(new GridLayout(1, 3, 8, 0));
        radios.setOpaque(false);
        radios.add(shortlistRadio);
        radios.add(interviewRadio);
        radios.add(offerRadio);

        JPanel shortlistCard = new JPanel(new BorderLayout());
        shortlistCard.setOpaque(false);
        shortlistCard.add(Theme.subtitle("Kandidat ditandai shortlist. Tambahkan catatan jika perlu."), BorderLayout.NORTH);

        JPanel dateRow = new JPanel(new GridLayout(1, 2, 12, 0));
        dateRow.setOpaque(false);
        dateRow.add(Theme.field("Tanggal & jam", dateSpin));
        dateRow.add(Theme.field("Mode", modeBox));
        JPanel interviewCard = Theme.stack(dateRow, Theme.field("Link (online) / lokasi (offline)", placeField));

        JPanel offerCard = Theme.stack(Theme.field("Posisi yang ditawarkan", jobField));

        detailHost.setOpaque(false);
        detailHost.add(shortlistCard, "shortlist");
        detailHost.add(interviewCard, "interview");
        detailHost.add(offerCard, "offer");

        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        noteArea.setBackground(Theme.SURFACE);
        noteArea.setForeground(Theme.INK);
        noteArea.setCaretColor(Theme.INK);
        noteArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JButton sendBtn = Theme.accent("Kirim Keputusan");
        sendBtn.addActionListener(e -> send());

        JScrollPane histScroll = Theme.scroll(histTable, Theme.SURFACE);
        JPanel history = new JPanel(new BorderLayout(0, 6));
        history.setOpaque(false);
        history.add(Theme.tag("Riwayat keputusanmu untuk kandidat ini"), BorderLayout.NORTH);
        history.add(histScroll, BorderLayout.CENTER);

        JPanel right = Theme.card();
        right.add(Theme.stack(
                Theme.field("Jenis keputusan", radios),
                detailHost,
                Theme.field("Catatan (opsional)", Theme.scroll(noteArea, Theme.SURFACE)),
                sendBtn), BorderLayout.NORTH);
        right.add(history, BorderLayout.CENTER);

        JPanel center = new JPanel(new GridLayout(1, 2, 16, 0));
        center.setOpaque(false);
        center.add(left);
        center.add(right);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        body.add(header, BorderLayout.NORTH);
        body.add(center, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(Theme.topBar(this, 8), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        loadCandidates();
    }

    // ---------- Kandidat ----------
    private void applyFilter() {
        String t = filterField.getText().trim();
        sorter.setRowFilter(t.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(t), 1, 2, 3));
    }

    // Hanya mahasiswa dengan profil publik. HR tidak pernah melihat kontak maupun email.
    private void loadCandidates() {
        candModel.setRowCount(0);
        String sql = "SELECT u.id, u.name, COALESCE(p.campus, ''), COALESCE(p.major, ''), "
                + "(SELECT COUNT(*) FROM user_skills us WHERE us.user_id = u.id AND us.status = 'confirmed') "
                + "FROM users u JOIN student_profiles p ON p.user_id = u.id "
                + "WHERE u.role = 'student' AND p.is_public ORDER BY u.name";
        try (Connection c = Db.get(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                candModel.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5)});
            }
        } catch (Exception ex) {
            error(ex);
        }
        loadDetail();
        loadHistory();
    }

    private Integer selectedCandidate() {
        int r = candTable.getSelectedRow();
        if (r < 0) return null;
        return (Integer) candModel.getValueAt(candTable.convertRowIndexToModel(r), 0);
    }

    private void loadDetail() {
        Integer id = selectedCandidate();
        if (id == null) {
            detailArea.setText("Pilih kandidat untuk melihat skill terkonfirmasi dan bio.");
            return;
        }
        StringBuilder skills = new StringBuilder();
        String bio = null;
        // Sub-query is_public: data tidak keluar jika profil baru saja dijadikan privat
        String skillSql = "SELECT s.name FROM user_skills us JOIN skills s ON s.id = us.skill_id "
                + "WHERE us.user_id = ? AND us.status = 'confirmed' "
                + "AND EXISTS (SELECT 1 FROM student_profiles p WHERE p.user_id = us.user_id AND p.is_public) "
                + "ORDER BY s.name";
        String bioSql = "SELECT bio FROM student_profiles WHERE user_id = ? AND is_public";
        try (Connection c = Db.get();
             PreparedStatement a = c.prepareStatement(skillSql);
             PreparedStatement b = c.prepareStatement(bioSql)) {
            a.setInt(1, id);
            try (ResultSet rs = a.executeQuery()) {
                while (rs.next()) skills.append(skills.length() == 0 ? "" : ", ").append(rs.getString(1));
            }
            b.setInt(1, id);
            try (ResultSet rs = b.executeQuery()) {
                if (rs.next()) bio = rs.getString(1);
            }
        } catch (Exception ex) {
            error(ex);
            return;
        }
        detailArea.setText("Skill terkonfirmasi: " + (skills.length() == 0 ? "belum ada" : skills)
                + "\n\nBio: " + (bio == null || bio.isBlank() ? "-" : bio));
        detailArea.setCaretPosition(0);
    }

    // ---------- Riwayat ----------
    private void loadHistory() {
        histModel.setRowCount(0);
        Integer id = selectedCandidate();
        if (id == null) return;
        String sql = "SELECT created_at, type, job_title, interview_at, mode, location "
                + "FROM recruitment_actions WHERE hr_id = ? AND candidate_id = ? ORDER BY created_at DESC, id DESC";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString(2);
                    String detail = "-";
                    if ("interview".equals(type)) {
                        detail = FMT.format(rs.getTimestamp(4).toLocalDateTime()) + " \u00B7 "
                                + ("online".equals(rs.getString(5)) ? "Online" : "Offline") + " \u00B7 " + rs.getString(6);
                    } else if ("offer".equals(type)) {
                        detail = rs.getString(3);
                    }
                    histModel.addRow(new Object[]{FMT.format(rs.getTimestamp(1).toLocalDateTime()), typeLabel(type), detail});
                }
            }
        } catch (Exception ex) {
            error(ex);
        }
    }

    private static String typeLabel(String type) {
        return switch (type) {
            case "shortlist" -> "Shortlist";
            case "interview" -> "Undangan wawancara";
            default -> "Penawaran kerja";
        };
    }

    // ---------- Kirim ----------
    private void send() {
        Integer candidate = selectedCandidate();
        if (candidate == null) {
            warn("Pilih kandidat dulu.");
            return;
        }
        String note = noteArea.getText().trim();
        if (note.length() > NOTE_MAX) {
            warn("Catatan maksimal " + NOTE_MAX + " karakter (sekarang " + note.length() + ").");
            return;
        }

        String type;
        String jobTitle = null, mode = null, place = null;
        Timestamp when = null;

        if (interviewRadio.isSelected()) {
            type = "interview";
            Date d = (Date) dateSpin.getValue();
            if (!d.after(new Date())) {
                warn("Jadwal wawancara harus di masa depan.");
                return;
            }
            when = new Timestamp(d.getTime());
            boolean online = modeBox.getSelectedIndex() == 0;
            mode = online ? "online" : "offline";
            place = placeField.getText().trim();
            if (place.isEmpty() || place.length() > 300) {
                warn(online ? "Isi link wawancara online." : "Isi lokasi wawancara.");
                return;
            }
            if (online && !URL.matcher(place).matches()) {
                warn("Link wawancara online harus diawali http:// atau https://.");
                return;
            }
        } else if (offerRadio.isSelected()) {
            type = "offer";
            jobTitle = jobField.getText().trim();
            if (jobTitle.isEmpty() || jobTitle.length() > 150) {
                warn("Posisi yang ditawarkan wajib diisi (maksimal 150 karakter).");
                return;
            }
        } else {
            type = "shortlist";
        }

        // Cek "profil masih publik" dan simpan dalam SATU perintah, supaya tidak ada celah waktu
        // antara memeriksa dan menyimpan. 0 baris = profil sudah tidak publik.
        String sql = "INSERT INTO recruitment_actions "
                + "(hr_id, candidate_id, type, job_title, interview_at, mode, location, note) "
                + "SELECT ?::int, u.id, ?::varchar, ?::varchar, ?::timestamp, ?::varchar, ?::varchar, ?::varchar "
                + "FROM users u JOIN student_profiles p ON p.user_id = u.id "
                + "WHERE u.id = ?::int AND u.role = 'student' AND p.is_public";
        int inserted;
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            ps.setString(2, type);
            ps.setString(3, jobTitle);
            ps.setTimestamp(4, when);
            ps.setString(5, mode);
            ps.setString(6, place);
            ps.setString(7, note.isEmpty() ? null : note);
            ps.setInt(8, candidate);
            inserted = ps.executeUpdate();
        } catch (Exception ex) {
            error(ex);
            return;
        }

        if (inserted == 0) {
            warn("Profil kandidat sudah tidak publik, keputusan tidak dikirim.");
            loadCandidates();
            return;
        }
        String name = (String) candModel.getValueAt(candTable.convertRowIndexToModel(candTable.getSelectedRow()), 1);
        JOptionPane.showMessageDialog(this, typeLabel(type) + " terkirim untuk " + name + ".");
        noteArea.setText("");
        placeField.setText("");
        jobField.setText("");
        loadHistory();
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Perhatian", JOptionPane.WARNING_MESSAGE);
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}