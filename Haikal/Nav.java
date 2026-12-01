import javax.swing.JFrame;

/** Satu tempat untuk pindah antar form: buka form tujuan, tutup form asal.
 *  Anggota lain tinggal menambah case baru di sini untuk form mereka. */
public final class Nav {
    private Nav() {
    }

    // 1 = Profil, lainnya = Masuk/Daftar
    public static void go(JFrame from, int step) {
        JFrame next;
        switch (step) {
            case 1 -> next = new ProfilForm();
            default -> next = new AuthForm();
        }
        next.setVisible(true);
        from.dispose();
    }

    public static void logout(JFrame from) {
        Auth.clear();
        go(from, 0);
    }
}