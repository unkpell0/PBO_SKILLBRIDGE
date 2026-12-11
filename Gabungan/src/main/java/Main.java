package src.main.java;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> new AuthForm().setVisible(true));
    }
}
