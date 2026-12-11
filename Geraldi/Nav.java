import javax.swing.JFrame;
import javax.swing.JOptionPane;

/** Satu tempat untuk pindah antar form: buka form tujuan, tutup form asal.
 *
 *  Form dibuat lewat NAMA class (refleksi), bukan "new XxxForm()". Dengan begitu proyek tetap
 *  bisa dikompilasi walau sebagian form belum ada (mis. folder tiap anggota). Form yang belum
 *  ada hanya memunculkan dialog informasi saat menunya diklik.
 *
 *  Nomor = nomor form dari dosen:
 *  1 Masuk/Daftar, 2 Profil, 3 Target Karier, 4 Unggah CV, 5 Keahlian, 6 Bukti,
 *  7 Master Data (admin), 8 Rekrutmen (HR). 0 = ke halaman masuk. */
public final class Nav {
    private Nav() {
    }

    // Daftar nama class form yang diindeks berdasarkan nomor form (0..8)
    private static final String[] FORMS = {
            "AuthForm", "AuthForm", "ProfilForm", "TargetKarierForm", "CvReviewForm",
            "SkillsForm", "EvidenceForm", "MasterForm", "RecruitmentForm"
    };

    /**
     * Membuka form tujuan sesuai nomor {@code step} dan menutup jendela asal ({@code from}).
     * Jika peran tidak diizinkan mengakses {@code step}, pengguna diarahkan kembali ke halaman masuk (0).
     */
    public static void go(JFrame from, int step) {
        if (!allowed(step)) step = 0;
        String name = step >= 0 && step < FORMS.length ? FORMS[step] : FORMS[0];
        JFrame next;
        try {
            // Instansiasi dinamis via reflection agar tidak bergantung langsung pada semua class form
            next = (JFrame) Class.forName(name).getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(from, "Form " + name + " belum ada di proyek ini (dikerjakan anggota lain).",
                    "Belum tersedia", JOptionPane.INFORMATION_MESSAGE);
            return;
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            JOptionPane.showMessageDialog(from, "Gagal membuka " + name + ": " + cause,
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        next.setVisible(true);
        from.dispose();
    }

    /** Memeriksa hak akses form berdasarkan peran pengguna yang sedang login. */
    private static boolean allowed(int step) {
        return switch (step) {
            case 2, 3, 4, 5, 6 -> "student".equals(Auth.role);
            case 7 -> "admin".equals(Auth.role);
            case 8 -> "hr".equals(Auth.role);
            default -> true;
        };
    }

    /** Menghapus sesi aktif dan mengarahkan pengguna kembali ke form login. */
    public static void logout(JFrame from) {
        Auth.clear();
        go(from, 0);
    }
}
