package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;

import id.ac.upb.asetpinjam.dao.AsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcAsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcPeminjamanDAO;
import id.ac.upb.asetpinjam.dao.Koneksi;
import id.ac.upb.asetpinjam.model.Laptop;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Minggu 14: verifikasi query tambahan JdbcPeminjamanDAO terhadap PostgreSQL nyata. */
@Tag("week14")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class JdbcPeminjamanDAOTest {

    private AsetDAO asetDao;
    private JdbcPeminjamanDAO peminjamanDao;

    @BeforeEach
    void bersihkan() throws SQLException {
        // Sama seperti Minggu11DaoTest: tabel peminjam seed (P-01) tidak boleh dihapus.
        try (Connection c = Koneksi.baru(); Statement s = c.createStatement()) {
            s.executeUpdate("DELETE FROM peminjaman");
            s.executeUpdate("DELETE FROM aset");
            s.executeUpdate("DELETE FROM peminjam WHERE id = 'P-DAO'");
        }
        asetDao = new JdbcAsetDAO(Koneksi::baru);
        peminjamanDao = new JdbcPeminjamanDAO(Koneksi::baru, asetDao);
    }

    @Test
    void semuaDanAktifUntukAsetMemuatDariDatabase() {
        asetDao.simpan(new Ruang("R-DAO", "Aula", 40));
        peminjamanDao.simpanPeminjamJikaBaru("P-DAO", "Peminjam DAO");
        assertThat(peminjamanDao.peminjamAda("P-DAO")).isTrue();
        assertThat(peminjamanDao.peminjamAda("P-TIDAK-ADA")).isFalse();

        LocalDateTime mulai = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Peminjaman p1 = new Peminjaman("P-1", new Peminjam("P-DAO", "Peminjam DAO"),
                asetDao.cariByKode("R-DAO").orElseThrow(), mulai, mulai.plusHours(2));
        Peminjaman p2 = new Peminjaman("P-2", new Peminjam("P-DAO", "Peminjam DAO"),
                asetDao.cariByKode("R-DAO").orElseThrow(), mulai.plusHours(2), mulai.plusHours(4));
        peminjamanDao.simpan(p1);
        peminjamanDao.simpan(p2);
        peminjamanDao.perbaruiStatus("P-2", StatusPeminjaman.DITOLAK);

        assertThat(peminjamanDao.semua()).hasSize(2);
        assertThat(peminjamanDao.aktifUntukAset("R-DAO")).extracting(Peminjaman::getId)
                .containsExactly("P-1");
        assertThat(peminjamanDao.aktifUntukAset("TIDAK-ADA")).isEmpty();
    }

    @Test
    void hitungLaptopAktifHanyaMenghitungDisetujuiDanDipinjam() {
        asetDao.simpan(new Laptop("L-DAO", "Laptop", "i5", "INV-DAO"));
        peminjamanDao.simpanPeminjamJikaBaru("P-DAO", "Peminjam DAO");
        LocalDateTime mulai = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        var laptop = asetDao.cariByKode("L-DAO").orElseThrow();
        var peminjam = new Peminjam("P-DAO", "Peminjam DAO");
        peminjamanDao.simpan(new Peminjaman("P-1", peminjam, laptop, mulai, mulai.plusHours(1)));
        peminjamanDao.simpan(new Peminjaman("P-2", peminjam, laptop, mulai.plusHours(2), mulai.plusHours(3)));
        peminjamanDao.simpan(new Peminjaman("P-3", peminjam, laptop, mulai.plusHours(4), mulai.plusHours(5)));
        peminjamanDao.perbaruiStatus("P-2", StatusPeminjaman.DISETUJUI);
        peminjamanDao.perbaruiStatus("P-3", StatusPeminjaman.DITOLAK);

        assertThat(peminjamanDao.hitungLaptopAktif("P-DAO")).isEqualTo(1);
        assertThat(peminjamanDao.hitungLaptopAktif("P-LAIN")).isZero();
    }
}
