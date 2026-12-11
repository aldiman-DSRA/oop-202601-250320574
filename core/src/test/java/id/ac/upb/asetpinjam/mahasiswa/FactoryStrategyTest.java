package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.denda.LayananDenda;
import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.model.AlatLab;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Laptop;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.TingkatRisiko;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

/** Tes buatan mahasiswa untuk kontrak Factory dan Strategy minggu 10. */
@Tag("week10")
class FactoryStrategyTest {

    @Test
    void factoryRuangMempertahankanAtributDasarDanKapasitas() {
        Aset aset = AsetFactory.buat(JenisAset.RUANG, "R-10", "Aula", "40");
        assertThat(aset).isInstanceOf(Ruang.class);
        assertThat(aset.getKode()).isEqualTo("R-10");
        assertThat(aset.getNama()).isEqualTo("Aula");
        assertThat(((Ruang) aset).getKapasitas()).isEqualTo(40);
    }

    @Test
    void factoryMenolakKapasitasNolDanNegatif() {
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R", "Aula", "0"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R", "Aula", "-2"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void factoryLaptopMenyimpanKeduaAtributKhusus() {
        Laptop laptop = (Laptop) AsetFactory.buat(JenisAset.LAPTOP, "L-2", "Laptop", "i5/16GB", "INV-22");
        assertThat(laptop.getSpesifikasi()).isEqualTo("i5/16GB");
        assertThat(laptop.getNomorInventaris()).isEqualTo("INV-22");
    }

    @Test
    void factoryMenolakAtributLaptopKurangAtauBerlebih() {
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.LAPTOP, "L", "Laptop", "i5"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.LAPTOP, "L", "Laptop", "i5", "INV", "lain"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void factoryAlatLabMengubahNamaEnumMenjadiTingkatRisiko() {
        AlatLab alat = (AlatLab) AsetFactory.buat(JenisAset.ALAT_LAB, "A-1", "Mikroskop", "Lab Biologi", "SEDANG");
        assertThat(alat.getLaboratorium()).isEqualTo("Lab Biologi");
        assertThat(alat.getTingkatRisiko()).isEqualTo(TingkatRisiko.SEDANG);
    }

    @Test
    void factoryMenolakTingkatRisikoTidakDikenal() {
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.ALAT_LAB, "A", "Alat", "Lab", "EKSTREM"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.ALAT_LAB, "A", "Alat", "Lab", (String) null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void factoryMenolakJenisNullDanDaftarAtributNull() {
        assertThatThrownBy(() -> AsetFactory.buat(null, "X", "Y"))
                .isInstanceOf(IllegalArgumentException.class);
        String[] atributNull = null;
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R", "Aula", atributNull))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void layananMeneruskanAsetDanJumlahHariKeStrategiPilihan() {
        Aset ruang = new Ruang("R-1", "Aula", 25);
        var layanan = new LayananDenda((aset, hari) -> {
            assertThat(aset).isSameAs(ruang);
            assertThat(hari).isEqualTo(6);
            return 1234L;
        });
        assertThat(layanan.hitung(ruang, 6)).isEqualTo(1234L);
    }

    @Test
    void layananMenolakStrategiNull() {
        assertThatThrownBy(() -> new LayananDenda(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
