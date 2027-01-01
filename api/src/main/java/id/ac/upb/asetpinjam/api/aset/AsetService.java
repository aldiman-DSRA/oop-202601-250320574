package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.api.common.Halaman;
import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/**
 * Minggu 12 (diperluas minggu 14 untuk FR-1 ubah/cari): logika aplikasi di antara
 * controller dan repository. Pembuatan objek aset memakai AsetFactory dari modul core.
 */
@Service
public class AsetService {

    private final AsetRepository repository;
    private final AsetRepositoryWriter writer;

    public AsetService(AsetRepository repository, AsetRepositoryWriter writer) {
        this.repository = repository;
        this.writer = writer;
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

    /** FR-1: cari aset berdasarkan kata pada kode/nama dan/atau jenis. */
    public List<AsetResponse> cari(String kata, JenisAset jenis) {
        String kunci = kata == null ? "" : kata.trim().toLowerCase(Locale.ROOT);
        return repository.semua().stream()
                .filter(aset -> jenis == null || aset.getJenis() == jenis)
                .filter(aset -> kunci.isEmpty()
                        || aset.getKode().toLowerCase(Locale.ROOT).contains(kunci)
                        || aset.getNama().toLowerCase(Locale.ROOT).contains(kunci))
                .map(AsetResponse::dari)
                .toList();
    }

    /** FR-1: ubah nama/atribut aset; kode, status, dan kondisi tetap dipertahankan. */
    public AsetResponse ubah(String kode, AsetRequest permintaan) {
        Aset lama = repository.cariByKode(kode)
                .orElseThrow(() -> new AsetTidakDitemukanException(kode));
        if (permintaan.jenis() == null) {
            throw new IllegalArgumentException("Jenis aset tidak boleh null");
        }
        if (permintaan.jenis() != lama.getJenis()) {
            throw new IllegalArgumentException("Jenis aset tidak boleh diubah (kode " + kode + ")");
        }
        Aset diperbarui = AsetFactory.buat(permintaan.jenis(), kode, permintaan.nama(),
                atributDari(permintaan));
        diperbarui.setStatus(lama.getStatus());
        diperbarui.setKondisi(lama.getKondisi());
        writer.perbarui(diperbarui);
        return AsetResponse.dari(diperbarui);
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
