package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("week14")
class KeterlambatanDendaTest {

    // helper sesuai keputusan A-02 (sama dengan PeminjamanService.hitungHariTerlambat)
    static long hitungHariTerlambat(LocalDateTime selesai, LocalDateTime waktuKembali) {
        if (!waktuKembali.isAfter(selesai)) {
            return 0;
        }
        LocalDate due = selesai.toLocalDate();
        LocalDate back = waktuKembali.toLocalDate();
        long days = ChronoUnit.DAYS.between(due, back);
        if (days <= 0) {
            return 1; // lewat jam tapi hari kalender sama
        }
        return days;
    }

    @Test
    void tepatWaktuTidakDenda() {
        LocalDateTime selesai = LocalDateTime.of(2026, 1, 10, 9, 0);
        assertThat(hitungHariTerlambat(selesai, selesai)).isZero();
        assertThat(hitungHariTerlambat(selesai, selesai.minusMinutes(1))).isZero();
    }

    @Test
    void terlambatSatuMenitDihitungSatuHari() {
        LocalDateTime selesai = LocalDateTime.of(2026, 1, 10, 9, 0);
        LocalDateTime kembali = LocalDateTime.of(2026, 1, 10, 9, 1);
        assertThat(hitungHariTerlambat(selesai, kembali)).isEqualTo(1);
    }

    @Test
    void terlambat25JamDihitungSatuHari() {
        LocalDateTime selesai = LocalDateTime.of(2026, 1, 10, 9, 0);
        LocalDateTime kembali = LocalDateTime.of(2026, 1, 11, 10, 0); // 25 jam
        assertThat(hitungHariTerlambat(selesai, kembali)).isEqualTo(1);
    }
}
