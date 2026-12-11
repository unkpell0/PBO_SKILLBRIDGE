import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;

/** Form 7 (Admin): CRUD skill dan karier, lalu memetakan skill WAJIB untuk tiap karier. */
public class MasterForm extends JFrame {
    private static final String[] KEYS = {"skill", "career", "map"};

    private final CardLayout cards = new CardLayout();
    private final JPanel host = new JPanel(cards);
    private final JLabel[] tabs = {Theme.tab("Skill"), Theme.tab("Karier"), Theme.tab("Pemetaan")};

    // ----- Tab Skill -----
    private final DefaultTableModel skillModel = readOnly("id", "Skill", "Dipakai mahasiswa", "Dipakai karier");
    private final JTable skillTable = new JTable(skillModel);
    private final JTextField skillName = new JTextField();

    // ----- Tab Karier -----
    private final DefaultTableModel careerModel =
            readOnly("id", "Karier", "Skill wajib", "Dipilih mahasiswa", "Deskripsi");
    private final JTable careerTable = new JTable(careerModel);
    private final JTextField careerName = new JTextField();
    private final JTextArea careerDesc = new JTextArea(3, 30);

    // ----- Tab Pemetaan: centang = skill wajib, tersimpan langsung -----
    private final JComboBox<Item> careerBox = new JComboBox<>();
    private final DefaultTableModel mapModel = new DefaultTableModel(new Object[]{"id", "Wajib", "Skill"}, 0) {
        @Override
        public Class<?> getColumnClass(int c) {
            return c == 1 ? Boolean.class : Object.class;
        }

        @Override
        public boolean isCellEditable(int r, int c) {
            return c == 1;
        }
    };
    private final JTable mapTable = new JTable(mapModel);
    private final JLabel mapCount = Theme.subtitle(" ");
    // Penanda agar listener combo/tabel tidak memicu query ulang saat data sedang diisi secara programatik
    private boolean updating;

    /** Membangun antarmuka MasterForm dengan 3 tab: Skill, Karier, dan Pemetaan. */
    public MasterForm() {
        super("SkillBridge - Master Karier & Skill");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 720);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        for (JTable t : new JTable[]{skillTable, careerTable, mapTable}) Theme.table(t);
        // Sembunyikan kolom teknis (id & deskripsi panjang) dari tampilan tabel, namun tetap simpan di model
        skillTable.removeColumn(skillTable.getColumn("id"));
        careerTable.removeColumn(careerTable.getColumn("id"));
        careerTable.removeColumn(careerTable.getColumn("Deskripsi"));
        mapTable.removeColumn(mapTable.getColumn("id"));
        mapTable.getColumn("Wajib").setMaxWidth(80);
        skillTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        careerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        Theme.input(skillName);
        Theme.input(careerName);
        careerDesc.setLineWrap(true);
        careerDesc.setWrapStyleWord(true);
        careerDesc.setBackground(Theme.SURFACE);
        careerDesc.setForeground(Theme.INK);
        careerDesc.setCaretColor(Theme.INK);
        careerDesc.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        Theme.combo(careerBox);

        // ----- Judul -----
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel tag = Theme.tag("Admin");
        JLabel title = Theme.title("Master Karier & Skill");
        JLabel sub = Theme.subtitle("Kelola katalog skill dan karier, lalu petakan skill wajib untuk tiap karier.");
        for (JComponent c : new JComponent[]{tag, title, sub}) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        // ----- Tab -----
        JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tabRow.setOpaque(false);
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            tabs[i].addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    showTab(idx);
                }
            });
            tabRow.add(tabs[i]);
        }
        host.setOpaque(false);
        host.add(buildSkillPanel(), KEYS[0]);
        host.add(buildCareerPanel(), KEYS[1]);
        host.add(buildMapPanel(), KEYS[2]);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(tabRow, BorderLayout.NORTH);
        center.add(host, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        body.add(header, BorderLayout.NORTH);
        body.add(center, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(Theme.topBar(this, 7), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        showTab(0);
    }

    /** Mengaktifkan tab sesuai indeks (0=Skill, 1=Karier, 2=Pemetaan) dan memuat ulang datanya dari DB. */
    private void showTab(int idx) {
        cards.show(host, KEYS[idx]);
        for (int i = 0; i < tabs.length; i++) Theme.setTabActive(tabs[i], i == idx);
        switch (idx) {
            case 0 -> loadSkills();
            case 1 -> loadCareers();
            default -> {
                loadCareerOptions();
                loadMapping();
            }
        }
    }

    // =====================================================================
    // Tab Skill
    // =====================================================================
    /** Menyusun panel CRUD daftar skill. */
    private JPanel buildSkillPanel() {
        JButton add = Theme.primary("Tambah");
        add.addActionListener(e -> addSkill());
        JButton rename = Theme.ghost("Ubah Nama");
        rename.addActionListener(e -> renameSkill());
        JButton del = Theme.ghost("Hapus");
        del.addActionListener(e -> deleteSkill());

        skillTable.getSelectionModel().addListSelectionListener(e -> {
            int r = skillTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0) skillName.setText((String) skillModel.getValueAt(r, 1));
        });

        JPanel card = Theme.card();
        card.add(Theme.stack(Theme.field("Nama skill", skillName), buttonRow(add, rename, del)), BorderLayout.NORTH);
        card.add(Theme.scroll(skillTable, Theme.SURFACE), BorderLayout.CENTER);
        card.add(Theme.subtitle("Skill yang sudah dimiliki mahasiswa tidak bisa dihapus agar data mereka tidak hilang."),
                BorderLayout.SOUTH);
        return card;
    }

    /** Memuat seluruh skill beserta jumlah pemakaiannya oleh mahasiswa dan karier. */
    private void loadSkills() {
        skillModel.setRowCount(0);
        String sql = "SELECT s.id, s.name, "
                + "(SELECT COUNT(*) FROM user_skills us WHERE us.skill_id = s.id), "
                + "(SELECT COUNT(*) FROM career_skills cs WHERE cs.skill_id = s.id) "
                + "FROM skills s ORDER BY s.name";
        try (Connection c = Db.get(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                skillModel.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4)});
            }
        } catch (Exception ex) {
            error(ex);
        }
    }

    /** Menambahkan skill baru ke tabel skills setelah validasi nama. */
    private void addSkill() {
        String name = cleanName(skillName.getText());
        // Validasi: nama wajib diisi & maksimal 100 karakter
        if (!validName(name)) return;
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement("INSERT INTO skills (name) VALUES (?)")) {
            ps.setString(1, name);
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbError(ex, "Skill \"" + name + "\" sudah ada (huruf besar/kecil dianggap sama).");
            return;
        }
        skillName.setText("");
        loadSkills();
    }

    /** Mengubah nama skill yang sedang dipilih pada tabel. */
    private void renameSkill() {
        int row = skillTable.getSelectedRow();
        // Validasi: pastikan ada baris skill yang dipilih sebelum mengubah
        if (row < 0) {
            warn("Pilih skill yang ingin diubah dulu.");
            return;
        }
        String name = cleanName(skillName.getText());
        // Validasi: nama baru tidak boleh kosong atau melebihi 100 karakter
        if (!validName(name)) return;
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement("UPDATE skills SET name = ? WHERE id = ?")) {
            ps.setString(1, name);
            ps.setInt(2, (int) skillModel.getValueAt(row, 0));
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbError(ex, "Skill \"" + name + "\" sudah ada (huruf besar/kecil dianggap sama).");
            return;
        }
        loadSkills();
    }

    /** Menghapus skill terpilih jika belum dipakai oleh mahasiswa mana pun. */
    private void deleteSkill() {
        int row = skillTable.getSelectedRow();
        // Validasi: pastikan ada baris skill yang dipilih
        if (row < 0) {
            warn("Pilih skill yang ingin dihapus dulu.");
            return;
        }
        int id = (int) skillModel.getValueAt(row, 0);
        String name = (String) skillModel.getValueAt(row, 1);
        int students = (int) skillModel.getValueAt(row, 2);
        int careers = (int) skillModel.getValueAt(row, 3);

        // Validasi integritas data: cegah penghapusan jika skill sudah dipakai mahasiswa
        if (students > 0) {
            warn("Skill \"" + name + "\" dimiliki " + students + " mahasiswa, jadi tidak bisa dihapus.\n"
                    + "Menghapusnya akan menghilangkan skill dan bukti mereka.");
            return;
        }
        String msg = "Hapus skill \"" + name + "\"?";
        if (careers > 0) msg += "\n\nSkill ini juga dilepas dari " + careers + " karier.";
        if (!confirm(msg)) return;

        // NOT EXISTS: jaga-jaga jika mahasiswa menambahkan skill ini setelah tabel dimuat
        String sql = "DELETE FROM skills WHERE id = ? AND NOT EXISTS (SELECT 1 FROM user_skills WHERE skill_id = skills.id)";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) warn("Skill baru saja dipakai mahasiswa, penghapusan dibatalkan.");
        } catch (Exception ex) {
            error(ex);
            return;
        }
        skillName.setText("");
        loadSkills();
    }

    // =====================================================================
    // Tab Karier
    // =====================================================================
    /** Menyusun panel CRUD daftar karier beserta deskripsinya. */
    private JPanel buildCareerPanel() {
        JButton add = Theme.primary("Tambah");
        add.addActionListener(e -> addCareer());
        JButton save = Theme.ghost("Simpan Perubahan");
        save.addActionListener(e -> updateCareer());
        JButton del = Theme.ghost("Hapus");
        del.addActionListener(e -> deleteCareer());

        careerTable.getSelectionModel().addListSelectionListener(e -> {
            int r = careerTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0) {
                careerName.setText((String) careerModel.getValueAt(r, 1));
                careerDesc.setText((String) careerModel.getValueAt(r, 4));
                careerDesc.setCaretPosition(0);
            }
        });

        JPanel card = Theme.card();
        card.add(Theme.stack(
                Theme.field("Nama karier", careerName),
                Theme.field("Deskripsi", Theme.scroll(careerDesc, Theme.SURFACE)),
                buttonRow(add, save, del)), BorderLayout.NORTH);
        card.add(Theme.scroll(careerTable, Theme.SURFACE), BorderLayout.CENTER);
        return card;
    }

    /** Memuat daftar karier beserta jumlah skill wajib dan jumlah mahasiswa peminatnya. */
    private void loadCareers() {
        careerModel.setRowCount(0);
        String sql = "SELECT c.id, c.name, "
                + "(SELECT COUNT(*) FROM career_skills cs WHERE cs.career_id = c.id), "
                + "(SELECT COUNT(*) FROM users u WHERE u.target_career_id = c.id), "
                + "COALESCE(c.description, '') FROM careers c ORDER BY c.name";
        try (Connection c = Db.get(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                careerModel.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getString(5)});
            }
        } catch (Exception ex) {
            error(ex);
        }
    }

    /** Menambahkan karier baru ke tabel careers. */
    private void addCareer() {
        String name = cleanName(careerName.getText());
        String desc = careerDesc.getText().trim();
        // Validasi: nama karier wajib (<= 100 karakter) dan deskripsi opsional (<= 500 karakter)
        if (!validName(name) || !validDesc(desc)) return;
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("INSERT INTO careers (name, description) VALUES (?, ?)")) {
            ps.setString(1, name);
            ps.setString(2, desc.isEmpty() ? null : desc);
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbError(ex, "Karier \"" + name + "\" sudah ada (huruf besar/kecil dianggap sama).");
            return;
        }
        careerName.setText("");
        careerDesc.setText("");
        loadCareers();
    }

    /** Memperbarui nama dan deskripsi karier yang dipilih pada tabel. */
    private void updateCareer() {
        int row = careerTable.getSelectedRow();
        // Validasi: pastikan ada baris karier yang dipilih sebelum memperbarui
        if (row < 0) {
            warn("Pilih karier yang ingin diubah dulu.");
            return;
        }
        String name = cleanName(careerName.getText());
        String desc = careerDesc.getText().trim();
        // Validasi nama dan panjang deskripsi sebelum mengirim UPDATE ke database
        if (!validName(name) || !validDesc(desc)) return;
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("UPDATE careers SET name = ?, description = ? WHERE id = ?")) {
            ps.setString(1, name);
            ps.setString(2, desc.isEmpty() ? null : desc);
            ps.setInt(3, (int) careerModel.getValueAt(row, 0));
            ps.executeUpdate();
        } catch (SQLException ex) {
            dbError(ex, "Karier \"" + name + "\" sudah ada (huruf besar/kecil dianggap sama).");
            return;
        }
        loadCareers();
    }

    /** Menghapus karier terpilih setelah konfirmasi (pemetaan skill wajib ikut terhapus). */
    private void deleteCareer() {
        int row = careerTable.getSelectedRow();
        // Validasi: pastikan ada baris karier yang dipilih
        if (row < 0) {
            warn("Pilih karier yang ingin dihapus dulu.");
            return;
        }
        int id = (int) careerModel.getValueAt(row, 0);
        String name = (String) careerModel.getValueAt(row, 1);
        int mapped = (int) careerModel.getValueAt(row, 2);
        int targeted = (int) careerModel.getValueAt(row, 3);

        String msg = "Hapus karier \"" + name + "\"?";
        if (mapped > 0) msg += "\n\nPemetaan " + mapped + " skill wajibnya ikut terhapus.";
        if (targeted > 0) msg += "\n" + targeted + " mahasiswa memilihnya sebagai target; pilihan mereka akan dikosongkan.";
        if (!confirm(msg)) return;

        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement("DELETE FROM careers WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();   // career_skills ikut terhapus; users.target_career_id menjadi NULL
        } catch (Exception ex) {
            error(ex);
            return;
        }
        careerName.setText("");
        careerDesc.setText("");
        loadCareers();
    }

    // =====================================================================
    // Tab Pemetaan
    // =====================================================================
    /** Menyusun panel pemetaan skill wajib per karier menggunakan checkbox interaktif. */
    private JPanel buildMapPanel() {
        careerBox.addActionListener(e -> {
            if (!updating) loadMapping();
        });
        mapModel.addTableModelListener(e -> {
            if (updating || e.getColumn() != 1) return;
            toggleMapping(e.getFirstRow());
        });

        JPanel card = Theme.card();
        card.add(Theme.stack(
                Theme.banner("Centang skill wajib untuk karier ini. Tersimpan otomatis, tanpa bobot atau skor."),
                Theme.field("Karier", careerBox)), BorderLayout.NORTH);
        card.add(Theme.scroll(mapTable, Theme.SURFACE), BorderLayout.CENTER);
        card.add(mapCount, BorderLayout.SOUTH);
        return card;
    }

    /** Mengisi dropdown pilihan karier dan mempertahankan pilihan sebelumnya jika masih ada. */
    private void loadCareerOptions() {
        Item previous = (Item) careerBox.getSelectedItem();
        updating = true;
        careerBox.removeAllItems();
        try (Connection c = Db.get(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name FROM careers ORDER BY name")) {
            while (rs.next()) {
                Item it = new Item(rs.getInt(1), rs.getString(2));
                careerBox.addItem(it);
                if (previous != null && previous.id() == it.id()) careerBox.setSelectedItem(it);
            }
        } catch (Exception ex) {
            error(ex);
        }
        updating = false;
    }

    /** Memuat daftar semua skill beserta status centang (wajib/tidak) untuk karier terpilih. */
    private void loadMapping() {
        updating = true;
        mapModel.setRowCount(0);
        Item career = (Item) careerBox.getSelectedItem();
        if (career != null) {
            String sql = "SELECT s.id, EXISTS (SELECT 1 FROM career_skills cs WHERE cs.career_id = ? AND cs.skill_id = s.id), "
                    + "s.name FROM skills s ORDER BY s.name";
            try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, career.id());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) mapModel.addRow(new Object[]{rs.getInt(1), rs.getBoolean(2), rs.getString(3)});
                }
            } catch (Exception ex) {
                error(ex);
            }
        }
        updating = false;
        updateMapCount();
    }

    // Satu centang = satu perintah, langsung ke database. Gagal -> centang dikembalikan.
    private void toggleMapping(int row) {
        Item career = (Item) careerBox.getSelectedItem();
        if (career == null) return;
        boolean on = Boolean.TRUE.equals(mapModel.getValueAt(row, 1));
        int skillId = (int) mapModel.getValueAt(row, 0);
        String sql = on
                ? "INSERT INTO career_skills (career_id, skill_id) VALUES (?, ?) ON CONFLICT DO NOTHING"
                : "DELETE FROM career_skills WHERE career_id = ? AND skill_id = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, career.id());
            ps.setInt(2, skillId);
            ps.executeUpdate();
        } catch (Exception ex) {
            updating = true;
            mapModel.setValueAt(!on, row, 1);
            updating = false;
            error(ex);
        }
        updateMapCount();
    }

    /** Menghitung dan menampilkan jumlah skill wajib yang tercentang untuk karier terpilih. */
    private void updateMapCount() {
        Item career = (Item) careerBox.getSelectedItem();
        if (career == null) {
            mapCount.setText("Belum ada karier. Tambahkan dulu di tab Karier.");
            return;
        }
        int n = 0;
        for (int i = 0; i < mapModel.getRowCount(); i++) {
            if (Boolean.TRUE.equals(mapModel.getValueAt(i, 1))) n++;
        }
        mapCount.setText(n + " skill wajib untuk " + career.label());
    }

    // =====================================================================
    // Helper
    // =====================================================================
    /** Membuat DefaultTableModel read-only agar sel tabel tidak bisa diedit langsung. */
    private static DefaultTableModel readOnly(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    /** Menyusun deretan tombol aksi secara horizontal rata kiri dengan jarak seragam. */
    private static JPanel buttonRow(JButton... buttons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));   // rata kiri dengan kolom input
        p.setOpaque(false);
        for (int i = 0; i < buttons.length; i++) {
            if (i > 0) p.add(Box.createHorizontalStrut(8));
            p.add(buttons[i]);
        }
        return p;
    }

    /** Merapikan spasi berlebih pada input nama (trim + gabung spasi ganda). */
    private static String cleanName(String s) {
        return s.trim().replaceAll("\\s+", " ");
    }

    /** Memastikan nama tidak kosong dan panjangnya maksimal 100 karakter. */
    private boolean validName(String name) {
        if (name.isEmpty() || name.length() > 100) {
            warn("Nama wajib diisi (maksimal 100 karakter).");
            return false;
        }
        return true;
    }

    /** Memastikan deskripsi tidak melebihi batas 500 karakter (boleh kosong). */
    private boolean validDesc(String desc) {
        if (desc.length() > 500) {
            warn("Deskripsi maksimal 500 karakter (sekarang " + desc.length() + ").");
            return false;
        }
        return true;
    }

    /** Menampilkan dialog konfirmasi Ya/Tidak sebelum penghapusan data. */
    private boolean confirm(String msg) {
        return JOptionPane.showConfirmDialog(this, msg, "Konfirmasi hapus",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Menampilkan dialog peringatan validasi ke pengguna. */
    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Perhatian", JOptionPane.WARNING_MESSAGE);
    }

    /** Menampilkan dialog error teknis (misalnya kegagalan koneksi atau query database). */
    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    /** Menangani error SQL: tampilkan pesan duplikat khusus untuk pelanggaran UNIQUE (kode 23505). */
    private void dbError(SQLException ex, String duplicateMessage) {
        if ("23505".equals(ex.getSQLState())) warn(duplicateMessage);
        else error(ex);
    }
}
