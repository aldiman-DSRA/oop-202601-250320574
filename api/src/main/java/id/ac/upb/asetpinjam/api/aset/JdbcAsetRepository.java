package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.dao.AsetDAO;
import id.ac.upb.asetpinjam.model.Aset;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Repository
@Primary
public class JdbcAsetRepository implements AsetRepository {

    private final AsetDAO asetDao;

    public JdbcAsetRepository(AsetDAO asetDao) {
        this.asetDao = asetDao;
    }

    @Override
    public void simpan(Aset aset) {
        asetDao.simpan(aset);
    }

    @Override
    public Optional<Aset> cariByKode(String kode) {
        return asetDao.cariByKode(kode);
    }

    @Override
    public List<Aset> semua() {
        return asetDao.semua();
    }

    @Override
    public boolean hapus(String kode) {
        return asetDao.hapus(kode);
    }
}
