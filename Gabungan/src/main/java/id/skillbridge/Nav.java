package id.skillbridge;

import javax.swing.JFrame;

/** Satu tempat untuk pindah antar form: buka form tujuan, tutup form asal.
 *  Nomor = nomor form dari dosen:
 *  1 Masuk/Daftar, 2 Profil, 3 Target Karier, 4 Unggah CV, 5 Keahlian, 6 Bukti,
 *  7 Master Data (admin), 8 Rekrutmen (HR). 0 = ke halaman masuk.
 *  Peran yang tidak berhak dikembalikan ke halaman masuk. */
public final class Nav {
    private Nav() {
    }

    public static void go(JFrame from, int step) {
        if (!allowed(step)) step = 0;
        JFrame next = switch (step) {
            case 2 -> new ProfilForm();
            case 3 -> new TargetKarierForm();
            case 4 -> new CvReviewForm();
            case 5 -> new SkillsForm();
            case 6 -> new EvidenceForm();
            case 7 -> new MasterForm();
            case 8 -> new RecruitmentForm();
            default -> new AuthForm();
        };
        next.setVisible(true);
        from.dispose();
    }

    private static boolean allowed(int step) {
        return switch (step) {
            case 2, 3, 4, 5, 6 -> "student".equals(Auth.role);
            case 7 -> "admin".equals(Auth.role) || "hr".equals(Auth.role);
            case 8 -> "hr".equals(Auth.role);
            default -> true;
        };
    }

    public static void logout(JFrame from) {
        Auth.clear();
        go(from, 0);
    }
}
