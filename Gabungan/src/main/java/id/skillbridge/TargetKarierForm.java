package id.skillbridge;

import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class TargetKarierForm extends JFrame {
    private final JComboBox<Item> careerBox = new JComboBox<>();
    private final JTextArea descArea = new JTextArea(5, 30);
    private final Map<Integer, String> descriptions = new HashMap<>();

    public TargetKarierForm() {
        super("SkillBridge - Target Karier");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 520);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        Theme.combo(careerBox);
        descArea.setEditable(false);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setBackground(Theme.BLUE_TINT);
        descArea.setForeground(Theme.INK);
        descArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        // Judul halaman
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel tag = Theme.tag("Mahasiswa");
        JLabel title = Theme.title("Pilih Target Karier");
        JLabel sub = Theme.subtitle("Posisi ini menjadi acuan untuk menghitung skill gap kamu.");
        tag.setAlignmentX(LEFT_ALIGNMENT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(sub);

        // Kartu isi
        JPanel field = new JPanel(new BorderLayout(0, 6));
        field.setOpaque(false);
        field.add(Theme.tag("Posisi karier"), BorderLayout.NORTH);
        JPanel comboWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        comboWrap.setOpaque(false);
        comboWrap.add(careerBox);
        field.add(comboWrap, BorderLayout.CENTER);

        JPanel desc = new JPanel(new BorderLayout(0, 6));
        desc.setOpaque(false);
        desc.add(Theme.tag("Deskripsi"), BorderLayout.NORTH);
        desc.add(Theme.scroll(descArea, Theme.BLUE_TINT), BorderLayout.CENTER);

        JPanel card = Theme.card();
        card.add(field, BorderLayout.NORTH);
        card.add(desc, BorderLayout.CENTER);

        // Tombol
        JButton saveBtn = Theme.primary("Simpan");
        saveBtn.addActionListener(e -> save());
        JButton nextBtn = Theme.accent("Lanjut ke Unggah CV  \u2192");
        nextBtn.addActionListener(e -> {
            Nav.go(this, 4);
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(saveBtn);
        buttons.add(nextBtn);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        body.add(header, BorderLayout.NORTH);
        body.add(card, BorderLayout.CENTER);
        body.add(buttons, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(Theme.topBar(this, 3), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        careerBox.addActionListener(e -> {
            Item it = (Item) careerBox.getSelectedItem();
            descArea.setText(it == null ? "" : descriptions.getOrDefault(it.id(), ""));
        });
        loadCareers();
    }

    private void loadCareers() {
        try (Connection c = Db.get()) {
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id, name, description FROM careers ORDER BY name")) {
                while (rs.next()) {
                    // isi deskripsi DULU: addItem memicu listener combo yang langsung membaca peta ini
                    descriptions.put(rs.getInt("id"), rs.getString("description"));
                    careerBox.addItem(new Item(rs.getInt("id"), rs.getString("name")));
                }
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT target_career_id FROM users WHERE id = ?")) {
                ps.setInt(1, Db.userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int current = rs.getInt(1);
                        if (!rs.wasNull()) {
                            for (int i = 0; i < careerBox.getItemCount(); i++) {
                                if (careerBox.getItemAt(i).id() == current) careerBox.setSelectedIndex(i);
                            }
                        }
                    }
                }
            }
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void save() {
        Item it = (Item) careerBox.getSelectedItem();
        if (it == null) return;
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET target_career_id = ? WHERE id = ?")) {
            ps.setInt(1, it.id());
            ps.setInt(2, Db.userId);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Target karier disimpan: " + it.label());
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
