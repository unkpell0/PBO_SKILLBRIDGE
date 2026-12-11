package id.skillbridge;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

public class CvReviewForm extends JFrame {
    private File cvFile;
    private final JLabel fileLabel = Theme.subtitle("Belum ada file dipilih");

    // kolom: id (disembunyikan), Simpan (checkbox), Skill
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"id", "Simpan", "Skill"}, 0) {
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
    private final DefaultListModel<String> ownedModel = new DefaultListModel<>();
    private final JComboBox<Item> skillBox = new JComboBox<>();

    public CvReviewForm() {
        super("SkillBridge - Unggah & Review CV");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 640);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        Theme.table(table);
        table.removeColumn(table.getColumnModel().getColumn(0));
        table.getColumnModel().getColumn(0).setMaxWidth(80);
        Theme.combo(skillBox);

        // ----- Judul + banner + pilih file -----
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel tag = Theme.tag("Mahasiswa");
        JLabel title = Theme.title("Unggah & Review CV");
        JLabel sub = Theme.subtitle("Skill dari CV muncul sebagai kandidat. Kamu yang memutuskan mana yang sah.");
        JPanel banner = Theme.banner("Hasil ekstraksi belum tersimpan. Centang yang benar, tambahkan yang kurang, lalu konfirmasi.");
        JButton pickBtn = Theme.primary("Pilih CV (PDF / DOCX)");
        pickBtn.addActionListener(e -> chooseFile());
        JPanel fileRow = new JPanel(new BorderLayout(10, 0));
        fileRow.setOpaque(false);
        fileRow.add(pickBtn, BorderLayout.WEST);
        fileRow.add(fileLabel, BorderLayout.CENTER);
        for (JComponent c : new JComponent[]{tag, title, sub, banner, fileRow}) c.setAlignmentX(LEFT_ALIGNMENT);
        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);
        header.add(Box.createVerticalStrut(12));
        header.add(banner);
        header.add(Box.createVerticalStrut(12));
        header.add(fileRow);

        // ----- Kartu kiri: hasil ekstraksi + tambah manual -----
        JButton addBtn = Theme.ghost("Tambah Manual");
        addBtn.addActionListener(e -> addManual());
        // BorderLayout, bukan FlowLayout: FlowLayout membungkus tombol ke baris kedua saat kartu sempit,
        // lalu tombolnya terpotong karena ruang di bawah hanya cukup satu baris.
        JPanel manualRow = new JPanel(new BorderLayout(8, 0));
        manualRow.setOpaque(false);
        manualRow.add(skillBox, BorderLayout.CENTER);
        manualRow.add(addBtn, BorderLayout.EAST);

        JPanel left = Theme.card();
        left.add(Theme.tag("Hasil ekstraksi"), BorderLayout.NORTH);
        left.add(Theme.scroll(table, Theme.SURFACE), BorderLayout.CENTER);
        left.add(manualRow, BorderLayout.SOUTH);

        // ----- Kartu kanan: keahlian terkonfirmasi (kartu aksen) -----
        JList<String> ownedList = new JList<>(ownedModel);
        ownedList.setBackground(Theme.PINK_TINT);
        ownedList.setForeground(Theme.INK);
        ownedList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, "\u2022  " + v, i, false, false);
                setBackground(Theme.PINK_TINT);
                setForeground(Theme.INK);
                setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
                return this;
            }
        });
        JPanel right = Theme.card(Theme.PINK_TINT);
        right.add(Theme.tag("Keahlian terkonfirmasi"), BorderLayout.NORTH);
        right.add(Theme.scroll(ownedList, Theme.PINK_TINT), BorderLayout.CENTER);

        JPanel center = new JPanel(new GridLayout(1, 2, 16, 0));
        center.setOpaque(false);
        center.add(left);
        center.add(right);

        // ----- Tombol bawah -----
        JButton backBtn = Theme.ghost("Kembali");
        backBtn.addActionListener(e -> {
            Nav.go(this, 3);
        });
        JButton saveBtn = Theme.accent("Konfirmasi & Simpan");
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
        add(Theme.topBar(this, 4), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        loadSkillOptions();
        loadOwned();
    }

    // ---------- Pilih & ekstrak ----------
    private void chooseFile() {
        JFileChooser fc = new JFileChooser();
        fc.setAcceptAllFileFilterUsed(false);   // tanpa "All Files": hanya PDF dan DOCX
        FileNameExtensionFilter pdf = new FileNameExtensionFilter("File PDF", "pdf");
        FileNameExtensionFilter docx = new FileNameExtensionFilter("File DOCX", "docx");
        fc.addChoosableFileFilter(pdf);
        fc.addChoosableFileFilter(docx);
        fc.setFileFilter(pdf);
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File picked = fc.getSelectedFile();
        String lower = picked.getName().toLowerCase();
        if (!lower.endsWith(".pdf") && !lower.endsWith(".docx")) {   // nama bisa diketik manual
            JOptionPane.showMessageDialog(this, "Format file harus PDF atau DOCX.",
                    "Format tidak didukung", JOptionPane.WARNING_MESSAGE);
            return;
        }
        cvFile = picked;
        fileLabel.setText(cvFile.getName());
        extract();
    }

    private void extract() {
        String text;
        try {
            text = readText(cvFile);
        } catch (IOException ex) {
            error(ex);
            return;
        }
        if (text.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "File tidak memiliki teks yang bisa dibaca (PDF hasil scan tidak didukung).",
                    "Ekstraksi gagal", JOptionPane.WARNING_MESSAGE);
            return;
        }

        model.setRowCount(0);
        try (Connection c = Db.get(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name FROM skills ORDER BY name")) {
            while (rs.next()) {
                String name = rs.getString(2);
                // kata utuh: "Java" tidak cocok dengan "JavaScript"
                Pattern p = Pattern.compile(
                        "(?<![\\p{L}\\p{N}])" + Pattern.quote(name) + "(?![\\p{L}\\p{N}])",
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
                if (p.matcher(text).find()) model.addRow(new Object[]{rs.getInt(1), true, name});
            }
        } catch (Exception ex) {
            error(ex);
            return;
        }
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Tidak ada skill dari katalog yang ditemukan di CV ini.");
        }
    }

    /** Ambil teks dari PDF (PDFBox) atau DOCX (membaca word/document.xml di dalam zip). */
    private static String readText(File f) throws IOException {
        if (f.getName().toLowerCase().endsWith(".docx")) return readDocx(f);
        try (PDDocument doc = PDDocument.load(f)) {   // PDFBox 2.x
            return new PDFTextStripper().getText(doc);
        }
    }

    static String readDocx(File f) throws IOException {
        try (ZipFile zip = new ZipFile(f)) {
            ZipEntry entry = zip.getEntry("word/document.xml");
            if (entry == null) throw new IOException("Bukan file DOCX yang valid.");
            String xml = new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
            xml = xml.replaceAll("</w:p>|<w:br\\s*/>|<w:cr\\s*/>", "\n")
                    .replaceAll("<w:tab\\s*/>", "\t")
                    .replaceAll("<[^>]+>", "");
            return xml.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                    .replace("&apos;", "'").replace("&amp;", "&");
        } catch (java.util.zip.ZipException ex) {
            throw new IOException("Bukan file DOCX yang valid.", ex);
        }
    }

    // ---------- Tambah manual ----------
    private void loadSkillOptions() {
        try (Connection c = Db.get(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name FROM skills ORDER BY name")) {
            while (rs.next()) skillBox.addItem(new Item(rs.getInt(1), rs.getString(2)));
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void addManual() {
        Item it = (Item) skillBox.getSelectedItem();
        if (it == null) return;
        for (int i = 0; i < model.getRowCount(); i++) {
            if ((int) model.getValueAt(i, 0) == it.id()) {
                JOptionPane.showMessageDialog(this, it.label() + " sudah ada di tabel.");
                return;
            }
        }
        model.addRow(new Object[]{it.id(), true, it.label()});
    }

    // ---------- Simpan ----------
    private void save() {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < model.getRowCount(); i++) {
            if (Boolean.TRUE.equals(model.getValueAt(i, 1))) ids.add((int) model.getValueAt(i, 0));
        }
        if (ids.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Belum ada skill yang dicentang.");
            return;
        }

        String upsert = "INSERT INTO user_skills (user_id, skill_id, status) VALUES (?, ?, 'confirmed') "
                + "ON CONFLICT (user_id, skill_id) DO UPDATE SET status = 'confirmed'";
        String evSql = "INSERT INTO evidence (user_id, type, title, url) VALUES (?, 'CV', ?, ?)";
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(upsert);
                 PreparedStatement ev = c.prepareStatement(evSql)) {
                for (int id : ids) {
                    ps.setInt(1, Db.userId);
                    ps.setInt(2, id);
                    ps.addBatch();
                }
                ps.executeBatch();
                if (cvFile != null) {   // evidence hanya dicatat kalau ada CV
                    ev.setInt(1, Db.userId);
                    ev.setString(2, cvFile.getName());
                    ev.setString(3, cvFile.getAbsolutePath());
                    ev.executeUpdate();
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (Exception ex) {
            error(ex);
            return;
        }

        boolean withCv = cvFile != null;
        cvFile = null;
        fileLabel.setText("Belum ada file dipilih");
        model.setRowCount(0);
        loadOwned();
        JOptionPane.showMessageDialog(this, ids.size() + " skill dikonfirmasi"
                + (withCv ? " dan CV tersimpan sebagai evidence." : "."));
    }

    private void loadOwned() {
        ownedModel.clear();
        String sql = "SELECT s.name FROM user_skills us JOIN skills s ON s.id = us.skill_id "
                + "WHERE us.user_id = ? AND us.status = 'confirmed' ORDER BY s.name";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ownedModel.addElement(rs.getString(1));
            }
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}