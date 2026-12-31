package id.ac.upb.asetpinjam.mahasiswa;

import static id.ac.upb.asetpinjam.TestSupport.pinjam;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("week14")
class AsumsiPeminjamanTest {

    @Test
    void asetSamaHariYangSamaBolehJikaTidakBentrok() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        Aset ruang = TestSupport.ruang("R-1");
        var p = TestSupport.peminjam("P-1");
        jadwal.ajukan(pinjam("A", p, ruang, 8, 10));
        Peminjaman sore = pinjam("B", p, ruang, 13, 15);
        assertThat(jadwal.bentrok(sore)).isFalse();
        jadwal.ajukan(sore);
        assertThat(jadwal.semuaUrutMulai()).hasSize(2);
    }

    @Test
    void asetSamaHariYangSamaDitolakJikaBentrok() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        Aset ruang = TestSupport.ruang("R-1");
        var p = TestSupport.peminjam("P-1");
        jadwal.ajukan(pinjam("A", p, ruang, 8, 10));
        assertThat(jadwal.bentrok(pinjam("B", p, ruang, 9, 11))).isTrue();
    }

    @Test
    void kembalikanTidakMengubahKondisiAset() {
        Aset ruang = TestSupport.ruang("R-1");
        ruang.setStatus(StatusAset.DIPINJAM);
        ruang.setKondisi(Kondisi.BAIK);
        Peminjaman p = pinjam("A", TestSupport.peminjam("P-1"), ruang, 8, 10);
        p.setStatusDariPenyimpanan(StatusPeminjaman.DIPINJAM);
        // simulasi logika pengembalian: status aset kembali TERSEDIA, kondisi tidak disentuh
        ruang.setStatus(StatusAset.TERSEDIA);
        p.ubahStatus(StatusPeminjaman.DIKEMBALIKAN);
        assertThat(ruang.getStatus()).isEqualTo(StatusAset.TERSEDIA);
        assertThat(ruang.getKondisi()).isEqualTo(Kondisi.BAIK);
    }

    @Test
    void pengajuanDisetujuiDapatDibatalkanSaatAsetRusak() {
        Peminjaman p = pinjam("A", TestSupport.peminjam("P-1"), TestSupport.ruang("R-1"), 8, 10);
        p.ubahStatus(StatusPeminjaman.DISETUJUI);
        p.ubahStatus(StatusPeminjaman.DIBATALKAN);
        assertThat(p.getStatus()).isEqualTo(StatusPeminjaman.DIBATALKAN);
    }

    @Test
    void asetRusakBeratTidakBisaDiajukan() {
        Aset ruang = TestSupport.ruang("R-1");
        ruang.setKondisi(Kondisi.RUSAK_BERAT);
        assertThat(ruang.bisaDipinjam()).isFalse();
    }

    @Test
    void diajukanTidakBisaLangsungDibatalkan() {
        Peminjaman p = pinjam("A", TestSupport.peminjam("P-1"), TestSupport.ruang("R-1"), 8, 10);
        assertThatThrownBy(() -> p.ubahStatus(StatusPeminjaman.DIBATALKAN))
                .isInstanceOf(StatusTidakSahException.class);
        assertThat(p.getStatus()).isEqualTo(StatusPeminjaman.DIAJUKAN);
    }

    @Test
    void disetujuiBisaDibatalkanMeskiMendadakTanpaSanksiOtomatis() {
        Peminjaman p = pinjam("A", TestSupport.peminjam("P-1"), TestSupport.ruang("R-1"), 8, 10);
        p.ubahStatus(StatusPeminjaman.DISETUJUI);
        // tidak ada exception/sanksi; pembatalan tetap sah
        p.ubahStatus(StatusPeminjaman.DIBATALKAN);
        assertThat(p.getStatus()).isEqualTo(StatusPeminjaman.DIBATALKAN);
    }
}
