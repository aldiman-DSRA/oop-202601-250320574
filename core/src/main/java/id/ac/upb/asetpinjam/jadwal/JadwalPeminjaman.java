package id.ac.upb.asetpinjam.jadwal;

import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.exception.PeminjamanBentrokException;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Jadwal peminjaman di memori.
 *
 * <p>Minggu 7: bentrok, semuaUrutMulai, perAset, hapus. Minggu 9: ajukan (melempar exception).
 * tambah() DISEDIAKAN dan sengaja TIDAK memeriksa apa pun.
 */
public class JadwalPeminjaman {

    private final List<Peminjaman> daftar = new ArrayList<>();
    private final int kuotaLaptop;

    public JadwalPeminjaman(int kuotaLaptop) {
        this.kuotaLaptop = kuotaLaptop;
    }

    protected int kuotaLaptop() {
        return kuotaLaptop;
    }

    protected List<Peminjaman> daftarMutable() {
        return daftar;
    }

    /** Menambah apa adanya tanpa pemeriksaan. */
    public void tambah(Peminjaman p) {
        daftar.add(p);
    }

    /**
     * True jika {@code baru} bentrok dengan peminjaman yang masih menempati jadwal untuk ASET YANG SAMA.
     * Definisi "bentrok" di batas waktu (selesai sama dengan mulai) adalah TIDAK BENTROK (docs/asumsi.md A-01).
     * Peminjaman DITOLAK dan DIBATALKAN tidak menempati jadwal (docs/asumsi.md A-07).
     */
    public boolean bentrok(Peminjaman baru) {
        if (baru == null) {
            throw new IllegalArgumentException("Peminjaman baru tidak boleh null");
        }
        for (Peminjaman existing : daftar) {
            if (existing == baru || !masihMenempatiJadwal(existing)) {
                continue;
            }
            if (existing.getAset().getKode().equals(baru.getAset().getKode())) {
                if (baru.getMulai().isBefore(existing.getSelesai()) && baru.getSelesai().isAfter(existing.getMulai())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean masihMenempatiJadwal(Peminjaman p) {
        return p.getStatus() != StatusPeminjaman.DITOLAK && p.getStatus() != StatusPeminjaman.DIBATALKAN;
    }

    /** Semua peminjaman, diurutkan menurut waktu mulai secara menaik (menggunakan Comparator). */
    public List<Peminjaman> semuaUrutMulai() {
        return daftar.stream()
                .sorted(Comparator.comparing(Peminjaman::getMulai))
                .toList();
    }

    /** Peminjaman dikelompokkan menurut kode aset. */
    public Map<String, List<Peminjaman>> perAset() {
        return daftar.stream()
                .collect(Collectors.groupingBy(p -> p.getAset().getKode()));
    }

    /** Hapus peminjaman berdasarkan id. True jika ada yang terhapus. */
    public boolean hapus(String id) {
        if (id == null) {
            return false;
        }
        return daftar.removeIf(p -> id.equals(p.getId()));
    }

    /**
     * Memeriksa bentrok dan kuota sebelum menambahkan peminjaman ke jadwal.
     * Bentrok: PeminjamanBentrokException. Peminjam sudah memegang {@link #kuotaLaptop()} laptop yang
     * aktif (status DISETUJUI atau DIPINJAM) dan mengajukan laptop lagi: KuotaHabisException.
     * Jadwal tidak berubah ketika salah satu pemeriksaan gagal.
     */
    public void ajukan(Peminjaman baru) {
        if (baru == null) {
            throw new IllegalArgumentException("Peminjaman baru tidak boleh null");
        }
        if (bentrok(baru)) {
            throw new PeminjamanBentrokException(baru.getAset().getKode());
        }
        if (baru.getAset().getJenis() == JenisAset.LAPTOP && sudahMencapaiKuota(baru)) {
            throw new KuotaHabisException(baru.getPeminjam().id(), kuotaLaptop);
        }
        daftar.add(baru);
    }

    private boolean sudahMencapaiKuota(Peminjaman baru) {
        String idPeminjam = baru.getPeminjam().id();
        long laptopAktif = daftar.stream()
                .filter(p -> p != baru)
                .filter(p -> p.getAset().getJenis() == JenisAset.LAPTOP)
                .filter(p -> idPeminjam.equals(p.getPeminjam().id()))
                .filter(p -> p.getStatus() == StatusPeminjaman.DISETUJUI
                        || p.getStatus() == StatusPeminjaman.DIPINJAM)
                .count();
        return laptopAktif >= kuotaLaptop;
    }
}
