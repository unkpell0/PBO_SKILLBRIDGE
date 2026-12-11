import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Form 8 (HR): kirim undangan wawancara, penawaran kerja, atau penolakan ke kandidat berprofil publik. */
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
    // Satu jenis keputusan maksimal sekali per kandidat per HR (dijaga juga oleh unique index DB).
    // "shortlist" tidak lagi bisa dikirim dari form ini, tapi tetap dikenali saat membaca data lama.
    private static final String[] TYPES = {"interview", "offer", "reject", "accepted", "declined"};
    private static final String[] TYPE_LABELS =
            {"Wawancara", "Penawaran kerja", "Tidak lolos", "Menerima tawaran", "Menolak tawaran"};
    // Hasil tawaran (accepted/declined) disembunyikan sampai penawaran kerja terkirim.
    private static final int OFFER_IDX = 1;
    private static final int ACCEPTED_IDX = 3;
    private static final int DECLINED_IDX = 4;
    private final JToggleButton[] decisionRadios = new JToggleButton[TYPES.length];
    private final ButtonGroup decisionGroup = new ButtonGroup();
    private JPanel decisionPanel;
    private final JLabel ruleHint = new JLabel(" ");
    private final JButton sendBtn = Theme.accent("Kirim Keputusan");
    private final CardLayout detailCards = new CardLayout();
    private final JPanel detailHost = new JPanel(detailCards);
    private final JSpinner dateSpin;
    private final JComboBox<String> modeBox = new JComboBox<>(new String[]{"Online", "Offline"});
    private final JTextField placeField = new JTextField();
    private final JTextField jobField = new JTextField();
    private final JTextArea noteArea = new JTextArea(3, 30);
    private JLabel rejectHint;
    private JLabel declinedHint;
    private JLabel acceptedHint;
    private final JLabel stageLabel = new JLabel();

    // ----- Riwayat -----
    private final Set<String> sentTypes = new HashSet<>();
    private final DefaultTableModel histModel = new DefaultTableModel(new Object[]{"Waktu", "Jenis", "Detail"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable histTable = new JTable(histModel);

    /** Membangun antarmuka RecruitmentForm (daftar kandidat publik di kiri, form keputusan & riwayat di kanan). */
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
        JLabel sub = Theme.subtitle("Kirim jadwal wawancara, penawaran kerja, atau penolakan ke kandidat. "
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
        for (int i = 0; i < TYPES.length; i++) {
            final String card = TYPES[i];
            JToggleButton b = Theme.choice(TYPE_LABELS[i]);
            if (i == 0) b.setSelected(true);
            b.addActionListener(e -> {
                detailCards.show(detailHost, card);
                refreshDecisionState();
            });
            decisionGroup.add(b);
            decisionRadios[i] = b;
        }

        JPanel radios = new JPanel(new GridLayout(2, 3, 8, 6));
        radios.setOpaque(false);
        for (JToggleButton b : decisionRadios) radios.add(b);
        decisionPanel = radios;
        ruleHint.setForeground(Theme.MUTED);
        ruleHint.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        JPanel decisionBox = new JPanel(new BorderLayout(0, 2));
        decisionBox.setOpaque(false);
        decisionBox.add(radios, BorderLayout.CENTER);
        decisionBox.add(ruleHint, BorderLayout.SOUTH);

        JPanel dateRow = new JPanel(new GridLayout(1, 2, 12, 0));
        dateRow.setOpaque(false);
        dateRow.add(Theme.field("Tanggal & jam", dateSpin));
        dateRow.add(Theme.field("Mode", modeBox));
        JPanel interviewCard = Theme.stack(dateRow, Theme.field("Link (online) / lokasi (offline)", placeField));

        JPanel offerCard = Theme.stack(Theme.field("Posisi yang ditawarkan", jobField));

        rejectHint = Theme.subtitle("Kandidat tidak dilanjutkan. Tulis alasan di catatan agar jelas.");
        JPanel rejectCard = new JPanel(new BorderLayout());
        rejectCard.setOpaque(false);
        rejectCard.add(rejectHint, BorderLayout.NORTH);

        declinedHint = Theme.subtitle("Kandidat menolak penawaran kerja. Tulis alasan di catatan jika ada.");
        JPanel declinedCard = new JPanel(new BorderLayout());
        declinedCard.setOpaque(false);
        declinedCard.add(declinedHint, BorderLayout.NORTH);

        acceptedHint = Theme.subtitle("Kandidat menerima penawaran kerja. Proses selesai.");
        JPanel acceptedCard = new JPanel(new BorderLayout());
        acceptedCard.setOpaque(false);
        acceptedCard.add(acceptedHint, BorderLayout.NORTH);

        detailHost.setOpaque(false);
        detailHost.add(interviewCard, "interview");
        detailHost.add(offerCard, "offer");
        detailHost.add(rejectCard, "reject");
        detailHost.add(acceptedCard, "accepted");
        detailHost.add(declinedCard, "declined");

        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        noteArea.setBackground(Theme.SURFACE);
        noteArea.setForeground(Theme.INK);
        noteArea.setCaretColor(Theme.INK);
        noteArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        sendBtn.addActionListener(e -> send());

        JScrollPane histScroll = Theme.scroll(histTable, Theme.SURFACE);
        JButton resetBtn = Theme.ghost("Reset riwayat");
        resetBtn.setToolTipText("Hapus semua keputusanmu untuk kandidat ini. Setelah itu kandidat bisa diproses dari awal.");
        resetBtn.addActionListener(e -> resetHistory());
        JPanel histHead = new JPanel(new BorderLayout(8, 0));
        histHead.setOpaque(false);
        histHead.add(Theme.tag("Riwayat keputusanmu untuk kandidat ini"), BorderLayout.CENTER);
        histHead.add(resetBtn, BorderLayout.EAST);
        stageLabel.setForeground(Theme.PRIMARY);
        stageLabel.setFont(Theme.BOLD);
        stageLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        JPanel histTop = new JPanel(new BorderLayout(0, 2));
        histTop.setOpaque(false);
        histTop.add(histHead, BorderLayout.NORTH);
        histTop.add(stageLabel, BorderLayout.SOUTH);
        JPanel history = new JPanel(new BorderLayout(0, 6));
        history.setOpaque(false);
        history.add(histTop, BorderLayout.NORTH);
        history.add(histScroll, BorderLayout.CENTER);

        JPanel right = Theme.card();
        right.add(Theme.stack(
                Theme.field("Jenis keputusan", decisionBox),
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
    /** Menyaring baris tabel kandidat secara real-time berdasarkan teks pencarian (nama, kampus, prodi). */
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

    /** Mengembalikan ID kandidat yang sedang dipilih di tabel (mengonversi indeks tampilan ke model karena ada sorter). */
    private Integer selectedCandidate() {
        int r = candTable.getSelectedRow();
        if (r < 0) return null;
        return (Integer) candModel.getValueAt(candTable.convertRowIndexToModel(r), 0);
    }

    /** Memuat daftar skill terkonfirmasi dan bio kandidat terpilih ke panel detail. */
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
    /** Memuat riwayat keputusan HR ini untuk kandidat terpilih dalam 2 tahap agar keterangan tahap penolakan akurat. */
    private void loadHistory() {
        histModel.setRowCount(0);
        sentTypes.clear();
        Integer id = selectedCandidate();
        if (id != null) {
            // Tahap 1: kumpulkan semua jenis dulu, karena keterangan "tidak lolos" butuh
            // tahu tahap sebelumnya padahal baris dibaca dari yang terbaru.
            List<Object[]> rows = new ArrayList<>();
            String sql = "SELECT created_at, type, job_title, interview_at, mode, location "
                    + "FROM recruitment_actions WHERE hr_id = ? AND candidate_id = ? ORDER BY created_at DESC, id DESC";
            try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, Db.userId);
                ps.setInt(2, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String type = rs.getString(2);
                        sentTypes.add(type);
                        rows.add(new Object[]{rs.getTimestamp(1), type,
                                rs.getString(3), rs.getTimestamp(4), rs.getString(5), rs.getString(6)});
                    }
                }
            } catch (Exception ex) {
                error(ex);
            }
            // Tahap 2: susun baris tabel dengan tahap penolakan yang sudah lengkap.
            for (Object[] r : rows) {
                String type = (String) r[1];
                String detail = "-";
                if ("interview".equals(type)) {
                    detail = FMT.format(((Timestamp) r[3]).toLocalDateTime()) + " \u00B7 "
                            + ("online".equals(r[4]) ? "Online" : "Offline") + " \u00B7 " + r[5];
                } else if ("offer".equals(type)) {
                    detail = (String) r[2];
                } else if ("reject".equals(type)) {
                    detail = "Ditolak " + rejectStage();
                } else if ("declined".equals(type)) {
                    detail = "Ditolak kandidat setelah penawaran kerja";
                } else if ("accepted".equals(type)) {
                    detail = "Diterima kandidat setelah penawaran kerja";
                }
                histModel.addRow(new Object[]{FMT.format(((Timestamp) r[0]).toLocalDateTime()), typeLabel(type), detail});
            }
        }
        refreshDecisionState();
    }

    // Keterangan "tidak lolos" mengikuti tahap terakhir yang sudah dilalui kandidat ini:
    // sesudah wawancara -> "saat wawancara", sesudah shortlist -> "saat shortlist" (data lama),
    // belum pernah ada keputusan -> "saat seleksi awal".
    private String rejectStage() {
        if (sentTypes.contains("interview")) return "saat wawancara";
        if (sentTypes.contains("shortlist")) return "saat shortlist";
        return "saat seleksi awal";
    }

    // Baris status tahap kandidat terpilih, ditampilkan di atas riwayat.
    private String stageText() {
        if (selectedCandidate() == null) return "Tahap sekarang: pilih kandidat dulu.";
        if (sentTypes.isEmpty()) return "Tahap sekarang: belum ada keputusan — mulai dari Wawancara.";
        if (sentTypes.contains("accepted")) return "Selesai: kandidat menerima tawaran.";
        if (sentTypes.contains("declined")) return "Selesai: kandidat menolak tawaran.";
        if (sentTypes.contains("reject")) {
            return "Selesai: tidak lolos " + rejectStage() + ". Tidak ada keputusan lanjutan.";
        }
        if (sentTypes.contains("offer")) {
            return "Tahap sekarang: penawaran kerja terkirim — berikutnya Menerima atau Menolak tawaran.";
        }
        if (sentTypes.contains("interview")) {
            return "Tahap sekarang: wawancara terkirim — berikutnya Penawaran kerja atau Tidak lolos.";
        }
        return "Tahap sekarang: shortlist terkirim (data lama) — berikutnya Wawancara, Penawaran kerja, "
                + "atau Tidak lolos.";
    }

    // Jenis keputusan yang sudah pernah dikirim ke kandidat terpilih: tombolnya dimatikan.
    private void refreshDecisionState() {
        boolean hasCandidate = selectedCandidate() != null;
        rejectHint.setText("Kandidat tidak dilanjutkan; keterangannya akan tercatat “Ditolak "
                + rejectStage() + "”. Tulis alasan di catatan agar jelas.");
        declinedHint.setText(sentTypes.contains("offer")
                ? "Kandidat menolak penawaran kerja. Tulis alasan di catatan jika ada."
                : "Hanya bisa dipakai setelah Penawaran kerja terkirim.");
        acceptedHint.setText(sentTypes.contains("offer")
                ? "Kandidat menerima penawaran kerja. Proses selesai."
                : "Hanya bisa dipakai setelah Penawaran kerja terkirim.");
        stageLabel.setText(stageText());
        // Menerima/Menolak tawaran baru muncul setelah penawaran kerja terkirim.
        boolean offerSent = sentTypes.contains("offer");
        if (!offerSent && (decisionRadios[ACCEPTED_IDX].isSelected()
                || decisionRadios[DECLINED_IDX].isSelected())) {
            decisionRadios[OFFER_IDX].setSelected(true);
            detailCards.show(detailHost, "offer");
        }
        decisionRadios[ACCEPTED_IDX].setVisible(offerSent);
        decisionRadios[DECLINED_IDX].setVisible(offerSent);
        decisionPanel.setLayout(new GridLayout(0, offerSent ? 2 : 3, 8, 6));
        decisionPanel.revalidate();
        decisionPanel.repaint();

        int firstEnabled = -1;
        for (int i = 0; i < TYPES.length; i++) {
            String blocker = blockedBy(i);
            JToggleButton b = decisionRadios[i];
            b.setEnabled(blocker == null);
            String suffix = "";
            if (blocker != null) {
                suffix = blocker.equals(TYPES[i]) ? " · sudah dikirim"
                        : isFinal(blocker) ? " · proses selesai"
                        : " · perlu " + labelOf(blocker) + " dulu";
            }
            b.setText(TYPE_LABELS[i] + suffix);
            if (blocker == null && firstEnabled < 0) firstEnabled = i;
        }
        sendBtn.setEnabled(hasCandidate && firstEnabled >= 0);
        sendBtn.setToolTipText(firstEnabled < 0
                ? "Tidak ada jenis keputusan yang bisa dikirim ke kandidat ini."
                : null);
        if (firstEnabled < 0) return;
        // Jangan biarkan pilihan tertinggal di tombol yang mati.
        if (!decisionRadios[firstEnabled].isSelected() && !anyEnabledSelected()) {
            decisionRadios[firstEnabled].setSelected(true);
        }
        for (int i = 0; i < TYPES.length; i++) {
            if (decisionRadios[i].isSelected()) {
                detailCards.show(detailHost, TYPES[i]);
                return;
            }
        }
    }

    /** Memeriksa apakah ada tombol keputusan yang aktif dan sedang terpilih. */
    private boolean anyEnabledSelected() {
        for (int i = 0; i < TYPES.length; i++) {
            if (decisionRadios[i].isSelected() && decisionRadios[i].isEnabled()) return true;
        }
        return false;
    }

    // Jenis yang membuat pilihan ke-i tidak boleh dikirim, atau null kalau boleh.
    // - Jenis itu sendiri sudah terkirim -> jenis itu sendiri.
    // - reject (HR menolak), accepted & declined (hasil tawaran) sama-sama titik akhir.
    // - offer butuh interview; reject tak boleh sesudah offer; accepted/declined butuh offer
    //   dan saling menutup (satu hasil tawaran saja).
    private String blockedBy(int i) {
        String t = TYPES[i];
        if (sentTypes.contains(t)) return t;
        if (sentTypes.contains("reject")) return "reject";
        if (sentTypes.contains("accepted")) return "accepted";
        if (sentTypes.contains("declined")) return "declined";
        if ("offer".equals(t) && !sentTypes.contains("interview")) return "interview";
        if ("reject".equals(t) && sentTypes.contains("offer")) return "offer";
        if (("accepted".equals(t) || "declined".equals(t)) && !sentTypes.contains("offer")) return "offer";
        return null;
    }

    /** Mengembalikan true jika jenis keputusan menandai berakhirnya proses rekrutmen. */
    private static boolean isFinal(String type) {
        return "reject".equals(type) || "accepted".equals(type) || "declined".equals(type);
    }

    /** Mengubah kode jenis keputusan (mis. "interview") menjadi label tampilan Indonesia. */
    private static String labelOf(String type) {
        for (int i = 0; i < TYPES.length; i++) {
            if (TYPES[i].equals(type)) return TYPE_LABELS[i];
        }
        return type;
    }

    // Radio yang terpilih saat ini; tombol mati tidak mungkin terpilih (dijaga refreshDecisionState).
    private int selectedDecisionIndex() {
        for (int i = 0; i < TYPES.length; i++) {
            if (decisionRadios[i].isSelected()) return i;
        }
        return 0;
    }

    /** Mengonversi kode tipe keputusan dari database ke label riwayat yang mudah dibaca. */
    private static String typeLabel(String type) {
        return switch (type) {
            case "shortlist" -> "Shortlist";
            case "interview" -> "Undangan wawancara";
            case "reject" -> "Tidak lolos";
            case "declined" -> "Menolak tawaran";
            case "accepted" -> "Menerima tawaran";
            default -> "Penawaran kerja";
        };
    }

    // ---------- Kirim ----------
    /**
     * Memvalidasi input form keputusan dan menyimpannya ke database secara atomik
     * (memastikan aturan alur rekrutmen dan status profil publik kandidat tetap terpenuhi).
     */
    private void send() {
        // Validasi 1: kandidat harus sudah dipilih di tabel
        Integer candidate = selectedCandidate();
        if (candidate == null) {
            warn("Pilih kandidat dulu.");
            return;
        }
        // Validasi 2: panjang catatan opsional maksimal NOTE_MAX (500 karakter)
        String note = noteArea.getText().trim();
        if (note.length() > NOTE_MAX) {
            warn("Catatan maksimal " + NOTE_MAX + " karakter (sekarang " + note.length() + ").");
            return;
        }

        // Validasi 3: pastikan jenis keputusan yang dipilih masih sah sesuai riwayat tahapan kandidat
        int idx = selectedDecisionIndex();
        String type = TYPES[idx];
        String blocked = blockedBy(idx);
        if (blocked != null) {
            warn(blocked.equals(type)
                    ? typeLabel(type) + " sudah pernah dikirim ke kandidat ini."
                    : labelOf(blocked) + " sudah pernah dikirim ke kandidat ini, jadi "
                      + labelOf(type) + " tidak bisa dikirim lagi.");
            loadHistory();
            return;
        }
        String jobTitle = null, mode = null, place = null;
        Timestamp when = null;

        // Validasi 4: validasi field khusus sesuai jenis keputusan ("interview" atau "offer")
        if ("interview".equals(type)) {
            Date d = (Date) dateSpin.getValue();
            // Jadwal wawancara tidak boleh di masa lalu atau tepat saat ini
            if (!d.after(new Date())) {
                warn("Jadwal wawancara harus di masa depan.");
                return;
            }
            when = new Timestamp(d.getTime());
            boolean online = modeBox.getSelectedIndex() == 0;
            mode = online ? "online" : "offline";
            place = placeField.getText().trim();
            // Link atau lokasi wawancara wajib diisi dan maksimal 300 karakter
            if (place.isEmpty() || place.length() > 300) {
                warn(online ? "Isi link wawancara online." : "Isi lokasi wawancara.");
                return;
            }
            // Jika mode online, pastikan link diawali http:// atau https://
            if (online && !URL.matcher(place).matches()) {
                warn("Link wawancara online harus diawali http:// atau https://.");
                return;
            }
        } else if ("offer".equals(type)) {
            jobTitle = jobField.getText().trim();
            // Posisi pekerjaan wajib diisi dan maksimal 150 karakter
            if (jobTitle.isEmpty() || jobTitle.length() > 150) {
                warn("Posisi yang ditawarkan wajib diisi (maksimal 150 karakter).");
                return;
            }
        }

        // Cek di satu perintah: profil publik + jenis belum pernah dikirim + proses belum selesai
        // (reject/accepted/declined) + urutan (offer butuh interview; reject tak sesudah offer;
        // accepted/declined butuh offer dan saling menutup). 0 baris = ditolak.
        String own = " AND NOT EXISTS (SELECT 1 FROM recruitment_actions ra "
                + "WHERE ra.hr_id = ?::int AND ra.candidate_id = u.id AND ra.type = ?::varchar)";
        String finished = " AND NOT EXISTS (SELECT 1 FROM recruitment_actions ra "
                + "WHERE ra.hr_id = ?::int AND ra.candidate_id = u.id "
                + "AND ra.type IN ('reject', 'accepted', 'declined'))";
        String extra = "";
        if ("offer".equals(type)) {
            extra = " AND EXISTS (SELECT 1 FROM recruitment_actions ra "
                    + "WHERE ra.hr_id = ?::int AND ra.candidate_id = u.id AND ra.type = 'interview')";
        } else if ("reject".equals(type)) {
            extra = " AND NOT EXISTS (SELECT 1 FROM recruitment_actions ra "
                    + "WHERE ra.hr_id = ?::int AND ra.candidate_id = u.id AND ra.type = 'offer')";
        } else if ("accepted".equals(type) || "declined".equals(type)) {
            // Satu hasil tawaran saja: butuh offer, dan yang lain belum ada.
            extra = " AND EXISTS (SELECT 1 FROM recruitment_actions ra "
                    + "WHERE ra.hr_id = ?::int AND ra.candidate_id = u.id AND ra.type = 'offer')"
                    + " AND NOT EXISTS (SELECT 1 FROM recruitment_actions ra "
                    + "WHERE ra.hr_id = ?::int AND ra.candidate_id = u.id "
                    + "AND ra.type IN ('accepted', 'declined'))";
        }
        String sql = "INSERT INTO recruitment_actions "
                + "(hr_id, candidate_id, type, job_title, interview_at, mode, location, note) "
                + "SELECT ?::int, u.id, ?::varchar, ?::varchar, ?::timestamp, ?::varchar, ?::varchar, ?::varchar "
                + "FROM users u JOIN student_profiles p ON p.user_id = u.id "
                + "WHERE u.id = ?::int AND u.role = 'student' AND p.is_public"
                + own + finished + extra;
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
            ps.setInt(9, Db.userId);
            ps.setString(10, type);
            ps.setInt(11, Db.userId);
            if (!extra.isEmpty()) {
                ps.setInt(12, Db.userId);
                // accepted/declined punya dua syarat NOT EXISTS hasil tawaran -> param ke-13.
                if ("accepted".equals(type) || "declined".equals(type)) ps.setInt(13, Db.userId);
            }
            inserted = ps.executeUpdate();
        } catch (Exception ex) {
            error(ex);
            return;
        }

        if (inserted == 0) {
            warn("Keputusan tidak terkirim: profil kandidat sudah tidak publik, jenis ini sudah "
                    + "pernah dikirim, proses sudah selesai, atau urutannya tidak sesuai "
                    + "(offer butuh wawancara; menolak tawaran butuh offer).");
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

    /**
     * Menghapus semua keputusan HR ini untuk kandidat terpilih setelah konfirmasi pengguna.
     * Digunakan bila proses rekrutmen ingin diulang dari awal.
     */
    private void resetHistory() {
        // Validasi: kandidat harus dipilih dan riwayatnya tidak boleh sudah kosong
        Integer candidate = selectedCandidate();
        if (candidate == null) {
            warn("Pilih kandidat dulu.");
            return;
        }
        int rows = histModel.getRowCount();
        if (rows == 0) {
            warn("Riwayat kandidat ini sudah kosong.");
            return;
        }
        String name = (String) candModel.getValueAt(candTable.convertRowIndexToModel(candTable.getSelectedRow()), 1);
        int answer = JOptionPane.showConfirmDialog(this,
                "Hapus " + rows + " keputusan untuk " + name + "?\n"
                        + "Semua tahap yang sudah tercatat akan hilang dan kandidat bisa diproses dari awal. "
                        + "Tindakan ini tidak bisa dibatalkan.",
                "Reset riwayat", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;

        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM recruitment_actions WHERE hr_id = ? AND candidate_id = ?")) {
            ps.setInt(1, Db.userId);
            ps.setInt(2, candidate);
            ps.executeUpdate();
        } catch (Exception ex) {
            error(ex);
            return;
        }
        noteArea.setText("");
        loadHistory();
    }

    /** Menampilkan dialog peringatan validasi. */
    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Perhatian", JOptionPane.WARNING_MESSAGE);
    }

    /** Menampilkan dialog error teknis. */
    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
