import javax.swing.JFrame;

/** Satu tempat untuk pindah antar form: buka form tujuan, tutup form asal.
 *  Angka = nomor form dari dosen. Peran yang tidak berhak dikembalikan ke halaman masuk. */
public final class Nav {
    private Nav() {
    }

    // 1 Profil, 2 Keahlian, 3 Bukti (mahasiswa) | 7 Master Data (admin) | 8 Rekrutmen (HR)
    public static void go(JFrame from, int step) {
        if (!allowed(step)) step = 0;
        JFrame next;
        switch (step) {
            case 1 -> next = new ProfilForm();
            case 2 -> next = new SkillsForm();
            case 3 -> next = new EvidenceForm();
            case 7 -> next = new MasterForm();
            case 8 -> next = new RecruitmentForm();
            default -> next = new AuthForm();
        }
        next.setVisible(true);
        from.dispose();
    }

    private static boolean allowed(int step) {
        return switch (step) {
            case 1, 2, 3 -> "student".equals(Auth.role);
            case 7 -> "admin".equals(Auth.role);
            case 8 -> "hr".equals(Auth.role);
            default -> true;
        };
    }

    public static void logout(JFrame from) {
        Auth.clear();
        go(from, 0);
    }
}