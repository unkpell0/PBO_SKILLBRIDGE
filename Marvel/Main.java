import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> {
            try {
                Db.useDemoUser();
                new TargetKarierForm().setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage(), "Gagal terhubung", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}