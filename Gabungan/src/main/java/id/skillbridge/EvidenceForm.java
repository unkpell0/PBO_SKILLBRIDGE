package id.skillbridge;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class EvidenceForm extends JFrame {
    private static final int MAX_SKILLS = 6;
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Pattern URL = Pattern.compile("^https?://\\S+$");

    private final JComboBox<String> typeBox = new JComboBox<>(new String[]{"Sertifikat", "Project", "Portfolio"});
    private final JTextField titleField = new JTextField();

    private final JRadioButton linkRadio = new JRadioButton("Link proyek / portofolio", true);
    private final JRadioButton fileRadio = new JRadioButton("File sertifikat (PDF / gambar)");
    private final CardLayout srcCards = new CardLayout();
    private final JPanel srcHost = new JPanel(srcCards);
    private final JTextField linkField = new JTextField();
    private final JLabel fileLabel = Theme.subtitle("Belum ada file dipilih");
    private File pickedFile;

    // kolom: id (disembunyikan), Pilih (checkbox), Keahlian
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"id", "Pilih", "Keahlian"}, 0) {
        @Override
        public Class<?> getColumnClass(int c) {
            return c == 1 ? Boolean.class : Object.class;
        }

        @Override
        public boolean isCellEditable(int r, int c) {
            return c == 1;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel countLabel = Theme.subtitle(" ");
    private boolean updating;

    public EvidenceForm() {
        super("SkillBridge - Tambah Bukti");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 680);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        Theme.input(titleField);
        Theme.input(linkField);
        Theme.combo(typeBox);
        Theme.table(table);
        table.removeColumn(table.getColumnModel().getColumn(0));
        table.getColumnModel().getColumn(0).setMaxWidth(80);

        // ----- Judul + banner -----
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel tag = Theme.tag("Mahasiswa");
        JLabel title = Theme.title("Tambah Bukti");
        JLabel sub = Theme.subtitle("Unggah sertifikat atau tautkan proyek sebagai bukti atas keahlianmu.");
        JPanel banner = Theme.banner("Satu bukti bisa memvalidasi 1\u20136 keahlian. Hanya keahlian yang sudah ada di daftarmu yang bisa dipilih.");
        for (JComponent c : new JComponent[]{tag, title, sub, banner}) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);
        header.add(Box.createVerticalStrut(12));
        header.add(banner);

        // ----- Kartu kiri: detail bukti -----
        for (JRadioButton r : new JRadioButton[]{linkRadio, fileRadio}) {
            r.setOpaque(false);
            r.setForeground(Theme.INK);
            r.setFont(Theme.BASE);
            r.setFocusPainted(false);
        }
        ButtonGroup group = new ButtonGroup();
        group.add(linkRadio);
        group.add(fileRadio);
        linkRadio.addActionListener(e -> srcCards.show(srcHost, "link"));
        fileRadio.addActionListener(e -> srcCards.show(srcHost, "file"));

        JPanel linkCard = new JPanel(new BorderLayout());
        linkCard.setOpaque(false);
        linkCard.add(linkField, BorderLayout.CENTER);

        JButton pickBtn = Theme.ghost("Pilih file...");
        pickBtn.addActionListener(e -> chooseFile());
        JPanel fileCard = new JPanel(new BorderLayout(10, 0));   // nama file panjang dipotong "...", tidak hilang
        fileCard.setOpaque(false);
        fileCard.add(pickBtn, BorderLayout.WEST);
        fileCard.add(fileLabel, BorderLayout.CENTER);

        srcHost.setOpaque(false);
        srcHost.add(linkCard, "link");
        srcHost.add(fileCard, "file");

        JPanel radios = new JPanel(new GridLayout(0, 1, 0, 2));   // vertikal: FlowLayout memotong baris kedua
        radios.setOpaque(false);
        radios.add(linkRadio);
        radios.add(fileRadio);

        JPanel source = new JPanel(new BorderLayout(0, 8));
        source.setOpaque(false);
        source.add(radios, BorderLayout.NORTH);
        source.add(srcHost, BorderLayout.CENTER);

        JPanel left = Theme.card();
        left.add(Theme.stack(
                Theme.field("Jenis bukti", typeBox),
                Theme.field("Judul bukti", titleField),
                Theme.field("Sumber bukti", source)), BorderLayout.NORTH);

        // ----- Kartu kanan: keahlian terkait -----
        JPanel right = Theme.card();
        right.add(Theme.tag("Keahlian terkait (pilih 1\u20136)"), BorderLayout.NORTH);
        right.add(Theme.scroll(table, Theme.SURFACE), BorderLayout.CENTER);
        right.add(countLabel, BorderLayout.SOUTH);

        model.addTableModelListener(e -> {
            if (updating || e.getColumn() != 1) return;
            if (checkedIds().size() > MAX_SKILLS) {
                updating = true;
                model.setValueAt(false, e.getFirstRow(), 1);
                updating = false;
                JOptionPane.showMessageDialog(this, "Satu bukti maksimal untuk " + MAX_SKILLS + " keahlian.",
                        "Perhatian", JOptionPane.WARNING_MESSAGE);
            }
            updateCount();
        });

        JPanel center = new JPanel(new GridLayout(1, 2, 16, 0));
        center.setOpaque(false);
        center.add(left);
        center.add(right);

        // ----- Tombol bawah -----
        JButton backBtn = Theme.ghost("Kembali ke Keahlian");
        backBtn.addActionListener(e -> Nav.go(this, 5));
        JButton saveBtn = Theme.accent("Simpan Bukti");
        saveBtn.addActionListener(e -> save());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(backBtn);
        buttons.add(saveBtn);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        body.add(header, BorderLayout.NORTH);
        body.add(center, BorderLayout.CENTER);
        body.add(buttons, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(Theme.topBar(this, 6), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        loadSkills();
    }

    private void loadSkills() {
        updating = true;
        model.setRowCount(0);
        String sql = "SELECT s.id, s.name FROM user_skills us JOIN skills s ON s.id = us.skill_id "
                + "WHERE us.user_id = ? ORDER BY s.name";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) model.addRow(new Object[]{rs.getInt(1), false, rs.getString(2)});
            }
        } catch (Exception ex) {
            error(ex);
        }
        updating = false;
        updateCount();
    }

    private List<Integer> checkedIds() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < model.getRowCount(); i++) {
            if (Boolean.TRUE.equals(model.getValueAt(i, 1))) ids.add((int) model.getValueAt(i, 0));
        }
        return ids;
    }

    private void updateCount() {
        if (model.getRowCount() == 0) {
            countLabel.setText("Belum ada keahlian. Tambahkan dulu di menu Keahlian.");
        } else {
            countLabel.setText("Dipilih " + checkedIds().size() + "/" + MAX_SKILLS + " (wajib 1\u20136)");
        }
    }

    private void chooseFile() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("PDF atau gambar (pdf, png, jpg)", "pdf", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        pickedFile = fc.getSelectedFile();
        fileLabel.setText(pickedFile.getName());
    }

    private void save() {
        String title = titleField.getText().trim();
        String type = (String) typeBox.getSelectedItem();
        if (title.isEmpty() || title.length() > 200) {
            warn("Judul bukti wajib diisi (maksimal 200 karakter).");
            return;
        }
        List<Integer> skillIds = checkedIds();
        if (skillIds.isEmpty()) {
            warn("Pilih 1\u2013" + MAX_SKILLS + " keahlian yang divalidasi bukti ini.");
            return;
        }

        String source;
        Path copied = null;
        if (linkRadio.isSelected()) {
            source = linkField.getText().trim();
            if (!URL.matcher(source).matches() || source.length() > 500) {
                warn("Link harus diawali http:// atau https:// (maksimal 500 karakter).");
                return;
            }
        } else {
            if (pickedFile == null) {
                warn("Pilih file bukti terlebih dahulu.");
                return;
            }
            if (pickedFile.length() > MAX_BYTES) {
                warn("Ukuran file maksimal 5 MB.");
                return;
            }
            try {
                copied = copyToUploads(pickedFile);
            } catch (IOException ex) {
                error(ex);
                return;
            }
            source = copied.toAbsolutePath().toString();
        }

        String insEvidence = "INSERT INTO evidence (user_id, type, title, url) VALUES (?, ?, ?, ?) RETURNING id";
        String insLink = "INSERT INTO evidence_skills (evidence_id, user_id, skill_id) VALUES (?, ?, ?)";
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try (PreparedStatement ev = c.prepareStatement(insEvidence);
                 PreparedStatement lk = c.prepareStatement(insLink)) {
                ev.setInt(1, Db.userId);
                ev.setString(2, type);
                ev.setString(3, title);
                ev.setString(4, source);
                int evidenceId;
                try (ResultSet rs = ev.executeQuery()) {
                    rs.next();
                    evidenceId = rs.getInt(1);
                }
                for (int skillId : skillIds) {
                    lk.setInt(1, evidenceId);
                    lk.setInt(2, Db.userId);
                    lk.setInt(3, skillId);
                    lk.addBatch();
                }
                lk.executeBatch();
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (Exception ex) {
            if (copied != null) {
                try {
                    Files.deleteIfExists(copied);   // jangan tinggalkan file yatim
                } catch (IOException ignored) {
                }
            }
            error(ex);
            return;
        }

        JOptionPane.showMessageDialog(this, "Bukti disimpan untuk " + skillIds.size() + " keahlian.");
        resetForm();
    }

    // Salin file ke folder uploads/<id user>/ agar tetap ada walau file asli dipindah
    private Path copyToUploads(File f) throws IOException {
        Path dir = Path.of("uploads", String.valueOf(Db.userId));
        Files.createDirectories(dir);
        String safe = f.getName().replaceAll("[^A-Za-z0-9._-]", "_");
        Path dest = dir.resolve(System.currentTimeMillis() + "_" + safe);
        Files.copy(f.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
        return dest;
    }

    private void resetForm() {
        titleField.setText("");
        linkField.setText("");
        pickedFile = null;
        fileLabel.setText("Belum ada file dipilih");
        updating = true;
        for (int i = 0; i < model.getRowCount(); i++) model.setValueAt(false, i, 1);
        updating = false;
        updateCount();
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Perhatian", JOptionPane.WARNING_MESSAGE);
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}