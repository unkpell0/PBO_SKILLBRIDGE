import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Titik masuk modul Marvel (form 3-4).
 *  Tanpa form masuk (itu bagian Haikal): langsung memakai akun uji mahasiswa dari schema.sql. */
public class Main {
    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> {
            try {
                Auth.devLogin("demo@skillbridge.id");
                Nav.open(null, 3);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage(), "Gagal terhubung", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
