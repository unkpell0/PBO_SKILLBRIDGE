import java.awt.Component;
import javax.swing.JFrame;
import javax.swing.JOptionPane;

/** Satu tempat untuk membuka form.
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

    private static final String[] FORMS = {
            "AuthForm", "AuthForm", "ProfilForm", "TargetKarierForm", "CvReviewForm",
            "SkillsForm", "EvidenceForm", "MasterForm", "RecruitmentForm"
    };

    /** Buka form tanpa menutup apa pun. true jika form berhasil dibuka. */
    public static boolean open(Component parent, int step) {
        if (!allowed(step)) step = 0;
        String name = step >= 0 && step < FORMS.length ? FORMS[step] : FORMS[0];
        JFrame next;
        try {
            next = (JFrame) Class.forName(name).getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(parent, "Form " + name + " belum ada di proyek ini (dikerjakan anggota lain).",
                    "Belum tersedia", JOptionPane.INFORMATION_MESSAGE);
            return false;
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            JOptionPane.showMessageDialog(parent, "Gagal membuka " + name + ": " + cause,
                    "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        next.setVisible(true);
        return true;
    }

    /** Nomor form pertama (urut prioritas) yang class-nya ada di proyek ini.
     *  Dipakai untuk halaman awal setelah masuk, supaya tiap folder anggota mendarat di form miliknya. */
    public static int firstAvailable(int... steps) {
        for (int step : steps) {
            try {
                Class.forName(FORMS[step]);
                return step;
            } catch (ClassNotFoundException ignored) {
            }
        }
        return steps[0];
    }

    /** Pindah: buka form tujuan, lalu tutup form asal. */
    public static void go(JFrame from, int step) {
        if (open(from, step)) from.dispose();
    }

    public static void logout(JFrame from) {
        Auth.clear();
        try {
            Class.forName("AuthForm");
        } catch (ClassNotFoundException e) {
            from.dispose();   // modul tanpa form masuk: Keluar = tutup aplikasi
            return;
        }
        go(from, 0);
    }

    private static boolean allowed(int step) {
        return switch (step) {
            case 2, 3, 4, 5, 6 -> "student".equals(Auth.role);
            case 7 -> "admin".equals(Auth.role);
            case 8 -> "hr".equals(Auth.role);
            default -> true;
        };
    }
}
