import javax.swing.SwingUtilities;

/**
 * Titik masuk (entry point) utama aplikasi SkillBridge.
 */
public class Main {
    public static void main(String[] args) {
        // Terapkan tema visual global sebelum komponen Swing pertama dibuat
        Theme.install();

        // Jalankan pembuatan dan penampilan UI di Event Dispatch Thread (EDT) agar aman bagi Swing
        SwingUtilities.invokeLater(() -> new AuthForm().setVisible(true));
    }
}
