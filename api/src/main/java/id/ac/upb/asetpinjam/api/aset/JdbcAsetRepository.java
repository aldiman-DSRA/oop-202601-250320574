package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.api.config.DataConfig;
import id.ac.upb.asetpinjam.dao.AsetDAO;
import id.ac.upb.asetpinjam.model.Aset;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Repository;

/**
 * Minggu 14: implementasi JDBC dari AsetRepository lewat AsetDAO.
 *
 * <p>Bila DB_URL tidak diatur (mis. menjalankan {@code .\\scripts\\uji.ps1 -Minggu 13} di lokal
 * tanpa PostgreSQL), repository memakai cadangan {@link InMemoryAsetRepository} agar tes
 * minggu 12-13 tetap berjalan. Saat DB_URL tersedia (CI / docker compose), seluruh operasi
 * memakai JDBC melalui {@link AsetDAO}.
 */
@Repository
@Primary
public class JdbcAsetRepository implements AsetRepository, AsetRepositoryWriter {

    private final AsetDAO asetDao;
    private final AsetRepository cadanganMemori;
    private final boolean dbTersedia;

    public JdbcAsetRepository(AsetDAO asetDao, Environment env) {
        this.asetDao = asetDao;
        this.dbTersedia = DataConfig.dbTersedia(env);
        this.cadanganMemori = new InMemoryAsetRepository();
    }

    @Override
    public void simpan(Aset aset) {
        if (dbTersedia) {
            asetDao.simpan(aset);
        } else {
            cadanganMemori.simpan(aset);
        }
    }

    @Override
    public Optional<Aset> cariByKode(String kode) {
        return dbTersedia ? asetDao.cariByKode(kode) : cadanganMemori.cariByKode(kode);
    }

    @Override
    public List<Aset> semua() {
        return dbTersedia ? asetDao.semua() : cadanganMemori.semua();
    }

    @Override
    public boolean hapus(String kode) {
        return dbTersedia ? asetDao.hapus(kode) : cadanganMemori.hapus(kode);
    }

    @Override
    public void perbarui(Aset aset) {
        if (dbTersedia) {
            asetDao.perbarui(aset);
        } else {
            cadanganMemori.hapus(aset.getKode());
            cadanganMemori.simpan(aset);
        }
    }
}
