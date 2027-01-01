package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cadangan penyimpanan peminjaman di memori bila DB_URL tidak diatur
 * (mis. menjalankan {@code .\\scripts\\uji.ps1 -Minggu 14} tanpa PostgreSQL).
 * Saat DB_URL tersedia, semua operasi memakai {@code JdbcPeminjamanDAO} di modul core.
 */
class InMemoryPeminjamanStore {

    private final Map<String, Peminjaman> data = new ConcurrentHashMap<>();
    private final Set<String> peminjam = ConcurrentHashMap.newKeySet();

    void simpan(Peminjaman p) {
        data.put(p.getId(), p);
    }

    Optional<Peminjaman> cariById(String id) {
        return Optional.ofNullable(data.get(id));
    }

    boolean perbaruiStatus(String id, StatusPeminjaman status) {
        Peminjaman p = data.get(id);
        if (p == null) {
            return false;
        }
        p.setStatusDariPenyimpanan(status);
        return true;
    }

    List<Peminjaman> semua() {
        return data.values().stream()
                .sorted(Comparator.comparing(Peminjaman::getMulai).thenComparing(Peminjaman::getId))
                .toList();
    }

    List<Peminjaman> aktifUntukAset(String kodeAset) {
        return semua().stream()
                .filter(p -> p.getAset().getKode().equals(kodeAset))
                .filter(p -> p.getStatus() != StatusPeminjaman.DITOLAK
                        && p.getStatus() != StatusPeminjaman.DIBATALKAN)
                .toList();
    }

    long hitungLaptopAktif(String peminjamId) {
        return semua().stream()
                .filter(p -> p.getPeminjam().id().equals(peminjamId))
                .filter(p -> p.getAset().getJenis() == JenisAset.LAPTOP)
                .filter(p -> p.getStatus() == StatusPeminjaman.DISETUJUI
                        || p.getStatus() == StatusPeminjaman.DIPINJAM)
                .count();
    }

    boolean peminjamAda(String peminjamId) {
        return peminjam.contains(peminjamId);
    }

    void simpanPeminjamJikaBaru(String id, String nama) {
        peminjam.add(id);
    }
}
