package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;

import id.ac.upb.asetpinjam.denda.DendaProgresif;
import id.ac.upb.asetpinjam.model.Ruang;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tes buatan mahasiswa yang membuktikan rumus bertingkat pada A-08. */
@Tag("week14")
class DendaProgresifTierTest {

    private final Ruang ruang = new Ruang("R-DENDA", "Aula", 30);
    private final DendaProgresif progresif = new DendaProgresif();

    @Test
    void tigaTierSesuaiRumusDanMonotonNaik() {
        long tarifHarian = ruang.hitungDenda(1);
        assertThat(progresif.hitung(ruang, 0)).isZero();
        assertThat(progresif.hitung(ruang, 7)).isEqualTo(7 * tarifHarian);
        // hari 8-14: +50% tarif harian per hari
        assertThat(progresif.hitung(ruang, 14)).isEqualTo(14 * tarifHarian + 7 * (tarifHarian / 2));
        // hari 15+: +100% tarif harian per hari tambahan
        assertThat(progresif.hitung(ruang, 30))
                .isEqualTo(30 * tarifHarian + 7 * (tarifHarian / 2) + 16 * tarifHarian);

        long sebelumnya = 0;
        for (int hari = 1; hari <= 30; hari++) {
            long denda = progresif.hitung(ruang, hari);
            assertThat(denda).isGreaterThanOrEqualTo(sebelumnya);
            assertThat(denda).isGreaterThanOrEqualTo(ruang.hitungDenda(hari));
            sebelumnya = denda;
        }
        assertThat(progresif.hitung(ruang, 30)).isGreaterThan(ruang.hitungDenda(30));
    }
}
