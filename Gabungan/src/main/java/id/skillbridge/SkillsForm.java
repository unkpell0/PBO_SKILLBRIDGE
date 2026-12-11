package id.skillbridge;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class SkillsForm extends JFrame {
    // kolom: id (disembunyikan), Keahlian, Jumlah bukti
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"id", "Keahlian", "Jumlah bukti"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JComboBox<Item> skillBox = new JComboBox<>();
    private final JLabel countLabel = Theme.subtitle(" ");

    public SkillsForm() {
        super("SkillBridge - Keahlian Saya");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 660);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        Theme.table(table);
        table.removeColumn(table.getColumnModel().getColumn(0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.combo(skillBox);

        // ----- Judul + banner -----
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel tag = Theme.tag("Mahasiswa");
        JLabel title = Theme.title("Keahlian Saya");
        JLabel sub = Theme.subtitle("Tambah atau hapus keahlian yang kamu kuasai secara mandiri.");
        JPanel banner = Theme.banner("Kolom \"Jumlah bukti\" menunjukkan berapa bukti yang sudah menguatkan tiap keahlian.");
        for (JComponent c : new JComponent[]{tag, title, sub, banner}) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);
        header.add(Box.createVerticalStrut(12));
        header.add(banner);

        // ----- Kartu: tambah + tabel + hapus -----
        JButton addBtn = Theme.primary("Tambah");
        addBtn.addActionListener(e -> addSkill());
        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        addRow.setOpaque(false);
        addRow.add(skillBox);
        addRow.add(addBtn);
        JPanel addBlock = new JPanel(new BorderLayout(0, 6));
        addBlock.setOpaque(false);
        addBlock.add(Theme.tag("Tambah keahlian"), BorderLayout.NORTH);
        addBlock.add(addRow, BorderLayout.CENTER);

        JButton delBtn = Theme.ghost("Hapus terpilih");
        delBtn.addActionListener(e -> deleteSkill());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(delBtn, BorderLayout.WEST);
        footer.add(countLabel, BorderLayout.EAST);

        JPanel card = Theme.card();
        card.add(addBlock, BorderLayout.NORTH);
        card.add(Theme.scroll(table, Theme.SURFACE), BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        // ----- Tombol bawah -----
        JButton nextBtn = Theme.accent("Tambah Bukti  \u2192");
        nextBtn.addActionListener(e -> Nav.go(this, 6));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(nextBtn);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        body.add(header, BorderLayout.NORTH);
        body.add(card, BorderLayout.CENTER);
        body.add(buttons, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(Theme.topBar(this, 5), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        reload();
    }

    private void reload() {
        loadList();
        loadOptions();
    }

    // Daftar keahlian milik user + jumlah bukti yang terhubung
    private void loadList() {
        model.setRowCount(0);
        String sql = "SELECT s.id, s.name, "
                + "(SELECT COUNT(*) FROM evidence_skills es WHERE es.user_id = us.user_id AND es.skill_id = us.skill_id) "
                + "FROM user_skills us JOIN skills s ON s.id = us.skill_id "
                + "WHERE us.user_id = ? ORDER BY s.name";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) model.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getInt(3)});
            }
        } catch (Exception ex) {
            error(ex);
        }
        countLabel.setText(model.getRowCount() + " keahlian");
    }

    // Pilihan hanya skill katalog yang belum dimiliki
    private void loadOptions() {
        skillBox.removeAllItems();
        String sql = "SELECT id, name FROM skills WHERE id NOT IN "
                + "(SELECT skill_id FROM user_skills WHERE user_id = ?) ORDER BY name";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) skillBox.addItem(new Item(rs.getInt(1), rs.getString(2)));
            }
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void addSkill() {
        Item it = (Item) skillBox.getSelectedItem();
        if (it == null) {
            JOptionPane.showMessageDialog(this, "Tidak ada keahlian lain di katalog untuk ditambahkan.");
            return;
        }
        String sql = "INSERT INTO user_skills (user_id, skill_id, status) VALUES (?, ?, 'confirmed') "
                + "ON CONFLICT DO NOTHING";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Db.userId);
            ps.setInt(2, it.id());
            ps.executeUpdate();
        } catch (Exception ex) {
            error(ex);
            return;
        }
        reload();
    }

    private void deleteSkill() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih keahlian yang ingin dihapus dulu.");
            return;
        }
        int skillId = (int) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);
        int evidenceCount = (int) model.getValueAt(row, 2);

        String msg = "Hapus keahlian \"" + name + "\"?";
        if (evidenceCount > 0) {
            msg += "\n\n" + evidenceCount + " bukti terhubung ke keahlian ini. Bukti yang hanya dipakai untuk "
                    + "keahlian ini ikut terhapus; bukti lain hanya dilepas dari keahlian ini.";
        }
        if (JOptionPane.showConfirmDialog(this, msg, "Konfirmasi hapus",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }

        // Bukti yang tidak punya keahlian lain akan menganggur (aturan: 1-6 keahlian), jadi dihapus
        String delOrphans = "DELETE FROM evidence WHERE user_id = ? AND id IN ("
                + "SELECT evidence_id FROM evidence_skills WHERE user_id = ? AND skill_id = ?) "
                + "AND NOT EXISTS (SELECT 1 FROM evidence_skills o "
                + "WHERE o.evidence_id = evidence.id AND o.skill_id <> ?)";
        String delSkill = "DELETE FROM user_skills WHERE user_id = ? AND skill_id = ?";
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try (PreparedStatement a = c.prepareStatement(delOrphans);
                 PreparedStatement b = c.prepareStatement(delSkill)) {
                a.setInt(1, Db.userId);
                a.setInt(2, Db.userId);
                a.setInt(3, skillId);
                a.setInt(4, skillId);
                a.executeUpdate();
                b.setInt(1, Db.userId);
                b.setInt(2, skillId);
                b.executeUpdate();   // relasi di evidence_skills ikut terhapus (ON DELETE CASCADE)
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (Exception ex) {
            error(ex);
            return;
        }
        reload();
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
