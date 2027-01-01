package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.api.config.DataConfig;
import id.ac.upb.asetpinjam.dao.JdbcPeminjamanDAO;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.util.List;
import java.util.Optional;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Repository;

/**
 * Minggu 14: repository peminjaman pada lapisan api yang meneruskan seluruh akses data
 * ke {@link JdbcPeminjamanDAO} di modul core (satu-satunya tempat SQL).
 *
 * <p>Bila DB_URL tidak diatur, memakai cadangan {@link InMemoryPeminjamanStore} agar
 * endpoint peminjaman tetap dapat diuji tanpa PostgreSQL.
 */
@Repository
public class JdbcPeminjamanRepository {

    private final JdbcPeminjamanDAO peminjamanDao;
    private final InMemoryPeminjamanStore cadanganMemori;
    private final boolean dbTersedia;

    public JdbcPeminjamanRepository(JdbcPeminjamanDAO peminjamanDao, Environment env) {
        this.peminjamanDao = peminjamanDao;
        this.dbTersedia = DataConfig.dbTersedia(env);
        this.cadanganMemori = new InMemoryPeminjamanStore();
    }

    public void simpan(Peminjaman peminjaman) {
        if (dbTersedia) {
            peminjamanDao.simpan(peminjaman);
        } else {
            cadanganMemori.simpan(peminjaman);
        }
    }

    public Optional<Peminjaman> cariById(String id) {
        return dbTersedia ? peminjamanDao.cariById(id) : cadanganMemori.cariById(id);
    }

    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        return dbTersedia ? peminjamanDao.perbaruiStatus(id, status)
                : cadanganMemori.perbaruiStatus(id, status);
    }

    public List<Peminjaman> semua() {
        return dbTersedia ? peminjamanDao.semua() : cadanganMemori.semua();
    }

    public List<Peminjaman> aktifUntukAset(String kodeAset) {
        return dbTersedia ? peminjamanDao.aktifUntukAset(kodeAset)
                : cadanganMemori.aktifUntukAset(kodeAset);
    }

    public long hitungLaptopAktif(String peminjamId) {
        return dbTersedia ? peminjamanDao.hitungLaptopAktif(peminjamId)
                : cadanganMemori.hitungLaptopAktif(peminjamId);
    }

    public boolean peminjamAda(String peminjamId) {
        return dbTersedia ? peminjamanDao.peminjamAda(peminjamId)
                : cadanganMemori.peminjamAda(peminjamId);
    }

    public void simpanPeminjamJikaBaru(String id, String nama) {
        if (dbTersedia) {
            peminjamanDao.simpanPeminjamJikaBaru(id, nama);
        } else {
            cadanganMemori.simpanPeminjamJikaBaru(id, nama);
        }
    }
}
