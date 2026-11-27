package id.ac.upb.asetpinjam.mahasiswa;

import static id.ac.upb.asetpinjam.TestSupport.pinjam;
import static id.ac.upb.asetpinjam.model.StatusPeminjaman.DIBATALKAN;
import static id.ac.upb.asetpinjam.model.StatusPeminjaman.DISETUJUI;
import static id.ac.upb.asetpinjam.model.StatusPeminjaman.DIPINJAM;
import static id.ac.upb.asetpinjam.model.StatusPeminjaman.DITOLAK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.exception.PeminjamanBentrokException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Pengujian mahasiswa untuk keputusan A-07 di docs/asumsi.md. */
@Tag("week9")
class KeputusanKuotaJadwalTest {

    private static JadwalPeminjaman jadwalBaru() {
        return new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
    }

    @Test
    void diajukanTidakDihitungDalamKuota() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = jadwalBaru();
        Peminjam budi = TestSupport.peminjam("P-BUDI");

        for (int i = 1; i < kuota; i++) {
            Peminjaman aktif = pinjam("aktif" + i, budi, TestSupport.laptop("L-AKTIF-" + i), 8, 9);
            aktif.ubahStatus(DISETUJUI);
            jadwal.tambah(aktif);
        }
        jadwal.ajukan(pinjam("menunggu", budi, TestSupport.laptop("L-MENUNGGU"), 10, 11));

        assertThatCode(() -> jadwal.ajukan(pinjam("baru", budi, TestSupport.laptop("L-BARU"), 11, 12)))
                .doesNotThrowAnyException();
        assertThat(jadwal.semuaUrutMulai()).hasSize(kuota + 1);
    }

    @Test
    void dipinjamMasihDihitungDalamKuota() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = jadwalBaru();
        Peminjam budi = TestSupport.peminjam("P-BUDI");

        for (int i = 1; i < kuota; i++) {
            Peminjaman aktif = pinjam("setuju" + i, budi, TestSupport.laptop("L-SETUJU-" + i), 8, 9);
            aktif.ubahStatus(DISETUJUI);
            jadwal.tambah(aktif);
        }
        Peminjaman dipinjam = pinjam("dipinjam", budi, TestSupport.laptop("L-DIPINJAM"), 8, 9);
        dipinjam.ubahStatus(DISETUJUI);
        dipinjam.ubahStatus(DIPINJAM);
        jadwal.tambah(dipinjam);

        assertThatThrownBy(() -> jadwal.ajukan(pinjam("lebih", budi, TestSupport.laptop("L-LEBIH"), 12, 13)))
                .isInstanceOf(KuotaHabisException.class);
        assertThat(jadwal.semuaUrutMulai()).hasSize(kuota);
    }

    @Test
    void dibatalkanMembebaskanKuota() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = jadwalBaru();
        Peminjam budi = TestSupport.peminjam("P-BUDI");

        for (int i = 1; i <= kuota; i++) {
            Peminjaman aktif = pinjam("aktif" + i, budi, TestSupport.laptop("L-AKTIF-" + i), 8, 9);
            aktif.ubahStatus(DISETUJUI);
            jadwal.tambah(aktif);
        }
        Peminjaman dibatalkan = jadwal.semuaUrutMulai().get(0);
        dibatalkan.ubahStatus(DIBATALKAN);

        assertThatCode(() -> jadwal.ajukan(pinjam("ganti", budi, TestSupport.laptop("L-GANTI"), 12, 13)))
                .doesNotThrowAnyException();
    }

    @Test
    void ditolakTidakMenempatiJadwal() {
        JadwalPeminjaman jadwal = jadwalBaru();
        Peminjaman ditolak = pinjam("ditolak", TestSupport.peminjam("P-1"), TestSupport.ruang("R-1"), 9, 11);
        jadwal.tambah(ditolak);
        ditolak.ubahStatus(DITOLAK);
        Peminjaman baru = pinjam("baru", TestSupport.peminjam("P-2"), TestSupport.ruang("R-1"), 10, 12);

        assertThat(jadwal.bentrok(baru)).isFalse();
        assertThatCode(() -> jadwal.ajukan(baru)).doesNotThrowAnyException();
        assertThat(jadwal.semuaUrutMulai()).containsExactly(ditolak, baru);
    }

    @Test
    void dibatalkanTidakMenempatiJadwal() {
        JadwalPeminjaman jadwal = jadwalBaru();
        Peminjaman dibatalkan = pinjam("batal", TestSupport.peminjam("P-1"), TestSupport.ruang("R-2"), 9, 11);
        jadwal.tambah(dibatalkan);
        dibatalkan.ubahStatus(DISETUJUI);
        dibatalkan.ubahStatus(DIBATALKAN);
        Peminjaman baru = pinjam("baru", TestSupport.peminjam("P-2"), TestSupport.ruang("R-2"), 10, 12);

        assertThat(jadwal.bentrok(baru)).isFalse();
        assertThatCode(() -> jadwal.ajukan(baru)).doesNotThrowAnyException();
        assertThat(jadwal.semuaUrutMulai()).containsExactly(dibatalkan, baru);
    }

    @Test
    void diajukanMasihMenempatiJadwal() {
        JadwalPeminjaman jadwal = jadwalBaru();
        Peminjaman menunggu = pinjam("menunggu", TestSupport.peminjam("P-1"), TestSupport.ruang("R-3"), 9, 11);
        jadwal.ajukan(menunggu);
        Peminjaman bentrok = pinjam("bentrok", TestSupport.peminjam("P-2"), TestSupport.ruang("R-3"), 10, 12);

        assertThatThrownBy(() -> jadwal.ajukan(bentrok))
                .isInstanceOf(PeminjamanBentrokException.class)
                .hasMessageContaining("R-3");
        assertThat(jadwal.semuaUrutMulai()).containsExactly(menunggu);
    }

    @Test
    void kuotaPenuhTidakMenambahJadwal() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = jadwalBaru();
        Peminjam budi = TestSupport.peminjam("P-BUDI");

        for (int i = 1; i <= kuota; i++) {
            Peminjaman aktif = pinjam("aktif" + i, budi, TestSupport.laptop("L-AKTIF-" + i), 8, 9);
            aktif.ubahStatus(DISETUJUI);
            jadwal.tambah(aktif);
        }
        Peminjaman ditolak = pinjam("ditolak", budi, TestSupport.laptop("L-DITOLAK"), 12, 13);

        assertThatThrownBy(() -> jadwal.ajukan(ditolak))
                .isInstanceOf(KuotaHabisException.class)
                .hasMessageContaining("P-BUDI")
                .hasMessageContaining(String.valueOf(kuota));
        assertThat(jadwal.semuaUrutMulai()).hasSize(kuota).doesNotContain(ditolak);
    }
}
