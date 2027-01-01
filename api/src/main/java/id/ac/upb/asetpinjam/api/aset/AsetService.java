package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.api.common.Halaman;
import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Minggu 12: logika aplikasi di antara controller dan repository.
 * Gunakan AsetFactory dari modul core untuk membuat objek aset (jangan membuat sendiri per jenis di sini).
 */
@Service
public class AsetService {

    private final AsetRepository repository;

    public AsetService(AsetRepository repository) {
        this.repository = repository;
    }

    /**
     * TODO minggu 12: buat aset dari permintaan lalu simpan.
     * Minggu 13: kode yang sudah ada melempar AsetSudahAdaException.
     */
    public AsetResponse buat(AsetRequest permintaan) {
        if (repository.cariByKode(permintaan.kode()).isPresent()) {
            throw new AsetSudahAdaException(permintaan.kode());
        }
        Aset aset = AsetFactory.buat(
                permintaan.jenis(),
                permintaan.kode(),
                permintaan.nama(),
                atributDari(permintaan));
        repository.simpan(aset);
        return AsetResponse.dari(aset);
    }

    /** TODO minggu 12: tidak ketemu melempar AsetTidakDitemukanException. */
    public AsetResponse cari(String kode) {
        Aset aset = repository.cariByKode(kode)
                .orElseThrow(() -> new AsetTidakDitemukanException(kode));
        return AsetResponse.dari(aset);
    }

    /** TODO minggu 12. */
    public List<AsetResponse> semua() {
        return repository.semua().stream().map(AsetResponse::dari).toList();
    }

    /** Minggu 13: pembungkus generik Halaman<T> dipakai untuk hasil daftar berhalaman. */
    public Halaman<AsetResponse> semuaHalaman(int halaman, int ukuran) {
        return Halaman.dari(semua(), halaman, ukuran);
    }

    /** TODO minggu 12: tidak ketemu melempar AsetTidakDitemukanException. */
    public void hapus(String kode) {
        boolean terhapus = repository.hapus(kode);
        if (!terhapus) {
            throw new AsetTidakDitemukanException(kode);
        }
    }

    private String[] atributDari(AsetRequest permintaan) {
        JenisAset jenis = permintaan.jenis();
        if (jenis == JenisAset.RUANG) {
            String kapasitas = permintaan.kapasitas() == null ? null : String.valueOf(permintaan.kapasitas());
            return new String[] { kapasitas };
        }
        if (jenis == JenisAset.LAPTOP) {
            return new String[] { permintaan.spesifikasi(), permintaan.nomorInventaris() };
        }
        if (jenis == JenisAset.ALAT_LAB) {
            return new String[] { permintaan.laboratorium(), permintaan.tingkatRisiko() };
        }
        throw new IllegalArgumentException("Jenis aset tidak boleh null");
    }
}
